package app.anibasic.android.ui.screens.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.ui.components.AniActionPill
import app.anibasic.android.ui.components.AniContentCard
import app.anibasic.android.ui.components.AniEmptyState
import app.anibasic.android.ui.components.AniErrorState
import app.anibasic.android.ui.components.AniListPosterImage
import app.anibasic.android.ui.components.AniPill
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.RatingBadge
import app.anibasic.android.ui.components.SkeletonBone
import app.anibasic.android.ui.components.gridCellsFor
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.LocalAniInsets
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.LocalAppSpacing
import app.anibasic.android.ui.theme.LocalAppearanceSettings
import app.anibasic.android.ui.theme.aniContentSurface
import app.anibasic.android.ui.theme.pressScale
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

/**
 * Browse - Gilded Night catalog screen: one status-bar-aware lazy grid holds the scrolling header,
 * filter rails, sort control, solid poster results and pagination footer. Category, provider,
 * genre, sort, paging and retry behavior stay in BrowseViewModel; this screen only renders real
 * state and forwards onBack/onOpenAnime.
 */
@Composable
fun BrowseScreen(
    initialCategory: BrowseCategory?,
    onBack: () -> Unit,
    onOpenAnime: (Long) -> Unit,
    viewModel: BrowseViewModel = hiltViewModel(),
) {
    LaunchedEffect(initialCategory) {
        if (initialCategory != null) viewModel.applyInitialCategory(initialCategory)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val appearance = LocalAppearanceSettings.current
    val dims = LocalAppDimensions.current
    val spacing = LocalAppSpacing.current
    val columns = gridCellsFor(appearance, dims)
    val gridState = rememberLazyGridState()
    val horizontal = spacing.screenHorizontal
    val initialLoading = browseInitialLoading(state.isLoading, state.items.size)
    val initialError = browseInitialError(state.errorMessage, state.items.size)
    val gridEntries = remember(state.visibleItems) { browseGridItems(state.visibleItems) }

    LaunchedEffect(gridState, state.visibleItems.size, state.hasNextPage) {
        snapshotFlow {
            val layout = gridState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            browseShouldLoadNextPage(lastVisible, layout.totalItemsCount)
        }
            .distinctUntilChanged()
            .filter { it }
            .collect { viewModel.loadNextPage() }
    }

    AniScreenScaffold {
        LazyVerticalGrid(
            columns = columns,
            state = gridState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = horizontal,
                end = horizontal,
                top = 4.dp,
                bottom = LocalAniInsets.current.contentBottom,
            ),
            horizontalArrangement = Arrangement.spacedBy(spacing.cardGap),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            item(key = "browse_header", span = { GridItemSpan(maxLineSpan) }) {
                AniScreenHeader(
                    title = state.category.label,
                    onBack = onBack,
                    statusBarsPadding = false,
                    applyHorizontalPadding = false,
                    trailing = {
                        BrowseCountChip(
                            label = browseResultCountLabel(
                                count = state.visibleItems.size,
                                hasNextPage = state.hasNextPage,
                            ),
                        )
                    },
                )
            }

            when {
                initialLoading -> {
                    item(key = "browse_loading", span = { GridItemSpan(maxLineSpan) }) {
                        BrowseGridSkeleton(aspectRatio = dims.posterAspectRatio)
                    }
                }

                initialError -> {
                    item(key = "browse_error", span = { GridItemSpan(maxLineSpan) }) {
                        AniErrorState(
                            title = BROWSE_ERROR_TITLE,
                            message = state.errorMessage.orEmpty(),
                            onRetry = { viewModel.retry() },
                        )
                    }
                }

                else -> {
                    item(key = "browse_categories", span = { GridItemSpan(maxLineSpan) }) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            lazyRowItems(
                                items = BrowseCategory.entries,
                                key = { category -> "browse_category_${category.name}" },
                            ) { category ->
                                AniPill(
                                    label = category.label,
                                    selected = state.category == category,
                                    onClick = { viewModel.selectCategory(category) },
                                )
                            }
                        }
                    }

                    item(key = "browse_providers", span = { GridItemSpan(maxLineSpan) }) {
                        Column {
                            BrowseFilterLabel(text = BROWSE_CATALOG_LABEL)
                            Spacer(Modifier.height(8.dp))
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                lazyRowItems(
                                    items = Provider.entries,
                                    key = { provider -> "browse_provider_${provider.name}" },
                                ) { provider ->
                                    AniPill(
                                        label = provider.displayName,
                                        selected = state.provider == provider,
                                        onClick = { viewModel.selectProvider(provider) },
                                    )
                                }
                            }
                        }
                    }

                    if (state.genres.isNotEmpty()) {
                        item(key = "browse_genres", span = { GridItemSpan(maxLineSpan) }) {
                            Column {
                                BrowseFilterLabel(text = BROWSE_GENRE_LABEL)
                                Spacer(Modifier.height(8.dp))
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    item(key = "browse_genre_all") {
                                        AniPill(
                                            label = BROWSE_ALL_GENRES,
                                            selected = state.selectedGenre == null,
                                            onClick = { viewModel.selectGenre(state.selectedGenre) },
                                        )
                                    }
                                    lazyRowItems(
                                        items = state.genres,
                                        key = { genre -> "browse_genre_${genre.lowercase()}" },
                                    ) { genre ->
                                        AniPill(
                                            label = genre,
                                            selected = browseGenreMatches(genre, state.selectedGenre),
                                            onClick = { viewModel.selectGenre(genre) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "browse_sort", span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = browseResultsContextLabel(state.selectedGenre),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            SortMenu(
                                current = state.sort,
                                onSelect = { viewModel.selectSort(it) },
                            )
                        }
                    }

                    if (state.items.isEmpty()) {
                        item(key = "browse_empty", span = { GridItemSpan(maxLineSpan) }) {
                            AniEmptyState(
                                icon = Icons.Rounded.Movie,
                                title = BROWSE_EMPTY_TITLE,
                                message = browseEmptyMessage(state.category.label),
                                actionLabel = BROWSE_EMPTY_ACTION,
                                onAction = { viewModel.retry() },
                            )
                        }
                    } else if (state.visibleItems.isEmpty()) {
                        item(key = "browse_no_genre", span = { GridItemSpan(maxLineSpan) }) {
                            AniEmptyState(
                                icon = Icons.Rounded.FilterList,
                                title = browseNoGenreTitle(state.selectedGenre.orEmpty()),
                                message = BROWSE_NO_GENRE_MESSAGE,
                                actionLabel = BROWSE_NO_GENRE_ACTION,
                                onAction = { viewModel.selectGenre(state.selectedGenre) },
                            )
                        }
                    } else {
                        gridItems(
                            items = gridEntries,
                            key = { entry -> entry.key },
                        ) { entry ->
                            BrowseResultCard(
                                anime = entry.anime,
                                aspectRatio = dims.posterAspectRatio,
                                onClick = { onOpenAnime(entry.anime.id) },
                            )
                        }
                    }

                    if (state.items.isNotEmpty()) {
                        item(key = "browse_footer", span = { GridItemSpan(maxLineSpan) }) {
                            BrowseFooter(
                                isLoadingMore = state.isLoadingMore,
                                hasNextPage = state.hasNextPage,
                                errorMessage = state.errorMessage,
                                selectedGenre = state.selectedGenre,
                                onLoadMore = { viewModel.loadNextPage() },
                                onRetry = { viewModel.retry() },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowseCountChip(
    label: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aniContentSurface(shape = AniShapes.pill, raised = false)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BrowseFilterLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun BrowseResultCard(
    anime: Anime,
    aspectRatio: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.medium
    val posterShape = RoundedCornerShape(AniRadius.compact)
    val meta = remember(anime) { browseMetaLine(anime) }
    val genres = remember(anime) { browseGenreLine(anime) }
    AniContentCard(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction, 0.98f)
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "Open ${anime.preferredTitle}",
                onClick = onClick,
            ),
        shape = shape,
        raised = false,
        contentPadding = PaddingValues(AniSpacingScale.space2),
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
        if (genres.isNotEmpty()) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = genres,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BrowseFooter(
    isLoadingMore: Boolean,
    hasNextPage: Boolean,
    errorMessage: String?,
    selectedGenre: String?,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isLoadingMore -> SkeletonBone(
                modifier = Modifier.width(120.dp).height(34.dp),
                shape = AniShapes.pill,
            )

            hasNextPage -> AniActionPill(
                label = BROWSE_LOAD_MORE_LABEL,
                onClick = onLoadMore,
            )

            errorMessage != null -> Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                AniActionPill(
                    label = BROWSE_RETRY_LABEL,
                    onClick = onRetry,
                )
            }

            else -> Text(
                text = browseFooterEndMessage(selectedGenre),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SortMenu(
    current: BrowseSort,
    onSelect: (BrowseSort) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    Box {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .pressScale(interactionSource, 0.96f)
                .aniContentSurface(shape = AniShapes.pill, raised = false)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                ) { expanded = true }
                .padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = current.label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
            )
            Icon(
                imageVector = Icons.Rounded.ArrowDropDown,
                contentDescription = "Change sort order",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = LocalAniSurfaces.current.contentSurfaceRaised,
        ) {
            BrowseSort.entries.forEach { sort ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = sort.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (sort == current) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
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
