package app.anibasic.android.ui.screens.profile

import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.LibraryEntry
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.LibrarySort
import app.anibasic.android.domain.model.ProfileCustomization
import app.anibasic.android.domain.model.ThemeMode
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.phase3.ProfileStatsCalculator
import app.anibasic.android.ui.screens.phase3.FakeLibraryScreenRepository
import app.anibasic.android.ui.screens.phase3.FakePhase3ScreenRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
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
class ProfileCustomizeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: FakePhase3ScreenRepository
    private lateinit var libraryRepository: FakeLibraryScreenRepository
    private lateinit var viewModel: ProfileCustomizeViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = FakePhase3ScreenRepository()
        libraryRepository = FakeLibraryScreenRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() {
        viewModel = ProfileCustomizeViewModel(
            phase3Repository = repository,
            libraryRepository = libraryRepository,
        )
    }

    private fun TestScope.startCollecting() {
        backgroundScope.launch { viewModel.uiState.collect {} }
    }

    private fun item(
        animeId: Long,
        title: String,
        status: TrackingStatus,
        favourite: Boolean = false,
        currentEpisode: Int = 0,
        episodeCount: Int? = null,
        genres: List<String> = emptyList(),
        updatedAt: Long = 0L,
    ) = LibraryItem(
        entry = LibraryEntry(
            animeId = animeId,
            status = status,
            currentEpisode = currentEpisode,
            isFavourite = favourite,
            updatedAt = updatedAt,
            finishDate = if (status == TrackingStatus.COMPLETED) LocalDate.of(2026, 1, 15) else null,
        ),
        anime = Anime(
            id = animeId,
            title = title,
            genres = genres,
            episodeCount = episodeCount,
        ),
    )

    @Test
    fun `loads the persisted draft favourites first candidates genre counts and real stats`() = runTest(testDispatcher) {
        val persisted = ProfileCustomization(
            displayName = "Rin",
            bio = "Space opera enjoyer",
            themeMode = ThemeMode.DARK,
            favouriteAnimeIds = listOf(3L),
        )
        repository.profile = persisted
        libraryRepository.libraryFlow.value = listOf(
            item(
                animeId = 1L,
                title = "Dropped Show",
                status = TrackingStatus.DROPPED,
                currentEpisode = 7,
                genres = listOf("DroppedGenre"),
                updatedAt = 50L,
            ),
            item(
                animeId = 2L,
                title = "Watching Show",
                status = TrackingStatus.WATCHING,
                currentEpisode = 4,
                genres = listOf("Action", "Drama"),
                updatedAt = 200L,
            ),
            item(
                animeId = 3L,
                title = "Favourite Show",
                status = TrackingStatus.COMPLETED,
                favourite = true,
                currentEpisode = 12,
                episodeCount = 12,
                genres = listOf("Action", "Sci-Fi"),
                updatedAt = 100L,
            ),
            item(
                animeId = 4L,
                title = "Planned Show",
                status = TrackingStatus.PLANNING,
                genres = listOf("Drama"),
                updatedAt = 300L,
            ),
        )
        createViewModel()
        startCollecting()

        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(persisted, state.profile)
        assertEquals(
            listOf("Favourite Show", "Watching Show", "Planned Show"),
            state.animeCandidates.map { it.anime.title },
        )
        assertEquals(
            listOf(
                GenreOption("Action", 2),
                GenreOption("Drama", 2),
                GenreOption("Sci-Fi", 1),
            ),
            state.genreOptions,
        )
        assertEquals(
            listOf(LibraryQuery(sort = LibrarySort.UPDATED_DESC)),
            libraryRepository.observedQueries,
        )
        assertEquals(listOf(200), libraryRepository.observedActivityLimits)

        val expectedStats = ProfileStatsCalculator.compute(libraryRepository.libraryFlow.value)
        assertEquals(expectedStats, state.stats)
        assertEquals(1, state.stats.totalCompleted)
        assertEquals(1, state.stats.currentlyWatching)
        assertEquals(1, state.stats.planned)
        assertEquals(1, state.stats.dropped)
        assertEquals(1, state.stats.favourites)
        assertEquals(23, state.stats.totalEpisodesWatched)
        assertEquals(552, state.stats.estimatedWatchMinutes)
        assertEquals(listOf("Action" to 2, "Drama" to 2, "Sci-Fi" to 1), state.stats.favouriteGenres)
        assertEquals(2026, state.stats.mostWatchedYear)
        assertEquals(12, state.stats.mostWatchedYearEpisodes)
        assertTrue(repository.savedProfiles.isEmpty())
    }

    @Test
    fun `load failure falls back to an editable empty draft`() = runTest(testDispatcher) {
        repository.failGetProfile = true
        createViewModel()
        startCollecting()

        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(ProfileCustomization(), state.profile)
    }

    @Test
    fun `field edits truncate and stay as an unsaved draft across stream updates`() = runTest(testDispatcher) {
        createViewModel()
        startCollecting()
        advanceUntilIdle()

        viewModel.setDisplayName("N".repeat(50))
        viewModel.setBio("B".repeat(250))
        viewModel.setAvatarUrl("https://cdn.example/avatar.png")
        viewModel.setBannerUrl("https://cdn.example/banner.png")
        viewModel.setFavouriteCharacter("C".repeat(70))
        viewModel.setFavouriteStudio("  MAPPA  ")
        viewModel.setAccentColor(0xFF00FF00L)
        viewModel.setThemeMode(ThemeMode.LIGHT)
        viewModel.setPublic(true)
        viewModel.setShowStats(false)
        viewModel.setShowCollections(false)
        viewModel.toggleFavouriteAnime(5L)
        viewModel.toggleFavouriteGenre("Action")

        // A library refresh while editing must not discard the in-memory draft.
        libraryRepository.libraryFlow.value = listOf(
            item(
                animeId = 6L,
                title = "New Show",
                status = TrackingStatus.WATCHING,
                currentEpisode = 2,
                genres = listOf("Comedy"),
            ),
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("N".repeat(ProfileCustomizeViewModel.MAX_NAME), state.profile.displayName)
        assertEquals("B".repeat(ProfileCustomizeViewModel.MAX_BIO), state.profile.bio)
        assertEquals("https://cdn.example/avatar.png", state.profile.avatarUrl)
        assertEquals("https://cdn.example/banner.png", state.profile.bannerUrl)
        assertEquals("C".repeat(ProfileCustomizeViewModel.MAX_SHORT), state.profile.favouriteCharacter)
        assertEquals("  MAPPA  ", state.profile.favouriteStudio)
        assertEquals(0xFF00FF00L, state.profile.accentColor)
        assertEquals(ThemeMode.LIGHT, state.profile.themeMode)
        assertTrue(state.profile.isPublic)
        assertFalse(state.profile.showStats)
        assertFalse(state.profile.showCollections)
        assertEquals(listOf(5L), state.profile.favouriteAnimeIds)
        assertEquals(listOf("Action"), state.profile.favouriteGenres)
        assertEquals(listOf("New Show"), state.animeCandidates.map { it.anime.title })
        assertNull(state.message)

        // Nothing is persisted until save is pressed.
        assertTrue(repository.saveProfileAttempts.isEmpty())
        assertTrue(repository.savedProfiles.isEmpty())
        assertEquals(ProfileCustomization(), repository.profile)
    }

    @Test
    fun `favourite limits block additions but allow removal and clear the stale limit message`() = runTest(testDispatcher) {
        createViewModel()
        startCollecting()
        advanceUntilIdle()

        (1L..ProfileCustomizeViewModel.MAX_FAVOURITE_ANIME).forEach { viewModel.toggleFavouriteAnime(it) }
        val fullAnimeIds = (1L..ProfileCustomizeViewModel.MAX_FAVOURITE_ANIME).toList()
        assertEquals(fullAnimeIds, viewModel.uiState.value.profile.favouriteAnimeIds)

        viewModel.toggleFavouriteAnime(99L)
        assertEquals(fullAnimeIds, viewModel.uiState.value.profile.favouriteAnimeIds)
        assertEquals(favouriteAnimeLimitMessage(), viewModel.uiState.value.message)

        viewModel.toggleFavouriteAnime(3L)
        val afterRemoval = fullAnimeIds.filterNot { it == 3L }
        assertEquals(afterRemoval, viewModel.uiState.value.profile.favouriteAnimeIds)
        assertNull(viewModel.uiState.value.message)

        viewModel.toggleFavouriteAnime(99L)
        assertEquals(afterRemoval + 99L, viewModel.uiState.value.profile.favouriteAnimeIds)
        assertNull(viewModel.uiState.value.message)

        val genres = listOf("Action", "Drama", "Comedy", "Sci-Fi", "Fantasy")
        for (genre in genres) {
            viewModel.toggleFavouriteGenre(genre)
        }
        assertEquals(genres, viewModel.uiState.value.profile.favouriteGenres)

        viewModel.toggleFavouriteGenre("Slice of Life")
        assertEquals(genres, viewModel.uiState.value.profile.favouriteGenres)
        assertEquals(favouriteGenreLimitMessage(), viewModel.uiState.value.message)

        viewModel.toggleFavouriteGenre("Drama")
        val afterGenreRemoval = genres.filterNot { it == "Drama" }
        assertEquals(afterGenreRemoval, viewModel.uiState.value.profile.favouriteGenres)
        assertNull(viewModel.uiState.value.message)

        viewModel.toggleFavouriteGenre("Slice of Life")
        assertEquals(afterGenreRemoval + "Slice of Life", viewModel.uiState.value.profile.favouriteGenres)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `save rejects invalid image URLs without calling the repository`() = runTest(testDispatcher) {
        createViewModel()
        startCollecting()
        advanceUntilIdle()

        viewModel.setAvatarUrl("http://insecure.example/avatar.png")
        viewModel.setBannerUrl("http://insecure.example/banner.png")
        viewModel.save()
        advanceUntilIdle()
        var state = viewModel.uiState.value
        assertEquals(PROFILE_AVATAR_URL_ERROR, state.message)
        assertFalse(state.isSaving)
        assertTrue(repository.saveProfileAttempts.isEmpty())

        viewModel.setAvatarUrl(" https://cdn.example/avatar.png ")
        viewModel.save()
        advanceUntilIdle()
        state = viewModel.uiState.value
        assertEquals(PROFILE_BANNER_URL_ERROR, state.message)
        assertFalse(state.isSaving)
        assertTrue(repository.saveProfileAttempts.isEmpty())

        viewModel.setBannerUrl("https://cdn.example/banner.png")
        viewModel.save()
        advanceUntilIdle()
        state = viewModel.uiState.value
        assertEquals(PROFILE_SAVE_SUCCESS_MESSAGE, state.message)
        assertFalse(state.isSaving)
        assertEquals(1, repository.savedProfiles.size)
    }

    @Test
    fun `saving cleans the draft blocks repeat saves and preserves edits made while in flight`() = runTest(testDispatcher) {
        createViewModel()
        startCollecting()
        advanceUntilIdle()

        viewModel.setDisplayName("N".repeat(50))
        viewModel.setBio("B".repeat(250))
        viewModel.setAvatarUrl("  https://cdn.example/avatar.png  ")
        viewModel.setBannerUrl("   ")
        viewModel.setFavouriteCharacter("C".repeat(70))
        viewModel.setFavouriteStudio("  MAPPA  ")
        viewModel.setThemeMode(ThemeMode.DARK)
        viewModel.setPublic(true)
        viewModel.setShowStats(false)
        viewModel.setShowCollections(false)
        viewModel.toggleFavouriteAnime(1L)
        viewModel.toggleFavouriteGenre("Action")
        val gate = CompletableDeferred<Unit>()
        repository.saveProfileGate = gate

        viewModel.save()
        val during = viewModel.uiState.value
        assertTrue(during.isSaving)
        assertNull(during.message)
        assertEquals("N".repeat(ProfileCustomizeViewModel.MAX_NAME), during.profile.displayName)
        assertEquals("B".repeat(ProfileCustomizeViewModel.MAX_BIO), during.profile.bio)
        assertEquals("https://cdn.example/avatar.png", during.profile.avatarUrl)
        assertNull(during.profile.bannerUrl)
        assertEquals("C".repeat(ProfileCustomizeViewModel.MAX_SHORT), during.profile.favouriteCharacter)
        assertEquals("MAPPA", during.profile.favouriteStudio)
        assertEquals(ThemeMode.DARK, during.profile.themeMode)
        assertTrue(during.profile.isPublic)
        assertFalse(during.profile.showStats)
        assertFalse(during.profile.showCollections)
        assertEquals(listOf(1L), during.profile.favouriteAnimeIds)
        assertEquals(listOf("Action"), during.profile.favouriteGenres)
        assertTrue(during.profile.updatedAt > 0L)

        // A repeat save before the coroutine even runs is ignored.
        viewModel.save()
        advanceUntilIdle()
        assertEquals(1, repository.saveProfileAttempts.size)
        val sent = repository.saveProfileAttempts.single()
        assertEquals("N".repeat(ProfileCustomizeViewModel.MAX_NAME), sent.displayName)
        assertEquals("B".repeat(ProfileCustomizeViewModel.MAX_BIO), sent.bio)
        assertEquals("https://cdn.example/avatar.png", sent.avatarUrl)
        assertNull(sent.bannerUrl)
        assertEquals("MAPPA", sent.favouriteStudio)
        assertTrue(repository.savedProfiles.isEmpty())

        // An edit while the save is suspended survives completion and is not saved by the old call.
        viewModel.setDisplayName("Edited while saving")
        assertTrue(viewModel.uiState.value.isSaving)
        assertEquals("Edited while saving", viewModel.uiState.value.profile.displayName)
        viewModel.save()
        gate.complete(Unit)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSaving)
        assertEquals(PROFILE_SAVE_SUCCESS_MESSAGE, state.message)
        assertEquals("Edited while saving", state.profile.displayName)
        assertEquals(1, repository.saveProfileAttempts.size)
        assertEquals(1, repository.savedProfiles.size)
        assertEquals(sent, repository.savedProfiles.single())
    }

    @Test
    fun `save failure reports an honest message and a later retry can clear it`() = runTest(testDispatcher) {
        createViewModel()
        startCollecting()
        advanceUntilIdle()

        viewModel.setDisplayName("Rin")
        repository.failSaveProfile = true
        viewModel.save()
        advanceUntilIdle()
        var state = viewModel.uiState.value
        assertFalse(state.isSaving)
        assertEquals(PROFILE_SAVE_FAILURE_MESSAGE, state.message)
        assertEquals(1, repository.saveProfileAttempts.size)
        assertTrue(repository.savedProfiles.isEmpty())

        // A fresh edit clears the stale failure before the retry.
        viewModel.setDisplayName("Rin Again")
        assertNull(viewModel.uiState.value.message)

        repository.failSaveProfile = false
        viewModel.save()
        assertTrue(viewModel.uiState.value.isSaving)
        assertNull(viewModel.uiState.value.message)
        advanceUntilIdle()
        state = viewModel.uiState.value
        assertFalse(state.isSaving)
        assertEquals(PROFILE_SAVE_SUCCESS_MESSAGE, state.message)
        assertEquals(2, repository.saveProfileAttempts.size)
        assertEquals(1, repository.savedProfiles.size)
        assertEquals("Rin Again", repository.savedProfiles.single().displayName)

        viewModel.dismissMessage()
        assertNull(viewModel.uiState.value.message)
    }
}
