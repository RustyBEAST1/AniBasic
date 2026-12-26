package app.anibasic.android.ui.screens.recommendations

import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.RecommendationFeedbackAction
import app.anibasic.android.domain.model.RecommendationSection
import app.anibasic.android.ui.components.metaLine

/**
 * Pure, Compose-free copy and key mapping for the Recommendations screen (Phase 3M).
 * Keeping the labels, busy-state mapping and stable keys here lets JVM tests cover them without
 * Compose UI tooling.
 */

const val RECOMMENDATIONS_TITLE = "Recommended for you."
const val RECOMMENDATIONS_EMPTY_TITLE = "No picks yet"
const val RECOMMENDATIONS_EMPTY_LIBRARY_TITLE = "Your library is empty"
const val RECOMMENDATIONS_REFRESH_LABEL = "Refresh"
const val RECOMMENDATIONS_PICKER_TITLE = "Add to collection"
const val RECOMMENDATIONS_PICKER_CANCEL = "Cancel"
const val RECOMMENDATIONS_PICKER_RETRY = "Try again"
const val RECOMMENDATIONS_PICKER_NO_COLLECTIONS =
    "No collections yet. Create one in Library > Collections first."
const val RECOMMENDATIONS_ERROR_FALLBACK = "Something went wrong. Please try again."

const val RECOMMENDATIONS_KEY_TOP = "rec_top"
const val RECOMMENDATIONS_KEY_LOADING = "rec_loading"
const val RECOMMENDATIONS_KEY_MESSAGE = "rec_message"
const val RECOMMENDATIONS_KEY_HINT = "rec_hint"
const val RECOMMENDATIONS_KEY_EMPTY = "rec_empty"

/** Presentation of the single header refresh control in either idle or busy state. */
data class RefreshControlPresentation(
    val label: String,
    val contentDescription: String,
    val busy: Boolean,
    val enabled: Boolean,
)

data class RecommendationFeedbackActionUi(
    val action: RecommendationFeedbackAction,
    val label: String,
)

fun refreshControlPresentation(isRefreshing: Boolean): RefreshControlPresentation = if (isRefreshing) {
    RefreshControlPresentation(
        label = "Refreshing",
        contentDescription = "Refreshing recommendations",
        busy = true,
        enabled = false,
    )
} else {
    RefreshControlPresentation(
        label = RECOMMENDATIONS_REFRESH_LABEL,
        contentDescription = "Refresh recommendations",
        busy = false,
        enabled = true,
    )
}

fun recommendationsSubtitle(provider: Provider): String =
    "Computed on this device from your library and the ${provider.displayName} catalog. " +
        "Not a remote recommendation service - every pick lists its reason."

fun recommendationNoticeLabel(fromCache: Boolean): String =
    if (fromCache) "Cached picks" else "Recommendation notes"

fun emptyLibraryHint(): String =
    "With nothing tracked, picks come only from what is airing or well rated in the provider " +
        "catalog. Add a few titles to your library to unlock Because You Watched, Similar Anime " +
        "and favourite-genre picks."

fun emptyRecommendationsMessage(provider: Provider, isRefreshing: Boolean = false): String =
    if (isRefreshing) {
        "Refreshing the ${provider.displayName} catalog and re-checking your library for picks " +
            "that don't repeat what you already track."
    } else {
        "Nothing in the ${provider.displayName} catalog matched your library without repeating " +
            "something you already track. Refresh after the catalog or your library changes."
    }

/** The empty-state action is offered only while no refresh is already in flight. */
fun emptyStateActionLabel(isRefreshing: Boolean): String? =
    if (isRefreshing) null else RECOMMENDATIONS_REFRESH_LABEL

/** Metadata line for a pick; the rating is already shown by the poster RatingBadge. */
fun recommendationMetaLine(anime: Anime): String = anime.metaLine()

fun sectionHeaderKey(section: RecommendationSection): String = "rec_head_${section.name}"

fun recommendationItemKey(section: RecommendationSection, animeId: Long): String =
    "rec_${section.name}_$animeId"

fun pickerCollectionKey(collectionId: Long): String = "rec_picker_collection_$collectionId"

fun collectionCountLabel(count: Int): String = "$count title${if (count == 1) "" else "s"}"

fun pickerDescription(animeTitle: String): String = "Choose a collection for $animeTitle."

fun pickerCollectionOnClickLabel(animeTitle: String, collectionName: String): String =
    "Add $animeTitle to $collectionName"

fun pickerAddSuccess(animeTitle: String, collectionName: String): String =
    "Added $animeTitle to $collectionName."

fun pickerAddAlready(animeTitle: String, collectionName: String): String =
    "$animeTitle is already in $collectionName."

fun pickerAddFailure(animeTitle: String, collectionName: String): String =
    "Couldn't add $animeTitle to $collectionName. Try again."

/**
 * Feedback controls are imperative actions (never selected tabs). The active reaction is conveyed
 * by the action's own label instead of a selected state so it is not communicated by colour alone.
 */
fun feedbackActionLabel(
    action: RecommendationFeedbackAction,
    current: RecommendationFeedbackAction?,
): String = when (action) {
    RecommendationFeedbackAction.LIKE ->
        if (current == RecommendationFeedbackAction.LIKE) "Remove like" else "Like"
    RecommendationFeedbackAction.DISLIKE ->
        if (current == RecommendationFeedbackAction.DISLIKE) "Remove dislike" else "Dislike"
    RecommendationFeedbackAction.HIDE ->
        if (current == RecommendationFeedbackAction.HIDE) "Unhide" else "Hide"
}

fun feedbackActions(current: RecommendationFeedbackAction?): List<RecommendationFeedbackActionUi> =
    listOf(
        RecommendationFeedbackAction.LIKE,
        RecommendationFeedbackAction.DISLIKE,
        RecommendationFeedbackAction.HIDE,
    ).map { action -> RecommendationFeedbackActionUi(action, feedbackActionLabel(action, current)) }
