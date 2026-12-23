package app.anibasic.android.ui.screens.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anibasic.android.core.AppResult
import app.anibasic.android.core.userMessage
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.repository.AnimeRepository
import app.anibasic.android.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class BrowseCategory(val label: String) {
    TRENDING("Trending"),
    POPULAR("Popular"),
    SEASONAL("This Season"),
}

enum class BrowseSort(val label: String) {
    DEFAULT("Feed order"),
    RATING_DESC("Highest rated"),
    TITLE_ASC("Title A-Z"),
    YEAR_DESC("Newest"),
}

data class BrowseUiState(
    val provider: Provider = Provider.ANILIST,
    val category: BrowseCategory = BrowseCategory.TRENDING,
    val selectedGenre: String? = null,
    val sort: BrowseSort = BrowseSort.DEFAULT,
    val genres: List<String> = emptyList(),
    val items: List<Anime> = emptyList(),
    val page: Int = 1,
    val hasNextPage: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
) {
    val visibleItems: List<Anime>
        get() {
            val filtered = if (selectedGenre == null) {
                items
            } else {
                items.filter { anime -> anime.genres.any { it.equals(selectedGenre, ignoreCase = true) } }
            }
            return when (sort) {
                BrowseSort.DEFAULT -> filtered
                BrowseSort.RATING_DESC -> filtered.sortedByDescending { it.averageRating ?: 0.0 }
                BrowseSort.TITLE_ASC -> filtered.sortedBy { it.preferredTitle.lowercase() }
                BrowseSort.YEAR_DESC -> filtered.sortedByDescending { it.releaseYear ?: 0 }
            }
        }
}

@HiltViewModel
class BrowseViewModel @Inject constructor(
    private val animeRepository: AnimeRepository,
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BrowseUiState())
    val uiState: StateFlow<BrowseUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var genresJob: Job? = null
    private var activeRequestKey: String? = null

    init {
        viewModelScope.launch {
            val provider = preferencesRepository.get().defaultCatalogProvider
            _uiState.value = _uiState.value.copy(provider = provider)
            loadGenres(provider)
            loadPage(reset = true)
        }
    }

    fun applyInitialCategory(category: BrowseCategory) {
        if (category == _uiState.value.category) return
        _uiState.value = _uiState.value.copy(category = category)
        loadPage(reset = true)
    }

    fun selectProvider(provider: Provider) {
        if (provider == _uiState.value.provider) return
        _uiState.value = _uiState.value.copy(provider = provider, selectedGenre = null)
        loadGenres(provider)
        loadPage(reset = true)
    }

    fun selectCategory(category: BrowseCategory) {
        if (category == _uiState.value.category) return
        _uiState.value = _uiState.value.copy(category = category)
        loadPage(reset = true)
    }

    fun selectGenre(genre: String?) {
        val next = if (_uiState.value.selectedGenre == genre) null else genre
        _uiState.value = _uiState.value.copy(selectedGenre = next)
    }

    fun selectSort(sort: BrowseSort) {
        _uiState.value = _uiState.value.copy(sort = sort)
    }

    fun loadNextPage() {
        val current = _uiState.value
        if (current.isLoading || current.isLoadingMore || !current.hasNextPage) return
        loadPage(reset = false)
    }

    fun retry() = loadPage(reset = true)

    private fun loadGenres(provider: Provider) {
        genresJob?.cancel()
        _uiState.value = _uiState.value.copy(genres = emptyList())
        genresJob = viewModelScope.launch {
            val res = animeRepository.genres(provider)
            if (!isActive || _uiState.value.provider != provider) return@launch
            if (res is AppResult.Success) {
                _uiState.value = _uiState.value.copy(genres = res.data)
            }
        }
    }

    private fun loadPage(reset: Boolean) {
        val current = _uiState.value
        val targetPage = if (reset) 1 else current.page + 1
        val requestKey = "${current.provider}:${current.category}:$targetPage"
        if (!reset && requestKey == activeRequestKey) return
        if (reset) {
            loadJob?.cancel()
        }
        activeRequestKey = requestKey

        loadJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = reset,
                isLoadingMore = !reset,
                errorMessage = if (reset) null else _uiState.value.errorMessage,
            )

            val now = LocalDate.now()
            val result = when (current.category) {
                BrowseCategory.TRENDING -> animeRepository.trending(current.provider, page = targetPage)
                BrowseCategory.POPULAR -> animeRepository.popular(current.provider, page = targetPage)
                BrowseCategory.SEASONAL -> animeRepository.seasonal(
                    provider = current.provider,
                    year = now.year,
                    season = AnimeSeason.fromMonth(now.monthValue),
                    page = targetPage,
                )
            }

            if (!isActive || activeRequestKey != requestKey) return@launch
            when (result) {
                is AppResult.Success -> {
                    val combined = if (reset) {
                        result.data.items
                    } else {
                        (current.items + result.data.items).distinctBy { it.id }
                    }
                    _uiState.value = _uiState.value.copy(
                        items = combined,
                        page = targetPage,
                        hasNextPage = result.data.hasNextPage,
                        isLoading = false,
                        isLoadingMore = false,
                        errorMessage = null,
                    )
                }

                is AppResult.Failure -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        errorMessage = result.error.userMessage(),
                    )
                }
            }
            if (activeRequestKey == requestKey) {
                activeRequestKey = null
            }
        }
    }
}
