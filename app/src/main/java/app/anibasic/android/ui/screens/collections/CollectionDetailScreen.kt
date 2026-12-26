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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
import app.anibasic.android.ui.components.AniBackground
import app.anibasic.android.ui.theme.AniRadius
import androidx.compose.foundation.lazy.grid.GridCells
import app.anibasic.android.ui.components.GridSkeleton
import app.anibasic.android.ui.components.AniCard
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniMetaChip
import app.anibasic.android.ui.components.AniPrimaryButton
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.AniTonalButton
import app.anibasic.android.ui.components.EmptyStateView
import app.anibasic.android.ui.components.Phase3NoticeCard
import app.anibasic.android.ui.components.RatingBadge
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.SectionHeading
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.theme.LocalAppDimensions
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
    val dims = LocalAppDimensions.current

    LaunchedEffect(state.deleted) {
        if (state.deleted) onBack()
    }

    val collection = state.collection

    AniBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = dims.bottomBarClearance + 28.dp),
        ) {
            item(key = "cd_top") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .aniSurface(shape = MaterialTheme.shapes.large, elevated = true)
                        .padding(start = 8.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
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
                            text = "COLLECTION",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.8.sp,
                        )
                        Text(
                            text = collection?.name ?: "Collection",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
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
                state.isLoading -> {
                    item(key = "cd_loading") {
                        GridSkeleton(
                            columns = GridCells.Adaptive(minSize = 104.dp),
                            itemCount = 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(430.dp),
                        )
                    }
                }

                collection == null -> {
                    item(key = "cd_missing") {
                        Column(modifier = Modifier.padding(top = 24.dp)) {
                            EmptyStateView(
                                title = "Collection not found",
                                message = "It may have been deleted. Your library and tracked anime are unaffected.",
                                actionLabel = "Back",
                                onAction = onBack,
                            )
                        }
                    }
                }

                else -> {
                    item(key = "cd_hero") {
                        CollectionHeroCard(
                            collection = collection,
                            onAddAnime = { viewModel.openPicker() },
                            onEdit = { viewModel.openEditor() },
                            onDelete = { viewModel.requestDelete() },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        )
                    }

                    if (collection.items.isEmpty()) {
                        item(key = "cd_empty") {
                            Column(modifier = Modifier.padding(top = 18.dp)) {
                                EmptyStateView(
                                    title = "Nothing here yet",
                                    message = "Add titles from your library and drag them into the order you want. Titles keep their own tracking status - being in a collection doesn't change it.",
                                    actionLabel = "Add anime",
                                    onAction = { viewModel.openPicker() },
                                )
                            }
                        }
                    } else {
                        item(key = "cd_list_label") {
                            SectionHeading(
                                title = "In this order",
                                subtitle = "${collection.items.size} title${if (collection.items.size == 1) "" else "s"} · use the arrows to reorder",
                                modifier = Modifier.padding(top = 18.dp),
                            )
                        }
                        itemsIndexed(
                            items = collection.items,
                            key = { _, item -> "cd_item_${item.animeId}" },
                        ) { index, item ->
                            CollectionItemRow(
                                item = item,
                                position = index + 1,
                                canMoveUp = index > 0,
                                canMoveDown = index < collection.items.lastIndex,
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
        AlertDialog(
            shape = MaterialTheme.shapes.extraLarge,
            onDismissRequest = { viewModel.dismissPicker() },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = "Add from library",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (state.libraryCandidates.isEmpty()) {
                        Text(
                            text = "Every title in your library is already in this collection. Add more anime from Discover or Search first.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = "Pick a title to append it to the end of the collection.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        state.libraryCandidates.forEach { candidate ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(AniRadius.compact))
                                    .clickable { viewModel.addAnime(candidate.anime) }
                                    .padding(vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RemoteArtwork(
                                    url = candidate.anime.posterImage ?: candidate.anime.coverImage,
                                    modifier = Modifier
                                        .size(width = 38.dp, height = 54.dp)
                                        .clip(RoundedCornerShape(AniRadius.tiny)),
                                    contentDescription = null,
                                    sizePx = 114 to 162,
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = candidate.anime.preferredTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = candidate.entry.status.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissPicker() }) {
                    Text(
                        text = "Close",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
    }

    if (state.editorOpen && collection != null) {
        key(collection.id) {
            CollectionEditorDialog(
                editing = collection,
                onDismiss = { viewModel.dismissEditor() },
                onSave = { name, description, cover, accent, isPublic ->
                    viewModel.saveCollection(name, description, cover, accent, isPublic)
                },
            )
        }
    }

    if (state.confirmDelete && collection != null) {
        AlertDialog(
            shape = MaterialTheme.shapes.extraLarge,
            onDismissRequest = { viewModel.dismissDelete() },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = "Delete \"${collection.name}\"?",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Text(
                    text = "The collection and its ${collection.items.size} saved title${if (collection.items.size == 1) "" else "s"} are removed from AniBasic. Nothing is removed from your library, your tracking entries or any connected provider account.",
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
private fun CollectionHeroCard(
    collection: AnimeCollection,
    onAddAnime: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = Color(collection.accentColor)
    val cover = collection.coverImageUrl ?: collection.items.firstOrNull()?.posterUrl
    AniCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        elevated = true,
        contentPadding = PaddingValues(0.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.8f), MaterialTheme.colorScheme.surfaceVariant),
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
                    text = collection.name.trim().take(1).uppercase(),
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White.copy(alpha = 0.9f),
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
        Column(modifier = Modifier.padding(16.dp)) {
            if (collection.description.isNotBlank()) {
                Text(
                    text = collection.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AniMetaChip(
                    label = "${collection.items.size} title${if (collection.items.size == 1) "" else "s"}",
                    accent = accent,
                )
                AniMetaChip(
                    label = if (collection.isPublic) "Marked public" else "Private",
                    accent = accent,
                )
            }
            if (collection.isPublic) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "AniBasic has no public profile or sharing links yet, so 'public' is only a saved flag on this device - nothing is uploaded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AniPrimaryButton(
                    text = "Add anime",
                    onClick = onAddAnime,
                    icon = Icons.Rounded.Add,
                )
                AniTonalButton(text = "Edit", onClick = onEdit)
                Spacer(Modifier.weight(1f))
            }
            TextButton(
                onClick = onDelete,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "Delete collection",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    AniCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(width = 30.dp, height = 78.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = position.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.titleMedium,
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
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onOpen),
                )
                val meta = listOfNotNull(
                    item.releaseYear?.toString(),
                    item.averageRating?.let { "${formatRating(it)}/10" },
                    item.genres.take(2).takeIf { it.isNotEmpty() }?.joinToString(", "),
                ).joinToString("  \u00B7  ")
                if (meta.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (canMoveUp) {
                        AniIconButton(
                            icon = Icons.Rounded.ArrowUpward,
                            contentDescription = "Move ${item.title} up",
                            onClick = onMoveUp,
                            size = 36.dp,
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    if (canMoveDown) {
                        AniIconButton(
                            icon = Icons.Rounded.ArrowUpward,
                            contentDescription = "Move ${item.title} down",
                            onClick = onMoveDown,
                            modifier = Modifier.rotate(180f),
                            size = 36.dp,
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    AniIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove ${item.title} from collection",
                        onClick = onRemove,
                        size = 36.dp,
                    )
                }
            }
        }
    }
}
