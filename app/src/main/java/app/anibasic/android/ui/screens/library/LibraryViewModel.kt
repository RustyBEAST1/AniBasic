package app.anibasic.android.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anibasic.android.domain.repository.LibraryCounts
import app.anibasic.android.domain.repository.Phase3Repository
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.LibrarySort
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.repository.applyQuery
import app.anibasic.android.domain.repository.counts
import app.anibasic.android.domain.usecase.ObserveLibraryUseCase
import app.anibasic.android.domain.usecase.UpdateEpisodeProgressUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LibraryUiState(
    val query: LibraryQuery = LibraryQuery(),
    val isGridView: Boolean = false,
    val items: List<LibraryItem> = emptyList(),
    val counts: LibraryCounts? = null,
    /** Sum of logged episodes across the whole library (unfiltered). */
    val episodesWatched: Int = 0,
    /** Names of the user's real custom collections, in repository order. */
    val collectionNames: List<String> = emptyList(),
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val observeLibrary: ObserveLibraryUseCase,
    private val updateEpisodeProgress: UpdateEpisodeProgressUseCase,
    private val phase3Repository: Phase3Repository,
) : ViewModel() {

    private val queryFlow = MutableStateFlow(LibraryQuery())
    private val gridViewFlow = MutableStateFlow(false)

    // One database observer feeds both the filtered list and the counts, filtered in memory.
    private val allItemsFlow = observeLibrary(LibraryQuery())

    val uiState: StateFlow<LibraryUiState> = combine(
        queryFlow,
        gridViewFlow,
        allItemsFlow,
        phase3Repository.observeCollections(),
    ) { query, isGrid, all, collections ->
        LibraryUiState(
            query = query,
            isGridView = isGrid,
            items = all.applyQuery(query),
            counts = all.counts(),
            episodesWatched = all.sumOf { it.entry.currentEpisode },
            collectionNames = collections.map { it.name },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryUiState(),
    )

    fun selectStatus(status: TrackingStatus?) {
        queryFlow.value = queryFlow.value.copy(status = status)
    }

    fun updateSearch(search: String) {
        queryFlow.value = queryFlow.value.copy(search = search)
    }

    fun toggleFavouritesOnly() {
        queryFlow.value = queryFlow.value.copy(favouritesOnly = !queryFlow.value.favouritesOnly)
    }

    fun selectSort(sort: LibrarySort) {
        queryFlow.value = queryFlow.value.copy(sort = sort)
    }

    fun toggleViewMode() {
        gridViewFlow.value = !gridViewFlow.value
    }

    fun clearFilters() {
        queryFlow.value = queryFlow.value.copy(
            status = null,
            search = "",
            favouritesOnly = false,
        )
    }

    fun incrementEpisode(animeId: Long) {
        viewModelScope.launch {
            updateEpisodeProgress.increment(animeId)
        }
    }
}
