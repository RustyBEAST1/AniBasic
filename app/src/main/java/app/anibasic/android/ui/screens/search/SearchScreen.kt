package app.anibasic.android.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items as rowItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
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
import app.anibasic.android.domain.model.AiringStatus
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeFormat
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.SearchFilters
import app.anibasic.android.domain.model.SearchSort
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.ui.components.AniListPosterImage
import app.anibasic.android.ui.components.AniPrimaryButton
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.RatingBadge
import app.anibasic.android.ui.components.SearchSkeleton
import app.anibasic.android.ui.components.SkeletonBone
import app.anibasic.android.ui.components.SkeletonShimmer
import app.anibasic.android.ui.components.StatusBadge
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.components.gridCellsFor
import app.anibasic.android.ui.components.metaLine
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.LocalAniInsets
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.LocalAppearanceSettings
import app.anibasic.android.ui.theme.aniContentSurface
import app.anibasic.android.ui.theme.pressScale
import java.time.LocalDate

/**
 * Search - a field-first Gilded Night exploration tool: compact header, prominent solid search
 * field, provider selector, removable active filters, wrapped genre/history chips and an
 * artwork-first result grid. All query, debounce, cancellation, pagination and history behavior
 * stays in SearchViewModel; this screen only renders state and forwards user actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onOpenAnime: (Long) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val keyboard = LocalSoftwareKeyboardController.current
    val appearance = LocalAppearanceSettings.current
    val dims = LocalAppDimensions.current
    val columns = gridCellsFor(appearance, dims)
    var showFilterSheet by remember { mutableStateOf(false) }

    val idle = state.trimmedQuery.isEmpty() &&
        !state.filters.isActive &&
        !state.isLoading &&
        state.results.isEmpty() &&
        state.errorMessage == null

    AniScreenScaffold {
        LazyVerticalGrid(
            columns = columns,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 4.dp,
                bottom = LocalAniInsets.current.contentBottom,
            ),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                SearchHeader(
                    state = state,
                    onQueryChange = viewModel::onQueryChange,
                    onSubmit = {
                        viewModel.submitSearch()
                        keyboard?.hide()
                    },
                    onClear = { viewModel.onQueryChange("") },
                    onOpenFilters = {
                        keyboard?.hide()
                        showFilterSheet = true
                    },
                    onSelectProvider = viewModel::selectProvider,
                    onClearGenreFilters = viewModel::clearGenreFilters,
                    onToggleGenre = viewModel::toggleGenre,
                    onApplyFilters = viewModel::applyFilters,
                    onClearFilters = viewModel::clearFilters,
                )
            }

            // Type-ahead suggestions, only while the current query is not yet submitted.
            if (state.trimmedQuery.isNotEmpty() &&
                state.suggestions.isNotEmpty() &&
                !state.isLoading &&
                !state.hasSearched
            ) {
                item(key = "suggestions", span = { GridItemSpan(maxLineSpan) }) {
                    SuggestionSection(
                        suggestions = state.suggestions,
                        onSelect = { term ->
                            viewModel.selectSuggestion(term)
                            keyboard?.hide()
                        },
                    )
                }
            }

            // Idle start: real history, real category presets and real/curated genre chips.
            if (idle) {
                item(key = "idle_hint", span = { GridItemSpan(maxLineSpan) }) {
                    IdleHint()
                }
                if (state.history.isNotEmpty()) {
                    item(key = "history", span = { GridItemSpan(maxLineSpan) }) {
                        RecentQueriesCard(
                            history = state.history.take(8),
                            onSelect = { term ->
                                viewModel.selectHistory(term)
                                keyboard?.hide()
                            },
                            onRemove = viewModel::removeHistory,
                            onClear = viewModel::clearHistory,
                        )
                    }
                }
                if (state.provider == Provider.ANILIST) {
                    item(key = "browse_categories", span = { GridItemSpan(maxLineSpan) }) {
                        val currentSeason = remember { AnimeSeason.fromMonth(LocalDate.now().monthValue) }
                        val categories = remember(currentSeason) { searchBrowseCategories(currentSeason) }
                        BrowseCategoriesSection(
                            categories = categories,
                            onSelect = viewModel::applyFilters,
                        )
                    }
                }
                if (state.genreSuggestions.isNotEmpty()) {
                    item(key = "genre_ideas", span = { GridItemSpan(maxLineSpan) }) {
                        GenreSuggestionsSection(
                            genres = state.genreSuggestions,
                            selectedGenres = state.filters.genres,
                            onToggle = viewModel::selectGenreSuggestion,
                        )
                    }
                }
            }

            when {
                state.isLoading -> {
                    item(key = "searching", span = { GridItemSpan(maxLineSpan) }) {
                        SearchingBlock(
                            provider = state.provider,
                            query = state.trimmedQuery,
                            hasFilters = state.filters.isActive,
                            aspectRatio = dims.posterAspectRatio,
                        )
                    }
                }

                state.errorMessage != null && state.results.isEmpty() -> {
                    item(key = "error", span = { GridItemSpan(maxLineSpan) }) {
                        SearchStateCard(
                            title = "We couldn't load this",
                            message = state.errorMessage.orEmpty(),
                            icon = Icons.Rounded.ErrorOutline,
                            isError = true,
                            actionLabel = "Try again",
                            onAction = { viewModel.submitSearch() },
                        )
                    }
                }

                state.trimmedQuery.length == 1 && !state.filters.isActive -> {
                    item(key = "short_query", span = { GridItemSpan(maxLineSpan) }) {
                        ShortQueryNotice()
                    }
                }

                state.hasSearched && state.results.isEmpty() -> {
                    item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                        SearchStateCard(
                            title = searchEmptyTitle(state.trimmedQuery, state.filters),
                            message = searchEmptyMessage(state.filters),
                            icon = Icons.Rounded.Search,
                            actionLabel = searchEmptyActionLabel(state.filters),
                            onAction = if (state.filters.isActive) {
                                { viewModel.clearFilters() }
                            } else {
                                null
                            },
                        )
                    }
                }

                state.results.isNotEmpty() -> {
                    item(key = "results_header", span = { GridItemSpan(maxLineSpan) }) {
                        ResultsHeader(state = state)
                    }

                    gridItems(
                        items = state.results,
                        key = { anime -> anime.searchResultKey() },
                    ) { anime ->
                        SearchResultCard(
                            anime = anime,
                            status = state.statusFor(anime),
                            aspectRatio = dims.posterAspectRatio,
                            onClick = { onOpenAnime(anime.id) },
                        )
                    }

                    item(key = "results_footer", span = { GridItemSpan(maxLineSpan) }) {
                        ResultsFooter(
                            page = state.page,
                            hasNextPage = state.hasNextPage,
                            isLoadingMore = state.isLoadingMore,
                            errorMessage = state.errorMessage,
                            onLoadMore = { viewModel.loadNextPage() },
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        FilterSheet(
            initial = state.filters,
            genres = state.genres,
            provider = state.provider,
            onApply = { filters ->
                viewModel.applyFilters(filters)
                showFilterSheet = false
                keyboard?.hide()
            },
            onReset = {
                viewModel.clearFilters()
                showFilterSheet = false
                keyboard?.hide()
            },
            onDismiss = { showFilterSheet = false },
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Header: compact title, prominent search field, provider selector and active filter state
// ---------------------------------------------------------------------------------------------

@Composable
private fun SearchHeader(
    state: SearchUiState,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    onOpenFilters: () -> Unit,
    onSelectProvider: (Provider) -> Unit,
    onClearGenreFilters: () -> Unit,
    onToggleGenre: (String) -> Unit,
    onApplyFilters: (SearchFilters) -> Unit,
    onClearFilters: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        AniScreenHeader(
            title = SEARCH_TITLE,
            subtitle = SEARCH_SUBTITLE,
            statusBarsPadding = false,
            applyHorizontalPadding = false,
        )
        SearchField(
            query = state.query,
            onQueryChange = onQueryChange,
            onSubmit = onSubmit,
            onClear = onClear,
            filterCount = state.filterCount,
            onOpenFilters = onOpenFilters,
        )
        Spacer(Modifier.height(12.dp))
        ProviderSegmentedControl(
            selected = state.provider,
            onSelect = onSelectProvider,
        )
        if (state.trimmedQuery.isNotEmpty() || state.filters.isActive) {
            Spacer(Modifier.height(10.dp))
            QuickFilterRow(
                filters = state.filters,
                onClearGenreFilters = onClearGenreFilters,
                onToggleGenre = onToggleGenre,
                onApplyFilters = onApplyFilters,
            )
        }
        if (state.filters.isActive) {
            Spacer(Modifier.height(10.dp))
            ActiveFiltersRow(
                filters = state.filters,
                onApplyFilters = onApplyFilters,
                onClearFilters = onClearFilters,
            )
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    filterCount: Int,
    onOpenFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = filterCount > 0
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val shape = AniShapes.pill
    var focused by remember { mutableStateOf(false) }
    val highlight = active || focused

    Row(
        modifier = modifier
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
            if (query.isEmpty()) {
                Text(
                    text = SEARCH_FIELD_HINT,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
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
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = "Clear search", onClick = onClear),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            Spacer(Modifier.width(4.dp))
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClickLabel = "Open filters", onClick = onOpenFilters),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(primary.copy(alpha = if (active) 0.22f else 0.14f))
                    .border(1.dp, primary.copy(alpha = if (active) 0.80f else 0.45f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = if (active) "Filters, $filterCount active" else "Filters",
                    tint = primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (active) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 3.dp, end = 2.dp)
                        .size(17.dp)
                        .clip(CircleShape)
                        .background(primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = filterCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = onPrimary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProviderSegmentedControl(
    selected: Provider,
    onSelect: (Provider) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = AniShapes.pill
    Row(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = shape, raised = false)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Provider.entries.forEach { provider ->
            val isSelected = provider == selected
            val interaction = remember(provider) { MutableInteractionSource() }
            val selectedFill = if (isSelected) {
                Modifier.background(MaterialTheme.colorScheme.primary, shape)
            } else {
                Modifier
            }
            val contentColor = if (isSelected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .pressScale(interaction, 0.97f)
                    .clip(shape)
                    .then(selectedFill)
                    .semantics(mergeDescendants = true) {
                        role = Role.Tab
                        this.selected = isSelected
                    }
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                    ) { onSelect(provider) }
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = provider.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun QuickFilterRow(
    filters: SearchFilters,
    onClearGenreFilters: () -> Unit,
    onToggleGenre: (String) -> Unit,
    onApplyFilters: (SearchFilters) -> Unit,
) {
    val quickSelected = filters.genres.isEmpty() && filters.format == null
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "quick_all") {
            SearchFilterChip(
                label = "All",
                selected = quickSelected,
                role = Role.Tab,
                onClick = onClearGenreFilters,
            )
        }
        rowItems(
            items = QUICK_FILTER_GENRES,
            key = { genre -> "quick_$genre" },
        ) { genre ->
            SearchFilterChip(
                label = genre,
                selected = filters.genres.any { it.equals(genre, ignoreCase = true) },
                role = Role.Tab,
                onClick = { onToggleGenre(genre) },
            )
        }
        item(key = "quick_movies") {
            val movies = filters.format == AnimeFormat.MOVIE
            SearchFilterChip(
                label = "Movies",
                selected = movies,
                role = Role.Tab,
                onClick = {
                    onApplyFilters(
                        filters.copy(format = if (movies) null else AnimeFormat.MOVIE),
                    )
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveFiltersRow(
    filters: SearchFilters,
    onApplyFilters: (SearchFilters) -> Unit,
    onClearFilters: () -> Unit,
) {
    val chips = remember(filters) { activeSearchFilters(filters) }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        chips.forEach { chip ->
            key(chip.id) {
                SearchFilterChip(
                    label = chip.label,
                    selected = true,
                    trailingIcon = Icons.Rounded.Close,
                    onClickLabel = "Remove ${chip.label} filter",
                    onClick = { onApplyFilters(filters.withoutActiveFilter(chip.id)) },
                )
            }
        }
        key("clear_all") {
            SearchFilterChip(
                label = "Clear all",
                selected = false,
                onClick = onClearFilters,
            )
        }
    }
}

@Composable
private fun SearchFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role? = null,
    onClickLabel: String? = null,
    trailingIcon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = AniShapes.pill
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val base = modifier
        .heightIn(min = 48.dp)
        .pressScale(interaction, 0.96f)
        .clip(shape)
    val styled = if (selected) {
        base
            .background(primary, shape)
            .border(1.dp, primary, shape)
    } else {
        base.aniContentSurface(shape = shape, raised = false)
    }
    val contentColor = if (selected) onPrimary else MaterialTheme.colorScheme.onSurface
    val semanticsModifier = if (role == Role.Tab) {
        Modifier.semantics(mergeDescendants = true) {
            this.role = Role.Tab
            this.selected = selected
        }
    } else {
        Modifier
    }
    Row(
        modifier = styled
            .then(semanticsModifier)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = onClickLabel,
                role = if (role == Role.Tab) null else role ?: Role.Button,
                onClick = onClick,
            )
            .padding(
                start = 14.dp,
                end = if (trailingIcon != null) 10.dp else 14.dp,
                top = 8.dp,
                bottom = 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailingIcon != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun SearchSectionHeading(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.semantics { heading() },
    )
}

@Composable
private fun SearchCountChip(
    label: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .aniContentSurface(shape = AniShapes.pill, raised = false)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

// ---------------------------------------------------------------------------------------------
// Idle start sections
// ---------------------------------------------------------------------------------------------

@Composable
private fun IdleHint() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.medium, raised = false)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = SEARCH_IDLE_HINT,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuggestionSection(
    suggestions: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SearchSectionHeading(text = "Suggestions")
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            suggestions.forEach { term ->
                key(term) {
                    SearchFilterChip(
                        label = term,
                        selected = false,
                        onClickLabel = "Search $term",
                        onClick = { onSelect(term) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenreSuggestionsSection(
    genres: List<String>,
    selectedGenres: Set<String>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SearchSectionHeading(text = "Browse by genre")
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            genres.forEach { genre ->
                key(genre) {
                    SearchFilterChip(
                        label = genre,
                        selected = selectedGenres.any { it.equals(genre, ignoreCase = true) },
                        role = Role.Tab,
                        onClick = { onToggle(genre) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecentQueriesCard(
    history: List<String>,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.medium, raised = false)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Recent searches",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(AniShapes.pill)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Clear recent searches",
                        onClick = onClear,
                    )
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Clear",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            history.forEach { term ->
                key(term) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(AniShapes.pill)
                            .aniContentSurface(shape = AniShapes.pill, raised = false),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = term,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = "Search $term",
                                    onClick = { onSelect(term) },
                                )
                                .padding(start = 14.dp, end = 6.dp)
                                .wrapContentHeight(),
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(AniShapes.pill)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = "Remove $term",
                                    onClick = { onRemove(term) },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove $term",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowseCategoriesSection(
    categories: List<SearchBrowseCategory>,
    onSelect: (SearchFilters) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SearchSectionHeading(text = "Browse categories")
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            categories.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { category ->
                        BrowseCategoryCard(
                            category = category,
                            onClick = { onSelect(category.filters) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowseCategoryCard(
    category: SearchBrowseCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.medium
    val icon = when (category.kind) {
        SearchBrowseCategoryKind.TOP_RATED -> Icons.Rounded.Star
        SearchBrowseCategoryKind.SEASONAL_AIRING -> Icons.Rounded.Schedule
        SearchBrowseCategoryKind.POPULAR_MOVIES -> Icons.Rounded.Movie
        SearchBrowseCategoryKind.UPCOMING -> Icons.Rounded.CalendarMonth
    }
    val iconShape = RoundedCornerShape(AniRadius.compact)
    Column(
        modifier = modifier
            .heightIn(min = 128.dp)
            .pressScale(interaction, 0.97f)
            .aniContentSurface(shape = shape, raised = false)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "Browse ${category.label}",
                onClick = onClick,
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(iconShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.36f), iconShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = category.label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = category.subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Loading, message and results states
// ---------------------------------------------------------------------------------------------

@Composable
private fun SearchingBlock(
    provider: Provider,
    query: String,
    hasFilters: Boolean,
    aspectRatio: Float,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SearchSectionHeading(text = "Searching")
        Text(
            text = searchLoadingMessage(provider = provider, query = query, hasFilters = hasFilters),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SearchSkeleton(
            modifier = Modifier.fillMaxWidth(),
            aspectRatio = aspectRatio,
        )
    }
}

@Composable
private fun ShortQueryNotice() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.medium, raised = false)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = SEARCH_SHORT_QUERY_HINT,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SearchStateCard(
    title: String,
    message: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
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
                .background(tint.copy(alpha = 0.14f))
                .border(1.dp, tint.copy(alpha = 0.34f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(2.dp))
            AniPrimaryButton(
                text = actionLabel,
                onClick = onAction,
            )
        }
    }
}

@Composable
private fun ResultsHeader(state: SearchUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SearchSectionHeading(
                text = "Results",
                modifier = Modifier.weight(1f),
            )
            SearchCountChip(
                label = searchResultSummary(
                    count = state.results.size,
                    hasNextPage = state.hasNextPage,
                    provider = state.provider,
                ),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = searchSortSummary(state.filters.sort),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        searchProviderFilterNote(state.provider, state.filters.isActive)?.let { note ->
            Spacer(Modifier.height(2.dp))
            Text(
                text = note,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SearchResultCard(
    anime: Anime,
    status: TrackingStatus?,
    aspectRatio: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.medium
    val posterShape = RoundedCornerShape(AniRadius.compact)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction, 0.98f)
            .aniContentSurface(shape = shape, raised = false)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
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
                anime = anime,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                sizePx = 320 to 480,
            )
            if (status != null) {
                StatusBadge(
                    status = status,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                )
            }
            anime.averageRating?.let { rating ->
                RatingBadge(
                    rating = rating,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = anime.preferredTitle,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val meta = remember(anime) { anime.metaLine() }
        if (meta.isNotEmpty()) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (anime.genres.isNotEmpty()) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = anime.genres.take(2).joinToString(" \u00B7 "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ResultsFooter(
    page: Int,
    hasNextPage: Boolean,
    isLoadingMore: Boolean,
    errorMessage: String?,
    onLoadMore: () -> Unit,
) {
    // Lazy pagination: the next page is requested only when this footer scrolls into view.
    LaunchedEffect(hasNextPage, page, errorMessage) {
        if (hasNextPage && !isLoadingMore && errorMessage == null) {
            onLoadMore()
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isLoadingMore -> SkeletonShimmer {
                SkeletonBone(
                    modifier = Modifier
                        .width(150.dp)
                        .height(38.dp),
                    shape = AniShapes.pill,
                )
            }

            hasNextPage && errorMessage != null -> SearchFooterButton(
                label = "Retry loading more",
                onClick = onLoadMore,
            )

            hasNextPage -> SearchFooterButton(
                label = "Load more results",
                onClick = onLoadMore,
            )

            else -> Text(
                text = "That's everything we found",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SearchFooterButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = AniShapes.pill
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(interaction, 0.96f)
            .aniContentSurface(shape = shape, raised = true)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Filter bottom sheet
// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(
    initial: SearchFilters,
    genres: List<String>,
    provider: Provider,
    onApply: (SearchFilters) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember { mutableStateOf(initial) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = AniShapes.sheet,
        containerColor = LocalAniSurfaces.current.contentSurfaceRaised,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Refine your search",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                if (draft.activeCount > 0) {
                    SearchCountChip(label = searchActiveCountLabel(draft.activeCount))
                }
            }
            searchFilterSheetNote(provider)?.let { note ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // ---- Sort ---------------------------------------------------------------
            FilterSectionLabel("Sort by")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchSort.entries.forEach { sort ->
                    SearchFilterChip(
                        label = sort.label,
                        selected = draft.sort == sort,
                        role = Role.Tab,
                        onClick = { draft = draft.copy(sort = sort) },
                    )
                }
            }

            // ---- Genres (multi-select) ----------------------------------------------
            if (genres.isNotEmpty()) {
                FilterSectionLabel("Genres \u00B7 Multi-select")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    genres.forEach { genre ->
                        val selected = draft.genres.any { it.equals(genre, ignoreCase = true) }
                        SearchFilterChip(
                            label = genre,
                            selected = selected,
                            role = Role.Tab,
                            onClick = { draft = draft.toggleGenre(genre) },
                        )
                    }
                }
            }

            // ---- Year ---------------------------------------------------------------
            FilterSectionLabel("Year")
            val years = remember { listOf(null) + SearchFilters.selectableYears.take(40) }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                years.forEach { year ->
                    SearchFilterChip(
                        label = year?.toString() ?: "Any",
                        selected = draft.year == year,
                        role = Role.Tab,
                        onClick = { draft = draft.copy(year = if (draft.year == year) null else year) },
                    )
                }
            }

            // ---- Season -------------------------------------------------------------
            FilterSectionLabel("Season")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val seasons = listOf(null) + AnimeSeason.entries.filter { it != AnimeSeason.UNKNOWN }
                seasons.forEach { season ->
                    SearchFilterChip(
                        label = season?.label ?: "Any",
                        selected = draft.season == season,
                        role = Role.Tab,
                        onClick = { draft = draft.copy(season = if (draft.season == season) null else season) },
                    )
                }
            }

            // ---- Format -------------------------------------------------------------
            FilterSectionLabel("Format")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val formats = listOf(null) + AnimeFormat.entries.filter { it != AnimeFormat.UNKNOWN }
                formats.forEach { format ->
                    SearchFilterChip(
                        label = format?.label ?: "Any",
                        selected = draft.format == format,
                        role = Role.Tab,
                        onClick = { draft = draft.copy(format = if (draft.format == format) null else format) },
                    )
                }
            }

            // ---- Airing status ------------------------------------------------------
            FilterSectionLabel("Airing status")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val statuses = listOf(null) + AiringStatus.entries.filter { it != AiringStatus.UNKNOWN }
                statuses.forEach { status ->
                    SearchFilterChip(
                        label = status?.label ?: "Any",
                        selected = draft.airingStatus == status,
                        role = Role.Tab,
                        onClick = {
                            draft = draft.copy(
                                airingStatus = if (draft.airingStatus == status) null else status,
                            )
                        },
                    )
                }
            }

            // ---- Minimum rating -----------------------------------------------------
            FilterSectionLabel("Minimum rating")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val ratings = listOf(null) + SearchFilters.selectableRatings
                ratings.forEach { rating ->
                    SearchFilterChip(
                        label = rating?.let { "${formatRating(it)}+" } ?: "Any",
                        selected = draft.minRating == rating,
                        role = Role.Tab,
                        onClick = { draft = draft.copy(minRating = if (draft.minRating == rating) null else rating) },
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchResetButton(
                    enabled = draft.isActive || initial.isActive,
                    onClick = onReset,
                )
                AniPrimaryButton(
                    text = searchFilterApplyLabel(draft.activeCount),
                    onClick = { onApply(draft) },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun SearchResetButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = AniShapes.pill
    val contentColor = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    }
    Box(
        modifier = modifier
            .heightIn(min = 50.dp)
            .pressScale(interaction, 0.97f)
            .aniContentSurface(shape = shape, raised = false)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Reset",
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FilterSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .padding(top = 20.dp, bottom = 9.dp)
            .semantics { heading() },
    )
}