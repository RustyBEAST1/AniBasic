package app.anibasic.android.ui.screens.notifications

import android.content.ContextWrapper
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.LibraryEntry
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.LibrarySort
import app.anibasic.android.domain.model.NotificationLog
import app.anibasic.android.domain.model.NotificationSettings
import app.anibasic.android.domain.model.NotificationType
import app.anibasic.android.domain.model.TrackingStatus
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationSettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: FakePhase3ScreenRepository
    private lateinit var libraryRepository: FakeLibraryScreenRepository
    private lateinit var viewModel: NotificationSettingsViewModel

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
        viewModel = NotificationSettingsViewModel(
            context = ContextWrapper(null),
            phase3Repository = repository,
            libraryRepository = libraryRepository,
        )
    }

    private fun TestScope.startCollecting() {
        backgroundScope.launch { viewModel.uiState.collect {} }
    }

    private fun watchingItem(animeId: Long, title: String, episode: Int) = LibraryItem(
        entry = LibraryEntry(
            animeId = animeId,
            status = TrackingStatus.WATCHING,
            currentEpisode = episode,
        ),
        anime = Anime(id = animeId, title = title),
    )

    @Test
    fun `loads persisted settings watching titles and the eight newest alerts`() = runTest(testDispatcher) {
        val persisted = NotificationSettings(
            masterEnabled = false,
            reminderMinutes = 45,
            selectedAnimeIds = setOf(10L),
        )
        repository.notificationSettings = persisted
        libraryRepository.libraryFlow.value = listOf(
            watchingItem(10L, "Frieren", 12),
            watchingItem(2L, "Cowboy Bebop", 5),
        )
        repository.notificationLog.value = (1..10).map { index ->
            NotificationLog(
                dedupeKey = "key_" + index,
                animeId = index.toLong(),
                type = NotificationType.NEW_EPISODE.name,
                scheduledFor = 1_000L * index,
                createdAt = 100L * index,
            )
        }
        createViewModel()
        startCollecting()

        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(persisted, state.settings)
        assertEquals(
            listOf(
                WatchingTitle(animeId = 10L, title = "Frieren", currentEpisode = 12),
                WatchingTitle(animeId = 2L, title = "Cowboy Bebop", currentEpisode = 5),
            ),
            state.watchingTitles,
        )
        assertEquals(
            LibraryQuery(status = TrackingStatus.WATCHING, sort = LibrarySort.TITLE_ASC),
            libraryRepository.observedQueries.single(),
        )
        assertEquals(1, repository.getNotificationSettingsCalls)
        assertEquals(8, state.recentLog.size)
        assertEquals((10 downTo 3).map { 100L * it }, state.recentLog.map { it.createdAt })
        assertEquals("key_10", state.recentLog.first().dedupeKey)
        assertEquals("key_3", state.recentLog.last().dedupeKey)
        assertTrue(repository.savedNotificationSettings.isEmpty())
    }

    @Test
    fun `load failure falls back to defaults and stops loading without inventing an error state`() = runTest(testDispatcher) {
        repository.failGetNotificationSettings = true
        createViewModel()
        startCollecting()

        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(NotificationSettings(), state.settings)
        assertTrue(state.recentLog.isEmpty())
        assertTrue(state.watchingTitles.isEmpty())
    }

    @Test
    fun `updates before the initial load completes are ignored`() = runTest(testDispatcher) {
        repository.notificationSettings = NotificationSettings(masterEnabled = true)
        val gate = CompletableDeferred<Unit>()
        repository.getNotificationSettingsGate = gate
        createViewModel()

        viewModel.setMasterEnabled(false)
        assertTrue(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.settings.masterEnabled)

        startCollecting()
        gate.complete(Unit)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.settings.masterEnabled)
        assertTrue(repository.savedNotificationSettings.isEmpty())
    }

    @Test
    fun `rapid updates persist and clamp in the order they were made`() = runTest(testDispatcher) {
        createViewModel()
        startCollecting()
        advanceUntilIdle()

        viewModel.setMasterEnabled(false)
        viewModel.setCategoryEnabled(NotificationType.NEW_EPISODE, false)
        viewModel.setCategoryEnabled(NotificationType.UPCOMING_EPISODE, false)
        viewModel.setCategoryEnabled(NotificationType.AIRING_SOON, true)
        viewModel.setCategoryEnabled(NotificationType.NEW_SEASON, true)
        viewModel.setCategoryEnabled(NotificationType.WATCHLIST_REMINDER, true)
        viewModel.setCategoryEnabled(NotificationType.RECOMMENDATION, true)
        viewModel.setReminderMinutes(1)
        viewModel.setReminderMinutes(999)
        viewModel.setFrequencyHours(0)
        viewModel.setFrequencyHours(99)
        viewModel.setQuietHoursEnabled(false)
        viewModel.setQuietStartHour(99)
        viewModel.setQuietEndHour(-5)
        viewModel.setSelectedOnly(true)
        viewModel.toggleSelectedAnime(100L)
        viewModel.toggleSelectedAnime(200L)
        viewModel.toggleSelectedAnime(100L)

        advanceUntilIdle()
        val saved = repository.savedNotificationSettings
        assertEquals(18, saved.size)
        assertEquals(18, repository.saveNotificationAttempts.size)

        assertFalse(saved[0].masterEnabled)
        assertFalse(saved[1].newEpisodeEnabled)
        assertFalse(saved[2].upcomingReminderEnabled)
        assertTrue(saved[3].airingSoonEnabled)
        assertTrue(saved[4].newSeasonEnabled)
        assertTrue(saved[5].watchlistReminderEnabled)
        assertTrue(saved[6].recommendationsEnabled)
        assertFalse(saved[6].masterEnabled)
        assertEquals(5, saved[7].reminderMinutes)
        assertEquals(120, saved[8].reminderMinutes)
        assertEquals(1, saved[9].frequencyHours)
        assertEquals(24, saved[10].frequencyHours)
        assertFalse(saved[11].quietHoursEnabled)
        assertEquals(23, saved[12].quietStartHour)
        assertEquals(0, saved[13].quietEndHour)
        assertTrue(saved[14].selectedOnly)
        assertEquals(setOf(100L), saved[15].selectedAnimeIds)
        assertEquals(setOf(100L, 200L), saved[16].selectedAnimeIds)
        assertEquals(setOf(200L), saved[17].selectedAnimeIds)
        assertTrue(saved.all { it.updatedAt > 0L })

        val state = viewModel.uiState.value
        assertEquals(saved.last(), state.settings)
        assertFalse(state.settings.masterEnabled)
        assertFalse(state.settings.newEpisodeEnabled)
        assertFalse(state.settings.upcomingReminderEnabled)
        assertTrue(state.settings.airingSoonEnabled)
        assertTrue(state.settings.newSeasonEnabled)
        assertTrue(state.settings.watchlistReminderEnabled)
        assertTrue(state.settings.recommendationsEnabled)
        assertEquals(120, state.settings.reminderMinutes)
        assertEquals(24, state.settings.frequencyHours)
        assertFalse(state.settings.quietHoursEnabled)
        assertEquals(23, state.settings.quietStartHour)
        assertEquals(0, state.settings.quietEndHour)
        assertTrue(state.settings.selectedOnly)
        assertEquals(setOf(200L), state.settings.selectedAnimeIds)
    }

    @Test
    fun `a failed save does not block later queued updates from persisting`() = runTest(testDispatcher) {
        createViewModel()
        startCollecting()
        advanceUntilIdle()

        repository.failSaveNotificationSettings = true
        viewModel.setQuietHoursEnabled(false)
        advanceUntilIdle()
        assertTrue(repository.savedNotificationSettings.isEmpty())
        assertEquals(1, repository.saveNotificationAttempts.size)
        assertFalse(repository.saveNotificationAttempts.single().quietHoursEnabled)
        assertFalse(viewModel.uiState.value.settings.quietHoursEnabled)

        repository.failSaveNotificationSettings = false
        viewModel.setQuietHoursEnabled(true)
        advanceUntilIdle()
        assertEquals(2, repository.saveNotificationAttempts.size)
        assertEquals(1, repository.savedNotificationSettings.size)
        assertTrue(repository.savedNotificationSettings.single().quietHoursEnabled)
    }
}
