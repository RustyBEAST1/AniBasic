package app.anibasic.android.ui.screens.search

import app.anibasic.android.core.AppError
import app.anibasic.android.core.AppResult
import app.anibasic.android.data.local.dao.UserPreferencesDao
import app.anibasic.android.data.local.datastore.KeyValueStore
import app.anibasic.android.data.local.entity.UserPreferencesEntity
import app.anibasic.android.data.repository.PreferencesRepositoryImpl
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimePage
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.EpisodeProgress
import app.anibasic.android.domain.model.LibraryEntry
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.LibraryTombstone
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.SearchFilters
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.repository.AnimeRepository
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.usecase.SearchAnimeUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ------------------------------------------------------------------ rapid input & debounce

    @Test
    fun `rapid typing debounces and only searches the final query`() = runTest(testDispatcher) {
        val f = newFixture {
            handler = { call -> AppResult.Success(AnimePage(listOf(anime(1, "Frieren")), call.page, false)) }
        }
        f.vm.onQueryChange("f")
        f.vm.onQueryChange("fr")
        advanceTimeBy(100)
        f.vm.onQueryChange("fri")
        advanceTimeBy(200)
        f.vm.onQueryChange("frie")

        // Nothing fires before the debounce window closes.
        advanceTimeBy(349)
        runCurrent()
        assertTrue(f.repo.searchCalls.isEmpty())
        assertFalse(f.vm.uiState.value.hasSearched)

        advanceTimeBy(2)
        runCurrent()
        assertEquals(1, f.repo.searchCalls.size)
        val call = f.repo.searchCalls.single()
        assertEquals("frie", call.query)
        assertEquals(1, call.page)
        assertEquals(20, call.perPage)
        assertEquals(Provider.ANILIST, call.provider)

        val state = f.vm.uiState.value
        assertEquals(listOf("Frieren"), state.results.map { it.preferredTitle })
        assertTrue(state.hasSearched)
        assertFalse(state.isLoading)
        assertFalse(state.isLoadingMore)
        assertNull(state.errorMessage)

        advanceUntilIdle()
        assertEquals(1, f.repo.searchCalls.size)
    }

    @Test
    fun `single character and blank queries never hit the provider`() = runTest(testDispatcher) {
        val f = newFixture()
        f.vm.onQueryChange("a")
        advanceTimeBy(1_000)
        runCurrent()
        assertTrue(f.repo.searchCalls.isEmpty())
        assertFalse(f.vm.uiState.value.hasSearched)

        // submitSearch with a one-letter query is a no-op too.
        f.vm.submitSearch()
        advanceUntilIdle()
        assertTrue(f.repo.searchCalls.isEmpty())

        f.vm.onQueryChange("ab")
        advanceTimeBy(400)
        runCurrent()
        assertEquals(1, f.repo.searchCalls.size)
        f.vm.onQueryChange("")
        advanceUntilIdle()
        assertFalse(f.vm.uiState.value.hasSearched)
        assertEquals(1, f.repo.searchCalls.size)
    }

    @Test
    fun `stale first-page response is discarded when a newer search starts`() = runTest(testDispatcher) {
        val slowGate = CompletableDeferred<AppResult<AnimePage>>()
        val f = newFixture {
            handler = { call ->
                if (call.query == "nar") slowGate.await()
                else AppResult.Success(AnimePage(listOf(anime(20, "Naruto")), call.page, false))
            }
        }
        f.vm.onQueryChange("nar")
        advanceTimeBy(400)
        runCurrent()
        assertEquals(1, f.repo.searchCalls.size)
        assertTrue(f.vm.uiState.value.isLoading)

        // The viewer keeps typing before the slow request answers.
        f.vm.onQueryChange("naruto")
        advanceTimeBy(400)
        runCurrent()
        assertEquals(2, f.repo.searchCalls.size)
        assertEquals(listOf("Naruto"), f.vm.uiState.value.results.map { it.preferredTitle })
        assertFalse(f.vm.uiState.value.isLoading)

        // The abandoned request finishing late must not overwrite the newer results.
        slowGate.complete(AppResult.Success(AnimePage(listOf(anime(1, "Nar")), 1, true)))
        advanceUntilIdle()
        val state = f.vm.uiState.value
        assertEquals(listOf("Naruto"), state.results.map { it.preferredTitle })
        assertFalse(state.hasNextPage)
        assertNull(state.errorMessage)
    }

    // ------------------------------------------------------------------ pagination & dedupe

    @Test
    fun `later pages append, overlap is deduped, and the end stops further requests`() = runTest(testDispatcher) {
        val f = newFixture {
            handler = { call ->
                when (call.page) {
                    1 -> AppResult.Success(
                        AnimePage(listOf(anime(1, "Cowboy Bebop"), anime(2, "Trigun")), 1, hasNextPage = true),
                    )
                    2 -> AppResult.Success(
                        AnimePage(listOf(anime(2, "Trigun"), anime(3, "Samurai Champloo")), 2, hasNextPage = false),
                    )
                    else -> AppResult.Success(AnimePage(emptyList(), call.page, false))
                }
            }
        }
        f.vm.onQueryChange("90s")
        advanceTimeBy(400)
        runCurrent()
        assertEquals(2, f.vm.uiState.value.results.size)
        assertTrue(f.vm.uiState.value.hasNextPage)
        assertEquals(1, f.vm.uiState.value.page)

        f.vm.loadNextPage()
        advanceUntilIdle()
        val state = f.vm.uiState.value
        assertEquals(listOf("Cowboy Bebop", "Trigun", "Samurai Champloo"), state.results.map { it.preferredTitle })
        assertEquals(2, state.page)
        assertEquals(3, state.results.map { it.anilistId }.distinct().size)
        assertFalse(state.hasNextPage)
        assertFalse(state.isLoadingMore)
        assertNull(state.errorMessage)
        assertEquals(listOf(1, 2), f.repo.searchCalls.map { it.page })

        // No more pages: repeated calls are ignored.
        f.vm.loadNextPage()
        advanceUntilIdle()
        assertEquals(2, f.repo.searchCalls.size)
    }

    @Test
    fun `duplicate requests for the same page are ignored while in flight`() = runTest(testDispatcher) {
        val pageTwoGate = CompletableDeferred<AppResult<AnimePage>>()
        val f = newFixture {
            handler = { call ->
                when (call.page) {
                    1 -> AppResult.Success(AnimePage(listOf(anime(1, "One Piece")), 1, hasNextPage = true))
                    else -> pageTwoGate.await()
                }
            }
        }
        f.vm.onQueryChange("one piece")
        advanceTimeBy(400)
        runCurrent()

        f.vm.loadNextPage()
        runCurrent()
        f.vm.loadNextPage() // second tap while page 2 is still loading
        runCurrent()
        assertEquals(listOf(1, 2), f.repo.searchCalls.map { it.page })
        assertTrue(f.vm.uiState.value.isLoadingMore)

        pageTwoGate.complete(AppResult.Success(AnimePage(listOf(anime(2, "One Piece Film")), 2, hasNextPage = false)))
        advanceUntilIdle()
        assertEquals(2, f.repo.searchCalls.size)
        assertEquals(2, f.vm.uiState.value.results.size)
        assertFalse(f.vm.uiState.value.isLoadingMore)
    }

    @Test
    fun `a failed later page keeps the results already shown and can be retried`() = runTest(testDispatcher) {
        var failPageTwo = true
        val f = newFixture {
            handler = { call ->
                when (call.page) {
                    1 -> AppResult.Success(AnimePage(listOf(anime(1, "Mob Psycho 100")), 1, hasNextPage = true))
                    else -> if (failPageTwo) {
                        AppResult.Failure(AppError.Network(detail = "offline"))
                    } else {
                        AppResult.Success(AnimePage(listOf(anime(2, "Mob Psycho II")), 2, hasNextPage = true))
                    }
                }
            }
        }
        f.vm.onQueryChange("mob")
        advanceTimeBy(400)
        runCurrent()

        f.vm.loadNextPage()
        advanceUntilIdle()
        val failed = f.vm.uiState.value
        assertEquals(listOf("Mob Psycho 100"), failed.results.map { it.preferredTitle })
        assertEquals(1, failed.page)
        assertTrue(failed.hasNextPage)
        assertFalse(failed.isLoadingMore)
        assertNotNull(failed.errorMessage)

        // Retry succeeds and appends page 2 while keeping page 1.
        failPageTwo = false
        f.vm.loadNextPage()
        advanceUntilIdle()
        val recovered = f.vm.uiState.value
        assertEquals(listOf("Mob Psycho 100", "Mob Psycho II"), recovered.results.map { it.preferredTitle })
        assertEquals(2, recovered.page)
        assertNull(recovered.errorMessage)
        assertTrue(recovered.hasNextPage)
    }

    @Test
    fun `a failed first page surfaces an error instead of fake results`() = runTest(testDispatcher) {
        val f = newFixture {
            handler = { AppResult.Failure(AppError.Network(detail = "offline")) }
        }
        f.vm.onQueryChange("frieren")
        advanceTimeBy(400)
        runCurrent()
        val state = f.vm.uiState.value
        assertTrue(state.results.isEmpty())
        assertTrue(state.hasSearched)
        assertNotNull(state.errorMessage)
        assertFalse(state.isLoading)
    }

    @Test
    fun `late response for previous filters is discarded when filters change`() = runTest(testDispatcher) {
        val slowUnfiltered = CompletableDeferred<AppResult<AnimePage>>()
        val f = newFixture {
            handler = { call ->
                if (call.filters.genres.isEmpty()) slowUnfiltered.await()
                else AppResult.Success(AnimePage(listOf(anime(2, "Filtered Hit")), 1, hasNextPage = false))
            }
        }
        f.vm.onQueryChange("action")
        advanceTimeBy(400)
        runCurrent()
        assertEquals(1, f.repo.searchCalls.size)

        f.vm.toggleGenre("Action")
        advanceUntilIdle()
        assertEquals(listOf("Filtered Hit"), f.vm.uiState.value.results.map { it.preferredTitle })

        // The abandoned unfiltered request answering later must not replace the filtered results.
        slowUnfiltered.complete(AppResult.Success(AnimePage(listOf(anime(1, "Stale Hit")), 1, hasNextPage = false)))
        advanceUntilIdle()
        assertEquals(listOf("Filtered Hit"), f.vm.uiState.value.results.map { it.preferredTitle })
        assertNull(f.vm.uiState.value.errorMessage)
    }

    // ------------------------------------------------------------------ filters & history

    @Test
    fun `filters alone drive a search with an empty query and are normalised`() = runTest(testDispatcher) {
        val f = newFixture {
            handler = { AppResult.Success(AnimePage(listOf(anime(1, "Action Hit")), 1, hasNextPage = false)) }
        }
        f.vm.applyFilters(
            SearchFilters(
                genres = setOf(" Action "),
                season = AnimeSeason.UNKNOWN,
                minRating = 8.0,
            ),
        )
        advanceUntilIdle()
        val call = f.repo.searchCalls.single()
        assertEquals("", call.query)
        assertEquals(setOf("Action"), call.filters.genres)
        assertNull(call.filters.season)
        assertEquals(8.0, call.filters.minRating ?: 0.0, 0.0)
        assertEquals(listOf("Action Hit"), f.vm.uiState.value.results.map { it.preferredTitle })
        assertEquals(2, f.vm.uiState.value.filterCount)

        // Clearing filters with an empty query resets back to the idle state without a request.
        f.vm.clearFilters()
        advanceUntilIdle()
        assertEquals(1, f.repo.searchCalls.size)
        assertFalse(f.vm.uiState.value.hasSearched)
        assertTrue(f.vm.uiState.value.results.isEmpty())
        assertEquals(0, f.vm.uiState.value.filterCount)
    }

    @Test
    fun `genre chip toggles the filter and searches immediately`() = runTest(testDispatcher) {
        val f = newFixture {
            handler = { AppResult.Success(AnimePage(listOf(anime(1, "Genre Hit")), 1, hasNextPage = false)) }
        }
        f.vm.selectGenreSuggestion("Fantasy")
        advanceUntilIdle()
        val call = f.repo.searchCalls.single()
        assertEquals("", call.query)
        assertEquals(setOf("Fantasy"), call.filters.genres)
        assertEquals("Fantasy", f.vm.uiState.value.filters.genres.single())
        assertTrue(f.vm.uiState.value.genreSuggestions.isNotEmpty())
    }

    @Test
    fun `submitting records history, suggests matching terms, and clearing empties it`() = runTest(testDispatcher) {
        val f = newFixture {
            handler = { AppResult.Success(AnimePage(emptyList(), it.page, false)) }
        }
        f.vm.onQueryChange("frieren")
        f.vm.submitSearch()
        advanceUntilIdle()
        assertEquals(listOf("frieren"), f.vm.uiState.value.history)
        // Submitting persists to the key-value store as well.
        assertTrue(f.store.values.any { it.value.contains("frieren") })

        f.vm.onQueryChange("f")
        val suggestions = f.vm.uiState.value.suggestions
        assertTrue(suggestions.contains("frieren"))
        assertTrue(suggestions.contains("Fantasy"))

        f.vm.clearHistory()
        advanceUntilIdle()
        assertTrue(f.vm.uiState.value.history.isEmpty())

        // submitSearch cancels a pending debounce: only the submitted request runs.
        val callsBefore = f.repo.searchCalls.size
        f.vm.onQueryChange("bebop")
        f.vm.submitSearch()
        advanceUntilIdle()
        assertEquals(callsBefore + 1, f.repo.searchCalls.size)
        assertEquals("bebop", f.repo.searchCalls.last().query)
    }

    @Test
    fun `switching provider cancels the previous search and reloads genres`() = runTest(testDispatcher) {
        val slowAniList = CompletableDeferred<AppResult<AnimePage>>()
        val f = newFixture {
            handler = { call ->
                if (call.provider == Provider.ANILIST) slowAniList.await()
                else AppResult.Success(AnimePage(listOf(anime(9, "Kitsu Hit")), call.page, false))
            }
            genreList = listOf("Action", "Sports")
        }
        f.vm.onQueryChange("haikyu")
        advanceTimeBy(400)
        runCurrent()
        assertEquals(1, f.repo.searchCalls.size)
        assertTrue(f.vm.uiState.value.isLoading)

        f.vm.selectProvider(Provider.KITSU)
        advanceUntilIdle()
        val state = f.vm.uiState.value
        assertEquals(Provider.KITSU, state.provider)
        assertEquals(listOf("Kitsu Hit"), state.results.map { it.preferredTitle })
        assertFalse(state.isLoading)
        assertEquals("KITSU", f.repo.searchCalls.last().provider.name)

        // Late AniList answer must not replace the Kitsu results.
        slowAniList.complete(AppResult.Success(AnimePage(listOf(anime(1, "AniList Hit")), 1, false)))
        advanceUntilIdle()
        assertEquals(listOf("Kitsu Hit"), f.vm.uiState.value.results.map { it.preferredTitle })
    }

    // ------------------------------------------------------------------ pure state helpers

    @Test
    fun `statusFor matches tracked entries by provider id first and title as fallback`() {
        val state = SearchUiState(
            trackedStatus = mapOf(
                "anilist:154587" to TrackingStatus.COMPLETED,
                "mal:52991" to TrackingStatus.WATCHING,
                "kitsu:42" to TrackingStatus.ON_HOLD,
                "title:fullmetal alchemist" to TrackingStatus.DROPPED,
            ),
        )
        assertEquals(
            TrackingStatus.COMPLETED,
            state.statusFor(Anime(anilistId = 154587, malId = 52991, title = "Sousou no Frieren")),
        )
        assertEquals(
            TrackingStatus.WATCHING,
            state.statusFor(Anime(malId = 52991, title = "Frieren")),
        )
        assertEquals(
            TrackingStatus.ON_HOLD,
            state.statusFor(Anime(kitsuId = "42", title = "Kitsu Show")),
        )
        assertEquals(
            TrackingStatus.DROPPED,
            state.statusFor(Anime(title = "Fullmetal Alchemist")),
        )
        assertNull(state.statusFor(Anime(anilistId = 999, title = "Untracked Show")))
        // Curated provider popoularity never leaks in as tracking data.
        assertTrue(SearchUiState().trackedStatus.isEmpty())
    }

    // ------------------------------------------------------------------ fixture & fakes

    private class Fixture(
        val vm: SearchViewModel,
        val repo: FakeAnimeRepository,
        val store: InMemoryKeyValueStore,
    )

    private fun TestScope.newFixture(configure: FakeAnimeRepository.() -> Unit = {}): Fixture {
        val store = InMemoryKeyValueStore()
        val prefs = PreferencesRepositoryImpl(FakePrefsDao(), store)
        val repo = FakeAnimeRepository().apply(configure)
        val vm = SearchViewModel(SearchAnimeUseCase(repo), prefs, repo, FakeLibraryRepository())
        advanceUntilIdle()
        return Fixture(vm, repo, store)
    }

    private fun anime(id: Int, title: String, malId: Int? = null, localId: Long = 0L) = Anime(
        id = localId,
        anilistId = id,
        malId = malId,
        title = title,
        sourceProvider = Provider.ANILIST,
    )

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

    private class FakeAnimeRepository : AnimeRepository {
        data class SearchCall(
            val query: String,
            val provider: Provider,
            val page: Int,
            val perPage: Int,
            val filters: SearchFilters,
        )

        val searchCalls = mutableListOf<SearchCall>()
        var handler: suspend (SearchCall) -> AppResult<AnimePage> =
            { AppResult.Success(AnimePage(emptyList(), it.page, hasNextPage = false)) }
        var genreList: List<String> = listOf("Action", "Drama", "Fantasy", "Sci-Fi")

        override fun observeAnime(animeId: Long): Flow<Anime?> = flowOf(null)
        override suspend fun getAnime(animeId: Long): Anime? = null
        override suspend fun findLocalByProviderId(provider: Provider, remoteId: String): Anime? = null

        override suspend fun search(query: String, provider: Provider, page: Int, perPage: Int): AppResult<AnimePage> =
            search(query, provider, page, perPage, SearchFilters.Default)

        override suspend fun search(
            query: String,
            provider: Provider,
            page: Int,
            perPage: Int,
            filters: SearchFilters,
        ): AppResult<AnimePage> {
            val call = SearchCall(query, provider, page, perPage, filters)
            searchCalls += call
            return handler(call)
        }

        override suspend fun details(provider: Provider, remoteId: String): AppResult<Anime> =
            AppResult.Failure(AppError.NotFound())

        override suspend fun refreshAnime(animeId: Long): AppResult<Anime> =
            AppResult.Failure(AppError.NotFound())

        override suspend fun trending(provider: Provider, page: Int, perPage: Int): AppResult<AnimePage> =
            AppResult.Success(AnimePage(emptyList(), page, hasNextPage = false))

        override suspend fun popular(provider: Provider, page: Int, perPage: Int): AppResult<AnimePage> =
            AppResult.Success(AnimePage(emptyList(), page, hasNextPage = false))

        override suspend fun seasonal(
            provider: Provider,
            year: Int,
            season: AnimeSeason,
            page: Int,
            perPage: Int,
        ): AppResult<AnimePage> = AppResult.Success(AnimePage(emptyList(), page, hasNextPage = false))

        override suspend fun genres(provider: Provider): AppResult<List<String>> = AppResult.Success(genreList)

        override suspend fun tags(provider: Provider): AppResult<List<String>> = AppResult.Success(emptyList())
    }

    /** Only the observation flows are reached by SearchViewModel; mutations fail loudly if called. */
    private class FakeLibraryRepository : LibraryRepository {
        override fun observeLibrary(query: LibraryQuery): Flow<List<LibraryItem>> = flowOf(emptyList())
        override fun observeEntry(animeId: Long): Flow<LibraryEntry?> = flowOf(null)
        override suspend fun getEntry(animeId: Long): LibraryEntry? = null
        override suspend fun getAllEntries(): List<LibraryEntry> = emptyList()
        override suspend fun getTombstones(): List<LibraryTombstone> = emptyList()
        override fun observeEpisodeProgress(animeId: Long): Flow<List<EpisodeProgress>> = flowOf(emptyList())

        override suspend fun addAnime(
            anime: Anime,
            status: TrackingStatus,
            currentEpisode: Int,
            rating: Double?,
            startDate: LocalDate?,
            finishDate: LocalDate?,
            notes: String,
            isFavourite: Boolean,
        ): AppResult<LibraryEntry> = unsupported()

        override suspend fun removeAnime(animeId: Long): AppResult<Unit> = unsupported()
        override suspend fun updateStatus(animeId: Long, status: TrackingStatus): AppResult<LibraryEntry> = unsupported()
        override suspend fun setProgress(animeId: Long, episode: Int, autoComplete: Boolean): AppResult<LibraryEntry> =
            unsupported()
        override suspend fun incrementEpisode(animeId: Long): AppResult<LibraryEntry> = unsupported()
        override suspend fun decrementEpisode(animeId: Long): AppResult<LibraryEntry> = unsupported()
        override suspend fun updateRating(animeId: Long, rating: Double?): AppResult<LibraryEntry> = unsupported()
        override suspend fun setFavourite(animeId: Long, isFavourite: Boolean): AppResult<LibraryEntry> = unsupported()
        override suspend fun toggleFavourite(animeId: Long): AppResult<LibraryEntry> = unsupported()
        override suspend fun updateDates(animeId: Long, startDate: LocalDate?, finishDate: LocalDate?): AppResult<LibraryEntry> =
            unsupported()
        override suspend fun updateNotes(animeId: Long, notes: String): AppResult<LibraryEntry> = unsupported()

        private fun <T> unsupported(): AppResult<T> = AppResult.Failure(AppError.Unknown("Unexpected library mutation in search test"))
    }
}
