package app.anibasic.android.ui.screens.discover

/**
 * Pure presentation copy for the Discover screen. Kept free of Compose and Android types so the
 * wording rules (single/plural, real season vs. schedule wording, separators) can be unit-tested.
 */

/** Honest one-line subtitle under the Discover title, built only from real feed, pulse and airing data. */
internal fun buildDiscoverSubtitle(
    dayName: String,
    airingCount: Int,
    airingHasItems: Boolean,
    airingIsSchedule: Boolean,
    weeklyEpisodes: Int,
): String = when {
    airingHasItems && airingIsSchedule ->
        "$dayName \u00B7 $airingCount airing this week"
    airingHasItems ->
        "$dayName \u00B7 $airingCount ${if (airingCount == 1) "title" else "titles"} this season"
    weeklyEpisodes > 0 ->
        "$dayName \u00B7 $weeklyEpisodes ${if (weeklyEpisodes == 1) "ep" else "eps"} logged this week"
    else -> "$dayName \u00B7 Up next, airing and trending"
}

/** Supporting copy for the airing strip; never claims a schedule when only seasonal titles are known. */
internal fun buildAiringSummary(count: Int, isSchedule: Boolean): String = when {
    count <= 0 -> "No scheduled episodes yet"
    isSchedule -> "$count ${if (count == 1) "show" else "shows"} from your list"
    else -> "$count ${if (count == 1) "title" else "titles"} this season"
}

/** Supporting copy for the For You rail, derived only from the viewer's real genre affinity. */
internal fun buildForYouSubtitle(genres: List<String>): String? =
    if (genres.isEmpty()) {
        null
    } else {
        "More of ${genres.joinToString(" \u00B7 ")} \u2014 outside your library"
    }