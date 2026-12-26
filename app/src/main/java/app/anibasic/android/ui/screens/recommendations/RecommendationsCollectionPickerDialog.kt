package app.anibasic.android.ui.screens.recommendations

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeCollection
import app.anibasic.android.ui.components.AniActionPill
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.AniType
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.pressScale

/**
 * Add-to-collection picker for Recommendations (Phase 3M). The failed-operation message is owned
 * by this dialog and rendered above the bounded collection list, so it is visible while the
 * dialog is open instead of appearing on the screen behind it. The pending anime stays selected
 * after a recoverable failure so "Try again" can repeat the exact operation.
 */
@Composable
internal fun RecommendationCollectionPickerDialog(
    pending: Anime,
    collections: List<AnimeCollection>,
    error: String?,
    onDismiss: () -> Unit,
    onSelectCollection: (Long) -> Unit,
    onRetry: () -> Unit,
) {
    val screenHeight = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp()
    }
    val maxListHeight = (screenHeight * 0.42f).coerceAtLeast(160.dp)
    AlertDialog(
        shape = MaterialTheme.shapes.extraLarge,
        onDismissRequest = onDismiss,
        containerColor = LocalAniSurfaces.current.contentSurfaceRaised,
        title = {
            Text(
                text = RECOMMENDATIONS_PICKER_TITLE,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space3),
            ) {
                Text(
                    text = pickerDescription(pending.preferredTitle),
                    style = AniType.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (error != null) {
                    RecommendationDialogError(
                        message = error,
                        onRetry = onRetry,
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxListHeight),
                    verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
                ) {
                    items(
                        items = collections,
                        key = { collection -> pickerCollectionKey(collection.id) },
                    ) { collection ->
                        RecommendationCollectionRow(
                            collection = collection,
                            animeTitle = pending.preferredTitle,
                            onClick = { onSelectCollection(collection.id) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            AniActionPill(
                label = RECOMMENDATIONS_PICKER_CANCEL,
                onClick = onDismiss,
            )
        },
    )
}

/** Inline picker error panel with a polite live region and an optional real retry action. */
@Composable
private fun RecommendationDialogError(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    val errorColor = MaterialTheme.colorScheme.error
    val shape = RoundedCornerShape(AniRadius.compact)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(errorColor.copy(alpha = 0.12f))
            .border(1.dp, errorColor.copy(alpha = 0.35f), shape)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(AniSpacingScale.space3),
        verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = errorColor,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp),
            )
            Spacer(Modifier.width(AniSpacingScale.space2))
            Text(
                text = message,
                style = AniType.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }
        if (onRetry != null) {
            AniActionPill(
                label = RECOMMENDATIONS_PICKER_RETRY,
                onClick = onRetry,
                leadingIcon = Icons.Rounded.Refresh,
            )
        }
    }
}

@Composable
private fun RecommendationCollectionRow(
    collection: AnimeCollection,
    animeTitle: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .pressScale(interactionSource, 0.985f)
            .clip(RoundedCornerShape(AniRadius.compact))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = pickerCollectionOnClickLabel(animeTitle, collection.name),
                onClick = onClick,
            )
            .padding(horizontal = AniSpacingScale.space1, vertical = AniSpacingScale.space2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = collection.name,
                style = AniType.cardTitleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = collectionCountLabel(collection.items.size),
                style = AniType.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
