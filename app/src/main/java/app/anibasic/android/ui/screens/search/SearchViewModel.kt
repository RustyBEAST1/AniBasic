package app.anibasic.android.ui.screens.search

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anibasic.android.core.AppError
import app.anibasic.android.core.AppResult
import app.anibasic.android.core.userMessage
import app.anibasic.android.data.repository.PreferencesRepositoryImpl
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.SearchFilters
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.repository.AnimeRepository
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.usecase.SearchAnimeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUiState(
    val query: String = "",
    val provider: Provider = Provider.ANILIST,
    val filters: SearchFilters = SearchFilters.Default,
    val results: List<Anime> = emptyList(),
    val page: Int = 1,
    val hasNextPage: Boolean = false,
    val history: List<String> = emptyList(),
    /** Type-ahead suggestions built from recent searches and catalog genre names. */
    val suggestions: List<String> = emptyList(),
    /** Genre names offered while the query is empty (from the provider, or curated fallback). */
    val genreSuggestions: List<String> = emptyList(),
    /** Genre names loaded from the active provider, used to build the filter sheet. */
    val genres: List<String> = emptyList(),
    /** Real library tracking statuses keyed by provider id / local id / title. */
    val trackedStatus: Map<String, TrackingStatus> = emptyMap(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasSearched: Boolean = false,
    val errorMessage: String? = null,
) {
    val filterCount: Int get() = filters.activeCount
    val trimmedQuery: String get() = query.trim()

    /** Text searches need two characters; filters alone can drive a search with an empty query. */
    val canSearch: Boolean get() = trimmedQuery.length >= 2 || filters.isActive

    /** Tracking status for a search result, matched by provider id first and title as a fallback. */
    fun statusFor(anime: Anime): TrackingStatus? {
        anime.anilistId?.let { trackedStatus["anilist:$it"] }?.let { return it }
        anime.malId?.let { trackedStatus["mal:$it"] }?.let { return it }
        anime.kitsuId?.let { trackedStatus["kitsu:$it"] }?.let { return it }
        if (anime.id != 0L) trackedStatus["id:${anime.id}"]?.let { return it }
        anime.preferredTitle.lowercase().let { key -> trackedStatus["title:$key"]?.let { return it } }
        return trackedStatus["title:${anime.title.lowercase()}"]
    }
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchAnime: SearchAnimeUseCase,
    private val preferencesRepository: PreferencesRepositoryImpl,
    private val animeRepository: AnimeRepository,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState(genreSuggestions = CURATED_SUGGESTIONS))
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var debounceJob: Job? = null
    private var searchJob: Job? = null
    private var genresJob: Job? = null
    private var activeRequestKey: String? = null
    private var lastCompletedPageKey: String? = null

    init {
        preferencesRepository.observeSearchHistory()
            .onEach { history ->
                _uiState.value = _uiState.value.copy(history = history)
                recomputeSuggestions()
            }
            .launchIn(viewModelScope)

        viewModelScope.launch {
            val defaultProvider = preferencesRepository.get().defaultCatalogProvider
            if (defaultProvider != _uiState.value.provider) {
                _uiState.value = _uiState.value.copy(provider = defaultProvider)
            }
            loadGenres(defaultProvider)
        }

        libraryRepository.observeLibrary(LibraryQuery())
            .onEach { items ->
                _uiState.value = _uiState.value.copy(trackedStatus = buildTrackingIndex(items))
            }
            .launchIn(viewModelScope)
    }

    // ------------------------------------------------------------------ query input

    fun onQueryChange(newQuery: String) {
        _uiState.value = _uiState.value.copy(query = newQuery)
        recomputeSuggestions()
        debounceJob?.cancel()
        // Results for the previous text must not land while the new query is debouncing.
        cancelActiveSearch()
        val trimmed = newQuery.trim()
        val hasFilters = _uiState.value.filters.isActive

        if (trimmed.isEmpty() && !hasFilters) {
            cancelActiveSearch()
            _uiState.value = _uiState.value.copy(
                results = emptyList(),
                page = 1,
                hasNextPage = false,
                hasSearched = false,
                isLoading = false,
                isLoadingMore = false,
                errorMessage = null,
            )
            return
        }
        if (trimmed.length < 2 && !hasFilters) {
            // A single letter is too broad for every provider: wait for one more keystroke.
            cancelActiveSearch()
            _uiState.value = _uiState.value.copy(
                results = emptyList(),
                page = 1,
                hasNextPage = false,
                hasSearched = false,
                isLoading = false,
                isLoadingMore = false,
                errorMessage = null,
            )
            return
        }
        debounceJob = viewModelScope.launch {
            delay(DEBOUNCE_MS)
            launchSearch(trimmed, page = 1, filters = _uiState.value.filters, saveHistory = false)
        }
    }

    fun submitSearch() {
        val s = _uiState.value
        val trimmed = s.trimmedQuery
        if (!s.canSearch) return
        debounceJob?.cancel()
        launchSearch(trimmed, page = 1, filters = s.filters, saveHistory = trimmed.isNotEmpty())
    }

    fun loadNextPage() {
        val s = _uiState.value
        if (!s.canSearch || s.isLoading || s.isLoadingMore || !s.hasNextPage) return
        launchSearch(s.trimmedQuery, page = s.page + 1, filters = s.filters, saveHistory = false)
    }

    // ------------------------------------------------------------------ suggestions & history

    fun selectSuggestion(term: String) {
        _uiState.value = _uiState.value.copy(query = term)
        recomputeSuggestions()
        debounceJob?.cancel()
        launchSearch(term.trim(), page = 1, filters = _uiState.value.filters, saveHistory = true)
    }

    fun selectHistory(term: String) = selectSuggestion(term)

    /** Tapping a genre chip toggles that genre in the filter set and searches immediately. */
    fun selectGenreSuggestion(genre: String) {
        debounceJob?.cancel()
        val next = _uiState.value.filters.toggleGenre(genre).normalized()
        _uiState.value = _uiState.value.copy(filters = next)
        launchSearch(_uiState.value.trimmedQuery, page = 1, filters = next, saveHistory = false)
    }

    fun clearHistory() {
        viewModelScope.launch {
            preferencesRepository.clearSearchHistory()
        }
    }

    /** Removes a single recent search term, leaving the rest untouched. */
    fun removeHistory(term: String) {
        viewModelScope.launch {
            preferencesRepository.removeSearchQuery(term)
        }
    }

    /** Clears every genre/format filter and returns to an unfiltered catalog search. */
    fun clearGenreFilters() {
        val current = _uiState.value.filters
        if (current.genres.isEmpty() && current.format == null) return
        applyFilters(current.copy(genres = emptySet(), format = null))
    }

    // ------------------------------------------------------------------ filters & provider

    fun applyFilters(newFilters: SearchFilters) {
        debounceJob?.cancel()
        val normalized = newFilters.normalized()
        val s = _uiState.value
        _uiState.value = s.copy(filters = normalized)
        val trimmed = s.trimmedQuery
        val canRun = trimmed.length >= 2 || normalized.isActive
        if (canRun) {
            launchSearch(trimmed, page = 1, filters = normalized, saveHistory = false)
        } else {
            cancelActiveSearch()
            _uiState.value = _uiState.value.copy(
                results = emptyList(),
                page = 1,
                hasNextPage = false,
                hasSearched = false,
                isLoading = false,
                isLoadingMore = false,
                errorMessage = null,
            )
        }
    }

    fun clearFilters() {
        applyFilters(SearchFilters.Default)
    }

    fun toggleGenre(genre: String) {
        applyFilters(_uiState.value.filters.toggleGenre(genre))
    }

    fun selectProvider(provider: Provider) {
        if (provider == _uiState.value.provider) return
        debounceJob?.cancel()
        searchJob?.cancel()
        activeRequestKey = null
        lastCompletedPageKey = null
        _uiState.value = _uiState.value.copy(
            provider = provider,
            results = emptyList(),
            page = 1,
            hasNextPage = false,
            hasSearched = false,
            isLoading = false,
            isLoadingMore = false,
            errorMessage = null,
        )
        loadGenres(provider)
        val s = _uiState.value
        if (s.canSearch) {
            launchSearch(s.trimmedQuery, page = 1, filters = s.filters, saveHistory = false)
        }
    }

    // ------------------------------------------------------------------ internals

    private fun cancelActiveSearch() {
        searchJob?.cancel()
        searchJob = null
        activeRequestKey = null
        lastCompletedPageKey = null
    }

    private fun recomputeSuggestions() {
        val s = _uiState.value
        val q = s.trimmedQuery
        val list = if (q.isEmpty()) {
            emptyList()
        } else {
            val fromHistory = s.history.filter { it.contains(q, ignoreCase = true) && !it.equals(q, ignoreCase = true) }
            val fromCatalog = CURATED_SUGGESTIONS.filter { it.contains(q, ignoreCase = true) && !it.equals(q, ignoreCase = true) }
            (fromHistory + fromCatalog).distinctBy { it.lowercase() }.take(6)
        }
        _uiState.value = s.copy(suggestions = list)
    }

    private fun loadGenres(provider: Provider) {
        genresJob?.cancel()
        _uiState.value = _uiState.value.copy(genres = emptyList(), genreSuggestions = CURATED_SUGGESTIONS)
        genresJob = viewModelScope.launch {
            when (val result = animeRepository.genres(provider)) {
                is AppResult.Success -> {
                    if (!isActive || _uiState.value.provider != provider) return@launch
                    val names = result.data.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                    _uiState.value = _uiState.value.copy(
                        genres = names.sorted(),
                        genreSuggestions = if (names.isNotEmpty()) names.take(16) else CURATED_SUGGESTIONS,
                    )
                }

                is AppResult.Failure -> {
                    if (_uiState.value.provider == provider) {
                        _uiState.value = _uiState.value.copy(genres = emptyList(), genreSuggestions = CURATED_SUGGESTIONS)
                    }
                }
            }
        }
    }

    private fun launchSearch(query: String, page: Int, filters: SearchFilters, saveHistory: Boolean) {
        val provider = _uiState.value.provider
        val normalized = filters.normalized()
        val key = "$provider|$query|$page|${normalized.hashCode()}"
        if (page > 1 && (key == activeRequestKey || key == lastCompletedPageKey)) return
        if (page == 1) {
            searchJob?.cancel()
        }
        activeRequestKey = key

        searchJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = page == 1,
                isLoadingMore = page > 1,
                errorMessage = if (page == 1) null else _uiState.value.errorMessage,
                hasSearched = if (page == 1) false else _uiState.value.hasSearched,
                results = if (page == 1) emptyList() else _uiState.value.results,
                page = if (page == 1) 1 else _uiState.value.page,
                hasNextPage = if (page == 1) false else _uiState.value.hasNextPage,
            )
            if (saveHistory && query.isNotEmpty()) {
                preferencesRepository.addSearchQuery(query)
            }
            val result = searchAnime(query, provider, page, normalized)
            val state = _uiState.value
            val stillMatches = state.provider == provider &&
                state.trimmedQuery == query &&
                state.filters.normalized() == normalized
            if (!isActive || activeRequestKey != key || !stillMatches) return@launch
            when (result) {
                is AppResult.Success -> {
                    val incoming = result.data.items
                    val previous = _uiState.value.results
                    val merged = if (page == 1) {
                        incoming.distinctBy { it.dedupeKey() }
                    } else {
                        val seen = previous.mapTo(HashSet()) { it.dedupeKey() }
                        previous + incoming.filter { seen.add(it.dedupeKey()) }
                    }
                    lastCompletedPageKey = key
                    _uiState.value = _uiState.value.copy(
                        results = merged,
                        page = page,
                        hasNextPage = result.data.hasNextPage,
                        isLoading = false,
                        isLoadingMore = false,
                        hasSearched = true,
                        errorMessage = null,
                    )
                }

                is AppResult.Failure -> {
                    Log.w(TAG, "Search failed for provider=$provider query='$query' page=$page: ${result.error.userMessage()}")
                    val friendly = friendlyError(provider, result.error)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        hasSearched = true,
                        errorMessage = friendly,
                    )
                }
            }
            activeRequestKey = null
        }
    }

    private fun friendlyError(provider: Provider, error: AppError): String = when (error) {
        is AppError.Configuration ->
            "${provider.displayName} search is currently unavailable on this build. Try AniList or Kitsu."
        is AppError.Unauthorized ->
            "${provider.displayName} session expired. Please reconnect in Settings."
        else -> error.userMessage()
    }

    private fun buildTrackingIndex(items: List<app.anibasic.android.domain.model.LibraryItem>): Map<String, TrackingStatus> {
        val index = HashMap<String, TrackingStatus>(items.size * 4)
        items.forEach { item ->
            val status = item.entry.status
            if (item.anime.id != 0L) index["id:${item.anime.id}"] = status
            item.anime.anilistId?.let { index["anilist:$it"] = status }
            item.anime.malId?.let { index["mal:$it"] = status }
            item.anime.kitsuId?.let { index["kitsu:$it"] = status }
            index["title:${item.anime.preferredTitle.lowercase()}"] = status
            index["title:${item.anime.title.lowercase()}"] = status
        }
        return index
    }

    private fun Anime.dedupeKey(): String {
        val remote = remoteId(sourceProvider)
        return if (!remote.isNullOrBlank()) "${sourceProvider.name}:$remote" else "title:${title.lowercase()}:${releaseYear ?: 0}"
    }

    companion object {
        private const val TAG = "SearchViewModel"
        private const val DEBOUNCE_MS = 350L

        /** AniList genre names used as instant suggestions before the provider genre list arrives. */
        private val CURATED_SUGGESTIONS = listOf(
            "Action", "Romance", "Comedy", "Fantasy", "Drama", "Sci-Fi",
            "Slice of Life", "Supernatural", "Mystery", "Sports", "Horror", "Adventure",
        )
    }
}
