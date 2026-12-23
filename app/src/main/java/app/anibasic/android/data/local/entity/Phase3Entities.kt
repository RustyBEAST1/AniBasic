package app.anibasic.android.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    @ColumnInfo(name = "cover_image_url") val coverImageUrl: String? = null,
    @ColumnInfo(name = "accent_color") val accentColor: Long = 0xFFD98A4FL,
    @ColumnInfo(name = "is_public") val isPublic: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = 0L,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0L,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
)

@Entity(
    tableName = "collection_items",
    primaryKeys = ["collection_id", "anime_id"],
    foreignKeys = [
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collection_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("anime_id")],
)
data class CollectionItemEntity(
    @ColumnInfo(name = "collection_id") val collectionId: Long,
    @ColumnInfo(name = "anime_id") val animeId: Long,
    val position: Int = 0,
    @ColumnInfo(name = "added_at") val addedAt: Long = 0L,
    @ColumnInfo(name = "snapshot_json") val snapshotJson: String,
)

data class CollectionWithItems(
    @Embedded val collection: CollectionEntity,
    @Relation(parentColumn = "id", entityColumn = "collection_id")
    val items: List<CollectionItemEntity>,
)

@Entity(tableName = "recommendation_cache")
data class RecommendationCacheEntity(
    @PrimaryKey @ColumnInfo(name = "cache_key") val cacheKey: String,
    @ColumnInfo(name = "payload_json") val payloadJson: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(tableName = "recommendation_feedback")
data class RecommendationFeedbackEntity(
    @PrimaryKey @ColumnInfo(name = "anime_id") val animeId: Long,
    @ColumnInfo(name = "anime_key") val animeKey: String,
    val action: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(tableName = "schedule_cache")
data class ScheduleCacheEntity(
    @PrimaryKey @ColumnInfo(name = "anime_id") val animeId: Long,
    @ColumnInfo(name = "payload_json") val payloadJson: String,
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long,
    val status: String,
)

@Entity(tableName = "profile_customization")
data class ProfileCustomizationEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "display_name") val displayName: String = "",
    val bio: String = "",
    @ColumnInfo(name = "avatar_url") val avatarUrl: String? = null,
    @ColumnInfo(name = "banner_url") val bannerUrl: String? = null,
    @ColumnInfo(name = "favourite_anime_ids") val favouriteAnimeIds: String = "",
    @ColumnInfo(name = "favourite_genres") val favouriteGenres: List<String> = emptyList(),
    @ColumnInfo(name = "favourite_character") val favouriteCharacter: String = "",
    @ColumnInfo(name = "favourite_studio") val favouriteStudio: String = "",
    @ColumnInfo(name = "accent_color") val accentColor: Long = 0xFFD98A4FL,
    @ColumnInfo(name = "theme_mode") val themeMode: String = "SYSTEM",
    @ColumnInfo(name = "is_public") val isPublic: Boolean = false,
    @ColumnInfo(name = "show_stats") val showStats: Boolean = true,
    @ColumnInfo(name = "show_collections") val showCollections: Boolean = true,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0L,
)

@Entity(tableName = "notification_preferences")
data class NotificationPreferencesEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "master_enabled") val masterEnabled: Boolean = true,
    @ColumnInfo(name = "new_episode_enabled") val newEpisodeEnabled: Boolean = true,
    @ColumnInfo(name = "upcoming_reminder_enabled") val upcomingReminderEnabled: Boolean = true,
    @ColumnInfo(name = "airing_soon_enabled") val airingSoonEnabled: Boolean = false,
    @ColumnInfo(name = "new_season_enabled") val newSeasonEnabled: Boolean = false,
    @ColumnInfo(name = "watchlist_reminder_enabled") val watchlistReminderEnabled: Boolean = false,
    @ColumnInfo(name = "recommendations_enabled") val recommendationsEnabled: Boolean = false,
    @ColumnInfo(name = "reminder_minutes") val reminderMinutes: Int = 30,
    @ColumnInfo(name = "frequency_hours") val frequencyHours: Int = 6,
    @ColumnInfo(name = "quiet_hours_enabled") val quietHoursEnabled: Boolean = true,
    @ColumnInfo(name = "quiet_start_hour") val quietStartHour: Int = 22,
    @ColumnInfo(name = "quiet_end_hour") val quietEndHour: Int = 7,
    @ColumnInfo(name = "selected_only") val selectedOnly: Boolean = false,
    @ColumnInfo(name = "selected_anime_ids") val selectedAnimeIds: String = "",
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0L,
)

@Entity(tableName = "notification_log")
data class NotificationLogEntity(
    @PrimaryKey @ColumnInfo(name = "dedupe_key") val dedupeKey: String,
    @ColumnInfo(name = "anime_id") val animeId: Long? = null,
    val type: String,
    @ColumnInfo(name = "scheduled_for") val scheduledFor: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)
