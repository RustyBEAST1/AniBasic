package app.anibasic.android.data.repository

import androidx.room.withTransaction
import app.anibasic.android.core.AppError
import app.anibasic.android.core.AppResult
import app.anibasic.android.core.ProviderException
import app.anibasic.android.core.appCall
import app.anibasic.android.data.local.AniBasicDatabase
import app.anibasic.android.data.local.dao.ConnectedAccountDao
import app.anibasic.android.data.local.dao.EpisodeProgressDao
import app.anibasic.android.data.local.dao.FavouriteDao
import app.anibasic.android.data.local.dao.LibraryDao
import app.anibasic.android.data.local.dao.SyncStateDao
import app.anibasic.android.data.local.entity.EpisodeProgressEntity
import app.anibasic.android.data.local.entity.FavouriteEntity
import app.anibasic.android.data.local.entity.LibraryTombstoneEntity
import app.anibasic.android.data.local.mapper.toDomain
import app.anibasic.android.data.local.mapper.toEntity
import app.anibasic.android.domain.model.ActivityItem
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.EpisodeProgress
import app.anibasic.android.domain.model.LibraryEntry
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.LibraryTombstone
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.repository.applyQuery
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LibraryRepositoryImpl @Inject constructor(
    private val animeRepository: AnimeRepositoryImpl,
    private val database: AniBasicDatabase,
    private val libraryDao: LibraryDao,
    private val episodeProgressDao: EpisodeProgressDao,
    private val favouriteDao: FavouriteDao,
    private val connectedAccountDao: ConnectedAccountDao,
    private val syncStateDao: SyncStateDao,
    private val coordinator: LibraryMutationCoordinator,
) : LibraryRepository {

    override fun observeLibrary(query: LibraryQuery): Flow<List<LibraryItem>> =
        libraryDao.observeAllWithAnime().map { list ->
            list.map { it.toDomain() }.applyQuery(query)
        }

    override fun observeEntry(animeId: Long): Flow<LibraryEntry?> =
        libraryDao.observeByAnimeId(animeId).map { it?.entry?.toDomain() }

    override suspend fun getEntry(animeId: Long): LibraryEntry? =
        libraryDao.getByAnimeId(animeId)?.toDomain()

    override suspend fun getAllEntries(): List<LibraryEntry> =
        libraryDao.getAll().map { it.toDomain() }

    override suspend fun getTombstones(): List<LibraryTombstone> =
        syncStateDao.getTombstones().map { it.toDomain() }

    override fun observeEpisodeProgress(animeId: Long): Flow<List<EpisodeProgress>> =
        episodeProgressDao.observeForAnime(animeId).map { list -> list.map { it.toDomain() } }

    override fun observeRecentActivity(limit: Int): Flow<List<ActivityItem>> =
        episodeProgressDao.observeRecent(limit).map { rows ->
            rows.map { row ->
                ActivityItem(
                    animeId = row.animeId,
                    animeTitle = row.title,
                    episodeNumber = row.episodeNumber,
                    totalEpisodes = row.episodeCount,
                    watchedAt = row.watchedAt,
                    artworkUrl = row.posterImage ?: row.coverImage,
                )
            }
        }

    override suspend fun addAnime(
        anime: Anime,
        status: TrackingStatus,
        currentEpisode: Int,
        rating: Double?,
        startDate: LocalDate?,
        finishDate: LocalDate?,
        notes: String,
        isFavourite: Boolean,
    ): AppResult<LibraryEntry> = appCall {
        val cached = animeRepository.cacheAnime(anime)
        coordinator.withLock {
            database.withTransaction {
                val existing = libraryDao.getByAnimeId(cached.id)?.toDomain()
                if (existing != null) {
                    return@withTransaction existing
                }
                val now = System.currentTimeMillis()
                val dirty = connectedDirtySet()
                val entry = LibraryEntry(
                    animeId = cached.id,
                    status = status,
                    currentEpisode = if (status == TrackingStatus.COMPLETED && currentEpisode == 0) {
                        cached.episodeCount ?: 0
                    } else {
                        currentEpisode
                    },
                    totalEpisodes = cached.episodeCount,
                    personalRating = rating,
                    isFavourite = isFavourite,
                    startDate = startDate ?: if (status == TrackingStatus.WATCHING) LocalDate.now() else null,
                    finishDate = finishDate ?: if (status == TrackingStatus.COMPLETED) LocalDate.now() else null,
                    notes = notes,
                    createdAt = now,
                    updatedAt = now,
                    dirtyProviders = dirty,
                )
                syncStateDao.deleteTombstone(cached.id)
                val rowId = libraryDao.upsert(entry.toEntity())
                if (entry.isFavourite) {
                    favouriteDao.upsert(FavouriteEntity(animeId = cached.id, createdAt = now))
                }
                if (entry.currentEpisode > 0) {
                    episodeProgressDao.insertAll(
                        (1..entry.currentEpisode).map { epNum ->
                            EpisodeProgressEntity(
                                animeId = cached.id,
                                episodeNumber = epNum,
                                watchedAt = now,
                            )
                        },
                    )
                }
                val finalId = if (entry.id != 0L) entry.id else rowId
                entry.copy(id = finalId)
            }
        }
    }

    override suspend fun removeAnime(animeId: Long): AppResult<Unit> = appCall {
        coordinator.withLock {
            database.withTransaction {
                val connected = connectedDirtySet()
                val baselines = connected.filter { provider ->
                    syncStateDao.getBaseline(provider, animeId) != null
                }.toSet()

                if (baselines.isNotEmpty()) {
                    syncStateDao.upsertTombstone(
                        LibraryTombstoneEntity(
                            animeId = animeId,
                            dirtyProviders = baselines,
                            deletedAt = System.currentTimeMillis(),
                        ),
                    )
                }
                libraryDao.deleteByAnimeId(animeId)
                episodeProgressDao.deleteForAnime(animeId)
                favouriteDao.delete(animeId)
            }
        }
    }

    override suspend fun updateStatus(animeId: Long, status: TrackingStatus): AppResult<LibraryEntry> =
        mutateEntry(animeId) { entry ->
            val total = entry.totalEpisodes
            val updatedEpisode = when {
                status == TrackingStatus.COMPLETED && total != null -> total
                else -> entry.currentEpisode
            }
            if (updatedEpisode > entry.currentEpisode) {
                val now = System.currentTimeMillis()
                episodeProgressDao.insertAll(
                    ((entry.currentEpisode + 1)..updatedEpisode).map { epNum ->
                        EpisodeProgressEntity(
                            animeId = animeId,
                            episodeNumber = epNum,
                            watchedAt = now,
                        )
                    },
                )
            }
            val start = entry.startDate ?: if (status == TrackingStatus.WATCHING) LocalDate.now() else null
            val finish = when (status) {
                TrackingStatus.COMPLETED -> entry.finishDate ?: LocalDate.now()
                // Moving away from Completed clears the completion date so the entry is not left
                // looking finished while it is being watched again.
                else -> if (entry.status == TrackingStatus.COMPLETED) null else entry.finishDate
            }
            entry.copy(
                status = status,
                currentEpisode = updatedEpisode,
                startDate = start,
                finishDate = finish,
            )
        }

    override suspend fun setProgress(animeId: Long, episode: Int, autoComplete: Boolean): AppResult<LibraryEntry> = appCall {
        coordinator.withLock {
            database.withTransaction {
                applyProgressLocked(animeId, episode, autoComplete)
            }
        }
    }

    override suspend fun incrementEpisode(animeId: Long): AppResult<LibraryEntry> = appCall {
        coordinator.withLock {
            database.withTransaction {
                val current = libraryDao.getByAnimeId(animeId)?.currentEpisode ?: 0
                applyProgressLocked(animeId, current + 1, autoComplete = true)
            }
        }
    }

    override suspend fun decrementEpisode(animeId: Long): AppResult<LibraryEntry> = appCall {
        coordinator.withLock {
            database.withTransaction {
                val current = libraryDao.getByAnimeId(animeId)?.currentEpisode ?: 0
                applyProgressLocked(animeId, (current - 1).coerceAtLeast(0), autoComplete = true)
            }
        }
    }

    private suspend fun applyProgressLocked(animeId: Long, episode: Int, autoComplete: Boolean): LibraryEntry =
        mutateEntryLocked(animeId) { entry ->
            val clamped = episode.coerceAtLeast(0).let { ep ->
                entry.totalEpisodes?.let { maxEp -> ep.coerceAtMost(maxEp) } ?: ep
            }
            val now = System.currentTimeMillis()
            if (clamped > entry.currentEpisode) {
                episodeProgressDao.insertAll(
                    ((entry.currentEpisode + 1)..clamped).map { epNum ->
                        EpisodeProgressEntity(
                            animeId = animeId,
                            episodeNumber = epNum,
                            watchedAt = now,
                        )
                    },
                )
            } else if (clamped < entry.currentEpisode) {
                episodeProgressDao.deleteAfter(animeId, clamped)
            }

            val autoCompleted = autoComplete && entry.totalEpisodes != null && clamped >= entry.totalEpisodes
            val wasCompleted = entry.status == TrackingStatus.COMPLETED
            val reopened = wasCompleted && entry.totalEpisodes != null && clamped < entry.totalEpisodes
            val nextStatus = when {
                autoCompleted -> TrackingStatus.COMPLETED
                reopened -> TrackingStatus.WATCHING
                clamped > 0 && entry.status == TrackingStatus.PLANNING -> TrackingStatus.WATCHING
                else -> entry.status
            }
            entry.copy(
                currentEpisode = clamped,
                status = nextStatus,
                startDate = entry.startDate ?: if (clamped > 0) LocalDate.now() else null,
                finishDate = when {
                    autoCompleted -> entry.finishDate ?: LocalDate.now()
                    wasCompleted && nextStatus != TrackingStatus.COMPLETED -> null
                    else -> entry.finishDate
                },
            )
        }

    override suspend fun updateRating(animeId: Long, rating: Double?): AppResult<LibraryEntry> =
        mutateEntry(animeId) { entry ->
            val clamped = rating?.coerceIn(0.0, 10.0)
            entry.copy(personalRating = clamped)
        }

    override suspend fun setFavourite(animeId: Long, isFavourite: Boolean): AppResult<LibraryEntry> =
        mutateEntry(animeId) { entry ->
            if (isFavourite) {
                favouriteDao.upsert(FavouriteEntity(animeId = animeId, createdAt = System.currentTimeMillis()))
            } else {
                favouriteDao.delete(animeId)
            }
            entry.copy(isFavourite = isFavourite)
        }

    override suspend fun toggleFavourite(animeId: Long): AppResult<LibraryEntry> = appCall {
        coordinator.withLock {
            database.withTransaction {
                val existing = libraryDao.getByAnimeId(animeId)?.toDomain()
                    ?: throw ProviderException(AppError.NotFound(detail = "Library entry for anime $animeId not found"))
                val isFavourite = !existing.isFavourite
                if (isFavourite) {
                    favouriteDao.upsert(FavouriteEntity(animeId = animeId, createdAt = System.currentTimeMillis()))
                } else {
                    favouriteDao.delete(animeId)
                }
                mutateEntryLocked(animeId) { entry -> entry.copy(isFavourite = isFavourite) }
            }
        }
    }

    override suspend fun updateDates(
        animeId: Long,
        startDate: LocalDate?,
        finishDate: LocalDate?,
    ): AppResult<LibraryEntry> = mutateEntry(animeId) { entry ->
        entry.copy(startDate = startDate, finishDate = finishDate)
    }

    override suspend fun updateNotes(animeId: Long, notes: String): AppResult<LibraryEntry> =
        mutateEntry(animeId) { entry ->
            entry.copy(notes = notes)
        }

    private suspend fun mutateEntry(
        animeId: Long,
        transform: suspend (LibraryEntry) -> LibraryEntry,
    ): AppResult<LibraryEntry> = appCall {
        coordinator.withLock {
            database.withTransaction {
                mutateEntryLocked(animeId, transform)
            }
        }
    }

    /** Caller must hold [coordinator] and be inside a database transaction. */
    private suspend fun mutateEntryLocked(
        animeId: Long,
        transform: suspend (LibraryEntry) -> LibraryEntry,
    ): LibraryEntry {
        val existing = libraryDao.getByAnimeId(animeId)?.toDomain()
            ?: throw ProviderException(AppError.NotFound(detail = "Library entry for anime $animeId not found"))
        val dirty = connectedDirtySet()
        val now = System.currentTimeMillis()
        val updated = transform(existing).copy(
            updatedAt = now,
            dirtyProviders = existing.dirtyProviders + dirty,
        )
        libraryDao.upsert(updated.toEntity())
        return updated
    }

    private suspend fun connectedDirtySet(): Set<Provider> =
        connectedAccountDao.getProviders().toSet()
}
