package app.anibasic.android.domain.sync

import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.ConflictPolicy
import app.anibasic.android.domain.model.LibraryEntry
import app.anibasic.android.domain.model.LibraryTombstone
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.RemoteTrack
import app.anibasic.android.domain.model.SyncBaseline
import app.anibasic.android.domain.model.SyncConflictReason
import app.anibasic.android.domain.model.TrackState

data class LocalSyncState(
    val anime: Anime,
    val entry: LibraryEntry,
)

data class TombstoneSyncState(
    val anime: Anime,
    val tombstone: LibraryTombstone,
)

data class SyncInput(
    val provider: Provider,
    val connectedProviders: Set<Provider>,
    val local: List<LocalSyncState>,
    val tombstones: List<TombstoneSyncState>,
    val remote: List<RemoteTrack>,
    val baselines: List<SyncBaseline>,
    val policy: ConflictPolicy,
    val providerPriority: List<Provider>,
    val now: Long,
    val remoteUpdatedAtById: Map<String, Long?> = emptyMap(),
)

sealed interface SyncAction {
    val provider: Provider
    val animeId: Long

    data class ImportRemote(
        override val provider: Provider,
        val anime: Anime,
        val remote: RemoteTrack,
        val baseline: SyncBaseline,
        val clearTombstone: Boolean = false,
    ) : SyncAction {
        override val animeId: Long get() = anime.id
    }

    data class PullRemote(
        override val provider: Provider,
        override val animeId: Long,
        val remote: RemoteTrack,
        val baseline: SyncBaseline,
        /** Raw local track state observed when this action was planned. */
        val expectedState: TrackState,
        val expectedUpdatedAt: Long,
    ) : SyncAction

    data class PushLocal(
        override val provider: Provider,
        override val animeId: Long,
        val animeTitle: String,
        val remoteAnimeId: String?,
        val remoteEntryId: String?,
        val targetState: TrackState,
        val remoteExists: Boolean,
    ) : SyncAction

    data class PushDeletion(
        override val provider: Provider,
        override val animeId: Long,
        val remoteAnimeId: String?,
        val remoteEntryId: String?,
    ) : SyncAction

    data class DeleteLocal(
        override val provider: Provider,
        override val animeId: Long,
        val otherConnectedProviders: Set<Provider>,
        /** Raw local track state observed when this action was planned. */
        val expectedState: TrackState,
        val expectedUpdatedAt: Long,
    ) : SyncAction

    data class ClearDirty(
        override val provider: Provider,
        override val animeId: Long,
        val baseline: SyncBaseline,
        /** Raw local track state observed when this action was planned. */
        val expectedState: TrackState,
        val expectedUpdatedAt: Long,
    ) : SyncAction

    data class FinishDeletion(
        override val provider: Provider,
        override val animeId: Long,
        val remainingDirtyProviders: Set<Provider>,
    ) : SyncAction

    data class NoOp(
        override val provider: Provider,
        override val animeId: Long,
        val baseline: SyncBaseline?,
    ) : SyncAction

    data class Conflict(
        override val provider: Provider,
        override val animeId: Long,
        val animeTitle: String,
        val remoteAnimeId: String?,
        val remoteEntryId: String?,
        val reason: SyncConflictReason,
        val localExists: Boolean,
        val remoteExists: Boolean,
        val localState: TrackState?,
        val remoteState: TrackState?,
        val conflictingFields: List<String>,
    ) : SyncAction
}
