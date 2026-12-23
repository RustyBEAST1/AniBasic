package app.anibasic.android.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anibasic.android.core.AppResult
import app.anibasic.android.core.userMessage
import app.anibasic.android.domain.model.ActivityItem
import app.anibasic.android.domain.model.ConnectedAccount
import app.anibasic.android.domain.model.ConflictResolution
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.ProfileCustomization
import app.anibasic.android.domain.model.ProfileStats
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.SyncConflict
import app.anibasic.android.domain.model.SyncRecord
import app.anibasic.android.domain.model.SyncTrigger
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.phase3.ProfileStatsCalculator
import app.anibasic.android.domain.repository.AuthRepository
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.repository.Phase3Repository
import app.anibasic.android.domain.repository.SyncRepository
import app.anibasic.android.domain.usecase.ObserveLibraryUseCase
import app.anibasic.android.domain.usecase.ResolveSyncConflictUseCase
import app.anibasic.android.domain.usecase.SyncProviderUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val isLoading: Boolean = true,
    val accounts: List<ConnectedAccount> = emptyList(),
    val favourites: List<LibraryItem> = emptyList(),
    val totalAnime: Int = 0,
    val completedAnime: Int = 0,
    val episodesWatched: Int = 0,
    val conflicts: List<SyncConflict> = emptyList(),
    val syncHistory: List<SyncRecord> = emptyList(),
    val isSyncing: Boolean = false,
    val syncMessage: String? = null,
    val profile: ProfileCustomization = ProfileCustomization(),
    val stats: ProfileStats = ProfileStats(),
    val collectionsCount: Int = 0,
)

private data class ProfileExtras(
    val isSyncing: Boolean,
    val message: String?,
    val profile: ProfileCustomization,
    val collectionsCount: Int,
    val activity: List<ActivityItem>,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    authRepository: AuthRepository,
    observeLibrary: ObserveLibraryUseCase,
    syncRepository: SyncRepository,
    private val syncProvider: SyncProviderUseCase,
    private val resolveSyncConflict: ResolveSyncConflictUseCase,
    phase3Repository: Phase3Repository,
    libraryRepository: LibraryRepository,
) : ViewModel() {

    private val syncingState = MutableStateFlow(false)
    private val messageState = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ProfileUiState> = combine(
        authRepository.observeAccounts(),
        observeLibrary(LibraryQuery()),
        syncRepository.observeConflicts(unresolvedOnly = true),
        syncRepository.observeHistory(provider = null),
        combine(
            syncingState,
            messageState,
            phase3Repository.observeProfile(),
            phase3Repository.observeCollections(),
            libraryRepository.observeRecentActivity(200),
        ) { syncing, msg, profile, collections, activity ->
            ProfileExtras(
                isSyncing = syncing,
                message = msg,
                profile = profile,
                collectionsCount = collections.size,
                activity = activity,
            )
        },
    ) { accounts, items, conflicts, history, extras ->
        ProfileUiState(
            isLoading = false,
            accounts = accounts,
            favourites = items.filter { it.entry.isFavourite },
            totalAnime = items.size,
            completedAnime = items.count { it.entry.status == TrackingStatus.COMPLETED },
            episodesWatched = items.sumOf { it.entry.currentEpisode },
            conflicts = conflicts,
            syncHistory = history.take(10),
            isSyncing = extras.isSyncing,
            syncMessage = extras.message,
            profile = extras.profile,
            stats = ProfileStatsCalculator.compute(items, extras.activity),
            collectionsCount = extras.collectionsCount,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState(),
    )

    fun syncAll() {
        syncSingle(provider = null)
    }

    fun syncProviderAccount(provider: Provider) {
        syncSingle(provider = provider)
    }

    private fun syncSingle(provider: Provider?) {
        viewModelScope.launch {
            syncingState.value = true
            messageState.value = null
            when (val res = syncProvider(provider = provider, trigger = SyncTrigger.MANUAL)) {
                is AppResult.Success -> {
                    val count = res.data.results.size
                    messageState.value = if (count == 0) {
                        "No connected accounts to sync."
                    } else {
                        res.data.results.joinToString("\n") { "${it.provider.displayName}: ${it.record.message}" }
                    }
                }

                is AppResult.Failure -> {
                    messageState.value = res.error.userMessage()
                }
            }
            syncingState.value = false
        }
    }

    fun resolveConflict(conflictId: Long, resolution: ConflictResolution) {
        viewModelScope.launch {
            resolveSyncConflict(conflictId, resolution)
        }
    }
}
