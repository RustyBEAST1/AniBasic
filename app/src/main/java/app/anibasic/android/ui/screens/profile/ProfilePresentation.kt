package app.anibasic.android.ui.screens.profile

import app.anibasic.android.domain.model.ProfileCustomization
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.SyncConflict
import app.anibasic.android.domain.model.SyncRecord
import app.anibasic.android.domain.model.SyncRunStatus
import app.anibasic.android.domain.model.SyncTrigger
import app.anibasic.android.domain.model.TrackState
import app.anibasic.android.domain.phase3.ProfileStatsCalculator
import app.anibasic.android.ui.components.formatRating
import java.text.NumberFormat
import java.util.Locale

const val PROFILE_TITLE = "Profile"
const val PROFILE_OVERVIEW_HEADING = "Tracking overview"
const val PROFILE_EMPTY_TITLE = "Your tracking story starts here"
const val PROFILE_EMPTY_MESSAGE =
    "Add a title to your library and your progress, watch time and favourite genres will appear here."
const val PROFILE_STATUS_HEADING = "Where your titles sit"
const val PROFILE_GENRE_HEADING = "Genres you gravitate to"
const val PROFILE_FAVOURITES_HEADING = "Favourites"
const val PROFILE_ACCOUNTS_HEADING = "Connected accounts"
const val PROFILE_CONFLICTS_HEADING = "Needs your call"
const val PROFILE_CONFLICTS_SUBTITLE = "Nothing is overwritten until you choose a side."
const val PROFILE_HISTORY_HEADING = "Sync history"
const val PROFILE_SHORTCUTS_HEADING = "Make it yours"
const val PROFILE_ACTIVITY_LABEL = "Activity"
const val PROFILE_SYNC_ALL_LABEL = "Sync all accounts"
const val PROFILE_SYNCING_LABEL = "Syncing\u2026"
const val PROFILE_SYNC_IN_PROGRESS_LABEL = "Sync in progress\u2026"
const val PROFILE_SYNC_REPORT_LABEL = "Last sync report"
const val PROFILE_KEEP_LOCAL_LABEL = "Keep local"
const val PROFILE_KEEP_REMOTE_LABEL = "Keep remote"
const val PROFILE_LOCAL_SNAPSHOT_TITLE = "On this device"

/** One labelled value in the de-duplicated tracking overview. */
data class ProfileMetric(
    val id: String,
    val label: String,
    val value: String,
)

/**
 * The single source for the Profile overview. Every metric appears once: [primary] holds the four
 * key counts (titles, episodes, completed, watching) and [details] holds the supporting facts.
 * A brand-new profile has no tracked titles and renders onboarding copy instead of zero tiles.
 */
data class ProfileOverview(
    val hasTrackedTitles: Boolean,
    val primary: List<ProfileMetric>,
    val details: List<ProfileMetric>,
)

/** Pure projection of [ProfileCustomization] into the compact identity header. */
data class ProfileIdentityText(
    val displayName: String,
    val avatarUrl: String?,
    val connectedLabel: String?,
    val joinedLabel: String?,
    val bio: String?,
    val characterStudioLine: String?,
    val favouriteGenresLine: String?,
)

/** Text shown inside one side of a conflict comparison. */
data class ConflictSnapshotText(
    val statusLabel: String?,
    val detail: String?,
    val notes: String?,
    val emptyLabel: String?,
)

/** Visual tone of a sync run status; the composable maps it to theme status colours. */
enum class SyncRunTone { SUCCESS, WARNING, ERROR, NEUTRAL }

fun groupedProfileCount(value: Int, locale: Locale = Locale.getDefault()): String =
    NumberFormat.getIntegerInstance(locale).format(value.coerceAtLeast(0))

/**
 * Builds the one overview shown when stats are enabled. Primary counts are always supplied for a
 * tracked library, including meaningful zeros (for example "Completed 0" while only watching).
 * Supporting facts with no data are omitted, and absent rating/streak states use honest copy rather
 * than a row of em dashes.
 */
fun profileOverview(
    totalAnime: Int,
    completedAnime: Int,
    episodesWatched: Int,
    currentlyWatching: Int,
    planned: Int,
    estimatedWatchMinutes: Int,
    averageRating: Double?,
    currentStreakDays: Int,
    mostWatchedYear: Int?,
    mostWatchedYearEpisodes: Int,
    collectionsCount: Int,
    showCollections: Boolean,
    locale: Locale = Locale.getDefault(),
): ProfileOverview {
    val total = totalAnime.coerceAtLeast(0)
    if (total == 0) {
        return ProfileOverview(
            hasTrackedTitles = false,
            primary = emptyList(),
            details = emptyList(),
        )
    }
    val primary = listOf(
        ProfileMetric("titles", "Titles", groupedProfileCount(total, locale)),
        ProfileMetric("episodes", "Episodes", groupedProfileCount(episodesWatched, locale)),
        ProfileMetric("completed", "Completed", groupedProfileCount(completedAnime, locale)),
        ProfileMetric("watching", "Watching", groupedProfileCount(currentlyWatching, locale)),
    )
    val details = buildList {
        add(
            ProfileMetric(
                id = "watch_time",
                label = "Watch time",
                value = ProfileStatsCalculator.formatWatchTime(estimatedWatchMinutes.coerceAtLeast(0)),
            ),
        )
        add(
            ProfileMetric(
                id = "streak",
                label = "Streak",
                value = profileStreakLabel(currentStreakDays),
            ),
        )
        add(
            ProfileMetric(
                id = "rating",
                label = "Avg rating",
                value = averageRating?.let { formatRating(it) } ?: "Not rated yet",
            ),
        )
        if (mostWatchedYear != null) {
            val episodes = mostWatchedYearEpisodes.coerceAtLeast(0)
            add(
                ProfileMetric(
                    id = "busiest_year",
                    label = "Busiest year",
                    value = if (episodes > 0) {
                        "$mostWatchedYear \u00B7 ${groupedProfileCount(episodes, locale)} ep"
                    } else {
                        mostWatchedYear.toString()
                    },
                ),
            )
        }
        val plannedCount = planned.coerceAtLeast(0)
        if (plannedCount > 0) {
            add(ProfileMetric("planned", "Planned", groupedProfileCount(plannedCount, locale)))
        }
        val collections = collectionsCount.coerceAtLeast(0)
        if (showCollections && collections > 0) {
            add(ProfileMetric("collections", "Collections", groupedProfileCount(collections, locale)))
        }
    }
    return ProfileOverview(hasTrackedTitles = true, primary = primary, details = details)
}

/** Streak copy that distinguishes a real zero streak from an unstated state. */
fun profileStreakLabel(days: Int): String {
    val safe = days.coerceAtLeast(0)
    return when (safe) {
        0 -> "No streak"
        1 -> "1 day"
        else -> "$safe days"
    }
}

fun profileIdentity(
    profile: ProfileCustomization,
    connectedProvider: Provider?,
    joinedAt: String?,
): ProfileIdentityText = ProfileIdentityText(
    displayName = profile.displayName.trim().ifBlank { "Your display name" },
    avatarUrl = profileAvatarUrl(profile.avatarUrl),
    connectedLabel = connectedProvider?.let { "${it.displayName} connected" },
    joinedLabel = joinedAt?.trim()?.takeIf { it.isNotEmpty() }?.let { "Joined $it" },
    bio = profile.bio.trim().takeIf { it.isNotEmpty() },
    characterStudioLine = listOfNotNull(
        profile.favouriteCharacter.trim().takeIf { it.isNotEmpty() }?.let { "Character: $it" },
        profile.favouriteStudio.trim().takeIf { it.isNotEmpty() }?.let { "Studio: $it" },
    ).joinToString("  \u00B7  ").takeIf { it.isNotBlank() },
    favouriteGenresLine = profile.favouriteGenres
        .takeIf { it.isNotEmpty() }
        ?.let { "Favourite genres: ${it.joinToString(" \u00B7 ")}" },
)

/** Only https URLs are passed to artwork loaders, matching the rest of the app. */
fun profileAvatarUrl(raw: String?): String? =
    raw?.trim()?.takeIf { it.startsWith("https://") }

fun profileBackdropArt(profile: ProfileCustomization): String? =
    listOf(profile.bannerUrl, profile.avatarUrl)
        .firstOrNull { !it.isNullOrBlank() && it.trim().startsWith("https://") }
        ?.trim()

fun providerHint(provider: Provider): String = when (provider) {
    Provider.ANILIST -> "Sign in with AniList inside the app"
    Provider.MYANIMELIST -> "Sign in with MyAnimeList OAuth"
    Provider.KITSU -> "Sign in with your Kitsu email and password"
}

fun profileAccountSubtitle(provider: Provider, username: String?): String =
    if (username != null) "Signed in as $username" else providerHint(provider)

fun profileAccountsSubtitle(connectedCount: Int): String {
    val count = connectedCount.coerceAtLeast(0)
    return if (count > 0) {
        "$count of ${Provider.entries.size} services linked"
    } else {
        "Link a list to keep AniBasic and your provider in step."
    }
}

fun syncAllLabel(isSyncing: Boolean): String =
    if (isSyncing) PROFILE_SYNCING_LABEL else PROFILE_SYNC_ALL_LABEL

fun syncTriggerLabel(trigger: SyncTrigger): String = when (trigger) {
    SyncTrigger.MANUAL -> "Manual"
    SyncTrigger.CONNECT -> "On connect"
    SyncTrigger.AUTO -> "Automatic"
}

fun syncRunStatusLabel(status: SyncRunStatus): String = when (status) {
    SyncRunStatus.SUCCESS -> "Success"
    SyncRunStatus.PARTIAL -> "Partial"
    SyncRunStatus.FAILED -> "Failed"
    SyncRunStatus.CANCELLED -> "Cancelled"
}

fun syncRunTone(status: SyncRunStatus): SyncRunTone = when (status) {
    SyncRunStatus.SUCCESS -> SyncRunTone.SUCCESS
    SyncRunStatus.PARTIAL -> SyncRunTone.WARNING
    SyncRunStatus.FAILED -> SyncRunTone.ERROR
    SyncRunStatus.CANCELLED -> SyncRunTone.NEUTRAL
}

fun syncHistoryLine(record: SyncRecord): String = buildString {
    append("Imported ${record.importedCount}  \u00B7  Pulled ${record.pulledCount}  \u00B7  Pushed ${record.pushedCount}")
    if (record.deletedCount > 0) append("  \u00B7  Deleted ${record.deletedCount}")
    if (record.conflictCount > 0) append("  \u00B7  Conflicts ${record.conflictCount}")
    if (record.failedCount > 0) append("  \u00B7  Failed ${record.failedCount}")
}

/** Relative sync timestamp using the same buckets as the previous Profile screen. */
fun relativeSyncTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val diff = nowMillis - timestampMillis
    if (diff < 0) return "Just now"
    val minutes = diff / 60_000
    val hours = diff / 3_600_000
    val days = diff / 86_400_000
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        else -> "${days / 7}w ago"
    }
}

fun conflictMeta(conflict: SyncConflict): String =
    "${conflict.provider.displayName}  \u00B7  ${conflict.reason.label}"

fun conflictRemoteTitle(provider: Provider): String = "On ${provider.displayName}"

fun conflictSnapshotText(snapshot: TrackState?, exists: Boolean): ConflictSnapshotText {
    if (snapshot == null) {
        return ConflictSnapshotText(
            statusLabel = null,
            detail = null,
            notes = null,
            emptyLabel = if (exists) "Details unavailable" else "Removed",
        )
    }
    val detail = buildString {
        append("EP ${snapshot.progress}")
        snapshot.rating?.let { append("  \u00B7  Rated ${formatRating(it)}") }
    }
    return ConflictSnapshotText(
        statusLabel = snapshot.status.label,
        detail = detail,
        notes = snapshot.notes.takeIf { it.isNotBlank() },
        emptyLabel = null,
    )
}

fun profileFavouriteKey(animeId: Long): String = "fav_$animeId"
fun profileAccountKey(provider: Provider): String = "account_${provider.name}"
fun profileConflictKey(conflictId: Long): String = "conflict_$conflictId"
