package app.anibasic.android.ui.screens.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anibasic.android.core.ApiConfig
import app.anibasic.android.core.AppResult
import app.anibasic.android.core.runSuspendCatching
import app.anibasic.android.core.userMessage
import app.anibasic.android.data.repository.PreferencesRepositoryImpl
import app.anibasic.android.domain.model.AccentPalette
import app.anibasic.android.domain.model.AuthFlowType
import app.anibasic.android.domain.model.ConflictPolicy
import app.anibasic.android.domain.model.ConnectedAccount
import app.anibasic.android.domain.model.ExtendedThemeMode
import app.anibasic.android.domain.model.PreferredTitleLanguage
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.SyncTrigger
import app.anibasic.android.domain.model.ThemeMode
import app.anibasic.android.domain.model.UserPreferences
import app.anibasic.android.domain.repository.AuthRepository
import app.anibasic.android.domain.usecase.SyncProviderUseCase
import app.anibasic.android.ui.theme.AccentPreset
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val extendedThemeMode: ExtendedThemeMode = ExtendedThemeMode.SYSTEM,
    val accentPalette: AccentPalette = AccentPalette.MIDNIGHT,
    val accentPreset: AccentPreset = AccentPreset.MIDNIGHT,
    val preferredTitleLanguage: PreferredTitleLanguage = PreferredTitleLanguage.ENGLISH,
    val accounts: Map<Provider, ConnectedAccount> = emptyMap(),
    val showKitsuLoginDialog: Boolean = false,
    val showAniListCallbackDialog: Boolean = false,
    val aniListAuthUrl: String? = null,
    val statusMessage: String? = null,
    val pendingDestructive: SettingsDestructiveAction? = null,
    val destructiveInProgress: Boolean = false,
    val destructiveError: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: PreferencesRepositoryImpl,
    private val authRepository: AuthRepository,
    private val syncProvider: SyncProviderUseCase,
) : ViewModel() {

    private val kitsuDialogFlow = MutableStateFlow(false)
    private val anilistDialogFlow = MutableStateFlow(false)
    private val anilistAuthUrlFlow = MutableStateFlow<String?>(null)
    private val messageFlow = MutableStateFlow<String?>(null)
    private val destructiveFlow = MutableStateFlow(SettingsDestructiveUiState())

    init {
        viewModelScope.launch {
            authRepository.observeAccounts().collect { accounts ->
                if (accounts.any { it.provider == Provider.ANILIST }) {
                    anilistDialogFlow.value = false
                    anilistAuthUrlFlow.value = null
                }
            }
        }
    }

    private data class SettingsDestructiveUiState(
        val pending: SettingsDestructiveAction? = null,
        val inProgress: Boolean = false,
        val error: String? = null,
    )

    private data class TransientUiState(
        val showKitsuLoginDialog: Boolean,
        val showAniListCallbackDialog: Boolean,
        val aniListAuthUrl: String?,
        val statusMessage: String?,
        val preferredTitleLanguage: PreferredTitleLanguage,
        val pendingDestructive: SettingsDestructiveAction? = null,
        val destructiveInProgress: Boolean = false,
        val destructiveError: String? = null,
    )

    private val transientStateFlow = combine(
        combine(kitsuDialogFlow, anilistDialogFlow, anilistAuthUrlFlow) { showKitsu, showAnilist, url ->
            Triple(showKitsu, showAnilist, url)
        },
        combine(messageFlow, preferencesRepository.observePreferredTitle(), destructiveFlow) { msg, titleLanguage, destructive ->
            Triple(msg, titleLanguage, destructive)
        },
    ) { dialogs, notices ->
        TransientUiState(
            showKitsuLoginDialog = dialogs.first,
            showAniListCallbackDialog = dialogs.second,
            aniListAuthUrl = dialogs.third,
            statusMessage = notices.first,
            preferredTitleLanguage = notices.second,
            pendingDestructive = notices.third.pending,
            destructiveInProgress = notices.third.inProgress,
            destructiveError = notices.third.error,
        )
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.preferences,
        preferencesRepository.observeAppearance(),
        authRepository.observeAccounts(),
        transientStateFlow,
    ) { prefs, app, accounts, transient ->
        val preset = when (app.accentPalette) {
            AccentPalette.MIDNIGHT -> AccentPreset.MIDNIGHT
            AccentPalette.SILVER -> AccentPreset.SILVER
            AccentPalette.RED, AccentPalette.CRIMSON, AccentPalette.ROSE -> AccentPreset.RED
            AccentPalette.YELLOW -> AccentPreset.YELLOW
            AccentPalette.BROWN -> AccentPreset.BROWN
            AccentPalette.GOLD, AccentPalette.AMBER -> AccentPreset.GOLD
            AccentPalette.EMERALD -> AccentPreset.VERDANT
            else -> AccentPreset.SILVER
        }
        SettingsUiState(
            preferences = prefs,
            extendedThemeMode = app.themeMode,
            accentPalette = app.accentPalette,
            accentPreset = preset,
            preferredTitleLanguage = transient.preferredTitleLanguage,
            accounts = accounts.associateBy { it.provider },
            showKitsuLoginDialog = transient.showKitsuLoginDialog,
            showAniListCallbackDialog = transient.showAniListCallbackDialog,
            aniListAuthUrl = transient.aniListAuthUrl,
            statusMessage = transient.statusMessage,
            pendingDestructive = transient.pendingDestructive,
            destructiveInProgress = transient.destructiveInProgress,
            destructiveError = transient.destructiveError,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun setExtendedThemeMode(mode: ExtendedThemeMode) {
        viewModelScope.launch {
            preferencesRepository.updateAppearance { it.copy(themeMode = mode) }
        }
    }

    fun setAccentPalette(palette: AccentPalette) {
        viewModelScope.launch {
            preferencesRepository.updateAppearance { it.copy(accentPalette = palette) }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            val ext = when (mode) {
                ThemeMode.SYSTEM -> ExtendedThemeMode.SYSTEM
                ThemeMode.LIGHT -> ExtendedThemeMode.LIGHT
                ThemeMode.DARK -> ExtendedThemeMode.DARK
            }
            preferencesRepository.updateAppearance { it.copy(themeMode = ext) }
        }
    }

    fun setAccentPreset(preset: AccentPreset) {
        viewModelScope.launch {
            val palette = when (preset) {
                AccentPreset.MIDNIGHT -> AccentPalette.MIDNIGHT
                AccentPreset.SILVER -> AccentPalette.SILVER
                AccentPreset.RED -> AccentPalette.RED
                AccentPreset.YELLOW -> AccentPalette.YELLOW
                AccentPreset.BROWN -> AccentPalette.BROWN
                AccentPreset.GOLD -> AccentPalette.GOLD
                AccentPreset.VERDANT -> AccentPalette.EMERALD
            }
            preferencesRepository.updateAppearance { it.copy(accentPalette = palette) }
        }
    }

    fun setPreferredTitleLanguage(language: PreferredTitleLanguage) {
        viewModelScope.launch {
            preferencesRepository.updatePreferredTitleLanguage(language)
        }
    }

    fun setDefaultCatalogProvider(provider: Provider) {
        viewModelScope.launch {
            preferencesRepository.update { it.copy(defaultCatalogProvider = provider) }
        }
    }

    fun setConflictPolicy(policy: ConflictPolicy) {
        viewModelScope.launch {
            preferencesRepository.update { it.copy(conflictPolicy = policy) }
        }
    }

    fun setAutoSyncOnConnect(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.update { it.copy(autoSyncOnConnect = enabled) }
        }
    }

    fun setHighQualityArtworkOnly(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.update { it.copy(highQualityArtworkOnly = enabled) }
        }
    }

    fun setShowTrailers(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.update { it.copy(showTrailers = enabled) }
        }
    }

    fun connectProvider(provider: Provider) {
        viewModelScope.launch {
            messageFlow.value = null
            when (val launch = authRepository.beginAuth(provider)) {
                is AppResult.Success -> {
                    when (launch.data.flowType) {
                        AuthFlowType.BROWSER_REDIRECT -> {
                            val url = launch.data.authorizationUrl ?: return@launch
                            if (provider == Provider.ANILIST) {
                                // AniList sign-in opens in the in-app browser dialog instead of
                                // leaving the app for a Custom Tab.
                                anilistDialogFlow.value = false
                                anilistAuthUrlFlow.value = url
                                return@launch
                            }
                            val intent = CustomTabsIntent.Builder().build().intent.apply {
                                data = url.toUri()
                                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            try {
                                context.startActivity(intent)
                            } catch (_: ActivityNotFoundException) {
                                messageFlow.value = "No browser app found to open ${provider.displayName} sign-in."
                            }
                        }

                        AuthFlowType.CREDENTIAL_EXCHANGE -> {
                            kitsuDialogFlow.value = true
                        }
                    }
                }

                is AppResult.Failure -> {
                    messageFlow.value = launch.error.userMessage()
                }
            }
        }
    }

    fun signInKitsu(username: String, password: String) {
        viewModelScope.launch {
            kitsuDialogFlow.value = false
            when (val res = authRepository.signInWithPassword(Provider.KITSU, username, password)) {
                is AppResult.Success -> {
                    messageFlow.value = "Connected to Kitsu as ${res.data.username}"
                    if (preferencesRepository.get().autoSyncOnConnect) {
                        syncProvider(Provider.KITSU, SyncTrigger.CONNECT)
                    }
                }

                is AppResult.Failure -> {
                    messageFlow.value = res.error.userMessage()
                }
            }
        }
    }

    fun dismissKitsuDialog() {
        kitsuDialogFlow.value = false
    }

    fun dismissAniListDialog() {
        anilistDialogFlow.value = false
        anilistAuthUrlFlow.value = null
    }

    fun dismissAniListAuth() {
        anilistAuthUrlFlow.value = null
    }

    fun openAniListManualEntry() {
        anilistAuthUrlFlow.value = null
        anilistDialogFlow.value = true
    }

    fun completeAniListRedirect(input: String) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return
        anilistDialogFlow.value = false
        anilistAuthUrlFlow.value = null
        val uriString = if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("anibasic://")) {
            trimmed
        } else {
            val base = ApiConfig.anilistRedirectUri.ifBlank { "anibasic://anilist-callback" }
            if (ApiConfig.anilistClientSecret.isNotEmpty()) {
                "$base?code=${Uri.encode(trimmed)}"
            } else {
                "$base#access_token=${Uri.encode(trimmed)}"
            }
        }
        viewModelScope.launch {
            when (val res = authRepository.handleRedirect(uriString)) {
                is AppResult.Success -> {
                    messageFlow.value = "Connected AniList as ${res.data.username}"
                    if (preferencesRepository.get().autoSyncOnConnect) {
                        syncProvider(Provider.ANILIST, SyncTrigger.CONNECT)
                    }
                }

                is AppResult.Failure -> {
                    messageFlow.value = res.error.userMessage()
                }
            }
        }
    }

    /** Opens the confirmation dialog; nothing is executed until [confirmDestructiveAction]. */
    fun requestDisconnectProvider(provider: Provider) {
        requestDestructiveAction(SettingsDestructiveAction.DisconnectProvider(provider))
    }

    /** Opens the confirmation dialog; nothing is executed until [confirmDestructiveAction]. */
    fun requestClearSearchHistory() {
        requestDestructiveAction(SettingsDestructiveAction.ClearSearchHistory)
    }

    fun dismissDestructiveAction() {
        val current = destructiveFlow.value
        if (current.inProgress) return
        destructiveFlow.value = SettingsDestructiveUiState()
    }

    fun confirmDestructiveAction() {
        val current = destructiveFlow.value
        val action = current.pending ?: return
        if (current.inProgress) return
        destructiveFlow.value = current.copy(inProgress = true, error = null)
        viewModelScope.launch {
            val result = performDestructiveAction(action)
            if (result.isSuccess) {
                destructiveFlow.value = SettingsDestructiveUiState()
                messageFlow.value = settingsDestructiveSuccessMessage(action)
            } else {
                destructiveFlow.value = destructiveFlow.value.copy(
                    inProgress = false,
                    error = settingsDestructiveFailureMessage(action),
                )
            }
        }
    }

    fun disconnectProvider(provider: Provider) {
        val action = SettingsDestructiveAction.DisconnectProvider(provider)
        viewModelScope.launch {
            val result = performDestructiveAction(action)
            messageFlow.value = if (result.isSuccess) {
                settingsDestructiveSuccessMessage(action)
            } else {
                settingsDestructiveFailureMessage(action)
            }
        }
    }

    fun clearSearchHistory() {
        val action = SettingsDestructiveAction.ClearSearchHistory
        viewModelScope.launch {
            val result = performDestructiveAction(action)
            messageFlow.value = if (result.isSuccess) {
                settingsDestructiveSuccessMessage(action)
            } else {
                settingsDestructiveFailureMessage(action)
            }
        }
    }

    private fun requestDestructiveAction(action: SettingsDestructiveAction) {
        if (destructiveFlow.value.inProgress) return
        destructiveFlow.value = SettingsDestructiveUiState(pending = action)
    }

    private suspend fun performDestructiveAction(action: SettingsDestructiveAction): Result<Unit> =
        runSuspendCatching {
            when (action) {
                is SettingsDestructiveAction.DisconnectProvider -> authRepository.disconnect(action.provider)
                SettingsDestructiveAction.ClearSearchHistory -> preferencesRepository.clearSearchHistory()
            }
        }
}
