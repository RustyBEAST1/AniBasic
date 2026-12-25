package app.anibasic.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.AniType
import app.anibasic.android.ui.theme.SwatchCheckInk
import app.anibasic.android.ui.theme.aniContentSurface

/**
 * Shared Gilded Night content primitives (Phase 3I).
 *
 * Solid, content-first surfaces for cards, empty/error states and accent swatches. Presentation
 * only: callers own all copy, state and callbacks.
 */

/** Number of accent swatches per row in the shared compact picker grid. */
const val AccentSwatchColumns: Int = 5

/** Splits accent colours into balanced rows for [AniAccentSwatch] grids. */
fun accentSwatchRows(colors: List<Long>, columns: Int = AccentSwatchColumns): List<List<Long>> {
    if (colors.isEmpty()) return emptyList()
    return colors.chunked(columns.coerceAtLeast(1))
}

/** Accessibility label for a named accent swatch such as "Midnight accent". */
fun accentSwatchContentDescription(label: String): String = label + " accent"

/** Accessibility label for an unlabelled accent swatch in the shared compact picker grid. */
fun accentColorContentDescription(index: Int, total: Int): String =
    "Accent colour " + (index + 1) + " of " + total

/**
 * Solid content container. Prefer this over the legacy glass [AniCard] for readable content
 * cards, notices and grouped rows. Callers control width via [modifier] and padding via
 * [contentPadding].
 */
@Composable
fun AniContentCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    raised: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(AniSpacingScale.space4),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .aniContentSurface(shape = shape, raised = raised)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Compact solid empty state: gold medallion icon, heading, supporting copy and an optional
 * single primary action. Follows the Library/Discover pattern without fake data.
 */
@Composable
fun AniEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val gold = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.large, raised = true)
            .padding(horizontal = AniSpacingScale.space5, vertical = AniSpacingScale.space6),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(gold.copy(alpha = 0.14f))
                .border(1.dp, gold.copy(alpha = 0.34f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = gold,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = title,
            style = AniType.sectionTitle,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = message,
            style = AniType.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(AniSpacingScale.space1))
            AniPrimaryButton(text = actionLabel, onClick = onAction)
        }
    }
}

/**
 * Compact solid error state: error medallion, heading, message and a single retry action.
 * Callers supply the message and keep their own retry wiring.
 */
@Composable
fun AniErrorState(
    title: String,
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    retryLabel: String = "Try again",
) {
    val error = MaterialTheme.colorScheme.error
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.large, raised = true)
            .padding(horizontal = AniSpacingScale.space5, vertical = AniSpacingScale.space6),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(error.copy(alpha = 0.14f))
                .border(1.dp, error.copy(alpha = 0.32f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = error,
                modifier = Modifier.size(26.dp),
            )
        }
        Text(
            text = title,
            style = AniType.sectionTitle,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = message,
            style = AniType.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(AniSpacingScale.space1))
        AniPrimaryButton(text = retryLabel, onClick = onRetry, icon = Icons.Rounded.Refresh)
    }
}

/**
 * Shared single-select accent swatch: 38dp painted circle inside a >=48dp touch target, with a
 * 2dp selected ring and inner ink dot (selection is never colour alone). Pass [label] for a
 * captioned swatch; leave it null for the compact unlabelled picker grid.
 */
@Composable
fun AniAccentSwatch(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(AniRadius.compact))
            .semantics(mergeDescendants = true) {
                role = Role.RadioButton
                this.selected = selected
                this.contentDescription = contentDescription
            }
            .clickable(onClick = onClick)
            .padding(horizontal = AniSpacingScale.space1, vertical = AniSpacingScale.space1),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onBackground
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(SwatchCheckInk),
                    )
                }
            }
        }
        if (label != null) {
            Spacer(Modifier.height(AniSpacingScale.space1))
            Text(
                text = label,
                style = AniType.tinyLabel,
                color = if (selected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
