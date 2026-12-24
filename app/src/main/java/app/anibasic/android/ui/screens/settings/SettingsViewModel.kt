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
import app.anibasic.android.core.userMessage
import app.anibasic.android.data.local.datastore.AniListOAuthConfig
import app.anibasic.android.data.local.datastore.AniListOAuthConfigStore
import app.anibasic.android.data.repository.PreferencesRepositoryImpl
import app.anibasic.android.domain.model.AccentPalette
import app.anibasic.android.domain.model.AuthFlowType
import app.anibasic.android.domain.model.ConflictPolicy
import app.anibasic.android.domain.model.ConnectedAccount
import app.anibasic.android.domain.model.ExtendedThemeMode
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
    val accentPalette: AccentPalette = AccentPalette.SILVER,
    val accentPreset: AccentPreset = AccentPreset.SILVER,
    val accounts: Map<Provider, ConnectedAccount> = emptyMap(),
    val showKitsuLoginDialog: Boolean = false,
    val showAniListCallbackDialog: Boolean = false,
    val aniListAuthUrl: String? = null,
    val showAniListConfigDialog: Boolean = false,
    val aniListClientIdFromBuild: Boolean = false,
    val aniListConfigured: Boolean = false,
    val aniListSavedClientId: String = "",
    val aniListSavedRedirectUri: String = "",
    val aniListRedirectUri: String = AniListOAuthConfigStore.DEFAULT_REDIRECT_URI,
    val aniListUsesClientSecret: Boolean = false,
    val statusMessage: String? = null,
)

private data class AniListFlowState(
    val kitsuDialog: Boolean,
    val callbackDialog: Boolean,
    val authUrl: String?,
    val configDialog: Boolean,
    val localConfig: AniListOAuthConfig?,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: PreferencesRepositoryImpl,
    private val authRepository: AuthRepository,
    private val syncProvider: SyncProviderUseCase,
    private val aniListConfigStore: AniListOAuthConfigStore,
) : ViewModel() {

    private val kitsuDialogFlow = MutableStateFlow(false)
    private val anilistDialogFlow = MutableStateFlow(false)
    private val anilistAuthUrlFlow = MutableStateFlow<String?>(null)
    private val anilistConfigDialogFlow = MutableStateFlow(false)
    private val aniListLocalConfigFlow = MutableStateFlow<AniListOAuthConfig?>(null)
    private val messageFlow = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            aniListLocalConfigFlow.value = aniListConfigStore.getLocal()
        }
        viewModelScope.launch {
            authRepository.observeAccounts().collect { accounts ->
                if (accounts.any { it.provider == Provider.ANILIST }) {
                    anilistDialogFlow.value = false
                    anilistAuthUrlFlow.value = null
                }
            }
        }
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.preferences,
        preferencesRepository.observeAppearance(),
        authRepository.observeAccounts(),
        combine(
            kitsuDialogFlow,
            anilistDialogFlow,
            anilistAuthUrlFlow,
            anilistConfigDialogFlow,
            aniListLocalConfigFlow,
        ) { showKitsu, showCallback, authUrl, showConfig, localConfig ->
            AniListFlowState(showKitsu, showCallback, authUrl, showConfig, localConfig)
        },
        messageFlow,
    ) { prefs, app, accounts, aniListFlows, msg ->
        val preset = when (app.accentPalette) {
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
            accounts = accounts.associateBy { it.provider },
            showKitsuLoginDialog = aniListFlows.kitsuDialog,
            showAniListCallbackDialog = aniListFlows.callbackDialog,
            aniListAuthUrl = aniListFlows.authUrl,
            showAniListConfigDialog = aniListFlows.configDialog,
            aniListClientIdFromBuild = ApiConfig.isAniListConfigured,
            aniListConfigured = ApiConfig.isAniListConfigured || aniListFlows.localConfig != null,
            aniListSavedClientId = aniListFlows.localConfig?.clientId.orEmpty(),
            aniListSavedRedirectUri = aniListFlows.localConfig?.redirectUri.orEmpty(),
            aniListRedirectUri = when {
                ApiConfig.isAniListConfigured ->
                    ApiConfig.anilistRedirectUri.ifEmpty { AniListOAuthConfigStore.DEFAULT_REDIRECT_URI }
                aniListFlows.localConfig != null -> aniListFlows.localConfig.redirectUri
                else -> AniListOAuthConfigStore.DEFAULT_REDIRECT_URI
            },
            aniListUsesClientSecret = ApiConfig.isAniListConfigured && ApiConfig.anilistClientSecret.isNotEmpty(),
            statusMessage = msg,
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
            if (provider == Provider.ANILIST && aniListConfigStore.effective() == null) {
                anilistConfigDialogFlow.value = true
                return@launch
            }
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

    fun openAniListConfig() {
        messageFlow.value = null
        anilistConfigDialogFlow.value = true
    }

    fun dismissAniListConfig() {
        anilistConfigDialogFlow.value = false
    }

    fun saveAniListConfig(clientId: String, redirectUri: String) {
        val trimmedId = clientId.trim()
        if (trimmedId.isEmpty()) return
        viewModelScope.launch {
            aniListConfigStore.saveLocal(trimmedId, redirectUri.trim())
            aniListLocalConfigFlow.value = aniListConfigStore.getLocal()
            anilistConfigDialogFlow.value = false
            connectProvider(Provider.ANILIST)
        }
    }

    fun clearAniListConfig() {
        viewModelScope.launch {
            aniListConfigStore.clearLocal()
            aniListLocalConfigFlow.value = null
            anilistConfigDialogFlow.value = false
            messageFlow.value = "Removed the AniList client ID saved on this device"
        }
    }

    fun completeAniListRedirect(input: String) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return
        anilistDialogFlow.value = false
        anilistAuthUrlFlow.value = null
        viewModelScope.launch {
            val config = aniListConfigStore.effective()
            val base = config?.redirectUri ?: AniListOAuthConfigStore.DEFAULT_REDIRECT_URI
            val uriString = if (trimmed.contains("://")) {
                trimmed
            } else if (!config?.clientSecret.isNullOrEmpty()) {
                "$base?code=${Uri.encode(trimmed)}"
            } else {
                "$base#access_token=${Uri.encode(trimmed)}"
            }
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

    fun disconnectProvider(provider: Provider) {
        viewModelScope.launch {
            authRepository.disconnect(provider)
            messageFlow.value = "Disconnected ${provider.displayName}"
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            preferencesRepository.clearSearchHistory()
            messageFlow.value = "Search history cleared"
        }
    }
}
