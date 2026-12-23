package app.anibasic.android.ui.screens.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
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
import app.anibasic.android.ui.components.AniPoster
import app.anibasic.android.ui.components.AniPrimaryButton
import app.anibasic.android.ui.components.AniProgressBar
import app.anibasic.android.ui.components.AniTonalButton
import app.anibasic.android.ui.components.BetterPosterImage
import app.anibasic.android.ui.components.DiscoverSkeleton
import app.anibasic.android.ui.components.ErrorStateView
import app.anibasic.android.ui.components.RatingBadge
import app.anibasic.android.ui.components.SectionHeading
import app.anibasic.android.ui.components.StatusBadge
import app.anibasic.android.ui.components.StatusPill
import app.anibasic.android.ui.components.asSynopsis
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.components.metaLine
import app.anibasic.android.ui.screens.browse.BrowseCategory
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.LocalAppearanceSettings
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.OverlayOnArt
import app.anibasic.android.ui.theme.OverlayOnArtMuted
import app.anibasic.android.ui.theme.OverlayOnArtStrong
import app.anibasic.android.ui.theme.aniSurface
import app.anibasic.android.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay

/**
 * Discover — the artwork-first cover of AniBasic.
 * A full-bleed editorial hero sits above rails whose visibility and order are driven by the
 * viewer's Home Section settings. "For You" is always computed from real library genres.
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
    val dims = LocalAppDimensions.current
    val surfaces = LocalAniSurfaces.current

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
            state.isLoading && !state.hasContent -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    DiscoverSkeleton()
                }
            }

            state.errorMessage != null && !state.hasContent -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AniBasicWordmark(iconSize = 24.dp, textSize = 25.dp)
                        Spacer(Modifier.weight(1f))
                        ProviderChip(provider = state.provider)
                    }
                    Spacer(Modifier.height(60.dp))
                    ErrorStateView(
                        message = state.errorMessage.orEmpty(),
                        onRetry = { viewModel.refresh() },
                    )
                }
            }

            !state.hasContent -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AniBasicWordmark(iconSize = 24.dp, textSize = 25.dp)
                        Spacer(Modifier.weight(1f))
                        AniIconButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "Refresh discover feed",
                            onClick = { viewModel.refresh() },
                        )
                    }
                    Spacer(Modifier.height(60.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AniBasicEmblem(size = 46.dp)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Nothing on the marquee yet.",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "The catalog couldn't return trending titles right now. Pull the feed again in a moment.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = dims.bottomBarClearance + 28.dp),
                ) {
                    item(key = "hero") {
                        DiscoverHero(
                            items = state.featuredItems,
                            provider = state.provider,
                            onOpenAnime = onOpenAnime,
                            onQuickAdd = { viewModel.quickAddToPlanning(it) },
                            onFocusAnime = { heroFocus = it },
                        )
                    }

                    item(key = "rec_entry") {
                        SectionHeading(
                            title = "Recommended for you",
                            eyebrow = "Smart picks",
                            subtitle = "Built on this device from your library - every pick explains itself.",
                            actionLabel = "Open",
                            onAction = onOpenRecommendations,
                            modifier = Modifier.padding(top = 18.dp),
                        )
                    }

                    var forYouPlaced = false
                    appearance.homeSections.filter { it.visible }.forEach { section ->
                        when (section.type) {
                            HomeSectionType.FEATURED -> Unit

                            HomeSectionType.CONTINUE_WATCHING -> {
                                if (state.continueWatching.isNotEmpty()) {
                                    item(key = "continue") {
                                        Column {
                                            SectionHeading(
                                                title = "Continue watching",
                                                eyebrow = "Pick up the thread",
                                                actionLabel = "Library",
                                            )
                                            LazyRow(
                                                contentPadding = PaddingValues(horizontal = 20.dp),
                                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            ) {
                                                items(state.continueWatching, key = { "cw_${it.anime.id}" }) { item ->
                                                    ContinueCard(
                                                        item = item,
                                                        onOpen = { onOpenAnime(item.anime.id) },
                                                        onIncrement = { viewModel.incrementEpisode(item.anime.id) },
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(30.dp))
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
                                        Column {
                                            SectionHeading(
                                                title = "Trending now",
                                                eyebrow = "What everyone is watching",
                                                actionLabel = "See all",
                                                onAction = { onOpenBrowse(BrowseCategory.TRENDING) },
                                            )
                                            LazyRow(
                                                contentPadding = PaddingValues(horizontal = 20.dp),
                                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            ) {
                                                itemsIndexed(state.trending, key = { idx, anime -> "tr_${anime.id}_$idx" }) { index, anime ->
                                                    AniPoster(
                                                        anime = anime,
                                                        onClick = { onOpenAnime(anime.id) },
                                                        width = dims.posterWidth,
                                                        rank = index + 1,
                                                        trackingStatus = state.trackedStatus[anime.id],
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(30.dp))
                                        }
                                    }
                                }
                            }

                            HomeSectionType.SEASONAL -> {
                                if (state.seasonal.isNotEmpty()) {
                                    item(key = "seasonal") {
                                        Column {
                                            SectionHeading(
                                                title = "This season",
                                                eyebrow = "Seasonal spotlight",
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
                                            Spacer(Modifier.height(30.dp))
                                        }
                                    }
                                }
                            }

                            HomeSectionType.POPULAR -> {
                                if (state.popular.isNotEmpty()) {
                                    item(key = "popular") {
                                        Column {
                                            SectionHeading(
                                                title = "All-time popular",
                                                eyebrow = "The canon",
                                                actionLabel = "See all",
                                                onAction = { onOpenBrowse(BrowseCategory.POPULAR) },
                                            )
                                            LazyRow(
                                                contentPadding = PaddingValues(horizontal = 20.dp),
                                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            ) {
                                                itemsIndexed(state.popular, key = { idx, anime -> "pop_${anime.id}_$idx" }) { _, anime ->
                                                    AniPoster(
                                                        anime = anime,
                                                        onClick = { onOpenAnime(anime.id) },
                                                        width = dims.posterWidth,
                                                        trackingStatus = state.trackedStatus[anime.id],
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(30.dp))
                                        }
                                    }
                                }
                            }

                            HomeSectionType.RECENTLY_UPDATED -> {
                                if (state.recentlyUpdated.isNotEmpty()) {
                                    item(key = "recent") {
                                        Column {
                                            SectionHeading(
                                                title = "Back in your library",
                                                eyebrow = "Recently updated",
                                            )
                                            LazyRow(
                                                contentPadding = PaddingValues(horizontal = 20.dp),
                                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            ) {
                                                items(state.recentlyUpdated, key = { "re_${it.anime.id}" }) { item ->
                                                    Column(modifier = Modifier.width(118.dp)) {
                                                        AniPoster(
                                                            anime = item.anime,
                                                            onClick = { onOpenAnime(item.anime.id) },
                                                            showTitle = false,
                                                            aspectRatio = 0.72f,
                                                            trackingStatus = item.entry.status,
                                                        )
                                                        Spacer(Modifier.height(8.dp))
                                                        Text(
                                                            text = item.anime.preferredTitle,
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = MaterialTheme.colorScheme.onBackground,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        Spacer(Modifier.height(5.dp))
                                                        StatusPill(status = item.entry.status)
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.height(30.dp))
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
        }
    }
}

@Composable
private fun ProviderChip(provider: Provider) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.42f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = "${provider.displayName}  ·  Trending",
            style = MaterialTheme.typography.labelSmall,
            color = OverlayOnArt,
        )
    }
}

private fun heroMeta(anime: Anime): String = buildList {
    if (anime.format.label != "Unknown") add(anime.format.label)
    anime.releaseYear?.let { add(it.toString()) }
    anime.episodeCount?.let { add("$it episodes") }
    anime.averageRating?.let { add("★ ${formatRating(it)}" ) }
}.joinToString("   ·   ")

@Composable
private fun DiscoverHero(
    items: List<Anime>,
    provider: Provider,
    onOpenAnime: (Long) -> Unit,
    onQuickAdd: (Anime) -> Unit,
    onFocusAnime: (Anime) -> Unit = {},
) {
    if (items.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { items.size })
    val reduced = rememberReducedMotion()
    val bg = MaterialTheme.colorScheme.background

    val focusPage = pagerState.currentPage.coerceIn(0, items.lastIndex)
    LaunchedEffect(focusPage, items.size) {
        items.getOrNull(focusPage)?.let(onFocusAnime)
    }

    LaunchedEffect(items.size, reduced) {
        if (items.size > 1 && !reduced) {
            while (true) {
                delay(7_500)
                val next = (pagerState.currentPage + 1) % items.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(540.dp),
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
                // Bottom fade into the page background and a top shade for the wordmark.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.45f),
                                0.22f to Color.Transparent,
                                0.46f to bg.copy(alpha = 0.35f),
                                0.70f to bg.copy(alpha = 0.88f),
                                1.0f to bg,
                            ),
                        ),
                )
                // Gentle right-side shade so bright posters don't fight the typography.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to bg.copy(alpha = 0.42f),
                                0.55f to Color.Transparent,
                                1.0f to bg.copy(alpha = 0.25f),
                            ),
                        ),
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AniBasicWordmark(iconSize = 24.dp, textSize = 25.dp)
            Spacer(Modifier.weight(1f))
            ProviderChip(provider = provider)
        }

        val page = pagerState.currentPage.coerceIn(0, items.lastIndex)
        val anime = items[page]
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
        ) {
            Text(
                text = "TRENDING NOW  ·  #${(page + 1).toString().padStart(2, '0')}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.8.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = anime.preferredTitle,
                style = MaterialTheme.typography.displayMedium,
                color = OverlayOnArtStrong,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = heroMeta(anime)
            if (meta.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = meta,
                    style = MaterialTheme.typography.titleSmall,
                    color = OverlayOnArt.copy(alpha = 0.86f),
                )
            }
            anime.synopsis.asSynopsis()?.let { synopsis ->
                Spacer(Modifier.height(8.dp))
                Text(
                    text = synopsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OverlayOnArtMuted.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AniPrimaryButton(
                    text = "Details",
                    onClick = { onOpenAnime(anime.id) },
                    icon = Icons.Rounded.PlayArrow,
                )
                AniTonalButton(
                    text = "Planning",
                    onClick = { onQuickAdd(anime) },
                    icon = Icons.Rounded.Add,
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(items.size) { index ->
                    val selected = index == page
                    Box(
                        modifier = Modifier
                            .height(3.dp)
                            .width(if (selected) 26.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.35f),
                            ),
                    )
                }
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
    Column(modifier = Modifier.width(240.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(onClick = onOpen),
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
                    .padding(10.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "EP ${entry.currentEpisode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
            Text(
                text = item.anime.preferredTitle,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, end = 56.dp, bottom = 12.dp),
            )
            Box(modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)) {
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AniProgressBar(
                progress = entry.progressFraction
                    ?: if (total != null && total > 0) entry.currentEpisode.toFloat() / total else 0f,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (total != null && total > 0) "${entry.currentEpisode} / $total" else "${entry.currentEpisode} ep",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ForYouRail(
    items: List<Anime>,
    genres: List<String>,
    onOpenAnime: (Long) -> Unit,
) {
    val dims = LocalAppDimensions.current
    Column {
        SectionHeading(
            title = "For you",
            eyebrow = "Tuned to your shelf",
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
                        Spacer(Modifier.height(4.dp))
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
        Spacer(Modifier.height(30.dp))
    }
}

@Composable
private fun SeasonalRow(
    anime: Anime,
    index: Int,
    trackingStatus: TrackingStatus?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .aniSurface(shape = MaterialTheme.shapes.medium, elevated = true)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .width(92.dp)
                .height(130.dp)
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
            Text(
                text = (index + 1).toString().padStart(2, '0'),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.6.sp,
            )
            Spacer(Modifier.height(3.dp))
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
                Text(
                    text = anime.genres.take(3).joinToString("  ·  "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
        )
    }
}
