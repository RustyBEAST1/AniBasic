package app.anibasic.android.ui.screens.activity

import app.anibasic.android.domain.model.ActivityItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

const val ACTIVITY_TITLE = "Your episode history"
const val ACTIVITY_SUBTITLE =
    "Every number here is derived from episode progress stored on this device."
const val ACTIVITY_EMPTY_TITLE = "No activity yet"
const val ACTIVITY_EMPTY_MESSAGE =
    "Log an episode from your library and your timeline, streak and genre map will grow here."
const val ACTIVITY_EMPTY_ACTION = "Open library"
const val ACTIVITY_ESTIMATED_MINUTES_PER_EPISODE = 24

/** One status segment in the "Where your titles sit" mix card. */
data class ActivityStatusSlice(val label: String, val count: Int)

/** One compact overview metric (episodes, hours, completed). */
data class ActivityMetric(val value: String, val label: String)

/** One genre bar normalised against the largest genre count. */
data class ActivityGenreBar(
    val genre: String,
    val count: Int,
    val fraction: Float,
    val isLeading: Boolean,
)

/** One monthly bar normalised against the busiest month; zero counts keep a zero fraction. */
data class ActivityMonthBar(
    val label: String,
    val count: Int,
    val fraction: Float,
    val isLatest: Boolean,
)

/** One lazy item in the flattened timeline: a day heading or a single logged episode. */
sealed interface ActivityTimelineEntry {
    val key: String

    data class DayHeader(
        val date: LocalDate,
        val label: String,
        val episodeCount: Int,
    ) : ActivityTimelineEntry {
        override val key: String get() = "activity_day_$date"
    }

    data class Episode(
        val item: ActivityItem,
        val dayLabel: String,
        val timeText: String,
        override val key: String,
    ) : ActivityTimelineEntry
}

fun activityDayFormatter(locale: Locale = Locale.getDefault()): DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d", locale)

/** Matches the timeline day labels produced by ActivityViewModel: Today, Yesterday, EEE MMM d. */
fun activityDayLabel(
    date: LocalDate,
    today: LocalDate,
    formatter: DateTimeFormatter = activityDayFormatter(),
): String = when (date) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> date.format(formatter)
}

fun activityTimeLabel(
    watchedAt: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String = Instant.ofEpochMilli(watchedAt)
    .atZone(zone)
    .toLocalTime()
    .format(DateTimeFormatter.ofPattern("HH:mm", locale))

fun activityEpisodeLabel(item: ActivityItem): String =
    "Episode ${item.episodeNumber}" + (item.totalEpisodes?.let { " / $it" } ?: "")

fun activityDayCountLabel(count: Int): String = "${count.coerceAtLeast(0)} ep"

/** Stable row key from the real logged episode identity, independent of list position. */
fun activityEpisodeKey(item: ActivityItem): String =
    "activity_ep_${item.animeId}_${item.episodeNumber}_${item.watchedAt}"

/**
 * Flattens day groups into lazy items so each episode row is composed independently. Duplicate
 * exact episode identities receive a stable occurrence suffix so keys remain unique.
 */
fun buildActivityTimelineEntries(
    days: List<ActivityDay>,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): List<ActivityTimelineEntry> = buildList {
    val formatter = activityDayFormatter(locale)
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", locale)
    val occurrenceByKey = mutableMapOf<String, Int>()
    days.forEach { day ->
        val dayLabel = activityDayLabel(day.date, today, formatter)
        add(
            ActivityTimelineEntry.DayHeader(
                date = day.date,
                label = dayLabel,
                episodeCount = day.episodes.size,
            ),
        )
        day.episodes.forEach { item ->
            val baseKey = activityEpisodeKey(item)
            val occurrence = (occurrenceByKey[baseKey] ?: 0) + 1
            occurrenceByKey[baseKey] = occurrence
            val key = if (occurrence == 1) baseKey else "${baseKey}_$occurrence"
            val timeText = Instant.ofEpochMilli(item.watchedAt)
                .atZone(zone)
                .toLocalTime()
                .format(timeFormatter)
            add(
                ActivityTimelineEntry.Episode(
                    item = item,
                    dayLabel = dayLabel,
                    timeText = timeText,
                    key = key,
                ),
            )
        }
    }
}

/** Compact watch time used in the overview card; hours are floored from total minutes. */
fun activityWatchTimeText(totalMinutes: Int): String {
    val safe = totalMinutes.coerceAtLeast(0)
    return when {
        safe >= 60 -> "${safe / 60} h"
        safe > 0 -> "$safe min"
        else -> "0 h"
    }
}

fun activityStreakText(days: Int): String = when {
    days <= 0 -> "\u2014"
    days == 1 -> "1 day"
    else -> "$days days"
}

fun activityOverviewSummary(watchTimeText: String, streakText: String): String =
    "\u2248 $watchTimeText tracked \u00B7 $streakText streak"

fun activityEstimateNote(minutesPerEpisode: Int): String =
    "Watch time estimated at $minutesPerEpisode min per episode"

fun activityCompletionFraction(completed: Int, librarySize: Int): Float =
    if (librarySize <= 0) {
        0f
    } else {
        (completed.coerceAtLeast(0).toFloat() / librarySize.toFloat()).coerceIn(0f, 1f)
    }

fun activityCompletionPercent(fraction: Float): Int =
    (fraction.coerceIn(0f, 1f) * 100f).roundToInt()

fun activityOverviewMetrics(stats: ActivityStats): List<ActivityMetric> = listOf(
    ActivityMetric(value = stats.episodesWatched.toString(), label = "Episodes"),
    ActivityMetric(value = stats.estimatedWatchHours.toString(), label = "Hours"),
    ActivityMetric(value = stats.completed.toString(), label = "Completed"),
)

fun activityStatusSlices(stats: ActivityStats): List<ActivityStatusSlice> = listOf(
    ActivityStatusSlice("Watching", stats.watching),
    ActivityStatusSlice("Completed", stats.completed),
    ActivityStatusSlice("Planning", stats.planning),
    ActivityStatusSlice("On hold", stats.onHold),
    ActivityStatusSlice("Dropped", stats.dropped),
).filter { it.count > 0 }

fun activityGenreBars(stats: ActivityStats): List<ActivityGenreBar> {
    val max = stats.topGenres.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    return stats.topGenres.mapIndexed { index, slice ->
        ActivityGenreBar(
            genre = slice.genre,
            count = slice.count,
            fraction = (slice.count.toFloat() / max.toFloat()).coerceIn(0f, 1f),
            isLeading = index == 0,
        )
    }
}

fun activityMonthBars(stats: ActivityStats): List<ActivityMonthBar> {
    val months = stats.monthlyEpisodes
    val max = months.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    return months.mapIndexed { index, slice ->
        val rawFraction = if (slice.count <= 0) 0f else slice.count.toFloat() / max.toFloat()
        ActivityMonthBar(
            label = slice.label,
            count = slice.count,
            fraction = if (slice.count <= 0) 0f else rawFraction.coerceAtLeast(0.12f).coerceAtMost(1f),
            isLatest = index == months.lastIndex,
        )
    }
}
