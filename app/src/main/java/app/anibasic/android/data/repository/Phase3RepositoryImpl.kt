package app.anibasic.android.data.repository

import androidx.room.withTransaction
import app.anibasic.android.core.AppResult
import app.anibasic.android.data.local.AniBasicDatabase
import app.anibasic.android.data.local.dao.Phase3Dao
import app.anibasic.android.data.local.entity.CollectionEntity
import app.anibasic.android.data.local.entity.CollectionItemEntity
import app.anibasic.android.data.local.entity.CollectionWithItems
import app.anibasic.android.data.local.entity.NotificationLogEntity
import app.anibasic.android.data.local.entity.NotificationPreferencesEntity
import app.anibasic.android.data.local.entity.ProfileCustomizationEntity
import app.anibasic.android.data.local.entity.RecommendationCacheEntity
import app.anibasic.android.data.local.entity.RecommendationFeedbackEntity
import app.anibasic.android.data.local.entity.ScheduleCacheEntity
import app.anibasic.android.domain.model.AnimeCollection
import app.anibasic.android.domain.model.CachedAiringEpisode
import app.anibasic.android.domain.model.CachedRecommendation
import app.anibasic.android.domain.model.CachedSchedule
import app.anibasic.android.domain.model.CollectionAnime
import app.anibasic.android.domain.model.NotificationLog
import app.anibasic.android.domain.model.NotificationSettings
import app.anibasic.android.domain.model.NotificationType
import app.anibasic.android.domain.model.ProfileCustomization
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.RecommendationFeedbackAction
import app.anibasic.android.domain.model.ScheduleRefreshResult
import app.anibasic.android.domain.model.ScheduleState
import app.anibasic.android.domain.model.ThemeMode
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.repository.AnimeRepository
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.repository.Phase3Repository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class Phase3RepositoryImpl @Inject constructor(
    private val dao: Phase3Dao,
    private val database: AniBasicDatabase,
    private val libraryRepository: LibraryRepository,
    private val animeRepository: AnimeRepository,
) : Phase3Repository {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    // ------------------------------------------------------------------ collections
    override fun observeCollections(): Flow<List<AnimeCollection>> =
        dao.observeCollections().map { rows -> rows.map { it.toDomain() } }

    override fun observeCollection(id: Long): Flow<AnimeCollection?> =
        dao.observeCollection(id).map { it?.toDomain() }

    override suspend fun createCollection(
        name: String,
        description: String,
        coverImageUrl: String?,
        accentColor: Long,
    ): Long {
        val cleanName = name.trim().take(80)
        if (cleanName.isEmpty()) return -1L
        val now = System.currentTimeMillis()
        return dao.insertCollection(
            CollectionEntity(
                name = cleanName,
                description = description.trim().take(400),
                coverImageUrl = coverImageUrl?.trim()?.takeIf { it.startsWith("https://") },
                accentColor = accentColor,
                createdAt = now,
                updatedAt = now,
                sortOrder = dao.maxCollectionSortOrder() + 1,
            ),
        )
    }

    override suspend fun updateCollection(
        id: Long,
        name: String,
        description: String,
        coverImageUrl: String?,
        accentColor: Long,
        isPublic: Boolean,
    ) {
        val existing = dao.getCollection(id)?.collection ?: return
        val cleanName = name.trim().take(80)
        if (cleanName.isEmpty()) return
        dao.updateCollection(
            existing.copy(
                name = cleanName,
                description = description.trim().take(400),
                coverImageUrl = coverImageUrl?.trim()?.takeIf { it.startsWith("https://") },
                accentColor = accentColor,
                isPublic = isPublic,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    /** Deletes only the collection and its membership rows; anime/cached titles and library entries stay. */
    override suspend fun deleteCollection(id: Long) {
        dao.deleteCollection(id)
    }

    override suspend fun addAnimeToCollection(collectionId: Long, anime: CollectionAnime): Boolean {
        val collection = dao.getCollection(collectionId)?.collection ?: return false
        val existing = dao.itemsFor(collectionId)
        if (existing.any { it.animeId == anime.animeId }) return false
        val nextPosition = (existing.maxOfOrNull { it.position } ?: -1) + 1
        val rowId = dao.insertCollectionItem(
            CollectionItemEntity(
                collectionId = collectionId,
                animeId = anime.animeId,
                position = nextPosition,
                addedAt = System.currentTimeMillis(),
                snapshotJson = json.encodeToString(CollectionAnime.serializer(), anime),
            ),
        )
        if (rowId != -1L) {
            dao.updateCollection(collection.copy(updatedAt = System.currentTimeMillis()))
            return true
        }
        return false
    }

    override suspend fun removeAnimeFromCollection(collectionId: Long, animeId: Long) {
        dao.deleteCollectionItem(collectionId, animeId)
        resequence(collectionId)
    }

    override suspend fun moveCollectionItem(collectionId: Long, animeId: Long, direction: Int) {
        if (direction == 0) return
        val items = dao.itemsFor(collectionId).toMutableList()
        val index = items.indexOfFirst { it.animeId == animeId }
        val target = index + direction
        if (index < 0 || target !in items.indices) return
        val moved = items.removeAt(index)
        items.add(target, moved)
        dao.updateCollectionItems(items.mapIndexed { position, item -> item.copy(position = position) })
    }

    private suspend fun resequence(collectionId: Long) {
        val items = dao.itemsFor(collectionId)
        dao.updateCollectionItems(items.mapIndexed { position, item -> item.copy(position = position) })
    }

    private fun CollectionWithItems.toDomain(): AnimeCollection = AnimeCollection(
        id = collection.id,
        name = collection.name,
        description = collection.description,
        coverImageUrl = collection.coverImageUrl,
        accentColor = collection.accentColor,
        isPublic = collection.isPublic,
        createdAt = collection.createdAt,
        updatedAt = collection.updatedAt,
        sortOrder = collection.sortOrder,
        items = items.sortedBy { it.position }.map { entity ->
            val decoded = runCatching {
                json.decodeFromString(CollectionAnime.serializer(), entity.snapshotJson)
            }.getOrNull() ?: CollectionAnime(animeId = entity.animeId, title = "Anime #${entity.animeId}")
            decoded.copy(animeId = entity.animeId)
        },
    )

    // ------------------------------------------------------------------ recommendation feedback / cache
    override fun observeFeedback(): Flow<Map<Long, RecommendationFeedbackAction>> =
        dao.observeRecommendationFeedback().map { rows ->
            rows.mapNotNull { row ->
                runCatching { RecommendationFeedbackAction.valueOf(row.action) }.getOrNull()?.let { row.animeId to it }
            }.toMap()
        }

    override suspend fun setFeedback(animeId: Long, animeKey: String, action: RecommendationFeedbackAction?) {
        if (action == null) {
            dao.deleteRecommendationFeedback(animeId)
        } else {
            dao.upsertRecommendationFeedback(
                RecommendationFeedbackEntity(
                    animeId = animeId,
                    animeKey = animeKey,
                    action = action.name,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    override suspend fun getRecommendationCache(key: String): List<CachedRecommendation> {
        val raw = dao.getRecommendationCache(key)?.payloadJson ?: return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(CachedRecommendation.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    override suspend fun saveRecommendationCache(key: String, recommendations: List<CachedRecommendation>) {
        dao.upsertRecommendationCache(
            RecommendationCacheEntity(
                cacheKey = key,
                payloadJson = json.encodeToString(ListSerializer(CachedRecommendation.serializer()), recommendations),
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    // ------------------------------------------------------------------ airing schedule cache
    override fun observeScheduleCache(): Flow<Map<Long, CachedSchedule>> =
        dao.observeScheduleCache().map { rows -> rows.associate { it.animeId to it.toDomain() } }

    override suspend fun saveSchedule(schedule: CachedSchedule) {
        dao.upsertScheduleCache(
            listOf(
                ScheduleCacheEntity(
                    animeId = schedule.animeId,
                    payloadJson = json.encodeToString(ListSerializer(CachedAiringEpisode.serializer()), schedule.episodes),
                    fetchedAt = schedule.fetchedAt,
                    status = schedule.state,
                ),
            ),
        )
    }

    /**
     * Refreshes schedules only for titles in the user's Watching list. AniList is the only provider
     * with a verified per-episode airing schedule in this app; titles without an AniList id are
     * stored as UNAVAILABLE instead of guessing dates. Network failure keeps earlier cached data.
     */
    override suspend fun refreshScheduleForWatching(
        fromEpochSeconds: Long,
        toEpochSeconds: Long,
    ): ScheduleRefreshResult {
        val watching = libraryRepository.observeLibrary(
            app.anibasic.android.domain.model.LibraryQuery(status = TrackingStatus.WATCHING),
        ).first()
        if (watching.isEmpty()) return ScheduleRefreshResult(0, 0, fromCache = false)
        var refreshed = 0
        var unavailable = 0
        val now = System.currentTimeMillis()

        // Fetch a few schedules at a time; writes below stay sequential in list order.
        val scheduleResults: Map<Long, AppResult<List<app.anibasic.android.domain.model.AiringEpisode>>> =
            coroutineScope {
                val permits = Semaphore(4)
                watching.mapNotNull { item ->
                    val anilistId = item.anime.anilistId ?: return@mapNotNull null
                    async {
                        val result = permits.withPermit {
                            animeRepository.airingSchedule(Provider.ANILIST, anilistId.toString())
                        }
                        item.anime.id to result
                    }
                }.awaitAll().toMap()
            }

        for (item in watching) {
            val animeId = item.anime.id
            if (item.anime.anilistId == null) {
                unavailable++
                if (dao.getScheduleCache(animeId) == null) {
                    saveSchedule(
                        CachedSchedule(
                            animeId = animeId,
                            state = ScheduleState.UNAVAILABLE.name,
                            fetchedAt = now,
                        ),
                    )
                }
                continue
            }
            when (val result = scheduleResults[animeId]) {
                null -> continue
                is AppResult.Success -> {
                    val inWindow = result.data
                        .filter { it.airingAtEpochSeconds in fromEpochSeconds..toEpochSeconds }
                        .map { CachedAiringEpisode(it.episode, it.airingAtEpochSeconds) }
                        .distinctBy { it.episode }
                        .sortedBy { it.airingAtEpochSeconds }
                    saveSchedule(
                        CachedSchedule(
                            animeId = animeId,
                            state = if (inWindow.isEmpty()) ScheduleState.EMPTY.name else ScheduleState.OK.name,
                            episodes = inWindow,
                            fetchedAt = now,
                        ),
                    )
                    refreshed++
                }
                is AppResult.Failure -> {
                    unavailable++
                    // Keep an existing schedule if we have one; otherwise record the unavailable state.
                    if (dao.getScheduleCache(animeId) == null) {
                        saveSchedule(
                            CachedSchedule(
                                animeId = animeId,
                                state = ScheduleState.UNAVAILABLE.name,
                                fetchedAt = now,
                            ),
                        )
                    }
                }
            }
        }
        return ScheduleRefreshResult(
            refreshed = refreshed,
            unavailable = unavailable,
            fromCache = false,
            message = null,
        )
    }

    private fun ScheduleCacheEntity.toDomain(): CachedSchedule {
        val episodes = runCatching {
            json.decodeFromString(ListSerializer(CachedAiringEpisode.serializer()), payloadJson)
        }.getOrDefault(emptyList())
        return CachedSchedule(animeId = animeId, state = status, episodes = episodes, fetchedAt = fetchedAt)
    }

    // ------------------------------------------------------------------ profile customisation
    override fun observeProfile(): Flow<ProfileCustomization> =
        dao.observeProfile().map { it?.toDomain() ?: ProfileCustomization() }

    override suspend fun getProfile(): ProfileCustomization =
        dao.getProfile()?.toDomain() ?: ProfileCustomization()

    override suspend fun saveProfile(profile: ProfileCustomization) {
        val clean = profile.copy(
            displayName = profile.displayName.trim().take(40),
            bio = profile.bio.trim().take(240),
            avatarUrl = profile.avatarUrl?.trim()?.takeIf { it.startsWith("https://") },
            bannerUrl = profile.bannerUrl?.trim()?.takeIf { it.startsWith("https://") },
            favouriteCharacter = profile.favouriteCharacter.trim().take(60),
            favouriteStudio = profile.favouriteStudio.trim().take(60),
            favouriteGenres = profile.favouriteGenres.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(8),
            favouriteAnimeIds = profile.favouriteAnimeIds.distinct().take(6),
            updatedAt = System.currentTimeMillis(),
        )
        dao.upsertProfile(
            ProfileCustomizationEntity(
                displayName = clean.displayName,
                bio = clean.bio,
                avatarUrl = clean.avatarUrl,
                bannerUrl = clean.bannerUrl,
                favouriteAnimeIds = clean.favouriteAnimeIds.joinToString(",") { it.toString() },
                favouriteGenres = clean.favouriteGenres,
                favouriteCharacter = clean.favouriteCharacter,
                favouriteStudio = clean.favouriteStudio,
                accentColor = clean.accentColor,
                themeMode = clean.themeMode.name,
                isPublic = clean.isPublic,
                showStats = clean.showStats,
                showCollections = clean.showCollections,
                updatedAt = clean.updatedAt,
            ),
        )
    }

    private fun ProfileCustomizationEntity.toDomain(): ProfileCustomization = ProfileCustomization(
        displayName = displayName,
        bio = bio,
        avatarUrl = avatarUrl,
        bannerUrl = bannerUrl,
        favouriteAnimeIds = favouriteAnimeIds.split(',').mapNotNull { it.trim().toLongOrNull() }.distinct(),
        favouriteGenres = favouriteGenres,
        favouriteCharacter = favouriteCharacter,
        favouriteStudio = favouriteStudio,
        accentColor = accentColor,
        themeMode = runCatching { ThemeMode.valueOf(themeMode) }.getOrDefault(ThemeMode.SYSTEM),
        isPublic = isPublic,
        showStats = showStats,
        showCollections = showCollections,
        updatedAt = updatedAt,
    )

    // ------------------------------------------------------------------ notification settings / log
    override fun observeNotificationSettings(): Flow<NotificationSettings> =
        dao.observeNotificationPreferences().map { it?.toDomain() ?: NotificationSettings() }

    override suspend fun getNotificationSettings(): NotificationSettings =
        dao.getNotificationPreferences()?.toDomain() ?: NotificationSettings()

    override suspend fun saveNotificationSettings(settings: NotificationSettings) {
        val clean = settings.copy(
            reminderMinutes = settings.reminderMinutes.coerceIn(5, 120),
            frequencyHours = settings.frequencyHours.coerceIn(1, 24),
            quietStartHour = settings.quietStartHour.coerceIn(0, 23),
            quietEndHour = settings.quietEndHour.coerceIn(0, 23),
            updatedAt = System.currentTimeMillis(),
        )
        dao.upsertNotificationPreferences(
            NotificationPreferencesEntity(
                masterEnabled = clean.masterEnabled,
                newEpisodeEnabled = clean.newEpisodeEnabled,
                upcomingReminderEnabled = clean.upcomingReminderEnabled,
                airingSoonEnabled = clean.airingSoonEnabled,
                newSeasonEnabled = clean.newSeasonEnabled,
                watchlistReminderEnabled = clean.watchlistReminderEnabled,
                recommendationsEnabled = clean.recommendationsEnabled,
                reminderMinutes = clean.reminderMinutes,
                frequencyHours = clean.frequencyHours,
                quietHoursEnabled = clean.quietHoursEnabled,
                quietStartHour = clean.quietStartHour,
                quietEndHour = clean.quietEndHour,
                selectedOnly = clean.selectedOnly,
                selectedAnimeIds = clean.selectedAnimeIds.sorted().joinToString(","),
                updatedAt = clean.updatedAt,
            ),
        )
    }

    private fun NotificationPreferencesEntity.toDomain(): NotificationSettings = NotificationSettings(
        masterEnabled = masterEnabled,
        newEpisodeEnabled = newEpisodeEnabled,
        upcomingReminderEnabled = upcomingReminderEnabled,
        airingSoonEnabled = airingSoonEnabled,
        newSeasonEnabled = newSeasonEnabled,
        watchlistReminderEnabled = watchlistReminderEnabled,
        recommendationsEnabled = recommendationsEnabled,
        reminderMinutes = reminderMinutes,
        frequencyHours = frequencyHours,
        quietHoursEnabled = quietHoursEnabled,
        quietStartHour = quietStartHour,
        quietEndHour = quietEndHour,
        selectedOnly = selectedOnly,
        selectedAnimeIds = selectedAnimeIds.split(',').mapNotNull { it.trim().toLongOrNull() }.toSet(),
        updatedAt = updatedAt,
    )

    override fun observeNotificationLog(): Flow<List<NotificationLog>> =
        dao.observeNotificationLog().map { rows -> rows.map { it.toDomain() } }

    override suspend fun recordNotification(
        dedupeKey: String,
        animeId: Long?,
        type: NotificationType,
        scheduledFor: Long,
        createdAt: Long,
    ): Boolean {
        if (dao.notificationLogCount(dedupeKey) > 0) return false
        val id = dao.insertNotificationLog(
            NotificationLogEntity(
                dedupeKey = dedupeKey,
                animeId = animeId,
                type = type.name,
                scheduledFor = scheduledFor,
                createdAt = createdAt,
            ),
        )
        return id != -1L
    }

    override suspend fun pruneNotificationLog(beforeEpochMillis: Long) {
        dao.pruneNotificationLog(beforeEpochMillis)
    }

    private fun NotificationLogEntity.toDomain(): NotificationLog = NotificationLog(
        dedupeKey = dedupeKey,
        animeId = animeId,
        type = type,
        scheduledFor = scheduledFor,
        createdAt = createdAt,
    )
}
