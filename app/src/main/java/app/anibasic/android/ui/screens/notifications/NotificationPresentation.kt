package app.anibasic.android.ui.screens.notifications

import app.anibasic.android.domain.model.NotificationLog
import app.anibasic.android.domain.model.NotificationSettings
import app.anibasic.android.domain.model.NotificationType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

const val NOTIFICATION_HEADER_TITLE = "Smart alerts"
const val NOTIFICATION_HEADER_SUBTITLE =
    "Alerts are generated on this device from verified airing times for titles in Watching."
const val NOTIFICATION_MASTER_TITLE = "Smart notifications"
const val NOTIFICATION_MASTER_DESCRIPTION =
    "Off cancels the scheduled background check. Existing alerts on the lock screen are left alone."
const val NOTIFICATION_REMINDER_DESCRIPTION =
    "How early the upcoming-episode reminder fires, from 5 to 120 minutes."
const val NOTIFICATION_FREQUENCY_DESCRIPTION =
    "How often the background check may run while online (1 to 24 hours). Also sets how often a watchlist nudge can repeat."
const val NOTIFICATION_SELECTED_ONLY_TITLE = "Only selected anime"
const val NOTIFICATION_SELECTED_ONLY_DESCRIPTION =
    "Alert only for the Watching titles you tick. Other titles stay silent."
const val NOTIFICATION_WATCHING_EMPTY =
    "Nothing is in Watching yet. Move a title to Watching and it will appear here."
const val NOTIFICATION_RECENT_EMPTY =
    "No alerts have been delivered yet. The background check runs at most once per frequency window while the device is online."
const val NOTIFICATION_FOOTNOTE =
    "Completed, dropped and hidden titles never alert, and nothing is sent for a title without a provider schedule. Android may delay background checks in Doze or battery-saver mode, so an alert can arrive later than the exact airing minute."
const val NOTIFICATION_QUIET_START_END_DESCRIPTION =
    "Start and end match, so quiet hours are currently not blocking anything."
const val NOTIFICATION_QUIET_WRAP_DESCRIPTION =
    "A window that ends earlier than it starts wraps past midnight."

/** Copy and action for the OS notification-access card. */
data class NotificationAccessPresentation(
    val granted: Boolean,
    val statusLabel: String,
    val title: String,
    val detail: String,
    val actionLabel: String?,
    val needsRuntimePermission: Boolean,
)

fun notificationAccessPresentation(
    granted: Boolean,
    needsRuntimePermission: Boolean,
): NotificationAccessPresentation = if (granted) {
    NotificationAccessPresentation(
        granted = true,
        statusLabel = "Allowed",
        title = "Notifications are allowed",
        detail = "Alerts still depend on the switches below, battery optimisations and whether the device lets the background check run.",
        actionLabel = null,
        needsRuntimePermission = false,
    )
} else {
    NotificationAccessPresentation(
        granted = false,
        statusLabel = "Blocked",
        title = "Notifications are blocked at system level",
        detail = "Nothing can be delivered until Android permits notifications for AniBasic. Grant it here or in system settings.",
        actionLabel = if (needsRuntimePermission) "Allow notifications" else "Open system settings",
        needsRuntimePermission = needsRuntimePermission,
    )
}

/** Whether each end of a stepper can still change the value. */
data class NotificationStepperBounds(
    val canDecrease: Boolean,
    val canIncrease: Boolean,
)

fun reminderStepperBounds(minutes: Int): NotificationStepperBounds =
    NotificationStepperBounds(canDecrease = minutes > 5, canIncrease = minutes < 120)

fun frequencyStepperBounds(hours: Int): NotificationStepperBounds =
    NotificationStepperBounds(canDecrease = hours > 1, canIncrease = hours < 24)

fun reminderLeadLabel(minutes: Int): String = "$minutes min before airing"

fun frequencyLabel(hours: Int): String = "Every $hours hour${if (hours == 1) "" else "s"}"

fun formatNotificationHour(hour: Int): String = String.format(Locale.US, "%02d:00", hour.coerceIn(0, 23))

fun quietHoursDescription(zoneId: String = ZoneId.systemDefault().id): String =
    "No alerts during this window in your local time ($zoneId). Alerts that fall inside it are skipped, not saved for later."

fun quietWindowDescription(startHour: Int, endHour: Int): String =
    if (startHour == endHour) NOTIFICATION_QUIET_START_END_DESCRIPTION else NOTIFICATION_QUIET_WRAP_DESCRIPTION

/** Count only selected ids that still exist in the Watching list shown on screen. */
fun selectedWatchingCount(
    settings: NotificationSettings,
    watchingTitles: List<WatchingTitle>,
): Int = settings.selectedAnimeIds.count { id -> watchingTitles.any { it.animeId == id } }

fun selectedWatchingSummary(selectedCount: Int, totalCount: Int): String =
    "$selectedCount of $totalCount watching titles selected."

fun watchingTitleDescription(entry: WatchingTitle): String =
    if (entry.currentEpisode > 0) "Watching \u00B7 Episode ${entry.currentEpisode}" else "Watching"

fun categoryDescription(type: NotificationType): String = when (type) {
    NotificationType.NEW_EPISODE ->
        "An episode for a Watching title has aired (within the last 48 hours when the check runs)."
    NotificationType.UPCOMING_EPISODE ->
        "A reminder ahead of a scheduled episode on a Watching title."
    NotificationType.AIRING_SOON ->
        "A scheduled episode on a Watching title starts within the hour."
    NotificationType.NEW_SEASON ->
        "New season announcements. No verified feed is wired for this category yet, so nothing is sent."
    NotificationType.WATCHLIST_REMINDER ->
        "An occasional nudge about a title still in Watching. At most once per frequency window."
    NotificationType.RECOMMENDATION ->
        "New anime matching your interests. No background feed is wired for this category yet, so nothing is sent."
}

private fun parsedNotificationType(raw: String): NotificationType? =
    NotificationType.entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }

/** Human label for a stored log type; unknown stored values never leak raw keys to the UI. */
fun notificationTypeLabel(raw: String): String =
    parsedNotificationType(raw)?.label ?: "Notification"

fun formatNotificationStamp(
    epochMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String {
    if (epochMillis <= 0L) return ""
    return DateTimeFormatter.ofPattern("MMM d, HH:mm", locale)
        .format(Instant.ofEpochMilli(epochMillis).atZone(zoneId))
}

/**
 * Friendly secondary line for a recent alert. Uses only the stored type, timestamps and an
 * optional Watching-title lookup; the raw dedupe key is never shown (Phase 3H H-03).
 */
fun notificationAlertSubtitle(
    entry: NotificationLog,
    watchingTitles: List<WatchingTitle> = emptyList(),
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String {
    val type = parsedNotificationType(entry.type) ?: return "Delivered on this device"
    val title = entry.animeId?.let { id -> watchingTitles.firstOrNull { it.animeId == id }?.title }
    val time = formatNotificationStamp(entry.scheduledFor, zoneId, locale)
    val stamp = time.takeIf { it.isNotEmpty() }
    return when (type) {
        NotificationType.NEW_EPISODE -> when {
            title != null && stamp != null -> "$title aired $stamp"
            title != null -> "$title aired"
            stamp != null -> "Episode aired $stamp"
            else -> "Episode aired"
        }
        NotificationType.UPCOMING_EPISODE -> when {
            title != null && stamp != null -> "$title reminder for $stamp"
            title != null -> "$title reminder"
            stamp != null -> "Reminder for $stamp"
            else -> "Upcoming episode reminder"
        }
        NotificationType.AIRING_SOON -> when {
            title != null && stamp != null -> "$title airing $stamp"
            title != null -> "$title airing soon"
            stamp != null -> "Airing at $stamp"
            else -> "Airing soon"
        }
        NotificationType.NEW_SEASON -> "New season announcement"
        NotificationType.WATCHLIST_REMINDER -> title?.let { "Watchlist nudge for $it" } ?: "Watchlist nudge"
        NotificationType.RECOMMENDATION -> "Recommendation from your library"
    }
}
