package app.anibasic.android.domain.phase3

import app.anibasic.android.domain.model.ActivityItem
import app.anibasic.android.domain.model.AiringEpisode
import app.anibasic.android.domain.model.AiringStatus
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeRecommendation
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.NotificationSettings
import app.anibasic.android.domain.model.NotificationType
import app.anibasic.android.domain.model.ProfileStats
import app.anibasic.android.domain.model.RecommendationFeedbackAction
import app.anibasic.android.domain.model.RecommendationSection
import app.anibasic.android.domain.model.ScheduleState
import app.anibasic.android.domain.model.TrackingStatus
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs

/**
 * Local metadata recommendation engine. There is no remote recommendation endpoint behind it:
 * every section is derived from the viewer's own library (statuses, ratings, favourites, genres,
 * studios, formats, eras) and from the order in which the catalog provider returned candidates.
 * Already-tracked titles are never recommended and each title appears in at most one section.
 */
object RecommendationEngine {

    fun build(
        library: List<LibraryItem>,
        candidates: List<Anime>,
        trending: List<Anime>,
        feedback: Map<Long, RecommendationFeedbackAction> = emptyMap(),
        today: LocalDate = LocalDate.now(),
    ): List<AnimeRecommendation> {
        val trackedIds = library.map { it.anime.id }.toSet()
        val disliked = feedback.filterValues { it != RecommendationFeedbackAction.LIKE }.keys
        val liked = feedback.filterValues { it == RecommendationFeedbackAction.LIKE }.keys
        val pool = (candidates + trending)
            .filter { it.id != 0L && it.preferredTitle.isNotBlank() }
            .distinctBy { it.id }
        val usedIds = mutableSetOf<Long>()
        val usedTitles = mutableSetOf<String>()
        val result = mutableListOf<AnimeRecommendation>()

        fun titleKey(anime: Anime) = anime.preferredTitle.trim().lowercase(Locale.ROOT)
        fun eligible(anime: Anime) = anime.id !in trackedIds && anime.id !in disliked &&
            anime.id !in usedIds && titleKey(anime) !in usedTitles
        fun boost(anime: Anime) = if (anime.id in liked) 2.0 else 0.0
        fun emit(section: RecommendationSection, anime: Anime, reason: String, score: Double) {
            if (!eligible(anime)) return
            usedIds += anime.id
            usedTitles += titleKey(anime)
            result += AnimeRecommendation(anime = anime, section = section, reason = reason, score = score)
        }

        val ratedLibrary = library.filter {
            it.entry.status == TrackingStatus.COMPLETED || it.entry.status == TrackingStatus.WATCHING ||
                it.entry.status == TrackingStatus.ON_HOLD
        }
        val anchors = ratedLibrary
            .filter { it.anime.genres.isNotEmpty() || it.anime.tags.isNotEmpty() }
            .sortedWith(
                compareByDescending<LibraryItem> { it.entry.personalRating ?: 0.0 }
                    .thenByDescending { it.entry.updatedAt },
            )
            .take(3)

        val genreCounts = mutableMapOf<String, Int>()
        val studioCounts = mutableMapOf<String, Int>()
        val formatCounts = mutableMapOf<String, Int>()
        val tagCounts = mutableMapOf<String, Int>()
        val years = mutableListOf<Int>()
        ratedLibrary.forEach { item ->
            item.anime.genres.forEach { genreCounts[it] = (genreCounts[it] ?: 0) + 1 }
            item.anime.studios.forEach { studioCounts[it] = (studioCounts[it] ?: 0) + 1 }
            item.anime.tags.take(8).forEach { tagCounts[it] = (tagCounts[it] ?: 0) + 1 }
            formatCounts[item.anime.format.name] = (formatCounts[item.anime.format.name] ?: 0) + 1
            item.anime.releaseYear?.let { years += it }
        }
        val topGenres = genreCounts.entries.sortedByDescending { it.value }.take(5)
        val topTags = tagCounts.entries.sortedByDescending { it.value }.take(5).map { it.key }.toSet()
        val topStudios = studioCounts.entries.sortedByDescending { it.value }.take(3).map { it.key }.toSet()
        val topFormat = formatCounts.entries.maxByOrNull { it.value }?.key
        val averageYear = years.takeIf { it.isNotEmpty() }?.average()?.toInt()
        val recentlyAdded = library.sortedByDescending { it.entry.updatedAt }.take(8).map { it.anime.id }.toSet()

        // 1. Because You Watched: explainable picks from up to two strongest anchors.
        var becauseAdded = 0
        for (anchor in anchors.take(2)) {
            if (becauseAdded >= 5) break
            val anchorItem = anchor.anime
            val anchorGenres = anchorItem.genres.toSet()
            val anchorStudios = anchorItem.studios.toSet()
            val scored = pool.filter { eligible(it) && it.id !in recentlyAdded }
                .map { candidate ->
                    val sharedGenres = candidate.genres.filter { it in anchorGenres }
                    val sharedStudios = candidate.studios.filter { it in anchorStudios }
                    val sameFormat = candidate.format == anchorItem.format
                    val score = sharedGenres.size * 4.0 + sharedStudios.size * 3.0 +
                        (if (sameFormat) 1.5 else 0.0) + (candidate.averageRating ?: 6.0) * 0.3 + boost(candidate)
                    Triple(candidate, sharedGenres, sharedStudios) to score
                }
                .filter { it.first.second.isNotEmpty() || it.first.third.isNotEmpty() }
                .sortedByDescending { it.second }
            var perAnchor = 0
            for ((match, score) in scored) {
                if (perAnchor >= 3 || becauseAdded >= 5) break
                val (candidate, sharedGenres, sharedStudios) = match
                if (!eligible(candidate)) continue
                val verb = when (anchor.entry.status) {
                    TrackingStatus.WATCHING -> "are watching"
                    TrackingStatus.ON_HOLD -> "paused"
                    else -> "finished"
                }
                val reason = when {
                    sharedStudios.isNotEmpty() -> "Same studio as ${anchorItem.preferredTitle}, which you $verb: ${sharedStudios.first()}."
                    else -> "Shares ${sharedGenres.take(2).joinToString(" and ")} with ${anchorItem.preferredTitle}, which you $verb."
                }
                emit(RecommendationSection.BECAUSE_YOU_WATCHED, candidate, reason, score)
                perAnchor++
                becauseAdded++
            }
        }

        // 2. Similar Anime: close metadata matches to the higher-rated anchors.
        val similarAnchors = anchors.sortedByDescending { it.entry.personalRating ?: 0.0 }.take(2)
        run {
            val best = mutableMapOf<Long, Triple<Anime, Double, String>>()
            for (anchor in similarAnchors) {
                val anchorItem = anchor.anime
                val anchorGenres = anchorItem.genres.toSet()
                val anchorTags = anchorItem.tags.take(10).toSet()
                for (candidate in pool) {
                    if (candidate.id in trackedIds || candidate.id in disliked) continue
                    val sharedGenres = candidate.genres.filter { it in anchorGenres }
                    val sharedTags = candidate.tags.filter { it in anchorTags }
                    val sharedStudio = candidate.studios.any { it in anchorItem.studios }
                    if (sharedGenres.isEmpty() && sharedTags.isEmpty()) continue
                    val score = sharedGenres.size * 3.0 + sharedTags.size * 1.2 +
                        (if (sharedStudio) 2.0 else 0.0) + (if (candidate.format == anchorItem.format) 1.0 else 0.0) +
                        (candidate.averageRating ?: 6.0) * 0.25 + boost(candidate)
                    val reason = "Close to ${anchorItem.preferredTitle}: ${sharedGenres.take(2).joinToString(", ")}" +
                        if (sharedTags.isNotEmpty()) " and a ${sharedTags.first()} tone." else "."
                    val previous = best[candidate.id]
                    if (previous == null || score > previous.second) best[candidate.id] = Triple(candidate, score, reason)
                }
            }
            best.values.sortedByDescending { it.second }.take(6).forEach { (candidate, score, reason) ->
                if (result.count { it.section == RecommendationSection.SIMILAR } >= 5) return@forEach
                emit(RecommendationSection.SIMILAR, candidate, reason, score)
            }
        }

        // 3. Popular In Your Favourite Genres.
        if (topGenres.isNotEmpty()) {
            val favouriteNames = topGenres.map { it.key }.toSet()
            val scored = pool.filter { eligible(it) && it.genres.any { g -> g in favouriteNames } }
                .map { candidate ->
                    val matched = candidate.genres.filter { it in favouriteNames }
                    val weight = matched.sumOf { (genreCounts[it] ?: 1).toDouble() }
                    val score = weight * 1.6 + (candidate.averageRating ?: 6.0) * 0.5 + boost(candidate)
                    candidate to (matched to score)
                }
                .sortedByDescending { it.second.second }
            var added = 0
            for ((candidate, pair) in scored) {
                if (added >= 5) break
                val (matched, score) = pair
                val genre = matched.maxByOrNull { genreCounts[it] ?: 0 } ?: matched.first()
                val count = genreCounts[genre] ?: 1
                emit(
                    RecommendationSection.FAVOURITE_GENRES,
                    candidate,
                    "You often watch $genre ($count tracked title${if (count == 1) "" else "s"}).",
                    score,
                )
                added++
            }
        }

        // 4. Trending This Season (provider order preserved).
        val currentSeason = AnimeSeason.fromMonth(today.monthValue)
        val trendingPool = (if (trending.isNotEmpty()) trending else pool)
            .filter { eligible(it) && (it.airingStatus == AiringStatus.AIRING || (it.releaseYear == today.year && it.season == currentSeason)) }
            .distinctBy { it.id }
            .take(5)
        trendingPool.forEachIndexed { index, candidate ->
            val reason = if (candidate.airingStatus == AiringStatus.AIRING) {
                "Airing now on ${candidate.sourceProvider.displayName}."
            } else {
                "New this ${currentSeason.label} ${today.year} on ${candidate.sourceProvider.displayName}."
            }
            emit(RecommendationSection.TRENDING_SEASON, candidate, reason, 100.0 - index + boost(candidate))
        }

        // 5. Hidden Gems: well-rated titles further down the provider's popular list.
        pool.forEachIndexed { index, candidate ->
            if (index < 7 || !eligible(candidate)) return@forEachIndexed
            val rating = candidate.averageRating ?: return@forEachIndexed
            if (rating < 7.8) return@forEachIndexed
            if (result.count { it.section == RecommendationSection.HIDDEN_GEMS } >= 5) return@forEachIndexed
            emit(
                RecommendationSection.HIDDEN_GEMS,
                candidate,
                "Rated ${String.format(Locale.US, "%.1f", rating)}/10 by the catalog and lower on the provider's popular list.",
                rating + boost(candidate),
            )
        }

        // 6. Continue Exploring: formats, eras, studios and themes adjacent to the library.
        run {
            val scored = pool.filter { eligible(it) }.map { candidate ->
                val sharedTags = candidate.tags.filter { it in topTags }
                val sharedStudio = candidate.studios.any { it in topStudios }
                val sameFormat = topFormat != null && candidate.format.name == topFormat
                val eraGap = if (averageYear != null && candidate.releaseYear != null) abs(candidate.releaseYear - averageYear) else 99
                val nearEra = eraGap <= 4
                val score = sharedTags.size * 2.2 + (if (sharedStudio) 2.0 else 0.0) +
                    (if (sameFormat) 1.5 else 0.0) + (if (nearEra) 1.0 else 0.0) +
                    (candidate.averageRating ?: 6.0) * 0.25 + boost(candidate)
                val parts = buildList {
                    if (sharedTags.isNotEmpty()) add("themes like ${sharedTags.take(2).joinToString(" and ")}")
                    if (sharedStudio) add("a studio you follow")
                    if (sameFormat) add("a format you watch often")
                    if (nearEra) add("an era close to your library")
                }
                Triple(candidate, score, parts)
            }.filter { it.third.isNotEmpty() }.sortedByDescending { it.second }
            var added = 0
            for ((candidate, score, parts) in scored) {
                if (added >= 5) break
                emit(
                    RecommendationSection.CONTINUE_EXPLORING,
                    candidate,
                    "Worth a look for ${parts.joinToString(", ")}.",
                    score,
                )
                added++
            }
        }
        return result.sortedBy { it.section.ordinal }
    }
}

// ---------------------------------------------------------------------------------- calendar

data class CalendarScheduleEntry(
    val anime: Anime,
    val state: ScheduleState,
    val episodes: List<AiringEpisode>,
)

data class CalendarEvent(
    val anime: Anime,
    val episode: Int,
    val airingAtMillis: Long,
    val localDateTime: LocalDateTime,
)

object CalendarPlanner {
    fun events(
        entries: List<CalendarScheduleEntry>,
        hiddenAnimeIds: Set<Long> = emptySet(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<CalendarEvent> = entries
        .filter { it.state == ScheduleState.OK && it.anime.id !in hiddenAnimeIds }
        .flatMap { entry ->
            entry.episodes.map { ep ->
                val instant = Instant.ofEpochSecond(ep.airingAtEpochSeconds)
                CalendarEvent(
                    anime = entry.anime,
                    episode = ep.episode,
                    airingAtMillis = instant.toEpochMilli(),
                    localDateTime = LocalDateTime.ofInstant(instant, zone),
                )
            }
        }
        .distinctBy { it.anime.id to it.episode }
        .sortedWith(compareBy<CalendarEvent> { it.airingAtMillis }.thenBy { it.anime.preferredTitle.lowercase(Locale.ROOT) })

    fun nextEvent(events: List<CalendarEvent>, nowMillis: Long): CalendarEvent? =
        events.firstOrNull { it.airingAtMillis >= nowMillis }

    fun todayEvents(events: List<CalendarEvent>, today: LocalDate): List<CalendarEvent> =
        events.filter { it.localDateTime.toLocalDate() == today }

    fun upcomingEvents(events: List<CalendarEvent>, nowMillis: Long): List<CalendarEvent> =
        events.filter { it.airingAtMillis >= nowMillis }

    fun eventsOnDate(events: List<CalendarEvent>, date: LocalDate): List<CalendarEvent> =
        events.filter { it.localDateTime.toLocalDate() == date }

    fun eventsBetween(events: List<CalendarEvent>, startDate: LocalDate, endDateInclusive: LocalDate): List<CalendarEvent> =
        events.filter { !it.localDateTime.toLocalDate().isBefore(startDate) && !it.localDateTime.toLocalDate().isAfter(endDateInclusive) }

    /** Monday-first month grid padded with nulls; chunk rows of seven in the UI. */
    fun monthCells(month: YearMonth): List<LocalDate?> {
        val first = month.atDay(1)
        val leading = first.dayOfWeek.value - DayOfWeek.MONDAY.value
        val days = month.lengthOfMonth()
        val cells = ArrayList<LocalDate?>(42)
        repeat(leading) { cells += null }
        for (day in 1..days) cells += month.atDay(day)
        while (cells.size % 7 != 0) cells += null
        return cells
    }

    fun weekDays(anchor: LocalDate, weekOffset: Int = 0): List<LocalDate> {
        val monday = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(weekOffset.toLong())
        return (0L..6L).map { monday.plusDays(it) }
    }

    fun countdownText(remainingMillis: Long): String {
        if (remainingMillis <= 0L) return "Airing now"
        val totalMinutes = remainingMillis / 60_000L
        if (totalMinutes < 1L) return "Under a minute"
        val days = totalMinutes / (60L * 24L)
        val hours = (totalMinutes % (60L * 24L)) / 60L
        val minutes = totalMinutes % 60L
        return when {
            days > 0L -> "${days}d ${hours}h"
            hours > 0L -> "${hours}h ${minutes}m"
            else -> "${minutes}m"
        }
    }
}

// ---------------------------------------------------------------------------------- notifications

data class PlannedAlert(
    val type: NotificationType,
    val animeId: Long,
    val episode: Int,
    val scheduledFor: Long,
    val title: String,
    val body: String,
    val dedupeKey: String,
)

object NotificationPlanner {
    /** True when [time] falls inside quiet hours; ranges wrapping midnight (22 -> 7) are handled. */
    fun inQuietHours(settings: NotificationSettings, time: LocalTime): Boolean {
        if (!settings.quietHoursEnabled) return false
        val start = settings.quietStartHour.coerceIn(0, 23)
        val end = settings.quietEndHour.coerceIn(0, 23)
        if (start == end) return false
        val hour = time.hour
        return if (start < end) hour in start until end else hour >= start || hour < end
    }

    /**
     * Category, master switch, quiet hours, selected-anime-only and tracking-status gates.
     * Completed / dropped / hidden titles never alert. Returns null when blocked, otherwise the
     * reason string is not needed — callers only need the boolean.
     */
    fun canDeliver(
        settings: NotificationSettings,
        type: NotificationType,
        animeId: Long,
        trackedStatus: TrackingStatus?,
        hiddenFromCalendar: Boolean,
        now: LocalDateTime,
    ): Boolean {
        if (!settings.isEnabled(type)) return false
        if (hiddenFromCalendar) return false
        if (settings.selectedOnly && animeId !in settings.selectedAnimeIds) return false
        if (trackedStatus != TrackingStatus.WATCHING) return false
        if (inQuietHours(settings, now.toLocalTime())) return false
        return true
    }

    /**
     * Plans alerts for one airing episode. Alerts are only produced for verified airing timestamps
     * supplied by the provider; the caller must still run [canDeliver] and dedupe through the log.
     */
    fun planForEpisode(
        animeId: Long,
        title: String,
        episode: Int,
        airingAtMillis: Long,
        settings: NotificationSettings,
        nowMillis: Long,
        alertBeforeMillis: Long = 60L * 60L * 1000L,
    ): List<PlannedAlert> {
        val out = mutableListOf<PlannedAlert>()
        val reminderAt = airingAtMillis - settings.reminderMinutes * 60_000L
        if (settings.upcomingReminderEnabled && reminderAt >= nowMillis && reminderAt <= nowMillis + 24L * 60L * 60L * 1000L) {
            out += PlannedAlert(
                type = NotificationType.UPCOMING_EPISODE,
                animeId = animeId,
                episode = episode,
                scheduledFor = reminderAt,
                title = "$title · Episode $episode",
                body = "Starts in ${settings.reminderMinutes} minutes.",
                dedupeKey = "upcoming_${animeId}_${episode}_$reminderAt",
            )
        }
        if (settings.airingSoonEnabled && airingAtMillis in nowMillis..(nowMillis + alertBeforeMillis)) {
            out += PlannedAlert(
                type = NotificationType.AIRING_SOON,
                animeId = animeId,
                episode = episode,
                scheduledFor = airingAtMillis,
                title = "$title is airing soon",
                body = "Episode $episode starts within the hour.",
                dedupeKey = "soon_${animeId}_${episode}_$airingAtMillis",
            )
        }
        if (settings.newEpisodeEnabled && airingAtMillis <= nowMillis && airingAtMillis >= nowMillis - 48L * 60L * 60L * 1000L) {
            out += PlannedAlert(
                type = NotificationType.NEW_EPISODE,
                animeId = animeId,
                episode = episode,
                scheduledFor = airingAtMillis,
                title = "$title · Episode $episode is out",
                body = "A new episode has aired.",
                dedupeKey = "released_${animeId}_${episode}_$airingAtMillis",
            )
        }
        return out
    }

    fun watchlistReminder(
        animeId: Long,
        title: String,
        currentEpisode: Int,
        settings: NotificationSettings,
        nowMillis: Long,
    ): PlannedAlert? {
        if (!settings.watchlistReminderEnabled) return null
        val bucketMillis = settings.frequencyHours.coerceAtLeast(1) * 60L * 60L * 1000L
        val bucket = nowMillis / bucketMillis
        return PlannedAlert(
            type = NotificationType.WATCHLIST_REMINDER,
            animeId = animeId,
            episode = currentEpisode,
            scheduledFor = nowMillis,
            title = "Still watching $title?",
            body = if (currentEpisode > 0) "You're on episode $currentEpisode." else "It's waiting for you in Watching.",
            dedupeKey = "watchlist_${animeId}_${bucket}_${settings.frequencyHours}",
        )
    }

    /** Bucket key shared by every title so a watchlist nudge is sent at most once per frequency window. */
    fun watchlistBucketKey(settings: NotificationSettings, nowMillis: Long): String {
        val hours = settings.frequencyHours.coerceIn(1, 24)
        val bucketMillis = hours * 60L * 60L * 1000L
        return "watchlist_${nowMillis / bucketMillis}_${hours}"
    }
}

// ---------------------------------------------------------------------------------- profile stats

object ProfileStatsCalculator {
    const val MINUTES_PER_EPISODE = 24

    fun compute(
        library: List<LibraryItem>,
        activity: List<ActivityItem> = emptyList(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): ProfileStats {
        val completed = library.count { it.entry.status == TrackingStatus.COMPLETED }
        val watching = library.count { it.entry.status == TrackingStatus.WATCHING }
        val planned = library.count { it.entry.status == TrackingStatus.PLANNING }
        val onHold = library.count { it.entry.status == TrackingStatus.ON_HOLD }
        val dropped = library.count { it.entry.status == TrackingStatus.DROPPED }
        val episodes = library.sumOf { item ->
            val current = item.entry.currentEpisode.coerceAtLeast(0)
            if (item.entry.status == TrackingStatus.COMPLETED) {
                maxOf(current, item.anime.episodeCount ?: 0)
            } else {
                current
            }
        }
        val genreCounts = mutableMapOf<String, Int>()
        library.filter { it.entry.status != TrackingStatus.DROPPED }.forEach { item ->
            item.anime.genres.forEach { genre -> genreCounts[genre] = (genreCounts[genre] ?: 0) + 1 }
        }
        val favouriteGenres = genreCounts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(5)
            .map { it.key to it.value }

        val yearEpisodes = mutableMapOf<Int, Int>()
        activity.forEach { item ->
            val year = Instant.ofEpochMilli(item.watchedAt).atZone(zone).year
            yearEpisodes[year] = (yearEpisodes[year] ?: 0) + 1
        }
        if (yearEpisodes.isEmpty()) {
            library.filter { it.entry.status == TrackingStatus.COMPLETED }.forEach { item ->
                val date = item.entry.finishDate
                val year = date?.year ?: Instant.ofEpochMilli(item.entry.updatedAt).atZone(zone).year
                val count = item.entry.currentEpisode.coerceAtLeast(item.anime.episodeCount ?: 0).coerceAtLeast(1)
                yearEpisodes[year] = (yearEpisodes[year] ?: 0) + count
            }
        }
        val bestYear = yearEpisodes.entries.maxWithOrNull(compareBy<Map.Entry<Int, Int>> { it.value }.thenBy { it.key })

        return ProfileStats(
            totalCompleted = completed,
            currentlyWatching = watching,
            planned = planned,
            onHold = onHold,
            dropped = dropped,
            totalEpisodesWatched = episodes,
            estimatedWatchMinutes = episodes * MINUTES_PER_EPISODE,
            favouriteGenres = favouriteGenres,
            mostWatchedYear = bestYear?.key,
            mostWatchedYearEpisodes = bestYear?.value ?: 0,
            favourites = library.count { it.entry.isFavourite },
        )
    }

    fun formatWatchTime(minutes: Int): String {
        val days = minutes / (60 * 24)
        val hours = (minutes % (60 * 24)) / 60
        val mins = minutes % 60
        return when {
            days > 0 -> "${days}d ${hours}h"
            hours > 0 -> "${hours}h ${mins}m"
            else -> "${mins}m"
        }
    }
}
