package app.anibasic.android.ui.screens.collections

import app.anibasic.android.core.AppResult
import app.anibasic.android.domain.model.*
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.repository.Phase3Repository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate

/**
 * Shared test fakes for the Collections and CollectionDetail ViewModel tests. Phase 3J only touches
 * the collection methods; every other Phase 3 repository member fails loudly if accidentally called.
 */
internal open class FakePhase3CollectionsRepository : Phase3Repository {
    var collectionsFlow = MutableStateFlow<List<AnimeCollection>>(emptyList())
    var collectionFlow = MutableStateFlow<AnimeCollection?>(null)
    val libraryCandidatesFlow = MutableStateFlow<List<LibraryItem>>(emptyList())

    var createResult: Long = 1L
    var failCreate = false
    var failUpdate = false
    var failDelete = false
    var addResult: Boolean = true
    var failAdd = false
    var failRemove = false
    var failMove = false

    val created = mutableListOf<Triple<String, String, String?>>()
    val updated = mutableListOf<AnimeCollection>()
    val deleted = mutableListOf<Long>()
    val added = mutableListOf<Pair<Long, CollectionAnime>>()
    val moved = mutableListOf<Triple<Long, Long, Int>>()
    val removed = mutableListOf<Pair<Long, Long>>()

    override fun observeCollections(): Flow<List<AnimeCollection>> = collectionsFlow

    override fun observeCollection(id: Long): Flow<AnimeCollection?> = collectionFlow

    override suspend fun createCollection(
        name: String,
        description: String,
        coverImageUrl: String?,
        accentColor: Long,
    ): Long {
        created += Triple(name, description, coverImageUrl)
        if (failCreate) throw IllegalStateException("create failed")
        return createResult
    }

    override suspend fun updateCollection(
        id: Long,
        name: String,
        description: String,
        coverImageUrl: String?,
        accentColor: Long,
        isPublic: Boolean,
    ) {
        if (failUpdate) throw IllegalStateException("update failed")
        updated += AnimeCollection(
            id = id,
            name = name,
            description = description,
            coverImageUrl = coverImageUrl,
            accentColor = accentColor,
            isPublic = isPublic,
        )
    }

    override suspend fun deleteCollection(id: Long) {
        if (failDelete) throw IllegalStateException("delete failed")
        deleted += id
    }

    override suspend fun addAnimeToCollection(collectionId: Long, anime: CollectionAnime): Boolean {
        added += collectionId to anime
        if (failAdd) throw IllegalStateException("add failed")
        return addResult
    }

    override suspend fun removeAnimeFromCollection(collectionId: Long, animeId: Long) {
        removed += collectionId to animeId
        if (failRemove) throw IllegalStateException("remove failed")
    }

    override suspend fun moveCollectionItem(collectionId: Long, animeId: Long, direction: Int) {
        moved += Triple(collectionId, animeId, direction)
        if (failMove) throw IllegalStateException("move failed")
    }

    override fun observeFeedback(): Flow<Map<Long, RecommendationFeedbackAction>> = error("unused")
    override suspend fun setFeedback(animeId: Long, animeKey: String, action: RecommendationFeedbackAction?) = error("unused")
    override suspend fun getRecommendationCache(key: String): List<CachedRecommendation> = error("unused")
    override suspend fun saveRecommendationCache(key: String, recommendations: List<CachedRecommendation>) = error("unused")
    override fun observeScheduleCache(): Flow<Map<Long, CachedSchedule>> = error("unused")
    override suspend fun saveSchedule(schedule: CachedSchedule) = error("unused")
    override suspend fun refreshScheduleForWatching(fromEpochSeconds: Long, toEpochSeconds: Long): ScheduleRefreshResult = error("unused")
    override fun observeProfile(): Flow<ProfileCustomization> = error("unused")
    override suspend fun getProfile(): ProfileCustomization = error("unused")
    override suspend fun saveProfile(profile: ProfileCustomization) = error("unused")
    override fun observeNotificationSettings(): Flow<NotificationSettings> = error("unused")
    override suspend fun getNotificationSettings(): NotificationSettings = error("unused")
    override suspend fun saveNotificationSettings(settings: NotificationSettings) = error("unused")
    override fun observeNotificationLog(): Flow<List<NotificationLog>> = error("unused")
    override suspend fun recordNotification(
        dedupeKey: String,
        animeId: Long?,
        type: NotificationType,
        scheduledFor: Long,
        createdAt: Long,
    ): Boolean = error("unused")
    override suspend fun pruneNotificationLog(beforeEpochMillis: Long) = error("unused")
}

/** Library fake exposing only the observeLibrary stream the CollectionDetail ViewModel reads. */
internal class FakeCollectionsLibraryRepository(
    private val itemsFlow: MutableStateFlow<List<LibraryItem>> = MutableStateFlow(emptyList()),
) : LibraryRepository {
    override fun observeLibrary(query: LibraryQuery): Flow<List<LibraryItem>> = itemsFlow
    override fun observeEntry(animeId: Long): Flow<LibraryEntry?> = flowOf(null)
    override suspend fun getEntry(animeId: Long): LibraryEntry? = null
    override suspend fun getAllEntries(): List<LibraryEntry> = emptyList()
    override suspend fun getTombstones(): List<LibraryTombstone> = emptyList()
    override fun observeEpisodeProgress(animeId: Long): Flow<List<EpisodeProgress>> = flowOf(emptyList())
    override suspend fun addAnime(
        anime: Anime,
        status: TrackingStatus,
        currentEpisode: Int,
        rating: Double?,
        startDate: LocalDate?,
        finishDate: LocalDate?,
        notes: String,
        isFavourite: Boolean,
    ): AppResult<LibraryEntry> = error("unused")
    override suspend fun removeAnime(animeId: Long): AppResult<Unit> = error("unused")
    override suspend fun updateStatus(animeId: Long, status: TrackingStatus): AppResult<LibraryEntry> = error("unused")
    override suspend fun setProgress(animeId: Long, episode: Int, autoComplete: Boolean): AppResult<LibraryEntry> = error("unused")
    override suspend fun incrementEpisode(animeId: Long): AppResult<LibraryEntry> = error("unused")
    override suspend fun decrementEpisode(animeId: Long): AppResult<LibraryEntry> = error("unused")
    override suspend fun updateRating(animeId: Long, rating: Double?): AppResult<LibraryEntry> = error("unused")
    override suspend fun setFavourite(animeId: Long, isFavourite: Boolean): AppResult<LibraryEntry> = error("unused")
    override suspend fun toggleFavourite(animeId: Long): AppResult<LibraryEntry> = error("unused")
    override suspend fun updateDates(animeId: Long, startDate: LocalDate?, finishDate: LocalDate?): AppResult<LibraryEntry> = error("unused")
    override suspend fun updateNotes(animeId: Long, notes: String): AppResult<LibraryEntry> = error("unused")
}
