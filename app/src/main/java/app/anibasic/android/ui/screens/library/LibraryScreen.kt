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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.LibrarySort
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.ui.components.AniListPosterImage
import app.anibasic.android.ui.components.AniPrimaryButton
import app.anibasic.android.ui.components.AniProgressBar
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.GoldLogButton
import app.anibasic.android.ui.components.LibrarySkeleton
import app.anibasic.android.ui.components.LogEpisodeButton
import app.anibasic.android.ui.components.RatingBadge
import app.anibasic.android.ui.components.SegmentProgressBar
import app.anibasic.android.ui.components.StatusBadge
import app.anibasic.android.ui.components.adaptiveStatusColor
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.components.gridCellsFor
import app.anibasic.android.ui.components.rememberAniListPosterUrl
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.LocalAniGradients
import app.anibasic.android.ui.theme.LocalAniInsets
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.LocalAppSpacing
import app.anibasic.android.ui.theme.LocalAppearanceSettings
import app.anibasic.android.ui.theme.OverlayScrim
import app.anibasic.android.ui.theme.aniContentSurface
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
    val keyboard = LocalSoftwareKeyboardController.current

    // In-progress feature card: the first Watching title, list view only so grid posters stay unique.
    val featureItem = if (!state.isGridView && counts != null) {
        state.items.firstOrNull { it.entry.status == TrackingStatus.WATCHING }
    } else {
        null
    }
    val listItems = if (state.isGridView || counts == null) {
        emptyList()
    } else {
        state.items.filter { it.anime.id != featureItem?.anime?.id }
    }

    val columns: GridCells = if (state.isGridView) gridCellsFor(appearance, dims) else GridCells.Fixed(1)
    val emptyState = remember(query, counts) { libraryEmptyState(query, counts) }

    // The first library title drives the blurred backdrop; it only changes when that title changes,
    // never on scroll, so the backdrop is loaded once and reused from the LRU cache.
    val focusItem = state.items.firstOrNull()?.anime
    val backdropArt = rememberAniListPosterUrl(focusItem)

    AniScreenScaffold(artworkUrl = backdropArt) {
        LazyVerticalGrid(
            columns = columns,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding(),
            contentPadding = PaddingValues(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = 4.dp,
                bottom = LocalAniInsets.current.contentBottom,
            ),
            horizontalArrangement = Arrangement.spacedBy(spacing.cardGap),
            verticalArrangement = Arrangement.spacedBy(if (state.isGridView) spacing.cardGap else 12.dp),
        ) {
            item(key = "lib_header", span = { GridItemSpan(maxLineSpan) }) {
                AniScreenHeader(
                    title = LIBRARY_TITLE,
                    subtitle = librarySubtitle(counts, state.episodesWatched),
                    statusBarsPadding = false,
                    applyHorizontalPadding = false,
                    trailing = if (counts != null) {
                        {
                            LibraryViewModeButton(
                                isGridView = state.isGridView,
                                onToggle = viewModel::toggleViewMode,
                            )
                        }
                    } else {
                        null
                    },
                )
            }

            if (counts == null) {
                // Initial state before the first repository emission: keep the header and mirror the
                // loaded layout with tonal skeleton placeholders instead of flashing an empty state.
                item(key = "lib_loading", span = { GridItemSpan(maxLineSpan) }) {
                    LibrarySkeleton(
                        modifier = Modifier.fillMaxWidth(),
                        isGridView = state.isGridView,
                        gridColumns = appearance.gridColumns.count.takeIf { it > 0 } ?: 2,
                        aspectRatio = dims.posterAspectRatio,
                    )
                }
            } else {
                item(key = "lib_search", span = { GridItemSpan(maxLineSpan) }) {
                    LibrarySearchField(
                        value = query.search,
                        onValueChange = viewModel::updateSearch,
                        currentSort = query.sort,
                        onSelectSort = viewModel::selectSort,
                        onSubmit = { keyboard?.hide() },
                    )
                }

                item(key = "lib_statuses", span = { GridItemSpan(maxLineSpan) }) {
                    val tabs = remember(counts) { libraryStatusTabs(counts) }
                    LibraryStatusSelector(
                        tabs = tabs,
                        selectedStatus = query.status,
                        favouritesOnly = query.favouritesOnly,
                        favouritesCount = counts.favourites,
                        filtered = isLibraryFiltered(query),
                        onSelectStatus = viewModel::selectStatus,
                        onToggleFavourites = viewModel::toggleFavouritesOnly,
                        onClearFilters = viewModel::clearFilters,
                    )
                }

                if (state.items.isNotEmpty()) {
                    item(key = "lib_results_header", span = { GridItemSpan(maxLineSpan) }) {
                        LibraryResultsHeader(
                            query = query,
                            visibleCount = state.items.size,
                            totalCount = counts.total,
                        )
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
                    val empty = emptyState
                    if (empty != null) {
                        item(key = "lib_empty", span = { GridItemSpan(maxLineSpan) }) {
                            LibraryEmptyCard(
                                state = empty,
                                onAction = {
                                    when (empty.action) {
                                        LibraryEmptyAction.DISCOVER -> onOpenDiscover()
                                        LibraryEmptyAction.CLEAR_FILTERS -> viewModel.clearFilters()
                                        null -> Unit
                                    }
                                },
                            )
                        }
                    }
                } else if (state.isGridView) {
                    itemsIndexed(
                        items = state.items,
                        key = { _, item -> libraryItemKey(item.anime) },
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
                    items(
                        items = listItems,
                        key = { item -> libraryItemKey(item.anime) },
                        span = { GridItemSpan(maxLineSpan) },
                    ) { item ->
                        LibraryEpisodeRow(
                            item = item,
                            aspectRatio = dims.posterAspectRatio,
                            onOpen = { onOpenAnime(item.anime.id) },
                            onIncrement = { viewModel.incrementEpisode(item.anime.id) },
                        )
                    }
                }

                item(key = "lib_collections", span = { GridItemSpan(maxLineSpan) }) {
                    val summary = remember(state.collectionNames) { collectionsSummary(state.collectionNames) }
                    LibraryCollectionsRow(
                        summary = summary,
                        onClick = onOpenCollections,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Header and collection controls
// ---------------------------------------------------------------------------------------------

@Composable
private fun LibraryViewModeButton(
    isGridView: Boolean,
    onToggle: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val primary = MaterialTheme.colorScheme.primary
    val icon = if (isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView
    val label = if (isGridView) "Switch to list view" else "Switch to grid view"
    Box(
        modifier = Modifier
            .size(48.dp)
            .pressScale(interaction, 0.94f)
            .clip(CircleShape)
            .aniContentSurface(shape = CircleShape, raised = true)
            .semantics { contentDescription = label; role = Role.Button }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onToggle,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = primary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun LibrarySearchField(
    value: String,
    onValueChange: (String) -> Unit,
    currentSort: LibrarySort,
    onSelectSort: (LibrarySort) -> Unit,
    onSubmit: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val shape = AniShapes.pill
    var focused by remember { mutableStateOf(false) }
    val active = value.isNotEmpty()
    val highlight = focused || active

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .aniContentSurface(shape = shape, raised = true)
            .then(
                if (highlight) {
                    Modifier.border(1.5.dp, primary.copy(alpha = 0.82f), shape)
                } else {
                    Modifier
                },
            )
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = if (highlight) primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = LIBRARY_SEARCH_HINT,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                ),
                cursorBrush = SolidColor(primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused },
            )
        }
        if (value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Clear library search",
                        onClick = { onValueChange("") },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear library search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            Spacer(Modifier.width(4.dp))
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
    val menuSurface = LocalAniSurfaces.current.contentSurfaceRaised
    Box {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Sort library",
                    onClick = { expanded = true },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(primary.copy(alpha = 0.14f))
                    .border(1.dp, primary.copy(alpha = 0.50f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Sort, ${current.label}",
                    tint = primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = menuSurface,
        ) {
            LibrarySort.entries.forEach { sort ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = sort.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (sort == current) primary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (sort == current) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    },
                    trailingIcon = if (sort == current) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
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
private fun LibraryStatusSelector(
    tabs: List<LibraryStatusTab>,
    selectedStatus: TrackingStatus?,
    favouritesOnly: Boolean,
    favouritesCount: Int,
    filtered: Boolean,
    onSelectStatus: (TrackingStatus?) -> Unit,
    onToggleFavourites: () -> Unit,
    onClearFilters: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aniContentSurface(shape = AniShapes.pill, raised = false)
                .padding(4.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val isSelected = if (tab.status == null) {
                        selectedStatus == null && !favouritesOnly
                    } else {
                        selectedStatus == tab.status
                    }
                    LibraryStatusTabItem(
                        tab = tab,
                        selected = isSelected,
                        onClick = {
                            if (tab.status == null) {
                                if (favouritesOnly) onToggleFavourites()
                                onSelectStatus(null)
                            } else {
                                onSelectStatus(tab.status)
                            }
                        },
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LibraryFilterChip(
                label = "Favourites",
                count = favouritesCount,
                selected = favouritesOnly,
                selectedState = favouritesOnly,
                leadingIcon = Icons.Rounded.Favorite,
                onClickLabel = if (favouritesOnly) "Show all titles" else "Show favourites only",
                onClick = onToggleFavourites,
            )
            if (filtered) {
                LibraryFilterChip(
                    label = LIBRARY_CLEAR_FILTERS_LABEL,
                    count = null,
                    selected = false,
                    selectedState = null,
                    onClick = onClearFilters,
                )
            }
        }
    }
}

@Composable
private fun LibraryStatusTabItem(
    tab: LibraryStatusTab,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = AniShapes.pill
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .pressScale(interaction, 0.96f)
            .clip(shape)
            .then(
                if (selected) {
                    Modifier
                        .background(primary, shape)
                        .border(1.dp, primary, shape)
                } else {
                    Modifier
                },
            )
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                this.selected = selected
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) onPrimary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
        tab.count?.let { count ->
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) {
                    onPrimary.copy(alpha = 0.82f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LibraryFilterChip(
    label: String,
    count: Int?,
    selected: Boolean,
    selectedState: Boolean?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    onClickLabel: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = AniShapes.pill
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val stateModifier = if (selectedState != null) {
        Modifier.semantics(mergeDescendants = true) { this.selected = selectedState }
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(interaction, 0.96f)
            .clip(shape)
            .then(
                if (selected) {
                    Modifier
                        .background(primary, shape)
                        .border(1.dp, primary, shape)
                } else {
                    Modifier
                        .aniContentSurface(shape = shape, raised = false)
                        .border(1.dp, primary.copy(alpha = 0.38f), shape)
                },
            )
            .then(stateModifier)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = onClickLabel,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (selected) onPrimary else primary,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) onPrimary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
        count?.let { value ->
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) {
                    onPrimary.copy(alpha = 0.82f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LibraryResultsHeader(
    query: LibraryQuery,
    visibleCount: Int,
    totalCount: Int,
) {
    val filtered = isLibraryFiltered(query)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = libraryCollectionHeading(query),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        Text(
            text = libraryCollectionCount(visibleCount, totalCount, filtered),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier
                .aniContentSurface(shape = AniShapes.pill, raised = false)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Collection content
// ---------------------------------------------------------------------------------------------

/**
 * Featured "continue watching" card: real poster, title, tracked progress, next episode number and
 * a +1 logger on a solid raised surface, built only from real library progress.
 */
@Composable
private fun InProgressFeatureCard(
    item: LibraryItem,
    onOpen: () -> Unit,
    onIncrement: () -> Unit,
) {
    val entry = item.entry
    val progress = libraryProgress(item)
    val hasNextEpisode = libraryHasNextEpisode(item)
    val rating = libraryFeatureRating(item)
    val meta = remember(item.anime) { libraryFeatureMeta(item.anime) }
    val episodeLine = remember(item) { libraryFeatureEpisodeLine(item) }
    val progressLabel = remember(item) { libraryFeatureProgressLabel(item) }
    val segments = remember(item) { libraryFeatureSegments(item) }
    val interactionSource = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.medium
    val gold = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource, 0.985f)
            .aniContentSurface(shape = shape, raised = true)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onOpen,
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    .background(gold),
            )
            Text(
                text = "IN PROGRESS",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                ),
                color = gold,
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
                    .width(88.dp)
                    .height(132.dp)
                    .clip(RoundedCornerShape(AniRadius.control))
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
                        color = gold,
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
                if (episodeLine.isNotBlank()) {
                    Text(
                        text = episodeLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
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
                text = progressLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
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
private fun LibraryGridCell(
    item: LibraryItem,
    aspectRatio: Float,
    onOpen: () -> Unit,
    onIncrement: () -> Unit,
) {
    val entry = item.entry
    val statusColor = adaptiveStatusColor(entry.status)
    val progress = remember(item) { libraryProgress(item) }
    val episodeLabel = remember(item) { libraryGridEpisodeLabel(item) }
    val interaction = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.medium
    val posterShape = RoundedCornerShape(AniRadius.compact)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction, 0.98f)
            .aniContentSurface(shape = shape, raised = false)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onOpen,
            )
            .padding(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(posterShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            AniListPosterImage(
                anime = item.anime,
                contentDescription = item.anime.preferredTitle,
                modifier = Modifier.fillMaxSize(),
                sizePx = 320 to 480,
            )
            if (entry.isFavourite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(OverlayScrim.copy(alpha = 0.55f))
                        .padding(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Favourite",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
            item.anime.averageRating?.let { rating ->
                RatingBadge(
                    rating = rating,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                )
            }
            StatusBadge(
                status = entry.status,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.anime.preferredTitle,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        AniProgressBar(
            progress = progress,
            modifier = Modifier.fillMaxWidth(),
            color = statusColor,
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(statusColor),
            )
            Text(
                text = episodeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            PlusOneButton(
                onClick = onIncrement,
                contentDescription = "Log next episode for ${item.anime.preferredTitle}",
            )
        }
    }
}

@Composable
private fun LibraryEpisodeRow(
    item: LibraryItem,
    aspectRatio: Float,
    onOpen: () -> Unit,
    onIncrement: () -> Unit,
) {
    val entry = item.entry
    val statusColor = adaptiveStatusColor(entry.status)
    val progress = remember(item) { libraryProgress(item) }
    val episodeLabel = remember(item) { libraryRowEpisodeLabel(item) }
    val studioGenre = remember(item) { libraryRowMetaLine(item) }
    val interaction = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.medium
    val posterShape = RoundedCornerShape(AniRadius.compact)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction, 0.985f)
            .aniContentSurface(shape = shape, raised = false)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onOpen,
            )
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .width(56.dp)
                .aspectRatio(aspectRatio)
                .clip(posterShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            AniListPosterImage(
                anime = item.anime,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                sizePx = 180 to 270,
            )
            if (entry.isFavourite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(OverlayScrim.copy(alpha = 0.55f))
                        .padding(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Favourite",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(10.dp),
                    )
                }
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(statusColor),
                )
                Text(
                    text = episodeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = item.anime.preferredTitle,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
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
            Spacer(Modifier.height(3.dp))
            AniProgressBar(
                progress = progress,
                modifier = Modifier.fillMaxWidth(),
                color = statusColor,
            )
        }
        GoldLogButton(
            onClick = onIncrement,
            contentDescription = "Log episode for ${item.anime.preferredTitle}",
        )
    }
}

@Composable
private fun PlusOneButton(
    onClick: () -> Unit,
    contentDescription: String,
) {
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
            .semantics { this.contentDescription = contentDescription }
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

// ---------------------------------------------------------------------------------------------
// Empty state and Collections shelf
// ---------------------------------------------------------------------------------------------

@Composable
private fun LibraryEmptyCard(
    state: LibraryEmptyState,
    onAction: () -> Unit,
) {
    val gold = MaterialTheme.colorScheme.primary
    val icon = if (state.action == LibraryEmptyAction.DISCOVER) {
        Icons.Rounded.Bookmarks
    } else {
        Icons.Rounded.Tune
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.large, raised = true)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
            text = state.title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = state.message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (state.actionLabel != null && state.action != null) {
            Spacer(Modifier.height(2.dp))
            AniPrimaryButton(
                text = state.actionLabel,
                onClick = onAction,
            )
        }
    }
}

@Composable
private fun LibraryCollectionsRow(
    summary: CollectionsSummary,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.medium
    val gold = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .pressScale(interaction, 0.985f)
            .aniContentSurface(shape = shape, raised = false)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(gold.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Bookmarks,
                contentDescription = null,
                tint = gold,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = summary.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = summary.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            modifier = Modifier.size(18.dp),
        )
    }
}
