package app.anibasic.android.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibrarySort
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.ui.components.AniActionRow
import app.anibasic.android.ui.components.AniInitialsTile
import app.anibasic.android.ui.components.AniListPosterImage
import app.anibasic.android.ui.components.AniPoster
import app.anibasic.android.ui.components.AniProgressBar
import app.anibasic.android.ui.components.AppBackground
import app.anibasic.android.ui.components.EmptyState
import app.anibasic.android.ui.components.GlassChip
import app.anibasic.android.ui.components.GlassIconButton
import app.anibasic.android.ui.components.GlassSegment
import app.anibasic.android.ui.components.GlassSegmentedControl
import app.anibasic.android.ui.components.GlassSurface
import app.anibasic.android.ui.components.GlassVariant
import app.anibasic.android.ui.components.GoldLogButton
import app.anibasic.android.ui.components.LogEpisodeButton
import app.anibasic.android.ui.components.SegmentProgressBar
import app.anibasic.android.ui.components.adaptiveStatusColor
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.components.gridCellsFor
import app.anibasic.android.ui.components.initialsPaletteIndex
import app.anibasic.android.ui.components.rememberAniListPosterUrl
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.LocalAniGradients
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
    var viewMenuOpen by remember { mutableStateOf(false) }
    // In-progress feature card: the first Watching title, list view only so grid posters stay unique.
    val featureItem = if (!state.isGridView) {
        state.items.firstOrNull { it.entry.status == TrackingStatus.WATCHING }
    } else {
        null
    }
    val listItems = if (state.isGridView) emptyList() else state.items.filter { it.anime.id != featureItem?.anime?.id }

    val columns: GridCells = if (state.isGridView) gridCellsFor(appearance, dims) else GridCells.Fixed(1)

    // The first library title drives the blurred backdrop; it only changes when that title changes,
    // never on scroll, so the backdrop is loaded once and reused from the LRU cache.
    val focusItem = state.items.firstOrNull()?.anime
    val backdropArt = rememberAniListPosterUrl(focusItem)

    AppBackground(artworkUrl = backdropArt) {
        LazyVerticalGrid(
            columns = columns,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = 8.dp,
                bottom = dims.bottomBarClearance + 28.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(spacing.cardGap),
            verticalArrangement = Arrangement.spacedBy(if (state.isGridView) spacing.cardGap else 14.dp),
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
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "My Library",
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (counts != null && counts.total > 0) {
                                "${counts.total} titles \u00B7 ${state.episodesWatched} episodes watched"
                            } else {
                                "Nothing tracked yet \u2014 start building your shelves"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box {
                        GlassIconButton(
                            icon = Icons.Rounded.Tune,
                            contentDescription = "Library view options",
                            onClick = { viewMenuOpen = true },
                        )
                        DropdownMenu(
                            expanded = viewMenuOpen,
                            onDismissRequest = { viewMenuOpen = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("List view") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.ViewList,
                                        contentDescription = null,
                                        tint = if (!state.isGridView) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                },
                                onClick = {
                                    viewMenuOpen = false
                                    if (state.isGridView) viewModel.toggleViewMode()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Grid view") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.GridView,
                                        contentDescription = null,
                                        tint = if (state.isGridView) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                },
                                onClick = {
                                    viewMenuOpen = false
                                    if (!state.isGridView) viewModel.toggleViewMode()
                                },
                            )
                        }
                    }
                }
            }

            item(key = "lib_search", span = { GridItemSpan(maxLineSpan) }) {
                LibrarySearchField(
                    value = query.search,
                    onValueChange = { viewModel.updateSearch(it) },
                    currentSort = query.sort,
                    onSelectSort = { viewModel.selectSort(it) },
                )
            }

            item(key = "lib_statuses", span = { GridItemSpan(maxLineSpan) }) {
                val coreStatuses = listOf(TrackingStatus.WATCHING, TrackingStatus.COMPLETED, TrackingStatus.PLANNING)
                fun countFor(status: TrackingStatus): Int? = when (status) {
                    TrackingStatus.WATCHING -> counts?.watching
                    TrackingStatus.COMPLETED -> counts?.completed
                    TrackingStatus.PLANNING -> counts?.planning
                    TrackingStatus.ON_HOLD -> counts?.onHold
                    TrackingStatus.DROPPED -> counts?.dropped
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassSegmentedControl(
                        segments = coreStatuses.map { status ->
                            GlassSegment(status.label, badge = countFor(status)?.let { "\u00B7 $it" })
                        },
                        selectedIndex = coreStatuses.indexOf(query.status),
                        onSelect = { index -> viewModel.selectStatus(coreStatuses.getOrNull(index)) },
                        scrollable = false,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassChip(
                            label = "All${counts?.let { " ${it.total}" }.orEmpty()}",
                            selected = query.status == null && !query.favouritesOnly,
                            onClick = {
                                if (query.favouritesOnly) viewModel.toggleFavouritesOnly()
                                viewModel.selectStatus(null)
                            },
                        )
                        listOf(TrackingStatus.ON_HOLD, TrackingStatus.DROPPED).forEach { status ->
                            val count = countFor(status) ?: 0
                            if (count > 0 || query.status == status) {
                                GlassChip(
                                    label = "${status.label} $count",
                                    selected = query.status == status,
                                    onClick = { viewModel.selectStatus(status) },
                                )
                            }
                        }
                        GlassChip(
                            label = "Favourites${counts?.let { " ${it.favourites}" }.orEmpty()}",
                            selected = query.favouritesOnly,
                            onClick = { viewModel.toggleFavouritesOnly() },
                            leadingIcon = Icons.Rounded.Favorite,
                        )
                    }
                }
            }

            featureItem?.let { item ->
                item(key = "lib_feature", span = { GridItemSpan(maxLineSpan) }) {
                    InProgressFeatureCard(
                        item = item,
                        onOpen = { onOpenAnime(item.anime.id) },
                        onIncrement = { viewModel.incrementEpisode(item.anime.id) },
                    )
                }
            }

            if (state.items.isEmpty()) {
                item(key = "lib_empty", span = { GridItemSpan(maxLineSpan) }) {
                    Column(modifier = Modifier.padding(top = 18.dp)) {
                        if (counts != null && counts.total == 0) {
                            EmptyState(
                                title = "Your library is waiting",
                                message = "Add titles from Discover or Search and they'll appear here, ready to track episode by episode.",
                                actionLabel = "Discover anime",
                                onAction = onOpenDiscover,
                            )
                        } else if (counts == null) {
                            Spacer(Modifier.height(40.dp))
                        } else {
                            EmptyState(
                                title = "No titles match",
                                message = "Nothing in your library fits these filters right now.",
                                actionLabel = "Clear filters",
                                onAction = { viewModel.clearFilters() },
                            )
                        }
                    }
                }
            } else if (state.isGridView) {
                itemsIndexed(
                    items = state.items,
                    key = { _, item -> "lib_${item.anime.id}" },
                    span = { _, _ -> GridItemSpan(1) },
                ) { _, item ->
                    LibraryGridCell(
                        item = item,
                        aspectRatio = dims.posterAspectRatio,
                        onOpen = { onOpenAnime(item.anime.id) },
                        onIncrement = { viewModel.incrementEpisode(item.anime.id) },
                    )
                }
            } else if (listItems.isNotEmpty()) {
                item(key = "lib_list_card", span = { GridItemSpan(maxLineSpan) }) {
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        variant = GlassVariant.STANDARD,
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = 0.dp,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            listItems.forEachIndexed { index, item ->
                                LibraryEpisodeRow(
                                    item = item,
                                    onOpen = { onOpenAnime(item.anime.id) },
                                    onIncrement = { viewModel.incrementEpisode(item.anime.id) },
                                )
                                if (index != listItems.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        thickness = 1.dp,
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "lib_collections", span = { GridItemSpan(maxLineSpan) }) {
                val collectionNames = state.collectionNames
                val collectionCount = collectionNames.size
                val shelfWord = if (collectionCount == 1) "shelf" else "shelves"
                val shelfPreview = when {
                    collectionCount == 0 -> "Group titles into your own curated shelves"
                    collectionCount <= 3 -> collectionNames.joinToString(", ")
                    else -> collectionNames.take(3).joinToString(", ") + " +${collectionCount - 3} more"
                }
                AniActionRow(
                    title = if (collectionCount > 0) {
                        "Collections \u00B7 $collectionCount $shelfWord"
                    } else {
                        "Collections"
                    },
                    subtitle = shelfPreview,
                    icon = Icons.Rounded.Bookmarks,
                    onClick = onOpenCollections,
                )
            }

        }
    }
}

private fun featureMeta(anime: Anime): String = buildList {
    if (anime.season != AnimeSeason.UNKNOWN) add(anime.season.label)
    anime.releaseYear?.let { add(it.toString()) }
    val genre = anime.genres.firstOrNull()
    if (!genre.isNullOrBlank()) add(genre)
}.joinToString(" \u00B7 ").uppercase()

private fun episodeMetaLine(item: LibraryItem): String = buildList {
    item.anime.studios.firstOrNull()?.takeIf { it.isNotBlank() }?.let { add(it) }
    item.anime.genres.firstOrNull()?.takeIf { it.isNotBlank() }?.let { add(it) }
}.joinToString(" \u00B7 ")

/**
 * Featured "continue watching" card: poster, title, tracking status, progress bar, next episode
 * number and a +1 logger, built only from real library progress.
 */
@Composable
private fun InProgressFeatureCard(
    item: LibraryItem,
    onOpen: () -> Unit,
    onIncrement: () -> Unit,
) {
    val entry = item.entry
    val total = entry.totalEpisodes ?: item.anime.episodeCount
    val progress = entry.progressFraction
        ?: if (total != null && total > 0) entry.currentEpisode.toFloat() / total else 0f
    val nextEpisode = entry.currentEpisode + 1
    val hasNextEpisode = total == null || nextEpisode <= total
    val rating = entry.personalRating ?: item.anime.averageRating
    val meta = remember(item.anime) { featureMeta(item.anime) }
    val segments = (total ?: 24).coerceIn(6, 24)
    val interactionSource = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.medium
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource, 0.985f)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onOpen,
            ),
        variant = GlassVariant.ELEVATED,
        shape = shape,
        contentPadding = 16.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
                Text(
                    text = "IN PROGRESS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                if (rating != null) {
                    FeatureRatingPill(rating = rating)
                }
                if (hasNextEpisode) {
                    LogEpisodeButton(onClick = onIncrement, label = "1 Ep")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(92.dp)
                        .height(136.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    AniListPosterImage(
                        anime = item.anime,
                        contentDescription = item.anime.preferredTitle,
                        modifier = Modifier.fillMaxSize(),
                        sizePx = 300 to 440,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = item.anime.preferredTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildList {
                            item.anime.studios.firstOrNull()?.takeIf { it.isNotBlank() }?.let { add(it) }
                            if (hasNextEpisode) {
                                add("Next Ep ${nextEpisode.toString().padStart(2, '0')}")
                            } else {
                                add("Final episode logged")
                            }
                        }.joinToString(" \u00B7 "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SegmentProgressBar(
                    progress = progress,
                    segments = segments,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${entry.currentEpisode} / ${total?.toString() ?: "?"}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun FeatureRatingPill(rating: Double) {
    val shape = AniShapes.pill
    Row(
        modifier = Modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), shape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = formatRating(rating),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun LibraryEpisodeRow(
    item: LibraryItem,
    onOpen: () -> Unit,
    onIncrement: () -> Unit,
) {
    val entry = item.entry
    val total = entry.totalEpisodes ?: item.anime.episodeCount
    val progress = entry.progressFraction
        ?: if (total != null && total > 0) entry.currentEpisode.toFloat() / total else 0f
    val percent = (progress * 100f).toInt().coerceIn(0, 100)
    val episodeLabel = when {
        total != null -> "EP ${entry.currentEpisode} / $total \u00B7 $percent%"
        entry.currentEpisode > 0 -> "EP ${entry.currentEpisode}"
        else -> entry.status.label.uppercase()
    }
    val studioGenre = episodeMetaLine(item)
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource, 0.99f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onOpen,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AniInitialsTile(
            name = item.anime.preferredTitle,
            paletteIndex = initialsPaletteIndex(item.anime.preferredTitle),
            size = 52.dp,
            shape = RoundedCornerShape(16.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = episodeLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.anime.preferredTitle,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (studioGenre.isNotBlank()) {
                Text(
                    text = studioGenre,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        GoldLogButton(
            onClick = onIncrement,
            contentDescription = "Log episode for ${item.anime.preferredTitle}",
        )
    }
}

@Composable
private fun LibrarySearchField(
    value: String,
    onValueChange: (String) -> Unit,
    currentSort: LibrarySort,
    onSelectSort: (LibrarySort) -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val shape = AniShapes.pill
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .aniSurface(shape = shape, floating = true, shadow = false)
            .then(
                if (focused) {
                    Modifier.border(1.5.dp, primary.copy(alpha = 0.75f), shape)
                } else {
                    Modifier
                },
            )
            .padding(start = 18.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = if (focused) primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = "Filter by title, studio or genre\u2026",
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
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                ),
                cursorBrush = SolidColor(primary),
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
            Spacer(Modifier.width(2.dp))
        }
        LibrarySortButton(
            current = currentSort,
            onSelect = onSelectSort,
        )
    }
}

@Composable
private fun LibrarySortButton(
    current: LibrarySort,
    onSelect: (LibrarySort) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary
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
                            color = if (sort == current) primary else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    trailingIcon = if (sort == current) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = primary,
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
            PlusOneButton(onClick = onIncrement)
        }
    }
}

@Composable
private fun PlusOneButton(onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = AniShapes.pill
    val gradients = LocalAniGradients.current
    val primary = MaterialTheme.colorScheme.primary
    val fill = if (gradients.selectedNav.isNotEmpty()) gradients.selectedNav else listOf(primary)
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .pressScale(interactionSource, 0.94f)
            .clip(shape)
            .background(Brush.verticalGradient(fill), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = "Log next episode",
                onClick = onClick,
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = "1",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimary,
            fontWeight = FontWeight.Bold,
        )
    }
}
