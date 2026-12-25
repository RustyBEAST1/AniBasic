package app.anibasic.android.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.data.artwork.BetterPosterUrl
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibrarySort
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.ui.components.AniBackground
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniPill
import app.anibasic.android.ui.components.AniPoster
import app.anibasic.android.ui.components.AniProgressBar
import app.anibasic.android.ui.components.BetterPosterImage
import app.anibasic.android.ui.components.EmptyStateView
import app.anibasic.android.ui.components.StatusPill
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.components.gridCellsFor
import app.anibasic.android.ui.components.metaLine
import app.anibasic.android.ui.components.adaptiveStatusColor
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.LocalAniGradients
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.LocalAppSpacing
import app.anibasic.android.ui.theme.LocalAppearanceSettings
import app.anibasic.android.ui.theme.aniSurface
import app.anibasic.android.ui.theme.pressScale

@Composable
fun LibraryScreen(
    onOpenAnime: (Long) -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenCollections: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val appearance = LocalAppearanceSettings.current
    val dims = LocalAppDimensions.current
    val spacing = LocalAppSpacing.current
    val counts = state.counts
    val query = state.query
    val hasActiveFilters = query.status != null || query.search.isNotBlank() || query.favouritesOnly

    val columns: GridCells = if (state.isGridView) gridCellsFor(appearance, dims) else GridCells.Fixed(1)

    // The first library title drives the blurred backdrop; it only changes when that title changes,
    // never on scroll, so the backdrop is loaded once and reused from the LRU cache.
    val focusItem = state.items.firstOrNull()?.anime
    val backdropArt = remember(focusItem?.id, focusItem?.imdbId, focusItem?.posterImage) {
        focusItem?.let { anime ->
            BetterPosterUrl.forImdb(anime.imdbId) ?: BetterPosterUrl.sanitized(anime.posterImage)
        }
    }

    AniBackground(artworkUrl = backdropArt) {
        LazyVerticalGrid(
            columns = columns,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = 12.dp,
                bottom = dims.bottomBarClearance + 28.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(spacing.cardGap),
            verticalArrangement = Arrangement.spacedBy(if (state.isGridView) spacing.sectionGap else 12.dp),
        ) {
            item(key = "lib_header", span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aniSurface(shape = MaterialTheme.shapes.large, elevated = true)
                        .padding(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "YOUR COLLECTION",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 1.8.sp,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "My Library",
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (counts != null && counts.total > 0) {
                                    "${counts.total} titles tracked  ·  ${counts.watching} watching  ·  ${counts.completed} completed"
                                } else {
                                    "Nothing tracked yet — start building your shelves"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        AniIconButton(
                            icon = if (state.isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                            contentDescription = if (state.isGridView) "Switch to list view" else "Switch to grid view",
                            onClick = { viewModel.toggleViewMode() },
                        )
                    }
                    if (counts != null && counts.total > 0) {
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LibraryStatChip(
                                label = "Watching",
                                value = counts.watching,
                                color = adaptiveStatusColor(TrackingStatus.WATCHING),
                                modifier = Modifier.weight(1f),
                            )
                            LibraryStatChip(
                                label = "Completed",
                                value = counts.completed,
                                color = adaptiveStatusColor(TrackingStatus.COMPLETED),
                                modifier = Modifier.weight(1f),
                            )
                            LibraryStatChip(
                                label = "Planned",
                                value = counts.planning,
                                color = adaptiveStatusColor(TrackingStatus.PLANNING),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            item(key = "lib_collections", span = { GridItemSpan(maxLineSpan) }) {
                val gradients = LocalAniGradients.current
                val shortcutShape = RoundedCornerShape(AniRadius.control)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aniSurface(shape = MaterialTheme.shapes.medium, elevated = true)
                        .clickable(role = Role.Button, onClick = onOpenCollections)
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(shortcutShape)
                            .background(Brush.linearGradient(gradients.featured), shortcutShape)
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f), shortcutShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmarks,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Collections",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Group titles into your own curated shelves",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(AniShapes.pill)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            item(key = "lib_search", span = { GridItemSpan(maxLineSpan) }) {
                LibrarySearchField(
                    value = query.search,
                    onValueChange = { viewModel.updateSearch(it) },
                )
            }

            item(key = "lib_statuses", span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "status_all") {
                        AniPill(
                            label = "All${counts?.let { " ${it.total}" }.orEmpty()}",
                            selected = query.status == null,
                            onClick = { viewModel.selectStatus(null) },
                        )
                    }
                    items(TrackingStatus.entries) { status ->
                        val count = when (status) {
                            TrackingStatus.WATCHING -> counts?.watching
                            TrackingStatus.COMPLETED -> counts?.completed
                            TrackingStatus.PLANNING -> counts?.planning
                            TrackingStatus.ON_HOLD -> counts?.onHold
                            TrackingStatus.DROPPED -> counts?.dropped
                        }
                        AniPill(
                            label = "${status.label}${count?.let { " $it" }.orEmpty()}",
                            selected = query.status == status,
                            onClick = {
                                viewModel.selectStatus(if (query.status == status) null else status)
                            },
                            accent = adaptiveStatusColor(status),
                        )
                    }
                }
            }

            item(key = "lib_tools", span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AniPill(
                        label = "♥ Favourites${counts?.let { " ${it.favourites}" }.orEmpty()}",
                        selected = query.favouritesOnly,
                        onClick = { viewModel.toggleFavouritesOnly() },
                    )
                    Spacer(Modifier.weight(1f))
                    LibrarySortMenu(
                        current = query.sort,
                        onSelect = { viewModel.selectSort(it) },
                    )
                }
            }

            if (state.items.isEmpty()) {
                item(key = "lib_empty", span = { GridItemSpan(maxLineSpan) }) {
                    Column(modifier = Modifier.padding(top = 18.dp)) {
                        if (counts != null && counts.total == 0) {
                            EmptyStateView(
                                title = "Your library is waiting",
                                message = "Add titles from Discover or Search and they'll appear here, ready to track episode by episode.",
                                actionLabel = "Discover anime",
                                onAction = onOpenDiscover,
                            )
                        } else if (counts == null) {
                            Spacer(Modifier.height(40.dp))
                        } else {
                            EmptyStateView(
                                title = "No titles match",
                                message = "Nothing in your library fits these filters right now.",
                                actionLabel = "Clear filters",
                                onAction = { viewModel.clearFilters() },
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = state.items,
                    key = { _, item -> "lib_${item.anime.id}" },
                    span = { _, _ -> if (state.isGridView) GridItemSpan(1) else GridItemSpan(maxLineSpan) },
                ) { _, item ->
                    if (state.isGridView) {
                        LibraryGridCell(
                            item = item,
                            aspectRatio = dims.posterAspectRatio,
                            onOpen = { onOpenAnime(item.anime.id) },
                            onIncrement = { viewModel.incrementEpisode(item.anime.id) },
                        )
                    } else {
                        LibraryListRow(
                            item = item,
                            onOpen = { onOpenAnime(item.anime.id) },
                            onIncrement = { viewModel.incrementEpisode(item.anime.id) },
                        )
                    }
                }
            }

            if (state.items.isNotEmpty()) {
                item(key = "lib_footer", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = if (hasActiveFilters) {
                            "${state.items.size} of ${counts?.total ?: state.items.size} titles shown"
                        } else {
                            "${state.items.size} titles  ·  tap +1 on a row to log an episode"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LibrarySearchField(
    value: String,
    onValueChange: (String) -> Unit,
) {
    val surfaces = LocalAniSurfaces.current
    val shape = RoundedCornerShape(AniRadius.control)
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(surfaces.card, shape)
            .border(
                width = if (focused) 1.5.dp else 1.dp,
                color = if (focused) MaterialTheme.colorScheme.primary.copy(alpha = 0.75f) else surfaces.cardBorder,
                shape = shape,
            )
            .padding(start = 15.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = "Filter by title, studio or genre",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused },
            )
        }
        if (value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(AniShapes.pill)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Clear library filter",
                        onClick = { onValueChange("") },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear library filter",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            Spacer(Modifier.width(8.dp))
        }
    }
}

@Composable
private fun LibrarySortMenu(
    current: LibrarySort,
    onSelect: (LibrarySort) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val surfaces = LocalAniSurfaces.current
    Box {
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClickLabel = "Change library sort") { expanded = true },
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .clip(AniShapes.pill)
                    .background(surfaces.card)
                    .border(1.dp, surfaces.cardBorder, AniShapes.pill)
                    .padding(start = 14.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = current.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = "Change library sort",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            LibrarySort.entries.forEach { sort ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = sort.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (sort == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    trailingIcon = if (sort == current) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onSelect(sort)
                    },
                )
            }
        }
    }
}

@Composable
private fun LibraryGridCell(
    item: LibraryItem,
    aspectRatio: Float,
    onOpen: () -> Unit,
    onIncrement: () -> Unit,
) {
    val entry = item.entry
    val total = entry.totalEpisodes ?: item.anime.episodeCount
    val badge = when {
        entry.status == TrackingStatus.WATCHING && entry.currentEpisode > 0 -> "EP ${entry.currentEpisode}"
        entry.status == TrackingStatus.COMPLETED -> "Done"
        else -> null
    }
    Column {
        AniPoster(
            anime = item.anime,
            onClick = onOpen,
            aspectRatio = aspectRatio,
            badge = badge,
            isFavourite = entry.isFavourite,
            trackingStatus = entry.status,
        )
        Spacer(Modifier.height(8.dp))
        AniProgressBar(
            progress = entry.progressFraction
                ?: if (total != null && total > 0) entry.currentEpisode.toFloat() / total else 0f,
            modifier = Modifier.fillMaxWidth(),
            color = adaptiveStatusColor(entry.status),
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(adaptiveStatusColor(entry.status)),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = if (entry.currentEpisode > 0 || total != null) {
                    "EP ${entry.currentEpisode}${total?.let { " / $it" } ?: ""}"
                } else {
                    entry.status.label
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            PlusOneButton(onClick = onIncrement, compact = true)
        }
    }
}

@Composable
private fun LibraryListRow(
    item: LibraryItem,
    onOpen: () -> Unit,
    onIncrement: () -> Unit,
) {
    val entry = item.entry
    val total = entry.totalEpisodes ?: item.anime.episodeCount
    val posterShape = RoundedCornerShape(AniRadius.compact)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .aniSurface(shape = MaterialTheme.shapes.medium, elevated = true)
            .clickable(onClick = onOpen)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .width(70.dp)
                .height(102.dp)
                .clip(posterShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            BetterPosterImage(
                anime = item.anime,
                contentDescription = item.anime.preferredTitle,
                modifier = Modifier.fillMaxSize(),
                sizePx = 240 to 360,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = item.anime.preferredTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                entry.personalRating?.let { rating ->
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "★ ${formatRating(rating)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatusPill(status = entry.status)
                if (entry.isFavourite) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Favourite",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AniProgressBar(
                    progress = entry.progressFraction
                        ?: if (total != null && total > 0) entry.currentEpisode.toFloat() / total else 0f,
                    modifier = Modifier.weight(1f),
                    color = adaptiveStatusColor(entry.status),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "${entry.currentEpisode} / ${total?.toString() ?: "?"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.anime.metaLine(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                PlusOneButton(onClick = onIncrement, compact = false)
            }
        }
    }
}

@Composable
private fun PlusOneButton(
    onClick: () -> Unit,
    compact: Boolean,
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Row(
        modifier = Modifier
            .pressScale(interactionSource, 0.94f)
            .clip(AniShapes.pill)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.32f), AniShapes.pill)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = "Log next episode",
                onClick = onClick,
            )
            .padding(
                horizontal = if (compact) 8.dp else 13.dp,
                vertical = if (compact) 4.dp else 7.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(if (compact) 13.dp else 16.dp),
        )
        Text(
            text = "+1",
            style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** Compact translucent stat tile shown inside the My Library header panel. */
@Composable
private fun LibraryStatChip(
    label: String,
    value: Int,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(AniRadius.control)
    Column(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(horizontal = 10.dp, vertical = 9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(1.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
