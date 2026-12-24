package app.anibasic.android.data.repository

import androidx.room.withTransaction
import app.anibasic.android.core.AppError
import app.anibasic.android.core.AppResult
import app.anibasic.android.core.appCall
import app.anibasic.android.core.runSuspendCatching
import app.anibasic.android.domain.artwork.ArtworkPolicy
import app.anibasic.android.data.local.AniBasicDatabase
import app.anibasic.android.data.local.dao.AnimeDao
import app.anibasic.android.data.local.mapper.toDomain
import app.anibasic.android.data.local.mapper.toEntity
import app.anibasic.android.domain.model.AiringEpisode
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimePage
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.CreditKind
import app.anibasic.android.domain.model.CreditProfile
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.SearchFilters
import app.anibasic.android.domain.repository.AnimeRepository
import app.anibasic.android.domain.repository.ProviderDataSource
import app.anibasic.android.domain.sync.AnimeMatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnimeRepositoryImpl @Inject constructor(
    private val database: AniBasicDatabase,
    private val animeDao: AnimeDao,
    private val dataSources: Map<Provider, @JvmSuppressWildcards ProviderDataSource>,
) : AnimeRepository {

    private val cacheMutex = Mutex()

    private fun source(provider: Provider): ProviderDataSource =
        dataSources[provider] ?: error("Missing ProviderDataSource for $provider")

    override fun observeAnime(id: Long): Flow<Anime?> =
        animeDao.observeById(id).map { it?.toDomain() }

    override suspend fun getAnime(id: Long): Anime? =
        animeDao.getById(id)?.toDomain()

    override suspend fun getAnimeByIds(ids: List<Long>): List<Anime> {
        if (ids.isEmpty()) return emptyList()
        val byId = animeDao.getByIds(ids.distinct()).associateBy { it.id }
        return ids.mapNotNull { byId[it]?.toDomain() }
    }

    override suspend fun findLocalByProviderId(provider: Provider, remoteId: String): Anime? =
        when (provider) {
            Provider.ANILIST -> remoteId.toIntOrNull()?.let { animeDao.findByAniListId(it) }
            Provider.MYANIMELIST -> remoteId.toIntOrNull()?.let { animeDao.findByMalId(it) }
            Provider.KITSU -> animeDao.findByKitsuId(remoteId)
        }?.toDomain()

    override suspend fun search(query: String, provider: Provider, page: Int, perPage: Int): AppResult<AnimePage> =
        search(query, provider, page, perPage, SearchFilters())

    override suspend fun search(
        query: String,
        provider: Provider,
        page: Int,
        perPage: Int,
        filters: SearchFilters,
    ): AppResult<AnimePage> = appCall {
        val result = source(provider).search(query, page, perPage, filters.normalized())
        result.copy(items = cacheAll(result.items))
    }

    override suspend fun details(provider: Provider, remoteId: String): AppResult<Anime> =
        details(provider, remoteId, includeTrailers = true)

    override suspend fun details(provider: Provider, remoteId: String, includeTrailers: Boolean): AppResult<Anime> =
        appCall {
            val fetched = source(provider).details(remoteId, includeTrailers)
            cacheAnime(fetched)
        }

    override suspend fun refreshAnime(animeId: Long): AppResult<Anime> =
        refreshAnime(animeId, includeTrailers = true)

    override suspend fun refreshAnime(animeId: Long, includeTrailers: Boolean): AppResult<Anime> =
        appCall {
            val existing = animeDao.getById(animeId)?.toDomain()
                ?: throw app.anibasic.android.core.ProviderException(AppError.NotFound(detail = "Anime $animeId not found"))
            val providerOrder = listOf(
                existing.sourceProvider,
                Provider.ANILIST,
                Provider.MYANIMELIST,
                Provider.KITSU,
            ).distinct()

            var lastError: Throwable? = null
            for (provider in providerOrder) {
                val remoteId = existing.remoteId(provider) ?: continue
                val result = runSuspendCatching { source(provider).details(remoteId, includeTrailers) }
                if (result.isSuccess) {
                    return@appCall cacheAnime(result.getOrThrow().withLocalId(animeId))
                } else {
                    lastError = result.exceptionOrNull()
                }
            }
            if (lastError != null) throw lastError
            existing
        }

    override suspend fun trending(provider: Provider, page: Int, perPage: Int): AppResult<AnimePage> =
        appCall {
            val result = source(provider).trending(page, perPage)
            result.copy(items = cacheAll(result.items))
        }

    override suspend fun popular(provider: Provider, page: Int, perPage: Int): AppResult<AnimePage> =
        appCall {
            val result = source(provider).popular(page, perPage)
            result.copy(items = cacheAll(result.items))
        }

    override suspend fun seasonal(
        provider: Provider,
        year: Int,
        season: AnimeSeason,
        page: Int,
        perPage: Int,
    ): AppResult<AnimePage> = appCall {
        val result = source(provider).seasonal(year, season, page, perPage)
        result.copy(items = cacheAll(result.items))
    }

    override suspend fun genres(provider: Provider): AppResult<List<String>> =
        appCall { source(provider).genres() }

    override suspend fun tags(provider: Provider): AppResult<List<String>> =
        appCall { source(provider).tags() }

    // Credit profiles are ephemeral (never persisted) and always come from AniList, the only
    // provider whose extras carry staff/studio/character ids.
    override suspend fun creditProfile(kind: CreditKind, remoteId: Int): AppResult<CreditProfile> {
        if (remoteId <= 0) return AppResult.Failure(AppError.Validation("id", "Invalid credit identifier."))
        return appCall { source(Provider.ANILIST).creditProfile(kind, remoteId) }
    }

    override suspend fun airingSchedule(provider: Provider, remoteId: String): AppResult<List<AiringEpisode>> =
        appCall { source(provider).airingSchedule(remoteId) }

    suspend fun cacheAll(items: List<Anime>): List<Anime> {
        if (items.isEmpty()) return emptyList()
        return cacheMutex.withLock {
            database.withTransaction {
                items.map { cacheAnimeLocked(it) }
            }
        }
    }

    suspend fun cacheAnime(anime: Anime): Anime = cacheMutex.withLock {
        database.withTransaction {
            cacheAnimeLocked(anime)
        }
    }

    private suspend fun cacheAnimeLocked(anime: Anime): Anime {
        val existing = findExisting(anime)
        val incoming = if (existing != null) withoutConflictingProviderIds(existing, anime) else anime
        val merged = if (existing != null) mergeAnime(existing, incoming) else anime
        val now = System.currentTimeMillis()
        val entity = merged.copy(updatedAt = now).toEntity()
        val rowId = animeDao.upsert(entity)
        val finalId = if (entity.id != 0L) entity.id else rowId
        return merged.copy(id = finalId, updatedAt = now)
    }

    private suspend fun findExisting(anime: Anime): Anime? {
        if (anime.id != 0L) {
            animeDao.getById(anime.id)?.let { return it.toDomain() }
        }
        anime.anilistId?.let { animeDao.findByAniListId(it)?.let { found -> return found.toDomain() } }
        anime.malId?.let { animeDao.findByMalId(it)?.let { found -> return found.toDomain() } }
        anime.kitsuId?.takeIf { it.isNotBlank() }?.let { animeDao.findByKitsuId(it)?.let { found -> return found.toDomain() } }

        val candidates = linkedMapOf<Long, app.anibasic.android.data.local.entity.AnimeEntity>()
        for (needle in AnimeMatcher.candidateTitleNeedles(anime)) {
            animeDao.findByTitleNeedle(needle).forEach { entity -> candidates.putIfAbsent(entity.id, entity) }
        }
        return candidates.values
            .map { it.toDomain() }
            .filter { AnimeMatcher.matchesCatalog(it, anime) }
            .sortedWith(compareBy<Anime>({ AnimeMatcher.matchRank(anime, it) }, { it.id }))
            .firstOrNull()
    }

    /**
     * Prevents a merge from claiming a provider ID that already belongs to a different local row.
     * Shared IDs resolve to their owning row first; conflicting secondary IDs are left untouched.
     */
    private suspend fun withoutConflictingProviderIds(existing: Anime, incoming: Anime): Anime {
        var sanitized = incoming
        incoming.anilistId?.let { id ->
            val owner = animeDao.findByAniListId(id)
            if (owner != null && owner.id != existing.id) sanitized = sanitized.copy(anilistId = null)
        }
        incoming.malId?.let { id ->
            val owner = animeDao.findByMalId(id)
            if (owner != null && owner.id != existing.id) sanitized = sanitized.copy(malId = null)
        }
        incoming.kitsuId?.takeIf { it.isNotBlank() }?.let { id ->
            val owner = animeDao.findByKitsuId(id)
            if (owner != null && owner.id != existing.id) sanitized = sanitized.copy(kitsuId = null)
        }
        return sanitized
    }

    /** Posters come from AniList only, so a valid AniList image always wins over provider CDN art. */
    private fun preferAniListArtwork(incoming: String?, existing: String?): String? = when {
        incoming != null && ArtworkPolicy.isValidImageUrl(incoming) -> incoming
        existing != null && ArtworkPolicy.isValidImageUrl(existing) -> existing
        else -> incoming ?: existing
    }

    private fun mergeAnime(existing: Anime, incoming: Anime): Anime {
        val mergedTitle = incoming.title.ifBlank { existing.title }
        val normalizedMergedTitle = mergedTitle.trim().lowercase()
        val previousTitle = existing.title.trim().takeIf {
            it.isNotEmpty() && it.lowercase() != normalizedMergedTitle
        }
        val mergedAlternatives = buildList {
            addAll(existing.alternativeTitles)
            if (previousTitle != null) add(previousTitle)
            addAll(incoming.alternativeTitles)
        }.map { it.trim() }
            .filter { it.isNotEmpty() && it.lowercase() != normalizedMergedTitle }
            .distinctBy { it.lowercase() }
        return existing.copy(
            anilistId = incoming.anilistId ?: existing.anilistId,
            malId = incoming.malId ?: existing.malId,
            kitsuId = incoming.kitsuId ?: existing.kitsuId,
            imdbId = incoming.imdbId ?: existing.imdbId,
            title = mergedTitle,
            englishTitle = incoming.englishTitle ?: existing.englishTitle,
            japaneseTitle = incoming.japaneseTitle ?: existing.japaneseTitle,
            alternativeTitles = mergedAlternatives,
            synopsis = incoming.synopsis ?: existing.synopsis,
            genres = incoming.genres.ifEmpty { existing.genres },
            tags = incoming.tags.ifEmpty { existing.tags },
            format = if (incoming.format != app.anibasic.android.domain.model.AnimeFormat.UNKNOWN) incoming.format else existing.format,
            releaseYear = incoming.releaseYear ?: existing.releaseYear,
            season = if (incoming.season != AnimeSeason.UNKNOWN) incoming.season else existing.season,
            episodeCount = incoming.episodeCount ?: existing.episodeCount,
            airingStatus = if (incoming.airingStatus != app.anibasic.android.domain.model.AiringStatus.UNKNOWN) incoming.airingStatus else existing.airingStatus,
            studios = incoming.studios.ifEmpty { existing.studios },
            averageRating = incoming.averageRating ?: existing.averageRating,
            coverImage = preferAniListArtwork(incoming.coverImage, existing.coverImage),
            posterImage = preferAniListArtwork(incoming.posterImage, existing.posterImage),
            bannerImage = incoming.bannerImage ?: existing.bannerImage,
            siteUrl = incoming.siteUrl ?: existing.siteUrl,
            // Keep cached relations/credits/trailer when a lighter provider payload arrives.
            extras = existing.extras.mergeFrom(incoming.extras),
        )
    }
}
