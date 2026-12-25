package app.anibasic.android.ui.screens.details

import app.anibasic.android.domain.model.AiringStatus
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeRanking
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.CharacterCredit
import app.anibasic.android.domain.model.RelatedAnime
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.ui.components.formatRating

const val DETAILS_SYNOPSIS_EMPTY = "No synopsis was provided by the catalog for this title."
const val DETAILS_ERROR_FALLBACK = "This title isn't available right now."
const val DETAILS_TRAILER_SUBTITLE = "Plays inside AniBasic through YouTube's official embedded player."
const val DETAILS_SYNOPSIS_HEADING = "Synopsis"
const val DETAILS_TAGS_HEADING = "Tags"

/** Provider-labelled score block for the Details hero. Built only from real catalog fields. */
data class DetailsScore(
    val value: String,
    val sourceLabel: String,
    val rankLabel: String?,
    val description: String,
)

/** A compact supporting chip under the Details hero. */
enum class DetailsMetaKind { STATUS, STUDIO, GENRE }

data class DetailsMetaChip(
    val label: String,
    val description: String,
    val kind: DetailsMetaKind,
)

/** One label/value row in the Details facts card. */
data class DetailsFact(
    val label: String,
    val value: String,
)

private val JapaneseScript =
    Regex("[\\u3040-\\u30FF\\u31F0-\\u31FF\\u3400-\\u4DBF\\u4E00-\\u9FFF\\uF900-\\uFAFF]")

/** Kana, kanji and related CJK blocks used by native Japanese titles. */
internal fun String.containsJapaneseScript(): Boolean = JapaneseScript.containsMatchIn(this)

/**
 * Best non-Japanese alternate title that is not the current display title. English titles are
 * preferred, then provider alternative titles, so the hero never repeats the main title or shows
 * a native Japanese title under an English heading.
 */
fun detailsAlternateTitle(anime: Anime): String? =
    (listOfNotNull(anime.englishTitle) + anime.alternativeTitles)
        .map { it.trim() }
        .firstOrNull { candidate ->
            candidate.isNotEmpty() &&
                !candidate.equals(anime.preferredTitle, ignoreCase = true) &&
                !candidate.containsJapaneseScript()
        }

/**
 * Uppercase hero eyebrow: season/year plus episode count, or the format when those are absent.
 * Every segment comes from the catalog; unknown values are omitted instead of guessed.
 */
fun detailsHeroEyebrow(anime: Anime): String? {
    val parts = buildList {
        when {
            anime.season != AnimeSeason.UNKNOWN -> add(
                listOfNotNull(
                    anime.season.label.uppercase(),
                    anime.releaseYear?.toString(),
                ).joinToString(" "),
            )
            anime.releaseYear != null -> add(anime.releaseYear.toString())
        }
        anime.episodeCount?.let { count ->
            add("$count ${if (count == 1) "EP" else "EPS"}")
        }
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" \u00B7 ")
        ?: anime.format.takeIf { it.label != "Unknown" }?.label?.uppercase()
}

/** Smallest provider-supplied all-time RATED rank, or null when the catalog did not return one. */
fun detailsGlobalRank(rankings: List<AnimeRanking>): Int? =
    rankings
        .filter { it.rank > 0 && it.type.equals("RATED", ignoreCase = true) && it.allTime }
        .minByOrNull { it.rank }
        ?.rank

/** Score block data for the Details hero, labelled with the provider that supplied the rating. */
fun detailsScore(anime: Anime): DetailsScore? {
    val rating = anime.averageRating ?: return null
    val value = formatRating(rating)
    val source = anime.sourceProvider.displayName
    val rank = detailsGlobalRank(anime.extras.rankings)
    return DetailsScore(
        value = value,
        sourceLabel = source,
        rankLabel = rank?.let { "Global #$it" },
        description = buildString {
            append("Rated $value out of 10 by $source")
            if (rank != null) append(", global rank $rank")
        },
    )
}

/**
 * Supporting chips shown under the hero: airing status, first real studio and first real genre.
 * The score lives in its own block and season/year/episodes in the eyebrow, so they are not repeated.
 */
fun detailsMetaChips(anime: Anime): List<DetailsMetaChip> = buildList {
    if (anime.airingStatus != AiringStatus.UNKNOWN) {
        add(
            DetailsMetaChip(
                label = anime.airingStatus.label,
                description = anime.airingStatus.label,
                kind = DetailsMetaKind.STATUS,
            ),
        )
    }
    anime.studios.map { it.trim() }.firstOrNull { it.isNotEmpty() }?.let { studio ->
        add(
            DetailsMetaChip(
                label = studio,
                description = "Studio: $studio",
                kind = DetailsMetaKind.STUDIO,
            ),
        )
    }
    anime.genres.map { it.trim() }.firstOrNull { it.isNotEmpty() }?.let { genre ->
        add(
            DetailsMetaChip(
                label = genre,
                description = "Genre: $genre",
                kind = DetailsMetaKind.GENRE,
            ),
        )
    }
}

/** Real genres followed by provider tags, trimmed, blank-free and de-duplicated in order. */
fun detailsTagList(genres: List<String>, tags: List<String>): List<String> =
    (genres + tags)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }

/** Tags visible in the collapsed (first five) or expanded state. */
fun detailsVisibleTags(
    tags: List<String>,
    expanded: Boolean,
    collapsedCount: Int = 5,
): List<String> {
    val limit = collapsedCount.coerceAtLeast(0)
    return if (expanded) tags else tags.take(limit)
}

/** Label for the tag section toggle, or null when every tag already fits. */
fun detailsTagToggleLabel(
    totalTags: Int,
    expanded: Boolean,
    collapsedCount: Int = 5,
): String? = when {
    totalTags <= collapsedCount.coerceAtLeast(0) -> null
    expanded -> "Show less"
    else -> "Show more"
}

/** True when the catalog supplied at least one credit group worth showing. */
fun detailsHasCredits(anime: Anime): Boolean =
    anime.extras.staff.isNotEmpty() || anime.extras.characters.isNotEmpty() || anime.studios.isNotEmpty()

/** Stable short explanation for each real tracking status. */
fun detailsStatusHint(status: TrackingStatus): String = when (status) {
    TrackingStatus.WATCHING -> "Watching it now"
    TrackingStatus.COMPLETED -> "Finished the whole thing"
    TrackingStatus.PLANNING -> "Saved to watch later"
    TrackingStatus.ON_HOLD -> "Paused for now"
    TrackingStatus.DROPPED -> "Stopped watching"
}

/** Real metadata rows for the Details facts card. Absent optional fields are omitted. */
fun detailsFacts(anime: Anime): List<DetailsFact> = buildList {
    if (anime.format.label != "Unknown") add(DetailsFact("Format", anime.format.label))
    add(DetailsFact("Episodes", anime.episodeCount?.toString() ?: "Unknown / ongoing"))
    if (anime.airingStatus != AiringStatus.UNKNOWN) add(DetailsFact("Status", anime.airingStatus.label))
    val seasonLabel = buildList {
        if (anime.season != AnimeSeason.UNKNOWN) add(anime.season.label)
        anime.releaseYear?.let { add(it.toString()) }
    }.joinToString(" ")
    if (seasonLabel.isNotEmpty()) add(DetailsFact("Season", seasonLabel))
    if (anime.studios.isNotEmpty()) add(DetailsFact("Studio", anime.studios.joinToString(", ")))
    anime.extras.sourceMaterial?.takeIf { it.isNotBlank() }?.let { add(DetailsFact("Source", it)) }
    if (anime.genres.isNotEmpty()) add(DetailsFact("Genres", anime.genres.joinToString(", ")))
    if (anime.tags.isNotEmpty()) add(DetailsFact("Themes", anime.tags.take(6).joinToString(", ")))
    anime.imdbId?.let { add(DetailsFact("IMDb", it)) }
    add(DetailsFact("Catalog", anime.sourceProvider.displayName))
}

/** Stable lazy-rail key for a relation row; mirrors the catalog identity used by the Details rail. */
fun detailsRelatedKey(index: Int, related: RelatedAnime): String =
    "rel_${index}_${related.anilistId ?: related.title.hashCode()}"

/** Stable lazy-rail key for a character card. */
fun detailsCharacterKey(index: Int, character: CharacterCredit): String =
    "char_${index}_${character.name}"
