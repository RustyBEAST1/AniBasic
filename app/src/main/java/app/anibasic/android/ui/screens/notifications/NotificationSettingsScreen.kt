package app.anibasic.android.ui.screens.notifications

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.NotificationType
import app.anibasic.android.ui.components.AniBackground
import app.anibasic.android.ui.components.ListRowsSkeleton
import app.anibasic.android.ui.components.AniCard
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniPill
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.AniTonalButton
import app.anibasic.android.ui.screens.settings.SectionLabel
import app.anibasic.android.ui.screens.settings.SettingsCard
import app.anibasic.android.ui.screens.settings.ToggleRow
import app.anibasic.android.ui.theme.LocalAppDimensions
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Smart notification settings: Android 13+ permission, master switch, category toggles, reminder
 * lead time, background check frequency, quiet hours and a selected-anime title filter.
 */
@Composable
fun NotificationSettingsScreen(
    onBack: () -> Unit,
    viewModel: NotificationSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dims = LocalAppDimensions.current
    val context = LocalContext.current
    var permissionGranted by remember { mutableStateOf(notificationsAllowed(context)) }
    val settings = state.settings

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionGranted = granted || notificationsAllowed(context)
    }

    LifecycleResumeEffect(Unit) {
        permissionGranted = notificationsAllowed(context)
        onPauseOrDispose { }
    }

    AniBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = dims.bottomBarClearance + 44.dp),
        ) {
            item(key = "notif_top") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .aniSurface(shape = MaterialTheme.shapes.large, elevated = true)
                        .padding(start = 8.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AniIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NOTIFICATIONS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.8.sp,
                        )
                        Text(
                            text = "Smart alerts",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }

            item(key = "notif_intro") {
                Text(
                    text = "Alerts are generated on this device from verified airing times for titles in Watching. Nothing is estimated, and the same episode is never announced twice.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }

            if (state.isLoading) {
                item(key = "notif_loading") {
                    ListRowsSkeleton(rows = 5, rowHeight = 62.dp, contentPadding = PaddingValues(vertical = 4.dp))
                }
            } else {

            item(key = "notif_permission") {
                AniCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 8.dp),
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(
                                    if (permissionGranted) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    },
                                ),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "System access",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (permissionGranted) "Allowed" else "Blocked",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (permissionGranted) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (permissionGranted) {
                            "Notifications are allowed"
                        } else {
                            "Notifications are blocked at system level"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (permissionGranted) {
                            "Alerts still depend on the switches below, battery optimisations and whether the device lets the background check run."
                        } else {
                            "Nothing can be delivered until Android permits notifications for AniBasic. Grant it here or in system settings."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!permissionGranted) {
                        Spacer(Modifier.height(10.dp))
                        AniTonalButton(
                            text = if (needsRuntimePermission(context)) "Allow notifications" else "Open system settings",
                            onClick = {
                                if (needsRuntimePermission(context)) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }
                                    permissionGranted = notificationsAllowed(context)
                                }
                            },
                        )
                    }
                }
            }

            item(key = "notif_master") {
                Column {
                    SectionLabel("Master switch")
                    SettingsCard {
                        ToggleRow(
                            title = "Smart notifications",
                            description = "Off cancels the scheduled background check. Existing alerts on the lock screen are left alone.",
                            checked = settings.masterEnabled,
                            onCheckedChange = { viewModel.setMasterEnabled(it) },
                        )
                    }
                }
            }

            item(key = "notif_categories") {
                Column {
                    SectionLabel("Categories")
                    SettingsCard {
                        NotificationType.entries.forEachIndexed { index, type ->
                            ToggleRow(
                                title = type.label,
                                description = categoryDescription(type),
                                checked = settings.categoryEnabled(type),
                                onCheckedChange = { viewModel.setCategoryEnabled(type, it) },
                            )
                            if (index < NotificationType.entries.lastIndex) {
                                ThinDivider()
                            }
                        }
                    }
                }
            }

            item(key = "notif_timing") {
                Column {
                    SectionLabel("Timing")
                    SettingsCard {
                        StepperRow(
                            title = "Reminder lead time",
                            value = "${settings.reminderMinutes} min before airing",
                            description = "How early the upcoming-episode reminder fires, from 5 to 120 minutes.",
                            canDecrease = settings.reminderMinutes > 5,
                            canIncrease = settings.reminderMinutes < 120,
                            onDecrease = { viewModel.setReminderMinutes(settings.reminderMinutes - 5) },
                            onIncrease = { viewModel.setReminderMinutes(settings.reminderMinutes + 5) },
                        )
                        ThinDivider()
                        StepperRow(
                            title = "Check frequency",
                            value = "Every ${settings.frequencyHours} hour${if (settings.frequencyHours == 1) "" else "s"}",
                            description = "How often the background check may run while online (1 to 24 hours). Also sets how often a watchlist nudge can repeat.",
                            canDecrease = settings.frequencyHours > 1,
                            canIncrease = settings.frequencyHours < 24,
                            onDecrease = { viewModel.setFrequencyHours(settings.frequencyHours - 1) },
                            onIncrease = { viewModel.setFrequencyHours(settings.frequencyHours + 1) },
                        )
                    }
                }
            }

            item(key = "notif_quiet") {
                Column {
                    SectionLabel("Quiet hours")
                    SettingsCard {
                        ToggleRow(
                            title = "Quiet hours",
                            description = "No alerts during this window in your local time (${ZoneId.systemDefault().id}). Alerts that fall inside it are skipped, not saved for later.",
                            checked = settings.quietHoursEnabled,
                            onCheckedChange = { viewModel.setQuietHoursEnabled(it) },
                        )
                        if (settings.quietHoursEnabled) {
                            ThinDivider()
                            StepperRow(
                                title = "Quiet from",
                                value = formatHour(settings.quietStartHour),
                                description = null,
                                canDecrease = true,
                                canIncrease = true,
                                onDecrease = { viewModel.setQuietStartHour((settings.quietStartHour + 23) % 24) },
                                onIncrease = { viewModel.setQuietStartHour((settings.quietStartHour + 1) % 24) },
                            )
                            ThinDivider()
                            StepperRow(
                                title = "Quiet until",
                                value = formatHour(settings.quietEndHour),
                                description = if (settings.quietStartHour == settings.quietEndHour) {
                                    "Start and end match, so quiet hours are currently not blocking anything."
                                } else {
                                    "A window that ends earlier than it starts wraps past midnight."
                                },
                                canDecrease = true,
                                canIncrease = true,
                                onDecrease = { viewModel.setQuietEndHour((settings.quietEndHour + 23) % 24) },
                                onIncrease = { viewModel.setQuietEndHour((settings.quietEndHour + 1) % 24) },
                            )
                        }
                    }
                }
            }

            item(key = "notif_selected") {
                Column {
                    SectionLabel("Title filter")
                    SettingsCard {
                        ToggleRow(
                            title = "Only selected anime",
                            description = "Alert only for the Watching titles you tick. Other titles stay silent.",
                            checked = settings.selectedOnly,
                            onCheckedChange = { viewModel.setSelectedOnly(it) },
                        )
                        if (settings.selectedOnly) {
                            ThinDivider()
                            Spacer(Modifier.height(10.dp))
                            if (state.watchingTitles.isEmpty()) {
                                Text(
                                    text = "Nothing is in Watching yet. Move a title to Watching and it will appear here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    state.watchingTitles.forEach { entry ->
                                        AniPill(
                                            label = entry.title,
                                            selected = entry.animeId in settings.selectedAnimeIds,
                                            onClick = { viewModel.toggleSelectedAnime(entry.animeId) },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "${settings.selectedAnimeIds.count { id -> state.watchingTitles.any { it.animeId == id } }} of ${state.watchingTitles.size} watching titles selected.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "notif_log") {
                Column {
                    SectionLabel("Recent alerts")
                    SettingsCard {
                        if (state.recentLog.isEmpty()) {
                            Text(
                                text = "No alerts have been delivered yet. The background check runs at most once per frequency window while the device is online.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            state.recentLog.forEachIndexed { index, entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = typeLabel(entry.type),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = entry.dedupeKey,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = formatStamp(entry.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (index < state.recentLog.lastIndex) ThinDivider()
                            }
                        }
                    }
                }
            }

            item(key = "notif_footnote") {
                Text(
                    text = "Completed, dropped and hidden titles never alert, and nothing is sent for a title without a provider schedule. Android may delay background checks in Doze or battery-saver mode, so an alert can arrive later than the exact airing minute.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 26.dp, vertical = 22.dp),
                )
            }
            }
        }
    }
}

private fun notificationsAllowed(context: Context): Boolean =
    runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }.getOrDefault(false)

private fun needsRuntimePermission(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

private fun categoryDescription(type: NotificationType): String = when (type) {
    NotificationType.NEW_EPISODE -> "An episode for a Watching title has aired (within the last 48 hours when the check runs)."
    NotificationType.UPCOMING_EPISODE -> "A reminder ahead of a scheduled episode on a Watching title."
    NotificationType.AIRING_SOON -> "A scheduled episode on a Watching title starts within the hour."
    NotificationType.NEW_SEASON -> "New season announcements. No verified feed is wired for this category yet, so nothing is sent."
    NotificationType.WATCHLIST_REMINDER -> "An occasional nudge about a title still in Watching. At most once per frequency window."
    NotificationType.RECOMMENDATION -> "New anime matching your interests. No background feed is wired for this category yet, so nothing is sent."
}

private fun typeLabel(raw: String): String =
    runCatching { NotificationType.valueOf(raw).label }.getOrDefault(raw)

private fun formatHour(hour: Int): String = String.format(Locale.US, "%02d:00", hour.coerceIn(0, 23))

private fun formatStamp(epochMillis: Long): String =
    DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.getDefault())
        .format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))

@Composable
private fun ThinDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

@Composable
private fun StepperRow(
    title: String,
    value: String,
    description: String?,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            if (description != null) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        if (canDecrease) {
            AniIconButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Decrease $title",
                onClick = onDecrease,
                size = 38.dp,
                filled = true,
            )
            Spacer(Modifier.width(6.dp))
        }
        if (canIncrease) {
            AniIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Increase $title",
                onClick = onIncrease,
                size = 38.dp,
                filled = true,
            )
        }
    }
}
