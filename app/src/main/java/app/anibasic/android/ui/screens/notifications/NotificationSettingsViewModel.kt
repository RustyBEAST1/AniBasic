package app.anibasic.android.ui.screens.notifications

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anibasic.android.core.runSuspendCatching
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.LibrarySort
import app.anibasic.android.domain.model.NotificationLog
import app.anibasic.android.domain.model.NotificationSettings
import app.anibasic.android.domain.model.NotificationType
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.repository.Phase3Repository
import app.anibasic.android.notifications.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WatchingTitle(
    val animeId: Long,
    val title: String,
    val currentEpisode: Int,
)

data class NotificationSettingsUiState(
    val isLoading: Boolean = true,
    val settings: NotificationSettings = NotificationSettings(),
    val watchingTitles: List<WatchingTitle> = emptyList(),
    val recentLog: List<NotificationLog> = emptyList(),
)

/** True when the category itself is on (independent of the master switch, so toggles stay editable). */
fun NotificationSettings.categoryEnabled(type: NotificationType): Boolean = when (type) {
    NotificationType.NEW_EPISODE -> newEpisodeEnabled
    NotificationType.UPCOMING_EPISODE -> upcomingReminderEnabled
    NotificationType.AIRING_SOON -> airingSoonEnabled
    NotificationType.NEW_SEASON -> newSeasonEnabled
    NotificationType.WATCHLIST_REMINDER -> watchlistReminderEnabled
    NotificationType.RECOMMENDATION -> recommendationsEnabled
}

/**
 * Edits notification settings; every change is persisted through Phase3Repository and handed to
 * NotificationScheduler so the unique periodic WorkManager job is updated or cancelled.
 */
@HiltViewModel
class NotificationSettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val phase3Repository: Phase3Repository,
    libraryRepository: LibraryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationSettingsUiState())
    val uiState: StateFlow<NotificationSettingsUiState> = _uiState.asStateFlow()

    /** Ordered queue so rapid toggles persist and reschedule in the same order they were made. */
    private val settingsUpdates = Channel<NotificationSettings>(Channel.UNLIMITED)

    init {
        viewModelScope.launch {
            val settings = runSuspendCatching { phase3Repository.getNotificationSettings() }.getOrDefault(NotificationSettings())
            _uiState.value = _uiState.value.copy(isLoading = false, settings = settings)
        }
        viewModelScope.launch {
            for (next in settingsUpdates) {
                runSuspendCatching { phase3Repository.saveNotificationSettings(next) }
                runSuspendCatching { NotificationScheduler.sync(context, next) }
            }
        }
        viewModelScope.launch {
            libraryRepository.observeLibrary(
                LibraryQuery(status = TrackingStatus.WATCHING, sort = LibrarySort.TITLE_ASC),
            ).collect { items ->
                _uiState.value = _uiState.value.copy(
                    watchingTitles = items.map { WatchingTitle(it.anime.id, it.anime.preferredTitle, it.entry.currentEpisode) },
                )
            }
        }
        viewModelScope.launch {
            phase3Repository.observeNotificationLog().collect { log ->
                _uiState.value = _uiState.value.copy(
                    recentLog = log.sortedByDescending { it.createdAt }.take(8),
                )
            }
        }
    }

    private fun update(transform: (NotificationSettings) -> NotificationSettings) {
        if (_uiState.value.isLoading) return
        val next = transform(_uiState.value.settings).copy(updatedAt = System.currentTimeMillis())
        _uiState.value = _uiState.value.copy(settings = next)
        settingsUpdates.trySend(next)
    }

    fun setMasterEnabled(enabled: Boolean) = update { it.copy(masterEnabled = enabled) }

    fun setCategoryEnabled(type: NotificationType, enabled: Boolean) = update { current ->
        when (type) {
            NotificationType.NEW_EPISODE -> current.copy(newEpisodeEnabled = enabled)
            NotificationType.UPCOMING_EPISODE -> current.copy(upcomingReminderEnabled = enabled)
            NotificationType.AIRING_SOON -> current.copy(airingSoonEnabled = enabled)
            NotificationType.NEW_SEASON -> current.copy(newSeasonEnabled = enabled)
            NotificationType.WATCHLIST_REMINDER -> current.copy(watchlistReminderEnabled = enabled)
            NotificationType.RECOMMENDATION -> current.copy(recommendationsEnabled = enabled)
        }
    }

    fun setReminderMinutes(minutes: Int) = update { it.copy(reminderMinutes = minutes.coerceIn(5, 120)) }

    fun setFrequencyHours(hours: Int) = update { it.copy(frequencyHours = hours.coerceIn(1, 24)) }

    fun setQuietHoursEnabled(enabled: Boolean) = update { it.copy(quietHoursEnabled = enabled) }

    fun setQuietStartHour(hour: Int) = update { it.copy(quietStartHour = hour.coerceIn(0, 23)) }

    fun setQuietEndHour(hour: Int) = update { it.copy(quietEndHour = hour.coerceIn(0, 23)) }

    fun setSelectedOnly(enabled: Boolean) = update { current ->
        current.copy(selectedOnly = enabled)
    }

    fun toggleSelectedAnime(animeId: Long) = update { current ->
        val next = if (animeId in current.selectedAnimeIds) {
            current.selectedAnimeIds - animeId
        } else {
            current.selectedAnimeIds + animeId
        }
        current.copy(selectedAnimeIds = next)
    }
}
