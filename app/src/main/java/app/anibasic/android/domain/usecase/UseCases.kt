package app.anibasic.android.domain.usecase

import app.anibasic.android.core.AppResult
import app.anibasic.android.domain.artwork.ResolvedArtwork
import app.anibasic.android.domain.model.AnimePage
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.ConflictResolution
import app.anibasic.android.domain.model.LibraryEntry
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.SearchFilters
import app.anibasic.android.domain.model.SyncOutcome
import app.anibasic.android.domain.model.SyncTrigger
import app.anibasic.android.domain.repository.AnimeRepository
import app.anibasic.android.domain.repository.ArtworkRepository
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.repository.SyncRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class SearchAnimeUseCase(private val repository: AnimeRepository) {
    suspend operator fun invoke(
        query: String,
        provider: Provider,
        page: Int = 1,
        filters: SearchFilters = SearchFilters.Default,
    ): AppResult<AnimePage> {
        val trimmed = query.trim()
        val normalized = filters.normalized()
        if (trimmed.isEmpty() && !normalized.isActive) {
            return AppResult.Failure(app.anibasic.android.core.AppError.Validation("query", "Enter a title to search for."))
        }
        return repository.search(trimmed, provider, page, 20, normalized)
    }
}

data class DiscoveryFeed(
    val provider: Provider,
    val season: AnimeSeason,
    val year: Int,
    val trending: AppResult<AnimePage>,
    val popular: AppResult<AnimePage>,
    val seasonal: AppResult<AnimePage>,
)

class GetHomeFeedUseCase(private val repository: AnimeRepository) {
    suspend operator fun invoke(provider: Provider, year: Int, season: AnimeSeason): DiscoveryFeed = coroutineScope {
        // The three feeds are independent; fetch them together so Discover waits for the slowest
        // request rather than the sum of all three.
        val trending = async { repository.trending(provider) }
        val popular = async { repository.popular(provider) }
        val seasonal = async { repository.seasonal(provider, year, season) }
        DiscoveryFeed(
            provider = provider,
            season = season,
            year = year,
            trending = trending.await(),
            popular = popular.await(),
            seasonal = seasonal.await(),
        )
    }
}

class ObserveLibraryUseCase(private val repository: LibraryRepository) {
    operator fun invoke(query: LibraryQuery): Flow<List<LibraryItem>> = repository.observeLibrary(query)
}

class AddToLibraryUseCase(private val repository: LibraryRepository) {
    suspend operator fun invoke(anime: app.anibasic.android.domain.model.Anime, status: app.anibasic.android.domain.model.TrackingStatus): AppResult<LibraryEntry> =
        repository.addAnime(anime, status)
}

class UpdateEpisodeProgressUseCase(private val repository: LibraryRepository) {
    suspend operator fun invoke(animeId: Long, episode: Int): AppResult<LibraryEntry> = repository.setProgress(animeId, episode)
    suspend fun increment(animeId: Long): AppResult<LibraryEntry> = repository.incrementEpisode(animeId)
    suspend fun decrement(animeId: Long): AppResult<LibraryEntry> = repository.decrementEpisode(animeId)
}

class ResolveArtworkUseCase(private val repository: ArtworkRepository) {
    suspend operator fun invoke(animeId: Long, forceRefresh: Boolean = false): AppResult<ResolvedArtwork> = repository.resolve(animeId, forceRefresh)
}

class SyncProviderUseCase(private val repository: SyncRepository) {
    suspend operator fun invoke(provider: Provider? = null, trigger: SyncTrigger = SyncTrigger.MANUAL): AppResult<SyncOutcome> =
        repository.sync(provider, trigger)
}

class ResolveSyncConflictUseCase(private val repository: SyncRepository) {
    suspend operator fun invoke(conflictId: Long, resolution: ConflictResolution): AppResult<Unit> =
        repository.resolveConflict(conflictId, resolution)
}