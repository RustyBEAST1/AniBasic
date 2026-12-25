package app.anibasic.android.ui.screens.discover

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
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
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.HomeSectionType
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.phase3.ProfileStatsCalculator
import app.anibasic.android.ui.components.AniBasicEmblem
import app.anibasic.android.ui.components.AniListPosterImage
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniMetaChip
import app.anibasic.android.ui.components.AniPoster
import app.anibasic.android.ui.components.AniPrimaryButton
import app.anibasic.android.ui.components.AniProgressBar
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.DiscoverSkeleton
import app.anibasic.android.ui.components.EmptyState
import app.anibasic.android.ui.components.ErrorState
import app.anibasic.android.ui.components.GlassIconButton
import app.anibasic.android.ui.components.LogEpisodeButton
import app.anibasic.android.ui.components.RatingBadge
import app.anibasic.android.ui.components.ScreenHeader
import app.anibasic.android.ui.components.SectionHeading
import app.anibasic.android.ui.components.StatCard
import app.anibasic.android.ui.components.StatusBadge
import app.anibasic.android.ui.components.asSynopsis
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.components.metaLine
import app.anibasic.android.ui.components.rememberAniListPosterUrl
import app.anibasic.android.ui.screens.browse.BrowseCategory
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.LocalAniGradients
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.LocalAniInsets
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.LocalAppSpacing
import app.anibasic.android.ui.theme.LocalAppearanceSettings
import app.anibasic.android.ui.theme.OverlayOnArt
import app.anibasic.android.ui.theme.OverlayOnArtMuted
import app.anibasic.android.ui.theme.OverlayOnArtStrong
import app.anibasic.android.ui.theme.OverlayScrim
import app.anibasic.android.ui.theme.RatingGold
import app.anibasic.android.ui.theme.LocalAniWorld
import app.anibasic.android.ui.theme.StatusWatching
import app.anibasic.android.ui.theme.StatusWatchingLight
import app.anibasic.android.ui.theme.aniSurface
import app.anibasic.android.ui.theme.pressScale
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Discover â€” the artwork-first cover of AniBasic, laid out as the B3c bento feed:
 * weekly tracking pulse, a slim airing strip, a tall cover beside Up next, and a 3-up trending
 * shelf. Everything below the bento (recommendations entry, home-section rails, footer) follows
 * the viewer's Home Section settings, and "For You" is always computed from real library genres.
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

    // The spotlight cover drives the blurred cinematic backdrop under the glass bento.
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
    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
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

        item(key = "bento") {
            DiscoverBento(
                state = state,
                onOpenAnime = onOpenAnime,
                onOpenBrowse = onOpenBrowse,
                onIncrementEpisode = onIncrementEpisode,
            )
        }

        item(key = "rec_entry") {
            RecommendationSpotlight(
                onClick = onOpenRecommendations,
                modifier = Modifier.padding(top = 4.dp, start = 20.dp, end = 20.dp, bottom = 26.dp),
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
                                    title = "In progress",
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
                                subtitle = "What everyone is following this week.",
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
                                subtitle = "Enduring favourites worth adding to your list.",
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

/** Honest one-line subtitle under the Discover title, built only from real feed, pulse and airing data. */
private fun discoverSubtitle(state: DiscoverUiState): String {
    val day = LocalDate.now().dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
    return when {
        state.airingItems.isNotEmpty() && state.airingIsSchedule ->
            "$day Â· ${state.airingCount} airing this week"
        state.airingItems.isNotEmpty() ->
            "$day Â· ${state.airingCount} ${if (state.airingCount == 1) "title" else "titles"} this season"
        state.weeklyPulse.episodes > 0 ->
            "$day Â· ${state.weeklyPulse.episodes} eps logged this week"
        else -> "$day Â· Up next, airing and trending"
    }
}

/**
 * Discover top chrome shared by the loaded feed and the error/empty shells. Shows the title with
 * its dynamic subtitle, the active catalog provider and a refresh control that swaps to a quiet
 * spinner while a reload is in flight.
 */
@Composable
private fun DiscoverTopBar(
    provider: Provider,
    subtitle: String?,
    onRefresh: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isRefreshing: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    ScreenHeader(
        title = "Discover",
        modifier = modifier,
        subtitle = subtitle,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProviderChip(provider = provider)
                if (onRefresh != null) {
                    Spacer(Modifier.width(4.dp))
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
                                color = scheme.primary,
                            )
                        }
                    } else {
                        GlassIconButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "Refresh discover feed",
                            onClick = onRefresh,
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun ProviderChip(
    provider: Provider,
    dotColor: Color = MaterialTheme.colorScheme.primary,
) {
    Row(
        modifier = Modifier
            .aniSurface(shape = AniShapes.pill, floating = true, shadow = false)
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
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// B3c bento: pulse â†’ airing strip â†’ cover + Up next â†’ 3-up trending shelf
// ---------------------------------------------------------------------------------------------

@Composable
private fun DiscoverBento(
    state: DiscoverUiState,
    onOpenAnime: (Long) -> Unit,
    onOpenBrowse: (BrowseCategory) -> Unit,
    onIncrementEpisode: (Long) -> Unit,
) {
    val spacing = LocalAppSpacing.current
    val cover = state.featuredItems.firstOrNull()
    val coverEntry = cover?.let { pick ->
        state.recentlyUpdated.firstOrNull { it.anime.id == pick.id }
    }
    val upNext = state.continueWatching.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenHorizontal)
            .padding(top = 4.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val quickLogItem = state.continueWatching.firstOrNull()
        WeeklyPulseCard(
            pulse = state.weeklyPulse,
            onLogEpisode = quickLogItem?.let { item -> { onIncrementEpisode(item.anime.id) } },
            logTitle = quickLogItem?.anime?.preferredTitle,
        )

        AiringStrip(
            items = state.airingItems,
            count = state.airingCount,
            isSchedule = state.airingIsSchedule,
            onOpenAnime = onOpenAnime,
        )

        // Cover and Up next share one row height: Up next sets the minimum (tall card), and the
        // cover artwork fills the remaining height without ever driving the row taller.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CoverCard(
                anime = cover,
                entry = coverEntry,
                onClick = { cover?.let { onOpenAnime(it.id) } },
                modifier = Modifier
                    .weight(1.06f)
                    .fillMaxHeight(),
            )
            UpNextCard(
                item = upNext,
                onClick = { upNext?.let { onOpenAnime(it.anime.id) } },
                onLogEpisode = { upNext?.let { onIncrementEpisode(it.anime.id) } },
                modifier = Modifier
                    .weight(0.94f)
                    .heightIn(min = 304.dp)
                    .fillMaxHeight(),
            )
        }

        if (state.trending.isNotEmpty()) {
            TrendingShelf(
                items = state.trending.take(3),
                onOpenAnime = onOpenAnime,
                onViewAll = { onOpenBrowse(BrowseCategory.TRENDING) },
            )
        }

        PersonalSummary(
            trackedTitles = state.trackedTitles,
            episodesLogged = state.episodesLogged,
            watchTimeMinutes = state.watchTimeMinutes,
            currentlyWatching = state.currentlyWatching,
        )
    }
}

/** Compact personal snapshot on Discover: tracked titles, episodes logged, watch time, watching. */
@Composable
private fun PersonalSummary(
    trackedTitles: Int,
    episodesLogged: Int,
    watchTimeMinutes: Int,
    currentlyWatching: Int,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Your summary",
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatCard(
                value = trackedTitles.toString(),
                label = "Titles tracked",
                icon = Icons.Rounded.Bookmarks,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                value = currentlyWatching.toString(),
                label = "Watching",
                icon = Icons.Rounded.PlayArrow,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatCard(
                value = episodesLogged.toString(),
                label = "Episodes logged",
                icon = Icons.Rounded.CheckCircle,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                value = ProfileStatsCalculator.formatWatchTime(watchTimeMinutes),
                label = "Watch time",
                icon = Icons.Rounded.Timelapse,
                modifier = Modifier.weight(1f),
            )
        }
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
            .aniSurface(shape = shape, elevated = true)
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
                        imageVector = Icons.Rounded.TrendingUp,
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
                                    .fillMaxHeight((day.count.toFloat() / maxCount).coerceIn(0.26f, 1f))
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
                        text = "${pulse.bestDayLabel} Â· ${pulse.bestDayCount} ${if (pulse.bestDayCount == 1) "ep" else "eps"}",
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
            .aniSurface(shape = shape, elevated = true)
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = if (isSchedule) "Airing this week" else "This season",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = when {
                    count <= 0 -> "No scheduled episodes yet"
                    isSchedule -> "$count ${if (count == 1) "show" else "shows"} from your list"
                    else -> "$count ${if (count == 1) "title" else "titles"} this season"
                },
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (items.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, item ->
                    if (index > 0) {
                        DashedDivider(
                            modifier = Modifier
                                .padding(horizontal = 10.dp)
                                .height(46.dp),
                            color = scheme.onSurface.copy(alpha = 0.22f),
                        )
                    }
                    AiringRow(
                        item = item,
                        onClick = { onOpenAnime(item.animeId) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Track an airing show or refresh your calendar to see scheduled episodes here.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DashedDivider(
    color: Color,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    Canvas(modifier = modifier.width(1.dp)) {
        val dash = with(density) { 3.dp.toPx() }
        val gap = with(density) { 3.dp.toPx() }
        drawLine(
            color = color,
            start = Offset(size.width / 2f, 0f),
            end = Offset(size.width / 2f, size.height),
            strokeWidth = with(density) { 1.dp.toPx() },
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, gap), 0f),
        )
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
            .heightIn(min = 48.dp)
            .pressScale(interactionSource, 0.98f)
            .clip(MaterialTheme.shapes.small)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(scheme.primary.copy(alpha = 0.16f))
                .border(1.dp, scheme.primary.copy(alpha = 0.34f), CircleShape),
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

/**
 * Holds the cover artwork at whatever height the row resolves to. It reports zero intrinsic size
 * so a decoded poster can never inflate the shared row height â€” Up next owns that measurement.
 */
@Composable
private fun CoverArtSlot(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val policy = remember {
        object : MeasurePolicy {
            override fun MeasureScope.measure(
                measurables: List<Measurable>,
                constraints: androidx.compose.ui.unit.Constraints,
            ): MeasureResult {
                val placeable = measurables.first().measure(constraints)
                return layout(placeable.width, placeable.height) {
                    placeable.placeRelative(0, 0)
                }
            }

            override fun IntrinsicMeasureScope.minIntrinsicHeight(
                measurables: List<IntrinsicMeasurable>,
                width: Int,
            ): Int = 0

            override fun IntrinsicMeasureScope.minIntrinsicWidth(
                measurables: List<IntrinsicMeasurable>,
                height: Int,
            ): Int = 0
        }
    }
    Layout(
        modifier = modifier,
        content = {
            Box(modifier = Modifier.fillMaxSize()) {
                content()
            }
        },
        measurePolicy = policy,
    )
}

@Composable
private fun CoverCard(
    anime: Anime?,
    entry: LibraryItem?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.medium
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    CoverArtSlot(
        modifier = modifier
            .pressScale(interactionSource, 0.985f)
            .aniSurface(shape = shape, elevated = true)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = anime != null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        if (anime == null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AniBasicEmblem(size = 34.dp)
                Text(
                    text = "Spotlight",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = scheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "A cover pick lands here once the feed loads.",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            return@CoverArtSlot
        }

        AniListPosterImage(
            anime = anime,
            contentDescription = anime.preferredTitle,
            modifier = Modifier.fillMaxSize(),
            sizePx = 720 to 1080,
        )
        // Ink scrim so the fixed light overlay caption stays legible on every poster.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to OverlayScrim.copy(alpha = 0.16f),
                        0.40f to Color.Transparent,
                        1.0f to OverlayScrim.copy(alpha = 0.88f),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(AniShapes.pill)
                    .background(OverlayScrim.copy(alpha = 0.70f))
                    .border(1.dp, OverlayOnArt.copy(alpha = 0.26f), AniShapes.pill)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "Spotlight",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = OverlayOnArt,
                    maxLines = 1,
                )
            }
            anime.averageRating?.let { rating ->
                Row(
                    modifier = Modifier
                        .clip(AniShapes.pill)
                        .background(OverlayScrim.copy(alpha = 0.70f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = RatingGold,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = formatRating(rating),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = OverlayOnArt,
                        maxLines = 1,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            Text(
                text = anime.preferredTitle,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = OverlayOnArtStrong,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            val meta = listOfNotNull(
                anime.format.label.takeIf { it != "Unknown" },
                anime.releaseYear?.toString(),
            ).joinToString(" Â· ")
            if (meta.isNotEmpty()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = OverlayOnArtMuted.copy(alpha = 0.86f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val genresLine = anime.genres.take(3).joinToString(" Â· ")
            if (genresLine.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = genresLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = OverlayOnArt.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val synopsis = remember(anime.synopsis) { anime.synopsis.asSynopsis() }
            if (!synopsis.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = synopsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = OverlayOnArtMuted.copy(alpha = 0.84f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val tracked = entry?.entry
            if (tracked != null) {
                val total = tracked.totalEpisodes ?: anime.episodeCount
                val fraction = tracked.progressFraction
                    ?: if (total != null && total > 0) tracked.currentEpisode.toFloat() / total else 0f
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AniProgressBar(
                        progress = fraction,
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = OverlayOnArt.copy(alpha = 0.24f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (total != null && total > 0) {
                            "${tracked.currentEpisode}/$total"
                        } else {
                            "Ep ${tracked.currentEpisode}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = OverlayOnArt,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun UpNextCard(
    item: LibraryItem?,
    onClick: () -> Unit,
    onLogEpisode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.medium
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .aniSurface(shape = shape, elevated = true)
            .clip(shape)
            .clickable(enabled = item != null, role = Role.Button, onClick = onClick)
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Up next",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = scheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            Row(
                modifier = Modifier
                    .aniSurface(shape = AniShapes.pill, floating = true, shadow = false)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(scheme.primary),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = item?.let { it.entry.status.label } ?: "Empty",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.onSurface,
                    maxLines = 1,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        if (item == null) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Nothing in progress",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = scheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Start tracking a title and your next episode will wait here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            val entry = item.entry
            val total = entry.totalEpisodes ?: item.anime.episodeCount
            val fraction = entry.progressFraction
                ?: if (total != null && total > 0) entry.currentEpisode.toFloat() / total else 0f
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .width(52.dp)
                        .height(70.dp)
                        .clip(RoundedCornerShape(AniRadius.compact))
                        .background(scheme.surfaceVariant),
                ) {
                    AniListPosterImage(
                        anime = item.anime,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        sizePx = 260 to 360,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.anime.preferredTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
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
                    Spacer(Modifier.height(8.dp))
                    AniProgressBar(
                        progress = fraction,
                        modifier = Modifier.fillMaxWidth(),
                        color = scheme.primary,
                    )
                    Spacer(Modifier.height(4.dp))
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
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(12.dp))
            AniPrimaryButton(
                text = "Log episode",
                onClick = onLogEpisode,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Rounded.Add,
            )
        }
    }
}

@Composable
private fun TrendingShelf(
    items: List<Anime>,
    onOpenAnime: (Long) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.medium
    val scheme = MaterialTheme.colorScheme
    val shown = items.take(3)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniSurface(shape = shape, elevated = true)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Trending now",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Top ${shown.size} this week",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Row(
                modifier = Modifier
                    .aniSurface(shape = AniShapes.pill, floating = true, shadow = false)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(scheme.primary),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Top 3",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.onSurface,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            shown.forEachIndexed { index, anime ->
                TrendingPoster(
                    anime = anime,
                    rank = index + 1,
                    onClick = { onOpenAnime(anime.id) },
                    modifier = Modifier.weight(1f),
                )
            }
            repeat((3 - shown.size).coerceAtLeast(0)) {
                Spacer(Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(AniRadius.compact))
                .clickable(role = Role.Button, onClick = onViewAll)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "View all trending",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = scheme.primary,
                maxLines = 1,
            )
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun TrendingPoster(
    anime: Anime,
    rank: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .pressScale(interactionSource, 0.97f)
            .clip(MaterialTheme.shapes.small)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(AniRadius.compact))
                .background(scheme.surfaceVariant),
        ) {
            AniListPosterImage(
                anime = anime,
                contentDescription = anime.preferredTitle,
                modifier = Modifier.fillMaxSize(),
                sizePx = 360 to 540,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(AniShapes.pill)
                    .background(OverlayScrim.copy(alpha = 0.74f))
                    .border(1.dp, OverlayOnArt.copy(alpha = 0.24f), AniShapes.pill)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = OverlayOnArt,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = anime.preferredTitle,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = scheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val meta = listOfNotNull(
            anime.format.label.takeIf { it != "Unknown" },
            anime.releaseYear?.toString(),
        ).joinToString(" Â· ")
        if (meta.isNotEmpty()) {
            Spacer(Modifier.height(1.dp))
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        anime.averageRating?.let { rating ->
            Spacer(Modifier.height(5.dp))
            RatingBadge(rating = rating)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Shared entry points and home-section rails below the bento
// ---------------------------------------------------------------------------------------------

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
            .clip(RoundedCornerShape(AniRadius.control))
            .background(Brush.horizontalGradient(gradients.featured), RoundedCornerShape(AniRadius.control))
            .border(1.dp, scheme.primary.copy(alpha = 0.22f), RoundedCornerShape(AniRadius.control))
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
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Private picks built from your shelf â€” every choice explains itself.",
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
            AniListPosterImage(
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
                            listOf(Color.Transparent, OverlayScrim.copy(alpha = 0.78f)),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(9.dp)
                    .clip(AniShapes.pill)
                    .background(OverlayScrim.copy(alpha = 0.58f))
                    .border(1.dp, OverlayOnArt.copy(alpha = 0.22f), AniShapes.pill)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "EP ${entry.currentEpisode}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = OverlayOnArt,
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
                "More of ${genres.joinToString(" Â· ")} â€” outside your library"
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
                            text = anime.genres.take(2).joinToString(" Â· "),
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
                AniListPosterImage(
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
            text = "Catalog data from AniList, MyAnimeList & Kitsu  Â·  Posters via AniList",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
    }
}
