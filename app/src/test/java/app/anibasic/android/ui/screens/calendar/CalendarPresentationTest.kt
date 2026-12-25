package app.anibasic.android.ui.screens.calendar

import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeFormat
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.ScheduleState
import app.anibasic.android.domain.phase3.CalendarEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneOffset
import java.util.Locale

class CalendarPresentationTest {

    private fun at(year: Int, month: Int, day: Int, hour: Int = 10, minute: Int = 0): LocalDateTime =
        LocalDateTime.of(year, month, day, hour, minute)

    private fun millis(value: LocalDateTime): Long =
        value.toInstant(ZoneOffset.UTC).toEpochMilli()

    private fun anime(
        id: Long = 1L,
        title: String = "Test Anime",
        studios: List<String> = emptyList(),
        genres: List<String> = emptyList(),
        episodeCount: Int? = 12,
        averageRating: Double? = null,
        format: AnimeFormat = AnimeFormat.TV,
        anilistId: Int? = 100,
    ): Anime = Anime(
        id = id,
        anilistId = anilistId,
        title = title,
        studios = studios,
        genres = genres,
        episodeCount = episodeCount,
        averageRating = averageRating,
        format = format,
    )

    private fun event(
        anime: Anime = anime(),
        episode: Int = 1,
        local: LocalDateTime = at(2026, 12, 25, 10),
        airingAtMillis: Long = millis(local),
    ): CalendarEvent = CalendarEvent(
        anime = anime,
        episode = episode,
        airingAtMillis = airingAtMillis,
        localDateTime = local,
    )

    private fun day(
        date: LocalDate,
        count: Int = 0,
        isToday: Boolean = false,
    ): CalendarDayCell = CalendarDayCell(date = date, count = count, isToday = isToday)

    private val today = LocalDate.of(2026, 12, 25)

    // ------------------------------------------------------------------ states and header copy

    @Test
    fun `empty state only appears after loading with an empty watching list`() {
        assertNull(calendarEmptyState(isLoading = true, watchingCount = 0))
        assertNull(calendarEmptyState(isLoading = true, watchingCount = 2))
        assertNull(calendarEmptyState(isLoading = false, watchingCount = 1))

        val copy = calendarEmptyState(isLoading = false, watchingCount = 0)
        assertEquals(CALENDAR_EMPTY_TITLE, copy!!.title)
        assertEquals("Nothing airing yet", copy.title)
        assertEquals(CALENDAR_EMPTY_MESSAGE, copy.message)
        assertTrue(copy.message.contains("Only real provider timestamps"))
    }

    @Test
    fun `subtitle uses the real season year and airing title count`() {
        assertEquals(
            "Fall 2026 · 3 titles this season",
            calendarSubtitle(AnimeSeason.FALL.label, 2026, 3),
        )
        assertEquals(
            "Fall 2026 · 1 title this season",
            calendarSubtitle(AnimeSeason.FALL.label, 2026, 1),
        )
        assertEquals(
            "Winter 2027 · your watching list",
            calendarSubtitle(AnimeSeason.WINTER.label, 2027, 0),
        )
        assertEquals(
            "Winter 2027 · your watching list",
            calendarSubtitle(AnimeSeason.WINTER.label, 2027, -4),
        )
    }

    @Test
    fun `day state keeps selected and today visually distinct`() {
        val selected = LocalDate.of(2026, 12, 24)
        val todayDate = LocalDate.of(2026, 12, 25)
        val other = LocalDate.of(2026, 12, 26)

        assertEquals(CalendarDayState.SELECTED_TODAY, calendarDayState(todayDate, todayDate, true))
        assertEquals(CalendarDayState.SELECTED, calendarDayState(selected, selected, false))
        assertEquals(CalendarDayState.TODAY, calendarDayState(todayDate, selected, true))
        assertEquals(CalendarDayState.NORMAL, calendarDayState(other, selected, false))
        // Today on a cell is independent of the selected date passed in.
        assertEquals(CalendarDayState.TODAY, calendarDayState(todayDate, selected, true))
    }

    // ------------------------------------------------------------------ navigation and filters

    @Test
    fun `mode and navigation labels follow the active mode`() {
        assertEquals("Month", calendarModeLabel(CalendarMode.MONTH))
        assertEquals("Week", calendarModeLabel(CalendarMode.WEEK))
        assertEquals("Upcoming", calendarModeLabel(CalendarMode.UPCOMING))

        assertEquals("Previous month", calendarPreviousNavLabel(CalendarMode.MONTH))
        assertEquals("Next month", calendarNextNavLabel(CalendarMode.MONTH))
        assertEquals("Previous week", calendarPreviousNavLabel(CalendarMode.WEEK))
        assertEquals("Next week", calendarNextNavLabel(CalendarMode.WEEK))
        // Upcoming has no date navigation; week wording is the safe fallback if reused.
        assertEquals("Previous week", calendarPreviousNavLabel(CalendarMode.UPCOMING))
        assertEquals("Next week", calendarNextNavLabel(CalendarMode.UPCOMING))
    }

    @Test
    fun `season and title filter labels reflect only real selections`() {
        val filters = listOf(
            CalendarAnimeFilter(animeId = 7L, title = "Frieren"),
            CalendarAnimeFilter(animeId = 9L, title = "Dandadan"),
        )

        assertEquals("All seasons", calendarSeasonFilterLabel(null))
        assertEquals("Fall", calendarSeasonFilterLabel(AnimeSeason.FALL))
        assertEquals("Filter by season", calendarSeasonFilterDescription(null))
        assertEquals("Filter by season, Fall", calendarSeasonFilterDescription(AnimeSeason.FALL))

        assertEquals("All titles", calendarTitleFilterLabel(null, filters))
        assertEquals("Frieren", calendarTitleFilterLabel(7L, filters))
        assertEquals("All titles", calendarTitleFilterLabel(99L, filters))
        assertEquals("Filter calendar by title", calendarTitleFilterDescription(null, filters))
        assertEquals("Filter calendar by title, Frieren", calendarTitleFilterDescription(7L, filters))
        assertEquals("Filter calendar by title", calendarTitleFilterDescription(99L, filters))
    }

    // ------------------------------------------------------------------ date labels

    @Test
    fun `month label and weekday headers are stable`() {
        assertEquals(
            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
            CALENDAR_WEEKDAY_HEADERS,
        )
        assertEquals(
            "December 2026",
            calendarMonthLabel(YearMonth.of(2026, 12), Locale.US),
        )
    }

    @Test
    fun `week range formats same month, cross month, cross year and single day`() {
        val sameMonth = listOf(
            day(LocalDate.of(2026, 12, 21)),
            day(LocalDate.of(2026, 12, 27)),
        )
        assertEquals("Dec 21 – 27, 2026", calendarWeekRangeLabel(sameMonth, Locale.US))

        val crossMonth = listOf(
            day(LocalDate.of(2026, 11, 30)),
            day(LocalDate.of(2026, 12, 6)),
        )
        assertEquals("Nov 30 – Dec 6, 2026", calendarWeekRangeLabel(crossMonth, Locale.US))

        val crossYear = listOf(
            day(LocalDate.of(2026, 12, 28)),
            day(LocalDate.of(2027, 1, 3)),
        )
        assertEquals("Dec 28, 2026 – Jan 3, 2027", calendarWeekRangeLabel(crossYear, Locale.US))

        val single = listOf(day(LocalDate.of(2026, 12, 25)))
        assertEquals("Dec 25, 2026", calendarWeekRangeLabel(single, Locale.US))

        assertTrue(calendarWeekRangeLabel(emptyList(), Locale.US).isEmpty())
    }

    @Test
    fun `selected day heading includes a date in month mode and counts real airings`() {
        assertEquals(
            "Sat, Dec 26 · 2 airing",
            calendarSelectedDayHeading(today.plusDays(1), today, count = 2, includeDate = true, locale = Locale.US),
        )
        assertEquals(
            "Today · Fri, Dec 25 · 1 airing",
            calendarSelectedDayHeading(today, today, count = 1, includeDate = true, locale = Locale.US),
        )
        assertEquals(
            "Saturday · 0 airing",
            calendarSelectedDayHeading(today.plusDays(1), today, count = 0, includeDate = false, locale = Locale.US),
        )
        assertEquals(
            "Today · Friday · 3 airing",
            calendarSelectedDayHeading(today, today, count = 3, includeDate = false, locale = Locale.US),
        )
    }

    @Test
    fun `upcoming day headings name today and tomorrow with real dates`() {
        assertEquals(
            "Airing Today (Friday, Dec 25)",
            calendarUpcomingDayHeading(today, today, Locale.US),
        )
        assertEquals(
            "Airing Tomorrow (Saturday, Dec 26)",
            calendarUpcomingDayHeading(today.plusDays(1), today, Locale.US),
        )
        assertEquals(
            "Monday, December 28",
            calendarUpcomingDayHeading(today.plusDays(3), today, Locale.US),
        )
        assertEquals("0 titles", calendarUpcomingDayCount(0))
        assertEquals("1 title", calendarUpcomingDayCount(1))
        assertEquals("4 titles", calendarUpcomingDayCount(4))
        assertEquals("0 titles", calendarUpcomingDayCount(-1))
    }

    // ------------------------------------------------------------------ counts and schedules

    @Test
    fun `airing episode and week labels singularize real counts`() {
        assertEquals("0 airing", calendarAiringCountLabel(0))
        assertEquals("1 airing", calendarAiringCountLabel(1))
        assertEquals("3 airing", calendarAiringCountLabel(3))
        assertEquals("0 airing", calendarAiringCountLabel(-3))

        assertEquals("0 episodes", calendarEpisodeCountLabel(0))
        assertEquals("1 episode", calendarEpisodeCountLabel(1))
        assertEquals("5 episodes", calendarEpisodeCountLabel(5))
        assertEquals("0 episodes", calendarEpisodeCountLabel(-2))

        val week = listOf(day(today, count = 2), day(today.plusDays(1), count = 1), day(today.plusDays(2), count = -3))
        assertEquals(3, calendarWeekEpisodeCount(week))
        assertEquals("1 more episode this week", calendarWeekRemainingLabel(1))
        assertEquals("3 more episodes this week", calendarWeekRemainingLabel(3))
        assertEquals("0 more episodes this week", calendarWeekRemainingLabel(-1))
    }

    @Test
    fun `upcoming summary and empty copy distinguish cached schedule availability`() {
        val a = event(anime(id = 1L), episode = 1)
        val b = event(anime(id = 2L), episode = 1)
        assertEquals("No upcoming episodes", calendarUpcomingSummary(emptyList()))
        assertEquals("1 episode scheduled", calendarUpcomingSummary(listOf(a)))
        assertEquals("2 episodes scheduled", calendarUpcomingSummary(listOf(a, b)))

        val cached = calendarUpcomingEmptyMessage(hasCachedSchedule = true)
        val uncached = calendarUpcomingEmptyMessage(hasCachedSchedule = false)
        assertTrue(cached.contains("No more scheduled episodes"))
        assertTrue(cached.contains("providers publish them"))
        assertTrue(uncached.contains("No schedule data yet"))
        assertTrue(uncached.contains("ask the provider"))
        assertFalse(cached == uncached)
    }

    // ------------------------------------------------------------------ row and card formatting

    @Test
    fun `local time helpers keep 24 hour and 12 hour device formatting`() {
        val morning = at(2026, 12, 25, 9, 5)
        assertEquals("09:05", calendarTimeText(morning, Locale.US))
        assertEquals("09:05 AM", calendarAmPmTimeText(morning, Locale.US))

        val evening = at(2026, 12, 25, 21, 7)
        assertEquals("21:07", calendarTimeText(evening, Locale.US))
        assertEquals("09:07 PM", calendarAmPmTimeText(evening, Locale.US))

        assertEquals("12:05 AM", calendarAmPmTimeText(at(2026, 12, 25, 0, 5), Locale.US))
        assertEquals("12:05 PM", calendarAmPmTimeText(at(2026, 12, 25, 12, 5), Locale.US))
    }

    @Test
    fun `episode labels pad numbers and join time with a clean separator`() {
        assertEquals("EP 03", calendarEpisodeLabel(3))
        assertEquals("EP 12", calendarEpisodeLabel(12))
        assertEquals("EP 103", calendarEpisodeLabel(103))
        assertEquals("Episode 3", calendarEpisodeNumberLabel(3))
        assertEquals("Episode 12", calendarEpisodeNumberLabel(12))
        assertEquals(
            "09:05 · EP 03",
            calendarTimeEpisodeLabel(at(2026, 12, 25, 9, 5), episode = 3, locale = Locale.US),
        )
    }

    @Test
    fun `rating studio genre and when lines use only real metadata`() {
        assertEquals("8.0", calendarFormatRating(8.0))
        assertEquals("7.3", calendarFormatRating(7.26))

        val full = anime(studios = listOf("  ", " MAPPA "), genres = listOf(" Action ", "Drama"))
        assertEquals("MAPPA · Action", calendarStudioGenre(full))
        assertEquals("MAPPA", calendarStudioGenre(anime(studios = listOf("MAPPA"), genres = listOf(" "))))
        assertEquals("Drama", calendarStudioGenre(anime(studios = emptyList(), genres = listOf("Drama"))))
        assertEquals("", calendarStudioGenre(anime(studios = listOf(" "), genres = emptyList())))

        assertEquals("Today 09:05", calendarWhenText(at(2026, 12, 25, 9, 5), today, Locale.US))
        assertEquals("Tomorrow 21:07", calendarWhenText(at(2026, 12, 26, 21, 7), today, Locale.US))
        assertEquals("Sun, Dec 27, 09:05", calendarWhenText(at(2026, 12, 27, 9, 5), today, Locale.US))
    }

    @Test
    fun `countdown status handles sub-minute minutes hours and aired boundaries`() {
        val airing = event(local = at(2026, 12, 25, 10, 0))
        val airingAt = airing.airingAtMillis

        assertEquals("In under a minute", calendarCountdownStatusText(airing, airingAt - 30_000L, today))
        assertEquals("In 1 min", calendarCountdownStatusText(airing, airingAt - 60_000L, today))
        assertEquals("In 2 mins", calendarCountdownStatusText(airing, airingAt - 120_000L, today))
        assertEquals("In 59 mins", calendarCountdownStatusText(airing, airingAt - 59L * 60_000L, today))
        assertEquals("In 1h 1m", calendarCountdownStatusText(airing, airingAt - 61L * 60_000L, today))
        assertEquals("Airing today", calendarCountdownStatusText(airing, airingAt, today))
        assertEquals("Airing today", calendarCountdownStatusText(airing, airingAt + 6L * 3_600_000L, today))
        assertEquals("Aired", calendarCountdownStatusText(airing, airingAt + 6L * 3_600_000L + 1L, today))

        val yesterday = event(local = at(2026, 12, 24, 10, 0))
        assertEquals("Aired", calendarCountdownStatusText(yesterday, millis(at(2026, 12, 25, 9, 0)), today))
        val tomorrow = event(local = at(2026, 12, 26, 10, 0))
        assertEquals("Scheduled", calendarCountdownStatusText(tomorrow, millis(at(2026, 12, 25, 9, 0)), today))
    }

    @Test
    fun `next countdown falls back to the status line once airing starts`() {
        val airing = event(local = at(2026, 12, 25, 10, 0))
        val airingAt = airing.airingAtMillis

        assertEquals("In 1h 0m", calendarNextCountdown(airing, airingAt - 3_600_000L, today))
        assertEquals("Airing today", calendarNextCountdown(airing, airingAt, today))
        assertEquals("Aired", calendarNextCountdown(airing, airingAt + 7L * 3_600_000L, today))
    }

    @Test
    fun `next progress clamps to real episode totals and unknown totals stay empty`() {
        val twelve = anime(id = 1L, episodeCount = 12)
        assertEquals(0.25f, calendarNextProgress(event(twelve, episode = 3)), 0.0001f)
        assertEquals(1f, calendarNextProgress(event(twelve, episode = 30)), 0.0001f)
        assertEquals(0f, calendarNextProgress(event(twelve, episode = 0)), 0.0001f)
        assertEquals(0f, calendarNextProgress(event(anime(episodeCount = null), episode = 3)), 0.0001f)
        assertEquals(0f, calendarNextProgress(event(anime(episodeCount = 0), episode = 3)), 0.0001f)

        assertEquals(24, calendarNextSegments(event(anime(episodeCount = null), episode = 1)))
        assertEquals(6, calendarNextSegments(event(anime(episodeCount = 1), episode = 1)))
        assertEquals(12, calendarNextSegments(event(twelve, episode = 1)))
        assertEquals(24, calendarNextSegments(event(anime(episodeCount = 60), episode = 1)))

        assertEquals("EP 3 / 12", calendarNextProgressLabel(event(twelve, episode = 3)))
        assertEquals("EP 3 / ?", calendarNextProgressLabel(event(anime(episodeCount = null), episode = 3)))
    }

    // ------------------------------------------------------------------ upcoming ordering and keys

    @Test
    fun `upcoming filter includes the current instant and preserves input order`() {
        val base = millis(at(2026, 12, 25, 10, 0))
        val past = event(anime(id = 1L), airingAtMillis = base - 1L)
        val now = event(anime(id = 2L), airingAtMillis = base)
        val future = event(anime(id = 3L), airingAtMillis = base + 1L)

        val result = calendarUpcomingEvents(listOf(future, past, now), nowMillis = base)
        assertEquals(listOf(3L, 2L), result.map { it.anime.id })
        assertTrue(calendarUpcomingEvents(listOf(past), base).isEmpty())
    }

    @Test
    fun `upcoming groups are chronological by local date with stable within-day ordering`() {
        val dayOne = at(2026, 12, 25, 14, 0)
        val dayOneLate = at(2026, 12, 25, 20, 0)
        val dayTwo = at(2026, 12, 26, 9, 0)
        val alpha = anime(id = 4L, title = "Alpha")
        val beta = anime(id = 2L, title = "Beta")
        val zeta = anime(id = 1L, title = "Zeta")
        val bleach = anime(id = 3L, title = "Bleach")
        val nextDay = anime(id = 5L, title = "Next Day")

        val groups = calendarGroupUpcoming(
            listOf(
                event(nextDay, episode = 1, local = dayTwo),
                event(bleach, episode = 1, local = dayOneLate),
                event(zeta, episode = 1, local = dayOne),
                event(beta, episode = 1, local = dayOne),
                event(alpha, episode = 1, local = dayOne),
            ),
        )

        assertEquals(listOf(today, today.plusDays(1)), groups.map { it.date })
        assertEquals(
            listOf("Alpha", "Beta", "Zeta", "Bleach"),
            groups[0].events.map { it.anime.title },
        )
        assertEquals(4, groups[0].titleCount)
        assertEquals(listOf("Next Day"), groups[1].events.map { it.anime.title })
        assertEquals(1, groups[1].titleCount)
        assertTrue(calendarGroupUpcoming(emptyList()).isEmpty())
    }

    @Test
    fun `stable keys use anime id and episode without depending on list position`() {
        val first = event(anime(id = 7L), episode = 3)
        val second = event(anime(id = 7L), episode = 4)
        val otherAnime = event(anime(id = 8L), episode = 3)

        assertEquals("cal_timeline_7_3", calendarTimelineKey(first))
        assertEquals("cal_upcoming_7_3", calendarUpcomingEventKey(first))
        assertEquals("cal_upcoming_time_7_3", calendarUpcomingTimeKey(first))
        assertEquals("cal_upcoming_day_2026-12-25", calendarUpcomingDayKey(today))

        assertEquals(3, setOf(
            calendarTimelineKey(first),
            calendarTimelineKey(second),
            calendarTimelineKey(otherAnime),
        ).size)
        assertEquals(3, setOf(
            calendarUpcomingEventKey(first),
            calendarUpcomingEventKey(second),
            calendarUpcomingEventKey(otherAnime),
        ).size)
        assertEquals(calendarTimelineKey(first), calendarTimelineKey(first.copy(airingAtMillis = 99L)))
    }

    // ------------------------------------------------------------------ unavailable and text hygiene

    @Test
    fun `unavailable subtitle and reasons explain real provider states`() {
        assertEquals(
            "1 watching title can't be placed on the calendar yet.",
            calendarUnavailableSubtitle(1),
        )
        assertEquals(
            "3 watching titles can't be placed on the calendar yet.",
            calendarUnavailableSubtitle(3),
        )
        assertEquals(
            "0 watching titles can't be placed on the calendar yet.",
            calendarUnavailableSubtitle(-2),
        )

        val noMatch = calendarUnavailableReason(anilistId = null, stateLabel = ScheduleState.UNAVAILABLE.label)
        assertTrue(noMatch.contains("No AniList match"))
        val noEpisodes = calendarUnavailableReason(
            anilistId = 42,
            stateLabel = ScheduleState.EMPTY.label,
        )
        assertTrue(noEpisodes.contains("no upcoming episodes"))
        val failed = calendarUnavailableReason(
            anilistId = 42,
            stateLabel = ScheduleState.UNAVAILABLE.label,
        )
        assertTrue(failed.contains("couldn't be loaded"))
        assertTrue(failed.contains("Nothing is guessed"))
    }

    @Test
    fun `presentation copy contains no mojibake sequences`() {
        val samples = listOf(
            CALENDAR_EMPTY_TITLE,
            CALENDAR_EMPTY_MESSAGE,
            CALENDAR_DAY_EMPTY_MESSAGE,
            calendarSubtitle(AnimeSeason.FALL.label, 2026, 2),
            calendarSelectedDayHeading(today, today, 2, includeDate = true, locale = Locale.US),
            calendarUpcomingDayHeading(today, today, Locale.US),
            calendarWeekRangeLabel(listOf(day(LocalDate.of(2026, 11, 30)), day(LocalDate.of(2026, 12, 6))), Locale.US),
            calendarStudioGenre(anime(studios = listOf("MAPPA"), genres = listOf("Action"))),
            calendarTimeEpisodeLabel(at(2026, 12, 25, 9, 5), episode = 3, locale = Locale.US),
            calendarUnavailableReason(anilistId = null, stateLabel = ScheduleState.UNAVAILABLE.label),
        )
        samples.forEach { text ->
            assertFalse("Mojibake in: $text", text.contains('Â'))
            assertFalse("Mojibake in: $text", text.contains('â'))
            assertTrue("Blank presentation copy", text.isNotBlank())
        }
    }
}
