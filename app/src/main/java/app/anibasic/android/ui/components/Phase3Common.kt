package app.anibasic.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.AniType
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.Phase3AccentPalette

/** Glass-tinted outlined-field colours shared by editor dialogs and forms. */
@Composable
internal fun phase3FieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = LocalAniSurfaces.current.card,
    unfocusedContainerColor = LocalAniSurfaces.current.card,
    disabledContainerColor = LocalAniSurfaces.current.card,
    errorContainerColor = LocalAniSurfaces.current.card,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    cursorColor = MaterialTheme.colorScheme.primary,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

/**
 * Small labelled status/notice card used for result messages across the Phase 3 screens.
 * Rendered on a solid [AniContentCard] (Phase 3I) instead of the legacy glass card.
 */
@Composable
fun Phase3NoticeCard(
    label: String,
    text: String,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
) {
    AniContentCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        contentPadding = PaddingValues(AniSpacingScale.space4),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = AniType.cardTitleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(AniSpacingScale.space1))
                Text(
                    text = text,
                    style = AniType.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (onDismiss != null) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Dismiss",
                        style = AniType.button,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * Accent swatches for collections and profile customisation, rendered with the shared
 * [AniAccentSwatch] (Phase 3I) in a compact 5-column grid.
 */
@Composable
fun AccentColorPicker(
    selected: Long,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Phase3AccentPalette
    val columns = AccentSwatchColumns
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2)) {
        accentSwatchRows(colors, columns).forEachIndexed { rowIndex, rowColors ->
            Row(horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space1)) {
                rowColors.forEachIndexed { columnIndex, value ->
                    val index = rowIndex * columns + columnIndex
                    AniAccentSwatch(
                        color = Color(value),
                        selected = value == selected,
                        onClick = { onSelect(value) },
                        contentDescription = accentColorContentDescription(index, colors.size),
                    )
                }
            }
        }
    }
}
