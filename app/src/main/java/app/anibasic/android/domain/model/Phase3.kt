package app.anibasic.android.domain.model

import kotlinx.serialization.Serializable

/** Display snapshot for an anime saved inside a custom collection (independent of library tracking). */
@Serializable
data class CollectionAnime(
    val animeId: Long,
    val title: String,
    val posterUrl: String? = null,
    val genres: List<String> = emptyList(),
    val averageRating: Double? = null,
    val releaseYear: Int? = null,
) {
    companion object {
        fun from(anime: Anime): CollectionAnime = CollectionAnime(
            animeId = anime.id,
            title = anime.preferredTitle,
            posterUrl = anime.posterImage ?: anime.coverImage,
            genres = anime.genres,
            averageRating = anime.averageRating,
            releaseYear = anime.releaseYear,
        )
    }
}

data class AnimeCollection(
    val id: Long,
    val name: String,
    val description: String = "",
    val coverImageUrl: String? = null,
    val accentColor: Long = 0xFFD98A4FL,
    val isPublic: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val sortOrder: Int = 0,
    val items: List<CollectionAnime> = emptyList(),
)

enum class RecommendationSection(val title: String, val subtitle: String) {
    BECAUSE_YOU_WATCHED("Because You Watched", "Picked from a title you finished, by genre, studio and tone"),
    FAVOURITE_GENRES("Popular In Your Favourite Genres", "Provider popular titles that match the genres you watch most"),
    SIMILAR("Similar Anime", "Close matches to the titles you rated or completed"),
    TRENDING_SEASON("Trending This Season", "Airing now on the selected catalog provider"),
    HIDDEN_GEMS("Hidden Gems", "Well-rated catalog titles with a smaller following"),
    CONTINUE_EXPLORING("Continue Exploring", "Further afield picks connected to your library"),
}

enum class RecommendationFeedbackAction { LIKE, DISLIKE, HIDE }

@Serializable
data class CachedRecommendation(
    val animeId: Long,
    val section: String,
    val reason: String,
    val score: Double,
)

data class AnimeRecommendation(
    val anime: Anime,
    val section: RecommendationSection,
    val reason: String,
    val score: Double,
)

data class AiringEpisode(
    val episode: Int,
    val airingAtEpochSeconds: Long,
)

enum class ScheduleState(val label: String) {
    OK("Scheduled"),
    EMPTY("No upcoming episodes listed"),
    UNAVAILABLE("Schedule unavailable"),
}

@Serializable
data class CachedSchedule(
    val animeId: Long,
    val state: String,
    val episodes: List<CachedAiringEpisode> = emptyList(),
    val fetchedAt: Long = 0L,
) {
    val stateEnum: ScheduleState get() = runCatching { ScheduleState.valueOf(state) }.getOrDefault(ScheduleState.UNAVAILABLE)
}

@Serializable
data class CachedAiringEpisode(
    val episode: Int,
    val airingAtEpochSeconds: Long,
)

data class ScheduleRefreshResult(
    val refreshed: Int,
    val unavailable: Int,
    val fromCache: Boolean,
    val message: String? = null,
)

data class ProfileCustomization(
    val displayName: String = "",
    val bio: String = "",
    val avatarUrl: String? = null,
    val bannerUrl: String? = null,
    val favouriteAnimeIds: List<Long> = emptyList(),
    val favouriteGenres: List<String> = emptyList(),
    val favouriteCharacter: String = "",
    val favouriteStudio: String = "",
    val accentColor: Long = 0xFFD98A4FL,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isPublic: Boolean = false,
    val showStats: Boolean = true,
    val showCollections: Boolean = true,
    val updatedAt: Long = 0L,
)

data class ProfileStats(
    val totalCompleted: Int = 0,
    val currentlyWatching: Int = 0,
    val planned: Int = 0,
    val onHold: Int = 0,
    val dropped: Int = 0,
    val totalEpisodesWatched: Int = 0,
    val estimatedWatchMinutes: Int = 0,
    val favouriteGenres: List<Pair<String, Int>> = emptyList(),
    val mostWatchedYear: Int? = null,
    val mostWatchedYearEpisodes: Int = 0,
    val favourites: Int = 0,
)

enum class NotificationType(val channelId: String, val channelName: String, val label: String) {
    NEW_EPISODE("anibasic_new_episode", "New episodes", "New episode released"),
    UPCOMING_EPISODE("anibasic_upcoming", "Upcoming episodes", "Upcoming episode reminders"),
    AIRING_SOON("anibasic_airing_soon", "Airing soon", "Airing soon"),
    NEW_SEASON("anibasic_season", "New seasons", "New season announcements"),
    WATCHLIST_REMINDER("anibasic_watchlist", "Watchlist reminders", "Watchlist reminders"),
    RECOMMENDATION("anibasic_recommendations", "Matching interests", "New anime matching your interests"),
}

data class NotificationSettings(
    val masterEnabled: Boolean = true,
    val newEpisodeEnabled: Boolean = true,
    val upcomingReminderEnabled: Boolean = true,
    val airingSoonEnabled: Boolean = false,
    val newSeasonEnabled: Boolean = false,
    val watchlistReminderEnabled: Boolean = false,
    val recommendationsEnabled: Boolean = false,
    val reminderMinutes: Int = 30,
    val frequencyHours: Int = 6,
    val quietHoursEnabled: Boolean = true,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 7,
    val selectedOnly: Boolean = false,
    val selectedAnimeIds: Set<Long> = emptySet(),
    val updatedAt: Long = 0L,
) {
    fun isEnabled(type: NotificationType): Boolean = masterEnabled && when (type) {
        NotificationType.NEW_EPISODE -> newEpisodeEnabled
        NotificationType.UPCOMING_EPISODE -> upcomingReminderEnabled
        NotificationType.AIRING_SOON -> airingSoonEnabled
        NotificationType.NEW_SEASON -> newSeasonEnabled
        NotificationType.WATCHLIST_REMINDER -> watchlistReminderEnabled
        NotificationType.RECOMMENDATION -> recommendationsEnabled
    }
}

data class NotificationLog(
    val dedupeKey: String,
    val animeId: Long?,
    val type: String,
    val scheduledFor: Long,
    val createdAt: Long,
)
