package app.anibasic.android.domain.model

import kotlinx.serialization.Serializable
import java.util.Locale

/**
 * A provider-supplied relationship to another anime (Sequel, Prequel, Parent, Side Story,
 * Alternative, Movie, OVA/ONA summary, ...). Only real provider relationships are stored.
 */
@Serializable
data class RelatedAnime(
    val relationType: String,
    val anilistId: Int? = null,
    val malId: Int? = null,
    val title: String,
    val format: String? = null,
    val releaseYear: Int? = null,
    val episodeCount: Int? = null,
    /** 0..10 normalized, same scale as [Anime.averageRating]. */
    val averageRating: Double? = null,
    val posterImage: String? = null,
    val airingStatus: String? = null,
) {
    val relationLabel: String
        get() = relationType.split('_', ' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.lowercase().replaceFirstChar { it.uppercase() } }
            .ifBlank { "Related" }

    /** True when tapping this relation can be opened in AniBasic (currently AniList-backed cards). */
    val canOpen: Boolean get() = anilistId != null && anilistId > 0
}

@Serializable
data class ExternalLink(
    val site: String,
    val url: String,
    val type: String? = null,
)

@Serializable
data class VoiceActorCredit(
    val name: String,
    val language: String = "Japanese",
    val imageUrl: String? = null,
    /** Provider (AniList) staff id; enables the credit profile sheet. Null for old caches. */
    val remoteId: Int? = null,
)

@Serializable
data class CharacterCredit(
    val name: String,
    val role: String? = null,
    val imageUrl: String? = null,
    val voiceActors: List<VoiceActorCredit> = emptyList(),
    /** Provider (AniList) character id; enables the credit profile sheet. Null for old caches. */
    val remoteId: Int? = null,
)

@Serializable
data class StaffCredit(
    val name: String,
    val role: String,
    val imageUrl: String? = null,
    /** Provider (AniList) staff id; enables the credit profile sheet. Null for old caches. */
    val remoteId: Int? = null,
)

/**
 * A trailer attached by the provider (AniList `trailer { id site thumbnail }`). A YouTube-hosted
 * trailer is played through the public YouTube watch URL; nothing is scraped.
 */
@Serializable
data class TrailerInfo(
    val id: String? = null,
    val site: String? = null,
    val thumbnailUrl: String? = null,
) {
    val youtubeId: String? get() = id?.takeIf { it.isNotBlank() && site.equals("youtube", ignoreCase = true) }

    val watchUrl: String?
        get() = when {
            youtubeId != null -> "https://www.youtube.com/watch?v=$youtubeId"
            site.equals("youtube", ignoreCase = true) && !id.isNullOrBlank() -> "https://www.youtube.com/watch?v=$id"
            else -> null
        }

    /** Prefer the provider's thumbnail, otherwise YouTube's own public thumbnail for the video. */
    val previewImageUrl: String?
        get() = thumbnailUrl?.takeIf { it.isNotBlank() }
            ?: youtubeId?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }

    val isPlayable: Boolean get() = !watchUrl.isNullOrBlank()
}

/**
 * One real AniList ranking entry. Only displayed when the provider actually returns it; the app
 * never computes or estimates a position.
 */
@Serializable
data class AnimeRanking(
    val rank: Int,
    val type: String? = null,
    val format: String? = null,
    val year: Int? = null,
    val season: String? = null,
    val allTime: Boolean = false,
    val context: String? = null,
)

/** A UI-ready ranking/favourite chip derived only from provider-supplied numbers. */
data class RankingChip(
    val label: String,
    val description: String,
)

/**
 * Rich details fetched from the source provider alongside the core [Anime] metadata.
 * Persisted as JSON so the Details screen stays useful offline. Empty for providers that
 * do not expose these fields (MAL/Kitsu) — the UI hides sections instead of inventing data.
 */
@Serializable
data class AnimeDetailsExtras(
    val relations: List<RelatedAnime> = emptyList(),
    val characters: List<CharacterCredit> = emptyList(),
    val staff: List<StaffCredit> = emptyList(),
    val trailer: TrailerInfo? = null,
    val sourceMaterial: String? = null,
    val externalLinks: List<ExternalLink> = emptyList(),
    /** Studio name -> provider studio id, captured from the same query as [studios][Anime.studios]. */
    val studioIds: Map<String, Int> = emptyMap(),
    /** Provider-supplied ranking entries (seasonal, all-time, popularity). */
    val rankings: List<AnimeRanking> = emptyList(),
    /** Provider-supplied favourite count; null when the provider does not return it. */
    val favourites: Int? = null,
) {
    val isEmpty: Boolean
        get() = relations.isEmpty() && characters.isEmpty() && staff.isEmpty() &&
            trailer == null && sourceMaterial == null && externalLinks.isEmpty() &&
            rankings.isEmpty() && favourites == null

    /**
     * Builds compact chips from real provider fields only. A seasonal chip appears only when a
     * non-all-time RATED entry matches this title's own season/year (or when those are unknown);
     * a mismatched entry is omitted instead of being mislabelled.
     */
    fun rankingChips(
        releaseYear: Int?,
        season: AnimeSeason,
        limit: Int = 4,
    ): List<RankingChip> {
        val chips = mutableListOf<RankingChip>()
        fun add(label: String, description: String) {
            if (chips.none { it.label.equals(label, ignoreCase = true) }) {
                chips += RankingChip(label, description)
            }
        }

        val rated = rankings.filter { it.rank > 0 && it.type.equals("RATED", ignoreCase = true) }
        val seasonalCandidates = rated.filterNot { it.allTime }
        val seasonal = seasonalCandidates.firstOrNull { entry ->
            (entry.year == null || releaseYear == null || entry.year == releaseYear) &&
                (entry.season.isNullOrBlank() || season == AnimeSeason.UNKNOWN ||
                    entry.season.equals(season.name, ignoreCase = true))
        } ?: seasonalCandidates.minByOrNull { it.rank }?.takeIf {
            releaseYear == null && season == AnimeSeason.UNKNOWN
        }
        if (seasonal != null) {
            val seasonLabel = seasonal.season
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.lowercase()
                ?.replaceFirstChar { it.uppercase() }
                ?: season.takeIf { it != AnimeSeason.UNKNOWN }?.label
            val yearLabel = seasonal.year ?: releaseYear
            val scope = listOfNotNull(seasonLabel, yearLabel?.toString()).joinToString(" ")
            val label = if (scope.isNotEmpty()) "#${seasonal.rank} of $scope" else "#${seasonal.rank} Season Rank"
            val detail = if (scope.isNotEmpty()) {
                "Ranked #${seasonal.rank} in $scope on AniList"
            } else {
                "Ranked #${seasonal.rank} in the season ranking on AniList"
            }
            add(label, detail)
        }

        rated.filter { it.allTime }.minByOrNull { it.rank }?.let { entry ->
            add("#${entry.rank} Globally", "Ranked #${entry.rank} all-time on AniList")
        }

        rankings
            .filter { it.rank > 0 && it.type.equals("POPULARITY", ignoreCase = true) && it.allTime }
            .minByOrNull { it.rank }
            ?.let { entry ->
                add("#${entry.rank} Most Popular", "Ranked #${entry.rank} by popularity on AniList")
            }

        favourites?.takeIf { it > 0 }?.let { count ->
            add(
                "${String.format(Locale.US, "%,d", count)} Favourites",
                "$count AniList users marked this as a favourite",
            )
        }

        return chips.take(limit.coerceAtLeast(0))
    }

    /** Authors / original creators from staff roles. */
    val authors: List<StaffCredit>
        get() = staff.filter { credit ->
            val r = credit.role.lowercase()
            "original" in r || "story" in r || "creator" in r || "author" in r || "manga" in r || "novel" in r
        }

    val otherStaff: List<StaffCredit>
        get() = staff.filterNot { it in authors }

    fun mergeFrom(fresh: AnimeDetailsExtras): AnimeDetailsExtras = AnimeDetailsExtras(
        relations = fresh.relations.ifEmpty { relations },
        characters = fresh.characters.ifEmpty { characters },
        staff = fresh.staff.ifEmpty { staff },
        trailer = fresh.trailer ?: trailer,
        sourceMaterial = fresh.sourceMaterial ?: sourceMaterial,
        externalLinks = fresh.externalLinks.ifEmpty { externalLinks },
        studioIds = fresh.studioIds.ifEmpty { studioIds },
        rankings = fresh.rankings.ifEmpty { rankings },
        favourites = fresh.favourites ?: favourites,
    )
}

/** Provider credit types that can be opened in the credit profile sheet (AniList root queries). */
enum class CreditKind(val rootField: String) {
    STAFF("Staff"),
    STUDIO("Studio"),
    CHARACTER("Character"),
}

/** One work in a credit profile's top-works list, in the provider's own popularity order. */
@Serializable
data class CreditWork(
    val remoteId: Int,
    val title: String,
    val format: String? = null,
    val releaseYear: Int? = null,
    /** 0..10 normalized, same scale as [Anime.averageRating]. */
    val averageRating: Double? = null,
    val posterImage: String? = null,
    val siteUrl: String? = null,
) {
    val isOpenable: Boolean get() = remoteId > 0

    /** Converts to a [RelatedAnime] so the existing "open related title" flow can be reused. */
    fun asRelated(): RelatedAnime = RelatedAnime(
        relationType = "Credit",
        anilistId = remoteId,
        title = title,
        format = format,
        releaseYear = releaseYear,
        averageRating = averageRating,
        posterImage = posterImage,
    )
}

/** A character voiced by a staff member, as listed on the provider's staff profile. */
@Serializable
data class CreditCharacter(
    val remoteId: Int? = null,
    val name: String,
    val imageUrl: String? = null,
) {
    val isOpenable: Boolean get() = remoteId != null && remoteId > 0
}

/**
 * Provider-supplied profile for a staff member, studio or character: description, other works
 * (provider popularity order) and — for staff — voiced characters. Never assembled from guesses.
 */
@Serializable
data class CreditProfile(
    val kind: CreditKind,
    val remoteId: Int,
    val name: String = "",
    val description: String? = null,
    val occupations: List<String> = emptyList(),
    val topWorks: List<CreditWork> = emptyList(),
    val characters: List<CreditCharacter> = emptyList(),
) {
    val isEmpty: Boolean
        get() = name.isBlank() && description == null && occupations.isEmpty() &&
            topWorks.isEmpty() && characters.isEmpty()
}

/** Human label for AniList's MediaSource enum. */
fun mediaSourceLabel(raw: String?): String? = when (raw?.trim()?.uppercase()) {
    "ORIGINAL" -> "Original work"
    "MANGA" -> "Manga"
    "LIGHT_NOVEL" -> "Light novel"
    "NOVEL" -> "Novel"
    "VISUAL_NOVEL" -> "Visual novel"
    "VIDEO_GAME" -> "Video game"
    "OTHER" -> "Other"
    "DOUJINSHI" -> "Doujinshi"
    "ANIME" -> "Anime"
    "WEB_NOVEL" -> "Web novel"
    "LIVE_ACTION" -> "Live action"
    "GAME" -> "Game"
    "MUSIC" -> "Music"
    "MULTIMEDIA_PROJECT" -> "Multimedia project"
    "PICTURE_BOOK" -> "Picture book"
    else -> raw?.takeIf { it.isNotBlank() }
}
