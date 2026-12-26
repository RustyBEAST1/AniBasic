package app.anibasic.android.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import app.anibasic.android.data.local.entity.AnimeEntity
import app.anibasic.android.data.local.entity.CachedArtworkEntity
import app.anibasic.android.data.local.entity.ConnectedAccountEntity
import app.anibasic.android.data.local.entity.EpisodeProgressEntity
import app.anibasic.android.data.local.entity.FavouriteEntity
import app.anibasic.android.data.local.entity.LibraryEntryEntity
import app.anibasic.android.data.local.entity.LibraryEntryWithAnime
import app.anibasic.android.data.local.entity.LibraryTombstoneEntity
import app.anibasic.android.data.local.entity.SyncBaselineEntity
import app.anibasic.android.data.local.entity.SyncConflictEntity
import app.anibasic.android.data.local.entity.SyncHistoryEntity
import app.anibasic.android.data.local.entity.UserPreferencesEntity
import app.anibasic.android.data.local.entity.WatchedEpisodeRow
import app.anibasic.android.domain.model.Provider
import kotlinx.coroutines.flow.Flow

@Dao
interface AnimeDao {
    @Query("SELECT * FROM anime WHERE id = :id")
    fun observeById(id: Long): Flow<AnimeEntity?>

    @Query("SELECT * FROM anime WHERE id = :id")
    suspend fun getById(id: Long): AnimeEntity?

    @Query("SELECT * FROM anime")
    suspend fun getAll(): List<AnimeEntity>

    @Query("SELECT * FROM anime WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<Long>): List<AnimeEntity>

    @Query("SELECT * FROM anime WHERE anilist_id = :anilistId LIMIT 1")
    suspend fun findByAniListId(anilistId: Int): AnimeEntity?

    @Query("SELECT * FROM anime WHERE mal_id = :malId LIMIT 1")
    suspend fun findByMalId(malId: Int): AnimeEntity?

    @Query("SELECT * FROM anime WHERE kitsu_id = :kitsuId LIMIT 1")
    suspend fun findByKitsuId(kitsuId: String): AnimeEntity?

    @Query("SELECT * FROM anime WHERE imdb_id = :imdbId LIMIT 1")
    suspend fun findByImdbId(imdbId: String): AnimeEntity?

    @Query("UPDATE anime SET imdb_id = :imdbId WHERE id = :animeId")
    suspend fun updateImdbId(animeId: Long, imdbId: String)

    @Query("UPDATE anime SET cover_image = :url, poster_image = :url WHERE id = :animeId")
    suspend fun updatePosterArtwork(animeId: Long, url: String)

    /**
     * Fetches candidate rows for any title field, including the JSON-encoded alternative titles.
     * Callers must verify matches with the normalized identity rules in `AnimeMatcher`.
     * Plain `LIKE` keeps this compatible with the existing Room v5 schema (no migration needed).
     */
    @Query(
        "SELECT * FROM anime WHERE title LIKE '%' || :needle || '%' " +
            "OR COALESCE(english_title, '') LIKE '%' || :needle || '%' " +
            "OR COALESCE(japanese_title, '') LIKE '%' || :needle || '%' " +
            "OR alternative_titles LIKE '%' || :needle || '%'",
    )
    suspend fun findByTitleNeedle(needle: String): List<AnimeEntity>

    @Upsert
    suspend fun upsert(entity: AnimeEntity): Long
}

@Dao
interface LibraryDao {
    @Transaction
    @Query("SELECT * FROM library_entries")
    fun observeAllWithAnime(): Flow<List<LibraryEntryWithAnime>>

    @Transaction
    @Query("SELECT * FROM library_entries WHERE anime_id = :animeId LIMIT 1")
    fun observeByAnimeId(animeId: Long): Flow<LibraryEntryWithAnime?>

    @Query("SELECT * FROM library_entries WHERE anime_id = :animeId LIMIT 1")
    suspend fun getByAnimeId(animeId: Long): LibraryEntryEntity?

    @Query("SELECT * FROM library_entries")
    suspend fun getAll(): List<LibraryEntryEntity>

    @Query("SELECT * FROM library_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): LibraryEntryEntity?

    @Upsert
    suspend fun upsert(entry: LibraryEntryEntity): Long

    @Query("DELETE FROM library_entries WHERE anime_id = :animeId")
    suspend fun deleteByAnimeId(animeId: Long)

    @Query("DELETE FROM library_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface EpisodeProgressDao {
    @Query("SELECT * FROM episode_progress WHERE anime_id = :animeId ORDER BY episode_number")
    fun observeForAnime(animeId: Long): Flow<List<EpisodeProgressEntity>>

    @Query(
        "SELECT e.anime_id AS anime_id, e.episode_number AS episode_number, e.watched_at AS watched_at, " +
            "a.title AS title, a.poster_image AS poster_image, a.cover_image AS cover_image, " +
            "a.imdb_id AS imdb_id, a.episode_count AS episode_count " +
            "FROM episode_progress e INNER JOIN anime a ON a.id = e.anime_id " +
            "ORDER BY e.watched_at DESC, e.episode_number DESC LIMIT :limit",
    )
    fun observeRecent(limit: Int): Flow<List<WatchedEpisodeRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(progress: EpisodeProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(progress: List<EpisodeProgressEntity>)

    @Query("DELETE FROM episode_progress WHERE anime_id = :animeId AND episode_number = :episodeNumber")
    suspend fun deleteEpisode(animeId: Long, episodeNumber: Int)

    @Query("DELETE FROM episode_progress WHERE anime_id = :animeId AND episode_number > :episodeNumber")
    suspend fun deleteAfter(animeId: Long, episodeNumber: Int)

    @Query("DELETE FROM episode_progress WHERE anime_id = :animeId")
    suspend fun deleteForAnime(animeId: Long)
}

@Dao
interface FavouriteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(favourite: FavouriteEntity)

    @Query("DELETE FROM favourites WHERE anime_id = :animeId")
    suspend fun delete(animeId: Long)

    @Query("SELECT anime_id FROM favourites")
    fun observeIds(): Flow<List<Long>>
}

@Dao
interface UserPreferencesDao {
    @Query("SELECT * FROM user_preferences WHERE id = 1")
    fun observe(): Flow<UserPreferencesEntity?>

    @Query("SELECT * FROM user_preferences WHERE id = 1")
    suspend fun get(): UserPreferencesEntity?

    @Upsert
    suspend fun upsert(entity: UserPreferencesEntity)
}

@Dao
interface ConnectedAccountDao {
    @Query("SELECT * FROM connected_accounts ORDER BY connected_at")
    fun observeAll(): Flow<List<ConnectedAccountEntity>>

    @Query("SELECT * FROM connected_accounts WHERE provider = :provider LIMIT 1")
    suspend fun get(provider: Provider): ConnectedAccountEntity?

    @Query("SELECT provider FROM connected_accounts")
    suspend fun getProviders(): List<Provider>

    @Upsert
    suspend fun upsert(entity: ConnectedAccountEntity)

    @Query("DELETE FROM connected_accounts WHERE provider = :provider")
    suspend fun delete(provider: Provider)
}

@Dao
interface SyncHistoryDao {
    @Query("SELECT * FROM sync_history ORDER BY started_at DESC")
    fun observeAll(): Flow<List<SyncHistoryEntity>>

    @Query("SELECT * FROM sync_history WHERE provider = :provider ORDER BY started_at DESC")
    fun observeForProvider(provider: Provider): Flow<List<SyncHistoryEntity>>

    @Insert
    suspend fun insert(entity: SyncHistoryEntity): Long

    @Query("SELECT * FROM sync_history WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SyncHistoryEntity?
}

@Dao
interface CachedArtworkDao {
    @Query("SELECT * FROM cached_artwork WHERE anime_id = :animeId ORDER BY kind, quality_score DESC")
    fun observeForAnime(animeId: Long): Flow<List<CachedArtworkEntity>>

    @Query("SELECT * FROM cached_artwork WHERE anime_id = :animeId ORDER BY kind, quality_score DESC")
    suspend fun getForAnime(animeId: Long): List<CachedArtworkEntity>

    @Upsert
    suspend fun upsertAll(entries: List<CachedArtworkEntity>)

    @Query("DELETE FROM cached_artwork WHERE anime_id = :animeId")
    suspend fun deleteForAnime(animeId: Long)
}

@Dao
interface SyncStateDao {
    @Query("SELECT * FROM sync_baselines WHERE provider = :provider")
    suspend fun getBaselines(provider: Provider): List<SyncBaselineEntity>

    @Query("SELECT * FROM sync_baselines WHERE provider = :provider AND anime_id = :animeId LIMIT 1")
    suspend fun getBaseline(provider: Provider, animeId: Long): SyncBaselineEntity?

    @Upsert
    suspend fun upsertBaseline(entity: SyncBaselineEntity)

    @Query("DELETE FROM sync_baselines WHERE provider = :provider AND anime_id = :animeId")
    suspend fun deleteBaseline(provider: Provider, animeId: Long)

    @Query("DELETE FROM sync_baselines WHERE anime_id = :animeId")
    suspend fun deleteBaselinesForAnime(animeId: Long)

    @Query("SELECT * FROM library_tombstones")
    suspend fun getTombstones(): List<LibraryTombstoneEntity>

    @Query("SELECT * FROM library_tombstones WHERE anime_id = :animeId LIMIT 1")
    suspend fun getTombstone(animeId: Long): LibraryTombstoneEntity?

    @Upsert
    suspend fun upsertTombstone(entity: LibraryTombstoneEntity)

    @Query("DELETE FROM library_tombstones WHERE anime_id = :animeId")
    suspend fun deleteTombstone(animeId: Long)
}

@Dao
interface SyncConflictDao {
    @Query("SELECT * FROM sync_conflicts WHERE resolved_at IS NULL ORDER BY detected_at DESC")
    fun observeUnresolved(): Flow<List<SyncConflictEntity>>

    @Query("SELECT * FROM sync_conflicts ORDER BY detected_at DESC")
    fun observeAll(): Flow<List<SyncConflictEntity>>

    @Query("SELECT * FROM sync_conflicts WHERE provider = :provider AND resolved_at IS NULL ORDER BY detected_at DESC")
    fun observeUnresolvedForProvider(provider: Provider): Flow<List<SyncConflictEntity>>

    @Query("SELECT * FROM sync_conflicts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SyncConflictEntity?

    @Query("SELECT * FROM sync_conflicts WHERE provider = :provider AND anime_id = :animeId AND resolved_at IS NULL LIMIT 1")
    suspend fun findUnresolved(provider: Provider, animeId: Long): SyncConflictEntity?

    @Upsert
    suspend fun upsert(entity: SyncConflictEntity): Long

    @Query("UPDATE sync_conflicts SET resolved_at = :resolvedAt, resolution = :resolution WHERE id = :id")
    suspend fun markResolved(id: Long, resolvedAt: Long, resolution: app.anibasic.android.domain.model.ConflictResolution)
}