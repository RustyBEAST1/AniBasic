package app.anibasic.android.data.repository

import app.anibasic.android.data.local.dao.UserPreferencesDao
import app.anibasic.android.data.local.datastore.KeyValueStore
import app.anibasic.android.data.local.entity.UserPreferencesEntity
import app.anibasic.android.domain.model.PreferredTitleLanguage
import app.anibasic.android.domain.model.TitlePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class PreferredTitlePersistenceTest {

    private class FakePrefsDao : UserPreferencesDao {
        private val state = MutableStateFlow<UserPreferencesEntity?>(null)
        override fun observe(): Flow<UserPreferencesEntity?> = state
        override suspend fun get(): UserPreferencesEntity? = state.value
        override suspend fun upsert(entity: UserPreferencesEntity) {
            state.value = entity
        }
    }

    private class InMemoryKeyValueStore : KeyValueStore {
        val values = mutableMapOf<String, String>()
        override suspend fun get(key: String): String? = values[key]
        override suspend fun put(key: String, value: String) {
            values[key] = value
        }
        override suspend fun remove(key: String) {
            values.remove(key)
        }
        override suspend fun removeAll(keys: Collection<String>) {
            keys.forEach { values.remove(it) }
        }
    }

    @Before
    fun setUp() {
        TitlePreference.language = PreferredTitleLanguage.ENGLISH
    }

    @After
    fun tearDown() {
        TitlePreference.language = PreferredTitleLanguage.ENGLISH
    }

    @Test
    fun `preferred title persists in DataStore and reloads into the global preference`() = runTest {
        val store = InMemoryKeyValueStore()
        val repo = PreferencesRepositoryImpl(FakePrefsDao(), store)

        assertEquals(PreferredTitleLanguage.ENGLISH, repo.observePreferredTitle().value)
        assertEquals(PreferredTitleLanguage.ENGLISH, TitlePreference.language)

        repo.updatePreferredTitleLanguage(PreferredTitleLanguage.JAPANESE)
        assertEquals(PreferredTitleLanguage.JAPANESE, repo.observePreferredTitle().value)
        assertEquals(PreferredTitleLanguage.JAPANESE, TitlePreference.language)
        assertEquals("ja", store.values.values.single())

        // A fresh process (new repository, same DataStore) restores the saved choice.
        TitlePreference.language = PreferredTitleLanguage.ENGLISH
        val reopened = PreferencesRepositoryImpl(FakePrefsDao(), store)
        reopened.loadExtras()
        assertEquals(PreferredTitleLanguage.JAPANESE, reopened.observePreferredTitle().value)
        assertEquals(PreferredTitleLanguage.JAPANESE, TitlePreference.language)

        reopened.updatePreferredTitleLanguage(PreferredTitleLanguage.ENGLISH)
        assertEquals("en", store.values.values.single())
    }

    @Test
    fun `corrupt stored title language falls back to English`() = runTest {
        val store = InMemoryKeyValueStore()
        val repo = PreferencesRepositoryImpl(FakePrefsDao(), store)
        repo.updatePreferredTitleLanguage(PreferredTitleLanguage.JAPANESE)
        val titleKey = store.values.keys.single()
        store.values[titleKey] = "not-a-language"

        TitlePreference.language = PreferredTitleLanguage.JAPANESE
        repo.loadExtras()
        assertEquals(PreferredTitleLanguage.ENGLISH, repo.observePreferredTitle().value)
        assertEquals(PreferredTitleLanguage.ENGLISH, TitlePreference.language)
    }
}
