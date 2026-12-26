package app.anibasic.android.ui.screens.recommendations

import app.anibasic.android.core.AppError
import app.anibasic.android.core.AppResult
import app.anibasic.android.domain.model.AnimePage
import app.anibasic.android.domain.model.AnimeCollection
import app.anibasic.android.domain.model.CollectionAnime
import app.anibasic.android.domain.model.RecommendationFeedbackAction
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.usecase.AddToLibraryUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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

@OptIn(ExperimentalCoroutinesApi::class)
class RecommendationsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(
        phase3: FakeRecommendationsPhase3Repository = FakeRecommendationsPhase3Repository(),
        animeRepository: FakeRecommendationsAnimeRepository = FakeRecommendationsAnimeRepository(),
        libraryRepository: FakeRecommendationsLibraryRepository = FakeRecommendationsLibraryRepository(),
        preferencesRepository: FakeRecommendationsPreferencesRepository = FakeRecommendationsPreferencesRepository(),
    ): RecommendationsViewModel = RecommendationsViewModel(
        phase3Repository = phase3,
        animeRepository = animeRepository,
        libraryRepository = libraryRepository,
        preferencesRepository = preferencesRepository,
        addToLibrary = AddToLibraryUseCase(libraryRepository),
    )

    private fun liveCatalog(vararg titles: String): FakeRecommendationsAnimeRepository =
        FakeRecommendationsAnimeRepository().apply {
            trendingResult = AppResult.Success(
                AnimePage(
                    items = titles.mapIndexed { index, title -> recommendationsAnime(100L + index, title) },
                    page = 1,
                    hasNextPage = false,
                ),
            )
        }

    private fun collection(id: Long, name: String, count: Int = 0) = AnimeCollection(
        id = id,
        name = name,
        items = List(count) { index -> CollectionAnime(animeId = 900L + index, title = "Saved $index") },
    )

    @Test
    fun initialLoadShowsBusyStateOnlyWhileFetchIsInFlight() = runTest(testDispatcher) {
        val gate = CompletableDeferred<Unit>()
        val animeRepository = liveCatalog("Frieren").apply { trendingGate = gate }
        val viewModel = createViewModel(animeRepository = animeRepository)

        assertTrue(viewModel.uiState.value.isRefreshing)
        assertTrue(viewModel.uiState.value.isLoading)
        runCurrent()
        assertTrue(viewModel.uiState.value.isRefreshing)
        assertTrue(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.sections.isEmpty())

        gate.complete(Unit)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isRefreshing)
        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.sections.isNotEmpty())
        assertNull(viewModel.uiState.value.message)
        assertEquals(1, animeRepository.trendingCalls)
    }

    @Test
    fun manualRefreshKeepsContentVisiblePreventsDuplicatesAndResetsOnSuccess() = runTest(testDispatcher) {
        val animeRepository = liveCatalog("Frieren")
        val viewModel = createViewModel(animeRepository = animeRepository)
        advanceUntilIdle()
        val sectionsBefore = viewModel.uiState.value.sections
        assertTrue(sectionsBefore.isNotEmpty())
        assertEquals(1, animeRepository.trendingCalls)

        val gate = CompletableDeferred<Unit>()
        animeRepository.trendingGate = gate
        viewModel.refresh()

        assertTrue(viewModel.uiState.value.isRefreshing)
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(sectionsBefore, viewModel.uiState.value.sections)

        viewModel.refresh()
        runCurrent()
        assertTrue(viewModel.uiState.value.isRefreshing)
        assertEquals(2, animeRepository.trendingCalls)

        gate.complete(Unit)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isRefreshing)
        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.sections.isNotEmpty())
        assertEquals(2, animeRepository.trendingCalls)
    }

    @Test
    fun refreshFailureResetsBusyAndReportsRealProviderError() = runTest(testDispatcher) {
        val animeRepository = FakeRecommendationsAnimeRepository().apply {
            val failure: AppResult<AnimePage> = AppResult.Failure(AppError.Network(detail = "offline"))
            trendingResult = failure
            popularResult = failure
            seasonalResult = failure
        }
        val viewModel = createViewModel(animeRepository = animeRepository)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isRefreshing)
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals("Couldn't load picks: offline", viewModel.uiState.value.message)
    }

    @Test
    fun refreshUnexpectedFailureClearsBusyAndReportsError() = runTest(testDispatcher) {
        val animeRepository = FakeRecommendationsAnimeRepository().apply {
            trendingFailure = IllegalStateException("boom")
        }
        val viewModel = createViewModel(animeRepository = animeRepository)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isRefreshing)
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals("Couldn't load picks: boom", viewModel.uiState.value.message)
        assertTrue(viewModel.uiState.value.sections.isEmpty())
    }

    @Test
    fun refreshCancellationClearsBusyWithoutUserVisibleError() = runTest(testDispatcher) {
        val animeRepository = FakeRecommendationsAnimeRepository().apply {
            trendingFailure = CancellationException("cancelled")
        }
        val viewModel = createViewModel(animeRepository = animeRepository)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isRefreshing)
        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.message)
        assertTrue(viewModel.uiState.value.sections.isEmpty())
    }

    @Test
    fun pickerOpensWithCandidateAndNoError() = runTest(testDispatcher) {
        val phase3 = FakeRecommendationsPhase3Repository().apply {
            collectionsFlow.value = listOf(collection(1L, "Favourites"), collection(2L, "Watchlist", count = 2))
        }
        val viewModel = createViewModel(phase3 = phase3)
        advanceUntilIdle()
        val anime = recommendationsAnime(501, "Frieren")

        viewModel.requestAddToCollection(anime)

        assertEquals(anime, viewModel.uiState.value.pendingCollectionAnime)
        assertNull(viewModel.uiState.value.pickerError)
        assertNull(viewModel.uiState.value.message)
        assertEquals(listOf("Favourites", "Watchlist"), viewModel.uiState.value.collections.map { it.name })
    }

    @Test
    fun failedAddKeepsPickerCandidateAndErrorInsidePickerStateWithoutScreenMessage() = runTest(testDispatcher) {
        val phase3 = FakeRecommendationsPhase3Repository().apply {
            collectionsFlow.value = listOf(collection(1L, "Favourites"))
            failAdd = true
        }
        val viewModel = createViewModel(phase3 = phase3)
        advanceUntilIdle()
        val anime = recommendationsAnime(501, "Frieren")
        viewModel.requestAddToCollection(anime)

        viewModel.addToCollection(1L)
        advanceUntilIdle()

        assertEquals(anime, viewModel.uiState.value.pendingCollectionAnime)
        assertEquals("Couldn't add Frieren to Favourites. Try again.", viewModel.uiState.value.pickerError)
        assertNull(viewModel.uiState.value.message)
        val call = phase3.added.single()
        assertEquals(1L, call.first)
        assertEquals(CollectionAnime.from(anime), call.second)
    }

    @Test
    fun retryAfterFailureRepeatsSameCollectionAndCandidateThenClosesPicker() = runTest(testDispatcher) {
        val phase3 = FakeRecommendationsPhase3Repository().apply {
            collectionsFlow.value = listOf(collection(1L, "Favourites"), collection(2L, "Watchlist"))
            failAdd = true
        }
        val viewModel = createViewModel(phase3 = phase3)
        advanceUntilIdle()
        val anime = recommendationsAnime(501, "Frieren")
        viewModel.requestAddToCollection(anime)
        viewModel.addToCollection(1L)
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.pickerError)

        phase3.failAdd = false
        phase3.addResult = true
        viewModel.retryAddToCollection()
        advanceUntilIdle()

        assertEquals(2, phase3.added.size)
        assertTrue(phase3.added.all { it.first == 1L && it.second.animeId == 501L })
        assertNull(viewModel.uiState.value.pendingCollectionAnime)
        assertNull(viewModel.uiState.value.pickerError)
        assertEquals("Added Frieren to Favourites.", viewModel.uiState.value.message)
    }

    @Test
    fun successfulAddClosesPickerAndShowsSuccessNotice() = runTest(testDispatcher) {
        val phase3 = FakeRecommendationsPhase3Repository().apply {
            collectionsFlow.value = listOf(collection(1L, "Favourites"))
            addResult = true
        }
        val viewModel = createViewModel(phase3 = phase3)
        advanceUntilIdle()
        viewModel.requestAddToCollection(recommendationsAnime(501, "Frieren"))

        viewModel.addToCollection(1L)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.pendingCollectionAnime)
        assertNull(viewModel.uiState.value.pickerError)
        assertEquals("Added Frieren to Favourites.", viewModel.uiState.value.message)
    }

    @Test
    fun alreadyAddedResultClosesPickerAndShowsAlreadyNotice() = runTest(testDispatcher) {
        val phase3 = FakeRecommendationsPhase3Repository().apply {
            collectionsFlow.value = listOf(collection(1L, "Favourites"))
            addResult = false
        }
        val viewModel = createViewModel(phase3 = phase3)
        advanceUntilIdle()
        viewModel.requestAddToCollection(recommendationsAnime(501, "Frieren"))

        viewModel.addToCollection(1L)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.pendingCollectionAnime)
        assertNull(viewModel.uiState.value.pickerError)
        assertEquals("Frieren is already in Favourites.", viewModel.uiState.value.message)
    }

    @Test
    fun dismissClearsErrorAndReopenDoesNotResurrectStaleError() = runTest(testDispatcher) {
        val phase3 = FakeRecommendationsPhase3Repository().apply {
            collectionsFlow.value = listOf(collection(1L, "Favourites"))
            failAdd = true
        }
        val viewModel = createViewModel(phase3 = phase3)
        advanceUntilIdle()
        val anime = recommendationsAnime(501, "Frieren")
        viewModel.requestAddToCollection(anime)
        viewModel.addToCollection(1L)
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.pickerError)

        viewModel.dismissCollectionPicker()

        assertNull(viewModel.uiState.value.pendingCollectionAnime)
        assertNull(viewModel.uiState.value.pickerError)
        assertNull(viewModel.uiState.value.message)

        viewModel.requestAddToCollection(anime)
        assertEquals(anime, viewModel.uiState.value.pendingCollectionAnime)
        assertNull(viewModel.uiState.value.pickerError)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun dismissingDuringAddCancelsOperationWithoutSuccessOrError() = runTest(testDispatcher) {
        val gate = CompletableDeferred<Unit>()
        val phase3 = FakeRecommendationsPhase3Repository().apply {
            collectionsFlow.value = listOf(collection(1L, "Favourites"))
            this.addGate = gate
        }
        val viewModel = createViewModel(phase3 = phase3)
        advanceUntilIdle()
        viewModel.requestAddToCollection(recommendationsAnime(501, "Frieren"))
        viewModel.addToCollection(1L)
        runCurrent()
        assertEquals(1, phase3.added.size)

        viewModel.dismissCollectionPicker()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.pendingCollectionAnime)
        assertNull(viewModel.uiState.value.pickerError)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun cancelledAddIsNotReportedAsErrorOrSuccess() = runTest(testDispatcher) {
        val phase3 = FakeRecommendationsPhase3Repository().apply {
            collectionsFlow.value = listOf(collection(1L, "Favourites"))
            addFailure = CancellationException("cancelled")
        }
        val viewModel = createViewModel(phase3 = phase3)
        advanceUntilIdle()
        val anime = recommendationsAnime(501, "Frieren")
        viewModel.requestAddToCollection(anime)

        viewModel.addToCollection(1L)
        advanceUntilIdle()

        assertEquals(anime, viewModel.uiState.value.pendingCollectionAnime)
        assertNull(viewModel.uiState.value.pickerError)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun duplicateCollectionAddWhileInFlightIsIgnored() = runTest(testDispatcher) {
        val gate = CompletableDeferred<Unit>()
        val phase3 = FakeRecommendationsPhase3Repository().apply {
            collectionsFlow.value = listOf(collection(1L, "Favourites"))
            addGate = gate
            addResult = true
        }
        val viewModel = createViewModel(phase3 = phase3)
        advanceUntilIdle()
        viewModel.requestAddToCollection(recommendationsAnime(501, "Frieren"))

        viewModel.addToCollection(1L)
        viewModel.addToCollection(1L)
        runCurrent()
        assertEquals(1, phase3.added.size)

        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, phase3.added.size)
        assertNull(viewModel.uiState.value.pendingCollectionAnime)
        assertEquals("Added Frieren to Favourites.", viewModel.uiState.value.message)
    }

    @Test
    fun requestWithNoCollectionsSetsScreenMessageWithoutOpeningPicker() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.requestAddToCollection(recommendationsAnime(501, "Frieren"))

        assertNull(viewModel.uiState.value.pendingCollectionAnime)
        assertNull(viewModel.uiState.value.pickerError)
        assertEquals(RECOMMENDATIONS_PICKER_NO_COLLECTIONS, viewModel.uiState.value.message)
    }

    @Test
    fun feedbackStillTogglesActiveReactionOff() = runTest(testDispatcher) {
        val phase3 = FakeRecommendationsPhase3Repository()
        val viewModel = createViewModel(phase3 = phase3)
        advanceUntilIdle()

        viewModel.setFeedback(42L, RecommendationFeedbackAction.LIKE)
        advanceUntilIdle()
        assertEquals(
            Triple(42L, "anime_42", RecommendationFeedbackAction.LIKE),
            phase3.feedbackCalls.last(),
        )

        viewModel.setFeedback(42L, RecommendationFeedbackAction.LIKE)
        advanceUntilIdle()
        assertEquals(Triple(42L, "anime_42", null), phase3.feedbackCalls.last())
    }

    @Test
    fun addToPlannedStillAddsPlanningEntryAndSetsNotice() = runTest(testDispatcher) {
        val libraryRepository = FakeRecommendationsLibraryRepository()
        val viewModel = createViewModel(libraryRepository = libraryRepository)
        advanceUntilIdle()
        val anime = recommendationsAnime(601, "Dungeon Meshi")

        viewModel.addToPlanned(anime)
        advanceUntilIdle()

        assertEquals(anime to TrackingStatus.PLANNING, libraryRepository.addCalls.single())
        assertEquals("Dungeon Meshi is now in Planned.", viewModel.uiState.value.message)
    }
}
