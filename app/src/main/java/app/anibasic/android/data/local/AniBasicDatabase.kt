package app.anibasic.android.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import app.anibasic.android.data.local.dao.AnimeDao
import app.anibasic.android.data.local.dao.CachedArtworkDao
import app.anibasic.android.data.local.dao.ConnectedAccountDao
import app.anibasic.android.data.local.dao.EpisodeProgressDao
import app.anibasic.android.data.local.dao.FavouriteDao
import app.anibasic.android.data.local.dao.LibraryDao
import app.anibasic.android.data.local.dao.Phase3Dao
import app.anibasic.android.data.local.dao.SyncConflictDao
import app.anibasic.android.data.local.dao.SyncHistoryDao
import app.anibasic.android.data.local.dao.SyncStateDao
import app.anibasic.android.data.local.dao.UserPreferencesDao
import app.anibasic.android.data.local.entity.AnimeEntity
import app.anibasic.android.data.local.entity.CachedArtworkEntity
import app.anibasic.android.data.local.entity.ConnectedAccountEntity
import app.anibasic.android.data.local.entity.EpisodeProgressEntity
import app.anibasic.android.data.local.entity.FavouriteEntity
import app.anibasic.android.data.local.entity.LibraryEntryEntity
import app.anibasic.android.data.local.entity.LibraryTombstoneEntity
import app.anibasic.android.data.local.entity.CollectionEntity
import app.anibasic.android.data.local.entity.CollectionItemEntity
import app.anibasic.android.data.local.entity.NotificationLogEntity
import app.anibasic.android.data.local.entity.NotificationPreferencesEntity
import app.anibasic.android.data.local.entity.ProfileCustomizationEntity
import app.anibasic.android.data.local.entity.RecommendationCacheEntity
import app.anibasic.android.data.local.entity.RecommendationFeedbackEntity
import app.anibasic.android.data.local.entity.ScheduleCacheEntity
import app.anibasic.android.data.local.entity.SyncBaselineEntity
import app.anibasic.android.data.local.entity.SyncConflictEntity
import app.anibasic.android.data.local.entity.SyncHistoryEntity
import app.anibasic.android.data.local.entity.UserPreferencesEntity

@Database(
    entities = [
        AnimeEntity::class,
        LibraryEntryEntity::class,
        EpisodeProgressEntity::class,
        FavouriteEntity::class,
        UserPreferencesEntity::class,
        ConnectedAccountEntity::class,
        SyncHistoryEntity::class,
        CachedArtworkEntity::class,
        SyncBaselineEntity::class,
        SyncConflictEntity::class,
        LibraryTombstoneEntity::class,
        CollectionEntity::class,
        CollectionItemEntity::class,
        RecommendationCacheEntity::class,
        RecommendationFeedbackEntity::class,
        ScheduleCacheEntity::class,
        ProfileCustomizationEntity::class,
        NotificationPreferencesEntity::class,
        NotificationLogEntity::class,
    ],
    version = 5,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AniBasicDatabase : RoomDatabase() {
    abstract fun animeDao(): AnimeDao
    abstract fun libraryDao(): LibraryDao
    abstract fun episodeProgressDao(): EpisodeProgressDao
    abstract fun favouriteDao(): FavouriteDao
    abstract fun userPreferencesDao(): UserPreferencesDao
    abstract fun connectedAccountDao(): ConnectedAccountDao
    abstract fun syncHistoryDao(): SyncHistoryDao
    abstract fun cachedArtworkDao(): CachedArtworkDao
    abstract fun syncStateDao(): SyncStateDao
    abstract fun syncConflictDao(): SyncConflictDao
    abstract fun phase3Dao(): Phase3Dao
}

/**
 * Explicit migrations. Version 1 was the initial internal schema (without the conflict queue);
 * version 2 adds the durable conflict table. Never use destructive fallback in production.
 */
object DatabaseMigrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `sync_conflicts` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `provider` TEXT NOT NULL,
                    `anime_id` INTEGER NOT NULL,
                    `anime_title` TEXT NOT NULL,
                    `remote_anime_id` TEXT,
                    `remote_entry_id` TEXT,
                    `reason` TEXT NOT NULL,
                    `local_exists` INTEGER NOT NULL,
                    `remote_exists` INTEGER NOT NULL,
                    `local_payload` TEXT,
                    `remote_payload` TEXT,
                    `conflicting_fields` TEXT NOT NULL,
                    `detected_at` INTEGER NOT NULL,
                    `resolved_at` INTEGER,
                    `resolution` TEXT
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_conflicts_resolved_at` ON `sync_conflicts` (`resolved_at`)")
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `anime` ADD COLUMN `imdb_id` TEXT")
        }
    }

    /** Version 4 caches provider details extras (relations, credits, trailer) and stores the trailer toggle. */
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `anime` ADD COLUMN `extras_json` TEXT NOT NULL DEFAULT '{}'")
            db.execSQL("ALTER TABLE `user_preferences` ADD COLUMN `show_trailers` INTEGER NOT NULL DEFAULT 1")
        }
    }

    /** Version 5 adds Phase 3 tables. No existing table is altered or dropped, so user data is untouched. */
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `collections` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `cover_image_url` TEXT, `accent_color` INTEGER NOT NULL, `is_public` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, `sort_order` INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `collection_items` (`collection_id` INTEGER NOT NULL, `anime_id` INTEGER NOT NULL, `position` INTEGER NOT NULL, `added_at` INTEGER NOT NULL, `snapshot_json` TEXT NOT NULL, PRIMARY KEY(`collection_id`, `anime_id`), FOREIGN KEY(`collection_id`) REFERENCES `collections`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_collection_items_anime_id` ON `collection_items` (`anime_id`)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `recommendation_cache` (`cache_key` TEXT NOT NULL, `payload_json` TEXT NOT NULL, `updated_at` INTEGER NOT NULL, PRIMARY KEY(`cache_key`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `recommendation_feedback` (`anime_id` INTEGER NOT NULL, `anime_key` TEXT NOT NULL, `action` TEXT NOT NULL, `updated_at` INTEGER NOT NULL, PRIMARY KEY(`anime_id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `schedule_cache` (`anime_id` INTEGER NOT NULL, `payload_json` TEXT NOT NULL, `fetched_at` INTEGER NOT NULL, `status` TEXT NOT NULL, PRIMARY KEY(`anime_id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `profile_customization` (`id` INTEGER NOT NULL, `display_name` TEXT NOT NULL, `bio` TEXT NOT NULL, `avatar_url` TEXT, `banner_url` TEXT, `favourite_anime_ids` TEXT NOT NULL, `favourite_genres` TEXT NOT NULL, `favourite_character` TEXT NOT NULL, `favourite_studio` TEXT NOT NULL, `accent_color` INTEGER NOT NULL, `theme_mode` TEXT NOT NULL, `is_public` INTEGER NOT NULL, `show_stats` INTEGER NOT NULL, `show_collections` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `notification_preferences` (`id` INTEGER NOT NULL, `master_enabled` INTEGER NOT NULL, `new_episode_enabled` INTEGER NOT NULL, `upcoming_reminder_enabled` INTEGER NOT NULL, `airing_soon_enabled` INTEGER NOT NULL, `new_season_enabled` INTEGER NOT NULL, `watchlist_reminder_enabled` INTEGER NOT NULL, `recommendations_enabled` INTEGER NOT NULL, `reminder_minutes` INTEGER NOT NULL, `frequency_hours` INTEGER NOT NULL, `quiet_hours_enabled` INTEGER NOT NULL, `quiet_start_hour` INTEGER NOT NULL, `quiet_end_hour` INTEGER NOT NULL, `selected_only` INTEGER NOT NULL, `selected_anime_ids` TEXT NOT NULL, `updated_at` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `notification_log` (`dedupe_key` TEXT NOT NULL, `anime_id` INTEGER, `type` TEXT NOT NULL, `scheduled_for` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, PRIMARY KEY(`dedupe_key`))")
        }
    }

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
}