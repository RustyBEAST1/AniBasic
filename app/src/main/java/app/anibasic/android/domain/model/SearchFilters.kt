package app.anibasic.android.domain.model

/** Sort orders exposed by the Search filter sheet. `anilistSort` is fed to AniList's MediaSort enum. */
enum class SearchSort(val label: String, val anilistSort: String) {
    RELEVANCE("Best match", "SEARCH_MATCH"),
    POPULARITY("Most popular", "POPULARITY_DESC"),
    RATING("Highest rated", "SCORE_DESC"),
    NEWEST("Newest", "START_DATE_DESC"),
    TITLE("Title A-Z", "TITLE_ROMAJI"),
}

/**
 * Provider-neutral search filters. Providers that cannot apply a field server-side simply
 * ignore it; AniList applies every field in the GraphQL query.
 */
data class SearchFilters(
    val genres: Set<String> = emptySet(),
    val year: Int? = null,
    val season: AnimeSeason? = null,
    val format: AnimeFormat? = null,
    val airingStatus: AiringStatus? = null,
    /** Minimum average rating on the 0..10 scale (e.g. 7.5). */
    val minRating: Double? = null,
    val sort: SearchSort = SearchSort.RELEVANCE,
) {
    val activeCount: Int
        get() = listOfNotNull(
            genres.takeIf { it.isNotEmpty() },
            year,
            season?.takeIf { it != AnimeSeason.UNKNOWN },
            format?.takeIf { it != AnimeFormat.UNKNOWN },
            airingStatus?.takeIf { it != AiringStatus.UNKNOWN },
            minRating,
            sort.takeIf { it != SearchSort.RELEVANCE },
        ).size

    val isActive: Boolean get() = activeCount > 0

    fun toggleGenre(genre: String): SearchFilters {
        val next = if (genres.any { it.equals(genre, ignoreCase = true) }) {
            genres.filterNot { it.equals(genre, ignoreCase = true) }.toSet()
        } else {
            genres + genre
        }
        return copy(genres = next)
    }

    fun normalized(): SearchFilters = copy(
        season = season?.takeIf { it != AnimeSeason.UNKNOWN },
        format = format?.takeIf { it != AnimeFormat.UNKNOWN },
        airingStatus = airingStatus?.takeIf { it != AiringStatus.UNKNOWN },
        minRating = minRating?.takeIf { it > 0.0 },
        year = year?.takeIf { it in 1917..2100 },
        genres = genres.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
    )

    companion object {
        val Default = SearchFilters()

        /** Years offered in the filter sheet, newest first. */
        val selectableYears: List<Int>
            get() = ((java.time.Year.now().value + 1) downTo 1940).toList()

        val selectableRatings: List<Double> = listOf(9.0, 8.0, 7.0, 6.0, 5.0)
    }
}
