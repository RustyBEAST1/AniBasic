package app.anibasic.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import app.anibasic.android.ui.theme.AniBasicTheme
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.AniType

/**
 * Preview-only showcase for the Phase 3I shared settings/content primitives.
 *
 * Never wired into navigation or production screens and contains no fake app data; the strings
 * describe the components themselves so Android Studio previews can inspect normal, supporting,
 * selected/primary/disabled and long-text states.
 */
@Preview(name = "Phase 3I - settings primitives", widthDp = 400, heightDp = 820, showBackground = true, backgroundColor = 0xFF0B0E12)
@Composable
private fun SharedSettingsPrimitivesPreview() {
    AniBasicTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(vertical = AniSpacingScale.space3),
            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
        ) {
            AniSettingsSectionLabel(text = "Settings section")
            AniSettingsCard {
                AniSettingsLinkRow(
                    icon = Icons.Rounded.Palette,
                    title = "Navigation row",
                    subtitle = "Supporting text explains where this row leads.",
                    onClick = {},
                )
                AniDivider()
                AniSettingsToggleRow(
                    title = "Toggle row on",
                    description = "Supporting copy stays readable on the solid content surface.",
                    checked = true,
                    onCheckedChange = {},
                )
                AniDivider()
                AniSettingsToggleRow(
                    title = "Toggle row off with a longer title that wraps to more than one line",
                    description = "Long descriptions should wrap cleanly without clipping even at larger font scales, while the switch stays reachable on the trailing edge.",
                    checked = false,
                    onCheckedChange = {},
                )
            }
            AniSettingsSectionLabel(text = "Second section")
            AniSettingsCard {
                AniSettingsToggleRow(
                    title = "Grouped row",
                    description = "Short supporting text.",
                    checked = true,
                    onCheckedChange = {},
                )
            }
        }
    }
}

@Preview(name = "Phase 3I - content states", widthDp = 400, heightDp = 900, showBackground = true, backgroundColor = 0xFF0B0E12)
@Composable
private fun SharedContentStatesPreview() {
    AniBasicTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(AniSpacingScale.space5),
            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space4),
        ) {
            AniContentCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Solid content card",
                    style = AniType.cardTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Readable content sits on a solid Gilded Night surface, never on glass. Long body copy wraps naturally inside the card.",
                    style = AniType.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AniEmptyState(
                icon = Icons.Rounded.Bookmarks,
                title = "Empty state with action",
                message = "Supporting copy explains what will appear here and what the single action does.",
                actionLabel = "Primary action",
                onAction = {},
            )
            AniErrorState(
                title = "Error state",
                message = "Supporting copy explains the failure; retry is the single action.",
                onRetry = {},
            )
        }
    }
}

@Preview(name = "Phase 3I - actions and accents", widthDp = 400, heightDp = 560, showBackground = true, backgroundColor = 0xFF0B0E12)
@Composable
private fun SharedActionsAndAccentsPreview() {
    AniBasicTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(AniSpacingScale.space5),
            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space4),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2)) {
                AniActionPill(label = "Tonal action", onClick = {})
                AniActionPill(label = "Primary action", primary = true, onClick = {})
            }
            Row(horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2)) {
                AniActionPill(label = "Disabled action", enabled = false, onClick = {})
                AniActionPill(label = "A long action label that ellipsizes", onClick = {})
            }
            Row(horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2)) {
                AniAccentSwatch(
                    color = Color(0xFFF2CE7A),
                    selected = true,
                    onClick = {},
                    contentDescription = accentSwatchContentDescription("Gold"),
                    label = "Gold",
                )
                AniAccentSwatch(
                    color = Color(0xFF5B8DEF),
                    selected = false,
                    onClick = {},
                    contentDescription = accentSwatchContentDescription("Blue"),
                    label = "Blue",
                )
                AniAccentSwatch(
                    color = Color(0xFF7BD88F),
                    selected = false,
                    onClick = {},
                    contentDescription = accentColorContentDescription(0, AccentSwatchColumns),
                )
            }
        }
    }
}
