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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.NotificationType
import app.anibasic.android.ui.components.AniActionPill
import app.anibasic.android.ui.components.AniChoiceRow
import app.anibasic.android.ui.components.AniContentCard
import app.anibasic.android.ui.components.AniDivider
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.AniSettingsCard
import app.anibasic.android.ui.components.AniSettingsSectionLabel
import app.anibasic.android.ui.components.AniSettingsToggleRow
import app.anibasic.android.ui.components.ChoiceRowKind
import app.anibasic.android.ui.components.ListRowsSkeleton
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.AniType
import app.anibasic.android.ui.theme.LocalAniInsets

/**
 * Smart notification settings: Android 13+ permission, master switch, category toggles, reminder
 * lead time, background check frequency, quiet hours and a selected-anime title filter.
 *
 * Phase 3L redesign: solid Gilded Night cards, shared settings rows, lazy watching-title rows and
 * humanized recent-alert subtitles. The permission flow, ViewModel operations and queued
 * persistence/scheduling behaviour are unchanged.
 */
@Composable
fun NotificationSettingsScreen(
    onBack: () -> Unit,
    viewModel: NotificationSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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

    val access = notificationAccessPresentation(
        granted = permissionGranted,
        needsRuntimePermission = needsRuntimePermission(context),
    )

    AniScreenScaffold {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = LocalAniInsets.current.contentBottom),
        ) {
            item(key = "notif_top") {
                AniScreenHeader(
                    title = NOTIFICATION_HEADER_TITLE,
                    onBack = onBack,
                    subtitle = NOTIFICATION_HEADER_SUBTITLE,
                )
            }

            if (state.isLoading) {
                item(key = "notif_loading") {
                    ListRowsSkeleton(rows = 5, rowHeight = 62.dp, contentPadding = PaddingValues(vertical = 4.dp))
                }
            } else {
                item(key = "notif_permission") {
                    NotificationAccessCard(
                        access = access,
                        onAction = {
                            if (access.needsRuntimePermission) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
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

                item(key = "notif_master") {
                    Column {
                        AniSettingsSectionLabel("Master switch")
                        AniSettingsCard {
                            AniSettingsToggleRow(
                                title = NOTIFICATION_MASTER_TITLE,
                                description = NOTIFICATION_MASTER_DESCRIPTION,
                                checked = settings.masterEnabled,
                                onCheckedChange = { viewModel.setMasterEnabled(it) },
                            )
                        }
                    }
                }

                item(key = "notif_categories") {
                    Column {
                        AniSettingsSectionLabel("Categories")
                        AniSettingsCard {
                            NotificationType.entries.forEachIndexed { index, type ->
                                AniSettingsToggleRow(
                                    title = type.label,
                                    description = categoryDescription(type),
                                    checked = settings.categoryEnabled(type),
                                    onCheckedChange = { viewModel.setCategoryEnabled(type, it) },
                                )
                                if (index < NotificationType.entries.lastIndex) {
                                    AniDivider()
                                }
                            }
                        }
                    }
                }

                item(key = "notif_timing") {
                    val reminderBounds = reminderStepperBounds(settings.reminderMinutes)
                    val frequencyBounds = frequencyStepperBounds(settings.frequencyHours)
                    Column {
                        AniSettingsSectionLabel("Timing")
                        AniSettingsCard {
                            StepperRow(
                                title = "Reminder lead time",
                                value = reminderLeadLabel(settings.reminderMinutes),
                                description = NOTIFICATION_REMINDER_DESCRIPTION,
                                canDecrease = reminderBounds.canDecrease,
                                canIncrease = reminderBounds.canIncrease,
                                onDecrease = { viewModel.setReminderMinutes(settings.reminderMinutes - 5) },
                                onIncrease = { viewModel.setReminderMinutes(settings.reminderMinutes + 5) },
                            )
                            AniDivider()
                            StepperRow(
                                title = "Check frequency",
                                value = frequencyLabel(settings.frequencyHours),
                                description = NOTIFICATION_FREQUENCY_DESCRIPTION,
                                canDecrease = frequencyBounds.canDecrease,
                                canIncrease = frequencyBounds.canIncrease,
                                onDecrease = { viewModel.setFrequencyHours(settings.frequencyHours - 1) },
                                onIncrease = { viewModel.setFrequencyHours(settings.frequencyHours + 1) },
                            )
                        }
                    }
                }

                item(key = "notif_quiet") {
                    Column {
                        AniSettingsSectionLabel("Quiet hours")
                        AniSettingsCard {
                            AniSettingsToggleRow(
                                title = "Quiet hours",
                                description = quietHoursDescription(),
                                checked = settings.quietHoursEnabled,
                                onCheckedChange = { viewModel.setQuietHoursEnabled(it) },
                            )
                            if (settings.quietHoursEnabled) {
                                AniDivider()
                                StepperRow(
                                    title = "Quiet from",
                                    value = formatNotificationHour(settings.quietStartHour),
                                    description = null,
                                    canDecrease = true,
                                    canIncrease = true,
                                    onDecrease = { viewModel.setQuietStartHour((settings.quietStartHour + 23) % 24) },
                                    onIncrease = { viewModel.setQuietStartHour((settings.quietStartHour + 1) % 24) },
                                )
                                AniDivider()
                                StepperRow(
                                    title = "Quiet until",
                                    value = formatNotificationHour(settings.quietEndHour),
                                    description = quietWindowDescription(
                                        settings.quietStartHour,
                                        settings.quietEndHour,
                                    ),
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
                        AniSettingsSectionLabel("Title filter")
                        AniSettingsCard {
                            AniSettingsToggleRow(
                                title = NOTIFICATION_SELECTED_ONLY_TITLE,
                                description = NOTIFICATION_SELECTED_ONLY_DESCRIPTION,
                                checked = settings.selectedOnly,
                                onCheckedChange = { viewModel.setSelectedOnly(it) },
                            )
                        }
                    }
                }

                if (settings.selectedOnly) {
                    if (state.watchingTitles.isEmpty()) {
                        item(key = "notif_selected_empty") {
                            NotificationHintCard(text = NOTIFICATION_WATCHING_EMPTY)
                        }
                    } else {
                        item(key = "notif_selected_summary") {
                            Text(
                                text = selectedWatchingSummary(
                                    selectedCount = selectedWatchingCount(settings, state.watchingTitles),
                                    totalCount = state.watchingTitles.size,
                                ),
                                style = AniType.metadata,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(
                                    start = AniSpacingScale.space6,
                                    end = AniSpacingScale.space6,
                                    top = AniSpacingScale.space2,
                                    bottom = AniSpacingScale.space1,
                                ),
                            )
                        }
                        items(
                            items = state.watchingTitles,
                            key = { entry -> "notif_title_${entry.animeId}" },
                        ) { entry ->
                            NotificationWatchingTitleRow(
                                entry = entry,
                                selected = entry.animeId in settings.selectedAnimeIds,
                                onToggle = { viewModel.toggleSelectedAnime(entry.animeId) },
                            )
                        }
                    }
                }

                item(key = "notif_log") {
                    Column {
                        AniSettingsSectionLabel("Recent alerts")
                        AniSettingsCard {
                            if (state.recentLog.isEmpty()) {
                                Text(
                                    text = NOTIFICATION_RECENT_EMPTY,
                                    style = AniType.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = AniSpacingScale.space3),
                                )
                            } else {
                                state.recentLog.forEachIndexed { index, entry ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = AniSpacingScale.space3),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = notificationTypeLabel(entry.type),
                                                style = AniType.cardTitleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Spacer(Modifier.height(AniSpacingScale.space1))
                                            Text(
                                                text = notificationAlertSubtitle(entry, state.watchingTitles),
                                                style = AniType.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Spacer(Modifier.width(AniSpacingScale.space3))
                                        Text(
                                            text = formatNotificationStamp(entry.createdAt),
                                            style = AniType.metadata,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                    if (index < state.recentLog.lastIndex) AniDivider()
                                }
                            }
                        }
                    }
                }

                item(key = "notif_footnote") {
                    Text(
                        text = NOTIFICATION_FOOTNOTE,
                        style = AniType.tinyLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(
                            start = AniSpacingScale.space5,
                            end = AniSpacingScale.space5,
                            top = AniSpacingScale.space5,
                            bottom = AniSpacingScale.space5,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationAccessCard(
    access: NotificationAccessPresentation,
    onAction: () -> Unit,
) {
    val statusColor = if (access.granted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.error
    }
    AniContentCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AniSpacingScale.space5)
            .padding(top = AniSpacingScale.space2),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(AniSpacingScale.space4),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(statusColor),
            )
            Spacer(Modifier.width(AniSpacingScale.space2))
            Text(
                text = "System access",
                style = AniType.metadata,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = access.statusLabel,
                style = AniType.metadata,
                color = statusColor,
            )
        }
        Spacer(Modifier.height(AniSpacingScale.space2))
        Text(
            text = access.title,
            style = AniType.cardTitleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(AniSpacingScale.space1))
        Text(
            text = access.detail,
            style = AniType.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (access.actionLabel != null) {
            Spacer(Modifier.height(AniSpacingScale.space3))
            AniActionPill(
                label = access.actionLabel,
                onClick = onAction,
                primary = true,
            )
        }
    }
}

@Composable
private fun NotificationHintCard(text: String) {
    AniContentCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AniSpacingScale.space5)
            .padding(top = AniSpacingScale.space1),
        contentPadding = PaddingValues(AniSpacingScale.space4),
    ) {
        Text(
            text = text,
            style = AniType.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NotificationWatchingTitleRow(
    entry: WatchingTitle,
    selected: Boolean,
    onToggle: () -> Unit,
) {
    AniContentCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AniSpacingScale.space5)
            .padding(bottom = AniSpacingScale.space1),
        contentPadding = PaddingValues(horizontal = AniSpacingScale.space3, vertical = 0.dp),
    ) {
        AniChoiceRow(
            title = entry.title,
            description = watchingTitleDescription(entry),
            kind = ChoiceRowKind.Checkbox,
            selected = selected,
            onClick = onToggle,
        )
    }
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
            .padding(vertical = AniSpacingScale.space3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = AniType.cardTitleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(AniSpacingScale.space1))
            Text(
                text = value,
                style = AniType.metadata,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            if (description != null) {
                Spacer(Modifier.height(AniSpacingScale.space1))
                Text(
                    text = description,
                    style = AniType.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(AniSpacingScale.space2))
        AniIconButton(
            icon = Icons.Rounded.Remove,
            contentDescription = "Decrease $title",
            onClick = onDecrease,
            size = 38.dp,
            filled = true,
            enabled = canDecrease,
        )
        Spacer(Modifier.width(AniSpacingScale.space1))
        AniIconButton(
            icon = Icons.Rounded.Add,
            contentDescription = "Increase $title",
            onClick = onIncrease,
            size = 38.dp,
            filled = true,
            enabled = canIncrease,
        )
    }
}

private fun notificationsAllowed(context: Context): Boolean =
    runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }.getOrDefault(false)

private fun needsRuntimePermission(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
