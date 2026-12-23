package app.anibasic.android.data.repository

import app.anibasic.android.core.AppResult
import app.anibasic.android.data.local.dao.UserPreferencesDao
import app.anibasic.android.data.local.datastore.KeyValueStore
import app.anibasic.android.data.local.entity.UserPreferencesEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PreferencesRepositoryTest {

    private class FakePrefsDao : UserPreferencesDao {
        val state = MutableStateFlow<UserPreferencesEntity?>(null)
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

    @Test
    fun `show trailers defaults to on and persists the off switch`() = runTest {
        val dao = FakePrefsDao()
        val repo = PreferencesRepositoryImpl(dao, InMemoryKeyValueStore())

        // Fresh install: trailer section enabled by default.
        assertTrue(repo.get().showTrailers)

        val result = repo.update { it.copy(showTrailers = false) }
        assertTrue(result is AppResult.Success)
        assertFalse(repo.get().showTrailers)
        assertFalse(repo.preferences.first().showTrailers)
        // Written through the Room entity, not just held in memory.
        assertEquals(false, dao.state.value?.showTrailers)

        // A fresh repository instance reading the same row still sees the choice.
        val reopened = PreferencesRepositoryImpl(dao, InMemoryKeyValueStore())
        assertFalse(reopened.get().showTrailers)

        repo.update { it.copy(showTrailers = true) }
        assertTrue(reopened.get().showTrailers)
    }

    @Test
    fun `other preferences survive a trailer toggle`() = runTest {
        val repo = PreferencesRepositoryImpl(FakePrefsDao(), InMemoryKeyValueStore())
        repo.update { prefs ->
            prefs.copy(highQualityArtworkOnly = false, autoSyncOnConnect = false, showTrailers = false)
        }
        val stored = repo.get()
        assertFalse(stored.highQualityArtworkOnly)
        assertFalse(stored.autoSyncOnConnect)
        assertFalse(stored.showTrailers)
        assertTrue(stored.updatedAt > 0L)
    }

    @Test
    fun `search history is newest first, case-insensitively deduped, capped and persisted`() = runTest {
        val store = InMemoryKeyValueStore()
        val repo = PreferencesRepositoryImpl(FakePrefsDao(), store)

        repo.addSearchQuery("  Frieren  ")
        repo.addSearchQuery("Bebop")
        repo.addSearchQuery("frieren") // different case: moves to front instead of duplicating
        assertEquals(listOf("frieren", "Bebop"), repo.observeSearchHistory().first())
        repo.addSearchQuery("   ") // blank input is ignored
        assertEquals(listOf("frieren", "Bebop"), repo.observeSearchHistory().first())

        repeat(15) { index -> repo.addSearchQuery("query $index") }
        val history = repo.observeSearchHistory().first()
        assertEquals(12, history.size)
        assertEquals("query 14", history.first())
        assertEquals(history.map { it.lowercase() }.distinct().size, history.size)
        assertTrue(store.values.values.any { it.contains("query 14") })

        repo.clearSearchHistory()
        assertTrue(repo.observeSearchHistory().first().isEmpty())
        assertNull(store.values["ui.search_history"])
    }
}
