package app.anibasic.android.domain.repository

import app.anibasic.android.core.AppError
import app.anibasic.android.core.AppResult
import app.anibasic.android.core.ProviderException
import app.anibasic.android.domain.model.AiringEpisode
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimePage
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.CreditKind
import app.anibasic.android.domain.model.CreditProfile
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.SearchFilters
import kotlinx.coroutines.flow.Flow

interface AnimeRepository {
    fun observeAnime(animeId: Long): Flow<Anime?>
    suspend fun getAnime(animeId: Long): Anime?
    /** Batch local lookup; default keeps simple test fakes working. */
    suspend fun getAnimeByIds(ids: List<Long>): List<Anime> = ids.mapNotNull { getAnime(it) }
    suspend fun findLocalByProviderId(provider: Provider, remoteId: String): Anime?

    suspend fun search(query: String, provider: Provider, page: Int = 1, perPage: Int = 20): AppResult<AnimePage>
    /** Filtered search; providers without server-side filters fall back to plain search. */
    suspend fun search(query: String, provider: Provider, page: Int, perPage: Int, filters: SearchFilters): AppResult<AnimePage> =
        search(query, provider, page, perPage)
    suspend fun details(provider: Provider, remoteId: String): AppResult<Anime>
    /** Details fetch that can omit trailer metadata when the viewer has turned trailers off. */
    suspend fun details(provider: Provider, remoteId: String, includeTrailers: Boolean): AppResult<Anime> =
        details(provider, remoteId)
    /** Refreshes a cached anime from its source provider, preserving its local ID and tracking entries. */
    suspend fun refreshAnime(animeId: Long): AppResult<Anime>
    /** Refresh that can omit trailer metadata when the viewer has turned trailers off. */
    suspend fun refreshAnime(animeId: Long, includeTrailers: Boolean): AppResult<Anime> =
        refreshAnime(animeId)
    suspend fun trending(provider: Provider, page: Int = 1, perPage: Int = 20): AppResult<AnimePage>
    suspend fun popular(provider: Provider, page: Int = 1, perPage: Int = 20): AppResult<AnimePage>
    suspend fun seasonal(
        provider: Provider,
        year: Int,
        season: AnimeSeason,
        page: Int = 1,
        perPage: Int = 20,
    ): AppResult<AnimePage>
    suspend fun genres(provider: Provider): AppResult<List<String>>
    suspend fun tags(provider: Provider): AppResult<List<String>>

    /**
     * Profile for a credit opened from the details sheet: provider description, top works in
     * provider order and (for staff) voiced characters. Providers without credit profiles fail
     * gracefully instead of inventing data.
     */
    suspend fun creditProfile(kind: CreditKind, remoteId: Int): AppResult<CreditProfile> =
        AppResult.Failure(AppError.Configuration(detail = "Credit details are not available for this provider."))

    /** Airing episodes reported by the provider. Never synthesised when the provider has no schedule. */
    suspend fun airingSchedule(provider: Provider, remoteId: String): AppResult<List<AiringEpisode>> =
        AppResult.Failure(AppError.Configuration(detail = "Airing schedules are not available for this provider."))
}

/** A provider-specific catalog client. Implementations translate DTOs into unified [Anime] models. */
interface ProviderDataSource {
    val provider: Provider
    suspend fun search(query: String, page: Int, perPage: Int): AnimePage
    /** Filtered search overload. Default ignores filters (used by MAL/Kitsu and test fakes). */
    suspend fun search(query: String, page: Int, perPage: Int, filters: SearchFilters): AnimePage =
        search(query, page, perPage)
    suspend fun details(remoteId: String): Anime
    /** Details fetch that skips trailer metadata when [includeTrailers] is false. */
    suspend fun details(remoteId: String, includeTrailers: Boolean): Anime = details(remoteId)
    suspend fun trending(page: Int, perPage: Int): AnimePage
    suspend fun popular(page: Int, perPage: Int): AnimePage
    suspend fun seasonal(year: Int, season: AnimeSeason, page: Int, perPage: Int): AnimePage
    suspend fun genres(): List<String>
    suspend fun tags(): List<String>
    /** Provider profile for a staff/studio/character credit; unsupported unless overridden. */
    suspend fun creditProfile(kind: CreditKind, remoteId: Int): CreditProfile =
        throw ProviderException(AppError.Configuration(provider, "Credit details are not available for this provider."))
    /** Provider airing schedule for one title, or an empty list when it has none. */
    suspend fun airingSchedule(remoteId: String): List<AiringEpisode> =
        throw ProviderException(AppError.Configuration(provider, "Airing schedules are not available for this provider."))
}