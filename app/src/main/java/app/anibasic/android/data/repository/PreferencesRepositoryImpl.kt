package app.anibasic.android.data.repository

import app.anibasic.android.core.AppResult
import app.anibasic.android.core.appCall
import app.anibasic.android.data.local.dao.UserPreferencesDao
import app.anibasic.android.data.local.datastore.KeyValueStore
import app.anibasic.android.data.local.mapper.toDomain
import app.anibasic.android.data.local.mapper.toEntity
import app.anibasic.android.domain.model.AppearanceSettings
import app.anibasic.android.domain.model.ExtendedThemeMode
import app.anibasic.android.domain.model.PreferredTitleLanguage
import app.anibasic.android.domain.model.ThemeMode
import app.anibasic.android.domain.model.TitlePreference
import app.anibasic.android.domain.model.UserPreferences
import app.anibasic.android.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val dao: UserPreferencesDao,
    private val keyValueStore: KeyValueStore,
) : PreferencesRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val appearanceFlow = MutableStateFlow(AppearanceSettings())
    private val previousAppearanceFlow = MutableStateFlow<AppearanceSettings?>(null)
    private val searchHistoryFlow = MutableStateFlow<List<String>>(emptyList())
    private val preferredTitleFlow = MutableStateFlow(PreferredTitleLanguage.ENGLISH)

    override val preferences: Flow<UserPreferences> =
        dao.observe().map { it?.toDomain() ?: UserPreferences() }

    fun observeAppearance(): StateFlow<AppearanceSettings> = appearanceFlow.asStateFlow()

    fun observePreviousAppearance(): StateFlow<AppearanceSettings?> = previousAppearanceFlow.asStateFlow()

    fun observeSearchHistory(): Flow<List<String>> = searchHistoryFlow.asStateFlow()

    fun observePreferredTitle(): StateFlow<PreferredTitleLanguage> = preferredTitleFlow.asStateFlow()

    suspend fun loadExtras() {
        val rawAppearance = keyValueStore.get(KEY_APPEARANCE_SETTINGS)
        if (!rawAppearance.isNullOrBlank()) {
            runCatching { json.decodeFromString<AppearanceSettings>(rawAppearance) }
                .getOrNull()
                ?.let { appearanceFlow.value = it }
        }
        val rawPrev = keyValueStore.get(KEY_PREVIOUS_APPEARANCE)
        if (!rawPrev.isNullOrBlank()) {
            previousAppearanceFlow.value = runCatching {
                json.decodeFromString<AppearanceSettings>(rawPrev)
            }.getOrNull()
        }
        val rawHistory = keyValueStore.get(KEY_SEARCH_HISTORY)
        if (!rawHistory.isNullOrBlank()) {
            searchHistoryFlow.value = runCatching {
                json.decodeFromString<List<String>>(rawHistory)
            }.getOrDefault(emptyList())
        }
        val storedTitleLanguage = PreferredTitleLanguage.fromKey(
            keyValueStore.get(KEY_PREFERRED_TITLE_LANGUAGE),
        ) ?: PreferredTitleLanguage.ENGLISH
        preferredTitleFlow.value = storedTitleLanguage
        TitlePreference.language = storedTitleLanguage
    }

    /** Saves the display-title language in DataStore (not Room) and applies it app-wide at once. */
    suspend fun updatePreferredTitleLanguage(language: PreferredTitleLanguage) {
        preferredTitleFlow.value = language
        TitlePreference.language = language
        keyValueStore.put(KEY_PREFERRED_TITLE_LANGUAGE, language.storageKey)
    }

    suspend fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) {
        val current = appearanceFlow.value
        val updated = transform(current)
        if (updated == current) return
        previousAppearanceFlow.value = current
        appearanceFlow.value = updated
        keyValueStore.put(KEY_PREVIOUS_APPEARANCE, json.encodeToString(current))
        keyValueStore.put(KEY_APPEARANCE_SETTINGS, json.encodeToString(updated))

        // Keep legacy UserPreferences.themeMode in sync
        syncLegacyThemeMode(updated.themeMode)
    }

    suspend fun restorePreviousAppearance() {
        val prev = previousAppearanceFlow.value ?: return
        val current = appearanceFlow.value
        previousAppearanceFlow.value = current
        appearanceFlow.value = prev
        keyValueStore.put(KEY_PREVIOUS_APPEARANCE, json.encodeToString(current))
        keyValueStore.put(KEY_APPEARANCE_SETTINGS, json.encodeToString(prev))
        syncLegacyThemeMode(prev.themeMode)
    }

    private suspend fun syncLegacyThemeMode(mode: ExtendedThemeMode) {
        val legacyMode = when (mode) {
            ExtendedThemeMode.SYSTEM -> ThemeMode.SYSTEM
            ExtendedThemeMode.LIGHT -> ThemeMode.LIGHT
            ExtendedThemeMode.DARK, ExtendedThemeMode.AMOLED -> ThemeMode.DARK
        }
        update { it.copy(themeMode = legacyMode) }
    }

    suspend fun resetAppearanceToDefaults() {
        updateAppearance { AppearanceSettings() }
    }

    suspend fun addSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        val updated = (listOf(trimmed) + searchHistoryFlow.value.filterNot { it.equals(trimmed, ignoreCase = true) })
            .take(12)
        searchHistoryFlow.value = updated
        keyValueStore.put(KEY_SEARCH_HISTORY, json.encodeToString(updated))
    }

    suspend fun clearSearchHistory() {
        searchHistoryFlow.value = emptyList()
        keyValueStore.remove(KEY_SEARCH_HISTORY)
    }

    /** Removes one recent search without clearing the rest of the list. */
    suspend fun removeSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        val updated = searchHistoryFlow.value.filterNot { it.equals(trimmed, ignoreCase = true) }
        if (updated.size == searchHistoryFlow.value.size) return
        searchHistoryFlow.value = updated
        if (updated.isEmpty()) {
            keyValueStore.remove(KEY_SEARCH_HISTORY)
        } else {
            keyValueStore.put(KEY_SEARCH_HISTORY, json.encodeToString(updated))
        }
    }

    override suspend fun get(): UserPreferences =
        dao.get()?.toDomain() ?: UserPreferences()

    override suspend fun update(transform: (UserPreferences) -> UserPreferences): AppResult<UserPreferences> = appCall {
        val current = get()
        val updated = transform(current).copy(updatedAt = System.currentTimeMillis())
        dao.upsert(updated.toEntity())
        updated
    }

    companion object {
        private const val KEY_APPEARANCE_SETTINGS = "ui.appearance_settings_v1"
        private const val KEY_PREVIOUS_APPEARANCE = "ui.previous_appearance_v1"
        private const val KEY_SEARCH_HISTORY = "ui.search_history"
        private const val KEY_PREFERRED_TITLE_LANGUAGE = "ui.preferred_title_language"
    }
}
