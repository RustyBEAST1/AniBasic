package app.anibasic.android.data.repository

import androidx.room.withTransaction
import app.anibasic.android.core.AppError
import app.anibasic.android.core.AppResult
import app.anibasic.android.core.ProviderException
import app.anibasic.android.core.appCall
import app.anibasic.android.core.getOrThrow
import app.anibasic.android.core.runSuspendCatching
import app.anibasic.android.core.userMessage
import app.anibasic.android.data.local.AniBasicDatabase
import app.anibasic.android.data.local.dao.AnimeDao
import app.anibasic.android.data.local.dao.EpisodeProgressDao
import app.anibasic.android.data.local.dao.FavouriteDao
import app.anibasic.android.data.local.dao.LibraryDao
import app.anibasic.android.data.local.dao.SyncConflictDao
import app.anibasic.android.data.local.dao.SyncHistoryDao
import app.anibasic.android.data.local.dao.SyncStateDao
import app.anibasic.android.data.local.entity.FavouriteEntity
import app.anibasic.android.data.local.entity.LibraryTombstoneEntity
import app.anibasic.android.data.local.entity.SyncConflictEntity
import app.anibasic.android.data.local.mapper.toDomain
import app.anibasic.android.data.local.mapper.toEntity
import app.anibasic.android.data.local.mapper.toPayloadJson
import app.anibasic.android.domain.model.ConflictResolution
import app.anibasic.android.domain.model.LibraryEntry
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.RemoteLibraryDataSource
import app.anibasic.android.domain.model.RemoteListUpdate
import app.anibasic.android.domain.model.SyncBaseline
import app.anibasic.android.domain.model.SyncConflict
import app.anibasic.android.domain.model.SyncOutcome
import app.anibasic.android.domain.model.SyncRecord
import app.anibasic.android.domain.model.SyncRunStatus
import app.anibasic.android.domain.model.SyncSummary
import app.anibasic.android.domain.model.SyncTrigger
import app.anibasic.android.domain.model.TrackState
import app.anibasic.android.domain.repository.AuthRepository
import app.anibasic.android.domain.repository.PreferencesRepository
import app.anibasic.android.domain.repository.SyncRepository
import app.anibasic.android.domain.sync.LocalSyncState
import app.anibasic.android.domain.sync.SyncAction
import app.anibasic.android.domain.sync.SyncInput
import app.anibasic.android.domain.sync.SyncPlanner
import app.anibasic.android.domain.sync.TombstoneSyncState
import app.anibasic.android.domain.sync.TrackSnapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncRepositoryImpl @Inject constructor(
    private val database: AniBasicDatabase,
    private val coordinator: LibraryMutationCoordinator,
    private val animeRepository: AnimeRepositoryImpl,
    private val animeDao: AnimeDao,
    private val libraryDao: LibraryDao,
    private val favouriteDao: FavouriteDao,
    private val episodeProgressDao: EpisodeProgressDao,
    private val syncStateDao: SyncStateDao,
    private val syncConflictDao: SyncConflictDao,
    private val syncHistoryDao: SyncHistoryDao,
    private val authRepository: AuthRepository,
    private val preferencesRepository: PreferencesRepository,
    private val remoteSources: Map<Provider, @JvmSuppressWildcards RemoteLibraryDataSource>,
    private val planner: SyncPlanner,
) : SyncRepository {

    /** Serialises sync runs and conflict resolution so a provider is never pushed/imported twice at once. */
    private val syncMutex = Mutex()

    private data class PushSnapshot(
        val state: TrackState,
        val rawState: TrackState,
        val updatedAt: Long,
    )

    private fun LibraryEntry.matchesSnapshot(expectedState: TrackState, expectedUpdatedAt: Long): Boolean =
        updatedAt == expectedUpdatedAt && TrackSnapshots.from(this) == expectedState

    override fun observeHistory(provider: Provider?): Flow<List<SyncRecord>> =
        (if (provider == null) syncHistoryDao.observeAll() else syncHistoryDao.observeForProvider(provider))
            .map { list -> list.map { it.toDomain() } }

    override fun observeConflicts(unresolvedOnly: Boolean): Flow<List<SyncConflict>> =
        (if (unresolvedOnly) syncConflictDao.observeUnresolved() else syncConflictDao.observeAll())
            .map { list -> list.map { it.toDomain() } }

    override suspend fun getUnresolvedConflict(conflictId: Long): SyncConflict? =
        syncConflictDao.getById(conflictId)?.toDomain()?.takeIf { it.resolvedAt == null }

    override suspend fun sync(provider: Provider?, trigger: SyncTrigger): AppResult<SyncOutcome> = appCall {
        syncMutex.withLock {
            val connected = authRepository.getConnectedProviders()
            val targets = if (provider != null) listOf(provider) else connected.toList()
            if (targets.isEmpty()) {
                return@withLock SyncOutcome(results = emptyList())
            }

            val summaries = mutableListOf<SyncSummary>()
            for (target in targets) {
                if (target !in connected) continue
                summaries += syncSingleProvider(target, connected, trigger)
            }
            SyncOutcome(results = summaries)
        }
    }

    override suspend fun resolveConflict(conflictId: Long, resolution: ConflictResolution): AppResult<Unit> = appCall {
        syncMutex.withLock { resolveConflictLocked(conflictId, resolution) }
    }

    private suspend fun resolveConflictLocked(conflictId: Long, resolution: ConflictResolution) {
        val conflictEntity = syncConflictDao.getById(conflictId)
            ?: throw ProviderException(AppError.NotFound(detail = "Conflict $conflictId not found"))
        if (conflictEntity.resolvedAt != null) {
            return
        }
        val conflict = conflictEntity.toDomain()
        val provider = conflict.provider
        val source = remoteSources[provider]
            ?: throw ProviderException(AppError.Configuration(provider, "Missing remote source"))
        val accessToken = authRepository.getAccessToken(provider).getOrThrow()

        when (resolution) {
            ConflictResolution.USE_LOCAL -> resolveWithLocal(conflict, provider, source, accessToken)
            ConflictResolution.USE_REMOTE -> resolveWithRemote(conflict, provider, resolution)
        }
    }

    private suspend fun resolveWithLocal(
        conflict: SyncConflict,
        provider: Provider,
        source: RemoteLibraryDataSource,
        accessToken: String,
    ) {
        val localEntry = libraryDao.getByAnimeId(conflict.animeId)?.toDomain()
        if (localEntry != null) {
            val anime = animeDao.getById(conflict.animeId)?.toDomain()
                ?: throw ProviderException(AppError.NotFound(detail = "Anime ${conflict.animeId} missing"))
            val remoteAnimeId = conflict.remoteAnimeId ?: anime.remoteId(provider)
                ?: throw ProviderException(AppError.Validation("remoteAnimeId", "Missing remote ID for $provider"))
            val pushedState = TrackSnapshots.from(localEntry)
            val pushed = source.pushEntry(
                accessToken = accessToken,
                remoteAnimeId = remoteAnimeId,
                remoteEntryId = conflict.remoteEntryId,
                update = RemoteListUpdate(
                    status = pushedState.status,
                    progress = pushedState.progress,
                    rating = pushedState.rating,
                    startDate = pushedState.startDate,
                    finishDate = pushedState.finishDate,
                    notes = pushedState.notes,
                    isFavourite = pushedState.isFavourite,
                ),
            )
            coordinator.withLock {
                database.withTransaction {
                    val currentConflict = syncConflictDao.getById(conflict.id) ?: return@withTransaction
                    if (currentConflict.resolvedAt != null) return@withTransaction
                    val now = System.currentTimeMillis()
                    val current = libraryDao.getByAnimeId(conflict.animeId)?.toDomain()
                    upsertBaseline(
                        provider = provider,
                        animeId = conflict.animeId,
                        remoteEntryId = pushed.remoteEntryId ?: conflict.remoteEntryId,
                        snapshot = TrackSnapshots.from(pushed),
                        syncedAt = now,
                    )
                    if (current == null) {
                        // Local entry was removed while the push was in flight: queue the deletion.
                        val tomb = syncStateDao.getTombstone(conflict.animeId)
                        when {
                            tomb == null -> syncStateDao.upsertTombstone(
                                LibraryTombstoneEntity(
                                    animeId = conflict.animeId,
                                    dirtyProviders = setOf(provider),
                                    deletedAt = now,
                                ),
                            )
                            provider !in tomb.dirtyProviders -> syncStateDao.upsertTombstone(
                                tomb.copy(dirtyProviders = tomb.dirtyProviders + provider),
                            )
                        }
                    } else if (current.matchesSnapshot(pushedState, localEntry.updatedAt)) {
                        libraryDao.upsert(
                            current.copy(dirtyProviders = current.dirtyProviders - provider).toEntity(),
                        )
                    }
                    syncConflictDao.markResolved(conflict.id, now, ConflictResolution.USE_LOCAL)
                }
            }
        } else {
            val remoteAnimeId = conflict.remoteAnimeId
            if (remoteAnimeId != null) {
                source.deleteEntry(accessToken, remoteAnimeId, conflict.remoteEntryId)
            }
            coordinator.withLock {
                database.withTransaction {
                    val currentConflict = syncConflictDao.getById(conflict.id) ?: return@withTransaction
                    if (currentConflict.resolvedAt != null) return@withTransaction
                    val now = System.currentTimeMillis()
                    syncStateDao.deleteBaseline(provider, conflict.animeId)
                    acknowledgeTombstoneProvider(conflict.animeId, provider)
                    syncConflictDao.markResolved(conflict.id, now, ConflictResolution.USE_LOCAL)
                }
            }
        }
    }

    private suspend fun resolveWithRemote(
        conflict: SyncConflict,
        provider: Provider,
        resolution: ConflictResolution,
    ) {
        coordinator.withLock {
            database.withTransaction {
                val currentConflict = syncConflictDao.getById(conflict.id) ?: return@withTransaction
                if (currentConflict.resolvedAt != null) return@withTransaction
                val existing = libraryDao.getByAnimeId(conflict.animeId)?.toDomain()
                if (localChangedSinceConflict(conflict, existing)) {
                    throw ProviderException(
                        AppError.Conflict(
                            provider = provider,
                            detail = "Local entry changed after this conflict was detected. Sync again and resolve the updated conflict.",
                        ),
                    )
                }
                val remoteState = conflict.remoteSnapshot
                val now = System.currentTimeMillis()
                if (remoteState != null && conflict.remoteExists) {
                    val anime = animeDao.getById(conflict.animeId)?.toDomain()
                    val updated = LibraryEntry(
                        id = existing?.id ?: 0L,
                        animeId = conflict.animeId,
                        status = remoteState.status,
                        currentEpisode = remoteState.progress,
                        totalEpisodes = anime?.episodeCount ?: existing?.totalEpisodes,
                        personalRating = remoteState.rating,
                        isFavourite = remoteState.isFavourite,
                        startDate = remoteState.startDate,
                        finishDate = remoteState.finishDate,
                        notes = remoteState.notes,
                        createdAt = existing?.createdAt ?: now,
                        updatedAt = now,
                        dirtyProviders = (existing?.dirtyProviders.orEmpty() - provider),
                        lastModifiedProvider = provider,
                    )
                    libraryDao.upsert(updated.toEntity())
                    syncFavouriteTable(conflict.animeId, updated.isFavourite, now)
                    syncStateDao.deleteTombstone(conflict.animeId)
                    upsertBaseline(provider, conflict.animeId, conflict.remoteEntryId, remoteState, now)
                } else {
                    libraryDao.deleteByAnimeId(conflict.animeId)
                    favouriteDao.delete(conflict.animeId)
                    episodeProgressDao.deleteForAnime(conflict.animeId)
                    syncStateDao.deleteTombstone(conflict.animeId)
                    syncStateDao.deleteBaseline(provider, conflict.animeId)
                }
                syncConflictDao.markResolved(conflict.id, now, resolution)
            }
        }
    }

    /** True when the local row no longer matches the snapshot stored with [conflict]. */
    private fun localChangedSinceConflict(conflict: SyncConflict, existing: LibraryEntry?): Boolean {
        if (!conflict.localExists) return existing != null
        if (existing == null) return true
        if (existing.updatedAt > conflict.detectedAt) return true
        val snapshot = conflict.localSnapshot ?: return false
        return TrackSnapshots.normalize(conflict.provider, TrackSnapshots.from(existing)) != snapshot
    }

    /** Removes [provider] from the *current* tombstone for [animeId], deleting it when none remain. */
    private suspend fun acknowledgeTombstoneProvider(animeId: Long, provider: Provider) {
        val tomb = syncStateDao.getTombstone(animeId) ?: return
        val remaining = tomb.dirtyProviders - provider
        if (remaining.isEmpty()) {
            syncStateDao.deleteTombstone(animeId)
        } else {
            syncStateDao.upsertTombstone(tomb.copy(dirtyProviders = remaining))
        }
    }

    private suspend fun syncSingleProvider(
        provider: Provider,
        connected: Set<Provider>,
        trigger: SyncTrigger,
    ): SyncSummary {
        val startedAt = System.currentTimeMillis()
        var imported = 0
        var pulled = 0
        var pushed = 0
        var deleted = 0
        var conflicts = 0
        var skipped = 0
        var failed = 0
        val createdConflicts = mutableListOf<SyncConflict>()

        return try {
            val source = remoteSources[provider]
                ?: throw ProviderException(AppError.Configuration(provider, "Missing remote source"))
            val accessToken = authRepository.getAccessToken(provider).getOrThrow()
            val account = authRepository.getAccount(provider)
                ?: throw ProviderException(AppError.Unauthorized(provider))
            val prefs = preferencesRepository.get()

            val remoteTracks = source.fetchUserLibrary(accessToken, account.remoteUserId)
            // One lookup for all local anime instead of one query per library entry / tombstone.
            val animeById = animeDao.getAll().associateBy { it.id }
            val localEntries = libraryDao.getAll().mapNotNull { entry ->
                val anime = animeById[entry.animeId]?.toDomain() ?: return@mapNotNull null
                LocalSyncState(anime = anime, entry = entry.toDomain())
            }
            val tombstones = syncStateDao.getTombstones().mapNotNull { tomb ->
                val anime = animeById[tomb.animeId]?.toDomain() ?: return@mapNotNull null
                TombstoneSyncState(anime = anime, tombstone = tomb.toDomain())
            }
            val baselines = syncStateDao.getBaselines(provider).map { it.toDomain() }

            val actions = planner.plan(
                SyncInput(
                    provider = provider,
                    connectedProviders = connected,
                    local = localEntries,
                    tombstones = tombstones,
                    remote = remoteTracks,
                    baselines = baselines,
                    policy = prefs.conflictPolicy,
                    providerPriority = prefs.providerPriority,
                    now = startedAt,
                ),
            )

            for (action in actions) {
                runSuspendCatching {
                    when (action) {
                        is SyncAction.ImportRemote -> {
                            // Cache metadata first so no cache mutex/transaction is held with the coordinator.
                            val cachedAnime = animeRepository.cacheAnime(action.anime)
                            var didImport = false
                            coordinator.withLock {
                                database.withTransaction {
                                    // A concurrent local add must win over a stale plan that didn't see it.
                                    if (libraryDao.getByAnimeId(cachedAnime.id) == null) {
                                        val entry = LibraryEntry(
                                            animeId = cachedAnime.id,
                                            status = action.remote.status,
                                            currentEpisode = action.remote.progress,
                                            totalEpisodes = cachedAnime.episodeCount,
                                            personalRating = action.remote.rating,
                                            isFavourite = action.remote.isFavourite,
                                            startDate = action.remote.startDate,
                                            finishDate = action.remote.finishDate,
                                            notes = action.remote.notes,
                                            createdAt = startedAt,
                                            updatedAt = action.remote.updatedAt ?: startedAt,
                                            dirtyProviders = emptySet(),
                                            lastModifiedProvider = provider,
                                        )
                                        libraryDao.upsert(entry.toEntity())
                                        syncFavouriteTable(cachedAnime.id, entry.isFavourite, startedAt)
                                        if (action.clearTombstone) {
                                            syncStateDao.deleteTombstone(cachedAnime.id)
                                        }
                                        syncStateDao.upsertBaseline(action.baseline.copy(animeId = cachedAnime.id).toEntity())
                                        didImport = true
                                    }
                                }
                            }
                            if (didImport) imported++ else skipped++
                        }

                        is SyncAction.PullRemote -> {
                            val anime = action.remote.anime?.let {
                                animeRepository.cacheAnime(it.withLocalId(action.animeId))
                            }
                            var applied = false
                            coordinator.withLock {
                                database.withTransaction {
                                    val existing = libraryDao.getByAnimeId(action.animeId)?.toDomain()
                                    if (existing != null &&
                                        existing.matchesSnapshot(action.expectedState, action.expectedUpdatedAt)
                                    ) {
                                        val updated = existing.copy(
                                            status = action.remote.status,
                                            currentEpisode = action.remote.progress,
                                            totalEpisodes = anime?.episodeCount ?: existing.totalEpisodes,
                                            personalRating = action.remote.rating,
                                            isFavourite = action.remote.isFavourite,
                                            startDate = action.remote.startDate ?: existing.startDate,
                                            finishDate = action.remote.finishDate ?: existing.finishDate,
                                            notes = action.remote.notes,
                                            updatedAt = action.remote.updatedAt ?: startedAt,
                                            dirtyProviders = existing.dirtyProviders - provider,
                                            lastModifiedProvider = provider,
                                        )
                                        libraryDao.upsert(updated.toEntity())
                                        syncFavouriteTable(action.animeId, updated.isFavourite, startedAt)
                                        syncStateDao.upsertBaseline(action.baseline.toEntity())
                                        applied = true
                                    }
                                }
                            }
                            if (applied) pulled++ else skipped++
                        }

                        is SyncAction.PushLocal -> {
                            val remoteAnimeId = action.remoteAnimeId
                                ?: throw ProviderException(AppError.Validation("remoteAnimeId", "Missing remote ID"))
                            // Snapshot the newest local row under the coordinator, then push outside the lock.
                            val snapshot = coordinator.withLock {
                                database.withTransaction {
                                    val current = libraryDao.getByAnimeId(action.animeId)?.toDomain()
                                    current?.let {
                                        PushSnapshot(
                                            state = TrackSnapshots.normalize(provider, TrackSnapshots.from(it)),
                                            rawState = TrackSnapshots.from(it),
                                            updatedAt = it.updatedAt,
                                        )
                                    }
                                }
                            }
                            if (snapshot == null) {
                                // Deleted between planning and execution; do not resurrect the remote row.
                                skipped++
                            } else {
                                val pushedTrack = source.pushEntry(
                                    accessToken = accessToken,
                                    remoteAnimeId = remoteAnimeId,
                                    remoteEntryId = action.remoteEntryId,
                                    update = RemoteListUpdate(
                                        status = snapshot.state.status,
                                        progress = snapshot.state.progress,
                                        rating = snapshot.state.rating,
                                        startDate = snapshot.state.startDate,
                                        finishDate = snapshot.state.finishDate,
                                        notes = snapshot.state.notes,
                                        isFavourite = snapshot.state.isFavourite,
                                    ),
                                )
                                coordinator.withLock {
                                    database.withTransaction {
                                        val current = libraryDao.getByAnimeId(action.animeId)?.toDomain()
                                        upsertBaseline(
                                            provider = provider,
                                            animeId = action.animeId,
                                            remoteEntryId = pushedTrack.remoteEntryId ?: action.remoteEntryId,
                                            snapshot = TrackSnapshots.from(pushedTrack),
                                            syncedAt = startedAt,
                                        )
                                        if (current == null) {
                                            // Removed while the push was in flight: queue remote deletion.
                                            val tomb = syncStateDao.getTombstone(action.animeId)
                                            when {
                                                tomb == null -> syncStateDao.upsertTombstone(
                                                    LibraryTombstoneEntity(
                                                        animeId = action.animeId,
                                                        dirtyProviders = setOf(provider),
                                                        deletedAt = System.currentTimeMillis(),
                                                    ),
                                                )
                                                provider !in tomb.dirtyProviders -> syncStateDao.upsertTombstone(
                                                    tomb.copy(dirtyProviders = tomb.dirtyProviders + provider),
                                                )
                                            }
                                        } else if (
                                            current.updatedAt == snapshot.updatedAt &&
                                            TrackSnapshots.from(current) == snapshot.rawState
                                        ) {
                                            libraryDao.upsert(
                                                current.copy(dirtyProviders = current.dirtyProviders - provider).toEntity(),
                                            )
                                        }
                                        // Otherwise a newer local edit arrived during the push; leave it dirty.
                                    }
                                }
                                pushed++
                            }
                        }

                        is SyncAction.PushDeletion -> {
                            val remoteAnimeId = action.remoteAnimeId
                                ?: throw ProviderException(AppError.Validation("remoteAnimeId", "Missing remote ID"))
                            source.deleteEntry(accessToken, remoteAnimeId, action.remoteEntryId)
                            coordinator.withLock {
                                database.withTransaction {
                                    syncStateDao.deleteBaseline(provider, action.animeId)
                                    acknowledgeTombstoneProvider(action.animeId, provider)
                                }
                            }
                            deleted++
                        }

                        is SyncAction.DeleteLocal -> {
                            var removed = false
                            coordinator.withLock {
                                database.withTransaction {
                                    val existing = libraryDao.getByAnimeId(action.animeId)?.toDomain()
                                    if (existing != null &&
                                        existing.matchesSnapshot(action.expectedState, action.expectedUpdatedAt)
                                    ) {
                                        libraryDao.deleteByAnimeId(action.animeId)
                                        favouriteDao.delete(action.animeId)
                                        episodeProgressDao.deleteForAnime(action.animeId)
                                        syncStateDao.deleteBaseline(provider, action.animeId)
                                        removed = true
                                    }
                                }
                            }
                            if (removed) deleted++ else skipped++
                        }

                        is SyncAction.ClearDirty -> {
                            coordinator.withLock {
                                database.withTransaction {
                                    val entry = libraryDao.getByAnimeId(action.animeId)?.toDomain()
                                    if (entry != null &&
                                        entry.matchesSnapshot(action.expectedState, action.expectedUpdatedAt)
                                    ) {
                                        libraryDao.upsert(
                                            entry.copy(dirtyProviders = entry.dirtyProviders - provider).toEntity(),
                                        )
                                        syncStateDao.upsertBaseline(action.baseline.toEntity())
                                    }
                                }
                            }
                            skipped++
                        }

                        is SyncAction.FinishDeletion -> {
                            coordinator.withLock {
                                database.withTransaction {
                                    syncStateDao.deleteBaseline(provider, action.animeId)
                                    acknowledgeTombstoneProvider(action.animeId, provider)
                                }
                            }
                            skipped++
                        }

                        is SyncAction.NoOp -> {
                            action.baseline?.let { baseline ->
                                coordinator.withLock {
                                    database.withTransaction {
                                        syncStateDao.upsertBaseline(baseline.toEntity())
                                    }
                                }
                            }
                            skipped++
                        }

                        is SyncAction.Conflict -> {
                            var created: SyncConflict? = null
                            coordinator.withLock {
                                database.withTransaction {
                                    val existingId = syncConflictDao.findUnresolved(provider, action.animeId)?.id ?: 0L
                                    val entity = SyncConflictEntity(
                                        id = existingId,
                                        provider = provider,
                                        animeId = action.animeId,
                                        animeTitle = action.animeTitle,
                                        remoteAnimeId = action.remoteAnimeId,
                                        remoteEntryId = action.remoteEntryId,
                                        reason = action.reason,
                                        localExists = action.localExists,
                                        remoteExists = action.remoteExists,
                                        localPayload = action.localState?.toPayloadJson(),
                                        remotePayload = action.remoteState?.toPayloadJson(),
                                        conflictingFields = action.conflictingFields,
                                        detectedAt = startedAt,
                                    )
                                    val id = syncConflictDao.upsert(entity)
                                    val finalId = if (existingId != 0L) existingId else id
                                    created = entity.copy(id = finalId).toDomain()
                                }
                            }
                            created?.let { createdConflicts += it }
                            conflicts++
                        }
                    }
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    failed++
                }
            }

            val status = when {
                failed > 0 && (imported + pulled + pushed + deleted) == 0 -> SyncRunStatus.FAILED
                failed > 0 || conflicts > 0 -> SyncRunStatus.PARTIAL
                else -> SyncRunStatus.SUCCESS
            }
            val record = SyncRecord(
                provider = provider,
                trigger = trigger,
                status = status,
                startedAt = startedAt,
                finishedAt = System.currentTimeMillis(),
                importedCount = imported,
                pulledCount = pulled,
                pushedCount = pushed,
                deletedCount = deleted,
                conflictCount = conflicts,
                skippedCount = skipped,
                failedCount = failed,
                message = "Imported $imported • Pulled $pulled • Pushed $pushed • Deleted $deleted • Conflicts $conflicts",
            )
            val id = syncHistoryDao.insert(record.toEntity())
            SyncSummary(provider = provider, record = record.copy(id = id), conflicts = createdConflicts)
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            val message = (t as? ProviderException)?.error?.userMessage() ?: t.message ?: "Sync failed"
            val record = SyncRecord(
                provider = provider,
                trigger = trigger,
                status = SyncRunStatus.FAILED,
                startedAt = startedAt,
                finishedAt = System.currentTimeMillis(),
                failedCount = 1,
                message = message,
            )
            val id = syncHistoryDao.insert(record.toEntity())
            SyncSummary(provider = provider, record = record.copy(id = id))
        }
    }

    private suspend fun syncFavouriteTable(animeId: Long, isFavourite: Boolean, now: Long) {
        if (isFavourite) {
            favouriteDao.upsert(FavouriteEntity(animeId = animeId, createdAt = now))
        } else {
            favouriteDao.delete(animeId)
        }
    }

    private suspend fun upsertBaseline(
        provider: Provider,
        animeId: Long,
        remoteEntryId: String?,
        snapshot: TrackState,
        syncedAt: Long,
    ) {
        val normalized = TrackSnapshots.normalize(provider, snapshot)
        syncStateDao.upsertBaseline(
            SyncBaseline(
                provider = provider,
                animeId = animeId,
                remoteEntryId = remoteEntryId,
                fingerprint = TrackSnapshots.fingerprint(normalized),
                syncedAt = syncedAt,
            ).toEntity(),
        )
    }
}
