package app.anibasic.android.ui.screens.phase3

import app.anibasic.android.core.AppResult
import app.anibasic.android.domain.model.ActivityItem
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeCollection
import app.anibasic.android.domain.model.CachedRecommendation
import app.anibasic.android.domain.model.CachedSchedule
import app.anibasic.android.domain.model.CollectionAnime
import app.anibasic.android.domain.model.EpisodeProgress
import app.anibasic.android.domain.model.LibraryEntry
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.LibraryTombstone
import app.anibasic.android.domain.model.NotificationLog
import app.anibasic.android.domain.model.NotificationSettings
import app.anibasic.android.domain.model.NotificationType
import app.anibasic.android.domain.model.ProfileCustomization
import app.anibasic.android.domain.model.RecommendationFeedbackAction
import app.anibasic.android.domain.model.ScheduleRefreshResult
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.repository.Phase3Repository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate

/**
 * Phase 3L shared fakes. Only profile/notification members are implemented; every unrelated
 * member fails loudly so an accidental new dependency is caught immediately.
 */
internal class FakePhase3ScreenRepository : Phase3Repository {
    var profile = ProfileCustomization()
    var notificationSettings = NotificationSettings()
    val notificationLog = MutableStateFlow<List<NotificationLog>>(emptyList())

    var failGetProfile = false
    var failGetNotificationSettings = false
    var failSaveProfile = false
    var failSaveNotificationSettings = false
    var getNotificationSettingsGate: CompletableDeferred<Unit>? = null
    var saveProfileGate: CompletableDeferred<Unit>? = null
    var saveNotificationGate: CompletableDeferred<Unit>? = null

    var getNotificationSettingsCalls = 0
    val savedProfiles = mutableListOf<ProfileCustomization>()
    val saveProfileAttempts = mutableListOf<ProfileCustomization>()
    val savedNotificationSettings = mutableListOf<NotificationSettings>()
    val saveNotificationAttempts = mutableListOf<NotificationSettings>()

    override fun observeProfile(): Flow<ProfileCustomization> = flowOf(profile)

    override suspend fun getProfile(): ProfileCustomization {
        if (failGetProfile) throw IllegalStateException("profile load failed")
        return profile
    }

    override suspend fun saveProfile(profile: ProfileCustomization) {
        saveProfileAttempts += profile
        saveProfileGate?.await()
        if (failSaveProfile) throw IllegalStateException("profile save failed")
        savedProfiles += profile
        this.profile = profile
    }

    override fun observeNotificationSettings(): Flow<NotificationSettings> = flowOf(notificationSettings)

    override suspend fun getNotificationSettings(): NotificationSettings {
        getNotificationSettingsCalls++
        getNotificationSettingsGate?.await()
        if (failGetNotificationSettings) throw IllegalStateException("settings load failed")
        return notificationSettings
    }

    override suspend fun saveNotificationSettings(settings: NotificationSettings) {
        saveNotificationAttempts += settings
        saveNotificationGate?.await()
        if (failSaveNotificationSettings) throw IllegalStateException("settings save failed")
        savedNotificationSettings += settings
        notificationSettings = settings
    }

    override fun observeNotificationLog(): Flow<List<NotificationLog>> = notificationLog

    override suspend fun recordNotification(
        dedupeKey: String,
        animeId: Long?,
        type: NotificationType,
        scheduledFor: Long,
        createdAt: Long,
    ): Boolean = error("recordNotification unused in Phase 3L screen tests")

    override suspend fun pruneNotificationLog(beforeEpochMillis: Long) =
        error("pruneNotificationLog unused in Phase 3L screen tests")

    override fun observeCollections(): Flow<List<AnimeCollection>> = error("unused")
    override fun observeCollection(id: Long): Flow<AnimeCollection?> = error("unused")
    override suspend fun createCollection(
        name: String,
        description: String,
        coverImageUrl: String?,
        accentColor: Long,
    ): Long = error("unused")

    override suspend fun updateCollection(
        id: Long,
        name: String,
        description: String,
        coverImageUrl: String?,
        accentColor: Long,
        isPublic: Boolean,
    ) = error("unused")

    override suspend fun deleteCollection(id: Long) = error("unused")
    override suspend fun addAnimeToCollection(collectionId: Long, anime: CollectionAnime): Boolean = error("unused")
    override suspend fun removeAnimeFromCollection(collectionId: Long, animeId: Long) = error("unused")
    override suspend fun moveCollectionItem(collectionId: Long, animeId: Long, direction: Int) = error("unused")
    override fun observeFeedback(): Flow<Map<Long, RecommendationFeedbackAction>> = error("unused")
    override suspend fun setFeedback(animeId: Long, animeKey: String, action: RecommendationFeedbackAction?) = error("unused")
    override suspend fun getRecommendationCache(key: String): List<CachedRecommendation> = error("unused")
    override suspend fun saveRecommendationCache(key: String, recommendations: List<CachedRecommendation>) = error("unused")
    override fun observeScheduleCache(): Flow<Map<Long, CachedSchedule>> = error("unused")
    override suspend fun saveSchedule(schedule: CachedSchedule) = error("unused")
    override suspend fun refreshScheduleForWatching(fromEpochSeconds: Long, toEpochSeconds: Long): ScheduleRefreshResult =
        error("unused")
}

internal class FakeLibraryScreenRepository : LibraryRepository {
    val libraryFlow = MutableStateFlow<List<LibraryItem>>(emptyList())
    val activityFlow = MutableStateFlow<List<ActivityItem>>(emptyList())
    val observedQueries = mutableListOf<LibraryQuery>()
    val observedActivityLimits = mutableListOf<Int>()

    override fun observeLibrary(query: LibraryQuery): Flow<List<LibraryItem>> {
        observedQueries += query
        return libraryFlow
    }

    override fun observeRecentActivity(limit: Int): Flow<List<ActivityItem>> {
        observedActivityLimits += limit
        return activityFlow
    }

    override fun observeEntry(animeId: Long): Flow<LibraryEntry?> = flowOf(null)
    override suspend fun getEntry(animeId: Long): LibraryEntry? = null
    override suspend fun getAllEntries(): List<LibraryEntry> = emptyList()
    override suspend fun getTombstones(): List<LibraryTombstone> = emptyList()
    override fun observeEpisodeProgress(animeId: Long): Flow<List<EpisodeProgress>> = flowOf(emptyList())

    override suspend fun addAnime(
        anime: Anime,
        status: TrackingStatus,
        currentEpisode: Int,
        rating: Double?,
        startDate: LocalDate?,
        finishDate: LocalDate?,
        notes: String,
        isFavourite: Boolean,
    ): AppResult<LibraryEntry> = error("unused")

    override suspend fun removeAnime(animeId: Long): AppResult<Unit> = error("unused")
    override suspend fun updateStatus(animeId: Long, status: TrackingStatus): AppResult<LibraryEntry> = error("unused")
    override suspend fun setProgress(animeId: Long, episode: Int, autoComplete: Boolean): AppResult<LibraryEntry> = error("unused")
    override suspend fun incrementEpisode(animeId: Long): AppResult<LibraryEntry> = error("unused")
    override suspend fun decrementEpisode(animeId: Long): AppResult<LibraryEntry> = error("unused")
    override suspend fun updateRating(animeId: Long, rating: Double?): AppResult<LibraryEntry> = error("unused")
    override suspend fun setFavourite(animeId: Long, isFavourite: Boolean): AppResult<LibraryEntry> = error("unused")
    override suspend fun toggleFavourite(animeId: Long): AppResult<LibraryEntry> = error("unused")
    override suspend fun updateDates(animeId: Long, startDate: LocalDate?, finishDate: LocalDate?): AppResult<LibraryEntry> = error("unused")
    override suspend fun updateNotes(animeId: Long, notes: String): AppResult<LibraryEntry> = error("unused")
}
