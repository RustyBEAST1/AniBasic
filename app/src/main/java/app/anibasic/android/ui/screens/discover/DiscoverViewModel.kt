package app.anibasic.android.ui.screens.discover

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anibasic.android.core.AppResult
import app.anibasic.android.core.userMessage
import app.anibasic.android.data.artwork.BetterPosterUrl
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.LibrarySort
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.repository.PreferencesRepository
import app.anibasic.android.domain.usecase.GetHomeFeedUseCase
import app.anibasic.android.domain.usecase.ObserveLibraryUseCase
import app.anibasic.android.domain.usecase.ResolveArtworkUseCase
import app.anibasic.android.domain.usecase.UpdateEpisodeProgressUseCase
import app.anibasic.android.ui.theme.AnimeAtmosphere
import app.anibasic.android.ui.theme.AtmosphereExtractor
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class DiscoverUiState(
    val isLoading: Boolean = true,
    val provider: Provider = Provider.ANILIST,
    val featuredItems: List<Anime> = emptyList(),
    val featuredAtmosphere: AnimeAtmosphere? = null,
    val trending: List<Anime> = emptyList(),
    val popular: List<Anime> = emptyList(),
    val seasonal: List<Anime> = emptyList(),
    val continueWatching: List<LibraryItem> = emptyList(),
    val recentlyUpdated: List<LibraryItem> = emptyList(),
    val forYou: List<Anime> = emptyList(),
    val affinityGenres: List<String> = emptyList(),
    val trackedStatus: Map<Long, TrackingStatus> = emptyMap(),
    val errorMessage: String? = null,
) {
    val hasContent: Boolean
        get() = featuredItems.isNotEmpty() || trending.isNotEmpty() || popular.isNotEmpty() || seasonal.isNotEmpty()
}

@HiltViewModel
class DiscoverViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val getHomeFeed: GetHomeFeedUseCase,
    observeLibrary: ObserveLibraryUseCase,
    private val updateEpisodeProgress: UpdateEpisodeProgressUseCase,
    private val preferencesRepository: PreferencesRepository,
    private val libraryRepository: LibraryRepository,
    private val resolveArtwork: ResolveArtworkUseCase,
) : ViewModel() {

    private val feedState = MutableStateFlow(FeedSnapshot())
    private val atmosphereState = MutableStateFlow<AnimeAtmosphere?>(null)

    private data class FeedSnapshot(
        val isLoading: Boolean = true,
        val provider: Provider = Provider.ANILIST,
        val trending: List<Anime> = emptyList(),
        val popular: List<Anime> = emptyList(),
        val seasonal: List<Anime> = emptyList(),
        val errorMessage: String? = null,
    )

    val uiState: StateFlow<DiscoverUiState> = combine(
        feedState,
        atmosphereState,
        observeLibrary(LibraryQuery(status = TrackingStatus.WATCHING, sort = LibrarySort.UPDATED_DESC)),
        observeLibrary(LibraryQuery(sort = LibrarySort.UPDATED_DESC)),
    ) { feed, atmosphere, watching, allLibrary ->
        val featuredList = feed.trending.ifEmpty { feed.popular }.take(6)

        // "For You": rank provider discovery candidates by the viewer's genre affinity,
        // excluding titles already tracked in the library.
        val genreAffinity = allLibrary
            .flatMap { it.anime.genres }
            .groupingBy { it }
            .eachCount()
        val topGenres = genreAffinity.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(4)
            .map { it.key }
        val libraryIds = allLibrary.map { it.anime.id }.toSet()
        val trackedStatus = allLibrary.associate { it.anime.id to it.entry.status }
        val candidates = (feed.trending + feed.popular + feed.seasonal)
            .distinctBy { it.id }
            .filter { it.id == 0L || it.id !in libraryIds }
        val forYou = if (topGenres.isEmpty()) {
            emptyList()
        } else {
            candidates
                .map { anime ->
                    val score = anime.genres.sumOf { genre -> genreAffinity[genre] ?: 0 }
                    anime to score
                }
                .filter { it.second > 0 }
                .sortedWith(
                    compareByDescending<Pair<Anime, Int>> { it.second }
                        .thenByDescending { it.first.averageRating ?: 0.0 },
                )
                .take(14)
                .map { it.first }
        }

        DiscoverUiState(
            isLoading = feed.isLoading,
            provider = feed.provider,
            featuredItems = featuredList,
            featuredAtmosphere = atmosphere,
            trending = feed.trending,
            popular = feed.popular,
            seasonal = feed.seasonal,
            continueWatching = watching.take(10),
            recentlyUpdated = allLibrary.take(10),
            forYou = forYou,
            affinityGenres = topGenres,
            trackedStatus = trackedStatus,
            errorMessage = feed.errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DiscoverUiState(),
    )

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val prefs = preferencesRepository.get()
            val provider = prefs.defaultCatalogProvider
            feedState.value = feedState.value.copy(isLoading = true, provider = provider, errorMessage = null)

            val now = LocalDate.now()
            val season = AnimeSeason.fromMonth(now.monthValue)
            val feed = getHomeFeed(provider, now.year, season)

            val trendingList = (feed.trending as? AppResult.Success)?.data?.items.orEmpty()
            val popularList = (feed.popular as? AppResult.Success)?.data?.items.orEmpty()
            val seasonalList = (feed.seasonal as? AppResult.Success)?.data?.items.orEmpty()

            val firstError = listOf(feed.trending, feed.popular, feed.seasonal)
                .filterIsInstance<AppResult.Failure>()
                .firstOrNull()
                ?.error
                ?.userMessage()

            val hasAnyContent = trendingList.isNotEmpty() || popularList.isNotEmpty() || seasonalList.isNotEmpty()
            feedState.value = FeedSnapshot(
                isLoading = false,
                provider = provider,
                trending = trendingList,
                popular = popularList,
                seasonal = seasonalList,
                errorMessage = if (hasAnyContent) null else firstError,
            )

            val hero = trendingList.firstOrNull() ?: popularList.firstOrNull()
            if (hero != null) {
                val resolvedHeroArt = (resolveArtwork(hero.id) as? AppResult.Success)?.data
                val resolvedUrl = resolvedHeroArt?.poster?.url
                    ?: hero.posterImage
                    ?: hero.coverImage
                    ?: hero.bannerImage
                if (resolvedUrl != null) {
                    extractAtmosphere(resolvedUrl)
                }
            }

            // Lazily enrich top visible rail posters with BetterPosters in the background.
            val toEnrich = (trendingList.take(6) + seasonalList.take(6) + popularList.take(6)).distinctBy { it.id }
            for (anime in toEnrich) {
                if (anime.id == 0L) continue
                val res = (resolveArtwork(anime.id) as? AppResult.Success)?.data ?: continue
                val newPoster = res.poster?.url ?: continue
                if (BetterPosterUrl.isBetterPosterUrl(newPoster) && newPoster != anime.posterImage) {
                    feedState.value = feedState.value.copy(
                        trending = feedState.value.trending.map { if (it.id == anime.id) it.copy(posterImage = newPoster) else it },
                        seasonal = feedState.value.seasonal.map { if (it.id == anime.id) it.copy(posterImage = newPoster) else it },
                        popular = feedState.value.popular.map { if (it.id == anime.id) it.copy(posterImage = newPoster) else it },
                    )
                }
            }
        }
    }

    fun incrementEpisode(animeId: Long) {
        viewModelScope.launch {
            updateEpisodeProgress.increment(animeId)
        }
    }

    fun quickAddToPlanning(anime: Anime) {
        viewModelScope.launch {
            libraryRepository.addAnime(anime, TrackingStatus.PLANNING)
        }
    }

    private fun extractAtmosphere(url: String) {
        AtmosphereExtractor.getCached(url)?.let {
            atmosphereState.value = it
            return
        }
        viewModelScope.launch {
            val loader = context.imageLoader
            val request = ImageRequest.Builder(context)
                .data(url)
                .allowHardware(false)
                .size(200)
                .build()
            val result = loader.execute(request)
            if (result is SuccessResult) {
                val bitmap = (result.drawable as? BitmapDrawable)?.bitmap
                if (bitmap != null) {
                    atmosphereState.value = AtmosphereExtractor.extract(url, bitmap)
                }
            }
        }
    }
}
