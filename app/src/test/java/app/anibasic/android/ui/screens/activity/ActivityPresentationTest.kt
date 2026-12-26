package app.anibasic.android.ui.screens.activity

import app.anibasic.android.domain.model.ActivityItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

class ActivityPresentationTest {

    private val utc = ZoneId.of("UTC")

    private fun item(
        animeId: Long = 1L,
        episode: Int = 3,
        total: Int? = 12,
        watchedAt: Long = Instant.parse("2025-01-15T09:05:00Z").toEpochMilli(),
        title: String = "Frieren",
    ) = ActivityItem(
        animeId = animeId,
        animeTitle = title,
        episodeNumber = episode,
        totalEpisodes = total,
        watchedAt = watchedAt,
        artworkUrl = null,
    )

    // ------------------------------------------------------------------ labels and formatting

    @Test
    fun `day labels use Today, Yesterday and locale weekday-month-day`() {
        val today = LocalDate.of(2025, 1, 15)
        val formatter = activityDayFormatter(Locale.US)

        assertEquals("Today", activityDayLabel(today, today, formatter))
        assertEquals("Yesterday", activityDayLabel(today.minusDays(1), today, formatter))
        assertEquals("Mon, Jan 13", activityDayLabel(today.minusDays(2), today, formatter))
    }

    @Test
    fun `time label formats in the requested zone and locale`() {
        val watchedAt = Instant.parse("2025-01-15T09:05:00Z").toEpochMilli()
        assertEquals("09:05", activityTimeLabel(watchedAt, utc, Locale.US))
        assertEquals(
            "14:35",
            activityTimeLabel(watchedAt, ZoneId.of("Asia/Kolkata"), Locale.US),
        )
    }

    @Test
    fun `episode label includes total only when known and day count uses ep`() {
        assertEquals("Episode 3 / 12", activityEpisodeLabel(item(episode = 3, total = 12)))
        assertEquals("Episode 4", activityEpisodeLabel(item(episode = 4, total = null)))
        assertEquals("5 ep", activityDayCountLabel(5))
        assertEquals("0 ep", activityDayCountLabel(-2))
    }

    @Test
    fun `episode key is derived from identity and not from list position`() {
        val a = item(animeId = 7L, episode = 2, watchedAt = 1000L)
        val b = item(animeId = 7L, episode = 3, watchedAt = 1000L)
        assertEquals("activity_ep_7_2_1000", activityEpisodeKey(a))
        assertNotEquals(activityEpisodeKey(a), activityEpisodeKey(b))
    }

    // ------------------------------------------------------------------ lazy timeline flattening

    @Test
    fun `timeline flattens day headers and episode rows in order with stable keys`() {
        val today = LocalDate.of(2025, 1, 15)
        val morning = Instant.parse("2025-01-15T08:00:00Z").toEpochMilli()
        val evening = Instant.parse("2025-01-15T20:30:00Z").toEpochMilli()
        val old = Instant.parse("2025-01-10T10:00:00Z").toEpochMilli()
        val days = listOf(
            ActivityDay(
                date = today,
                label = "Today",
                episodes = listOf(
                    item(animeId = 2L, episode = 4, watchedAt = evening),
                    item(animeId = 1L, episode = 1, watchedAt = morning),
                ),
            ),
            ActivityDay(
                date = today.minusDays(5),
                label = "Fri, Jan 10",
                episodes = listOf(item(animeId = 3L, episode = 9, total = null, watchedAt = old)),
            ),
        )

        val entries = buildActivityTimelineEntries(days, today = today, zone = utc, locale = Locale.US)

        assertEquals(5, entries.size)
        val header0 = entries[0] as ActivityTimelineEntry.DayHeader
        assertEquals("Today", header0.label)
        assertEquals(2, header0.episodeCount)
        assertEquals("activity_day_2025-01-15", header0.key)

        val firstEpisode = entries[1] as ActivityTimelineEntry.Episode
        assertEquals(2L, firstEpisode.item.animeId)
        assertEquals("20:30", firstEpisode.timeText)
        assertEquals("Today", firstEpisode.dayLabel)
        assertEquals("activity_ep_2_4_$evening", firstEpisode.key)

        val header1 = entries[3] as ActivityTimelineEntry.DayHeader
        assertEquals("Fri, Jan 10", header1.label)
        assertEquals(1, header1.episodeCount)
        val oldEpisode = entries[4] as ActivityTimelineEntry.Episode
        assertEquals("10:00", oldEpisode.timeText)
        assertEquals("Fri, Jan 10", oldEpisode.dayLabel)
    }

    @Test
    fun `duplicate exact episodes receive unique occurrence suffixes`() {
        val today = LocalDate.of(2025, 1, 15)
        val same = item(animeId = 5L, episode = 1, watchedAt = 1234L)
        val days = listOf(
            ActivityDay(
                date = today,
                label = "Today",
                episodes = listOf(same, same, same),
            ),
        )

        val keys = buildActivityTimelineEntries(days, today = today, zone = utc, locale = Locale.US)
            .filterIsInstance<ActivityTimelineEntry.Episode>()
            .map { it.key }

        assertEquals(
            listOf(
                "activity_ep_5_1_1234",
                "activity_ep_5_1_1234_2",
                "activity_ep_5_1_1234_3",
            ),
            keys,
        )
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun `empty days produce no timeline entries`() {
        assertTrue(buildActivityTimelineEntries(emptyList(), zone = utc, locale = Locale.US).isEmpty())
    }

    // ------------------------------------------------------------------ statistics formatting

    @Test
    fun `watch time uses minutes under an hour, floored hours and zero`() {
        assertEquals("0 h", activityWatchTimeText(0))
        assertEquals("0 h", activityWatchTimeText(-10))
        assertEquals("24 min", activityWatchTimeText(24))
        assertEquals("59 min", activityWatchTimeText(59))
        assertEquals("1 h", activityWatchTimeText(60))
        assertEquals("2 h", activityWatchTimeText(150))
    }

    @Test
    fun `streak and overview summary keep the 24 minute estimate explicit`() {
        assertEquals("\u2014", activityStreakText(0))
        assertEquals("1 day", activityStreakText(1))
        assertEquals("4 days", activityStreakText(4))
        assertEquals(
            "\u2248 2 h tracked \u00B7 4 days streak",
            activityOverviewSummary(activityWatchTimeText(120), activityStreakText(4)),
        )
        assertEquals(
            "Watch time estimated at 24 min per episode",
            activityEstimateNote(ACTIVITY_ESTIMATED_MINUTES_PER_EPISODE),
        )
        assertEquals(24, ACTIVITY_ESTIMATED_MINUTES_PER_EPISODE)
    }

    @Test
    fun `completion fraction and percent are clamped and handle an empty library`() {
        assertEquals(0f, activityCompletionFraction(0, 0), 0f)
        assertEquals(0.5f, activityCompletionFraction(2, 4), 0.0001f)
        assertEquals(1f, activityCompletionFraction(7, 4), 0.0001f)
        assertEquals(0f, activityCompletionFraction(-3, 4), 0.0001f)
        assertEquals(50, activityCompletionPercent(0.5f))
        assertEquals(33, activityCompletionPercent(0.334f))
        assertEquals(100, activityCompletionPercent(1.4f))
    }

    @Test
    fun `overview metrics expose real episode, hour and completed values`() {
        val stats = ActivityStats(episodesWatched = 10, estimatedWatchHours = 4, completed = 2)
        assertEquals(
            listOf(
                ActivityMetric("10", "Episodes"),
                ActivityMetric("4", "Hours"),
                ActivityMetric("2", "Completed"),
            ),
            activityOverviewMetrics(stats),
        )
    }

    @Test
    fun `status mix drops zero segments and keeps canonical order`() {
        val stats = ActivityStats(watching = 3, planning = 1, dropped = 2)
        assertEquals(
            listOf(
                ActivityStatusSlice("Watching", 3),
                ActivityStatusSlice("Planning", 1),
                ActivityStatusSlice("Dropped", 2),
            ),
            activityStatusSlices(stats),
        )
        assertTrue(activityStatusSlices(ActivityStats()).isEmpty())
    }

    @Test
    fun `genre bars normalise against the leading count`() {
        val stats = ActivityStats(
            topGenres = listOf(
                GenreSlice("Action", 4),
                GenreSlice("Drama", 2),
                GenreSlice("Comedy", 0),
            ),
        )
        val bars = activityGenreBars(stats)
        assertEquals(3, bars.size)
        assertEquals(1f, bars[0].fraction, 0.0001f)
        assertTrue(bars[0].isLeading)
        assertEquals(0.5f, bars[1].fraction, 0.0001f)
        assertFalse(bars[1].isLeading)
        assertEquals(0f, bars[2].fraction, 0.0001f)
        assertTrue(activityGenreBars(ActivityStats()).isEmpty())
    }

    @Test
    fun `month bars mark the latest month and keep zero months at zero`() {
        val stats = ActivityStats(
            monthlyEpisodes = listOf(
                MonthSlice("Aug", 0),
                MonthSlice("Sep", 1),
                MonthSlice("Oct", 10),
                MonthSlice("Nov", 5),
            ),
        )
        val bars = activityMonthBars(stats)
        assertEquals(4, bars.size)
        assertEquals(0f, bars[0].fraction, 0.0001f)
        assertEquals(0.12f, bars[1].fraction, 0.0001f)
        assertEquals(1f, bars[2].fraction, 0.0001f)
        assertEquals(0.5f, bars[3].fraction, 0.0001f)
        assertFalse(bars[2].isLatest)
        assertTrue(bars[3].isLatest)
        assertTrue(activityMonthBars(ActivityStats()).isEmpty())
    }
}
