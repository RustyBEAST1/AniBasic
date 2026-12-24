package app.anibasic.android.data.repository

import app.anibasic.android.data.local.dao.AnimeDao
import app.anibasic.android.data.remote.anilist.AniListRemoteDataSource
import app.anibasic.android.domain.artwork.ArtworkPolicy
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.Provider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth for poster artwork. Posters come from AniList only: AniList titles reuse
 * their own cover, while MAL/Kitsu titles are matched to their AniList cover by AniList id, MAL id
 * or title. Resolved URLs are cached in memory and persisted on the cached anime row so posters
 * keep working offline once resolved.
 */
@Singleton
class AniListPosterRepository @Inject constructor(
    private val aniList: AniListRemoteDataSource,
    private val animeDao: AnimeDao,
) {
    private val cache = ConcurrentHashMap<String, String>()
    private val inFlight = ConcurrentHashMap<String, CompletableDeferred<String?>>()

    /** Returns a valid AniList poster URL for [anime], or null when AniList has no match. */
    suspend fun resolvePoster(anime: Anime): String? {
        existingAniListPoster(anime)?.let { return it }
        val key = cacheKey(anime)
        cache[key]?.let { return it }

        val deferred = CompletableDeferred<String?>()
        inFlight.putIfAbsent(key, deferred)?.let { existing ->
            return existing.await()
        }
        return try {
            val resolved = existingAniListPoster(anime) ?: lookup(anime)
            if (resolved != null) {
                cache[key] = resolved
                persist(anime, resolved)
            }
            deferred.complete(resolved)
            resolved
        } catch (e: CancellationException) {
            deferred.complete(null)
            throw e
        } catch (_: Throwable) {
            // Transient failures are not cached so a later composition can retry.
            deferred.complete(null)
            null
        } finally {
            inFlight.remove(key, deferred)
        }
    }

    private suspend fun lookup(anime: Anime): String? = runCatching {
        aniList.coverImageUrl(
            anilistId = anime.anilistId,
            malId = anime.malId,
            titles = buildList {
                add(anime.title)
                anime.englishTitle?.let(::add)
                anime.japaneseTitle?.let(::add)
                addAll(anime.alternativeTitles)
            },
        )
    }.getOrNull()

    private fun existingAniListPoster(anime: Anime): String? =
        listOfNotNull(anime.coverImage, anime.posterImage).firstOrNull(ArtworkPolicy::isValidImageUrl)

    private suspend fun persist(anime: Anime, url: String) {
        if (anime.id == 0L || anime.sourceProvider == Provider.ANILIST) return
        if (existingAniListPoster(anime) == url) return
        runCatching { animeDao.updatePosterArtwork(anime.id, url) }
    }

    private fun cacheKey(anime: Anime): String = when {
        anime.anilistId != null -> "anilist:${anime.anilistId}"
        anime.malId != null -> "mal:${anime.malId}"
        anime.kitsuId != null -> "kitsu:${anime.kitsuId}"
        else -> "title:${anime.preferredTitle.lowercase()}"
    }
}
