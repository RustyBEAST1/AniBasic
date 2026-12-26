package app.anibasic.android.data.remote.kitsu

import app.anibasic.android.data.remote.arr
import app.anibasic.android.data.remote.int
import app.anibasic.android.data.remote.obj
import app.anibasic.android.data.remote.objOrNull
import app.anibasic.android.data.remote.str
import app.anibasic.android.domain.model.AiringStatus
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeFormat
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.RemoteTrack
import app.anibasic.android.domain.model.TrackingStatus
import kotlinx.serialization.json.JsonObject
import java.time.Instant

internal object KitsuMapper {
    fun toAnime(resource: JsonObject, includedById: Map<String, JsonObject> = emptyMap()): Anime? {
        val id = resource.str("id") ?: return null
        val attrs = resource.obj("attributes") ?: return null
        val titles = attrs.obj("titles")
        val en = titles?.str("en")?.takeIf { it.isNotBlank() }
        val ja = titles?.str("ja_jp")?.takeIf { it.isNotBlank() }
        val romaji = titles?.str("en_jp")?.takeIf { it.isNotBlank() }
        val canonicalTitle = attrs.str("canonicalTitle")?.takeIf { it.isNotBlank() }
        // Prefer the romaji (en_jp) title for display, matching AniList/MAL. If romaji is missing,
        // avoid showing the native Japanese title when a canonical/English title exists.
        val displayTitle = romaji
            ?: canonicalTitle?.takeIf { !it.equals(ja, ignoreCase = true) }
            ?: en
            ?: canonicalTitle
            ?: ja
            ?: return null

        val posterObj = attrs.obj("posterImage")
        val posterUrl = posterObj?.str("original")
            ?: posterObj?.str("large")
            ?: posterObj?.str("medium")
        val coverUrl = posterObj?.str("large")
            ?: posterObj?.str("medium")
            ?: posterUrl
        val coverObj = attrs.obj("coverImage")
        val bannerUrl = coverObj?.str("original")
            ?: coverObj?.str("large")
            ?: coverObj?.str("small")

        val categoryIds = resource.obj("relationships")
            ?.obj("categories")
            ?.arr("data")
            ?.mapNotNull { it.objOrNull()?.str("id") }
            .orEmpty()
        val genres = categoryIds.mapNotNull { catId ->
            includedById["categories:$catId"]?.obj("attributes")?.str("title")
        }

        val startDate = attrs.str("startDate")
        val year = startDate?.take(4)?.toIntOrNull()
        val month = startDate?.drop(5)?.take(2)?.toIntOrNull()
        val season = month?.let(AnimeSeason::fromMonth) ?: AnimeSeason.UNKNOWN

        val rating100 = attrs.str("averageRating")?.toDoubleOrNull()
        val rating10 = rating100?.let { (it / 10.0).coerceIn(0.0, 10.0) }

        return Anime(
            kitsuId = id,
            title = displayTitle,
            englishTitle = en,
            japaneseTitle = ja,
            alternativeTitles = listOfNotNull(en, romaji, canonicalTitle, ja).distinct(),
            synopsis = attrs.str("synopsis") ?: attrs.str("description"),
            genres = genres,
            format = AnimeFormat.fromLabel(attrs.str("subtype")),
            releaseYear = year,
            season = season,
            episodeCount = attrs.int("episodeCount")?.takeIf { it > 0 },
            airingStatus = mapAiringStatus(attrs.str("status")),
            averageRating = rating10,
            coverImage = coverUrl,
            posterImage = posterUrl,
            bannerImage = bannerUrl,
            sourceProvider = Provider.KITSU,
            siteUrl = "https://kitsu.io/anime/$id",
        )
    }

    fun toRemoteTrack(resource: JsonObject, includedById: Map<String, JsonObject>): RemoteTrack? {
        val entryId = resource.str("id") ?: return null
        val attrs = resource.obj("attributes") ?: return null
        val animeId = resource.obj("relationships")
            ?.obj("anime")
            ?.obj("data")
            ?.str("id") ?: return null
        val animeResource = includedById["anime:$animeId"] ?: return null
        val anime = toAnime(animeResource, includedById) ?: return null

        val status = statusFromRemote(attrs.str("status"))
        val progress = attrs.int("progress") ?: 0
        val ratingTwenty = attrs.int("ratingTwenty")?.takeIf { it > 0 }
        val rating = ratingTwenty?.let { it / 2.0 }
        val notes = attrs.str("notes").orEmpty()
        val updatedAt = attrs.str("updatedAt")?.let {
            runCatching { Instant.parse(it).toEpochMilli() }.getOrNull()
        }

        return RemoteTrack(
            provider = Provider.KITSU,
            remoteAnimeId = animeId,
            remoteEntryId = entryId,
            anime = anime,
            status = status,
            progress = progress,
            rating = rating,
            isFavourite = false,
            startDate = null,
            finishDate = null,
            notes = notes,
            updatedAt = updatedAt,
        )
    }

    fun indexIncluded(response: JsonObject): Map<String, JsonObject> {
        val included = response.arr("included") ?: return emptyMap()
        return buildMap {
            for (el in included) {
                val obj = el.objOrNull() ?: continue
                val type = obj.str("type") ?: continue
                val id = obj.str("id") ?: continue
                put("$type:$id", obj)
            }
        }
    }

    fun statusToRemote(status: TrackingStatus): String = when (status) {
        TrackingStatus.WATCHING -> "current"
        TrackingStatus.COMPLETED -> "completed"
        TrackingStatus.PLANNING -> "planned"
        TrackingStatus.ON_HOLD -> "on_hold"
        TrackingStatus.DROPPED -> "dropped"
    }

    fun statusFromRemote(raw: String?): TrackingStatus = when (raw?.lowercase()) {
        "current" -> TrackingStatus.WATCHING
        "completed" -> TrackingStatus.COMPLETED
        "planned" -> TrackingStatus.PLANNING
        "on_hold" -> TrackingStatus.ON_HOLD
        "dropped" -> TrackingStatus.DROPPED
        else -> TrackingStatus.PLANNING
    }

    fun seasonToRemote(season: AnimeSeason): String = when (season) {
        AnimeSeason.WINTER -> "winter"
        AnimeSeason.SPRING -> "spring"
        AnimeSeason.SUMMER -> "summer"
        AnimeSeason.FALL -> "fall"
        AnimeSeason.UNKNOWN -> "spring"
    }

    private fun mapAiringStatus(raw: String?): AiringStatus = when (raw?.lowercase()) {
        "current" -> AiringStatus.AIRING
        "finished" -> AiringStatus.FINISHED
        "upcoming", "tba" -> AiringStatus.NOT_YET_AIRED
        else -> AiringStatus.UNKNOWN
    }
}
