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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
import app.anibasic.android.domain.model.AiringStatus
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeFormat
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.SearchFilters
import app.anibasic.android.domain.model.SearchSort
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.ui.components.AniListPosterImage
import app.anibasic.android.ui.components.AniMetaChip
import app.anibasic.android.ui.components.AniPill
import app.anibasic.android.ui.components.AniPrimaryButton
import app.anibasic.android.ui.components.AniTonalButton
import app.anibasic.android.ui.components.AppBackground
import app.anibasic.android.ui.components.EmptyState
import app.anibasic.android.ui.components.ErrorState
import app.anibasic.android.ui.components.GlassChip
import app.anibasic.android.ui.components.GlassSegment
import app.anibasic.android.ui.components.GlassSegmentedControl
import app.anibasic.android.ui.components.GlassSurface
import app.anibasic.android.ui.components.GlassTagChip
import app.anibasic.android.ui.components.GlassTagGroup
import app.anibasic.android.ui.components.GlassVariant
import app.anibasic.android.ui.components.RatingBadge
import app.anibasic.android.ui.components.ScreenHeader
import app.anibasic.android.ui.components.SearchSkeleton
import app.anibasic.android.ui.components.SkeletonBone
import app.anibasic.android.ui.components.SkeletonShimmer
import app.anibasic.android.ui.components.StatusPill
import app.anibasic.android.ui.components.SynopsisParser
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.components.metaLine
import app.anibasic.android.ui.components.tagDotColor
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.aniSurface
import app.anibasic.android.ui.theme.pressScale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onOpenAnime: (Long) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dims = LocalAppDimensions.current
    val keyboard = LocalSoftwareKeyboardController.current
    var showFilterSheet by remember { mutableStateOf(false) }

    AppBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(top = 4.dp, bottom = dims.bottomBarClearance + 28.dp),
        ) {
            item(key = "header") {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = "Search",
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier
                                .weight(1f)
                                .semantics { heading() },
                        )
                        Spacer(Modifier.width(12.dp))
                        SyncStatusChip(
                            isLoading = state.isLoading || state.isLoadingMore,
                            hasError = state.errorMessage != null,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Text(
                        text = "One search across AniList, MyAnimeList & Kitsu.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .padding(top = 4.dp, bottom = 14.dp),
                    )
                    SearchField(
                        query = state.query,
                        onQueryChange = { viewModel.onQueryChange(it) },
                        onSubmit = {
                            viewModel.submitSearch()
                            keyboard?.hide()
                        },
                        onClear = { viewModel.onQueryChange("") },
                        filterCount = state.filterCount,
                        onOpenFilters = { showFilterSheet = true },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    Spacer(Modifier.height(14.dp))
                    // Provider selection: equal pill segments matching the mockup.
                    GlassSegmentedControl(
                        segments = Provider.entries.map { GlassSegment(it.displayName) },
                        selectedIndex = Provider.entries.indexOf(state.provider).coerceAtLeast(0),
                        onSelect = { index ->
                            Provider.entries.getOrNull(index)?.let { viewModel.selectProvider(it) }
                        },
                        scrollable = false,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    // Quick genre/format filters appear while searching or filtering; the idle
                    // layout stays clean and uses the Browse cards below instead.
                    if (state.trimmedQuery.isNotEmpty() || state.filters.isActive) {
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item(key = "quick_all") {
                                GlassChip(
                                    label = "All",
                                    selected = state.filters.genres.isEmpty() && state.filters.format == null,
                                    onClick = { viewModel.clearGenreFilters() },
                                )
                            }
                            val quickGenres = listOf("Action", "Romance", "Drama", "Sci-Fi", "Comedy", "Fantasy")
                            items(quickGenres, key = { "quick_$it" }) { genre ->
                                GlassChip(
                                    label = genre,
                                    selected = state.filters.genres.any { it.equals(genre, ignoreCase = true) },
                                    onClick = { viewModel.toggleGenre(genre) },
                                )
                            }
                            item(key = "quick_movies") {
                                val movies = state.filters.format == AnimeFormat.MOVIE
                                GlassChip(
                                    label = "Movies",
                                    selected = movies,
                                    onClick = {
                                        viewModel.applyFilters(
                                            state.filters.copy(format = if (movies) null else AnimeFormat.MOVIE),
                                        )
                                    },
                                )
                            }
                        }
                    }
                    if (state.filters.isActive) {
                        Spacer(Modifier.height(10.dp))
                        ActiveFilterSummary(
                            filters = state.filters,
                            onClearAll = { viewModel.clearFilters() },
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }

            // ---- Type-ahead suggestions -------------------------------------------------
            if (state.trimmedQuery.isNotEmpty() && state.suggestions.isNotEmpty() && !state.isLoading && !state.hasSearched) {
                item(key = "suggestions") {
                    GlassTagGroup(
                        title = "Suggestions",
                        tags = state.suggestions,
                        onTagClick = { term ->
                            viewModel.selectSuggestion(term)
                            keyboard?.hide()
                        },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
            }

            // ---- Idle content: browse categories, genre pills, real recent queries ----------
            if (state.trimmedQuery.isEmpty()) {
                if (state.provider == Provider.ANILIST) {
                    item(key = "browse_categories") {
                        val currentSeason = remember { AnimeSeason.fromMonth(java.time.LocalDate.now().monthValue) }
                        val categories = remember(currentSeason) {
                            listOf(
                                BrowseCategory(
                                    label = "Top rated",
                                    subtitle = "Highest catalog scores",
                                    filters = SearchFilters(sort = SearchSort.RATING),
                                    icon = Icons.Rounded.Star,
                                    tint = Color(0xFFF2CE7A),
                                ),
                                BrowseCategory(
                                    label = "Seasonal airing",
                                    subtitle = "Airing now",
                                    filters = SearchFilters(
                                        season = currentSeason,
                                        airingStatus = AiringStatus.AIRING,
                                        sort = SearchSort.POPULARITY,
                                    ),
                                    icon = Icons.Rounded.Schedule,
                                    tint = Color(0xFF5AA9FF),
                                ),
                                BrowseCategory(
                                    label = "Popular movies",
                                    subtitle = "Feature films",
                                    filters = SearchFilters(
                                        format = AnimeFormat.MOVIE,
                                        sort = SearchSort.POPULARITY,
                                    ),
                                    icon = Icons.Rounded.Movie,
                                    tint = Color(0xFFF5A54C),
                                ),
                                BrowseCategory(
                                    label = "Upcoming",
                                    subtitle = "Not yet aired",
                                    filters = SearchFilters(
                                        airingStatus = AiringStatus.NOT_YET_AIRED,
                                        sort = SearchSort.POPULARITY,
                                    ),
                                    icon = Icons.Rounded.CalendarMonth,
                                    tint = Color(0xFFB388FF),
                                ),
                            )
                        }
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            SearchSectionLabel(
                                text = "Browse categories",
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Column(
                                modifier = Modifier.padding(horizontal = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                categories.chunked(2).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        rowItems.forEach { category ->
                                            BrowseCategoryCard(
                                                label = category.label,
                                                subtitle = category.subtitle,
                                                icon = category.icon,
                                                tint = category.tint,
                                                selected = state.filters.normalized() == category.filters.normalized(),
                                                onClick = { viewModel.applyFilters(category.filters) },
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
                }

                if (state.genreSuggestions.isNotEmpty()) {
                    item(key = "genre_ideas") {
                        GlassTagGroup(
                            title = "Browse by genre",
                            metaLabel = "${state.genreSuggestions.size} curated",
                            tags = state.genreSuggestions,
                            selectedTags = state.filters.genres,
                            onTagClick = { genre -> viewModel.selectGenreSuggestion(genre) },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        )
                    }
                }

                if (state.history.isNotEmpty()) {
                    item(key = "history") {
                        RecentQueriesCard(
                            history = state.history.take(8),
                            onSelect = { term ->
                                viewModel.selectHistory(term)
                                keyboard?.hide()
                            },
                            onClear = { viewModel.clearHistory() },
                            modifier = Modifier
                                .padding(horizontal = 20.dp)
                                .padding(top = 2.dp, bottom = 10.dp),
                        )
                    }
                }
            }

            val hasCriteria = state.trimmedQuery.isNotEmpty() || state.filters.isActive
            when {
                state.isLoading -> {
                    item(key = "searching") {
                        SearchingBlock(
                            provider = state.provider,
                            query = state.trimmedQuery,
                            hasFilters = state.filters.isActive,
                        )
                    }
                }

                state.errorMessage != null && state.results.isEmpty() -> {
                    item(key = "error") {
                        ErrorState(
                            message = state.errorMessage.orEmpty(),
                            onRetry = { viewModel.submitSearch() },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                        )
                    }
                }

                state.trimmedQuery.length == 1 && !state.filters.isActive -> {
                    item(key = "short") {
                        Text(
                            text = "Keep typing \u2014 searches begin at two characters.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        )
                    }
                }

                state.hasSearched && state.results.isEmpty() -> {
                    item(key = "empty") {
                        EmptyState(
                            title = when {
                                state.trimmedQuery.isNotEmpty() -> "No matches for \u201C${state.trimmedQuery}\u201D"
                                state.filters.genres.size == 1 -> "No ${state.filters.genres.first()} titles found"
                                else -> "Nothing matches these filters"
                            },
                            message = if (state.filters.isActive) {
                                "Try removing a filter, checking the spelling, or switching catalogs above."
                            } else {
                                "Check the spelling, try a shorter title, or switch catalogs above."
                            },
                            actionLabel = if (state.filters.isActive) "Clear filters" else null,
                            onAction = if (state.filters.isActive) {
                                { viewModel.clearFilters() }
                            } else {
                                null
                            },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        )
                    }
                }

                state.results.isNotEmpty() -> {
                    item(key = "results_header") {
                        Column(modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SearchSectionLabel(
                                    text = "Results",
                                    modifier = Modifier.weight(1f),
                                )
                                AniMetaChip(
                                    label = "${state.results.size}${if (state.hasNextPage) "+" else ""} on ${state.provider.displayName}",
                                )
                            }
                            Text(
                                text = "Sorted by ${state.filters.sort.label.lowercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp),
                            )
                            if (state.provider != Provider.ANILIST && state.filters.isActive) {
                                Text(
                                    text = "${state.provider.displayName} applies text search only; some filters may be ignored by this catalog.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp),
                                )
                            }
                        }
                    }

                    itemsIndexed(
                        items = state.results,
                        key = { index, anime -> "result_${anime.id}_${anime.title}_$index" },
                    ) { _, anime ->
                        SearchResultRow(
                            anime = anime,
                            status = state.statusFor(anime),
                            onClick = { onOpenAnime(anime.id) },
                        )
                    }

                    item(key = "results_footer") {
                        ResultsFooter(
                            page = state.page,
                            hasNextPage = state.hasNextPage,
                            isLoadingMore = state.isLoadingMore,
                            errorMessage = state.errorMessage,
                            onLoadMore = { viewModel.loadNextPage() },
                        )
                    }
                }

                !hasCriteria && state.history.isEmpty() -> {
                    item(key = "idle") {
                        EmptyState(
                            title = "Search every catalog",
                            message = "Type at least two letters to look through AniList, MyAnimeList or Kitsu, or pick a genre above.",
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 30.dp),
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
            },
            onDismiss = { showFilterSheet = false },
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Section label
// ---------------------------------------------------------------------------------------------

@Composable
private fun SearchSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        trailing?.invoke()
    }
}

// ---------------------------------------------------------------------------------------------
// Search field
// ---------------------------------------------------------------------------------------------

@Composable
private fun SyncStatusChip(
    isLoading: Boolean,
    hasError: Boolean,
    modifier: Modifier = Modifier,
) {
    val label = when {
        hasError -> "Offline"
        isLoading -> "Searching"
        else -> "Synced"
    }
    val dotColor = if (hasError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier
            .aniSurface(shape = AniShapes.pill, floating = true, shadow = false)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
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
            .height(58.dp)
            .aniSurface(shape = shape, floating = true, shadow = false)
            .then(
                if (highlight) {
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
            tint = if (highlight) primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = "Search titles, genres, seasons\u2026",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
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
                    .clip(AniShapes.pill)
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
            Spacer(Modifier.width(2.dp))
        }
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClickLabel = "Open filters", onClick = onOpenFilters),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .height(42.dp)
                    .clip(AniShapes.pill)
                    .background(
                        if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                    .border(
                        width = 1.dp,
                        color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else surfaces.cardBorder,
                        shape = AniShapes.pill,
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FilterList,
                    contentDescription = if (active) "Filters, $filterCount active" else "Filters",
                    tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
                if (active) {
                    Text(
                        text = filterCount.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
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
private fun ActiveFilterSummary(
    filters: SearchFilters,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val parts = buildList {
        filters.genres.sorted().forEach { add(it) }
        filters.year?.let { add(it.toString()) }
        filters.season?.takeIf { it != AnimeSeason.UNKNOWN }?.let { add(it.label) }
        filters.format?.takeIf { it != AnimeFormat.UNKNOWN }?.let { add(it.label) }
        filters.airingStatus?.takeIf { it != AiringStatus.UNKNOWN }?.let { add(it.label) }
        filters.minRating?.let { add("${formatRating(it)}+ rating") }
        filters.sort.takeIf { it != SearchSort.RELEVANCE }?.let { add(it.label) }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AniRadius.control))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(AniRadius.control))
            .padding(start = 14.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.FilterList,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = parts.joinToString(" \u00B7 "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onClearAll,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
        ) {
            Text(
                text = "Clear",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Suggestion chips / searching / rows
// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecentSearchChip(
    term: String,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val shape = RoundedCornerShape(AniRadius.compact)
    Row(
        modifier = Modifier
            .clip(shape)
            .aniSurface(shape = shape, floating = true, shadow = false),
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
                .clickable(role = Role.Button, onClickLabel = "Search $term", onClick = onClick)
                .padding(start = 14.dp, end = 6.dp)
                .wrapContentHeight(),
        )
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(shape)
                .clickable(role = Role.Button, onClickLabel = "Remove $term", onClick = onRemove),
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

private data class BrowseCategory(
    val label: String,
    val subtitle: String,
    val filters: SearchFilters,
    val icon: ImageVector,
    val tint: Color,
)

@Composable
private fun BrowseCategoryCard(
    label: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.medium
    val tileShape = RoundedCornerShape(14.dp)
    GlassSurface(
        modifier = modifier
            .heightIn(min = 86.dp)
            .pressScale(interactionSource, 0.97f)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        variant = if (selected) GlassVariant.INTERACTIVE else GlassVariant.STANDARD,
        shape = shape,
        contentPadding = 12.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(tileShape)
                    .background(tint.copy(alpha = 0.16f))
                    .border(1.dp, tint.copy(alpha = 0.38f), tileShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecentQueriesCard(
    history: List<String>,
    onSelect: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clearInteraction = remember { MutableInteractionSource() }
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        variant = GlassVariant.STANDARD,
        shape = MaterialTheme.shapes.medium,
        contentPadding = 16.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Recent queries",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .pressScale(clearInteraction, 0.95f)
                        .clip(AniShapes.pill)
                        .clickable(
                            interactionSource = clearInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onClear,
                        )
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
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
                history.forEachIndexed { index, term ->
                    val interaction = remember(term) { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .pressScale(interaction, 0.96f)
                            .aniSurface(shape = AniShapes.pill, floating = true, shadow = false)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                role = Role.Button,
                                onClickLabel = "Search $term",
                                onClick = { onSelect(term) },
                            )
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "#${index + 1}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                        )
                        Text(
                            text = term,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchingBlock(
    provider: Provider,
    query: String,
    hasFilters: Boolean,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SearchSectionLabel(
            text = "Searching",
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        Text(
            text = when {
                query.isNotEmpty() -> "Searching ${provider.displayName} for \u201C$query\u201D\u2026"
                hasFilters -> "Applying filters on ${provider.displayName}\u2026"
                else -> "Searching ${provider.displayName}\u2026"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
        )
        SearchSkeleton()
    }
}

@Composable
private fun SearchResultRow(
    anime: Anime,
    status: TrackingStatus?,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(AniRadius.control)
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .pressScale(interactionSource, 0.985f)
            .aniSurface(shape = MaterialTheme.shapes.medium, elevated = true)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .width(78.dp)
                .height(116.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            AniListPosterImage(
                anime = anime,
                contentDescription = anime.preferredTitle,
                modifier = Modifier.fillMaxSize(),
                sizePx = 260 to 380,
            )
            anime.averageRating?.let { rating ->
                RatingBadge(
                    rating = rating,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 2.dp),
        ) {
            Text(
                text = anime.preferredTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            val meta = anime.metaLine()
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (status != null) {
                Spacer(Modifier.height(6.dp))
                // Real library tracking only: results the viewer hasn't tracked stay unbadged.
                StatusPill(status = status)
            }
            if (anime.genres.isNotEmpty()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = anime.genres.take(3).joinToString("  \u00B7  "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val synopsis = remember(anime.synopsis) {
                SynopsisParser.plainText(anime.synopsis)?.takeIf { it.isNotBlank() }
            }
            if (synopsis != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = synopsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
            .padding(vertical = 22.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isLoadingMore -> SkeletonShimmer {
                SkeletonBone(modifier = Modifier.width(150.dp).height(36.dp), shape = AniShapes.pill)
            }

            hasNextPage && errorMessage != null -> AniPill(
                label = "Retry loading more",
                selected = false,
                onClick = onLoadMore,
            )

            hasNextPage -> AniPill(
                label = "Load more results",
                selected = false,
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
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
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
                    AniMetaChip(label = "${draft.activeCount} active")
                }
            }
            if (provider != Provider.ANILIST) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${provider.displayName} only supports text search in this build; filters apply on AniList.",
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
                    AniPill(
                        label = sort.label,
                        selected = draft.sort == sort,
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
                        AniPill(
                            label = genre,
                            selected = selected,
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
                    AniPill(
                        label = year?.toString() ?: "Any",
                        selected = draft.year == year,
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
                    AniPill(
                        label = season?.label ?: "Any",
                        selected = draft.season == season,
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
                    AniPill(
                        label = format?.label ?: "Any",
                        selected = draft.format == format,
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
                    AniPill(
                        label = status?.label ?: "Any",
                        selected = draft.airingStatus == status,
                        onClick = { draft = draft.copy(airingStatus = if (draft.airingStatus == status) null else status) },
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
                    AniPill(
                        label = rating?.let { "${formatRating(it)}+" } ?: "Any",
                        selected = draft.minRating == rating,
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
                AniTonalButton(
                    text = "Reset",
                    onClick = onReset,
                    enabled = draft.isActive || initial.isActive,
                )
                AniPrimaryButton(
                    text = if (draft.activeCount > 0) "Show results (${draft.activeCount})" else "Show results",
                    onClick = { onApply(draft) },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.navigationBarsPadding())
        }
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
