package app.anibasic.android.ui.screens.discover

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anibasic.android.core.AppResult
import app.anibasic.android.core.userMessage
import app.anibasic.android.data.artwork.BetterPosterUrl
import app.anibasic.android.domain.model.ActivityItem
import app.anibasic.android.domain.model.AiringEpisode
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.CachedSchedule
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.LibrarySort
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.ScheduleState
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.phase3.CalendarPlanner
import app.anibasic.android.domain.phase3.CalendarScheduleEntry
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.repository.Phase3Repository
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import javax.inject.Inject

/** One day bar in the weekly tracking pulse. */
data class PulseDay(
    val label: String,
    val count: Int,
    val isBest: Boolean,
    val isToday: Boolean,
)

/** Real seven-day episode activity drawn from locally recorded progress. */
data class WeeklyPulse(
    val episodes: Int = 0,
    val streakDays: Int = 0,
    val days: List<PulseDay> = emptyList(),
    val bestDayLabel: String = "",
    val bestDayCount: Int = 0,
) {
    val hasActivity: Boolean get() = episodes > 0
}

/** One row of the airing strip: either a verified scheduled episode or a seasonal title. */
data class AiringStripItem(
    val animeId: Long,
    val title: String,
    val episodeLabel: String,
    val dayLabel: String,
    val initial: String,
)

private data class AiringSnapshot(
    val items: List<AiringStripItem> = emptyList(),
    val count: Int = 0,
    val fromSchedule: Boolean = false,
)

private fun initialOf(title: String): String =
    title.trim().firstOrNull()?.let { it.uppercaseChar().toString() } ?: "•"

/**
 * Seven-day tracking pulse built from locally recorded episode progress. Days run Monday-first to
 * match the calendar and airing-strip conventions; the streak rule mirrors the Activity screen.
 */
private fun buildWeeklyPulse(activity: List<ActivityItem>, zone: ZoneId): WeeklyPulse {
    val locale = Locale.getDefault()
    val today = LocalDate.now(zone)
    val counts = activity
        .groupBy { Instant.ofEpochMilli(it.watchedAt).atZone(zone).toLocalDate() }
        .mapValues { it.value.size }

    val activeDates = counts.keys
    val yesterday = today.minusDays(1)
    var cursor: LocalDate? = when {
        today in activeDates -> today
        yesterday in activeDates -> yesterday
        else -> null
    }
    var streak = 0
    while (cursor != null && cursor in activeDates) {
        streak += 1
        cursor = cursor.minusDays(1)
    }

    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val weekCounts = (0L..6L).map { offset ->
        val date = monday.plusDays(offset)
        date to (counts[date] ?: 0)
    }
    val best = weekCounts.maxByOrNull { it.second }?.takeIf { it.second > 0 }
    val days = weekCounts.map { (date, count) ->
        PulseDay(
            label = date.dayOfWeek.getDisplayName(TextStyle.NARROW, locale)
                .take(1)
                .uppercase(locale),
            count = count,
            isBest = best != null && date == best.first,
            isToday = date == today,
        )
    }
    return WeeklyPulse(
        episodes = weekCounts.sumOf { it.second },
        streakDays = streak,
        days = days,
        bestDayLabel = best?.first?.dayOfWeek?.getDisplayName(TextStyle.SHORT, locale).orEmpty(),
        bestDayCount = best?.second ?: 0,
    )
}

/**
 * Airing strip for the current Monday-first week. Uses verified cached schedule episodes for
 * titles the viewer is tracking; when nothing is scheduled it falls back to real seasonal titles
 * and only shows metadata the catalog actually supplied (never invented air days or episodes).
 */
private fun buildAiringStrip(
    watching: List<LibraryItem>,
    schedules: Map<Long, CachedSchedule>,
    seasonal: List<Anime>,
    zone: ZoneId,
): AiringSnapshot {
    val locale = Locale.getDefault()
    val today = LocalDate.now(zone)
    val weekDays = CalendarPlanner.weekDays(today)
    val weekStart = weekDays.first()
    val weekEnd = weekDays.last()
    val entries = watching.map { item ->
        val cached = schedules[item.anime.id]
        CalendarScheduleEntry(
            anime = item.anime,
            state = cached?.stateEnum ?: ScheduleState.UNAVAILABLE,
            episodes = cached?.episodes.orEmpty().map { AiringEpisode(it.episode, it.airingAtEpochSeconds) },
        )
    }
    val events = CalendarPlanner.events(entries, zone = zone)
    if (events.isNotEmpty()) {
        val weekEvents = CalendarPlanner.eventsBetween(events, weekStart, weekEnd)
        val now = System.currentTimeMillis()
        // One verified event per anime this week: the next episode still to air, or the most
        // recent one when the week's episodes have already aired.
        val chosen = weekEvents
            .groupBy { it.anime.id }
            .values
            .mapNotNull { list -> list.firstOrNull { it.airingAtMillis >= now } ?: list.lastOrNull() }
            .sortedBy { it.airingAtMillis }
        return AiringSnapshot(
            items = chosen.take(2).map { event ->
                val date = event.localDateTime.toLocalDate()
                AiringStripItem(
                    animeId = event.anime.id,
                    title = event.anime.preferredTitle,
                    episodeLabel = "Ep ${event.episode}",
                    dayLabel = if (date == today) {
                        "Today"
                    } else {
                        date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
                    },
                    initial = initialOf(event.anime.preferredTitle),
                )
            },
            count = chosen.size,
            fromSchedule = true,
        )
    }

    val fallback = seasonal.take(2).map { anime ->
        val format = anime.format.label.takeIf { it != "Unknown" }
        AiringStripItem(
            animeId = anime.id,
            title = anime.preferredTitle,
            episodeLabel = anime.genres.take(2).joinToString(" · ")
                .ifEmpty { anime.releaseYear?.toString() ?: "Seasonal pick" },
            dayLabel = format ?: "Season",
            initial = initialOf(anime.preferredTitle),
        )
    }
    return AiringSnapshot(
        items = fallback,
        count = seasonal.size,
        fromSchedule = false,
    )
}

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
    val weeklyPulse: WeeklyPulse = WeeklyPulse(),
    val airingItems: List<AiringStripItem> = emptyList(),
    val airingCount: Int = 0,
    val airingIsSchedule: Boolean = false,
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
    private val phase3Repository: Phase3Repository,
    private val resolveArtwork: ResolveArtworkUseCase,
) : ViewModel() {

    private val zone: ZoneId = ZoneId.systemDefault()
    private val feedState = MutableStateFlow(FeedSnapshot())
    private val atmosphereState = MutableStateFlow<AnimeAtmosphere?>(null)
    private var refreshJob: Job? = null
    private var atmosphereJob: Job? = null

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
        combine(
            observeLibrary(LibraryQuery(status = TrackingStatus.WATCHING, sort = LibrarySort.UPDATED_DESC)),
            observeLibrary(LibraryQuery(sort = LibrarySort.UPDATED_DESC)),
        ) { watching, allLibrary -> watching to allLibrary },
        combine(
            libraryRepository.observeRecentActivity(limit = 400),
            phase3Repository.observeScheduleCache(),
        ) { activity, schedules -> activity to schedules },
    ) { feed, atmosphere, libraryPair, activityPair ->
        val (watching, allLibrary) = libraryPair
        val (activity, schedules) = activityPair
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

        val pulse = buildWeeklyPulse(activity, zone)
        val airing = buildAiringStrip(watching, schedules, feed.seasonal, zone)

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
            weeklyPulse = pulse,
            airingItems = airing.items,
            airingCount = airing.count,
            airingIsSchedule = airing.fromSchedule,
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
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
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
            // Lazily enrich top visible rail posters (including the hero) with BetterPosters.
            // Fetch a few at a time and publish one aggregated state update instead of one per title.
            val toEnrich = (listOfNotNull(hero) + trendingList.take(6) + seasonalList.take(6) + popularList.take(6))
                .distinctBy { it.id }
                .filter { it.id != 0L }
            val posterUpdates: Map<Long, String> = coroutineScope {
                val permits = Semaphore(4)
                toEnrich.map { anime ->
                    async {
                        val newPoster = permits.withPermit { resolvePosterUrl(anime.id) } ?: return@async null
                        if (BetterPosterUrl.isBetterPosterUrl(newPoster) && newPoster != anime.posterImage) {
                            anime.id to newPoster
                        } else {
                            null
                        }
                    }
                }.awaitAll().filterNotNull().toMap()
            }

            if (hero != null) {
                val resolvedUrl = posterUpdates[hero.id]
                    ?: hero.posterImage
                    ?: hero.coverImage
                    ?: hero.bannerImage
                if (resolvedUrl != null) {
                    extractAtmosphere(resolvedUrl)
                }
            }

            if (posterUpdates.isNotEmpty()) {
                fun List<Anime>.withResolvedPosters(): List<Anime> = map { anime ->
                    posterUpdates[anime.id]?.let { anime.copy(posterImage = it) } ?: anime
                }
                feedState.value = feedState.value.copy(
                    trending = feedState.value.trending.withResolvedPosters(),
                    seasonal = feedState.value.seasonal.withResolvedPosters(),
                    popular = feedState.value.popular.withResolvedPosters(),
                )
            }
        }
    }

    private suspend fun resolvePosterUrl(animeId: Long): String? =
        (resolveArtwork(animeId) as? AppResult.Success)?.data?.poster?.url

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
        atmosphereJob?.cancel()
        AtmosphereExtractor.getCached(url)?.let {
            atmosphereState.value = it
            return
        }
        atmosphereState.value = null
        atmosphereJob = viewModelScope.launch {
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
