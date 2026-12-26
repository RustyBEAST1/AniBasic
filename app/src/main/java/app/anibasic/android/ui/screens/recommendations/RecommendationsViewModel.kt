package app.anibasic.android.ui.screens.recommendations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anibasic.android.core.AppResult
import app.anibasic.android.core.runSuspendCatching
import app.anibasic.android.core.userMessage
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeCollection
import app.anibasic.android.domain.model.AnimeRecommendation
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.CachedRecommendation
import app.anibasic.android.domain.model.CollectionAnime
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.RecommendationFeedbackAction
import app.anibasic.android.domain.model.RecommendationSection
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.phase3.RecommendationEngine
import app.anibasic.android.domain.repository.AnimeRepository
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.repository.Phase3Repository
import app.anibasic.android.domain.repository.PreferencesRepository
import app.anibasic.android.domain.usecase.AddToLibraryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class RecommendationCard(
    val anime: Anime,
    val section: RecommendationSection,
    val reason: String,
    val score: Double,
)

data class RecommendationSectionUi(
    val section: RecommendationSection,
    val items: List<RecommendationCard>,
)

data class RecommendationsUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = true,
    val provider: Provider = Provider.ANILIST,
    val hasLiveData: Boolean = false,
    val fromCache: Boolean = false,
    val sections: List<RecommendationSectionUi> = emptyList(),
    val feedback: Map<Long, RecommendationFeedbackAction> = emptyMap(),
    val collections: List<AnimeCollection> = emptyList(),
    val librarySize: Int = 0,
    val message: String? = null,
    val pendingCollectionAnime: Anime? = null,
    val pickerError: String? = null,
) {
    val isEmpty: Boolean get() = sections.isEmpty()
}

/**
 * Smart Recommendations. Picks are computed on device by RecommendationEngine from the local
 * library (statuses, ratings, favourites, genres, studios, formats, eras), the viewer's
 * like/dislike/hide feedback and the catalog provider's trending/popular/seasonal lists.
 * There is no remote recommendation service; a cached result is shown when the provider is
 * unreachable and is re-filtered against the current library and feedback.
 */
@HiltViewModel
class RecommendationsViewModel @Inject constructor(
    private val phase3Repository: Phase3Repository,
    private val animeRepository: AnimeRepository,
    libraryRepository: LibraryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val addToLibrary: AddToLibraryUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecommendationsUiState())
    val uiState: StateFlow<RecommendationsUiState> = _uiState.asStateFlow()

    private var library: List<LibraryItem> = emptyList()
    private var feedback: Map<Long, RecommendationFeedbackAction> = emptyMap()
    private var collections: List<AnimeCollection> = emptyList()
    private var candidates: List<Anime> = emptyList()
    private var trending: List<Anime> = emptyList()
    private var cachedFallback: List<AnimeRecommendation> = emptyList()
    private var hasLiveData = false
    private var fromCache = false
    private var provider: Provider = Provider.ANILIST
    private var message: String? = null
    private var pendingCollectionAnime: Anime? = null
    private var pickerError: String? = null
    private var pendingCollectionId: Long? = null
    private var loadJob: Job? = null
    private var collectionAddJob: Job? = null
    private var hasLoadedOnce = false

    init {
        viewModelScope.launch {
            libraryRepository.observeLibrary(LibraryQuery()).collect { items ->
                library = items
                recompute()
            }
        }
        viewModelScope.launch {
            phase3Repository.observeFeedback().collect { map ->
                feedback = map
                recompute()
            }
        }
        viewModelScope.launch {
            phase3Repository.observeCollections().collect { list ->
                collections = list
                // Collections do not affect picks; just refresh the picker data.
                _uiState.value = _uiState.value.copy(collections = list)
            }
        }
        refresh()
    }

    private fun cacheKey(provider: Provider): String = "recs_v1_${provider.name}"

    fun refresh() {
        if (loadJob?.isActive == true) return
        message = null
        _uiState.value = _uiState.value.copy(
            isLoading = !hasLoadedOnce,
            isRefreshing = true,
            message = null,
        )
        loadJob = viewModelScope.launch {
            var completed = false
            try {
                val prefs = runSuspendCatching { preferencesRepository.get() }.getOrNull()
                provider = prefs?.defaultCatalogProvider ?: Provider.ANILIST
                val now = LocalDate.now()
                val season = AnimeSeason.fromMonth(now.monthValue)
                var precomputedPicks: List<AnimeRecommendation>? = null
                val (trendingResult, popularResult, seasonalResult) = coroutineScope {
                    val trendingCall = async { animeRepository.trending(provider, 1, 20) }
                    val popularCall = async { animeRepository.popular(provider, 1, 20) }
                    val seasonalCall = async { animeRepository.seasonal(provider, now.year, season, 1, 20) }
                    Triple(trendingCall.await(), popularCall.await(), seasonalCall.await())
                }
                val results = listOf(trendingResult, popularResult, seasonalResult)
                val trendingItems = (trendingResult as? AppResult.Success)?.data?.items.orEmpty()
                val popularItems = (popularResult as? AppResult.Success)?.data?.items.orEmpty()
                val seasonalItems = (seasonalResult as? AppResult.Success)?.data?.items.orEmpty()

                if (trendingItems.isEmpty() && popularItems.isEmpty() && seasonalItems.isEmpty()) {
                    // Provider unreachable or empty: fall back to the locally cached picks.
                    val cached = runSuspendCatching { phase3Repository.getRecommendationCache(cacheKey(provider)) }
                        .getOrDefault(emptyList())
                    val animeById = animeRepository.getAnimeByIds(cached.map { it.animeId }.distinct()).associateBy { it.id }
                    val hydrated = cached.mapNotNull { entry ->
                        val anime = animeById[entry.animeId] ?: return@mapNotNull null
                        val section = runCatching { RecommendationSection.valueOf(entry.section) }.getOrNull()
                            ?: return@mapNotNull null
                        AnimeRecommendation(anime = anime, section = section, reason = entry.reason, score = entry.score)
                    }
                    hasLiveData = false
                    candidates = emptyList()
                    trending = emptyList()
                    cachedFallback = hydrated
                    fromCache = hydrated.isNotEmpty()
                    val firstError = results.filterIsInstance<AppResult.Failure>().firstOrNull()?.error?.userMessage()
                    message = when {
                        hydrated.isNotEmpty() ->
                            "Couldn't refresh from ${provider.displayName}. Showing cached picks, re-filtered against your current library and feedback."
                        firstError != null -> "Couldn't load picks: $firstError"
                        else -> "${provider.displayName} returned no catalog titles to work with right now."
                    }
                } else {
                    hasLiveData = true
                    fromCache = false
                    trending = trendingItems
                    candidates = (popularItems + seasonalItems).distinctBy { it.id }
                    cachedFallback = emptyList()
                    val built = RecommendationEngine.build(library, candidates, trending, feedback, now)
                    precomputedPicks = built
                    runSuspendCatching {
                        phase3Repository.saveRecommendationCache(
                            cacheKey(provider),
                            built.map { CachedRecommendation(it.anime.id, it.section.name, it.reason, it.score) },
                        )
                    }
                    val failed = results.count { it is AppResult.Failure }
                    message = if (failed > 0) {
                        "Some ${provider.displayName} sources didn't respond, so these picks use the ones that did."
                    } else {
                        null
                    }
                }
                recompute(precomputedPicks)
                completed = true
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                message = "Couldn't load picks: ${throwable.message ?: RECOMMENDATIONS_ERROR_FALLBACK}"
                recompute()
                completed = true
            } finally {
                if (completed) hasLoadedOnce = true
                _uiState.value = _uiState.value.copy(isLoading = false, isRefreshing = false)
            }
        }
    }

    private fun recompute(precomputedPicks: List<AnimeRecommendation>? = null) {
        val now = LocalDate.now()
        val picks: List<AnimeRecommendation> = when {
            precomputedPicks != null -> precomputedPicks
            hasLiveData -> RecommendationEngine.build(library, candidates, trending, feedback, now)
            cachedFallback.isNotEmpty() -> {
                val tracked = library.map { it.anime.id }.toSet()
                val blocked = feedback.filterValues { it != RecommendationFeedbackAction.LIKE }.keys
                cachedFallback.filter { it.anime.id !in tracked && it.anime.id !in blocked }
            }
            else -> emptyList()
        }
        val sections = RecommendationSection.entries.mapNotNull { section ->
            val items = picks.filter { it.section == section }.map {
                RecommendationCard(anime = it.anime, section = it.section, reason = it.reason, score = it.score)
            }
            if (items.isEmpty()) null else RecommendationSectionUi(section = section, items = items)
        }
        // Refresh flags are owned exclusively by refresh(); library/feedback/collection updates
        // must not clear an in-flight refresh or introduce a busy state on their own.
        _uiState.value = _uiState.value.copy(
            provider = provider,
            hasLiveData = hasLiveData,
            fromCache = fromCache,
            sections = sections,
            feedback = feedback,
            collections = collections,
            librarySize = library.size,
            message = message,
            pendingCollectionAnime = pendingCollectionAnime,
            pickerError = pickerError,
        )
    }

    /** Tapping the active reaction again clears it. Dislike and Hide remove the pick; Like boosts it. */
    fun setFeedback(animeId: Long, action: RecommendationFeedbackAction) {
        viewModelScope.launch {
            val next = if (feedback[animeId] == action) null else action
            phase3Repository.setFeedback(animeId, "anime_$animeId", next)
        }
    }

    fun addToPlanned(anime: Anime) {
        viewModelScope.launch {
            message = when (val result = addToLibrary(anime, TrackingStatus.PLANNING)) {
                is AppResult.Success -> "${anime.preferredTitle} is now in Planned."
                is AppResult.Failure -> result.error.userMessage()
            }
            recompute()
        }
    }

    fun requestAddToCollection(anime: Anime) {
        if (collections.isEmpty()) {
            pendingCollectionAnime = null
            pendingCollectionId = null
            pickerError = null
            message = RECOMMENDATIONS_PICKER_NO_COLLECTIONS
            recompute()
            return
        }
        pendingCollectionAnime = anime
        pendingCollectionId = null
        pickerError = null
        message = null
        recompute()
    }

    fun dismissCollectionPicker() {
        collectionAddJob?.cancel()
        collectionAddJob = null
        pendingCollectionAnime = null
        pendingCollectionId = null
        pickerError = null
        recompute()
    }

    fun addToCollection(collectionId: Long) {
        if (collectionAddJob?.isActive == true) return
        val anime = pendingCollectionAnime ?: return
        pendingCollectionId = collectionId
        pickerError = null
        message = null
        _uiState.value = _uiState.value.copy(
            message = null,
            pickerError = null,
            pendingCollectionAnime = anime,
        )
        collectionAddJob = viewModelScope.launch {
            val result = runSuspendCatching {
                phase3Repository.addAnimeToCollection(collectionId, CollectionAnime.from(anime))
            }
            currentCoroutineContext().ensureActive()
            val name = collections.firstOrNull { it.id == collectionId }?.name ?: "that collection"
            when {
                result.isFailure -> {
                    pickerError = pickerAddFailure(anime.preferredTitle, name)
                    message = null
                }
                result.getOrNull() == true -> {
                    message = pickerAddSuccess(anime.preferredTitle, name)
                    pendingCollectionAnime = null
                    pendingCollectionId = null
                    pickerError = null
                }
                else -> {
                    message = pickerAddAlready(anime.preferredTitle, name)
                    pendingCollectionAnime = null
                    pendingCollectionId = null
                    pickerError = null
                }
            }
            recompute()
        }
    }

    fun retryAddToCollection() {
        val collectionId = pendingCollectionId ?: return
        addToCollection(collectionId)
    }
}
