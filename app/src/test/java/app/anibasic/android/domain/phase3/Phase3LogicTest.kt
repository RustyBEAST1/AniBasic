package app.anibasic.android.domain.phase3

import app.anibasic.android.domain.model.ActivityItem
import app.anibasic.android.domain.model.AiringEpisode
import app.anibasic.android.domain.model.AiringStatus
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeFormat
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.LibraryEntry
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.NotificationSettings
import app.anibasic.android.domain.model.NotificationType
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.RecommendationFeedbackAction
import app.anibasic.android.domain.model.RecommendationSection
import app.anibasic.android.domain.model.ScheduleState
import app.anibasic.android.domain.model.TrackingStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

/** Pure JVM tests for the Phase 3 logic: recommendations, calendar planning, notification planning and profile stats. */
class Phase3LogicTest {

    // ------------------------------------------------------------------ fixtures

    private fun anime(
        id: Long,
        title: String = "Title $id",
        genres: List<String> = emptyList(),
        tags: List<String> = emptyList(),
        studios: List<String> = emptyList(),
        format: AnimeFormat = AnimeFormat.TV,
        year: Int? = 2020,
        season: AnimeSeason = AnimeSeason.UNKNOWN,
        episodeCount: Int? = 12,
        airing: AiringStatus = AiringStatus.FINISHED,
        rating: Double? = 7.5,
        provider: Provider = Provider.ANILIST,
    ) = Anime(
        id = id,
        anilistId = id.toInt(),
        title = title,
        genres = genres,
        tags = tags,
        studios = studios,
        format = format,
        releaseYear = year,
        season = season,
        episodeCount = episodeCount,
        airingStatus = airing,
        averageRating = rating,
        sourceProvider = provider,
    )

    private fun tracked(
        anime: Anime,
        status: TrackingStatus,
        rating: Double? = null,
        current: Int = 0,
        favourite: Boolean = false,
        updatedAt: Long = 0L,
        finishDate: LocalDate? = null,
    ) = LibraryItem(
        anime = anime,
        entry = LibraryEntry(
            animeId = anime.id,
            status = status,
            currentEpisode = current,
            personalRating = rating,
            isFavourite = favourite,
            updatedAt = updatedAt,
            finishDate = finishDate,
        ),
    )

    private fun activity(animeId: Long, episode: Int, watchedAt: Long) = ActivityItem(
        animeId = animeId,
        animeTitle = "Title $animeId",
        episodeNumber = episode,
        totalEpisodes = null,
        watchedAt = watchedAt,
        artworkUrl = null,
    )

    private fun epochSeconds(iso: String): Long = Instant.parse(iso).epochSecond

    private fun epochMillis(iso: String): Long = Instant.parse(iso).toEpochMilli()

    private val july2026 = LocalDate.of(2026, 7, 15)

    // ------------------------------------------------------------------ RecommendationEngine

    @Test
    fun `recommendations exclude tracked titles and dislike or hide feedback`() {
        val anchor = anime(1, "Anchor", genres = listOf("Action", "Fantasy"), studios = listOf("Studio A"))
        val library = listOf(tracked(anchor, TrackingStatus.COMPLETED, rating = 9.0))
        val disliked = anime(2, "Disliked", genres = listOf("Action", "Fantasy"), studios = listOf("Studio A"))
        val hidden = anime(3, "Hidden", genres = listOf("Action", "Fantasy"), studios = listOf("Studio A"))
        val liked = anime(4, "Liked", genres = listOf("Action", "Fantasy"), studios = listOf("Studio A"))

        val result = RecommendationEngine.build(
            library = library,
            candidates = listOf(anchor.copy(), disliked, hidden, liked),
            trending = emptyList(),
            feedback = mapOf(
                2L to RecommendationFeedbackAction.DISLIKE,
                3L to RecommendationFeedbackAction.HIDE,
                4L to RecommendationFeedbackAction.LIKE,
            ),
            today = july2026,
        )

        assertEquals(listOf(4L), result.map { it.anime.id })
        assertEquals(RecommendationSection.BECAUSE_YOU_WATCHED, result.single().section)
        assertTrue(result.single().reason.contains("Studio A"))
    }

    @Test
    fun `each title appears in at most one section and tracked titles never return`() {
        val anchorA = anime(
            1,
            "Ember Blade",
            genres = listOf("Action", "Adventure", "Fantasy"),
            tags = listOf("Demons", "Swordplay"),
            studios = listOf("Studio A"),
            format = AnimeFormat.TV,
            year = 2020,
            rating = 8.9,
        )
        val anchorB = anime(
            2,
            "Quiet Harbor",
            genres = listOf("Drama", "Slice of Life"),
            studios = listOf("Studio B"),
            format = AnimeFormat.MOVIE,
            year = 1998,
            rating = 8.0,
        )
        val library = listOf(
            tracked(anchorA, TrackingStatus.COMPLETED, rating = 9.5, current = 24, updatedAt = 500),
            tracked(anchorB, TrackingStatus.WATCHING, rating = 7.0, current = 3, updatedAt = 400),
        )
        val candidates = listOf(
            anime(10, "Ember Blade", genres = listOf("Action", "Fantasy")),
            anime(11, "Ashfall", genres = listOf("Action", "Fantasy"), tags = listOf("Demons"), year = 2019, rating = 8.4),
            anime(12, "ashfall", genres = listOf("Action", "Fantasy"), tags = listOf("Demons"), year = 2021, rating = 8.1),
            anime(13, "Dawnblade", genres = listOf("Action", "Adventure"), tags = listOf("Swordplay"), year = 2021, rating = 8.7, airing = AiringStatus.AIRING),
            anime(14, "Night Harbor", genres = listOf("Drama"), studios = listOf("Studio B"), format = AnimeFormat.MOVIE, year = 1997, rating = 8.3),
            anime(15, "Glass Lantern", genres = listOf("Slice of Life", "Drama"), format = AnimeFormat.MOVIE, year = 1999, rating = 8.0),
            anime(16, "Storm Ledger", genres = listOf("Action", "Fantasy"), year = 2022, rating = 8.2, airing = AiringStatus.AIRING),
            anime(17, "Copper Tide", genres = listOf("Adventure", "Fantasy"), year = 2018, rating = 8.1),
            anime(18, "Silver Orchard", genres = listOf("Drama", "Fantasy"), year = 2016, rating = 7.9),
            anime(19, "Iron Meadow", genres = listOf("Action", "Slice of Life"), year = 2017, rating = 8.0),
            anime(20, "Hollow Crown", genres = listOf("Fantasy", "Adventure"), year = 2015, rating = 8.3),
        )

        val result = RecommendationEngine.build(
            library = library,
            candidates = candidates,
            trending = emptyList(),
            today = july2026,
        )

        assertTrue(result.isNotEmpty())
        val ids = result.map { it.anime.id }
        val titles = result.map { it.anime.preferredTitle.lowercase(Locale.ROOT) }
        assertEquals("an id must appear at most once", ids.distinct().size, ids.size)
        assertEquals("a title must appear at most once", titles.distinct().size, titles.size)
        assertTrue("tracked titles must never be recommended", ids.none { it == 1L || it == 2L })
        assertTrue("Ashfall must only appear once across letter case", ids.count { it == 11L || it == 12L } == 1)
        assertEquals(
            "sections must be returned in declaration order",
            result.map { it.section.ordinal }.sorted(),
            result.map { it.section.ordinal },
        )
        assertTrue(result.all { it.reason.isNotBlank() })
        assertTrue(result.all { it.score.isFinite() })
        val sections = result.map { it.section }.toSet()
        assertTrue(sections.contains(RecommendationSection.BECAUSE_YOU_WATCHED))
        assertTrue(sections.contains(RecommendationSection.SIMILAR))
    }

    @Test
    fun `like feedback boosts a candidate above a similarly matched peer`() {
        val anchor = anime(1, "Anchor", genres = listOf("Action"), studios = listOf("Studio X"), rating = 8.0)
        val peerA = anime(2, "Peer A", genres = listOf("Action"), studios = listOf("Studio X"), rating = 8.0)
        val peerB = anime(3, "Peer B", genres = listOf("Action"), studios = listOf("Studio X"), rating = 8.0)

        val result = RecommendationEngine.build(
            library = listOf(tracked(anchor, TrackingStatus.COMPLETED, rating = 8.0)),
            candidates = listOf(peerA, peerB),
            trending = emptyList(),
            feedback = mapOf(3L to RecommendationFeedbackAction.LIKE),
            today = july2026,
        )

        val because = result.filter { it.section == RecommendationSection.BECAUSE_YOU_WATCHED }
        assertEquals(listOf(3L, 2L), because.map { it.anime.id })
        assertEquals(2.0, because[0].score - because[1].score, 0.0001)
    }

    @Test
    fun `hidden gems only picks well rated titles beyond the popular head`() {
        val anchor = anime(1, "Anchor", genres = listOf("Drama"), format = AnimeFormat.TV, year = 2020, rating = 8.0)
        val popularHead = anime(23, "Popular Head", genres = listOf("Mystery"), format = AnimeFormat.MOVIE, year = 1990, rating = 9.0)
        val filler = (10L..15L).map { id ->
            anime(id, "Filler $id", genres = listOf("Mystery"), format = AnimeFormat.MOVIE, year = 1990, rating = 6.0)
        }
        val gemA = anime(20, "Gem A", genres = listOf("Mystery"), format = AnimeFormat.MOVIE, year = 1990, rating = 8.5)
        val gemB = anime(21, "Gem B", genres = listOf("Mystery"), format = AnimeFormat.MOVIE, year = 1990, rating = 8.9)
        val lowRated = anime(22, "Low Rated", genres = listOf("Mystery"), format = AnimeFormat.MOVIE, year = 1990, rating = 7.0)

        val result = RecommendationEngine.build(
            library = listOf(tracked(anchor, TrackingStatus.COMPLETED, rating = 8.0)),
            candidates = listOf(popularHead) + filler + listOf(gemA, gemB, lowRated),
            trending = emptyList(),
            today = july2026,
        )

        val gems = result.filter { it.section == RecommendationSection.HIDDEN_GEMS }
        // Emitted in provider list order (the first seven entries are the "popular head" and never gems).
        assertEquals(listOf(20L, 21L), gems.map { it.anime.id })
        assertEquals(8.5, gems[0].score, 0.0001)
        assertEquals(8.9, gems[1].score, 0.0001)
        assertEquals("Rated 8.9/10 by the catalog and lower on the provider's popular list.", gems[1].reason)
        assertTrue(result.none { it.anime.id == 23L || it.anime.id == 22L || it.anime.id in 10L..15L })
    }

    @Test
    fun `trending this season keeps provider order and needs airing or current season`() {
        val airingOld = anime(100, "Old Airing", year = 2015, airing = AiringStatus.AIRING)
        val newThisSeason = anime(101, "Summer Premiere", year = 2026, season = AnimeSeason.SUMMER)
        val oldFinished = anime(102, "Old Finished", year = 2010, season = AnimeSeason.WINTER)
        val airingTwo = anime(103, "Second Airing", year = 2024, airing = AiringStatus.AIRING)

        val result = RecommendationEngine.build(
            library = emptyList(),
            candidates = emptyList(),
            trending = listOf(airingOld, newThisSeason, oldFinished, airingTwo),
            today = july2026,
        )

        val trending = result.filter { it.section == RecommendationSection.TRENDING_SEASON }
        assertEquals(listOf(100L, 101L, 103L), trending.map { it.anime.id })
        assertEquals(100.0, trending[0].score, 0.0001)
        assertEquals(99.0, trending[1].score, 0.0001)
        assertEquals(98.0, trending[2].score, 0.0001)
        assertEquals("Airing now on ${Provider.ANILIST.displayName}.", trending[0].reason)
        assertEquals("New this Summer 2026 on ${Provider.ANILIST.displayName}.", trending[1].reason)
        assertTrue(result.none { it.anime.id == 102L })
    }

    @Test
    fun `engine returns nothing when every candidate is already tracked`() {
        val library = (1L..3L).map { id ->
            tracked(
                anime(id, "Show $id", genres = listOf("Action"), studios = listOf("Studio A")),
                TrackingStatus.COMPLETED,
                rating = 8.0,
            )
        }
        val result = RecommendationEngine.build(
            library = library,
            candidates = library.map { it.anime },
            trending = library.map { it.anime },
            today = july2026,
        )
        assertTrue(result.isEmpty())
    }

    // ------------------------------------------------------------------ CalendarPlanner

    @Test
    fun `calendar events convert to local time and drop hidden, unavailable and duplicate episodes`() {
        val alpha = anime(1, "Alpha", airing = AiringStatus.AIRING)
        val unavailable = anime(2, "Unavailable", airing = AiringStatus.AIRING)
        val hiddenShow = anime(3, "Hidden Show", airing = AiringStatus.AIRING)
        val empty = anime(4, "Empty", airing = AiringStatus.AIRING)

        val firstAt = epochSeconds("2026-07-10T15:30:00Z")
        val secondAt = epochSeconds("2026-07-11T15:30:00Z")
        val entries = listOf(
            CalendarScheduleEntry(
                anime = alpha,
                state = ScheduleState.OK,
                episodes = listOf(
                    AiringEpisode(1, firstAt),
                    AiringEpisode(1, firstAt),
                    AiringEpisode(2, secondAt),
                ),
            ),
            CalendarScheduleEntry(
                anime = unavailable,
                state = ScheduleState.UNAVAILABLE,
                episodes = listOf(AiringEpisode(1, firstAt)),
            ),
            CalendarScheduleEntry(
                anime = hiddenShow,
                state = ScheduleState.OK,
                episodes = listOf(AiringEpisode(1, firstAt)),
            ),
            CalendarScheduleEntry(anime = empty, state = ScheduleState.EMPTY, episodes = emptyList()),
        )

        val tokyo = ZoneId.of("Asia/Tokyo")
        val events = CalendarPlanner.events(entries, hiddenAnimeIds = setOf(3L), zone = tokyo)

        assertEquals(2, events.size)
        assertEquals(listOf(1L, 1L), events.map { it.anime.id })
        assertEquals(listOf(1, 2), events.map { it.episode })
        assertEquals(epochMillis("2026-07-10T15:30:00Z"), events[0].airingAtMillis)
        assertEquals(LocalDateTime.of(2026, 7, 11, 0, 30), events[0].localDateTime)
        assertEquals(LocalDateTime.of(2026, 7, 12, 0, 30), events[1].localDateTime)

        // The same instant lands on the previous day in a negative-offset zone.
        val losAngeles = ZoneId.of("America/Los_Angeles")
        val pacific = CalendarPlanner.events(entries, hiddenAnimeIds = setOf(3L), zone = losAngeles)
        assertEquals(LocalDateTime.of(2026, 7, 10, 8, 30), pacific[0].localDateTime)
        assertEquals(LocalDate.of(2026, 7, 10), pacific[0].localDateTime.toLocalDate())
    }

    @Test
    fun `calendar events are sorted by air time and title`() {
        val alpha = anime(1, "Alpha", airing = AiringStatus.AIRING)
        val beta = anime(2, "Beta", airing = AiringStatus.AIRING)
        val t1 = epochSeconds("2026-07-10T09:00:00Z")
        val t2 = epochSeconds("2026-07-10T12:00:00Z")
        val entries = listOf(
            CalendarScheduleEntry(beta, ScheduleState.OK, listOf(AiringEpisode(1, t2))),
            CalendarScheduleEntry(alpha, ScheduleState.OK, listOf(AiringEpisode(1, t2), AiringEpisode(2, t1))),
        )
        val events = CalendarPlanner.events(entries, zone = ZoneOffset.UTC)
        assertEquals(listOf(1L to 2, 1L to 1, 2L to 1), events.map { it.anime.id to it.episode })
    }

    @Test
    fun `next, today, upcoming, on-date and between filters use local dates`() {
        val alpha = anime(1, "Alpha", airing = AiringStatus.AIRING)
        val beta = anime(2, "Beta", airing = AiringStatus.AIRING)
        val entries = listOf(
            CalendarScheduleEntry(
                alpha,
                ScheduleState.OK,
                listOf(
                    AiringEpisode(5, epochSeconds("2026-07-10T09:00:00Z")),
                    AiringEpisode(6, epochSeconds("2026-07-12T18:00:00Z")),
                ),
            ),
            CalendarScheduleEntry(beta, ScheduleState.OK, listOf(AiringEpisode(1, epochSeconds("2026-07-10T20:00:00Z")))),
        )
        val events = CalendarPlanner.events(entries, zone = ZoneOffset.UTC)
        val day = LocalDate.of(2026, 7, 10)

        val morning = epochMillis("2026-07-10T08:00:00Z")
        val midMorning = epochMillis("2026-07-10T10:00:00Z")
        val afterEverything = epochMillis("2026-07-13T00:00:00Z")

        assertEquals(1L to 5, CalendarPlanner.nextEvent(events, morning)?.let { it.anime.id to it.episode })
        assertEquals(2L to 1, CalendarPlanner.nextEvent(events, midMorning)?.let { it.anime.id to it.episode })
        assertNull(CalendarPlanner.nextEvent(events, afterEverything))
        assertEquals(1L to 5, CalendarPlanner.nextEvent(events, epochMillis("2026-07-10T09:00:00Z"))?.let { it.anime.id to it.episode })

        assertEquals(listOf(1L to 5, 2L to 1), CalendarPlanner.todayEvents(events, day).map { it.anime.id to it.episode })
        assertTrue(CalendarPlanner.todayEvents(events, LocalDate.of(2026, 7, 11)).isEmpty())

        assertEquals(listOf(2L to 1, 1L to 6), CalendarPlanner.upcomingEvents(events, midMorning).map { it.anime.id to it.episode })
        assertEquals(3, CalendarPlanner.upcomingEvents(events, morning).size)

        assertEquals(listOf(1L to 6), CalendarPlanner.eventsOnDate(events, LocalDate.of(2026, 7, 12)).map { it.anime.id to it.episode })

        assertEquals(
            listOf(1L to 5, 2L to 1),
            CalendarPlanner.eventsBetween(events, day, LocalDate.of(2026, 7, 11)).map { it.anime.id to it.episode },
        )
        assertEquals(
            listOf(1L to 5, 2L to 1, 1L to 6),
            CalendarPlanner.eventsBetween(events, day, LocalDate.of(2026, 7, 12)).map { it.anime.id to it.episode },
        )
    }

    @Test
    fun `monthCells builds a monday first grid padded with nulls`() {
        // 1 July 2026 is a Wednesday -> two leading blanks, 31 days, padded to five rows.
        val july = CalendarPlanner.monthCells(YearMonth.of(2026, 7))
        assertEquals(35, july.size)
        assertNull(july[0])
        assertNull(july[1])
        assertEquals(LocalDate.of(2026, 7, 1), july[2])
        assertEquals(LocalDate.of(2026, 7, 31), july[32])
        assertNull(july[33])
        assertNull(july[34])

        // 1 February 2027 is a Monday and the month has 28 days -> exactly four full rows, no padding.
        val february = CalendarPlanner.monthCells(YearMonth.of(2027, 2))
        assertEquals(28, february.size)
        assertEquals(LocalDate.of(2027, 2, 1), february.first())
        assertEquals(LocalDate.of(2027, 2, 28), february.last())
        assertTrue(february.all { it != null })
    }

    @Test
    fun `weekDays returns monday to sunday and honours offsets`() {
        val friday = LocalDate.of(2026, 7, 10)
        assertEquals(
            listOf(
                LocalDate.of(2026, 7, 6),
                LocalDate.of(2026, 7, 7),
                LocalDate.of(2026, 7, 8),
                LocalDate.of(2026, 7, 9),
                LocalDate.of(2026, 7, 10),
                LocalDate.of(2026, 7, 11),
                LocalDate.of(2026, 7, 12),
            ),
            CalendarPlanner.weekDays(friday),
        )
        assertEquals(LocalDate.of(2026, 7, 13), CalendarPlanner.weekDays(friday, 1).first())
        assertEquals(LocalDate.of(2026, 7, 19), CalendarPlanner.weekDays(friday, 1).last())
        assertEquals(LocalDate.of(2026, 6, 29), CalendarPlanner.weekDays(friday, -1).first())
        assertEquals(7, CalendarPlanner.weekDays(friday, 52).size)
        // Anchoring on a Monday keeps that same day as the start of the week.
        assertEquals(LocalDate.of(2026, 7, 6), CalendarPlanner.weekDays(LocalDate.of(2026, 7, 6)).first())
    }

    @Test
    fun `countdownText formats past, sub-minute, minutes, hours and days`() {
        assertEquals("Airing now", CalendarPlanner.countdownText(0L))
        assertEquals("Airing now", CalendarPlanner.countdownText(-5_000L))
        assertEquals("Under a minute", CalendarPlanner.countdownText(59_000L))
        assertEquals("1m", CalendarPlanner.countdownText(60_000L))
        assertEquals("59m", CalendarPlanner.countdownText(59L * 60_000L + 59_000L))
        assertEquals("1h 0m", CalendarPlanner.countdownText(60L * 60_000L))
        assertEquals("3h 25m", CalendarPlanner.countdownText((3L * 60L + 25L) * 60_000L + 30_000L))
        assertEquals("1d 0h", CalendarPlanner.countdownText(24L * 60L * 60_000L))
        assertEquals("2d 3h", CalendarPlanner.countdownText((2L * 24L + 3L) * 60L * 60_000L + 50L * 60_000L))
    }

    // ------------------------------------------------------------------ NotificationPlanner

    @Test
    fun `inQuietHours handles wrapping, non-wrapping and disabled ranges`() {
        val wrap = NotificationSettings(quietHoursEnabled = true, quietStartHour = 22, quietEndHour = 7)
        assertTrue(NotificationPlanner.inQuietHours(wrap, LocalTime.of(22, 0)))
        assertTrue(NotificationPlanner.inQuietHours(wrap, LocalTime.of(23, 30)))
        assertTrue(NotificationPlanner.inQuietHours(wrap, LocalTime.of(0, 0)))
        assertTrue(NotificationPlanner.inQuietHours(wrap, LocalTime.of(2, 0)))
        assertTrue(NotificationPlanner.inQuietHours(wrap, LocalTime.of(6, 59)))
        assertFalse(NotificationPlanner.inQuietHours(wrap, LocalTime.of(7, 0)))
        assertFalse(NotificationPlanner.inQuietHours(wrap, LocalTime.of(21, 59)))
        assertFalse(NotificationPlanner.inQuietHours(wrap, LocalTime.of(12, 0)))

        val day = NotificationSettings(quietHoursEnabled = true, quietStartHour = 13, quietEndHour = 15)
        assertFalse(NotificationPlanner.inQuietHours(day, LocalTime.of(12, 59)))
        assertTrue(NotificationPlanner.inQuietHours(day, LocalTime.of(13, 0)))
        assertTrue(NotificationPlanner.inQuietHours(day, LocalTime.of(14, 59)))
        assertFalse(NotificationPlanner.inQuietHours(day, LocalTime.of(15, 0)))

        val empty = NotificationSettings(quietHoursEnabled = true, quietStartHour = 10, quietEndHour = 10)
        assertFalse(NotificationPlanner.inQuietHours(empty, LocalTime.of(10, 0)))
        assertFalse(NotificationPlanner.inQuietHours(empty, LocalTime.of(3, 0)))

        val disabled = wrap.copy(quietHoursEnabled = false)
        assertFalse(NotificationPlanner.inQuietHours(disabled, LocalTime.of(23, 0)))
    }

    @Test
    fun `canDeliver enforces switches, status, visibility, selected titles and quiet hours`() {
        val base = NotificationSettings(
            masterEnabled = true,
            newEpisodeEnabled = true,
            upcomingReminderEnabled = true,
            airingSoonEnabled = false,
            quietHoursEnabled = false,
            selectedOnly = false,
        )
        val noon = LocalDateTime.of(2026, 7, 10, 12, 0)
        val lateNight = LocalDateTime.of(2026, 7, 10, 23, 0)

        assertTrue(NotificationPlanner.canDeliver(base, NotificationType.NEW_EPISODE, 1L, TrackingStatus.WATCHING, false, noon))
        assertTrue(NotificationPlanner.canDeliver(base, NotificationType.UPCOMING_EPISODE, 1L, TrackingStatus.WATCHING, false, noon))

        // Master switch and per-category switches.
        assertFalse(NotificationPlanner.canDeliver(base.copy(masterEnabled = false), NotificationType.NEW_EPISODE, 1L, TrackingStatus.WATCHING, false, noon))
        assertFalse(NotificationPlanner.canDeliver(base.copy(newEpisodeEnabled = false), NotificationType.NEW_EPISODE, 1L, TrackingStatus.WATCHING, false, noon))
        assertFalse(NotificationPlanner.canDeliver(base, NotificationType.AIRING_SOON, 1L, TrackingStatus.WATCHING, false, noon))
        assertFalse(NotificationPlanner.canDeliver(base, NotificationType.WATCHLIST_REMINDER, 1L, TrackingStatus.WATCHING, false, noon))

        // Only Watching titles may alert.
        assertFalse(NotificationPlanner.canDeliver(base, NotificationType.NEW_EPISODE, 1L, null, false, noon))
        for (status in listOf(TrackingStatus.COMPLETED, TrackingStatus.DROPPED, TrackingStatus.PLANNING, TrackingStatus.ON_HOLD)) {
            assertFalse("status $status must not alert", NotificationPlanner.canDeliver(base, NotificationType.NEW_EPISODE, 1L, status, false, noon))
        }

        // Hidden from calendar.
        assertFalse(NotificationPlanner.canDeliver(base, NotificationType.NEW_EPISODE, 1L, TrackingStatus.WATCHING, true, noon))

        // Selected titles only.
        val selectedEmpty = base.copy(selectedOnly = true)
        assertFalse(NotificationPlanner.canDeliver(selectedEmpty, NotificationType.NEW_EPISODE, 1L, TrackingStatus.WATCHING, false, noon))
        val selectedOne = base.copy(selectedOnly = true, selectedAnimeIds = setOf(1L))
        assertTrue(NotificationPlanner.canDeliver(selectedOne, NotificationType.NEW_EPISODE, 1L, TrackingStatus.WATCHING, false, noon))
        assertFalse(NotificationPlanner.canDeliver(selectedOne, NotificationType.NEW_EPISODE, 2L, TrackingStatus.WATCHING, false, noon))

        // Quiet hours (22 -> 7).
        val quiet = base.copy(quietHoursEnabled = true, quietStartHour = 22, quietEndHour = 7)
        assertFalse(NotificationPlanner.canDeliver(quiet, NotificationType.NEW_EPISODE, 1L, TrackingStatus.WATCHING, false, lateNight))
        assertTrue(NotificationPlanner.canDeliver(quiet, NotificationType.NEW_EPISODE, 1L, TrackingStatus.WATCHING, false, noon))
    }

    @Test
    fun `planForEpisode schedules an upcoming reminder only inside its window`() {
        val airingAt = epochMillis("2026-07-10T12:00:00Z")
        val upcomingOnly = NotificationSettings(
            upcomingReminderEnabled = true,
            airingSoonEnabled = false,
            newEpisodeEnabled = false,
            reminderMinutes = 30,
            quietHoursEnabled = false,
        )

        // 45 minutes before airing, the 30-minute reminder is still 15 minutes ahead.
        val fortyFiveMinutesBefore = airingAt - 45L * 60_000L
        val alerts = NotificationPlanner.planForEpisode(1L, "Alpha", 5, airingAt, upcomingOnly, fortyFiveMinutesBefore)
        assertEquals(listOf(NotificationType.UPCOMING_EPISODE), alerts.map { it.type })
        val alert = alerts.single()
        val reminderAt = airingAt - 30L * 60_000L
        assertEquals(reminderAt, alert.scheduledFor)
        assertEquals("upcoming_1_5_$reminderAt", alert.dedupeKey)
        assertTrue(alert.title.contains("Alpha"))
        assertTrue(alert.title.contains("Episode 5"))
        assertEquals("Starts in 30 minutes.", alert.body)

        // The reminder moment has already passed: stale reminders are not sent late.
        val tenMinutesBefore = airingAt - 10L * 60_000L
        assertTrue(NotificationPlanner.planForEpisode(1L, "Alpha", 5, airingAt, upcomingOnly, tenMinutesBefore).isEmpty())
        val nineMinutesBefore = airingAt - 9L * 60_000L
        assertTrue(NotificationPlanner.planForEpisode(1L, "Alpha", 5, airingAt, upcomingOnly, nineMinutesBefore).isEmpty())

        // The reminder is more than 24 hours away.
        val twoDaysBefore = airingAt - 48L * 60L * 60_000L
        assertTrue(NotificationPlanner.planForEpisode(1L, "Alpha", 5, airingAt, upcomingOnly, twoDaysBefore).isEmpty())

        // Exactly 24 hours between now and the reminder is still inside the window.
        val exactlyOneDayBeforeReminder = reminderAt - 24L * 60L * 60_000L
        assertEquals(
            listOf(NotificationType.UPCOMING_EPISODE),
            NotificationPlanner.planForEpisode(1L, "Alpha", 5, airingAt, upcomingOnly, exactlyOneDayBeforeReminder).map { it.type },
        )

        // The category switch is respected.
        assertTrue(
            NotificationPlanner.planForEpisode(
                1L,
                "Alpha",
                5,
                airingAt,
                upcomingOnly.copy(upcomingReminderEnabled = false),
                fortyFiveMinutesBefore,
            ).isEmpty(),
        )
    }

    @Test
    fun `planForEpisode emits airing soon inside the hour and the release for 48 hours after`() {
        val airingAt = epochMillis("2026-07-10T12:00:00Z")
        val soonOnly = NotificationSettings(
            upcomingReminderEnabled = false,
            airingSoonEnabled = true,
            newEpisodeEnabled = false,
            quietHoursEnabled = false,
        )
        val releaseOnly = soonOnly.copy(airingSoonEnabled = false, newEpisodeEnabled = true)

        // Airing soon: inclusive window [now, now + 60 min].
        assertTrue(NotificationPlanner.planForEpisode(1L, "Alpha", 5, airingAt, soonOnly, airingAt - 61L * 60_000L).isEmpty())
        val atWindowStart = NotificationPlanner.planForEpisode(1L, "Alpha", 5, airingAt, soonOnly, airingAt - 60L * 60_000L)
        assertEquals(listOf(NotificationType.AIRING_SOON), atWindowStart.map { it.type })
        assertEquals(airingAt, atWindowStart.single().scheduledFor)
        assertEquals("soon_1_5_$airingAt", atWindowStart.single().dedupeKey)
        assertEquals("Episode 5 starts within the hour.", atWindowStart.single().body)
        assertEquals(
            listOf(NotificationType.AIRING_SOON),
            NotificationPlanner.planForEpisode(1L, "Alpha", 5, airingAt, soonOnly, airingAt).map { it.type },
        )
        assertTrue(NotificationPlanner.planForEpisode(1L, "Alpha", 5, airingAt, soonOnly, airingAt + 1L).isEmpty())

        // New episode: inclusive window [airingAt - 48h, airingAt].
        assertTrue(NotificationPlanner.planForEpisode(1L, "Alpha", 5, airingAt, releaseOnly, airingAt - 1L).isEmpty())
        val released = NotificationPlanner.planForEpisode(1L, "Alpha", 5, airingAt, releaseOnly, airingAt)
        assertEquals(listOf(NotificationType.NEW_EPISODE), released.map { it.type })
        assertEquals("released_1_5_$airingAt", released.single().dedupeKey)
        assertEquals(airingAt, released.single().scheduledFor)
        assertEquals(
            listOf(NotificationType.NEW_EPISODE),
            NotificationPlanner.planForEpisode(1L, "Alpha", 5, airingAt, releaseOnly, airingAt + 48L * 60L * 60_000L).map { it.type },
        )
        assertTrue(NotificationPlanner.planForEpisode(1L, "Alpha", 5, airingAt, releaseOnly, airingAt + 48L * 60L * 60_000L + 1L).isEmpty())
    }

    @Test
    fun `planForEpisode can emit airing soon and the release together at air time`() {
        val airingAt = epochMillis("2026-07-10T12:00:00Z")
        val settings = NotificationSettings(
            upcomingReminderEnabled = true,
            airingSoonEnabled = true,
            newEpisodeEnabled = true,
            reminderMinutes = 30,
            quietHoursEnabled = false,
        )
        val alerts = NotificationPlanner.planForEpisode(1L, "Alpha", 5, airingAt, settings, airingAt)
        assertEquals(listOf(NotificationType.AIRING_SOON, NotificationType.NEW_EPISODE), alerts.map { it.type })
        assertEquals(2, alerts.map { it.dedupeKey }.distinct().size)
        assertTrue(alerts.none { it.type == NotificationType.UPCOMING_EPISODE })
    }

    @Test
    fun `watchlist reminder respects its toggle and shares one frequency bucket key`() {
        val disabled = NotificationSettings(watchlistReminderEnabled = false, frequencyHours = 6)
        assertNull(NotificationPlanner.watchlistReminder(1L, "Alpha", 3, disabled, 0L))

        val enabled = NotificationSettings(watchlistReminderEnabled = true, frequencyHours = 6)
        val atZero = NotificationPlanner.watchlistReminder(1L, "Alpha", 3, enabled, 0L)
        assertNotNull(atZero)
        assertEquals(NotificationType.WATCHLIST_REMINDER, atZero!!.type)
        assertEquals("Still watching Alpha?", atZero.title)
        assertEquals("You're on episode 3.", atZero.body)
        assertEquals("watchlist_0_6", NotificationPlanner.watchlistBucketKey(enabled, 0L))
        assertEquals("watchlist_1_0_6", atZero.dedupeKey)

        // Inside the same window the bucket key is unchanged; the next window produces a new key.
        val oneHour = 60L * 60L * 1000L
        assertEquals(NotificationPlanner.watchlistBucketKey(enabled, 0L), NotificationPlanner.watchlistBucketKey(enabled, oneHour))
        assertEquals("watchlist_1_6", NotificationPlanner.watchlistBucketKey(enabled, 6L * oneHour))
        assertTrue(NotificationPlanner.watchlistBucketKey(enabled, 0L) != NotificationPlanner.watchlistBucketKey(enabled, 6L * oneHour))

        // Frequency is coerced into 1..24 hours.
        assertEquals("watchlist_0_1", NotificationPlanner.watchlistBucketKey(enabled.copy(frequencyHours = 0), 0L))
        assertEquals("watchlist_0_24", NotificationPlanner.watchlistBucketKey(enabled.copy(frequencyHours = 99), 0L))

        // Before any episode is logged the body falls back to a neutral nudge.
        val unstarted = NotificationPlanner.watchlistReminder(1L, "Alpha", 0, enabled, 0L)
        assertEquals("It's waiting for you in Watching.", unstarted!!.body)
    }

    // ------------------------------------------------------------------ ProfileStatsCalculator

    @Test
    fun `profile stats count statuses, episodes, watch time and favourites from stored data`() {
        val completed = anime(1, "Completed", genres = listOf("Action", "Fantasy"), episodeCount = 24)
        val completedNoTotal = anime(2, "Completed Unknown Length", genres = listOf("Action"), episodeCount = null)
        val watching = anime(3, "Watching", genres = listOf("Fantasy", "Drama"), episodeCount = 12)
        val planned = anime(4, "Planned", genres = listOf("Comedy", "Action"), episodeCount = 12)
        val onHold = anime(5, "On Hold", genres = listOf("Drama"), episodeCount = 12)
        val dropped = anime(6, "Dropped", genres = listOf("Horror", "Horror"), episodeCount = 12)

        val library = listOf(
            tracked(completed, TrackingStatus.COMPLETED, current = 20, favourite = true, finishDate = LocalDate.of(2024, 3, 1), updatedAt = 10),
            tracked(completedNoTotal, TrackingStatus.COMPLETED, current = 0, finishDate = null, updatedAt = epochMillis("2024-06-01T10:00:00Z")),
            tracked(watching, TrackingStatus.WATCHING, current = 5, updatedAt = 20),
            tracked(planned, TrackingStatus.PLANNING, current = 0, updatedAt = 30),
            tracked(onHold, TrackingStatus.ON_HOLD, current = 2, favourite = true, updatedAt = 40),
            tracked(dropped, TrackingStatus.DROPPED, current = 9, updatedAt = 50),
        )

        val stats = ProfileStatsCalculator.compute(library, zone = ZoneOffset.UTC)

        assertEquals(2, stats.totalCompleted)
        assertEquals(1, stats.currentlyWatching)
        assertEquals(1, stats.planned)
        assertEquals(1, stats.onHold)
        assertEquals(1, stats.dropped)
        assertEquals(2, stats.favourites)
        // Completed entries count at least their known episode total; other statuses count current progress.
        assertEquals(24 + 0 + 5 + 0 + 2 + 9, stats.totalEpisodesWatched)
        assertEquals(stats.totalEpisodesWatched * ProfileStatsCalculator.MINUTES_PER_EPISODE, stats.estimatedWatchMinutes)

        // Dropped titles are excluded from genre counts; ties are broken alphabetically.
        assertEquals(listOf("Action" to 3, "Drama" to 2, "Fantasy" to 2, "Comedy" to 1), stats.favouriteGenres)

        // Without watch activity the most-watched year falls back to completed titles' finish dates.
        assertEquals(2024, stats.mostWatchedYear)
        assertEquals(24 + 1, stats.mostWatchedYearEpisodes)
    }

    @Test
    fun `profile stats prefer recorded watch history for the most-watched year`() {
        val showA = anime(1, "Show A", genres = listOf("Action"), episodeCount = 12)
        val showB = anime(2, "Show B", genres = listOf("Action"), episodeCount = 12)
        val library = listOf(
            tracked(showA, TrackingStatus.COMPLETED, current = 12, finishDate = LocalDate.of(2023, 1, 1)),
            tracked(showB, TrackingStatus.WATCHING, current = 4),
        )
        val history = listOf(
            activity(1, 1, epochMillis("2025-02-01T10:00:00Z")),
            activity(1, 2, epochMillis("2025-02-02T10:00:00Z")),
            activity(1, 3, epochMillis("2025-02-03T10:00:00Z")),
            activity(2, 1, epochMillis("2026-01-05T10:00:00Z")),
            activity(2, 2, epochMillis("2026-01-06T10:00:00Z")),
        )

        val stats = ProfileStatsCalculator.compute(library, history, ZoneOffset.UTC)

        assertEquals(2025, stats.mostWatchedYear)
        assertEquals(3, stats.mostWatchedYearEpisodes)
        assertEquals(listOf("Action" to 2), stats.favouriteGenres)
    }

    @Test
    fun `profile stats handle an empty library`() {
        val stats = ProfileStatsCalculator.compute(emptyList(), zone = ZoneOffset.UTC)
        assertEquals(0, stats.totalCompleted)
        assertEquals(0, stats.currentlyWatching)
        assertEquals(0, stats.planned)
        assertEquals(0, stats.totalEpisodesWatched)
        assertEquals(0, stats.estimatedWatchMinutes)
        assertTrue(stats.favouriteGenres.isEmpty())
        assertNull(stats.mostWatchedYear)
        assertEquals(0, stats.mostWatchedYearEpisodes)
        assertEquals(0, stats.favourites)
    }

    @Test
    fun `formatWatchTime renders minutes, hours and days`() {
        assertEquals("0m", ProfileStatsCalculator.formatWatchTime(0))
        assertEquals("59m", ProfileStatsCalculator.formatWatchTime(59))
        assertEquals("1h 0m", ProfileStatsCalculator.formatWatchTime(60))
        assertEquals("2h 5m", ProfileStatsCalculator.formatWatchTime(125))
        assertEquals("23h 59m", ProfileStatsCalculator.formatWatchTime(23 * 60 + 59))
        assertEquals("1d 0h", ProfileStatsCalculator.formatWatchTime(24 * 60))
        assertEquals("2d 3h", ProfileStatsCalculator.formatWatchTime((2 * 24 + 3) * 60 + 45))
    }

    // ------------------------------------------------------------------ CalendarHiddenIds + settings helper

    @Test
    fun `calendar hidden ids round trip and ignore junk`() {
        assertEquals(emptySet<Long>(), CalendarHiddenIds.decode(null))
        assertEquals(emptySet<Long>(), CalendarHiddenIds.decode(""))
        assertEquals(emptySet<Long>(), CalendarHiddenIds.decode(" , ,"))
        assertEquals(setOf(7L, 3L, 12L), CalendarHiddenIds.decode(" 7, 3 ,,x,12 "))
        assertEquals("3,7,12", CalendarHiddenIds.encode(setOf(12L, 3L, 7L)))
        assertEquals("", CalendarHiddenIds.encode(emptySet()))
        assertEquals(setOf(3L, 7L, 12L), CalendarHiddenIds.decode(CalendarHiddenIds.encode(setOf(7L, 12L, 3L))))
        assertEquals("calendar_hidden_ids", CalendarHiddenIds.KEY)
    }

    @Test
    fun `notification settings category helper respects master and category switches`() {
        val allOff = NotificationSettings(
            masterEnabled = true,
            newEpisodeEnabled = false,
            upcomingReminderEnabled = false,
            airingSoonEnabled = false,
            newSeasonEnabled = false,
            watchlistReminderEnabled = false,
            recommendationsEnabled = false,
        )
        NotificationType.entries.forEach { type ->
            assertFalse("$type should be disabled", allOff.isEnabled(type))
            val single = when (type) {
                NotificationType.NEW_EPISODE -> allOff.copy(newEpisodeEnabled = true)
                NotificationType.UPCOMING_EPISODE -> allOff.copy(upcomingReminderEnabled = true)
                NotificationType.AIRING_SOON -> allOff.copy(airingSoonEnabled = true)
                NotificationType.NEW_SEASON -> allOff.copy(newSeasonEnabled = true)
                NotificationType.WATCHLIST_REMINDER -> allOff.copy(watchlistReminderEnabled = true)
                NotificationType.RECOMMENDATION -> allOff.copy(recommendationsEnabled = true)
            }
            assertTrue("$type should be enabled", single.isEnabled(type))
            assertFalse("master switch must win for $type", single.copy(masterEnabled = false).isEnabled(type))
        }
        // Defaults: new episode, upcoming reminder and master on; opt-in categories off.
        val defaults = NotificationSettings()
        assertTrue(defaults.masterEnabled)
        assertTrue(defaults.isEnabled(NotificationType.NEW_EPISODE))
        assertTrue(defaults.isEnabled(NotificationType.UPCOMING_EPISODE))
        assertFalse(defaults.isEnabled(NotificationType.NEW_SEASON))
        assertFalse(defaults.isEnabled(NotificationType.RECOMMENDATION))
    }
}
