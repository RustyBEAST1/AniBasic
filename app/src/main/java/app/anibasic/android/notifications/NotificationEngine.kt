package app.anibasic.android.notifications

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import app.anibasic.android.MainActivity
import app.anibasic.android.R
import app.anibasic.android.core.runSuspendCatching
import app.anibasic.android.data.local.datastore.KeyValueStore
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.NotificationType
import app.anibasic.android.domain.model.ScheduleState
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.phase3.CalendarHiddenIds
import app.anibasic.android.domain.phase3.NotificationPlanner
import app.anibasic.android.domain.phase3.PlannedAlert
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.repository.Phase3Repository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

data class NotificationRunResult(
    val delivered: Int = 0,
    val duplicatesSkipped: Int = 0,
    val quietHoursDeferred: Int = 0,
    val watchingTitles: Int = 0,
    val skippedReason: String? = null,
)

/** Builds the watchlist reminder body from `(currentEpisode, preferredTitle)` pairs in priority order. */
internal fun watchlistReminderBody(entries: List<Pair<Int, String>>): String {
    if (entries.size == 1) {
        val (episode, title) = entries.first()
        return if (episode > 0) {
            "You're on episode $episode of $title."
        } else {
            "$title is waiting for you in Watching."
        }
    }
    return entries.joinToString(", ") { it.second } + " are waiting in Watching."
}

/**
 * Runs one notification pass against verified schedule timestamps only.
 *
 * Sources:
 *  - NEW_EPISODE / UPCOMING_EPISODE / AIRING_SOON come from the cached AniList airing schedule of
 *    titles in Watching (refreshed at the start of the pass, bounded window).
 *  - WATCHLIST_REMINDER nudges about titles already in Watching, at most once per frequency bucket.
 * NEW_SEASON and RECOMMENDATION have settings rows but no background feed, so nothing is posted for
 * them here. Every alert is gated by NotificationPlanner.canDeliver (master switch, category,
 * quiet hours, selected-anime-only, Watching-only, calendar-hidden) and deduplicated by
 * notification_log, so repeated WorkManager runs never repeat the same alert.
 */
@Singleton
class NotificationEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val phase3Repository: Phase3Repository,
    private val libraryRepository: LibraryRepository,
    private val keyValueStore: KeyValueStore,
) {

    fun createChannels() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        NotificationType.entries.forEach { type ->
            val channel = NotificationChannel(
                type.channelId,
                type.channelName,
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = channelDescription(type) }
            manager.createNotificationChannel(channel)
        }
    }

    @SuppressLint("MissingPermission") // Gated by areNotificationsEnabled(); POST_NOTIFICATIONS is requested in settings.
    suspend fun runCheck(nowMillis: Long = System.currentTimeMillis()): NotificationRunResult {
        val settings = phase3Repository.getNotificationSettings()
        if (!settings.masterEnabled) {
            return NotificationRunResult(skippedReason = "Notifications are turned off.")
        }
        if (!areNotificationsEnabled()) {
            return NotificationRunResult(skippedReason = "Notification permission is not granted.")
        }
        val nowSec = nowMillis / 1000L
        // Refresh only titles in Watching; keep any earlier cache when the provider is unreachable.
        runSuspendCatching {
            phase3Repository.refreshScheduleForWatching(
                fromEpochSeconds = nowSec - 2L * 86_400L,
                toEpochSeconds = nowSec + 3L * 86_400L,
            )
        }
        val watching = libraryRepository.observeLibrary(LibraryQuery(status = TrackingStatus.WATCHING)).first()
        val schedules = phase3Repository.observeScheduleCache().first()
        val hidden = CalendarHiddenIds.decode(keyValueStore.get(CalendarHiddenIds.KEY))
        val zone = ZoneId.systemDefault()
        val nowLocal = LocalDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zone)
        val graceMillis = (settings.frequencyHours.coerceIn(1, 24) + 1).toLong() * 3_600_000L

        phase3Repository.pruneNotificationLog(nowMillis - RETAIN_LOG_MILLIS)

        var delivered = 0
        var duplicates = 0
        var quietDeferred = 0

        suspend fun deliver(alert: PlannedAlert, opensAtMillis: Long) {
            if (nowMillis < opensAtMillis) return
            if (nowMillis - opensAtMillis > graceMillis) return
            val doubleKey = "double:${alert.dedupeKey}"
            if (phase3Repository.recordNotification(doubleKey, alert.animeId, alert.type, alert.scheduledFor, nowMillis)) {
                post(alert)
                delivered++
            } else {
                duplicates++
            }
        }

        for (item in watching) {
            val anime = item.anime
            val schedule = schedules[anime.id] ?: continue
            if (schedule.stateEnum != ScheduleState.OK) continue
            for (episode in schedule.episodes) {
                val airingAtMillis = episode.airingAtEpochSeconds * 1000L
                val planned = NotificationPlanner.planForEpisode(
                    animeId = anime.id,
                    title = anime.preferredTitle,
                    episode = episode.episode,
                    airingAtMillis = airingAtMillis,
                    settings = settings,
                    nowMillis = nowMillis,
                )
                for (alert in planned) {
                    if (!NotificationPlanner.canDeliver(
                            settings = settings,
                            type = alert.type,
                            animeId = anime.id,
                            trackedStatus = item.entry.status,
                            hiddenFromCalendar = anime.id in hidden,
                            now = nowLocal,
                        )
                    ) {
                        if (settings.isEnabled(alert.type) && NotificationPlanner.inQuietHours(settings, nowLocal.toLocalTime())) {
                            quietDeferred++
                        }
                        continue
                    }
                    // UPCOMING_EPISODE opens at reminder time; AIRING_SOON opens an hour before airing
                    // (the start of its planning window); NEW_EPISODE opens when the episode has aired.
                    val opensAt = when (alert.type) {
                        NotificationType.AIRING_SOON -> alert.scheduledFor - AIRING_SOON_WINDOW_MILLIS
                        else -> alert.scheduledFor
                    }
                    deliver(alert, opensAt)
                }
            }
        }

        if (settings.watchlistReminderEnabled && watching.isNotEmpty()) {
            val eligible = watching.filter { item ->
                NotificationPlanner.canDeliver(
                    settings = settings,
                    type = NotificationType.WATCHLIST_REMINDER,
                    animeId = item.anime.id,
                    trackedStatus = item.entry.status,
                    hiddenFromCalendar = item.anime.id in hidden,
                    now = nowLocal,
                )
            }
            if (eligible.isNotEmpty()) {
                val titled = eligible.sortedByDescending { it.entry.updatedAt }.take(3)
                val body = watchlistReminderBody(
                    titled.map { it.entry.currentEpisode to it.anime.preferredTitle },
                )
                deliver(
                    PlannedAlert(
                        type = NotificationType.WATCHLIST_REMINDER,
                        animeId = titled.first().anime.id,
                        episode = titled.first().entry.currentEpisode,
                        scheduledFor = nowMillis,
                        title = "Still watching?",
                        body = body,
                        dedupeKey = NotificationPlanner.watchlistBucketKey(settings, nowMillis),
                    ),
                    opensAtMillis = nowMillis,
                )
            }
        }

        return NotificationRunResult(
            delivered = delivered,
            duplicatesSkipped = duplicates,
            quietHoursDeferred = quietDeferred,
            watchingTitles = watching.size,
        )
    }

    private fun areNotificationsEnabled(): Boolean =
        runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }.getOrDefault(false)

    @SuppressLint("MissingPermission") // Callers already verified areNotificationsEnabled().
    private fun post(alert: PlannedAlert) {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val intent = Intent(context, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(context, alert.dedupeKey.hashCode(), intent, flags)
        val notification = NotificationCompat.Builder(context, alert.type.channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(NOTIFICATION_ACCENT)
            .setContentTitle(alert.title)
            .setContentText(alert.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(alert.dedupeKey.hashCode(), notification)
        }
    }

    private fun channelDescription(type: NotificationType): String = when (type) {
        NotificationType.NEW_EPISODE -> "Episodes that have just aired for titles in your Watching list."
        NotificationType.UPCOMING_EPISODE -> "Reminders before an episode airs, using the delay set in Notification settings."
        NotificationType.AIRING_SOON -> "A nudge when an episode is within an hour of airing."
        NotificationType.NEW_SEASON -> "Reserved for new-season announcements; not sent until a verified feed is wired."
        NotificationType.WATCHLIST_REMINDER -> "An occasional nudge about titles waiting in Watching."
        NotificationType.RECOMMENDATION -> "Reserved for interest-based picks; not sent until a verified feed is wired."
    }

    private companion object {
        const val RETAIN_LOG_MILLIS = 21L * 24L * 60L * 60L * 1000L
        const val AIRING_SOON_WINDOW_MILLIS = 60L * 60L * 1000L
        const val NOTIFICATION_ACCENT = 0xFFF0A94B.toInt()
    }
}
