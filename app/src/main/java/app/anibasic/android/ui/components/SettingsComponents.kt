package app.anibasic.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.anibasic.android.ui.theme.AniLayout
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.AniType
import app.anibasic.android.ui.theme.aniContentSurface
import app.anibasic.android.ui.theme.pressScale

/**
 * Shared Gilded Night settings primitives (Phase 3I).
 *
 * These are presentation-only: no ViewModels, repositories, persistence keys or business rules.
 * Every surface is a solid `aniContentSurface` (never glass) with [AniType] roles and spacing
 * tokens, so settings-family screens share one visual language.
 */

/** Section heading for grouped settings rows. Uses heading semantics and the section-title role. */
@Composable
fun AniSettingsSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = AniType.sectionTitle,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier
            .padding(
                start = AniSpacingScale.space5,
                end = AniSpacingScale.space5,
                top = AniSpacingScale.space5,
                bottom = AniSpacingScale.space2,
            )
            .semantics { heading() },
    )
}

/**
 * Solid grouped settings card. Replaces the legacy glass [AniCard] for settings groups without
 * changing the row behaviour inside.
 */
@Composable
fun AniSettingsCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = AniSpacingScale.space4,
        vertical = AniSpacingScale.space1,
    ),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AniSpacingScale.space5)
            .aniContentSurface(shape = shape, raised = false)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Settings row with a title, supporting description and a trailing switch. The switch itself is
 * the only toggle target (same behaviour as before); the row keeps a >=48dp minimum height so the
 * text block and switch stay comfortably reachable at larger font scales.
 */
@Composable
fun AniSettingsToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = AniLayout.touchTargetMin)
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
                text = description,
                style = AniType.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(AniSpacingScale.space3))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )
    }
}

/**
 * Settings row that navigates to another screen or opens a dialog. Exposes Role.Button semantics
 * with a press-scale interaction and a trailing chevron.
 */
@Composable
fun AniSettingsLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = AniLayout.touchTargetMin)
            .pressScale(interactionSource, 0.985f)
            .clip(RoundedCornerShape(AniRadius.control))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(vertical = AniSpacingScale.space3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(AniRadius.control))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(AniSpacingScale.space3))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = AniType.cardTitleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(AniSpacingScale.space1))
            Text(
                text = subtitle,
                style = AniType.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(AniSpacingScale.space2))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
    }
}
