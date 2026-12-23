package app.anibasic.android.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import app.anibasic.android.data.local.entity.CollectionEntity
import app.anibasic.android.data.local.entity.CollectionItemEntity
import app.anibasic.android.data.local.entity.CollectionWithItems
import app.anibasic.android.data.local.entity.NotificationLogEntity
import app.anibasic.android.data.local.entity.NotificationPreferencesEntity
import app.anibasic.android.data.local.entity.ProfileCustomizationEntity
import app.anibasic.android.data.local.entity.RecommendationCacheEntity
import app.anibasic.android.data.local.entity.RecommendationFeedbackEntity
import app.anibasic.android.data.local.entity.ScheduleCacheEntity

@Dao
interface Phase3Dao {
    @Transaction
    @Query("SELECT * FROM collections ORDER BY sort_order ASC, created_at ASC")
    fun observeCollections(): kotlinx.coroutines.flow.Flow<List<CollectionWithItems>>

    @Transaction
    @Query("SELECT * FROM collections WHERE id = :id LIMIT 1")
    fun observeCollection(id: Long): kotlinx.coroutines.flow.Flow<CollectionWithItems?>

    @Transaction
    @Query("SELECT * FROM collections WHERE id = :id LIMIT 1")
    suspend fun getCollection(id: Long): CollectionWithItems?

    @Query("SELECT COALESCE(MAX(sort_order), -1) FROM collections")
    suspend fun maxCollectionSortOrder(): Int

    @Insert
    suspend fun insertCollection(collection: CollectionEntity): Long

    @Update
    suspend fun updateCollection(collection: CollectionEntity)

    @Query("DELETE FROM collections WHERE id = :id")
    suspend fun deleteCollection(id: Long)

    @Query("SELECT * FROM collection_items WHERE collection_id = :collectionId ORDER BY position ASC, added_at ASC")
    suspend fun itemsFor(collectionId: Long): List<CollectionItemEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCollectionItem(item: CollectionItemEntity): Long

    @Query("DELETE FROM collection_items WHERE collection_id = :collectionId AND anime_id = :animeId")
    suspend fun deleteCollectionItem(collectionId: Long, animeId: Long)

    @Update
    suspend fun updateCollectionItems(items: List<CollectionItemEntity>)

    @Query("SELECT * FROM recommendation_cache WHERE cache_key = :key LIMIT 1")
    suspend fun getRecommendationCache(key: String): RecommendationCacheEntity?

    @Upsert
    suspend fun upsertRecommendationCache(entry: RecommendationCacheEntity)

    @Query("SELECT * FROM recommendation_feedback")
    fun observeRecommendationFeedback(): kotlinx.coroutines.flow.Flow<List<RecommendationFeedbackEntity>>

    @Query("SELECT * FROM recommendation_feedback WHERE anime_id = :animeId LIMIT 1")
    suspend fun getRecommendationFeedback(animeId: Long): RecommendationFeedbackEntity?

    @Upsert
    suspend fun upsertRecommendationFeedback(entry: RecommendationFeedbackEntity)

    @Query("DELETE FROM recommendation_feedback WHERE anime_id = :animeId")
    suspend fun deleteRecommendationFeedback(animeId: Long)

    @Query("SELECT * FROM schedule_cache")
    fun observeScheduleCache(): kotlinx.coroutines.flow.Flow<List<ScheduleCacheEntity>>

    @Query("SELECT * FROM schedule_cache WHERE anime_id = :animeId LIMIT 1")
    suspend fun getScheduleCache(animeId: Long): ScheduleCacheEntity?

    @Upsert
    suspend fun upsertScheduleCache(entries: List<ScheduleCacheEntity>)

    @Query("DELETE FROM schedule_cache WHERE anime_id = :animeId")
    suspend fun deleteScheduleCache(animeId: Long)

    @Query("SELECT * FROM profile_customization WHERE id = 1 LIMIT 1")
    fun observeProfile(): kotlinx.coroutines.flow.Flow<ProfileCustomizationEntity?>

    @Query("SELECT * FROM profile_customization WHERE id = 1 LIMIT 1")
    suspend fun getProfile(): ProfileCustomizationEntity?

    @Upsert
    suspend fun upsertProfile(profile: ProfileCustomizationEntity)

    @Query("SELECT * FROM notification_preferences WHERE id = 1 LIMIT 1")
    fun observeNotificationPreferences(): kotlinx.coroutines.flow.Flow<NotificationPreferencesEntity?>

    @Query("SELECT * FROM notification_preferences WHERE id = 1 LIMIT 1")
    suspend fun getNotificationPreferences(): NotificationPreferencesEntity?

    @Upsert
    suspend fun upsertNotificationPreferences(preferences: NotificationPreferencesEntity)

    @Query("SELECT * FROM notification_log ORDER BY created_at DESC LIMIT 60")
    fun observeNotificationLog(): kotlinx.coroutines.flow.Flow<List<NotificationLogEntity>>

    @Query("SELECT COUNT(*) FROM notification_log WHERE dedupe_key = :key")
    suspend fun notificationLogCount(key: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNotificationLog(entry: NotificationLogEntity): Long

    @Query("DELETE FROM notification_log WHERE created_at < :cutoff")
    suspend fun pruneNotificationLog(cutoff: Long)
}
