package app.anibasic.android.ui.screens.notifications

import app.anibasic.android.domain.model.NotificationLog
import app.anibasic.android.domain.model.NotificationSettings
import app.anibasic.android.domain.model.NotificationType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

class NotificationPresentationTest {

    private val zone: ZoneId = ZoneId.of("UTC")
    private val locale: Locale = Locale.US
    private val stampMillis: Long = Instant.parse("2026-01-02T10:30:00Z").toEpochMilli()
    private val watching = listOf(
        WatchingTitle(animeId = 7L, title = "Frieren", currentEpisode = 3),
        WatchingTitle(animeId = 8L, title = "Cowboy Bebop", currentEpisode = 0),
    )

    private fun log(
        type: String = NotificationType.NEW_EPISODE.name,
        animeId: Long? = 7L,
        scheduledFor: Long = stampMillis,
        dedupeKey: String = "double:released_7_3",
    ) = NotificationLog(
        dedupeKey = dedupeKey,
        animeId = animeId,
        type = type,
        scheduledFor = scheduledFor,
        createdAt = scheduledFor,
    )

    // ------------------------------------------------------------------ settings defaults and category mapping

    @Test
    fun `default settings match the documented notification defaults`() {
        val defaults = NotificationSettings()
        assertTrue(defaults.masterEnabled)
        assertTrue(defaults.newEpisodeEnabled)
        assertTrue(defaults.upcomingReminderEnabled)
        assertFalse(defaults.airingSoonEnabled)
        assertFalse(defaults.newSeasonEnabled)
        assertFalse(defaults.watchlistReminderEnabled)
        assertFalse(defaults.recommendationsEnabled)
        assertEquals(30, defaults.reminderMinutes)
        assertEquals(6, defaults.frequencyHours)
        assertTrue(defaults.quietHoursEnabled)
        assertEquals(22, defaults.quietStartHour)
        assertEquals(7, defaults.quietEndHour)
        assertFalse(defaults.selectedOnly)
        assertTrue(defaults.selectedAnimeIds.isEmpty())
    }

    @Test
    fun `category mapping reads the category flag independent of the master switch`() {
        val defaults = NotificationSettings()
        assertTrue(defaults.categoryEnabled(NotificationType.NEW_EPISODE))
        assertTrue(defaults.categoryEnabled(NotificationType.UPCOMING_EPISODE))
        assertFalse(defaults.categoryEnabled(NotificationType.AIRING_SOON))
        assertFalse(defaults.categoryEnabled(NotificationType.NEW_SEASON))
        assertFalse(defaults.categoryEnabled(NotificationType.WATCHLIST_REMINDER))
        assertFalse(defaults.categoryEnabled(NotificationType.RECOMMENDATION))

        val allOff = NotificationSettings(
            newEpisodeEnabled = false,
            upcomingReminderEnabled = false,
            airingSoonEnabled = false,
            newSeasonEnabled = false,
            watchlistReminderEnabled = false,
            recommendationsEnabled = false,
        )
        NotificationType.entries.forEach { target ->
            val onlyTarget = allOff.copy(
                newEpisodeEnabled = target == NotificationType.NEW_EPISODE,
                upcomingReminderEnabled = target == NotificationType.UPCOMING_EPISODE,
                airingSoonEnabled = target == NotificationType.AIRING_SOON,
                newSeasonEnabled = target == NotificationType.NEW_SEASON,
                watchlistReminderEnabled = target == NotificationType.WATCHLIST_REMINDER,
                recommendationsEnabled = target == NotificationType.RECOMMENDATION,
            )
            NotificationType.entries.forEach { type ->
                assertEquals(target == type, onlyTarget.categoryEnabled(type))
            }
        }

        // The master switch is persisted separately; category rows stay editable while it is off.
        assertTrue(NotificationSettings(masterEnabled = false).categoryEnabled(NotificationType.NEW_EPISODE))
    }

    // ------------------------------------------------------------------ notification access card

    @Test
    fun `allowed access shows status without an action button`() {
        val access = notificationAccessPresentation(granted = true, needsRuntimePermission = true)
        assertTrue(access.granted)
        assertEquals("Allowed", access.statusLabel)
        assertNull(access.actionLabel)
        assertFalse(access.needsRuntimePermission)
        assertTrue(access.detail.isNotBlank())
    }

    @Test
    fun `blocked access asks for the runtime permission on Android 13 and otherwise opens system settings`() {
        val runtime = notificationAccessPresentation(granted = false, needsRuntimePermission = true)
        assertFalse(runtime.granted)
        assertEquals("Blocked", runtime.statusLabel)
        assertEquals("Allow notifications", runtime.actionLabel)
        assertTrue(runtime.needsRuntimePermission)

        val settings = notificationAccessPresentation(granted = false, needsRuntimePermission = false)
        assertFalse(settings.granted)
        assertEquals("Blocked", settings.statusLabel)
        assertEquals("Open system settings", settings.actionLabel)
        assertFalse(settings.needsRuntimePermission)
        assertTrue(settings.detail.contains("Android"))
    }

    // ------------------------------------------------------------------ stepper bounds and labels

    @Test
    fun `stepper bounds disable each end at its limit and stay enabled in between`() {
        assertFalse(reminderStepperBounds(5).canDecrease)
        assertTrue(reminderStepperBounds(5).canIncrease)
        assertTrue(reminderStepperBounds(120).canDecrease)
        assertFalse(reminderStepperBounds(120).canIncrease)
        assertTrue(reminderStepperBounds(30).canDecrease)
        assertTrue(reminderStepperBounds(30).canIncrease)
        assertFalse(reminderStepperBounds(4).canDecrease)
        assertFalse(reminderStepperBounds(121).canIncrease)

        assertFalse(frequencyStepperBounds(1).canDecrease)
        assertTrue(frequencyStepperBounds(1).canIncrease)
        assertTrue(frequencyStepperBounds(24).canDecrease)
        assertFalse(frequencyStepperBounds(24).canIncrease)
        assertTrue(frequencyStepperBounds(6).canDecrease)
        assertTrue(frequencyStepperBounds(6).canIncrease)
        assertFalse(frequencyStepperBounds(0).canDecrease)
        assertFalse(frequencyStepperBounds(25).canIncrease)
    }

    @Test
    fun `timing labels and hours format consistently`() {
        assertEquals("30 min before airing", reminderLeadLabel(30))
        assertEquals("Every 1 hour", frequencyLabel(1))
        assertEquals("Every 6 hours", frequencyLabel(6))
        assertEquals("00:00", formatNotificationHour(0))
        assertEquals("07:00", formatNotificationHour(7))
        assertEquals("22:00", formatNotificationHour(22))
        assertEquals("00:00", formatNotificationHour(-2))
        assertEquals("23:00", formatNotificationHour(99))
        assertTrue(quietHoursDescription("Europe/London").contains("Europe/London"))
        assertTrue(quietHoursDescription("Europe/London").contains("local time"))
        assertEquals(NOTIFICATION_QUIET_START_END_DESCRIPTION, quietWindowDescription(5, 5))
        assertEquals(NOTIFICATION_QUIET_WRAP_DESCRIPTION, quietWindowDescription(22, 7))
    }

    @Test
    fun `watching selection counts only ids still present and describes episode progress`() {
        val settings = NotificationSettings(selectedAnimeIds = setOf(7L, 8L, 99L))
        assertEquals(2, selectedWatchingCount(settings, watching))
        assertEquals(0, selectedWatchingCount(NotificationSettings(), watching))
        assertEquals("2 of 2 watching titles selected.", selectedWatchingSummary(2, 2))
        assertEquals("Watching \u00B7 Episode 3", watchingTitleDescription(watching[0]))
        assertEquals("Watching", watchingTitleDescription(watching[1]))
    }

    @Test
    fun `every category has distinct honest copy`() {
        val descriptions = NotificationType.entries.map { categoryDescription(it) }
        assertTrue(descriptions.all { it.isNotBlank() })
        assertEquals(descriptions.size, descriptions.toSet().size)
        assertTrue(categoryDescription(NotificationType.NEW_SEASON).contains("No verified feed"))
        assertTrue(categoryDescription(NotificationType.RECOMMENDATION).contains("No background feed"))
        assertTrue(categoryDescription(NotificationType.WATCHLIST_REMINDER).contains("frequency window"))
    }

    // ------------------------------------------------------------------ recent alerts and H-03

    @Test
    fun `type labels humanize known values and hide raw keys`() {
        NotificationType.entries.forEach { type ->
            assertEquals(type.label, notificationTypeLabel(type.name))
            assertEquals(type.label, notificationTypeLabel("  " + type.name.lowercase() + "  "))
        }
        assertEquals("Notification", notificationTypeLabel("double:legacy-key"))
        assertEquals("Notification", notificationTypeLabel("released_42"))
    }

    @Test
    fun `stamp formats UTC time and hides missing timestamps`() {
        assertEquals("Jan 2, 10:30", formatNotificationStamp(stampMillis, zone, locale))
        assertEquals("", formatNotificationStamp(0L, zone, locale))
        assertEquals("", formatNotificationStamp(-50L, zone, locale))
    }

    @Test
    fun `episode subtitles use the watching title and scheduled stamp when available`() {
        val newEpisode = log(type = NotificationType.NEW_EPISODE.name)
        assertEquals(
            "Frieren aired Jan 2, 10:30",
            notificationAlertSubtitle(newEpisode, watching, zone, locale),
        )
        assertEquals(
            "Episode aired Jan 2, 10:30",
            notificationAlertSubtitle(newEpisode.copy(animeId = 999L), watching, zone, locale),
        )
        assertEquals(
            "Frieren aired",
            notificationAlertSubtitle(newEpisode.copy(scheduledFor = 0L), watching, zone, locale),
        )
        assertEquals(
            "Episode aired",
            notificationAlertSubtitle(newEpisode.copy(animeId = null, scheduledFor = 0L), watching, zone, locale),
        )

        val upcoming = log(type = NotificationType.UPCOMING_EPISODE.name)
        assertEquals(
            "Frieren reminder for Jan 2, 10:30",
            notificationAlertSubtitle(upcoming, watching, zone, locale),
        )
        assertEquals(
            "Reminder for Jan 2, 10:30",
            notificationAlertSubtitle(upcoming.copy(animeId = null), watching, zone, locale),
        )
        assertEquals(
            "Frieren reminder",
            notificationAlertSubtitle(upcoming.copy(scheduledFor = 0L), watching, zone, locale),
        )
        assertEquals(
            "Upcoming episode reminder",
            notificationAlertSubtitle(upcoming.copy(animeId = null, scheduledFor = 0L), watching, zone, locale),
        )
    }

    @Test
    fun `airing soon and non-episode subtitles never leak the dedupe key`() {
        val airing = log(type = NotificationType.AIRING_SOON.name, dedupeKey = "double:soon_7_3")
        assertEquals("Frieren airing Jan 2, 10:30", notificationAlertSubtitle(airing, watching, zone, locale))
        assertEquals(
            "Frieren airing soon",
            notificationAlertSubtitle(airing.copy(scheduledFor = 0L), watching, zone, locale),
        )
        assertEquals(
            "Airing at Jan 2, 10:30",
            notificationAlertSubtitle(airing.copy(animeId = null), watching, zone, locale),
        )
        assertEquals(
            "Airing soon",
            notificationAlertSubtitle(airing.copy(animeId = null, scheduledFor = 0L), watching, zone, locale),
        )

        assertEquals(
            "New season announcement",
            notificationAlertSubtitle(log(type = NotificationType.NEW_SEASON.name, dedupeKey = "new-season-key"), watching, zone, locale),
        )
        assertEquals(
            "Watchlist nudge for Frieren",
            notificationAlertSubtitle(log(type = NotificationType.WATCHLIST_REMINDER.name, dedupeKey = "watchlist_77"), watching, zone, locale),
        )
        assertEquals(
            "Watchlist nudge",
            notificationAlertSubtitle(
                log(type = NotificationType.WATCHLIST_REMINDER.name, animeId = null, dedupeKey = "watchlist_77"),
                watching,
                zone,
                locale,
            ),
        )
        assertEquals(
            "Recommendation from your library",
            notificationAlertSubtitle(log(type = NotificationType.RECOMMENDATION.name, dedupeKey = "recommendation_1"), watching, zone, locale),
        )
    }

    @Test
    fun `unknown stored alert types fall back without showing raw type or dedupe key`() {
        val unknown = log(
            type = "FUTURE_CATEGORY",
            dedupeKey = "double:secret_dedupe_key_42",
        )
        val subtitle = notificationAlertSubtitle(unknown, watching, zone, locale)
        assertEquals("Delivered on this device", subtitle)
        assertFalse(subtitle.contains("FUTURE_CATEGORY"))
        assertFalse(subtitle.contains("double:"))
        assertFalse(subtitle.contains("secret_dedupe_key_42"))

        val known = notificationAlertSubtitle(log(), watching, zone, locale)
        assertFalse(known.contains("double:"))
        assertFalse(known.contains("released_7_3"))
        assertNotEquals("", known)
    }
}
