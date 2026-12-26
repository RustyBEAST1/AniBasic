package app.anibasic.android.ui.screens.recommendations

import app.anibasic.android.core.AppError
import app.anibasic.android.core.AppResult
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeCollection
import app.anibasic.android.domain.model.AnimePage
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.CachedRecommendation
import app.anibasic.android.domain.model.CachedSchedule
import app.anibasic.android.domain.model.CollectionAnime
import app.anibasic.android.domain.model.LibraryEntry
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.LibraryTombstone
import app.anibasic.android.domain.model.NotificationLog
import app.anibasic.android.domain.model.NotificationSettings
import app.anibasic.android.domain.model.NotificationType
import app.anibasic.android.domain.model.ProfileCustomization
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.RecommendationFeedbackAction
import app.anibasic.android.domain.model.ScheduleRefreshResult
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.model.UserPreferences
import app.anibasic.android.domain.repository.AnimeRepository
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.repository.Phase3Repository
import app.anibasic.android.domain.repository.PreferencesRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate

/** Phase 3M test fake for the Recommendations ViewModel's Phase 3 dependency. */
internal class FakeRecommendationsPhase3Repository : Phase3Repository {
    val collectionsFlow = MutableStateFlow<List<AnimeCollection>>(emptyList())
    val feedbackFlow = MutableStateFlow<Map<Long, RecommendationFeedbackAction>>(emptyMap())
    var cachedRecommendations: List<CachedRecommendation> = emptyList()
    val savedCaches = mutableListOf<List<CachedRecommendation>>()
    val feedbackCalls = mutableListOf<Triple<Long, String, RecommendationFeedbackAction?>>()

    val added = mutableListOf<Pair<Long, CollectionAnime>>()
    var addResult: Boolean = true
    var failAdd = false
    var addGate: CompletableDeferred<Unit>? = null
    var addFailure: Throwable? = null

    override fun observeCollections(): Flow<List<AnimeCollection>> = collectionsFlow

    override fun observeCollection(id: Long): Flow<AnimeCollection?> =
        MutableStateFlow(collectionsFlow.value.firstOrNull { it.id == id })

    override suspend fun createCollection(
        name: String,
        description: String,
        coverImageUrl: String?,
        accentColor: Long,
    ): Long = error("unused")

    override suspend fun updateCollection(
        id: Long,
        name: String,
        description: String,
        coverImageUrl: String?,
        accentColor: Long,
        isPublic: Boolean,
    ): Unit = error("unused")

    override suspend fun deleteCollection(id: Long): Unit = error("unused")

    override suspend fun addAnimeToCollection(collectionId: Long, anime: CollectionAnime): Boolean {
        added += collectionId to anime
        addGate?.await()
        addFailure?.let { throw it }
        if (failAdd) throw IllegalStateException("add failed")
        return addResult
    }

    override suspend fun removeAnimeFromCollection(collectionId: Long, animeId: Long): Unit = error("unused")

    override suspend fun moveCollectionItem(collectionId: Long, animeId: Long, direction: Int): Unit = error("unused")

    override fun observeFeedback(): Flow<Map<Long, RecommendationFeedbackAction>> = feedbackFlow

    override suspend fun setFeedback(
        animeId: Long,
        animeKey: String,
        action: RecommendationFeedbackAction?,
    ) {
        feedbackCalls += Triple(animeId, animeKey, action)
        feedbackFlow.value = if (action == null) {
            feedbackFlow.value - animeId
        } else {
            feedbackFlow.value + (animeId to action)
        }
    }

    override suspend fun getRecommendationCache(key: String): List<CachedRecommendation> = cachedRecommendations

    override suspend fun saveRecommendationCache(key: String, recommendations: List<CachedRecommendation>) {
        savedCaches += recommendations
    }

    override fun observeScheduleCache(): Flow<Map<Long, CachedSchedule>> = flowOf(emptyMap())

    override suspend fun saveSchedule(schedule: CachedSchedule): Unit = error("unused")

    override suspend fun refreshScheduleForWatching(
        fromEpochSeconds: Long,
        toEpochSeconds: Long,
    ): ScheduleRefreshResult = error("unused")

    override fun observeProfile(): Flow<ProfileCustomization> = error("unused")

    override suspend fun getProfile(): ProfileCustomization = error("unused")

    override suspend fun saveProfile(profile: ProfileCustomization): Unit = error("unused")

    override fun observeNotificationSettings(): Flow<NotificationSettings> = error("unused")

    override suspend fun getNotificationSettings(): NotificationSettings = error("unused")

    override suspend fun saveNotificationSettings(settings: NotificationSettings): Unit = error("unused")

    override fun observeNotificationLog(): Flow<List<NotificationLog>> = error("unused")

    override suspend fun recordNotification(
        dedupeKey: String,
        animeId: Long?,
        type: NotificationType,
        scheduledFor: Long,
        createdAt: Long,
    ): Boolean = error("unused")

    override suspend fun pruneNotificationLog(beforeEpochMillis: Long): Unit = error("unused")
}

/** Catalog fake; gates/failures let tests observe the in-flight refresh state. */
internal class FakeRecommendationsAnimeRepository : AnimeRepository {
    var trendingResult: AppResult<AnimePage> = AppResult.Success(AnimePage(emptyList(), 1, hasNextPage = false))
    var popularResult: AppResult<AnimePage> = AppResult.Success(AnimePage(emptyList(), 1, hasNextPage = false))
    var seasonalResult: AppResult<AnimePage> = AppResult.Success(AnimePage(emptyList(), 1, hasNextPage = false))

    var trendingFailure: Throwable? = null
    var popularFailure: Throwable? = null
    var seasonalFailure: Throwable? = null
    var trendingGate: CompletableDeferred<Unit>? = null
    var popularGate: CompletableDeferred<Unit>? = null
    var seasonalGate: CompletableDeferred<Unit>? = null

    var trendingCalls = 0
    var popularCalls = 0
    var seasonalCalls = 0
    val animeById = mutableMapOf<Long, Anime>()

    override fun observeAnime(animeId: Long): Flow<Anime?> = flowOf(animeById[animeId])

    override suspend fun getAnime(animeId: Long): Anime? = animeById[animeId]

    override suspend fun getAnimeByIds(ids: List<Long>): List<Anime> = ids.mapNotNull { animeById[it] }

    override suspend fun findLocalByProviderId(provider: Provider, remoteId: String): Anime? = null

    override suspend fun search(query: String, provider: Provider, page: Int, perPage: Int): AppResult<AnimePage> =
        AppResult.Success(AnimePage(emptyList(), page, hasNextPage = false))

    override suspend fun details(provider: Provider, remoteId: String): AppResult<Anime> =
        AppResult.Failure(AppError.NotFound())

    override suspend fun refreshAnime(animeId: Long): AppResult<Anime> =
        AppResult.Failure(AppError.NotFound())

    override suspend fun trending(provider: Provider, page: Int, perPage: Int): AppResult<AnimePage> {
        trendingCalls++
        trendingGate?.await()
        trendingFailure?.let { throw it }
        return trendingResult
    }

    override suspend fun popular(provider: Provider, page: Int, perPage: Int): AppResult<AnimePage> {
        popularCalls++
        popularGate?.await()
        popularFailure?.let { throw it }
        return popularResult
    }

    override suspend fun seasonal(
        provider: Provider,
        year: Int,
        season: AnimeSeason,
        page: Int,
        perPage: Int,
    ): AppResult<AnimePage> {
        seasonalCalls++
        seasonalGate?.await()
        seasonalFailure?.let { throw it }
        return seasonalResult
    }

    override suspend fun genres(provider: Provider): AppResult<List<String>> = AppResult.Success(emptyList())

    override suspend fun tags(provider: Provider): AppResult<List<String>> = AppResult.Success(emptyList())
}

/** Library fake exposing the flows and Planned-add path used by Recommendations. */
internal class FakeRecommendationsLibraryRepository : LibraryRepository {
    val itemsFlow = MutableStateFlow<List<LibraryItem>>(emptyList())
    val addCalls = mutableListOf<Pair<Anime, TrackingStatus>>()
    var failAdd = false

    override fun observeLibrary(query: LibraryQuery): Flow<List<LibraryItem>> = itemsFlow

    override fun observeEntry(animeId: Long): Flow<LibraryEntry?> = flowOf(null)

    override suspend fun getEntry(animeId: Long): LibraryEntry? = null

    override suspend fun getAllEntries(): List<LibraryEntry> = emptyList()

    override suspend fun getTombstones(): List<LibraryTombstone> = emptyList()

    override fun observeEpisodeProgress(animeId: Long): Flow<List<app.anibasic.android.domain.model.EpisodeProgress>> =
        flowOf(emptyList())

    override suspend fun addAnime(
        anime: Anime,
        status: TrackingStatus,
        currentEpisode: Int,
        rating: Double?,
        startDate: LocalDate?,
        finishDate: LocalDate?,
        notes: String,
        isFavourite: Boolean,
    ): AppResult<LibraryEntry> {
        addCalls += anime to status
        if (failAdd) return AppResult.Failure(AppError.Unknown("add failed"))
        return AppResult.Success(LibraryEntry(animeId = anime.id, status = status))
    }

    override suspend fun removeAnime(animeId: Long): AppResult<Unit> = error("unused")

    override suspend fun updateStatus(animeId: Long, status: TrackingStatus): AppResult<LibraryEntry> = error("unused")

    override suspend fun setProgress(animeId: Long, episode: Int, autoComplete: Boolean): AppResult<LibraryEntry> =
        error("unused")

    override suspend fun incrementEpisode(animeId: Long): AppResult<LibraryEntry> = error("unused")

    override suspend fun decrementEpisode(animeId: Long): AppResult<LibraryEntry> = error("unused")

    override suspend fun updateRating(animeId: Long, rating: Double?): AppResult<LibraryEntry> = error("unused")

    override suspend fun setFavourite(animeId: Long, isFavourite: Boolean): AppResult<LibraryEntry> = error("unused")

    override suspend fun toggleFavourite(animeId: Long): AppResult<LibraryEntry> = error("unused")

    override suspend fun updateDates(
        animeId: Long,
        startDate: LocalDate?,
        finishDate: LocalDate?,
    ): AppResult<LibraryEntry> = error("unused")

    override suspend fun updateNotes(animeId: Long, notes: String): AppResult<LibraryEntry> = error("unused")
}

internal class FakeRecommendationsPreferencesRepository : PreferencesRepository {
    var value: UserPreferences = UserPreferences()
    var failure: Throwable? = null
    private val flow = MutableStateFlow(value)

    override val preferences: Flow<UserPreferences> = flow

    override suspend fun get(): UserPreferences {
        failure?.let { throw it }
        return value
    }

    override suspend fun update(
        transform: (UserPreferences) -> UserPreferences,
    ): AppResult<UserPreferences> {
        value = transform(value)
        flow.value = value
        return AppResult.Success(value)
    }
}

internal fun recommendationsAnime(
    id: Long,
    title: String = "Anime $id",
    airing: Boolean = true,
    rating: Double? = 8.4,
): Anime = Anime(
    id = id,
    title = title,
    format = app.anibasic.android.domain.model.AnimeFormat.TV,
    releaseYear = 2026,
    episodeCount = 12,
    airingStatus = if (airing) app.anibasic.android.domain.model.AiringStatus.AIRING else app.anibasic.android.domain.model.AiringStatus.FINISHED,
    averageRating = rating,
    sourceProvider = Provider.ANILIST,
)
