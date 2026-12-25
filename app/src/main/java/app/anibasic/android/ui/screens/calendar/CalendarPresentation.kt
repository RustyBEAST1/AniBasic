package app.anibasic.android.ui.screens.calendar

import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.phase3.CalendarEvent
import app.anibasic.android.domain.phase3.CalendarPlanner
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

const val CALENDAR_TITLE = "Airing Calendar"
const val CALENDAR_EMPTY_TITLE = "Nothing airing yet"
const val CALENDAR_EMPTY_MESSAGE =
    "Move an anime to Watching and its release schedule will appear here. Only real provider timestamps are shown - nothing is estimated."
const val CALENDAR_DAY_EMPTY_MESSAGE = "No scheduled episodes on this day for the current filter."
const val CALENDAR_SCHEDULE_STATUS_LABEL = "Schedule status"
const val CALENDAR_ALL_SEASONS = "All seasons"
const val CALENDAR_ALL_TITLES = "All titles"
const val CALENDAR_TODAY_LABEL = "Today"
const val CALENDAR_HIDE_MENU_LABEL = "Hide from calendar"
const val CALENDAR_UPCOMING_HEADING = "Upcoming episodes"
const val CALENDAR_UNAVAILABLE_HEADING = "Without a schedule"
const val CALENDAR_HIDDEN_HEADING = "Hidden from calendar"

/** Monday-first weekday labels used by the month grid. */
val CALENDAR_WEEKDAY_HEADERS: List<String> = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

enum class CalendarDayState { SELECTED_TODAY, SELECTED, TODAY, NORMAL }

/** User-facing copy for the empty Watching state (no action is invented for it). */
data class CalendarEmptyCopy(
    val title: String,
    val message: String,
)

/** One local-date group in the Upcoming schedule, preserving airing order. */
data class CalendarUpcomingDay(
    val date: LocalDate,
    val events: List<CalendarEvent>,
) {
    /** Distinct titles airing on this local date, matching the existing day heading count. */
    val titleCount: Int get() = events.map { it.anime.id }.distinct().size
}

/** Real contextual header subtitle derived from the scoped calendar events. */
fun calendarSubtitle(seasonLabel: String, year: Int, airingTitles: Int): String {
    val titles = airingTitles.coerceAtLeast(0)
    return if (titles > 0) {
        "$seasonLabel $year \u00B7 $titles title${if (titles == 1) "" else "s"} this season"
    } else {
        "$seasonLabel $year \u00B7 your watching list"
    }
}

/** The empty state is only shown after loading settles and the Watching list is truly empty. */
fun calendarEmptyState(isLoading: Boolean, watchingCount: Int): CalendarEmptyCopy? {
    if (isLoading) return null
    if (watchingCount > 0) return null
    return CalendarEmptyCopy(title = CALENDAR_EMPTY_TITLE, message = CALENDAR_EMPTY_MESSAGE)
}

fun calendarModeLabel(mode: CalendarMode): String = mode.label

fun calendarPreviousNavLabel(mode: CalendarMode): String =
    if (mode == CalendarMode.MONTH) "Previous month" else "Previous week"

fun calendarNextNavLabel(mode: CalendarMode): String =
    if (mode == CalendarMode.MONTH) "Next month" else "Next week"

fun calendarSeasonFilterLabel(seasonFilter: AnimeSeason?): String =
    seasonFilter?.label ?: CALENDAR_ALL_SEASONS

fun calendarSeasonFilterDescription(seasonFilter: AnimeSeason?): String =
    if (seasonFilter != null) "Filter by season, ${seasonFilter.label}" else "Filter by season"

fun calendarTitleFilterLabel(
    selectedAnimeId: Long?,
    filters: List<CalendarAnimeFilter>,
): String = filters.firstOrNull { it.animeId == selectedAnimeId }?.title ?: CALENDAR_ALL_TITLES

fun calendarTitleFilterDescription(
    selectedAnimeId: Long?,
    filters: List<CalendarAnimeFilter>,
): String {
    val selected = calendarTitleFilterLabel(selectedAnimeId, filters)
    return if (selectedAnimeId != null && selected != CALENDAR_ALL_TITLES) {
        "Filter calendar by title, $selected"
    } else {
        "Filter calendar by title"
    }
}

/** Selected + today + normal cell classification used by the month grid and week strip. */
fun calendarDayState(date: LocalDate, selectedDate: LocalDate, isToday: Boolean): CalendarDayState = when {
    date == selectedDate && isToday -> CalendarDayState.SELECTED_TODAY
    date == selectedDate -> CalendarDayState.SELECTED
    isToday -> CalendarDayState.TODAY
    else -> CalendarDayState.NORMAL
}

fun calendarMonthLabel(month: YearMonth, locale: Locale = Locale.getDefault()): String =
    month.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))

/** Real seven-day range label, formatting month/year only when the range crosses them. */
fun calendarWeekRangeLabel(
    days: List<CalendarDayCell>,
    locale: Locale = Locale.getDefault(),
): String {
    val dates = days.mapNotNull { it.date }
    if (dates.isEmpty()) return ""
    val first = dates.first()
    val last = dates.last()
    val monthDay = DateTimeFormatter.ofPattern("MMM d", locale)
    val monthDayYear = DateTimeFormatter.ofPattern("MMM d, yyyy", locale)
    return when {
        first == last -> first.format(monthDayYear)
        first.year == last.year && first.month == last.month ->
            "${first.format(monthDay)} \u2013 ${last.dayOfMonth}, ${last.year}"
        first.year == last.year ->
            "${first.format(monthDay)} \u2013 ${last.format(monthDay)}, ${last.year}"
        else -> "${first.format(monthDayYear)} \u2013 ${last.format(monthDayYear)}"
    }
}

fun calendarAiringCountLabel(count: Int): String = "${count.coerceAtLeast(0)} airing"

/** Day header under the month grid (with date) or week strip (weekday only). */
fun calendarSelectedDayHeading(
    date: LocalDate,
    today: LocalDate,
    count: Int,
    includeDate: Boolean,
    locale: Locale = Locale.getDefault(),
): String {
    val pattern = if (includeDate) "EEE, MMM d" else "EEEE"
    val day = date.format(DateTimeFormatter.ofPattern(pattern, locale))
    val prefix = if (date == today) "Today \u00B7 " else ""
    return "$prefix$day \u00B7 ${calendarAiringCountLabel(count)}"
}

fun calendarUpcomingDayHeading(
    date: LocalDate,
    today: LocalDate,
    locale: Locale = Locale.getDefault(),
): String {
    val nearby = DateTimeFormatter.ofPattern("EEEE, MMM d", locale)
    val other = DateTimeFormatter.ofPattern("EEEE, MMMM d", locale)
    return when (date) {
        today -> "Airing Today (${date.format(nearby)})"
        today.plusDays(1) -> "Airing Tomorrow (${date.format(nearby)})"
        else -> date.format(other)
    }
}

fun calendarUpcomingDayCount(count: Int): String {
    val titles = count.coerceAtLeast(0)
    return "$titles title${if (titles == 1) "" else "s"}"
}

fun calendarEpisodeCountLabel(count: Int): String {
    val episodes = count.coerceAtLeast(0)
    return "$episodes episode${if (episodes == 1) "" else "s"}"
}

fun calendarWeekEpisodeCount(days: List<CalendarDayCell>): Int = days.sumOf { it.count.coerceAtLeast(0) }

fun calendarWeekRemainingLabel(count: Int): String {
    val remaining = count.coerceAtLeast(0)
    return "$remaining more episode${if (remaining == 1) "" else "s"} this week"
}

fun calendarUpcomingSummary(events: List<CalendarEvent>): String =
    if (events.isEmpty()) "No upcoming episodes" else "${calendarEpisodeCountLabel(events.size)} scheduled"

fun calendarUpcomingEmptyMessage(hasCachedSchedule: Boolean): String =
    if (hasCachedSchedule) {
        "No more scheduled episodes for the current filter. Pull the list again later - schedules update as providers publish them."
    } else {
        "No schedule data yet. Pull the list to ask the provider for airing times."
    }

fun calendarTimeText(localDateTime: LocalDateTime, locale: Locale = Locale.getDefault()): String =
    localDateTime.format(DateTimeFormatter.ofPattern("HH:mm", locale))

fun calendarAmPmTimeText(localDateTime: LocalDateTime, locale: Locale = Locale.getDefault()): String =
    localDateTime.format(DateTimeFormatter.ofPattern("hh:mm a", locale))

fun calendarEpisodeLabel(episode: Int): String = "EP ${episode.toString().padStart(2, '0')}"

fun calendarEpisodeNumberLabel(episode: Int): String = "Episode $episode"

fun calendarTimeEpisodeLabel(
    localDateTime: LocalDateTime,
    episode: Int,
    locale: Locale = Locale.getDefault(),
): String = "${calendarTimeText(localDateTime, locale)} \u00B7 ${calendarEpisodeLabel(episode)}"

fun calendarFormatRating(rating: Double): String = String.format(Locale.US, "%.1f", rating)

/** Relative day/date/time line for an upcoming row, keeping local-date boundaries. */
fun calendarWhenText(
    localDateTime: LocalDateTime,
    today: LocalDate,
    locale: Locale = Locale.getDefault(),
): String {
    val date = localDateTime.toLocalDate()
    val time = calendarTimeText(localDateTime, locale)
    val full = DateTimeFormatter.ofPattern("EEE, MMM d, HH:mm", locale)
    return when (date) {
        today -> "Today $time"
        today.plusDays(1) -> "Tomorrow $time"
        else -> localDateTime.format(full)
    }
}

/** Studio and first genre joined for compact schedule rows; blank metadata is skipped. */
fun calendarStudioGenre(anime: Anime): String = buildList {
    anime.studios.firstOrNull { it.isNotBlank() }?.let { add(it.trim()) }
    anime.genres.firstOrNull { it.isNotBlank() }?.let { add(it.trim()) }
}.joinToString(" \u00B7 ")

/** Countdown/status line for a specific airing, based on the device-local event date. */
fun calendarCountdownStatusText(
    event: CalendarEvent,
    nowMillis: Long,
    today: LocalDate,
): String {
    val date = event.localDateTime.toLocalDate()
    val remaining = event.airingAtMillis - nowMillis
    return when {
        date < today -> "Aired"
        date > today -> "Scheduled"
        remaining > 0L -> when {
            remaining < 60_000L -> "In under a minute"
            remaining < 3_600_000L -> {
                val minutes = remaining / 60_000L
                "In $minutes min${if (minutes == 1L) "" else "s"}"
            }
            else -> "In ${CalendarPlanner.countdownText(remaining)}"
        }
        nowMillis - event.airingAtMillis <= 6L * 3_600_000L -> "Airing today"
        else -> "Aired"
    }
}

/** Countdown pill for the next-event card; falls back to the status line once airing starts. */
fun calendarNextCountdown(event: CalendarEvent, nowMillis: Long, today: LocalDate): String {
    val remaining = event.airingAtMillis - nowMillis
    return if (remaining > 0L) {
        "In ${CalendarPlanner.countdownText(remaining)}"
    } else {
        calendarCountdownStatusText(event, nowMillis, today)
    }
}

fun calendarNextProgress(event: CalendarEvent): Float {
    val total = event.anime.episodeCount
    return if (total != null && total > 0) {
        (event.episode.toFloat() / total).coerceIn(0f, 1f)
    } else {
        0f
    }
}

fun calendarNextSegments(event: CalendarEvent): Int =
    (event.anime.episodeCount ?: 24).coerceIn(6, 24)

fun calendarNextProgressLabel(event: CalendarEvent): String =
    "EP ${event.episode} / ${event.anime.episodeCount?.toString() ?: "?"}"

/** Upcoming events still in the future at composition/tick time, preserving input order. */
fun calendarUpcomingEvents(events: List<CalendarEvent>, nowMillis: Long): List<CalendarEvent> =
    events.filter { it.airingAtMillis >= nowMillis }

/** Groups upcoming events by their device-local calendar date in chronological airing order. */
fun calendarGroupUpcoming(events: List<CalendarEvent>): List<CalendarUpcomingDay> {
    val sorted = events.sortedWith(
        compareBy<CalendarEvent> { it.airingAtMillis }
            .thenBy { it.anime.preferredTitle.lowercase(Locale.ROOT) },
    )
    return sorted
        .groupBy { it.localDateTime.toLocalDate() }
        .map { (date, dayEvents) -> CalendarUpcomingDay(date = date, events = dayEvents) }
}

fun calendarTimelineKey(event: CalendarEvent): String =
    "cal_timeline_${event.anime.id}_${event.episode}"

fun calendarUpcomingEventKey(event: CalendarEvent): String =
    "cal_upcoming_${event.anime.id}_${event.episode}"

fun calendarUpcomingTimeKey(event: CalendarEvent): String =
    "cal_upcoming_time_${event.anime.id}_${event.episode}"

fun calendarUpcomingDayKey(date: LocalDate): String = "cal_upcoming_day_$date"

fun calendarUnavailableSubtitle(count: Int): String {
    val titles = count.coerceAtLeast(0)
    return "$titles watching title${if (titles == 1) "" else "s"} can't be placed on the calendar yet."
}

fun calendarUnavailableReason(anilistId: Int?, stateLabel: String): String = when {
    anilistId == null -> "No AniList match for this catalog entry - schedule unavailable."
    stateLabel == "No upcoming episodes listed" -> "AniList lists no upcoming episodes for this title."
    else -> "AniList schedule couldn't be loaded. Nothing is guessed."
}
