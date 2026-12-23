package app.anibasic.android.ui.screens.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anibasic.android.domain.model.ActivityItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.repository.LibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

/** One calendar day of the watch timeline. */
data class ActivityDay(
    val date: LocalDate,
    val label: String,
    val episodes: List<ActivityItem>,
)

data class GenreSlice(val genre: String, val count: Int)

data class MonthSlice(val label: String, val count: Int)

data class ActivityStats(
    val librarySize: Int = 0,
    val episodesWatched: Int = 0,
    val estimatedWatchHours: Int = 0,
    val completed: Int = 0,
    val watching: Int = 0,
    val planning: Int = 0,
    val onHold: Int = 0,
    val dropped: Int = 0,
    val averageRating: Double? = null,
    val currentStreakDays: Int = 0,
    val topGenres: List<GenreSlice> = emptyList(),
    val monthlyEpisodes: List<MonthSlice> = emptyList(),
) {
    val estimatedMinutesPerEpisode: Int get() = 24
}

data class ActivityUiState(
    val isLoading: Boolean = true,
    val days: List<ActivityDay> = emptyList(),
    val stats: ActivityStats = ActivityStats(),
    val hasTimeline: Boolean = false,
)

/**
 * Derives the watch timeline and viewing statistics from real local data:
 * - timeline rows come from `episode_progress` joined with `anime` (see LibraryRepositoryImpl),
 * - library counters come from the live library table,
 * - watch time uses an explicit 24-minutes-per-episode heuristic, not provider episode durations.
 */
@HiltViewModel
class ActivityViewModel @Inject constructor(
    libraryRepository: LibraryRepository,
) : ViewModel() {

    private val zone: ZoneId = ZoneId.systemDefault()

    val uiState: StateFlow<ActivityUiState> = combine(
        libraryRepository.observeRecentActivity(limit = 400),
        libraryRepository.observeLibrary(LibraryQuery()),
    ) { activity, library ->
        val today = LocalDate.now(zone)
        val yesterday = today.minusDays(1)
        val dayFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())

        val days = activity
            .groupBy { Instant.ofEpochMilli(it.watchedAt).atZone(zone).toLocalDate() }
            .entries
            .sortedByDescending { it.key }
            .take(16)
            .map { (date, episodes) ->
                val label = when (date) {
                    today -> "Today"
                    yesterday -> "Yesterday"
                    else -> date.format(dayFormatter)
                }
                ActivityDay(date = date, label = label, episodes = episodes.sortedByDescending { it.watchedAt })
            }

        val episodesWatched = library.sumOf { it.entry.currentEpisode }
        val rated = library.mapNotNull { it.entry.personalRating }.filter { it > 0.0 }

        // Current streak: count consecutive days with recorded episodes, starting today or yesterday.
        val activeDates = activity
            .map { Instant.ofEpochMilli(it.watchedAt).atZone(zone).toLocalDate() }
            .toSet()
        var cursor = when {
            today in activeDates -> today
            yesterday in activeDates -> yesterday
            else -> null
        }
        var streak = 0
        while (cursor != null && cursor in activeDates) {
            streak += 1
            cursor = cursor.minusDays(1)
        }

        val currentMonth = YearMonth.from(today)
        val monthlyCounts = activity
            .map { YearMonth.from(Instant.ofEpochMilli(it.watchedAt).atZone(zone)) }
            .groupingBy { it }
            .eachCount()
        val monthly = (5 downTo 0).map { back ->
            val month = currentMonth.minusMonths(back.toLong())
            MonthSlice(
                label = month.format(DateTimeFormatter.ofPattern("MMM", Locale.getDefault())),
                count = monthlyCounts[month] ?: 0,
            )
        }

        val genres = library
            .flatMap { it.anime.genres }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(5)
            .map { GenreSlice(it.key, it.value) }

        ActivityUiState(
            isLoading = false,
            days = days,
            stats = ActivityStats(
                librarySize = library.size,
                episodesWatched = episodesWatched,
                estimatedWatchHours = (episodesWatched * 24) / 60,
                completed = library.count { it.entry.status == TrackingStatus.COMPLETED },
                watching = library.count { it.entry.status == TrackingStatus.WATCHING },
                planning = library.count { it.entry.status == TrackingStatus.PLANNING },
                onHold = library.count { it.entry.status == TrackingStatus.ON_HOLD },
                dropped = library.count { it.entry.status == TrackingStatus.DROPPED },
                averageRating = if (rated.isNotEmpty()) rated.average() else null,
                currentStreakDays = streak,
                topGenres = genres,
                monthlyEpisodes = monthly,
            ),
            hasTimeline = activity.isNotEmpty(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ActivityUiState(),
    )
}
