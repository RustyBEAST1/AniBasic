package app.anibasic.android.ui.screens.discover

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.data.artwork.BetterPosterUrl
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.HomeSectionType
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.ui.components.AniBackground
import app.anibasic.android.ui.components.AniBasicEmblem
import app.anibasic.android.ui.components.AniBasicWordmark
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniMetaChip
import app.anibasic.android.ui.components.AniPoster
import app.anibasic.android.ui.components.AniPrimaryButton
import app.anibasic.android.ui.components.AniProgressBar
import app.anibasic.android.ui.components.AniTonalButton
import app.anibasic.android.ui.components.BetterPosterImage
import app.anibasic.android.ui.components.DiscoverSkeleton
import app.anibasic.android.ui.components.EmptyStateView
import app.anibasic.android.ui.components.ErrorStateView
import app.anibasic.android.ui.components.RatingBadge
import app.anibasic.android.ui.components.SectionHeading
import app.anibasic.android.ui.components.StatusBadge
import app.anibasic.android.ui.components.asSynopsis
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.components.metaLine
import app.anibasic.android.ui.screens.browse.BrowseCategory
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.LocalAniGradients
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.LocalAppSpacing
import app.anibasic.android.ui.theme.LocalAppearanceSettings
import app.anibasic.android.ui.theme.OverlayOnArt
import app.anibasic.android.ui.theme.OverlayOnArtMuted
import app.anibasic.android.ui.theme.OverlayOnArtStrong
import app.anibasic.android.ui.theme.OverlayScrim
import app.anibasic.android.ui.theme.RatingGold
import app.anibasic.android.ui.components.adaptiveStatusColor
import app.anibasic.android.ui.theme.aniSurface
import app.anibasic.android.ui.theme.pressScale
import app.anibasic.android.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/**
 * Discover — the artwork-first cover of AniBasic.
 *
 * An immersive but tightly composed hero sits above editorial rails whose visibility and order
 * follow the viewer's Home Section settings. "For You" is always computed from real library genres.
 */
@Composable
fun DiscoverScreen(
    onOpenAnime: (Long) -> Unit,
    onOpenBrowse: (BrowseCategory) -> Unit,
    onOpenRecommendations: () -> Unit,
    viewModel: DiscoverViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val appearance = LocalAppearanceSettings.current

    val glow = state.featuredAtmosphere?.ambientGlow?.takeIf { appearance.dynamicDetailAtmosphere }
        ?: state.featuredAtmosphere?.accent?.takeIf { appearance.dynamicDetailAtmosphere }

    // The hero title currently on the marquee drives the blurred cinematic backdrop. It changes
    // only on page settle, never during scroll, so the downsampled blur is reused from the cache.
    var heroFocus by remember { mutableStateOf<Anime?>(null) }
    val backdropArt = remember(heroFocus?.id, heroFocus?.imdbId, heroFocus?.posterImage) {
        heroFocus?.let { anime ->
            BetterPosterUrl.forImdb(anime.imdbId) ?: BetterPosterUrl.sanitized(anime.posterImage)
        }
    }

    AniBackground(glowColor = glow, artworkUrl = backdropArt) {
        when {
            // The skeleton draws its own full-bleed hero and top bar, so it owns the status-bar inset.
            state.isLoading && !state.hasContent -> {
                DiscoverSkeleton(modifier = Modifier.fillMaxSize())
            }

            state.errorMessage != null && !state.hasContent -> {
                DiscoverMessageState(
                    provider = state.provider,
                    onRefresh = { viewModel.refresh() },
                ) {
                    ErrorStateView(
                        message = state.errorMessage.orEmpty(),
                        onRetry = { viewModel.refresh() },
                    )
                }
            }

            !state.hasContent -> {
                DiscoverMessageState(
                    provider = state.provider,
                    onRefresh = { viewModel.refresh() },
                ) {
                    EmptyStateView(
                        title = "Nothing on the marquee yet",
                        message = "The catalog couldn't return trending titles right now. Pull the feed again in a moment.",
                        actionLabel = "Refresh feed",
                        onAction = { viewModel.refresh() },
                    )
                }
            }

            else -> {
                DiscoverFeed(
                    state = state,
                    onOpenAnime = onOpenAnime,
                    onOpenBrowse = onOpenBrowse,
                    onOpenRecommendations = onOpenRecommendations,
                    onRefresh = { viewModel.refresh() },
                    onQuickAdd = { viewModel.quickAddToPlanning(it) },
                    onIncrementEpisode = { viewModel.incrementEpisode(it) },
                    onFocusAnime = { heroFocus = it },
                )
            }
        }
    }
}

/**
 * Shared shell for the Discover error and empty states: the same top bar as the loaded feed above a
 * card that stays optically centred in the space left over by the floating bottom bar and scrolls
 * when large font scales make it taller than the viewport.
 */
@Composable
private fun DiscoverMessageState(
    provider: Provider,
    onRefresh: () -> Unit,
    content: @Composable () -> Unit,
) {
    val dims = LocalAppDimensions.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        DiscoverTopBar(
            provider = provider,
            onRefresh = onRefresh,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(bottom = dims.bottomBarClearance)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun DiscoverFeed(
    state: DiscoverUiState,
    onOpenAnime: (Long) -> Unit,
    onOpenBrowse: (BrowseCategory) -> Unit,
    onOpenRecommendations: () -> Unit,
    onRefresh: () -> Unit,
    onQuickAdd: (Anime) -> Unit,
    onIncrementEpisode: (Long) -> Unit,
    onFocusAnime: (Anime) -> Unit,
) {
    val appearance = LocalAppearanceSettings.current
    val dims = LocalAppDimensions.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = dims.bottomBarClearance + 28.dp),
    ) {
        item(key = "hero") {
            DiscoverHero(
                items = state.featuredItems,
                provider = state.provider,
                trackedStatus = state.trackedStatus,
                isRefreshing = state.isLoading,
                onOpenAnime = onOpenAnime,
                onQuickAdd = onQuickAdd,
                onRefresh = onRefresh,
                onFocusAnime = onFocusAnime,
            )
        }

        item(key = "rec_entry") {
            RecommendationSpotlight(
                onClick = onOpenRecommendations,
                modifier = Modifier.padding(top = 10.dp, start = 20.dp, end = 20.dp, bottom = 26.dp),
            )
        }

        var forYouPlaced = false
        appearance.homeSections.filter { it.visible }.forEach { section ->
            when (section.type) {
                HomeSectionType.FEATURED -> Unit

                HomeSectionType.CONTINUE_WATCHING -> {
                    if (state.continueWatching.isNotEmpty()) {
                        item(key = "continue") {
                            Column(modifier = Modifier.padding(bottom = 28.dp)) {
                                SectionHeading(
                                    title = "Continue watching",
                                    subtitle = "Your next episode is always one tap away.",
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    items(state.continueWatching, key = { "cw_${it.anime.id}" }) { item ->
                                        ContinueCard(
                                            item = item,
                                            onOpen = { onOpenAnime(item.anime.id) },
                                            onIncrement = { onIncrementEpisode(item.anime.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (!forYouPlaced && state.forYou.isNotEmpty()) {
                        item(key = "for_you") {
                            ForYouRail(
                                items = state.forYou,
                                genres = state.affinityGenres,
                                onOpenAnime = onOpenAnime,
                            )
                        }
                        forYouPlaced = true
                    }
                }

                HomeSectionType.TRENDING -> {
                    if (state.trending.isNotEmpty()) {
                        item(key = "trending") {
                            PosterRail(
                                title = "Trending now",
                                subtitle = "What everyone is watching this week.",
                                actionLabel = "See all",
                                onAction = { onOpenBrowse(BrowseCategory.TRENDING) },
                                items = state.trending,
                                keyPrefix = "tr",
                                posterWidth = dims.posterWidth,
                                rankItems = true,
                                trackedStatus = state.trackedStatus,
                                onOpenAnime = onOpenAnime,
                            )
                        }
                    }
                }

                HomeSectionType.SEASONAL -> {
                    if (state.seasonal.isNotEmpty()) {
                        item(key = "seasonal") {
                            Column(modifier = Modifier.padding(bottom = 28.dp)) {
                                SectionHeading(
                                    title = "This season",
                                    subtitle = "The strongest airing titles, hand-ranked for the season.",
                                    actionLabel = "See all",
                                    onAction = { onOpenBrowse(BrowseCategory.SEASONAL) },
                                )
                                Column(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    state.seasonal.take(4).forEachIndexed { index, anime ->
                                        SeasonalRow(
                                            anime = anime,
                                            index = index,
                                            trackingStatus = state.trackedStatus[anime.id],
                                            onClick = { onOpenAnime(anime.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HomeSectionType.POPULAR -> {
                    if (state.popular.isNotEmpty()) {
                        item(key = "popular") {
                            PosterRail(
                                title = "All-time popular",
                                subtitle = "Enduring favourites worth your next watch.",
                                actionLabel = "See all",
                                onAction = { onOpenBrowse(BrowseCategory.POPULAR) },
                                items = state.popular,
                                keyPrefix = "pop",
                                posterWidth = dims.posterWidth,
                                trackedStatus = state.trackedStatus,
                                onOpenAnime = onOpenAnime,
                            )
                        }
                    }
                }

                HomeSectionType.RECENTLY_UPDATED -> {
                    if (state.recentlyUpdated.isNotEmpty()) {
                        item(key = "recent") {
                            Column(modifier = Modifier.padding(bottom = 28.dp)) {
                                SectionHeading(
                                    title = "Back in your library",
                                    subtitle = "Fresh activity across the titles you track.",
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    items(state.recentlyUpdated, key = { "re_${it.anime.id}" }) { item ->
                                        RecentLibraryCard(
                                            item = item,
                                            onClick = { onOpenAnime(item.anime.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!forYouPlaced && state.forYou.isNotEmpty()) {
            item(key = "for_you") {
                ForYouRail(
                    items = state.forYou,
                    genres = state.affinityGenres,
                    onOpenAnime = onOpenAnime,
                )
            }
        }

        item(key = "footer") {
            DiscoverFooter()
        }
    }
}

/**
 * The Discover top chrome shared by the hero overlay and the error/empty shells. Over artwork it
 * switches the wordmark to the fixed overlay palette and shows a quiet spinner in place of the
 * refresh button while a reload is in flight, so a refresh never looks like a dead tap.
 */
@Composable
private fun DiscoverTopBar(
    provider: Provider,
    onRefresh: (() -> Unit)?,
    modifier: Modifier = Modifier,
    applyStatusBarPadding: Boolean = true,
    onArtwork: Boolean = false,
    isRefreshing: Boolean = false,
) {
    val surfaces = LocalAniSurfaces.current
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onArtwork) {
            AniBasicWordmark(
                iconSize = 24.dp,
                textSize = 25.dp,
                baseColor = OverlayOnArt,
                // Light-theme accents darken for paper; lift them back up over ink artwork.
                accentColor = if (surfaces.isDark) primary else lerp(primary, Color.White, 0.35f),
            )
        } else {
            AniBasicWordmark(iconSize = 24.dp, textSize = 25.dp)
        }
        Spacer(Modifier.weight(1f))
        ProviderChip(
            provider = provider,
            dotColor = if (onArtwork) {
                if (surfaces.isDark) primary else lerp(primary, Color.White, 0.35f)
            } else {
                primary
            },
        )
        if (onRefresh != null) {
            Spacer(Modifier.width(8.dp))
            if (isRefreshing) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = "Refreshing discover feed" },
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = if (onArtwork) OverlayOnArt else primary,
                    )
                }
            } else {
                AniIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Refresh discover feed",
                    onClick = onRefresh,
                    size = 40.dp,
                    tint = if (onArtwork) OverlayOnArt else MaterialTheme.colorScheme.onBackground,
                )
            }
        }
    }
}

@Composable
private fun ProviderChip(
    provider: Provider,
    dotColor: Color = MaterialTheme.colorScheme.primary,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.42f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = provider.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = OverlayOnArt,
            maxLines = 1,
        )
    }
}

@Composable
private fun RecommendationSpotlight(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val gradients = LocalAniGradients.current
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interactionSource, 0.985f)
            .clip(AniShapes.pill)
            .background(Brush.horizontalGradient(gradients.featured), AniShapes.pill)
            .border(1.dp, scheme.primary.copy(alpha = 0.22f), AniShapes.pill)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(scheme.primary.copy(alpha = 0.16f))
                .border(1.dp, scheme.primary.copy(alpha = 0.30f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AniBasicEmblem(size = 26.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Recommended for you",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Private picks built from your shelf — every choice explains itself.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(scheme.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private data class HeroMetaPart(val text: String, val isRating: Boolean = false)

private fun heroMetaParts(anime: Anime): List<HeroMetaPart> = buildList {
    anime.averageRating?.let { add(HeroMetaPart(formatRating(it), isRating = true)) }
    if (anime.format.label != "Unknown") add(HeroMetaPart(anime.format.label))
    anime.releaseYear?.let { add(HeroMetaPart(it.toString())) }
    anime.episodeCount?.let { add(HeroMetaPart("$it episodes")) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiscoverHero(
    items: List<Anime>,
    provider: Provider,
    trackedStatus: Map<Long, TrackingStatus>,
    isRefreshing: Boolean,
    onOpenAnime: (Long) -> Unit,
    onQuickAdd: (Anime) -> Unit,
    onRefresh: () -> Unit,
    onFocusAnime: (Anime) -> Unit = {},
) {
    if (items.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { items.size })
    val reduced = rememberReducedMotion()
    val bg = MaterialTheme.colorScheme.background
    val surfaces = LocalAniSurfaces.current
    val dims = LocalAppDimensions.current
    val heroHeight = (dims.heroHeight + 172.dp).coerceAtMost(480.dp)
    // The hero always resolves to ink so the fixed light overlay tokens stay legible in every
    // theme: dark themes already sit on an ink page, light themes get an ink panel on paper.
    val scrimBase = if (surfaces.isDark) bg else OverlayScrim
    // Light-theme accents are darkened for paper; lift them so they read on the ink hero.
    val heroAccent = if (surfaces.isDark) {
        MaterialTheme.colorScheme.primary
    } else {
        lerp(MaterialTheme.colorScheme.primary, Color.White, 0.35f)
    }

    // Backdrop focus follows the settled page, matching the comments above and avoiding a new
    // blurred decode every time a drag crosses the halfway mark.
    val settledIndex = pagerState.settledPage.coerceIn(0, items.lastIndex)
    LaunchedEffect(settledIndex, items.size) {
        items.getOrNull(settledIndex)?.let(onFocusAnime)
    }

    // Auto-advance restarts its dwell whenever a page settles, so a manual swipe is never cut
    // short by a pending timer, and skipped while the user is still dragging.
    LaunchedEffect(items.size, reduced) {
        if (items.size <= 1 || reduced) return@LaunchedEffect
        snapshotFlow { pagerState.settledPage }.collectLatest { settled ->
            delay(7_500)
            if (!pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage((settled + 1) % items.size)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heroHeight),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val anime = items[page]
            Box(modifier = Modifier.fillMaxSize()) {
                BetterPosterImage(
                    anime = anime,
                    contentDescription = anime.preferredTitle,
                    modifier = Modifier.fillMaxSize(),
                    sizePx = 1080 to 1620,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.50f),
                                0.20f to Color.Transparent,
                                0.44f to scrimBase.copy(alpha = 0.34f),
                                0.68f to scrimBase.copy(alpha = 0.92f),
                                1.0f to scrimBase,
                            ),
                        ),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to scrimBase.copy(alpha = 0.48f),
                                0.58f to Color.Transparent,
                                1.0f to scrimBase.copy(alpha = 0.18f),
                            ),
                        ),
                )
            }
        }

        DiscoverTopBar(
            provider = provider,
            onRefresh = onRefresh,
            isRefreshing = isRefreshing,
            onArtwork = true,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        val page = pagerState.currentPage.coerceIn(0, items.lastIndex)
        val anime = items[page]
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(AniShapes.pill)
                        .background(heroAccent.copy(alpha = 0.18f))
                        .border(1.dp, heroAccent.copy(alpha = 0.36f), AniShapes.pill)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "TRENDING  ·  #${(page + 1).toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.labelSmall,
                        color = heroAccent,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = "${items.size} featured",
                    style = MaterialTheme.typography.labelSmall,
                    color = OverlayOnArt.copy(alpha = 0.72f),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = anime.preferredTitle,
                style = MaterialTheme.typography.displayMedium,
                color = OverlayOnArtStrong,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            val meta = heroMetaParts(anime)
            if (meta.isNotEmpty()) {
                Spacer(Modifier.height(9.dp))
                // Wraps to a second line at large font scales instead of clipping the chips.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    meta.forEach { part ->
                        AniMetaChip(
                            label = part.text,
                            accent = if (part.isRating) RatingGold else heroAccent,
                            icon = if (part.isRating) Icons.Rounded.Star else null,
                        )
                    }
                }
            }
            anime.synopsis.asSynopsis()?.let { synopsis ->
                Spacer(Modifier.height(9.dp))
                Text(
                    text = synopsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OverlayOnArtMuted.copy(alpha = 0.82f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AniPrimaryButton(
                    text = "View details",
                    onClick = { onOpenAnime(anime.id) },
                    icon = Icons.Rounded.PlayArrow,
                    modifier = Modifier.weight(1f),
                )
                val tracked = trackedStatus[anime.id]
                if (tracked == null) {
                    AniTonalButton(
                        text = "Planning",
                        onClick = { onQuickAdd(anime) },
                        icon = Icons.Rounded.Add,
                    )
                } else {
                    HeroTrackedPill(status = tracked)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = "Featured title ${page + 1} of ${items.size}"
                },
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(items.size) { index ->
                    val selected = index == page
                    Box(
                        modifier = Modifier
                            .height(3.dp)
                            .width(if (selected) 28.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) heroAccent else OverlayOnArt.copy(alpha = 0.35f),
                            ),
                    )
                }
            }
        }
    }
}

/**
 * Confirmation state for the hero's quick-add slot. Once a title is tracked the "Planning" button
 * is replaced by a non-interactive pill in the title's status colour, so the tap always has a
 * visible result and can never add the same title twice.
 */
@Composable
private fun HeroTrackedPill(
    status: TrackingStatus,
    modifier: Modifier = Modifier,
) {
    val color = adaptiveStatusColor(status)
    val surfaces = LocalAniSurfaces.current
    Row(
        modifier = modifier
            .heightIn(min = 50.dp)
            .aniSurface(shape = AniShapes.pill, floating = true, shadow = false)
            .border(1.dp, color.copy(alpha = 0.60f), AniShapes.pill)
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "Already in your library as ${status.label}"
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PosterRail(
    title: String,
    subtitle: String?,
    actionLabel: String,
    onAction: () -> Unit,
    items: List<Anime>,
    keyPrefix: String,
    posterWidth: androidx.compose.ui.unit.Dp,
    trackedStatus: Map<Long, TrackingStatus>,
    onOpenAnime: (Long) -> Unit,
    rankItems: Boolean = false,
) {
    Column(modifier = Modifier.padding(bottom = 28.dp)) {
        SectionHeading(
            title = title,
            subtitle = subtitle,
            actionLabel = actionLabel,
            onAction = onAction,
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            itemsIndexed(items, key = { idx, anime -> "${keyPrefix}_${anime.id}_$idx" }) { index, anime ->
                AniPoster(
                    anime = anime,
                    onClick = { onOpenAnime(anime.id) },
                    width = posterWidth,
                    rank = if (rankItems) index + 1 else null,
                    trackingStatus = trackedStatus[anime.id],
                )
            }
        }
    }
}

@Composable
private fun ContinueCard(
    item: LibraryItem,
    onOpen: () -> Unit,
    onIncrement: () -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    val entry = item.entry
    val total = entry.totalEpisodes ?: item.anime.episodeCount
    val fraction = entry.progressFraction
        ?: if (total != null && total > 0) entry.currentEpisode.toFloat() / total else 0f
    Column(
        modifier = Modifier
            .width(262.dp)
            .aniSurface(shape = shape, elevated = true)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            BetterPosterImage(
                anime = item.anime,
                contentDescription = item.anime.preferredTitle,
                modifier = Modifier.fillMaxSize(),
                sizePx = 640 to 360,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(9.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.58f))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "EP ${entry.currentEpisode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(7.dp),
            ) {
                AniIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Log next episode of ${item.anime.preferredTitle}",
                    onClick = onIncrement,
                    filled = true,
                    size = 38.dp,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = item.anime.preferredTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AniProgressBar(
                progress = fraction,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (total != null && total > 0) {
                    "${entry.currentEpisode} / $total"
                } else {
                    "${entry.currentEpisode} ep"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun RecentLibraryCard(
    item: LibraryItem,
    onClick: () -> Unit,
) {
    // One press target per card: the shared poster card already draws the title and meta block, so
    // it replaces the old outer clickable wrapper instead of nesting a second button inside it.
    AniPoster(
        anime = item.anime,
        onClick = onClick,
        width = 122.dp,
        aspectRatio = 0.72f,
        trackingStatus = item.entry.status,
    )
}

@Composable
private fun ForYouRail(
    items: List<Anime>,
    genres: List<String>,
    onOpenAnime: (Long) -> Unit,
) {
    val dims = LocalAppDimensions.current
    Column(modifier = Modifier.padding(bottom = 28.dp)) {
        SectionHeading(
            title = "For you",
            subtitle = if (genres.isNotEmpty()) {
                "More of ${genres.joinToString(" · ")} — outside your library"
            } else {
                null
            },
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            itemsIndexed(items, key = { idx, anime -> "fy_${anime.id}_$idx" }) { _, anime ->
                Column(modifier = Modifier.width(dims.posterWidth)) {
                    AniPoster(
                        anime = anime,
                        onClick = { onOpenAnime(anime.id) },
                        showTitle = true,
                    )
                    if (anime.genres.isNotEmpty()) {
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = anime.genres.take(2).joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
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
private fun SeasonalRow(
    anime: Anime,
    index: Int,
    trackingStatus: TrackingStatus?,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource, 0.99f)
            .aniSurface(shape = MaterialTheme.shapes.medium, elevated = true)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier
                    .width(88.dp)
                    .height(126.dp)
                    .clip(RoundedCornerShape(AniRadius.compact))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                BetterPosterImage(
                    anime = anime,
                    contentDescription = anime.preferredTitle,
                    modifier = Modifier.fillMaxSize(),
                    sizePx = 300 to 420,
                )
                if (trackingStatus != null) {
                    StatusBadge(
                        status = trackingStatus,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                    )
                }
                anime.averageRating?.let { rating ->
                    RatingBadge(
                        rating = rating,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                // The section heading already names the season; each row only carries its rank.
                Text(
                    text = (index + 1).toString().padStart(2, '0'),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = AniDisplay,
                        fontSize = 28.sp,
                        lineHeight = 30.sp,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = anime.preferredTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = anime.metaLine()
                if (meta.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                anime.synopsis.asSynopsis()?.let { synopsis ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = synopsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (anime.genres.isNotEmpty()) {
                    Spacer(Modifier.height(7.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        anime.genres.take(2).forEach { genre ->
                            AniMetaChip(label = genre)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoverFooter() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 8.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AniBasicEmblem(size = 26.dp)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "AniBasic",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Catalog data from AniList, MyAnimeList & Kitsu  ·  Posters via BetterPoster",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
    }
}
