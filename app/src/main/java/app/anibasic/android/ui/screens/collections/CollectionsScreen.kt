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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.AnimeCollection
import app.anibasic.android.ui.components.AniActionPill
import app.anibasic.android.ui.components.AniContentCard
import app.anibasic.android.ui.components.AniEmptyState
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.Phase3NoticeCard
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.SkeletonBone
import app.anibasic.android.ui.components.SkeletonShimmer
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.AniType
import app.anibasic.android.ui.theme.LocalAniInsets
import app.anibasic.android.ui.theme.OverlayOnArtMuted
import app.anibasic.android.ui.theme.OverlayOnArtStrong
import app.anibasic.android.ui.theme.OverlayScrim
import app.anibasic.android.ui.theme.pressScale

private const val COLLECTIONS_EMPTY_MESSAGE =
    "Start one for a rainy-day list, a studio retrospective or the titles you keep recommending to friends. You can reorder titles inside each collection at any time."

/** Custom collections list: create, edit and delete collections without touching the library. */
@Composable
fun CollectionsScreen(
    onBack: () -> Unit,
    onOpenCollection: (Long) -> Unit,
    viewModel: CollectionsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    AniScreenScaffold {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = LocalAniInsets.current.contentBottom),
        ) {
            item(key = "col_top") {
                AniScreenHeader(
                    title = "Collections",
                    onBack = onBack,
                    subtitle = collectionsSubtitle(state.collections.size, state.isLoading),
                    trailing = {
                        AniIconButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = "New collection",
                            onClick = { viewModel.openCreate() },
                            filled = true,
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

            when {
                state.isLoading -> item(key = "col_loading") {
                    CollectionsSkeleton(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }

                state.collections.isEmpty() -> item(key = "col_empty") {
                    AniEmptyState(
                        icon = Icons.Rounded.Bookmarks,
                        title = "No collections yet",
                        message = COLLECTIONS_EMPTY_MESSAGE,
                        actionLabel = "New collection",
                        onAction = { viewModel.openCreate() },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                }

                else -> items(
                    items = state.collections,
                    key = { collection -> collectionListKey(collection.id) },
                ) { collection ->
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
                error = state.editorError,
                onDismiss = { viewModel.dismissEditor() },
                onSave = { name, description, cover, accent, isPublic ->
                    viewModel.saveCollection(state.editing?.id, name, description, cover, accent, isPublic)
                },
            )
        }
    }

    state.pendingDelete?.let { target ->
        CollectionDeleteDialog(
            collection = target,
            onDismiss = { viewModel.dismissDelete() },
            onConfirm = { viewModel.confirmDelete() },
        )
    }
}

/** Skeleton that mirrors the solid cover card layout, so nothing jumps when real data arrives. */
@Composable
private fun CollectionsSkeleton(modifier: Modifier = Modifier) {
    SkeletonShimmer {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space3),
        ) {
            repeat(3) {
                AniContentCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    SkeletonBone(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp),
                        shape = RoundedCornerShape(topStart = AniRadius.card, topEnd = AniRadius.card),
                    )
                    Column(
                        modifier = Modifier.padding(horizontal = AniSpacingScale.space4, vertical = AniSpacingScale.space3),
                        verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
                    ) {
                        SkeletonBone(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height(16.dp),
                        )
                        SkeletonBone(
                            modifier = Modifier
                                .fillMaxWidth(0.8f)
                                .height(12.dp),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2)) {
                            SkeletonBone(modifier = Modifier.size(width = 64.dp, height = 32.dp))
                            SkeletonBone(modifier = Modifier.size(width = 64.dp, height = 32.dp))
                        }
                    }
                }
            }
        }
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
    val cover = collectionCoverUrl(collection)
    val interactionSource = remember { MutableInteractionSource() }
    AniContentCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(0.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
                .pressScale(interactionSource, 0.985f)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = collectionOpenLabel(collection.name),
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
                    text = collectionInitial(collection.name),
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
                        style = AniType.bodySmall,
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
                        text = collectionCountLabel(collection.items.size),
                        style = AniType.metadata,
                        color = OverlayOnArtMuted,
                    )
                    Box(
                        modifier = Modifier
                            .size(3.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )
                    Text(
                        text = collectionVisibilityLabel(collection.isPublic),
                        style = AniType.metadata,
                        color = OverlayOnArtMuted,
                    )
                }
            }
        }
        // Solid accent strip in the collection's own colour.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(accent),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AniSpacingScale.space3, vertical = AniSpacingScale.space2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
        ) {
            AniActionPill(
                label = "Open",
                onClick = onClick,
                primary = true,
            )
            Spacer(Modifier.weight(1f))
            AniActionPill(
                label = "Edit",
                onClick = onEdit,
            )
            AniActionPill(
                label = "Delete",
                onClick = onDelete,
            )
        }
    }
}
