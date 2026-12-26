package app.anibasic.android.ui.screens.collections

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.AnimeCollection
import app.anibasic.android.ui.components.AccentColorPicker
import app.anibasic.android.ui.components.AniBackground
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.components.ListRowsSkeleton
import app.anibasic.android.ui.components.AniCard
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniMetaChip
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.EmptyStateView
import app.anibasic.android.ui.components.Phase3NoticeCard
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.phase3FieldColors
import app.anibasic.android.ui.screens.settings.ToggleRow
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.OverlayOnArtMuted
import app.anibasic.android.ui.theme.OverlayOnArtStrong
import app.anibasic.android.ui.theme.OverlayScrim
import app.anibasic.android.ui.theme.LocalAniWorld
import app.anibasic.android.ui.theme.pressScale

/** Custom collections list: create, edit and delete collections without touching the library. */
@Composable
fun CollectionsScreen(
    onBack: () -> Unit,
    onOpenCollection: (Long) -> Unit,
    viewModel: CollectionsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dims = LocalAppDimensions.current

    AniBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = dims.bottomBarClearance + 28.dp),
        ) {
            item(key = "col_top") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .aniSurface(shape = MaterialTheme.shapes.large, elevated = true)
                        .padding(start = 8.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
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
                            text = "LIBRARY",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.8.sp,
                        )
                        Text(
                            text = "Collections",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }

            state.message?.let { message ->
                item(key = "col_message") {
                    Phase3NoticeCard(
                        label = "Collections",
                        text = message,
                        onDismiss = { viewModel.dismissMessage() },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }
            }

            if (state.isLoading) {
                item(key = "col_loading") {
                    ListRowsSkeleton(rows = 4, rowHeight = 92.dp, contentPadding = PaddingValues(vertical = 4.dp))
                }
            } else if (state.collections.isEmpty()) {
                item(key = "col_empty") {
                    Column(modifier = Modifier.padding(top = 22.dp)) {
                        EmptyStateView(
                            title = "No collections yet",
                            message = "Start one for a rainy-day list, a studio retrospective or the titles you keep recommending to friends. You can reorder titles inside each collection at any time.",
                            actionLabel = "New collection",
                            onAction = { viewModel.openCreate() },
                        )
                    }
                }
            } else {
                items(state.collections, key = { "col_${it.id}" }) { collection ->
                    CollectionCard(
                        collection = collection,
                        onClick = { onOpenCollection(collection.id) },
                        onEdit = { viewModel.openEdit(collection) },
                        onDelete = { viewModel.requestDelete(collection) },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }

    if (state.editorOpen) {
        key(state.editing?.id) {
            CollectionEditorDialog(
                editing = state.editing,
                onDismiss = { viewModel.dismissEditor() },
                onSave = { name, description, cover, accent, isPublic ->
                    viewModel.saveCollection(state.editing?.id, name, description, cover, accent, isPublic)
                },
            )
        }
    }

    state.pendingDelete?.let { target ->
        AlertDialog(
            shape = MaterialTheme.shapes.extraLarge,
            onDismissRequest = { viewModel.dismissDelete() },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = "Delete \"${target.name}\"?",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Text(
                    text = "This removes the collection and its ${target.items.size} saved title${if (target.items.size == 1) "" else "s"}. Nothing is removed from your library, your tracking entries or any connected provider account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmDelete() }) {
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissDelete() }) {
                    Text(
                        text = "Keep",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
    }
}

@Composable
private fun CollectionCard(
    collection: AnimeCollection,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = Color(collection.accentColor)
    val cover = collection.coverImageUrl ?: collection.items.firstOrNull()?.posterUrl
    val world = LocalAniWorld.current
    val interactionSource = remember { MutableInteractionSource() }
    AniCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(0.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp)
                .pressScale(interactionSource, 0.985f)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = 0.72f),
                            MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.colorScheme.surface,
                        ),
                    ),
                ),
        ) {
            if (cover != null) {
                RemoteArtwork(
                    url = cover,
                    modifier = Modifier.fillMaxSize(),
                    contentDescription = "${collection.name} cover",
                    sizePx = 640 to 400,
                )
            } else {
                Text(
                    text = collection.name.trim().take(1).uppercase(),
                    style = MaterialTheme.typography.displayMedium.copy(fontFamily = AniDisplay),
                    color = OverlayOnArtStrong.copy(alpha = 0.88f),
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            // Ink scrim so the title stays legible over any poster art.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to OverlayScrim.copy(alpha = 0.10f),
                            0.45f to Color.Transparent,
                            0.72f to OverlayScrim.copy(alpha = 0.72f),
                            1.0f to OverlayScrim.copy(alpha = 0.94f),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 13.dp),
            ) {
                Text(
                    text = collection.name,
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = AniDisplay),
                    fontWeight = FontWeight.Bold,
                    color = OverlayOnArtStrong,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (collection.description.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = collection.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = OverlayOnArtStrong.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(7.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${collection.items.size} title${if (collection.items.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = OverlayOnArtMuted,
                    )
                    Box(
                        modifier = Modifier
                            .size(3.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )
                    Text(
                        text = if (collection.isPublic) "Public" else "Private",
                        style = MaterialTheme.typography.labelMedium,
                        color = OverlayOnArtMuted.copy(alpha = 0.8f),
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(accent, world.accentSecondary, accent.copy(alpha = 0.2f)),
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Open collection",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
            )
            TextButton(onClick = onEdit, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                Text(
                    text = "Edit",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                Text(
                    text = "Delete",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Shared create/edit form. [editing] null means a new collection. */
@Composable
internal fun CollectionEditorDialog(
    editing: AnimeCollection?,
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
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = if (editing == null) "New collection" else "Edit collection",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    colors = phase3FieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 400) description = it },
                    label = { Text("Description (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    colors = phase3FieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = cover,
                    onValueChange = { cover = it },
                    label = { Text("Cover image URL (optional)") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    colors = phase3FieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Leave the cover blank to use the first poster in the collection. Only https:// links are saved.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Accent colour",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                AccentColorPicker(selected = accent, onSelect = { accent = it })
                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    title = "Public collection",
                    description = "Marks the collection as shareable. AniBasic has no public profile links yet, so this flag is stored with the collection and nothing is uploaded.",
                    checked = isPublic,
                    onCheckedChange = { isPublic = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, description, cover, accent, isPublic) },
                enabled = name.isNotBlank(),
            ) {
                Text(
                    text = if (editing == null) "Create" else "Save",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (name.isNotBlank()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}
