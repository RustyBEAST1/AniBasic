package app.anibasic.android.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DatabaseMigrationTest {

    private lateinit var context: Context
    private var database: AniBasicDatabase? = null
    private val name = "migration-test.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(name)
    }

    @After
    fun tearDown() {
        database?.close()
        context.deleteDatabase(name)
    }

    @Test
    fun `full migration path covers versions 1 through 5`() {
        assertEquals(
            listOf(1 to 2, 2 to 3, 3 to 4, 4 to 5),
            DatabaseMigrations.ALL.map { it.startVersion to it.endVersion },
        )
    }

    @Test
    fun `migrating a version 1 database to version 5 preserves data and adds new schema`() = runBlocking {
        createLegacyV1Database()

        val room = Room.databaseBuilder(context, AniBasicDatabase::class.java, name)
            .addMigrations(*DatabaseMigrations.ALL)
            .allowMainThreadQueries()
            .build()
        database = room

        // Accessing the database triggers the 1 -> 2 -> 3 -> 4 -> 5 migrations and schema validation.
        val sqlite = room.openHelper.writableDatabase
        assertEquals(5, sqlite.version)

        val anime = room.animeDao().getById(7L)
        assertNotNull(anime)
        assertEquals("Legacy Anime", anime!!.title)
        assertNull(anime.imdbId)
        assertEquals("{}", anime.extrasJson)

        val entry = room.libraryDao().getByAnimeId(7L)
        assertNotNull(entry)
        assertEquals(5, entry!!.currentEpisode)

        val watched = room.episodeProgressDao().observeForAnime(7L).first()
        assertEquals(listOf(1, 2, 3, 4, 5), watched.map { it.episodeNumber })

        val preferences = room.userPreferencesDao().get()
        assertNotNull(preferences)
        assertTrue(preferences!!.showTrailers)

        val tables = queryTables(sqlite)
        assertTrue("sync_conflicts" in tables)
        assertTrue("collections" in tables)
        assertTrue("collection_items" in tables)
        assertTrue("recommendation_cache" in tables)
        assertTrue("recommendation_feedback" in tables)
        assertTrue("schedule_cache" in tables)
        assertTrue("profile_customization" in tables)
        assertTrue("notification_preferences" in tables)
        assertTrue("notification_log" in tables)

        // New tables are usable through the upgraded DAOs.
        assertTrue(room.phase3Dao().observeCollections().first().isEmpty())
        assertNull(room.phase3Dao().getNotificationPreferences())
    }

    private fun queryTables(sqlite: androidx.sqlite.db.SupportSQLiteDatabase): Set<String> {
        val tables = mutableSetOf<String>()
        sqlite.query("SELECT name FROM sqlite_master WHERE type = 'table'").use { cursor ->
            while (cursor.moveToNext()) {
                tables += cursor.getString(0)
            }
        }
        return tables
    }

    private fun createLegacyV1Database() {
        val file = context.getDatabasePath(name)
        file.parentFile?.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            LEGACY_V1_SCHEMA.forEach(db::execSQL)
            db.execSQL(
                """
                INSERT INTO anime (
                    id, anilist_id, mal_id, kitsu_id, title, english_title, japanese_title,
                    alternative_titles, synopsis, genres, tags, format, release_year, season,
                    episode_count, airing_status, studios, average_rating, cover_image,
                    poster_image, banner_image, source_provider, site_url, updated_at
                ) VALUES (
                    7, 100, 200, NULL, 'Legacy Anime', NULL, NULL,
                    '[]', NULL, '[]', '[]', 'TV', 2020, 'UNKNOWN',
                    12, 'UNKNOWN', '[]', NULL, NULL,
                    NULL, NULL, 'ANILIST', NULL, 123
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT INTO library_entries (
                    id, anime_id, status, current_episode, total_episodes, personal_rating,
                    is_favourite, start_date, finish_date, notes, created_at, updated_at,
                    dirty_providers, last_modified_provider
                ) VALUES (3, 7, 'WATCHING', 5, 12, 8.0, 1, NULL, NULL, 'notes', 10, 20, '[]', NULL)
                """.trimIndent(),
            )
            for (episode in 1..5) {
                db.execSQL(
                    "INSERT INTO episode_progress (anime_id, episode_number, watched_at) VALUES (7, $episode, ${episode * 10})",
                )
            }
            db.execSQL(
                """
                INSERT INTO user_preferences (
                    id, default_catalog_provider, default_library_provider, conflict_policy,
                    provider_priority, auto_sync_on_connect, theme_mode,
                    high_quality_artwork_only, updated_at
                ) VALUES (
                    1, 'ANILIST', 'ANILIST', 'ASK',
                    'ANILIST', 1, 'SYSTEM',
                    0, 456
                )
                """.trimIndent(),
            )
            db.version = 1
        } finally {
            db.close()
        }
    }

    private companion object {
        val LEGACY_V1_SCHEMA = listOf(
            "CREATE TABLE IF NOT EXISTS `anime` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `anilist_id` INTEGER, `mal_id` INTEGER, `kitsu_id` TEXT, `title` TEXT NOT NULL, `english_title` TEXT, `japanese_title` TEXT, `alternative_titles` TEXT NOT NULL, `synopsis` TEXT, `genres` TEXT NOT NULL, `tags` TEXT NOT NULL, `format` TEXT NOT NULL, `release_year` INTEGER, `season` TEXT NOT NULL, `episode_count` INTEGER, `airing_status` TEXT NOT NULL, `studios` TEXT NOT NULL, `average_rating` REAL, `cover_image` TEXT, `poster_image` TEXT, `banner_image` TEXT, `source_provider` TEXT NOT NULL, `site_url` TEXT, `updated_at` INTEGER NOT NULL)",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_anime_anilist_id` ON `anime` (`anilist_id`)",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_anime_mal_id` ON `anime` (`mal_id`)",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_anime_kitsu_id` ON `anime` (`kitsu_id`)",
            "CREATE INDEX IF NOT EXISTS `index_anime_title` ON `anime` (`title`)",
            "CREATE TABLE IF NOT EXISTS `library_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `anime_id` INTEGER NOT NULL, `status` TEXT NOT NULL, `current_episode` INTEGER NOT NULL, `total_episodes` INTEGER, `personal_rating` REAL, `is_favourite` INTEGER NOT NULL, `start_date` INTEGER, `finish_date` INTEGER, `notes` TEXT NOT NULL, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, `dirty_providers` TEXT NOT NULL, `last_modified_provider` TEXT, FOREIGN KEY(`anime_id`) REFERENCES `anime`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_library_entries_anime_id` ON `library_entries` (`anime_id`)",
            "CREATE INDEX IF NOT EXISTS `index_library_entries_status` ON `library_entries` (`status`)",
            "CREATE TABLE IF NOT EXISTS `episode_progress` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `anime_id` INTEGER NOT NULL, `episode_number` INTEGER NOT NULL, `watched_at` INTEGER NOT NULL, FOREIGN KEY(`anime_id`) REFERENCES `anime`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_episode_progress_anime_id_episode_number` ON `episode_progress` (`anime_id`, `episode_number`)",
            "CREATE TABLE IF NOT EXISTS `favourites` (`anime_id` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, PRIMARY KEY(`anime_id`), FOREIGN KEY(`anime_id`) REFERENCES `anime`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE TABLE IF NOT EXISTS `user_preferences` (`id` INTEGER NOT NULL, `default_catalog_provider` TEXT NOT NULL, `default_library_provider` TEXT NOT NULL, `conflict_policy` TEXT NOT NULL, `provider_priority` TEXT NOT NULL, `auto_sync_on_connect` INTEGER NOT NULL, `theme_mode` TEXT NOT NULL, `high_quality_artwork_only` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            "CREATE TABLE IF NOT EXISTS `connected_accounts` (`provider` TEXT NOT NULL, `remote_user_id` TEXT NOT NULL, `username` TEXT NOT NULL, `avatar_url` TEXT, `token_expires_at` INTEGER, `connected_at` INTEGER NOT NULL, `scopes` TEXT NOT NULL, PRIMARY KEY(`provider`))",
            "CREATE TABLE IF NOT EXISTS `sync_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `provider` TEXT NOT NULL, `trigger` TEXT NOT NULL, `status` TEXT NOT NULL, `started_at` INTEGER NOT NULL, `finished_at` INTEGER, `imported_count` INTEGER NOT NULL, `pulled_count` INTEGER NOT NULL, `pushed_count` INTEGER NOT NULL, `deleted_count` INTEGER NOT NULL, `conflict_count` INTEGER NOT NULL, `skipped_count` INTEGER NOT NULL, `failed_count` INTEGER NOT NULL, `message` TEXT)",
            "CREATE INDEX IF NOT EXISTS `index_sync_history_provider_started_at` ON `sync_history` (`provider`, `started_at`)",
            "CREATE TABLE IF NOT EXISTS `cached_artwork` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `anime_id` INTEGER NOT NULL, `provider` TEXT NOT NULL, `kind` TEXT NOT NULL, `url` TEXT NOT NULL, `width` INTEGER, `height` INTEGER, `aspect_ratio` REAL, `quality_score` REAL NOT NULL, `is_low_resolution` INTEGER NOT NULL, `is_verified` INTEGER NOT NULL, `is_selected` INTEGER NOT NULL, `last_checked_at` INTEGER NOT NULL, FOREIGN KEY(`anime_id`) REFERENCES `anime`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_cached_artwork_anime_id_url` ON `cached_artwork` (`anime_id`, `url`)",
            "CREATE TABLE IF NOT EXISTS `sync_baselines` (`provider` TEXT NOT NULL, `anime_id` INTEGER NOT NULL, `remote_entry_id` TEXT, `fingerprint` TEXT NOT NULL, `synced_at` INTEGER NOT NULL, PRIMARY KEY(`provider`, `anime_id`))",
            "CREATE TABLE IF NOT EXISTS `library_tombstones` (`anime_id` INTEGER NOT NULL, `dirty_providers` TEXT NOT NULL, `deleted_at` INTEGER NOT NULL, PRIMARY KEY(`anime_id`))",
        )
    }
}
