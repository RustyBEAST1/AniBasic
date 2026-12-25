package app.anibasic.android.ui.screens.collections

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.AnimeCollection
import app.anibasic.android.domain.model.CollectionAnime
import app.anibasic.android.ui.components.AniActionPill
import app.anibasic.android.ui.components.AniContentCard
import app.anibasic.android.ui.components.AniEmptyState
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.Phase3NoticeCard
import app.anibasic.android.ui.components.RatingBadge
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.SectionHeading
import app.anibasic.android.ui.components.SkeletonBone
import app.anibasic.android.ui.components.SkeletonShimmer
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.AniType
import app.anibasic.android.ui.theme.LocalAniInsets
import app.anibasic.android.ui.theme.OverlayOnArtStrong
import app.anibasic.android.ui.theme.OverlayScrim
import app.anibasic.android.ui.theme.pressScale

/**
 * One custom collection rendered as an artwork-first poster list. Order is manual (move up/down),
 * titles can be added from the library or removed, and the collection itself can be edited or
 * deleted without affecting library entries.
 */
@Composable
fun CollectionDetailScreen(
    onBack: () -> Unit,
    onOpenAnime: (Long) -> Unit,
    viewModel: CollectionDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.deleted) {
        if (state.deleted) onBack()
    }

    val collection = state.collection

    AniScreenScaffold {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = LocalAniInsets.current.contentBottom),
        ) {
            item(key = "cd_top") {
                AniScreenHeader(
                    title = collection?.name ?: "Collection",
                    onBack = onBack,
                )
            }

            state.message?.let { message ->
                item(key = "cd_message") {
                    Phase3NoticeCard(
                        label = "Collection",
                        text = message,
                        onDismiss = { viewModel.dismissMessage() },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }
            }

            when {
                state.isLoading -> item(key = "cd_loading") {
                    CollectionDetailSkeleton(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }

                collection == null -> item(key = "cd_missing") {
                    AniEmptyState(
                        icon = Icons.Rounded.Bookmarks,
                        title = "Collection not found",
                        message = COLLECTION_NOT_FOUND_MESSAGE,
                        actionLabel = "Back",
                        onAction = onBack,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                }

                else -> {
                    item(key = "cd_overview") {
                        CollectionOverviewCard(
                            collection = collection,
                            onAddAnime = { viewModel.openPicker() },
                            onEdit = { viewModel.openEditor() },
                            onDelete = { viewModel.requestDelete() },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        )
                    }

                    if (collection.items.isEmpty()) {
                        item(key = "cd_empty") {
                            AniEmptyState(
                                icon = Icons.Rounded.Bookmarks,
                                title = "Nothing here yet",
                                message = COLLECTION_EMPTY_MESSAGE,
                                actionLabel = "Add anime",
                                onAction = { viewModel.openPicker() },
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            )
                        }
                    } else {
                        item(key = "cd_list_label") {
                            SectionHeading(
                                title = "In this order",
                                subtitle = collectionOrderSubtitle(collection.items.size),
                                modifier = Modifier.padding(top = 18.dp),
                            )
                        }
                        itemsIndexed(
                            items = collection.items,
                            key = { _, item -> collectionItemKey(item.animeId) },
                        ) { index, item ->
                            CollectionItemRow(
                                item = item,
                                position = index + 1,
                                canMoveUp = canMoveCollectionItemUp(index, collection.items.size),
                                canMoveDown = canMoveCollectionItemDown(index, collection.items.size),
                                onOpen = { onOpenAnime(item.animeId) },
                                onMoveUp = { viewModel.moveUp(item.animeId) },
                                onMoveDown = { viewModel.moveDown(item.animeId) },
                                onRemove = { viewModel.removeAnime(item.animeId) },
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.pickerOpen && collection != null) {
        CollectionPickerDialog(
            candidates = state.libraryCandidates,
            error = state.pickerError,
            onDismiss = { viewModel.dismissPicker() },
            onAdd = { anime -> viewModel.addAnime(anime) },
            onRetry = { viewModel.retryPendingAdd() },
        )
    }

    if (state.editorOpen && collection != null) {
        key(collection.id) {
            CollectionEditorDialog(
                editing = collection,
                error = state.editorError,
                onDismiss = { viewModel.dismissEditor() },
                onSave = { name, description, cover, accent, isPublic ->
                    viewModel.saveCollection(name, description, cover, accent, isPublic)
                },
            )
        }
    }

    if (state.confirmDelete && collection != null) {
        CollectionDeleteDialog(
            collection = collection,
            onDismiss = { viewModel.dismissDelete() },
            onConfirm = { viewModel.confirmDelete() },
        )
    }
}

/** Skeleton that mirrors the overview card plus ordered poster rows. */
@Composable
private fun CollectionDetailSkeleton(modifier: Modifier = Modifier) {
    SkeletonShimmer {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space3),
        ) {
            AniContentCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                contentPadding = PaddingValues(0.dp),
            ) {
                SkeletonBone(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp),
                    shape = RoundedCornerShape(topStart = AniRadius.card, topEnd = AniRadius.card),
                )
                Column(
                    modifier = Modifier.padding(AniSpacingScale.space4),
                    verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
                ) {
                    SkeletonBone(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(13.dp),
                    )
                    SkeletonBone(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(13.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2)) {
                        SkeletonBone(modifier = Modifier.size(width = 104.dp, height = 48.dp))
                        SkeletonBone(modifier = Modifier.size(width = 68.dp, height = 48.dp))
                    }
                }
            }
            repeat(3) {
                AniContentCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SkeletonBone(modifier = Modifier.size(width = 24.dp, height = 18.dp))
                        Spacer(Modifier.width(AniSpacingScale.space2))
                        SkeletonBone(
                            modifier = Modifier.size(width = 60.dp, height = 84.dp),
                            shape = RoundedCornerShape(AniRadius.control),
                        )
                        Spacer(Modifier.width(AniSpacingScale.space3))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
                        ) {
                            SkeletonBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.8f)
                                    .height(15.dp),
                            )
                            SkeletonBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(11.dp),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space1)) {
                                SkeletonBone(modifier = Modifier.size(40.dp))
                                SkeletonBone(modifier = Modifier.size(40.dp))
                                SkeletonBone(modifier = Modifier.size(40.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollectionOverviewCard(
    collection: AnimeCollection,
    onAddAnime: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = Color(collection.accentColor)
    val cover = collectionCoverUrl(collection)
    AniContentCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(0.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = 0.8f),
                            MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    ),
                ),
        ) {
            if (cover != null) {
                RemoteArtwork(
                    url = cover,
                    modifier = Modifier.fillMaxSize(),
                    contentDescription = "${collection.name} cover",
                    sizePx = 900 to 400,
                )
            } else {
                Text(
                    text = collectionInitial(collection.name),
                    style = MaterialTheme.typography.displayMedium.copy(fontFamily = AniDisplay),
                    color = OverlayOnArtStrong.copy(alpha = 0.9f),
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(accent),
            )
        }
        Column(modifier = Modifier.padding(AniSpacingScale.space4)) {
            if (collection.description.isNotBlank()) {
                Text(
                    text = collection.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(AniSpacingScale.space3))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
            ) {
                Text(
                    text = collectionCountLabel(collection.items.size),
                    style = AniType.metadata,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (collection.isPublic) {
                Spacer(Modifier.height(AniSpacingScale.space2))
                Text(
                    text = COLLECTION_PUBLIC_FLAG_NOTE,
                    style = AniType.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(AniSpacingScale.space4))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
                verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
            ) {
                AniActionPill(
                    label = "Add anime",
                    onClick = onAddAnime,
                    primary = true,
                    leadingIcon = Icons.Rounded.Add,
                )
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
}

@Composable
private fun CollectionItemRow(
    item: CollectionAnime,
    position: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpen: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    AniContentCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(width = 28.dp, height = 78.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = collectionItemPositionLabel(position),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = AniDisplay, fontSize = 18.sp),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(width = 60.dp, height = 84.dp)
                    .pressScale(interactionSource, 0.95f)
                    .clip(RoundedCornerShape(AniRadius.control))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = collectionOpenLabel(item.title),
                        onClick = onOpen,
                    ),
            ) {
                RemoteArtwork(
                    url = item.posterUrl,
                    modifier = Modifier.fillMaxSize(),
                    contentDescription = "${item.title} poster",
                    sizePx = 180 to 252,
                )
                item.averageRating?.let { rating ->
                    RatingBadge(
                        rating = rating,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(4.dp),
                    )
                }
            }
            Spacer(Modifier.width(AniSpacingScale.space3))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = AniType.cardTitleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(
                        onClickLabel = collectionOpenLabel(item.title),
                        onClick = onOpen,
                    ),
                )
                val meta = collectionItemMeta(item)
                if (meta.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = meta,
                        style = AniType.metadata,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    AniIconButton(
                        icon = Icons.Rounded.ArrowUpward,
                        contentDescription = collectionMoveUpLabel(item.title),
                        onClick = onMoveUp,
                        size = 36.dp,
                        enabled = canMoveUp,
                    )
                    AniIconButton(
                        icon = Icons.Rounded.ArrowDownward,
                        contentDescription = collectionMoveDownLabel(item.title),
                        onClick = onMoveDown,
                        size = 36.dp,
                        enabled = canMoveDown,
                    )
                    AniIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = collectionRemoveLabel(item.title),
                        onClick = onRemove,
                        size = 36.dp,
                    )
                }
            }
        }
    }
}
