package app.anibasic.android.ui.screens.library

import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.repository.LibraryCounts
import java.util.Locale

const val LIBRARY_TITLE = "My Library"
const val LIBRARY_SEARCH_HINT = "Filter by title, studio or genre\u2026"
const val LIBRARY_EMPTY_LIBRARY_TITLE = "Your library is waiting"
const val LIBRARY_EMPTY_LIBRARY_MESSAGE =
    "Add titles from Discover or Search and they'll appear here, ready to track episode by episode."
const val LIBRARY_EMPTY_LIBRARY_ACTION = "Discover anime"
const val LIBRARY_CLEAR_FILTERS_LABEL = "Clear filters"

/**
 * Every real [TrackingStatus] in navigation order. AniBasic has no Paused status, so the Library
 * selector exposes exactly these five states.
 */
val LIBRARY_STATUS_ORDER: List<TrackingStatus> = listOf(
    TrackingStatus.WATCHING,
    TrackingStatus.PLANNING,
    TrackingStatus.COMPLETED,
    TrackingStatus.ON_HOLD,
    TrackingStatus.DROPPED,
)

/** One compact navigation item in the Library status selector. A null status means "all titles". */
data class LibraryStatusTab(
    val status: TrackingStatus?,
    val label: String,
    val count: Int?,
)

/** User-facing copy and the real existing action for an empty Library collection. */
data class LibraryEmptyState(
    val title: String,
    val message: String,
    val actionLabel: String?,
    val action: LibraryEmptyAction?,
)

enum class LibraryEmptyAction { DISCOVER, CLEAR_FILTERS }

/** Real summary for the Collections shelf row built from the user's saved collection names. */
data class CollectionsSummary(
    val title: String,
    val subtitle: String,
)

fun libraryCountFor(counts: LibraryCounts?, status: TrackingStatus?): Int? = when (status) {
    null -> counts?.total
    TrackingStatus.WATCHING -> counts?.watching
    TrackingStatus.PLANNING -> counts?.planning
    TrackingStatus.COMPLETED -> counts?.completed
    TrackingStatus.ON_HOLD -> counts?.onHold
    TrackingStatus.DROPPED -> counts?.dropped
}

/** "All" plus every supported status with its real count from [counts]. */
fun libraryStatusTabs(counts: LibraryCounts?): List<LibraryStatusTab> = buildList {
    add(LibraryStatusTab(status = null, label = "All", count = libraryCountFor(counts, null)))
    LIBRARY_STATUS_ORDER.forEach { status ->
        add(LibraryStatusTab(status = status, label = status.label, count = libraryCountFor(counts, status)))
    }
}

/**
 * Compact header subtitle from real library totals. Returns null while the initial library state is
 * still loading so no misleading "nothing tracked" copy flashes before the first emission.
 */
fun librarySubtitle(counts: LibraryCounts?, episodesWatched: Int): String? {
    if (counts == null) return null
    if (counts.total == 0) return "Nothing tracked yet \u2014 start building your shelves"
    val titleWord = if (counts.total == 1) "title" else "titles"
    val episodes = episodesWatched.coerceAtLeast(0)
    val episodeWord = if (episodes == 1) "episode" else "episodes"
    return "${counts.total} $titleWord \u00B7 $episodes $episodeWord watched"
}

/** True when any Library filter or search narrows the collection. Sort order is not a filter. */
fun isLibraryFiltered(query: LibraryQuery): Boolean =
    query.status != null || query.favouritesOnly || query.search.isNotBlank()

/**
 * Status-aware empty state copy for the collection. Null means the library is still loading (counts
 * have not arrived yet) and the caller should keep its skeleton visible.
 */
fun libraryEmptyState(query: LibraryQuery, counts: LibraryCounts?): LibraryEmptyState? {
    if (counts == null) return null
    if (counts.total == 0) {
        return LibraryEmptyState(
            title = LIBRARY_EMPTY_LIBRARY_TITLE,
            message = LIBRARY_EMPTY_LIBRARY_MESSAGE,
            actionLabel = LIBRARY_EMPTY_LIBRARY_ACTION,
            action = LibraryEmptyAction.DISCOVER,
        )
    }
    val search = query.search.trim()
    if (search.isNotEmpty()) {
        return LibraryEmptyState(
            title = "No matches for \u201C$search\u201D",
            message = "Try a shorter title, studio or genre, or clear the filters to see your whole library.",
            actionLabel = LIBRARY_CLEAR_FILTERS_LABEL,
            action = LibraryEmptyAction.CLEAR_FILTERS,
        )
    }
    val status = query.status
    if (query.favouritesOnly) {
        return if (status != null) {
            LibraryEmptyState(
                title = "No favourites in ${status.label}",
                message = "Nothing in ${status.label} is marked as a favourite right now.",
                actionLabel = LIBRARY_CLEAR_FILTERS_LABEL,
                action = LibraryEmptyAction.CLEAR_FILTERS,
            )
        } else {
            LibraryEmptyState(
                title = "No favourites yet",
                message = "Mark a title as a favourite from its details page, or clear filters to see everything.",
                actionLabel = LIBRARY_CLEAR_FILTERS_LABEL,
                action = LibraryEmptyAction.CLEAR_FILTERS,
            )
        }
    }
    if (status != null) {
        val (title, message) = when (status) {
            TrackingStatus.WATCHING -> "Nothing in progress" to
                "Move a title to Watching from its details page, or pick another status above."
            TrackingStatus.PLANNING -> "Nothing planned yet" to
                "Add a title to Planning from Discover or Search and it will wait for you here."
            TrackingStatus.COMPLETED -> "Nothing completed yet" to
                "Finished titles will collect here once you mark them Completed."
            TrackingStatus.ON_HOLD -> "Nothing on hold" to
                "Titles you pause will stay here until you pick them up again."
            TrackingStatus.DROPPED -> "Nothing dropped" to
                "Titles you stop watching will appear here if you mark them Dropped."
        }
        return LibraryEmptyState(
            title = title,
            message = message,
            actionLabel = LIBRARY_CLEAR_FILTERS_LABEL,
            action = LibraryEmptyAction.CLEAR_FILTERS,
        )
    }
    return LibraryEmptyState(
        title = "No titles match",
        message = "Nothing in your library fits these filters right now.",
        actionLabel = LIBRARY_CLEAR_FILTERS_LABEL,
        action = LibraryEmptyAction.CLEAR_FILTERS,
    )
}

/** Contextual heading for the visible collection based on the real active query. */
fun libraryCollectionHeading(query: LibraryQuery): String {
    val search = query.search.trim()
    val status = query.status
    return when {
        search.isNotEmpty() -> "Search results"
        query.favouritesOnly && status != null -> "${status.label} favourites"
        query.favouritesOnly -> "Favourites"
        status != null -> status.label
        else -> "All titles"
    }
}

/** Real visible/total count for the collection heading chip. */
fun libraryCollectionCount(visibleCount: Int, totalCount: Int, filtered: Boolean): String {
    val visible = visibleCount.coerceAtLeast(0)
    return if (filtered) {
        "$visible of ${totalCount.coerceAtLeast(0)}"
    } else {
        "$visible ${if (visible == 1) "title" else "titles"}"
    }
}

/** Stable lazy key derived from the persisted anime identity. */
fun libraryItemKey(anime: Anime): String = "lib_${anime.id}"

fun libraryTotalEpisodes(item: LibraryItem): Int? =
    item.entry.totalEpisodes ?: item.anime.episodeCount

fun libraryProgress(item: LibraryItem): Float {
    val entry = item.entry
    val total = libraryTotalEpisodes(item)
    return entry.progressFraction
        ?: if (total != null && total > 0) {
            (entry.currentEpisode.toFloat() / total).coerceIn(0f, 1f)
        } else {
            0f
        }
}

/** Compact episode/status label under a Library grid poster. */
fun libraryGridEpisodeLabel(item: LibraryItem): String {
    val entry = item.entry
    val total = libraryTotalEpisodes(item)
    return when {
        total != null -> "EP ${entry.currentEpisode} / $total"
        entry.currentEpisode > 0 -> "EP ${entry.currentEpisode}"
        else -> entry.status.label
    }
}

/** Status-aware episode label for a Library list row. */
fun libraryRowEpisodeLabel(item: LibraryItem): String {
    val entry = item.entry
    val total = libraryTotalEpisodes(item)
    return when {
        total != null -> "${entry.status.label} \u00B7 EP ${entry.currentEpisode} / $total"
        entry.currentEpisode > 0 -> "${entry.status.label} \u00B7 EP ${entry.currentEpisode}"
        else -> entry.status.label
    }
}

/** Studio and first genre, joined with the Gilded Night middot separator. */
fun libraryRowMetaLine(item: LibraryItem): String = buildList {
    item.anime.studios.firstOrNull { it.isNotBlank() }?.let { add(it.trim()) }
    item.anime.genres.firstOrNull { it.isNotBlank() }?.let { add(it.trim()) }
}.joinToString(" \u00B7 ")

/** Real airing-season/year/genre meta for the in-progress feature card. */
fun libraryFeatureMeta(anime: Anime): String = buildList {
    if (anime.season != AnimeSeason.UNKNOWN) add(anime.season.label)
    anime.releaseYear?.let { add(it.toString()) }
    anime.genres.firstOrNull { it.isNotBlank() }?.let { add(it.trim()) }
}.joinToString(" \u00B7 ").uppercase(Locale.US)

fun libraryFeatureRating(item: LibraryItem): Double? =
    item.entry.personalRating ?: item.anime.averageRating

fun libraryFeatureNextEpisode(item: LibraryItem): Int = item.entry.currentEpisode + 1

fun libraryHasNextEpisode(item: LibraryItem): Boolean {
    val total = libraryTotalEpisodes(item)
    return total == null || libraryFeatureNextEpisode(item) <= total
}

/** Studio plus the next episode number (or the final-episode note) for the feature card. */
fun libraryFeatureEpisodeLine(item: LibraryItem): String = buildList {
    item.anime.studios.firstOrNull { it.isNotBlank() }?.let { add(it.trim()) }
    if (libraryHasNextEpisode(item)) {
        add("Next Ep ${libraryFeatureNextEpisode(item).toString().padStart(2, '0')}")
    } else {
        add("Final episode logged")
    }
}.joinToString(" \u00B7 ")

fun libraryFeatureProgressLabel(item: LibraryItem): String {
    val total = libraryTotalEpisodes(item)
    return "${item.entry.currentEpisode} / ${total?.toString() ?: "?"}"
}

/** Number of segments for the feature card's segmented progress bar. */
fun libraryFeatureSegments(item: LibraryItem): Int =
    (libraryTotalEpisodes(item) ?: 24).coerceIn(6, 24)

/** Real Collections shelf summary from the user's saved collection names. */
fun collectionsSummary(collectionNames: List<String>): CollectionsSummary {
    val count = collectionNames.size
    val shelfWord = if (count == 1) "shelf" else "shelves"
    val title = if (count > 0) "Collections \u00B7 $count $shelfWord" else "Collections"
    val subtitle = when {
        count == 0 -> "Group titles into your own curated shelves"
        count <= 3 -> collectionNames.joinToString(", ")
        else -> collectionNames.take(3).joinToString(", ") + " +${count - 3} more"
    }
    return CollectionsSummary(title = title, subtitle = subtitle)
}
