package app.anibasic.android.ui.screens.browse

import app.anibasic.android.domain.model.Anime
import app.anibasic.android.ui.components.metaLine
import java.util.Locale

const val BROWSE_ALL_GENRES = "All genres"
const val BROWSE_CATALOG_LABEL = "Catalog"
const val BROWSE_GENRE_LABEL = "Genre"
const val BROWSE_EMPTY_TITLE = "Nothing here yet"
const val BROWSE_EMPTY_ACTION = "Refresh"
const val BROWSE_ERROR_TITLE = "Couldn't load this catalog"
const val BROWSE_RETRY_LABEL = "Retry"
const val BROWSE_LOAD_MORE_LABEL = "Load more"
const val BROWSE_NO_GENRE_MESSAGE = "Clear the genre filter or load more results."
const val BROWSE_NO_GENRE_ACTION = "Clear genre"
const val BROWSE_NO_GENRE_LABEL = "No"

/** A lazy grid entry with its stable identity key, independent of sort/filter position. */
data class BrowseGridItem(val key: String, val anime: Anime)

/**
 * Stable lazy-grid key derived from the provider remote id, local id or title/year fallback.
 * Mirrors Search's result key rule without depending on list position or sort order.
 */
fun Anime.browseGridKey(): String {
    val remote = remoteId(sourceProvider)
    return when {
        !remote.isNullOrBlank() -> "browse_${sourceProvider.name.lowercase(Locale.US)}_$remote"
        id != 0L -> "browse_local_$id"
        else -> "browse_title_${title.trim().lowercase(Locale.US)}_${releaseYear ?: 0}"
    }
}

/**
 * Pairs each visible anime with a unique stable key. Identical fallback identities (rare
 * transient rows with no ids and the same title/year) receive a deterministic occurrence suffix
 * so the lazy grid never crashes on duplicate keys.
 */
fun browseGridItems(items: List<Anime>): List<BrowseGridItem> {
    val occurrences = mutableMapOf<String, Int>()
    return items.map { anime ->
        val base = anime.browseGridKey()
        val occurrence = (occurrences[base] ?: 0) + 1
        occurrences[base] = occurrence
        val key = if (occurrence == 1) base else "${base}_$occurrence"
        BrowseGridItem(key = key, anime = anime)
    }
}

fun browseResultCountLabel(count: Int, hasNextPage: Boolean): String =
    "${count.coerceAtLeast(0)}${if (hasNextPage) "+" else ""} titles"

fun browseResultsContextLabel(selectedGenre: String?): String =
    if (selectedGenre != null) "Showing $selectedGenre" else "Sorted by"

fun browseGenreMatches(genre: String, selectedGenre: String?): Boolean =
    selectedGenre != null && genre.equals(selectedGenre, ignoreCase = true)

/** Card metadata excludes the rating; the rating is rendered once by RatingBadge. */
fun browseMetaLine(anime: Anime): String = anime.metaLine()

fun browseGenreLine(anime: Anime): String =
    anime.genres.take(2).joinToString(" \u00B7 ")

fun browseInitialLoading(isLoading: Boolean, itemCount: Int): Boolean =
    isLoading && itemCount == 0

fun browseInitialError(errorMessage: String?, itemCount: Int): Boolean =
    errorMessage != null && itemCount == 0

fun browseEmptyMessage(categoryLabel: String): String =
    "This catalog returned no titles for ${categoryLabel.lowercase(Locale.US)}. Try another category or provider."

fun browseNoGenreTitle(selectedGenre: String): String =
    "$BROWSE_NO_GENRE_LABEL $selectedGenre titles on this page"

fun browseFooterEndMessage(selectedGenre: String?): String =
    if (selectedGenre == null) "You've reached the end" else "End of loaded results"

/** Pagination trigger: request the next page when the last visible item nears the list end. */
fun browseShouldLoadNextPage(
    lastVisibleIndex: Int,
    totalItems: Int,
    threshold: Int = 5,
): Boolean = totalItems > 0 &&
    lastVisibleIndex >= 0 &&
    lastVisibleIndex >= totalItems - threshold.coerceAtLeast(1)
