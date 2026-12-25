package app.anibasic.android.ui.screens.collections

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeCollection
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.ui.components.AccentColorPicker
import app.anibasic.android.ui.components.AniActionPill
import app.anibasic.android.ui.components.AniSettingsToggleRow
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.phase3FieldColors
import app.anibasic.android.ui.theme.AniLayout
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.AniType
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.pressScale

/**
 * Collection dialogs extracted from CollectionsScreen (Phase 3J): the shared create/edit form,
 * the shared delete confirmation and the lazy add-from-library picker.
 *
 * Every error is rendered inside the dialog that owns the failed operation, so validation and
 * picker failures are visible while the dialog is open instead of being hidden behind it.
 */

/** Inline dialog error panel with a polite live region and an optional retry action. */
@Composable
internal fun CollectionDialogError(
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
                label = "Try again",
                onClick = onRetry,
                leadingIcon = Icons.Rounded.Refresh,
            )
        }
    }
}

/** Shared create/edit form. [editing] null means a new collection; [error] shows inside the dialog. */
@Composable
internal fun CollectionEditorDialog(
    editing: AnimeCollection?,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, coverImageUrl: String?, accentColor: Long, isPublic: Boolean) -> Unit,
) {
    var name by rememberSaveable(editing?.id) { mutableStateOf(editing?.name ?: "") }
    var description by rememberSaveable(editing?.id) { mutableStateOf(editing?.description ?: "") }
    var cover by rememberSaveable(editing?.id) { mutableStateOf(editing?.coverImageUrl ?: "") }
    var accent by rememberSaveable(editing?.id) { mutableLongStateOf(editing?.accentColor ?: 0xFFF2CE7A) }
    var isPublic by rememberSaveable(editing?.id) { mutableStateOf(editing?.isPublic ?: false) }

    AlertDialog(
        shape = MaterialTheme.shapes.extraLarge,
        onDismissRequest = onDismiss,
        containerColor = LocalAniSurfaces.current.contentSurfaceRaised,
        title = {
            Text(
                text = collectionEditorTitle(editing),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space3),
            ) {
                if (error != null) {
                    CollectionDialogError(message = error)
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= COLLECTION_NAME_MAX_LENGTH) name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    colors = phase3FieldColors(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= COLLECTION_DESCRIPTION_MAX_LENGTH) description = it },
                    label = { Text("Description (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    colors = phase3FieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space1)) {
                    OutlinedTextField(
                        value = cover,
                        onValueChange = { cover = it },
                        label = { Text("Cover image URL (optional)") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        colors = phase3FieldColors(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = COLLECTION_COVER_HELP,
                        style = AniType.tinyLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "Accent colour",
                    style = AniType.cardTitleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                AccentColorPicker(selected = accent, onSelect = { accent = it })
                AniSettingsToggleRow(
                    title = "Public collection",
                    description = COLLECTION_PUBLIC_TOGGLE_DESCRIPTION,
                    checked = isPublic,
                    onCheckedChange = { isPublic = it },
                )
            }
        },
        confirmButton = {
            AniActionPill(
                label = collectionEditorConfirmLabel(editing),
                onClick = { onSave(name, description, cover, accent, isPublic) },
                primary = true,
                enabled = name.isNotBlank(),
            )
        },
        dismissButton = {
            AniActionPill(
                label = "Cancel",
                onClick = onDismiss,
            )
        },
    )
}

/** Shared delete confirmation; the caller owns which collection is pending. */
@Composable
internal fun CollectionDeleteDialog(
    collection: AnimeCollection,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        shape = MaterialTheme.shapes.extraLarge,
        onDismissRequest = onDismiss,
        containerColor = LocalAniSurfaces.current.contentSurfaceRaised,
        title = {
            Text(
                text = deleteCollectionTitle(collection.name),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Text(
                text = deleteCollectionMessage(collection),
                style = AniType.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = AniLayout.touchTargetMin),
            ) {
                Text(
                    text = "Delete",
                    style = AniType.button,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = AniLayout.touchTargetMin),
            ) {
                Text(
                    text = "Keep",
                    style = AniType.button,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}

/**
 * Lazy add-from-library picker. Candidates are rendered in a bounded [LazyColumn] with stable
 * anime-id keys; the picker error and its retry action stay at the top of the active dialog.
 */
@Composable
internal fun CollectionPickerDialog(
    candidates: List<LibraryItem>,
    error: String?,
    onDismiss: () -> Unit,
    onAdd: (Anime) -> Unit,
    onRetry: (() -> Unit)? = null,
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
                text = "Add from library",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxListHeight),
                verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
            ) {
                if (error != null) {
                    item(key = "picker_error") {
                        CollectionDialogError(message = error, onRetry = onRetry)
                    }
                }
                if (candidates.isEmpty()) {
                    item(key = "picker_empty") {
                        Text(
                            text = COLLECTION_PICKER_EMPTY_MESSAGE,
                            style = AniType.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    item(key = "picker_hint") {
                        Text(
                            text = COLLECTION_PICKER_HINT,
                            style = AniType.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(
                        items = candidates,
                        key = { candidate -> collectionCandidateKey(candidate.anime.id) },
                    ) { candidate ->
                        CollectionPickerRow(
                            candidate = candidate,
                            onClick = { onAdd(candidate.anime) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            AniActionPill(
                label = "Close",
                onClick = onDismiss,
            )
        },
    )
}

@Composable
private fun CollectionPickerRow(
    candidate: LibraryItem,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val anime = candidate.anime
    val poster = anime.posterImage ?: anime.coverImage
    val title = anime.preferredTitle
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .pressScale(interactionSource, 0.985f)
            .clip(RoundedCornerShape(AniRadius.compact))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = "Add $title",
                onClick = onClick,
            )
            .padding(horizontal = AniSpacingScale.space1, vertical = AniSpacingScale.space2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 38.dp, height = 54.dp)
                .clip(RoundedCornerShape(AniRadius.tiny))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (!poster.isNullOrBlank()) {
                RemoteArtwork(
                    url = poster,
                    modifier = Modifier.fillMaxSize(),
                    contentDescription = null,
                    sizePx = 114 to 162,
                )
            } else {
                Text(
                    text = collectionInitial(title),
                    style = AniType.cardTitleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(Modifier.width(AniSpacingScale.space3))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = AniType.cardTitleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = candidate.entry.status.label,
                style = AniType.metadata,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
