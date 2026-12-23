package app.anibasic.android.domain.repository

import app.anibasic.android.core.AppResult
import app.anibasic.android.domain.model.ConflictResolution
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.SyncConflict
import app.anibasic.android.domain.model.SyncOutcome
import app.anibasic.android.domain.model.SyncRecord
import app.anibasic.android.domain.model.SyncTrigger
import kotlinx.coroutines.flow.Flow

interface SyncRepository {
    fun observeHistory(provider: Provider?): Flow<List<SyncRecord>>
    fun observeConflicts(unresolvedOnly: Boolean): Flow<List<SyncConflict>>
    suspend fun getUnresolvedConflict(conflictId: Long): SyncConflict?

    /**
     * Imports and synchronizes the connected provider, or every connected provider in preference
     * order when [provider] is null. Manual sync is never destructive without the configured policy.
     */
    suspend fun sync(provider: Provider? = null, trigger: SyncTrigger = SyncTrigger.MANUAL): AppResult<SyncOutcome>
    suspend fun resolveConflict(conflictId: Long, resolution: ConflictResolution): AppResult<Unit>
}

interface ArtworkRepository {
    suspend fun resolve(animeId: Long, forceRefresh: Boolean = false): AppResult<app.anibasic.android.domain.artwork.ResolvedArtwork>
    fun observeArtwork(animeId: Long): Flow<app.anibasic.android.domain.artwork.ResolvedArtwork?>
    suspend fun invalidate(animeId: Long)
}

interface PreferencesRepository {
    val preferences: Flow<app.anibasic.android.domain.model.UserPreferences>
    suspend fun get(): app.anibasic.android.domain.model.UserPreferences
    suspend fun update(transform: (app.anibasic.android.domain.model.UserPreferences) -> app.anibasic.android.domain.model.UserPreferences): AppResult<app.anibasic.android.domain.model.UserPreferences>
}