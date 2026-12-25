package app.anibasic.android.ui.screens.search

import app.anibasic.android.domain.model.AiringStatus
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeFormat
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.SearchFilters
import app.anibasic.android.domain.model.SearchSort
import java.util.Locale

/** One removable active-filter chip rendered in the Search header. */
data class ActiveSearchFilter(val id: String, val label: String)

enum class SearchBrowseCategoryKind {
    TOP_RATED,
    SEASONAL_AIRING,
    POPULAR_MOVIES,
    UPCOMING,
}

/** A real filter preset shown as a compact shortcut in Search's idle state. */
data class SearchBrowseCategory(
    val kind: SearchBrowseCategoryKind,
    val label: String,
    val subtitle: String,
    val filters: SearchFilters,
)

const val SEARCH_TITLE = "Search"
const val SEARCH_SUBTITLE = "Search titles across AniList, MyAnimeList and Kitsu."
const val SEARCH_FIELD_HINT = "Search anime titles\u2026"
const val SEARCH_IDLE_HINT = "Type at least two letters to search titles, or pick a category or genre below."
const val SEARCH_SHORT_QUERY_HINT = "Keep typing \u2014 searches begin at two characters."

val QUICK_FILTER_GENRES: List<String> = listOf("Action", "Romance", "Drama", "Sci-Fi", "Comedy", "Fantasy")

private const val FILTER_ID_YEAR = "year"
private const val FILTER_ID_SEASON = "season"
private const val FILTER_ID_FORMAT = "format"
private const val FILTER_ID_AIRING = "airing"
private const val FILTER_ID_RATING = "rating"
private const val FILTER_ID_SORT = "sort"
private const val FILTER_ID_GENRE_PREFIX = "genre:"

private fun formatOneDecimal(value: Double): String = String.format(Locale.US, "%.1f", value)

/** Human-readable, individually removable chips for every active [SearchFilters] field. */
fun activeSearchFilters(filters: SearchFilters): List<ActiveSearchFilter> = buildList {
    filters.genres.sorted().forEach { genre ->
        add(
            ActiveSearchFilter(
                id = FILTER_ID_GENRE_PREFIX + genre.lowercase(Locale.US),
                label = genre,
            ),
        )
    }
    filters.year?.let { add(ActiveSearchFilter(FILTER_ID_YEAR, it.toString())) }
    filters.season?.takeIf { it != AnimeSeason.UNKNOWN }?.let {
        add(ActiveSearchFilter(FILTER_ID_SEASON, it.label))
    }
    filters.format?.takeIf { it != AnimeFormat.UNKNOWN }?.let {
        add(ActiveSearchFilter(FILTER_ID_FORMAT, it.label))
    }
    filters.airingStatus?.takeIf { it != AiringStatus.UNKNOWN }?.let {
        add(ActiveSearchFilter(FILTER_ID_AIRING, it.label))
    }
    filters.minRating?.let {
        add(ActiveSearchFilter(FILTER_ID_RATING, formatOneDecimal(it) + "+ rating"))
    }
    filters.sort.takeIf { it != SearchSort.RELEVANCE }?.let {
        add(ActiveSearchFilter(FILTER_ID_SORT, "Sort: " + it.label))
    }
}

/** Removes exactly one active filter field, keeping every other selected filter intact. */
fun SearchFilters.withoutActiveFilter(id: String): SearchFilters {
    val next = when {
        id.startsWith(FILTER_ID_GENRE_PREFIX) -> {
            val genre = id.removePrefix(FILTER_ID_GENRE_PREFIX)
            copy(genres = genres.filterNot { it.equals(genre, ignoreCase = true) }.toSet())
        }
        id == FILTER_ID_YEAR -> copy(year = null)
        id == FILTER_ID_SEASON -> copy(season = null)
        id == FILTER_ID_FORMAT -> copy(format = null)
        id == FILTER_ID_AIRING -> copy(airingStatus = null)
        id == FILTER_ID_RATING -> copy(minRating = null)
        id == FILTER_ID_SORT -> copy(sort = SearchSort.RELEVANCE)
        else -> this
    }
    return next.normalized()
}

/** Stable lazy-grid key derived from the real provider id, local id or title/year fallback. */
fun Anime.searchResultKey(): String {
    val remote = remoteId(sourceProvider)
    return when {
        !remote.isNullOrBlank() -> "result_${sourceProvider.name.lowercase(Locale.US)}_$remote"
        id != 0L -> "result_local_$id"
        else -> "result_title_${title.trim().lowercase(Locale.US)}_${releaseYear ?: 0}"
    }
}

/** Real browse shortcuts; [season] comes from the device's current date in the UI. */
fun searchBrowseCategories(season: AnimeSeason): List<SearchBrowseCategory> = listOf(
    SearchBrowseCategory(
        kind = SearchBrowseCategoryKind.TOP_RATED,
        label = "Top rated",
        subtitle = "Highest catalog scores",
        filters = SearchFilters(sort = SearchSort.RATING),
    ),
    SearchBrowseCategory(
        kind = SearchBrowseCategoryKind.SEASONAL_AIRING,
        label = "Seasonal airing",
        subtitle = "Airing now",
        filters = SearchFilters(
            season = season,
            airingStatus = AiringStatus.AIRING,
            sort = SearchSort.POPULARITY,
        ),
    ),
    SearchBrowseCategory(
        kind = SearchBrowseCategoryKind.POPULAR_MOVIES,
        label = "Popular movies",
        subtitle = "Feature films",
        filters = SearchFilters(
            format = AnimeFormat.MOVIE,
            sort = SearchSort.POPULARITY,
        ),
    ),
    SearchBrowseCategory(
        kind = SearchBrowseCategoryKind.UPCOMING,
        label = "Upcoming",
        subtitle = "Not yet aired",
        filters = SearchFilters(
            airingStatus = AiringStatus.NOT_YET_AIRED,
            sort = SearchSort.POPULARITY,
        ),
    ),
)

fun searchResultSummary(count: Int, hasNextPage: Boolean, provider: Provider): String {
    val safeCount = count.coerceAtLeast(0)
    return "$safeCount${if (hasNextPage) "+" else ""} on ${provider.displayName}"
}

fun searchSortSummary(sort: SearchSort): String = when (sort) {
    SearchSort.RELEVANCE -> "Sorted by best match"
    SearchSort.POPULARITY -> "Sorted by most popular"
    SearchSort.RATING -> "Sorted by highest rated"
    SearchSort.NEWEST -> "Sorted by newest"
    SearchSort.TITLE -> "Sorted by title A-Z"
}

fun searchLoadingMessage(provider: Provider, query: String, hasFilters: Boolean): String {
    val trimmed = query.trim()
    return when {
        trimmed.isNotEmpty() -> "Searching ${provider.displayName} for \u201C$trimmed\u201D\u2026"
        hasFilters -> "Applying filters on ${provider.displayName}\u2026"
        else -> "Searching ${provider.displayName}\u2026"
    }
}

fun searchEmptyTitle(query: String, filters: SearchFilters): String {
    val trimmed = query.trim()
    return when {
        trimmed.isNotEmpty() -> "No matches for \u201C$trimmed\u201D"
        filters.genres.size == 1 -> "No ${filters.genres.first()} titles found"
        else -> "Nothing matches these filters"
    }
}

fun searchEmptyMessage(filters: SearchFilters): String = if (filters.isActive) {
    "Try removing a filter, checking the spelling, or switching catalogs above."
} else {
    "Check the spelling, try a shorter title, or switch catalogs above."
}

fun searchEmptyActionLabel(filters: SearchFilters): String? = if (filters.isActive) "Clear filters" else null

fun searchProviderFilterNote(provider: Provider, filtersActive: Boolean): String? =
    if (provider != Provider.ANILIST && filtersActive) {
        "${provider.displayName} applies text search only; some filters may be ignored by this catalog."
    } else {
        null
    }

fun searchFilterSheetNote(provider: Provider): String? =
    if (provider != Provider.ANILIST) {
        "${provider.displayName} only supports text search in this build; filters apply on AniList."
    } else {
        null
    }

fun searchFilterApplyLabel(activeCount: Int): String =
    if (activeCount > 0) "Show results ($activeCount)" else "Show results"

fun searchActiveCountLabel(activeCount: Int): String = "$activeCount active"