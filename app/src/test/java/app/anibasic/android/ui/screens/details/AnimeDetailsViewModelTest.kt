package app.anibasic.android.ui.screens.details

import android.content.ContextWrapper
import androidx.lifecycle.SavedStateHandle
import app.anibasic.android.core.AppError
import app.anibasic.android.core.AppResult
import app.anibasic.android.data.local.dao.UserPreferencesDao
import app.anibasic.android.data.local.datastore.KeyValueStore
import app.anibasic.android.data.local.entity.UserPreferencesEntity
import app.anibasic.android.data.repository.PreferencesRepositoryImpl
import app.anibasic.android.domain.artwork.ResolvedArtwork
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimePage
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.CreditKind
import app.anibasic.android.domain.model.CreditProfile
import app.anibasic.android.domain.model.EpisodeProgress
import app.anibasic.android.domain.model.LibraryEntry
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.LibraryTombstone
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.RelatedAnime
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.repository.AnimeRepository
import app.anibasic.android.domain.repository.ArtworkRepository
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.usecase.AddToLibraryUseCase
import app.anibasic.android.domain.usecase.ResolveArtworkUseCase
import app.anibasic.android.domain.usecase.UpdateEpisodeProgressUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class AnimeDetailsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ------------------------------------------------------------------ initial load

    @Test
    fun `initial load refreshes with the trailer preference and exposes the anime`() = runTest(testDispatcher) {
        val f = newFixture()
        val state = f.vm.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
        assertEquals(7L, state.anime?.id)
        assertEquals("Sousou no Frieren", state.anime?.preferredTitle)
        assertTrue(state.showTrailers)
        assertEquals(listOf(7L to true), f.animeRepo.refreshCalls)
        assertEquals(listOf(7L), f.artworkRepo.resolveCalls)
    }

    @Test
    fun `missing anime id fails fast without touching the provider`() = runTest(testDispatcher) {
        val f = newFixture(animeId = 0L, anime = null)
        val state = f.vm.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Invalid anime identifier.", state.errorMessage)
        assertNull(state.anime)
        assertTrue(f.animeRepo.refreshCalls.isEmpty())
        assertTrue(f.artworkRepo.resolveCalls.isEmpty())
    }

    @Test
    fun `first load failure surfaces the error and retry recovers`() = runTest(testDispatcher) {
        var fail = true
        val f = newFixture(anime = null) {
            refreshHandler = { _, _ ->
                if (fail) {
                    AppResult.Failure(AppError.Network(detail = "offline"))
                } else {
                    val loaded = sampleAnime()
                    animeFlow.value = loaded
                    AppResult.Success(loaded)
                }
            }
        }
        val failed = f.vm.uiState.value
        assertNull(failed.anime)
        assertFalse(failed.isLoading)
        assertEquals("offline", failed.errorMessage)

        fail = false
        f.vm.retry()
        advanceUntilIdle()
        val recovered = f.vm.uiState.value
        assertEquals(7L, recovered.anime?.id)
        assertNull(recovered.errorMessage)
        assertFalse(recovered.isLoading)
        assertEquals(2, f.animeRepo.refreshCalls.size)
        assertEquals(2, f.artworkRepo.resolveCalls.size)
    }

    // ------------------------------------------------------------------ trailer preference

    @Test
    fun `disabling trailers skips trailer metadata for refresh and related details`() = runTest(testDispatcher) {
        val f = newFixture(showTrailers = false) {
            detailsHandler = { _, remoteId, _ ->
                AppResult.Success(
                    sampleAnime(id = 99L, anilistId = remoteId.toIntOrNull(), episodes = 12)
                        .copy(title = "Frieren Season 2"),
                )
            }
        }
        assertEquals(listOf(7L to false), f.animeRepo.refreshCalls)
        assertFalse(f.vm.uiState.value.showTrailers)

        f.vm.openRelated(RelatedAnime(relationType = "SEQUEL", anilistId = 160000, title = "Frieren Season 2"))
        advanceUntilIdle()
        assertEquals(listOf(Triple(Provider.ANILIST, "160000", false)), f.animeRepo.detailsCalls)
        assertEquals(99L, f.vm.uiState.value.relatedTargetId)
        assertFalse(f.vm.uiState.value.relatedLoading)
        assertNull(f.vm.uiState.value.statusMessage)
    }

    @Test
    fun `enabling trailers keeps trailer metadata enabled for related details`() = runTest(testDispatcher) {
        val f = newFixture {
            detailsHandler = { _, remoteId, _ ->
                AppResult.Success(sampleAnime(id = 99L, anilistId = remoteId.toIntOrNull(), episodes = 12))
            }
        }
        f.vm.openRelated(RelatedAnime(relationType = "SEQUEL", anilistId = 160000, title = "Frieren Season 2"))
        advanceUntilIdle()
        assertEquals(listOf(Triple(Provider.ANILIST, "160000", true)), f.animeRepo.detailsCalls)
        assertEquals(99L, f.vm.uiState.value.relatedTargetId)
    }

    // ------------------------------------------------------------------ related titles

    @Test
    fun `opening a related title reuses the cached local record`() = runTest(testDispatcher) {
        val f = newFixture()
        f.animeRepo.localByRemoteId["160000"] = sampleAnime(id = 55L, anilistId = 160000, episodes = 12)
        f.vm.openRelated(RelatedAnime(relationType = "SEQUEL", anilistId = 160000, title = "Frieren Season 2"))
        advanceUntilIdle()
        assertTrue(f.animeRepo.detailsCalls.isEmpty())
        assertEquals(listOf(Provider.ANILIST to "160000"), f.animeRepo.findLocalCalls)
        assertEquals(55L, f.vm.uiState.value.relatedTargetId)
        assertFalse(f.vm.uiState.value.relatedLoading)

        f.vm.consumeRelatedTarget()
        advanceUntilIdle()
        assertNull(f.vm.uiState.value.relatedTargetId)
    }

    @Test
    fun `failed related lookup surfaces a message and never navigates`() = runTest(testDispatcher) {
        val f = newFixture {
            detailsHandler = { _, _, _ -> AppResult.Failure(AppError.Network(detail = "offline")) }
        }
        f.vm.openRelated(RelatedAnime(relationType = "SEQUEL", anilistId = 160000, title = "Frieren Season 2"))
        advanceUntilIdle()
        assertEquals("Couldn't open \"Frieren Season 2\": offline", f.vm.uiState.value.statusMessage)
        assertNull(f.vm.uiState.value.relatedTargetId)
        assertFalse(f.vm.uiState.value.relatedLoading)

        f.vm.clearStatusMessage()
        advanceUntilIdle()
        assertNull(f.vm.uiState.value.statusMessage)
    }

    @Test
    fun `related titles without an AniList id are ignored and repeat taps do not double fetch`() = runTest(testDispatcher) {
        val gate = CompletableDeferred<AppResult<Anime>>()
        val f = newFixture { detailsHandler = { _, _, _ -> gate.await() } }
        f.vm.openRelated(RelatedAnime(relationType = "SEQUEL", anilistId = null, title = "No provider id"))
        advanceUntilIdle()
        assertTrue(f.animeRepo.findLocalCalls.isEmpty())
        assertNull(f.vm.uiState.value.relatedTargetId)
        assertFalse(f.vm.uiState.value.relatedLoading)

        val related = RelatedAnime(relationType = "SEQUEL", anilistId = 160000, title = "Frieren Season 2")
        f.vm.openRelated(related)
        runCurrent()
        assertTrue(f.vm.uiState.value.relatedLoading)
        f.vm.openRelated(related) // second tap while the first request is still in flight
        runCurrent()
        assertEquals(1, f.animeRepo.findLocalCalls.size)
        assertEquals(1, f.animeRepo.detailsCalls.size)

        gate.complete(AppResult.Success(sampleAnime(id = 99L, anilistId = 160000, episodes = 12)))
        advanceUntilIdle()
        assertEquals(99L, f.vm.uiState.value.relatedTargetId)
        assertFalse(f.vm.uiState.value.relatedLoading)
    }

    // ------------------------------------------------------------------ numeric episode entry

    @Test
    fun `setEpisode clamps to the library total first and then to the anime episode count`() = runTest(testDispatcher) {
        val f = newFixture()
        // The library entry total (24) takes priority over the anime episode count (28).
        f.libraryRepo.entryFlow.value = entry(total = 24)
        advanceUntilIdle()
        f.vm.setEpisode(50)
        f.vm.setEpisode(-3)
        advanceUntilIdle()
        assertEquals(listOf(7L to 24, 7L to 0), f.libraryRepo.progressCalls)

        // Without a library total the anime episode count applies.
        f.libraryRepo.entryFlow.value = entry(total = null)
        advanceUntilIdle()
        f.vm.setEpisode(100)
        f.vm.setEpisode(12)
        advanceUntilIdle()
        assertEquals(listOf(7L to 24, 7L to 0, 7L to 28, 7L to 12), f.libraryRepo.progressCalls)
    }

    @Test
    fun `setEpisode accepts large and zero values when the episode total is unknown`() = runTest(testDispatcher) {
        val f = newFixture(anime = sampleAnime(episodes = null))
        f.vm.setEpisode(5000)
        f.vm.setEpisode(-1)
        f.vm.setEpisode(0)
        advanceUntilIdle()
        assertEquals(listOf(7L to 5000, 7L to 0, 7L to 0), f.libraryRepo.progressCalls)
        assertNull(f.vm.uiState.value.statusMessage)
    }

    @Test
    fun `episode step buttons delegate to progress use cases and failures become a status message`() = runTest(testDispatcher) {
        val f = newFixture()
        f.vm.incrementEpisode()
        f.vm.decrementEpisode()
        advanceUntilIdle()
        assertEquals(listOf(7L), f.libraryRepo.incrementCalls)
        assertEquals(listOf(7L), f.libraryRepo.decrementCalls)
        assertNull(f.vm.uiState.value.statusMessage)

        f.libraryRepo.progressResult =
            AppResult.Failure(AppError.Conflict(Provider.ANILIST, "This entry changed elsewhere. Refresh and try again."))
        f.vm.setEpisode(5)
        advanceUntilIdle()
        assertEquals("This entry changed elsewhere. Refresh and try again.", f.vm.uiState.value.statusMessage)

        f.vm.clearStatusMessage()
        advanceUntilIdle()
        assertNull(f.vm.uiState.value.statusMessage)
    }

    // ------------------------------------------------------------------ library mutations

    @Test
    fun `status changes add a new library entry and update an existing one`() = runTest(testDispatcher) {
        val f = newFixture()
        f.vm.addOrUpdateStatus(TrackingStatus.WATCHING)
        advanceUntilIdle()
        assertEquals(1, f.libraryRepo.addCalls.size)
        assertEquals(7L, f.libraryRepo.addCalls.single().first.id)
        assertEquals(TrackingStatus.WATCHING, f.libraryRepo.addCalls.single().second)
        assertTrue(f.libraryRepo.statusCalls.isEmpty())

        f.libraryRepo.entryFlow.value = entry(status = TrackingStatus.WATCHING)
        advanceUntilIdle()
        f.vm.addOrUpdateStatus(TrackingStatus.COMPLETED)
        advanceUntilIdle()
        assertEquals(listOf(7L to TrackingStatus.COMPLETED), f.libraryRepo.statusCalls)
        assertEquals(1, f.libraryRepo.addCalls.size)
    }

    @Test
    fun `rating, favourite, notes and removal delegate to the library repository`() = runTest(testDispatcher) {
        val f = newFixture()
        f.vm.updateRating(8.5)
        f.vm.toggleFavourite()
        f.vm.updateNotes("Rewatch in winter")
        f.vm.updateRating(null)
        f.vm.removeFromLibrary()
        advanceUntilIdle()
        assertEquals(listOf(7L to 8.5, 7L to null), f.libraryRepo.ratingCalls)
        assertEquals(1, f.libraryRepo.toggleFavouriteCalls)
        assertEquals(listOf(7L to "Rewatch in winter"), f.libraryRepo.notesCalls)
        assertEquals(listOf(7L), f.libraryRepo.removeCalls)
    }

    // ------------------------------------------------------------------ credit profiles

    @Test
    fun `opening a credit loads its provider profile once and caches it for the session`() = runTest(testDispatcher) {
        val f = newFixture()
        val staff = CreditInfo(name = "Atsumi Tanezaki", role = "Voice Actor", kind = CreditKind.STAFF, remoteId = 20)
        f.vm.openCreditProfile(staff)
        assertTrue(f.vm.creditProfile.value.isLoading)
        assertEquals(CreditKind.STAFF, f.vm.creditProfile.value.kind)
        assertEquals(20, f.vm.creditProfile.value.remoteId)
        advanceUntilIdle()
        val loaded = f.vm.creditProfile.value
        assertFalse(loaded.isLoading)
        assertEquals("Provider 20", loaded.profile?.name)
        assertNull(loaded.errorMessage)
        assertEquals(listOf(CreditKind.STAFF to 20), f.animeRepo.creditCalls)

        // Closing resets the sheet state; reopening the same credit is instant and offline.
        f.vm.closeCreditProfile()
        assertEquals(CreditProfileUiState(), f.vm.creditProfile.value)
        f.vm.openCreditProfile(staff)
        val cached = f.vm.creditProfile.value
        assertFalse(cached.isLoading)
        assertEquals(CreditKind.STAFF, cached.kind)
        assertEquals("Provider 20", cached.profile?.name)
        advanceUntilIdle()
        assertEquals(1, f.animeRepo.creditCalls.size)
    }

    @Test
    fun `credits without a provider identity reset the profile state instead of requesting`() = runTest(testDispatcher) {
        val f = newFixture()
        f.vm.openCreditProfile(CreditInfo(name = "Atsumi Tanezaki", role = "Voice Actor", kind = CreditKind.STAFF, remoteId = 20))
        advanceUntilIdle()
        assertEquals("Provider 20", f.vm.creditProfile.value.profile?.name)

        // Old cached details without ids, or a zero id, show only the local summary.
        f.vm.openCreditProfile(CreditInfo(name = "Old Cache Credit", role = "Director"))
        assertEquals(CreditProfileUiState(), f.vm.creditProfile.value)
        f.vm.openCreditProfile(CreditInfo(name = "Zero Id", role = "Director", kind = CreditKind.STAFF, remoteId = 0))
        assertEquals(CreditProfileUiState(), f.vm.creditProfile.value)
        advanceUntilIdle()
        assertEquals(1, f.animeRepo.creditCalls.size)
    }

    @Test
    fun `failed credit profile shows the provider message and can be retried`() = runTest(testDispatcher) {
        var fail = true
        val f = newFixture {
            creditHandler = { kind, id ->
                if (fail) {
                    AppResult.Failure(AppError.NotFound(Provider.ANILIST, "That studio profile could not be found."))
                } else {
                    AppResult.Success(CreditProfile(kind = kind, remoteId = id, name = "Studio $id"))
                }
            }
        }
        val studio = CreditInfo(name = "Madhouse", role = "Studio", kind = CreditKind.STUDIO, remoteId = 43)
        f.vm.openCreditProfile(studio)
        advanceUntilIdle()
        val failed = f.vm.creditProfile.value
        assertFalse(failed.isLoading)
        assertNull(failed.profile)
        assertEquals("That studio profile could not be found.", failed.errorMessage)
        assertEquals(CreditKind.STUDIO, failed.kind)
        assertEquals(43, failed.remoteId)

        fail = false
        f.vm.retryCreditProfile()
        assertTrue("retry shows the loading state immediately", f.vm.creditProfile.value.isLoading)
        assertNull(f.vm.creditProfile.value.errorMessage)
        advanceUntilIdle()
        val retried = f.vm.creditProfile.value
        assertFalse(retried.isLoading)
        assertEquals("Studio 43", retried.profile?.name)
        assertNull(retried.errorMessage)
        assertEquals(listOf(CreditKind.STUDIO to 43, CreditKind.STUDIO to 43), f.animeRepo.creditCalls)
    }

    @Test
    fun `retry is ignored while loading and without an active credit`() = runTest(testDispatcher) {
        val gate = CompletableDeferred<AppResult<CreditProfile>>()
        val f = newFixture { creditHandler = { _, _ -> gate.await() } }

        f.vm.retryCreditProfile() // nothing open yet
        runCurrent()
        assertTrue(f.animeRepo.creditCalls.isEmpty())

        f.vm.openCreditProfile(CreditInfo(name = "Atsumi Tanezaki", role = "Voice Actor", kind = CreditKind.STAFF, remoteId = 20))
        runCurrent()
        assertTrue(f.vm.creditProfile.value.isLoading)
        f.vm.retryCreditProfile() // already in flight: must not start a second request
        runCurrent()
        assertEquals(1, f.animeRepo.creditCalls.size)

        gate.complete(AppResult.Success(CreditProfile(kind = CreditKind.STAFF, remoteId = 20, name = "Provider 20")))
        advanceUntilIdle()
        assertEquals("Provider 20", f.vm.creditProfile.value.profile?.name)
        assertFalse(f.vm.creditProfile.value.isLoading)
    }

    @Test
    fun `a late profile answer for a replaced credit is cached but never shown under the new credit`() = runTest(testDispatcher) {
        val slow = CompletableDeferred<AppResult<CreditProfile>>()
        val f = newFixture {
            creditHandler = { kind, id ->
                if (id == 20) {
                    slow.await()
                } else {
                    AppResult.Success(CreditProfile(kind = kind, remoteId = id, name = "Studio $id"))
                }
            }
        }
        val staff = CreditInfo(name = "Voice Actor", role = "Voice Actor", kind = CreditKind.STAFF, remoteId = 20)
        f.vm.openCreditProfile(staff)
        runCurrent()
        assertTrue(f.vm.creditProfile.value.isLoading)

        // The viewer closes the first sheet and opens a different credit before the slow answer lands.
        f.vm.closeCreditProfile()
        f.vm.openCreditProfile(CreditInfo(name = "Madhouse", role = "Studio", kind = CreditKind.STUDIO, remoteId = 43))
        advanceUntilIdle()
        assertEquals("Studio 43", f.vm.creditProfile.value.profile?.name)
        assertEquals(43, f.vm.creditProfile.value.remoteId)

        // The abandoned staff request finally answers: it must not replace the studio on screen.
        slow.complete(AppResult.Success(CreditProfile(kind = CreditKind.STAFF, remoteId = 20, name = "Provider 20")))
        advanceUntilIdle()
        val shown = f.vm.creditProfile.value
        assertEquals(CreditKind.STUDIO, shown.kind)
        assertEquals(43, shown.remoteId)
        assertEquals("Studio 43", shown.profile?.name)

        // It was cached, though: reopening the staff credit is instant with no new call.
        f.vm.openCreditProfile(staff)
        val cached = f.vm.creditProfile.value
        assertEquals(CreditKind.STAFF, cached.kind)
        assertEquals(20, cached.remoteId)
        assertFalse(cached.isLoading)
        assertEquals("Provider 20", cached.profile?.name)
        advanceUntilIdle()
        assertEquals(listOf(CreditKind.STAFF to 20, CreditKind.STUDIO to 43), f.animeRepo.creditCalls)
    }

    // ------------------------------------------------------------------ fixture & fakes

    private class Fixture(
        val vm: AnimeDetailsViewModel,
        val animeRepo: FakeAnimeRepository,
        val libraryRepo: FakeLibraryRepository,
        val artworkRepo: FakeArtworkRepository,
    )

    private suspend fun TestScope.newFixture(
        animeId: Long = 7L,
        anime: Anime? = sampleAnime(),
        showTrailers: Boolean = true,
        configure: FakeAnimeRepository.() -> Unit = {},
    ): Fixture {
        val prefsRepo = PreferencesRepositoryImpl(FakePrefsDao(), InMemoryKeyValueStore())
        if (!showTrailers) {
            prefsRepo.update { it.copy(showTrailers = false) }
        }
        val animeRepo = FakeAnimeRepository()
        if (anime != null) animeRepo.animeFlow.value = anime
        animeRepo.apply(configure)
        val libraryRepo = FakeLibraryRepository()
        val artworkRepo = FakeArtworkRepository()
        val vm = AnimeDetailsViewModel(
            savedStateHandle = SavedStateHandle(mapOf("animeId" to animeId)),
            // Never dereferenced: the sample anime has no IMDb id and artwork resolution returns no poster.
            context = ContextWrapper(null),
            animeRepository = animeRepo,
            libraryRepository = libraryRepo,
            addToLibrary = AddToLibraryUseCase(libraryRepo),
            updateEpisodeProgress = UpdateEpisodeProgressUseCase(libraryRepo),
            resolveArtwork = ResolveArtworkUseCase(artworkRepo),
            preferencesRepository = prefsRepo,
        )
        // uiState is WhileSubscribed: keep a collector alive for the whole test.
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()
        return Fixture(vm, animeRepo, libraryRepo, artworkRepo)
    }

    private fun sampleAnime(
        id: Long = 7L,
        anilistId: Int? = 154587,
        episodes: Int? = 28,
    ) = Anime(
        id = id,
        anilistId = anilistId,
        title = "Sousou no Frieren",
        episodeCount = episodes,
        sourceProvider = Provider.ANILIST,
    )

    private fun entry(
        animeId: Long = 7L,
        episode: Int = 0,
        total: Int? = null,
        status: TrackingStatus = TrackingStatus.WATCHING,
    ) = LibraryEntry(animeId = animeId, status = status, currentEpisode = episode, totalEpisodes = total)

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
        val animeFlow = MutableStateFlow<Anime?>(null)
        val refreshCalls = mutableListOf<Pair<Long, Boolean>>()
        val detailsCalls = mutableListOf<Triple<Provider, String, Boolean>>()
        val findLocalCalls = mutableListOf<Pair<Provider, String>>()
        val creditCalls = mutableListOf<Pair<CreditKind, Int>>()
        val localByRemoteId = mutableMapOf<String, Anime>()

        var refreshHandler: suspend (Long, Boolean) -> AppResult<Anime> = { _, _ ->
            animeFlow.value?.let { AppResult.Success(it) } ?: AppResult.Failure(AppError.NotFound())
        }
        var detailsHandler: suspend (Provider, String, Boolean) -> AppResult<Anime> = { _, _, _ ->
            AppResult.Failure(AppError.NotFound())
        }
        var creditHandler: suspend (CreditKind, Int) -> AppResult<CreditProfile> = { kind, id ->
            AppResult.Success(CreditProfile(kind = kind, remoteId = id, name = "Provider $id"))
        }

        override fun observeAnime(animeId: Long): Flow<Anime?> = animeFlow
        override suspend fun getAnime(animeId: Long): Anime? = animeFlow.value

        override suspend fun findLocalByProviderId(provider: Provider, remoteId: String): Anime? {
            findLocalCalls += provider to remoteId
            return localByRemoteId[remoteId]
        }

        override suspend fun search(query: String, provider: Provider, page: Int, perPage: Int): AppResult<AnimePage> =
            unsupported()

        override suspend fun details(provider: Provider, remoteId: String): AppResult<Anime> =
            details(provider, remoteId, includeTrailers = true)

        override suspend fun details(provider: Provider, remoteId: String, includeTrailers: Boolean): AppResult<Anime> {
            detailsCalls += Triple(provider, remoteId, includeTrailers)
            return detailsHandler(provider, remoteId, includeTrailers)
        }

        override suspend fun refreshAnime(animeId: Long): AppResult<Anime> = refreshAnime(animeId, includeTrailers = true)

        override suspend fun refreshAnime(animeId: Long, includeTrailers: Boolean): AppResult<Anime> {
            refreshCalls += animeId to includeTrailers
            return refreshHandler(animeId, includeTrailers)
        }

        override suspend fun trending(provider: Provider, page: Int, perPage: Int): AppResult<AnimePage> = unsupported()
        override suspend fun popular(provider: Provider, page: Int, perPage: Int): AppResult<AnimePage> = unsupported()

        override suspend fun seasonal(
            provider: Provider,
            year: Int,
            season: AnimeSeason,
            page: Int,
            perPage: Int,
        ): AppResult<AnimePage> = unsupported()

        override suspend fun genres(provider: Provider): AppResult<List<String>> = unsupported()
        override suspend fun tags(provider: Provider): AppResult<List<String>> = unsupported()

        override suspend fun creditProfile(kind: CreditKind, remoteId: Int): AppResult<CreditProfile> {
            creditCalls += kind to remoteId
            return creditHandler(kind, remoteId)
        }

        private fun <T> unsupported(): AppResult<T> =
            AppResult.Failure(AppError.Unknown("Unexpected catalog call in details test"))
    }

    private class FakeLibraryRepository : LibraryRepository {
        val entryFlow = MutableStateFlow<LibraryEntry?>(null)
        val addCalls = mutableListOf<Pair<Anime, TrackingStatus>>()
        val statusCalls = mutableListOf<Pair<Long, TrackingStatus>>()
        val progressCalls = mutableListOf<Pair<Long, Int>>()
        val incrementCalls = mutableListOf<Long>()
        val decrementCalls = mutableListOf<Long>()
        val removeCalls = mutableListOf<Long>()
        val ratingCalls = mutableListOf<Pair<Long, Double?>>()
        val notesCalls = mutableListOf<Pair<Long, String>>()
        var toggleFavouriteCalls = 0

        /** When null the fake answers Success; set it to force a failure for progress writes. */
        var progressResult: AppResult<LibraryEntry>? = null

        override fun observeLibrary(query: LibraryQuery): Flow<List<LibraryItem>> = flowOf(emptyList())
        override fun observeEntry(animeId: Long): Flow<LibraryEntry?> = entryFlow
        override suspend fun getEntry(animeId: Long): LibraryEntry? = entryFlow.value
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
        ): AppResult<LibraryEntry> {
            addCalls += anime to status
            return ok()
        }

        override suspend fun removeAnime(animeId: Long): AppResult<Unit> {
            removeCalls += animeId
            return AppResult.Success(Unit)
        }

        override suspend fun updateStatus(animeId: Long, status: TrackingStatus): AppResult<LibraryEntry> {
            statusCalls += animeId to status
            return ok()
        }

        override suspend fun setProgress(animeId: Long, episode: Int, autoComplete: Boolean): AppResult<LibraryEntry> {
            progressCalls += animeId to episode
            return ok()
        }

        override suspend fun incrementEpisode(animeId: Long): AppResult<LibraryEntry> {
            incrementCalls += animeId
            return ok()
        }

        override suspend fun decrementEpisode(animeId: Long): AppResult<LibraryEntry> {
            decrementCalls += animeId
            return ok()
        }

        override suspend fun updateRating(animeId: Long, rating: Double?): AppResult<LibraryEntry> {
            ratingCalls += animeId to rating
            return ok()
        }

        override suspend fun setFavourite(animeId: Long, isFavourite: Boolean): AppResult<LibraryEntry> = ok()

        override suspend fun toggleFavourite(animeId: Long): AppResult<LibraryEntry> {
            toggleFavouriteCalls += 1
            return ok()
        }

        override suspend fun updateDates(animeId: Long, startDate: LocalDate?, finishDate: LocalDate?): AppResult<LibraryEntry> =
            ok()

        override suspend fun updateNotes(animeId: Long, notes: String): AppResult<LibraryEntry> {
            notesCalls += animeId to notes
            return ok()
        }

        private fun ok(): AppResult<LibraryEntry> =
            progressResult ?: AppResult.Success(LibraryEntry(animeId = 7L, status = TrackingStatus.WATCHING))
    }

    private class FakeArtworkRepository : ArtworkRepository {
        val resolveCalls = mutableListOf<Long>()

        override suspend fun resolve(animeId: Long, forceRefresh: Boolean): AppResult<ResolvedArtwork> {
            resolveCalls += animeId
            // No poster means the details view-model never needs the image loader or a Context.
            return AppResult.Success(ResolvedArtwork(animeId = animeId, poster = null, banner = null))
        }

        override fun observeArtwork(animeId: Long): Flow<ResolvedArtwork?> = flowOf(null)
        override suspend fun invalidate(animeId: Long) {}
    }
}
