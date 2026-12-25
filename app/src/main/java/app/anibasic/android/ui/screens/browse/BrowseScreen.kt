package app.anibasic.android.ui.screens.browse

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.ui.components.AniBackground
import app.anibasic.android.ui.theme.aniSurface
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.components.SkeletonBone
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniPill
import app.anibasic.android.ui.components.AniPoster
import app.anibasic.android.ui.components.EmptyStateView
import app.anibasic.android.ui.components.ErrorStateView
import app.anibasic.android.ui.components.GridSkeleton
import app.anibasic.android.ui.components.gridCellsFor
import app.anibasic.android.ui.theme.AppDimensions
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.LocalAppearanceSettings
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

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
    val columns = gridCellsFor(appearance, dims)
    val gridState = rememberLazyGridState()

    LaunchedEffect(gridState, state.visibleItems.size, state.hasNextPage) {
        snapshotFlow {
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = gridState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 5
        }
            .distinctUntilChanged()
            .filter { it }
            .collect { viewModel.loadNextPage() }
    }

    AniBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 6.dp)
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
                        text = "BROWSE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.8.sp,
                    )
                    Text(
                        text = state.category.label,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${state.visibleItems.size}${if (state.hasNextPage) "+" else ""} titles",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            when {
                state.isLoading && state.items.isEmpty() -> {
                    Spacer(Modifier.height(8.dp))
                    GridSkeleton(
                        columns = columns,
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
                    )
                }

                state.errorMessage != null && state.items.isEmpty() -> {
                    ErrorStateView(
                        message = state.errorMessage.orEmpty(),
                        onRetry = { viewModel.retry() },
                        modifier = Modifier.padding(top = 48.dp),
                    )
                }

                else -> {
                    LazyVerticalGrid(
                        columns = columns,
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 44.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        item(key = "categories", span = { GridItemSpan(maxLineSpan) }) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(BrowseCategory.entries) { category ->
                                    AniPill(
                                        label = category.label,
                                        selected = state.category == category,
                                        onClick = { viewModel.selectCategory(category) },
                                    )
                                }
                            }
                        }

                        item(key = "providers", span = { GridItemSpan(maxLineSpan) }) {
                            Column {
                                Text(
                                    text = "CATALOG",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    letterSpacing = 1.6.sp,
                                )
                                Spacer(Modifier.height(8.dp))
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(Provider.entries) { provider ->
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
                            item(key = "genres", span = { GridItemSpan(maxLineSpan) }) {
                                Column {
                                    Text(
                                        text = "GENRE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        letterSpacing = 1.6.sp,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        item(key = "genre_all") {
                                            AniPill(
                                                label = "All genres",
                                                selected = state.selectedGenre == null,
                                                onClick = { viewModel.selectGenre(state.selectedGenre) },
                                            )
                                        }
                                        items(state.genres) { genre ->
                                            AniPill(
                                                label = genre,
                                                selected = state.selectedGenre.equals(genre, ignoreCase = true),
                                                onClick = { viewModel.selectGenre(genre) },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "sort", span = { GridItemSpan(maxLineSpan) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (state.selectedGenre != null) {
                                        "Showing ${state.selectedGenre}"
                                    } else {
                                        "Sorted by"
                                    },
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
                            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                                Column(modifier = Modifier.padding(top = 24.dp)) {
                                    if (state.errorMessage != null) {
                                        ErrorStateView(
                                            message = state.errorMessage.orEmpty(),
                                            onRetry = { viewModel.retry() },
                                        )
                                    } else {
                                        EmptyStateView(
                                            title = "Nothing here yet",
                                            message = "This catalog returned no titles for ${state.category.label.lowercase()}. Try another category or provider.",
                                            actionLabel = "Refresh",
                                            onAction = { viewModel.retry() },
                                        )
                                    }
                                }
                            }
                        } else if (state.visibleItems.isEmpty()) {
                            item(key = "no_genre", span = { GridItemSpan(maxLineSpan) }) {
                                EmptyStateView(
                                    title = "No ${state.selectedGenre.orEmpty()} titles on this page",
                                    message = "Clear the genre filter or load more results.",
                                    actionLabel = "Clear genre",
                                    onAction = { viewModel.selectGenre(state.selectedGenre) },
                                    modifier = Modifier.padding(top = 20.dp),
                                )
                            }
                        } else {
                            itemsIndexed(
                                items = state.visibleItems,
                                key = { index, anime -> "browse_${anime.id}_${anime.title}_$index" },
                            ) { _, anime ->
                                AniPoster(
                                    anime = anime,
                                    onClick = { onOpenAnime(anime.id) },
                                    aspectRatio = dims.posterAspectRatio,
                                )
                            }
                        }

                        if (state.items.isNotEmpty()) {
                            item(key = "footer", span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    when {
                                        state.isLoadingMore -> SkeletonBone(
                                            modifier = Modifier.width(120.dp).height(34.dp),
                                            shape = AniShapes.pill,
                                        )

                                        state.hasNextPage -> AniPill(
                                            label = "Load more",
                                            selected = false,
                                            onClick = { viewModel.loadNextPage() },
                                        )

                                        state.errorMessage != null -> Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = state.errorMessage.orEmpty(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            AniPill(
                                                label = "Retry",
                                                selected = false,
                                                onClick = { viewModel.retry() },
                                            )
                                        }

                                        else -> Text(
                                            text = if (state.selectedGenre == null) "You've reached the end" else "End of loaded results",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SortMenu(
    current: BrowseSort,
    onSelect: (BrowseSort) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                .clickable { expanded = true }
                .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = current.label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Icon(
                imageVector = Icons.Rounded.ArrowDropDown,
                contentDescription = "Change sort order",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            BrowseSort.entries.forEach { sort ->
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
