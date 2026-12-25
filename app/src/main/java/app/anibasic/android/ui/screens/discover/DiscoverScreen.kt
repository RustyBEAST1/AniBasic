package app.anibasic.android.ui.screens.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.artwork.ArtworkPolicy
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.HomeSectionType
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.phase3.ProfileStatsCalculator
import app.anibasic.android.ui.components.AniBasicEmblem
import app.anibasic.android.ui.components.AniBasicWordmark
import app.anibasic.android.ui.components.AniGlassSurface
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniListPosterImage
import app.anibasic.android.ui.components.AniPoster
import app.anibasic.android.ui.components.AniPrimaryButton
import app.anibasic.android.ui.components.AniProgressBar
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.DiscoverSkeleton
import app.anibasic.android.ui.components.EmptyState
import app.anibasic.android.ui.components.ErrorState
import app.anibasic.android.ui.components.LogEpisodeButton
import app.anibasic.android.ui.components.RatingBadge
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.SectionHeading
import app.anibasic.android.ui.components.StatusBadge
import app.anibasic.android.ui.components.StatusPill
import app.anibasic.android.ui.components.asSynopsis
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.components.metaLine
import app.anibasic.android.ui.components.rememberAniListPosterUrl
import app.anibasic.android.ui.screens.browse.BrowseCategory
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.AniGlassVariant
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.LocalAniInsets
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.LocalAniWorld
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.LocalAppSpacing
import app.anibasic.android.ui.theme.LocalAppearanceSettings
import app.anibasic.android.ui.theme.OverlayOnArt
import app.anibasic.android.ui.theme.OverlayOnArtMuted
import app.anibasic.android.ui.theme.OverlayOnArtStrong
import app.anibasic.android.ui.theme.OverlayScrim
import app.anibasic.android.ui.theme.RatingGold
import app.anibasic.android.ui.theme.StatusWatching
import app.anibasic.android.ui.theme.StatusWatchingLight
import app.anibasic.android.ui.theme.aniContentSurface
import app.anibasic.android.ui.theme.pressScale
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Discover - the artwork-first cover of AniBasic, laid out as a calm Gilded Night feed:
 * compact header, wide featured spotlight, personal week and airing summary, Up next, then
 * home-section shelves driven by the viewer's Home Section settings. "For You" is always
 * computed from real library genres.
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

    // The spotlight cover drives the blurred cinematic backdrop under the content.
    val cover = state.featuredItems.firstOrNull()
    val backdropArt = rememberAniListPosterUrl(cover)

    AniScreenScaffold(glowColor = glow, artworkUrl = backdropArt) {
        when {
            state.isLoading && !state.hasContent -> {
                DiscoverSkeleton(modifier = Modifier.fillMaxSize())
            }

            state.errorMessage != null && !state.hasContent -> {
                DiscoverMessageState(
                    provider = state.provider,
                    onRefresh = { viewModel.refresh() },
                ) {
                    ErrorState(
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
                    EmptyState(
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
                    onIncrementEpisode = { viewModel.incrementEpisode(it) },
                )
            }
        }
    }
}

/**
 * Shared shell for the Discover error and empty states: the same compact header as the loaded feed
 * above a card that stays optically centred in the space left over by the floating bottom dock and
 * scrolls when large font scales make it taller than the viewport.
 */
@Composable
private fun DiscoverMessageState(
    provider: Provider,
    onRefresh: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        DiscoverTopBar(
            provider = provider,
            subtitle = null,
            onRefresh = onRefresh,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(bottom = LocalAniInsets.current.contentBottom)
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
    onIncrementEpisode: (Long) -> Unit,
) {
    val appearance = LocalAppearanceSettings.current
    val dims = LocalAppDimensions.current
    val spacing = LocalAppSpacing.current
    val horizontal = spacing.screenHorizontal
    val sectionGap = spacing.sectionGap
    val cover = state.featuredItems.firstOrNull()
    val coverEntry = cover?.let { pick ->
        state.recentlyUpdated.firstOrNull { it.anime.id == pick.id }
    }
    val upNext = state.continueWatching.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = LocalAniInsets.current.contentBottom),
    ) {
        item(key = "topbar") {
            DiscoverTopBar(
                provider = state.provider,
                subtitle = discoverSubtitle(state),
                onRefresh = onRefresh,
                isRefreshing = state.isLoading,
            )
        }

        if (cover != null) {
            item(key = "featured") {
                FeaturedSpotlight(
                    anime = cover,
                    entry = coverEntry,
                    onClick = { onOpenAnime(cover.id) },
                    modifier = Modifier
                        .padding(horizontal = horizontal)
                        .padding(top = 8.dp, bottom = sectionGap),
                )
            }
        }

        val quickLogItem = state.continueWatching.firstOrNull()
        item(key = "weekly_pulse") {
            WeeklyPulseCard(
                pulse = state.weeklyPulse,
                onLogEpisode = quickLogItem?.let { item -> { onIncrementEpisode(item.anime.id) } },
                logTitle = quickLogItem?.anime?.preferredTitle,
                modifier = Modifier
                    .padding(horizontal = horizontal)
                    .padding(bottom = spacing.cardGap),
            )
        }

        item(key = "airing_strip") {
            AiringStrip(
                items = state.airingItems,
                count = state.airingCount,
                isSchedule = state.airingIsSchedule,
                onOpenAnime = onOpenAnime,
                modifier = Modifier
                    .padding(horizontal = horizontal)
                    .padding(bottom = if (upNext != null) spacing.cardGap else sectionGap),
            )
        }

        if (upNext != null) {
            item(key = "up_next") {
                UpNextCard(
                    item = upNext,
                    onClick = { onOpenAnime(upNext.anime.id) },
                    onLogEpisode = { onIncrementEpisode(upNext.anime.id) },
                    modifier = Modifier
                        .padding(horizontal = horizontal)
                        .padding(bottom = sectionGap),
                )
            }
        }

        item(key = "rec_entry") {
            RecommendationSpotlight(
                onClick = onOpenRecommendations,
                modifier = Modifier
                    .padding(horizontal = horizontal)
                    .padding(bottom = sectionGap),
            )
        }

        var forYouPlaced = false
        appearance.homeSections.filter { it.visible }.forEach { section ->
            when (section.type) {
                HomeSectionType.FEATURED -> Unit

                HomeSectionType.CONTINUE_WATCHING -> {
                    if (state.continueWatching.isNotEmpty()) {
                        item(key = "continue") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = sectionGap),
                            ) {
                                SectionHeading(
                                    title = "In progress",
                                    subtitle = "Your next episode is always one tap away.",
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = horizontal),
                                    horizontalArrangement = Arrangement.spacedBy(spacing.cardGap),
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
                            ForYouShelf(
                                state = state,
                                dims = dims,
                                onOpenAnime = onOpenAnime,
                                modifier = Modifier.padding(bottom = sectionGap),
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
                                subtitle = "What's climbing in the catalog this week.",
                                actionLabel = "See all",
                                onAction = { onOpenBrowse(BrowseCategory.TRENDING) },
                                items = state.trending,
                                keyPrefix = "tr",
                                posterWidth = dims.posterWidth,
                                trackedStatus = state.trackedStatus,
                                onOpenAnime = onOpenAnime,
                                rankItems = true,
                                modifier = Modifier.padding(bottom = sectionGap),
                            )
                        }
                    }
                }

                HomeSectionType.SEASONAL -> {
                    if (state.seasonal.isNotEmpty()) {
                        item(key = "seasonal") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = sectionGap),
                            ) {
                                SectionHeading(
                                    title = "This season",
                                    subtitle = "Airing now, picked from this season's catalog.",
                                    actionLabel = "See all",
                                    onAction = { onOpenBrowse(BrowseCategory.SEASONAL) },
                                )
                                Column(
                                    modifier = Modifier.padding(horizontal = horizontal),
                                    verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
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
                                subtitle = "Enduring favourites from across the catalog.",
                                actionLabel = "See all",
                                onAction = { onOpenBrowse(BrowseCategory.POPULAR) },
                                items = state.popular,
                                keyPrefix = "pop",
                                posterWidth = dims.posterWidth,
                                trackedStatus = state.trackedStatus,
                                onOpenAnime = onOpenAnime,
                                modifier = Modifier.padding(bottom = sectionGap),
                            )
                        }
                    }
                }

                HomeSectionType.RECENTLY_UPDATED -> {
                    if (state.recentlyUpdated.isNotEmpty()) {
                        item(key = "recent") {
                            PosterRail(
                                title = "Back in your library",
                                subtitle = "Fresh activity across the titles you track.",
                                items = state.recentlyUpdated.map { it.anime },
                                keyPrefix = "re",
                                posterWidth = dims.posterWidth,
                                trackedStatus = state.trackedStatus,
                                onOpenAnime = onOpenAnime,
                                modifier = Modifier.padding(bottom = sectionGap),
                            )
                        }
                    }
                }
            }
        }

        if (!forYouPlaced && state.forYou.isNotEmpty()) {
            item(key = "for_you") {
                ForYouShelf(
                    state = state,
                    dims = dims,
                    onOpenAnime = onOpenAnime,
                    modifier = Modifier.padding(bottom = sectionGap),
                )
            }
        }

        if (state.trackedTitles > 0 || state.episodesLogged > 0) {
            item(key = "summary") {
                PersonalSummary(
                    trackedTitles = state.trackedTitles,
                    episodesLogged = state.episodesLogged,
                    watchTimeMinutes = state.watchTimeMinutes,
                    currentlyWatching = state.currentlyWatching,
                    modifier = Modifier
                        .padding(horizontal = horizontal)
                        .padding(bottom = sectionGap),
                )
            }
        }

        item(key = "footer") {
            DiscoverFooter()
        }
    }
}

/** Honest one-line subtitle under the Discover title, built only from real feed, pulse and airing data. */
private fun discoverSubtitle(state: DiscoverUiState): String = buildDiscoverSubtitle(
    dayName = LocalDate.now().dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()),
    airingCount = state.airingCount,
    airingHasItems = state.airingItems.isNotEmpty(),
    airingIsSchedule = state.airingIsSchedule,
    weeklyEpisodes = state.weeklyPulse.episodes,
)

/**
 * Compact Discover header shared by the loaded feed and the error/empty shells. The AniBasic
 * wordmark and active catalog provider sit above the page title; only the refresh action uses
 * the selective floating-control glass, and it swaps to a quiet spinner while a reload is running.
 */
@Composable
private fun DiscoverTopBar(
    provider: Provider,
    subtitle: String?,
    onRefresh: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isRefreshing: Boolean = false,
) {
    val spacing = LocalAppSpacing.current
    val horizontal = spacing.screenHorizontal
    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = horizontal, end = horizontal, top = 8.dp, bottom = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AniBasicWordmark(
                modifier = Modifier.weight(1f),
                iconSize = 20.dp,
                textSize = 16.dp,
            )
            ProviderChip(provider = provider)
            if (onRefresh != null) {
                Spacer(Modifier.width(6.dp))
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
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                } else {
                    RefreshControl(onRefresh = onRefresh)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Discover",
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Small floating glass control: the only glass surface in the Discover content area. */
@Composable
private fun RefreshControl(onRefresh: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    AniGlassSurface(
        variant = AniGlassVariant.FLOATING_CONTROL,
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .pressScale(interactionSource, 0.94f)
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onRefresh,
                )
                .clearAndSetSemantics { contentDescription = "Refresh discover feed" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(20.dp),
            )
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
            .aniContentSurface(shape = AniShapes.pill, raised = false)
            .clearAndSetSemantics { contentDescription = "Catalog provider: ${provider.displayName}" }
            .padding(horizontal = 10.dp, vertical = 6.dp),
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
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Editorial cover: featured spotlight, weekly pulse, airing strip, Up next, recommendations entry
// ---------------------------------------------------------------------------------------------

/**
 * Wide cinematic featured card. Uses a real banner when the catalog supplies a valid AniList CDN
 * image and otherwise crops the title's real poster; the gradient scrim sits only under the text.
 */
@Composable
private fun FeaturedSpotlight(
    anime: Anime,
    entry: LibraryItem?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = AniShapes.featured
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val bannerUrl = remember(anime.bannerImage) {
        anime.bannerImage?.takeIf(ArtworkPolicy::isValidImageUrl)
    }
    val meta = remember(anime.format, anime.releaseYear, anime.averageRating, anime.episodeCount) {
        buildList {
            if (anime.format.label != "Unknown") add(anime.format.label)
            anime.releaseYear?.let { add(it.toString()) }
            anime.averageRating?.let { add("${formatRating(it)} \u2605") }
        }.joinToString(" \u00B7 ")
    }
    val tracked = entry?.entry

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 248.dp)
            .pressScale(interactionSource, 0.99f)
            .clip(shape)
            .background(scheme.surfaceVariant, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        if (bannerUrl != null) {
            RemoteArtwork(
                url = bannerUrl,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                sizePx = 1200 to 675,
            )
        } else {
            AniListPosterImage(
                anime = anime,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                sizePx = 1080 to 720,
            )
        }
        // Scrim: clear over the top artwork, deep under the title and metadata.
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.28f to Color.Transparent,
                        0.46f to OverlayScrim.copy(alpha = 0.82f),
                        0.74f to OverlayScrim.copy(alpha = 0.92f),
                        1.0f to OverlayScrim.copy(alpha = 0.96f),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(AniShapes.pill)
                        .background(OverlayScrim.copy(alpha = 0.84f))
                        .border(1.dp, OverlayOnArt.copy(alpha = 0.24f), AniShapes.pill)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "Featured",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                        ),
                        color = OverlayOnArt,
                        maxLines = 1,
                    )
                }
                val trackedStatus = tracked?.status
                if (trackedStatus != null) {
                    StatusBadge(status = trackedStatus)
                }
            }
            Text(
                text = anime.preferredTitle,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = OverlayOnArtStrong,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = OverlayOnArtMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (tracked != null) {
                val total = tracked.totalEpisodes ?: anime.episodeCount
                val fraction = tracked.progressFraction
                    ?: if (total != null && total > 0) tracked.currentEpisode.toFloat() / total else 0f
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AniProgressBar(
                        progress = fraction,
                        modifier = Modifier.weight(1f),
                        color = RatingGold,
                        trackColor = OverlayOnArt.copy(alpha = 0.24f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (total != null && total > 0) {
                            "Ep ${tracked.currentEpisode}/$total"
                        } else {
                            "Ep ${tracked.currentEpisode}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = OverlayOnArt,
                        maxLines = 1,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "View details",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = RatingGold,
                    maxLines = 1,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = RatingGold,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(1.dp, OverlayOnArt.copy(alpha = 0.14f), shape),
        )
    }
}

@Composable
private fun WeeklyPulseCard(
    pulse: WeeklyPulse,
    modifier: Modifier = Modifier,
    onLogEpisode: (() -> Unit)? = null,
    logTitle: String? = null,
) {
    val shape = MaterialTheme.shapes.medium
    val scheme = MaterialTheme.colorScheme
    val surfaces = LocalAniSurfaces.current
    val world = LocalAniWorld.current
    val streakGreen = if (surfaces.isDark) StatusWatching else StatusWatchingLight

    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = shape, raised = true)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "This week",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = scheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = pulse.episodes.toString(),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = AniDisplay,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = scheme.onSurface,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (pulse.episodes == 1) "episode logged" else "episodes logged",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 5.dp),
                    )
                }
            }
            if (pulse.streakDays > 0) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(AniRadius.compact))
                        .background(streakGreen.copy(alpha = if (surfaces.isDark) 0.16f else 0.14f))
                        .border(1.dp, streakGreen.copy(alpha = 0.40f), RoundedCornerShape(AniRadius.compact))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .semantics(mergeDescendants = true) {
                            contentDescription = "${pulse.streakDays}-day logging streak"
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = streakGreen,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${pulse.streakDays}-day streak",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = streakGreen,
                        maxLines = 1,
                    )
                }
            }
        }

        if (pulse.days.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            val maxCount = (pulse.days.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                pulse.days.forEach { day ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .semantics(mergeDescendants = true) {
                                contentDescription = buildString {
                                    append(day.label)
                                    append(": ")
                                    append(day.count)
                                    append(if (day.count == 1) " episode" else " episodes")
                                    if (day.isToday) append(", today")
                                    if (day.isBest) append(", best day")
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            val barModifier = if (day.count == 0) {
                                Modifier
                                    .fillMaxWidth(0.58f)
                                    .height(4.dp)
                            } else {
                                Modifier
                                    .fillMaxWidth(0.58f)
                                    .height((36f * (day.count.toFloat() / maxCount).coerceIn(0.26f, 1f)).dp)
                            }
                            val barBrush = when {
                                day.isBest -> Brush.verticalGradient(listOf(world.accentSecondary, scheme.primary))
                                day.isToday && day.count > 0 -> Brush.verticalGradient(listOf(scheme.primary, scheme.primary))
                                else -> Brush.verticalGradient(
                                    listOf(
                                        scheme.primary.copy(alpha = 0.55f),
                                        scheme.primary.copy(alpha = 0.55f),
                                    ),
                                )
                            }
                            Box(
                                modifier = barModifier
                                    .clip(CircleShape)
                                    .background(
                                        if (day.count == 0) {
                                            Brush.verticalGradient(
                                                listOf(
                                                    scheme.onSurface.copy(alpha = 0.10f),
                                                    scheme.onSurface.copy(alpha = 0.10f),
                                                ),
                                            )
                                        } else {
                                            barBrush
                                        },
                                    ),
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = day.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (day.isToday || day.isBest) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = when {
                                day.isToday || day.isBest -> scheme.primary
                                else -> scheme.onSurfaceVariant
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (pulse.bestDayCount > 0 && pulse.bestDayLabel.isNotEmpty()) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Best day",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(5.dp))
                    Box(
                        modifier = Modifier
                            .size(3.dp)
                            .clip(CircleShape)
                            .background(scheme.primary.copy(alpha = 0.7f)),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "${pulse.bestDayLabel} \u00B7 ${pulse.bestDayCount} ${if (pulse.bestDayCount == 1) "ep" else "eps"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = scheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Text(
                    text = "Log an episode and your weekly pulse starts here.",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
            if (onLogEpisode != null) {
                Spacer(Modifier.width(8.dp))
                LogEpisodeButton(
                    onClick = onLogEpisode,
                    label = "Log +1",
                    modifier = Modifier.semantics {
                        contentDescription = logTitle?.let { "Log next episode of $it" }
                            ?: "Log next episode"
                    },
                )
            }
        }
    }
}

@Composable
private fun AiringStrip(
    items: List<AiringStripItem>,
    count: Int,
    isSchedule: Boolean,
    onOpenAnime: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.medium
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = shape, raised = false)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = if (isSchedule) "Airing this week" else "This season",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = buildAiringSummary(count = count, isSchedule = isSchedule),
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (items.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            items.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 2.dp),
                        thickness = 1.dp,
                        color = scheme.outlineVariant.copy(alpha = 0.6f),
                    )
                }
                AiringRow(
                    item = item,
                    onClick = { onOpenAnime(item.animeId) },
                )
            }
        } else {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Track an airing show or refresh your calendar to see scheduled episodes here.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AiringRow(
    item: AiringStripItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .pressScale(interactionSource, 0.985f)
            .clip(MaterialTheme.shapes.small)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(vertical = 6.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(scheme.primary.copy(alpha = 0.14f))
                .border(1.dp, scheme.primary.copy(alpha = 0.32f), CircleShape)
                .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = item.initial,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = scheme.primary,
                maxLines = 1,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.episodeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = item.dayLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = scheme.primary,
            maxLines = 1,
        )
    }
}

@Composable
private fun UpNextCard(
    item: LibraryItem,
    onClick: () -> Unit,
    onLogEpisode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.medium
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val entry = item.entry
    val total = entry.totalEpisodes ?: item.anime.episodeCount
    val fraction = entry.progressFraction
        ?: if (total != null && total > 0) entry.currentEpisode.toFloat() / total else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interactionSource, 0.99f)
            .aniContentSurface(shape = shape, raised = true)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Up next",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = scheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
                maxLines = 1,
            )
            StatusPill(status = entry.status)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .height(92.dp)
                    .clip(RoundedCornerShape(AniRadius.compact))
                    .background(scheme.surfaceVariant),
            ) {
                AniListPosterImage(
                    anime = item.anime,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    sizePx = 260 to 380,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.anime.preferredTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append("Ep ${entry.currentEpisode}")
                        if (total != null && total > 0) append(" of $total")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(10.dp))
                AniProgressBar(
                    progress = fraction,
                    modifier = Modifier.fillMaxWidth(),
                    color = scheme.primary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (total != null && total > 0) {
                        "${(fraction * 100f).toInt().coerceIn(0, 100)}% logged"
                    } else {
                        "${entry.currentEpisode} eps logged"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        AniPrimaryButton(
            text = "Log episode",
            onClick = onLogEpisode,
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Rounded.Add,
        )
    }
}

@Composable
private fun RecommendationSpotlight(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scheme = MaterialTheme.colorScheme
    val shape = AniShapes.featured
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interactionSource, 0.985f)
            .aniContentSurface(shape = shape, raised = false)
            .clip(shape)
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
                .size(44.dp)
                .clip(CircleShape)
                .background(scheme.primary.copy(alpha = 0.12f))
                .border(1.dp, scheme.primary.copy(alpha = 0.28f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AniBasicEmblem(size = 26.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Recommended for you",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Private picks built from your shelf \u2014 every choice explains itself.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(scheme.primary.copy(alpha = 0.10f)),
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

// ---------------------------------------------------------------------------------------------
// Home-section shelves: poster rails, in-progress rail, seasonal rows, For You, personal summary
// ---------------------------------------------------------------------------------------------

@Composable
private fun PosterRail(
    title: String,
    subtitle: String?,
    items: List<Anime>,
    keyPrefix: String,
    posterWidth: Dp,
    trackedStatus: Map<Long, TrackingStatus>,
    onOpenAnime: (Long) -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    rankItems: Boolean = false,
) {
    val spacing = LocalAppSpacing.current
    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeading(
            title = title,
            subtitle = subtitle,
            actionLabel = actionLabel,
            onAction = onAction,
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
            horizontalArrangement = Arrangement.spacedBy(spacing.cardGap),
        ) {
            itemsIndexed(items, key = { _, anime -> "${keyPrefix}_${anime.id}" }) { index, anime ->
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
private fun ForYouShelf(
    state: DiscoverUiState,
    dims: app.anibasic.android.ui.theme.AppDimensions,
    onOpenAnime: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    PosterRail(
        title = "For you",
        subtitle = buildForYouSubtitle(state.affinityGenres),
        items = state.forYou,
        keyPrefix = "fy",
        posterWidth = dims.posterWidth,
        trackedStatus = state.trackedStatus,
        onOpenAnime = onOpenAnime,
        modifier = modifier,
    )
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
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .width(262.dp)
            .pressScale(interactionSource, 0.985f)
            .aniContentSurface(shape = shape, raised = true)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onOpen,
            )
            .padding(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(AniShapes.control)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            AniListPosterImage(
                anime = item.anime,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                sizePx = 640 to 360,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, OverlayScrim.copy(alpha = 0.78f)),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(9.dp)
                    .clip(AniShapes.pill)
                    .background(OverlayScrim.copy(alpha = 0.70f))
                    .border(1.dp, OverlayOnArt.copy(alpha = 0.22f), AniShapes.pill)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "EP ${entry.currentEpisode}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = OverlayOnArt,
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp),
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
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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
private fun SeasonalRow(
    anime: Anime,
    index: Int,
    trackingStatus: TrackingStatus?,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource, 0.99f)
            .aniContentSurface(shape = shape, raised = false)
            .clip(shape)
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
                    .clip(AniShapes.control)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                AniListPosterImage(
                    anime = anime,
                    contentDescription = null,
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
                        fontSize = 26.sp,
                        lineHeight = 28.sp,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = anime.preferredTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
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
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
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
            }
        }
    }
}

/** Compact personal snapshot on Discover: tracked titles, watching, episodes logged and watch time. */
@Composable
private fun PersonalSummary(
    trackedTitles: Int,
    episodesLogged: Int,
    watchTimeMinutes: Int,
    currentlyWatching: Int,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.medium
    val scheme = MaterialTheme.colorScheme
    val dividerColor = scheme.outlineVariant.copy(alpha = 0.6f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = shape, raised = false)
            .padding(16.dp),
    ) {
        Text(
            text = "Your library",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = scheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "A quiet snapshot of what you've watched.",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SummaryStat(
                value = trackedTitles.toString(),
                label = "Titles tracked",
                icon = Icons.Rounded.Bookmarks,
                modifier = Modifier.weight(1f),
            )
            SummaryDivider(color = dividerColor)
            SummaryStat(
                value = currentlyWatching.toString(),
                label = "Watching",
                icon = Icons.Rounded.PlayArrow,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = dividerColor)
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SummaryStat(
                value = episodesLogged.toString(),
                label = "Episodes logged",
                icon = Icons.Rounded.CheckCircle,
                modifier = Modifier.weight(1f),
            )
            SummaryDivider(color = dividerColor)
            SummaryStat(
                value = ProfileStatsCalculator.formatWatchTime(watchTimeMinutes),
                label = "Watch time",
                icon = Icons.Rounded.Timelapse,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SummaryDivider(color: Color) {
    Box(
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .width(1.dp)
            .height(40.dp)
            .background(color),
    )
}

@Composable
private fun SummaryStat(
    value: String,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier.padding(horizontal = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DiscoverFooter() {
    val spacing = LocalAppSpacing.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = 8.dp,
                bottom = 16.dp,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        Spacer(Modifier.height(20.dp))
        AniBasicEmblem(size = 24.dp)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "AniBasic",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Catalog data from AniList, MyAnimeList & Kitsu \u00B7 Posters via AniList",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}