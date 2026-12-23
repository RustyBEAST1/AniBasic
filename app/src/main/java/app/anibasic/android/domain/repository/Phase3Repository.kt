package app.anibasic.android.domain.repository

import app.anibasic.android.domain.model.AnimeCollection
import app.anibasic.android.domain.model.CachedRecommendation
import app.anibasic.android.domain.model.CachedSchedule
import app.anibasic.android.domain.model.CollectionAnime
import app.anibasic.android.domain.model.NotificationLog
import app.anibasic.android.domain.model.NotificationSettings
import app.anibasic.android.domain.model.NotificationType
import app.anibasic.android.domain.model.ProfileCustomization
import app.anibasic.android.domain.model.RecommendationFeedbackAction
import app.anibasic.android.domain.model.ScheduleRefreshResult
import kotlinx.coroutines.flow.Flow

/** Local-first store for Phase 3 features: collections, recommendation feedback/cache, schedule cache,
 * profile customisation and notification settings/history. Nothing here writes to the library. */
interface Phase3Repository {
    fun observeCollections(): Flow<List<AnimeCollection>>
    fun observeCollection(id: Long): Flow<AnimeCollection?>
    suspend fun createCollection(
        name: String,
        description: String = "",
        coverImageUrl: String? = null,
        accentColor: Long = 0xFFD98A4FL,
    ): Long
    suspend fun updateCollection(
        id: Long,
        name: String,
        description: String,
        coverImageUrl: String?,
        accentColor: Long,
        isPublic: Boolean,
    )
    suspend fun deleteCollection(id: Long)
    suspend fun addAnimeToCollection(collectionId: Long, anime: CollectionAnime): Boolean
    suspend fun removeAnimeFromCollection(collectionId: Long, animeId: Long)
    suspend fun moveCollectionItem(collectionId: Long, animeId: Long, direction: Int)

    fun observeFeedback(): Flow<Map<Long, RecommendationFeedbackAction>>
    suspend fun setFeedback(animeId: Long, animeKey: String, action: RecommendationFeedbackAction?)
    suspend fun getRecommendationCache(key: String): List<CachedRecommendation>
    suspend fun saveRecommendationCache(key: String, recommendations: List<CachedRecommendation>)

    fun observeScheduleCache(): Flow<Map<Long, CachedSchedule>>
    suspend fun saveSchedule(schedule: CachedSchedule)
    suspend fun refreshScheduleForWatching(fromEpochSeconds: Long, toEpochSeconds: Long): ScheduleRefreshResult

    fun observeProfile(): Flow<ProfileCustomization>
    suspend fun getProfile(): ProfileCustomization
    suspend fun saveProfile(profile: ProfileCustomization)

    fun observeNotificationSettings(): Flow<NotificationSettings>
    suspend fun getNotificationSettings(): NotificationSettings
    suspend fun saveNotificationSettings(settings: NotificationSettings)
    fun observeNotificationLog(): Flow<List<NotificationLog>>
    suspend fun recordNotification(
        dedupeKey: String,
        animeId: Long?,
        type: NotificationType,
        scheduledFor: Long,
        createdAt: Long = System.currentTimeMillis(),
    ): Boolean
    suspend fun pruneNotificationLog(beforeEpochMillis: Long)
}
