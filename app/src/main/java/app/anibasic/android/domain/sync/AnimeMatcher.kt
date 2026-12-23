package app.anibasic.android.domain.sync

import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeFormat
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.RemoteTrack
import java.text.Normalizer

/**
 * Deterministic anime identity matching shared by sync planning and catalog cache deduplication.
 *
 * Resolution order:
 * 1. Provider/external IDs (a conflicting ID for the same provider vetoes any title match).
 * 2. Exact normalized primary titles, provided year/format do not conflict.
 * 3. Alternative-title overlap only when both release years are known/equal and another metadata
 *    signal (format, episode count or studio) corroborates the match.
 */
object AnimeMatcher {
    private val DIACRITICS = Regex("\\p{M}+")
    private val NON_TEXT = Regex("[^\\p{L}\\p{N}]+")

    fun matches(remote: RemoteTrack, local: Anime, provider: Provider): Boolean {
        if (sameProviderId(remote.remoteAnimeId, local.remoteId(provider))) return true
        val incoming = remote.anime ?: return false
        return matchesCatalog(incoming, local)
    }

    /** Cross-provider/catalog identity check used when caching incoming provider payloads. */
    fun matchesCatalog(first: Anime, second: Anime): Boolean {
        if (hasProviderIdConflict(first, second)) return false
        if (externalIdsOverlap(first, second)) return true
        return titlesMatch(first, second)
    }

    fun externalIdsOverlap(first: Anime, second: Anime): Boolean {
        if (hasProviderIdConflict(first, second)) return false
        if (first.anilistId != null && first.anilistId == second.anilistId) return true
        if (first.malId != null && first.malId == second.malId) return true
        if (!first.kitsuId.isNullOrBlank() && first.kitsuId == second.kitsuId) return true
        return false
    }

    /**
     * True when both rows carry the same provider's ID but with different values. Such rows are
     * distinct catalog entries even if their titles happen to collide.
     */
    fun hasProviderIdConflict(first: Anime, second: Anime): Boolean {
        if (first.anilistId != null && second.anilistId != null && first.anilistId != second.anilistId) return true
        if (first.malId != null && second.malId != null && first.malId != second.malId) return true
        if (!first.kitsuId.isNullOrBlank() && !second.kitsuId.isNullOrBlank() && first.kitsuId != second.kitsuId) return true
        return false
    }

    fun titlesMatch(first: Anime, second: Anime): Boolean =
        matchesPrimaryTitle(first, second) || matchesAliasTitle(first, second)

    /**
     * Ranking for deterministic candidate selection: exact primary-title matches beat corroborated
     * alias-only matches, which beat non-matches.
     */
    fun matchRank(first: Anime, second: Anime): Int = when {
        matchesPrimaryTitle(first, second) -> 0
        matchesAliasTitle(first, second) -> 1
        else -> 2
    }

    /**
     * Short alphanumeric needles used to fetch plausible title candidates from Room. Any two titles
     * that normalize to the same value share these token needles, so punctuation/case/diacritic
     * variants are still retrieved before exact comparison in code.
     */
    fun candidateTitleNeedles(anime: Anime): List<String> = anime.allTitles
        .map { title ->
            val tokens = normalizeTitleTokens(title)
                .split(' ')
                .filter { it.isNotBlank() }
            tokens
                .sortedWith(compareByDescending<String> { it.length }.thenBy { it })
                .firstOrNull()
                ?: title.trim().takeIf { it.isNotEmpty() }
        }
        .filterNotNull()
        .distinct()

    fun normalizeTitle(raw: String): String {
        val folded = Normalizer.normalize(raw, Normalizer.Form.NFKD)
            .replace(DIACRITICS, "")
            .lowercase()
            .replace("&", " and ")
        return folded.replace(NON_TEXT, "")
    }

    fun normalizeTitleTokens(raw: String): String {
        val folded = Normalizer.normalize(raw, Normalizer.Form.NFKD)
            .replace(DIACRITICS, "")
            .lowercase()
            .replace("&", " and ")
        return folded.replace(NON_TEXT, " ").trim()
    }

    private fun matchesPrimaryTitle(first: Anime, second: Anime): Boolean {
        if (!metadataCompatible(first, second)) return false
        val firstPrimary = normalizedPrimaryTitles(first)
        val secondPrimary = normalizedPrimaryTitles(second)
        return firstPrimary.any { it in secondPrimary }
    }

    private fun matchesAliasTitle(first: Anime, second: Anime): Boolean {
        if (!metadataCompatible(first, second)) return false
        // Alias-only matches must be anchored by a known, equal release year and a corroborating signal.
        val year = first.releaseYear
        if (year == null || year != second.releaseYear) return false
        if (!hasCorroboratingMetadata(first, second)) return false
        val firstTitles = normalizedAllTitles(first)
        val secondTitles = normalizedAllTitles(second)
        return firstTitles.any { it in secondTitles }
    }

    private fun metadataCompatible(first: Anime, second: Anime): Boolean {
        val firstYear = first.releaseYear
        val secondYear = second.releaseYear
        if (firstYear != null && secondYear != null && firstYear != secondYear) return false
        if (
            first.format != AnimeFormat.UNKNOWN &&
            second.format != AnimeFormat.UNKNOWN &&
            first.format != second.format
        ) {
            return false
        }
        return true
    }

    private fun hasCorroboratingMetadata(first: Anime, second: Anime): Boolean {
        if (first.format != AnimeFormat.UNKNOWN && first.format == second.format) return true
        if (first.episodeCount != null && first.episodeCount == second.episodeCount) return true
        val firstStudios = first.studios.map(::normalizeTitle).filter { it.isNotBlank() }.toSet()
        val secondStudios = second.studios.map(::normalizeTitle).filter { it.isNotBlank() }.toSet()
        return firstStudios.any { it in secondStudios }
    }

    private fun normalizedPrimaryTitles(anime: Anime): Set<String> =
        listOfNotNull(anime.title, anime.englishTitle, anime.japaneseTitle)
            .map(::normalizeTitle)
            .filter { it.isNotBlank() }
            .toSet()

    private fun normalizedAllTitles(anime: Anime): Set<String> =
        anime.allTitles.map(::normalizeTitle).filter { it.isNotBlank() }.toSet()

    private fun sameProviderId(first: String?, second: String?): Boolean =
        !first.isNullOrBlank() && !second.isNullOrBlank() && first == second
}
