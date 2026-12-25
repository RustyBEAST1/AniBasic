package app.anibasic.android.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.BuildConfig
import app.anibasic.android.domain.model.ConflictPolicy
import app.anibasic.android.domain.model.ExtendedThemeMode
import app.anibasic.android.domain.model.PreferredTitleLanguage
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.ui.components.AniAccentSwatch
import app.anibasic.android.ui.components.AniActionPill
import app.anibasic.android.ui.components.AniChoiceRow
import app.anibasic.android.ui.components.AniDivider
import app.anibasic.android.ui.components.AniPill
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.AniSettingsCard
import app.anibasic.android.ui.components.AniSettingsLinkRow
import app.anibasic.android.ui.components.AniSettingsSectionLabel
import app.anibasic.android.ui.components.AniSettingsToggleRow
import app.anibasic.android.ui.components.ChoiceRowKind
import app.anibasic.android.ui.components.Phase3NoticeCard
import app.anibasic.android.ui.components.accentSwatchContentDescription
import app.anibasic.android.ui.theme.AccentPreset
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.AniType
import app.anibasic.android.ui.theme.LocalAniInsets

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences

    AniScreenScaffold {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 4.dp,
                bottom = LocalAniInsets.current.contentBottom,
            ),
        ) {
            item(key = "settings_top") {
                AniScreenHeader(
                    title = "Settings",
                    subtitle = "Accounts, appearance, catalog sync and on-device data.",
                    onBack = onBack,
                )
            }

            state.statusMessage?.let { message ->
                item(key = "settings_message") {
                    Phase3NoticeCard(
                        label = "Notice",
                        text = message,
                        modifier = Modifier
                            .padding(horizontal = AniSpacingScale.space5)
                            .padding(bottom = AniSpacingScale.space3),
                    )
                }
            }

            // ---- Appearance shortcut + inline theme controls -------------------------------
            item(key = "appearance_section") {
                Column {
                    AniSettingsSectionLabel("Appearance")
                    AniSettingsCard {
                        AniSettingsLinkRow(
                            icon = Icons.Rounded.Palette,
                            title = "Look, layout & typography",
                            subtitle = settingsAppearanceSummary(
                                state.extendedThemeMode,
                                state.accentPalette,
                            ),
                            onClick = onOpenAppearance,
                        )
                        AniDivider()
                        Text(
                            text = "Theme",
                            style = AniType.cardTitleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space3,
                                bottom = AniSpacingScale.space2,
                            ),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
                            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
                        ) {
                            ExtendedThemeMode.entries.forEach { mode ->
                                AniPill(
                                    label = mode.label,
                                    selected = state.extendedThemeMode == mode,
                                    onClick = { viewModel.setExtendedThemeMode(mode) },
                                )
                            }
                        }
                        Text(
                            text = "Accent",
                            style = AniType.cardTitleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space4,
                                bottom = AniSpacingScale.space2,
                            ),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
                            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space1),
                        ) {
                            AccentPreset.entries.forEach { preset ->
                                AniAccentSwatch(
                                    color = preset.primaryDark,
                                    selected = state.accentPreset == preset,
                                    onClick = { viewModel.setAccentPreset(preset) },
                                    contentDescription = accentSwatchContentDescription(preset.label),
                                    label = preset.label,
                                )
                            }
                        }
                        Spacer(Modifier.height(AniSpacingScale.space2))
                        AniDivider()
                        Text(
                            text = "Preferred anime title",
                            style = AniType.cardTitleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space3,
                                bottom = AniSpacingScale.space1,
                            ),
                        )
                        Text(
                            text = "Used across Discover, Search, Library, Calendar, details and reminders. Missing translations fall back to the catalog's other title.",
                            style = AniType.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(AniSpacingScale.space2))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
                            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
                        ) {
                            PreferredTitleLanguage.entries.forEach { language ->
                                AniPill(
                                    label = language.label,
                                    selected = state.preferredTitleLanguage == language,
                                    onClick = { viewModel.setPreferredTitleLanguage(language) },
                                )
                            }
                        }
                        Spacer(Modifier.height(AniSpacingScale.space2))
                    }
                }
            }

            // ---- Accounts -----------------------------------------------------------------
            item(key = "accounts_section") {
                Column {
                    AniSettingsSectionLabel("Accounts")
                    AniSettingsCard {
                        Text(
                            text = "AniList sign-in opens inside the app. MyAnimeList opens your browser to approve access. Kitsu has no public browser sign-in, so AniBasic asks for your Kitsu credentials once inside the app.",
                            style = AniType.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space3,
                                bottom = AniSpacingScale.space1,
                            ),
                        )
                        Provider.entries.forEachIndexed { index, provider ->
                            val account = state.accounts[provider]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = AniSpacingScale.space3),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = provider.displayName,
                                        style = AniType.cardTitleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(Modifier.height(AniSpacingScale.space1))
                                    Text(
                                        text = accountStatusText(account),
                                        style = AniType.metadata,
                                        color = if (account != null) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.width(AniSpacingScale.space3))
                                if (account != null) {
                                    AniActionPill(
                                        label = "Disconnect",
                                        onClick = { viewModel.requestDisconnectProvider(provider) },
                                    )
                                } else {
                                    AniActionPill(
                                        label = "Connect",
                                        primary = true,
                                        onClick = { viewModel.connectProvider(provider) },
                                    )
                                }
                            }
                            if (index < Provider.entries.lastIndex) AniDivider()
                        }
                    }
                }
            }

            // ---- Catalog & sync -----------------------------------------------------------
            item(key = "catalog_section") {
                Column {
                    AniSettingsSectionLabel("Catalog & sync")
                    AniSettingsCard {
                        Text(
                            text = "Default catalog",
                            style = AniType.cardTitleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space3,
                                bottom = AniSpacingScale.space1,
                            ),
                        )
                        Text(
                            text = "Used for Discover, Browse and new searches.",
                            style = AniType.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(AniSpacingScale.space2))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
                            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
                        ) {
                            Provider.entries.forEach { provider ->
                                AniPill(
                                    label = provider.displayName,
                                    selected = prefs.defaultCatalogProvider == provider,
                                    onClick = { viewModel.setDefaultCatalogProvider(provider) },
                                )
                            }
                        }
                        Spacer(Modifier.height(AniSpacingScale.space2))
                        AniDivider()
                        AniSettingsToggleRow(
                            title = "Sync automatically after connecting",
                            description = "Run a first sync as soon as an account finishes linking.",
                            checked = prefs.autoSyncOnConnect,
                            onCheckedChange = { viewModel.setAutoSyncOnConnect(it) },
                        )
                        AniDivider()
                        AniSettingsToggleRow(
                            title = "High-quality artwork only",
                            description = "Prefer sharp, large posters. Smaller provider images are used only when nothing better exists.",
                            checked = prefs.highQualityArtworkOnly,
                            onCheckedChange = { viewModel.setHighQualityArtworkOnly(it) },
                        )
                        AniDivider()
                        AniSettingsToggleRow(
                            title = "Show Anime Trailers",
                            description = "Show a trailer card on anime details when the catalog has one. Turn off to hide it and skip loading trailer data.",
                            checked = prefs.showTrailers,
                            onCheckedChange = { viewModel.setShowTrailers(it) },
                        )
                    }
                }
            }

            item(key = "conflict_section") {
                Column {
                    AniSettingsSectionLabel("When devices disagree")
                    AniSettingsCard {
                        Text(
                            text = "Conflict policy",
                            style = AniType.cardTitleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(
                                top = AniSpacingScale.space3,
                                bottom = AniSpacingScale.space1,
                            ),
                        )
                        ConflictPolicy.entries.forEach { policy ->
                            AniChoiceRow(
                                title = policy.label,
                                description = policy.description,
                                kind = ChoiceRowKind.Radio,
                                selected = prefs.conflictPolicy == policy,
                                onClick = { viewModel.setConflictPolicy(policy) },
                            )
                        }
                        Spacer(Modifier.height(AniSpacingScale.space1))
                    }
                }
            }

            // ---- Data ---------------------------------------------------------------------
            item(key = "data_section") {
                Column {
                    AniSettingsSectionLabel("Data on this device")
                    AniSettingsCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = AniSpacingScale.space3),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Search history",
                                    style = AniType.cardTitleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(AniSpacingScale.space1))
                                Text(
                                    text = "Recent searches shown on the Search screen.",
                                    style = AniType.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(AniSpacingScale.space3))
                            AniActionPill(
                                label = "Clear",
                                onClick = { viewModel.requestClearSearchHistory() },
                            )
                        }
                    }
                }
            }

            item(key = "settings_footer") {
                Text(
                    text = settingsVersionFooter(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                    style = AniType.metadata,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = AniSpacingScale.space5,
                            vertical = AniSpacingScale.space6,
                        ),
                )
            }
        }
    }

    if (state.showKitsuLoginDialog) {
        KitsuSignInDialog(
            onDismiss = { viewModel.dismissKitsuDialog() },
            onSignIn = { email, password -> viewModel.signInKitsu(email, password) },
        )
    }

    if (state.showAniListCallbackDialog) {
        AniListCallbackDialog(
            onDismiss = { viewModel.dismissAniListDialog() },
            onComplete = { input -> viewModel.completeAniListRedirect(input) },
        )
    }

    state.aniListAuthUrl?.let { authUrl ->
        AniListSignInDialog(
            authUrl = authUrl,
            onRedirect = { viewModel.completeAniListRedirect(it) },
            onDismiss = { viewModel.dismissAniListAuth() },
            onPasteInstead = { viewModel.openAniListManualEntry() },
        )
    }

    state.pendingDestructive?.let { action ->
        DestructiveConfirmDialog(
            title = settingsDestructiveTitle(action),
            message = settingsDestructiveMessage(action),
            confirmLabel = settingsDestructiveConfirmLabel(action),
            busy = state.destructiveInProgress,
            error = state.destructiveError,
            onConfirm = { viewModel.confirmDestructiveAction() },
            onDismiss = { viewModel.dismissDestructiveAction() },
        )
    }
}

// Compatibility aliases kept for NotificationSettingsScreen and ProfileCustomizeScreen, which
// import these shared Settings primitives. New code should use the AniSettings* components.
@Composable
internal fun SectionLabel(text: String) = AniSettingsSectionLabel(text)

@Composable
internal fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    AniSettingsCard(modifier = modifier, content = content)
}

@Composable
internal fun SettingLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    AniSettingsLinkRow(
        icon = icon,
        title = title,
        subtitle = subtitle,
        onClick = onClick,
    )
}

@Composable
internal fun ToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    AniSettingsToggleRow(
        title = title,
        description = description,
        checked = checked,
        onCheckedChange = onCheckedChange,
    )
}
