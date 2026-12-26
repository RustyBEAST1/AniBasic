package app.anibasic.android.ui.screens.profile

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.BuildConfig
import app.anibasic.android.domain.model.ConnectedAccount
import app.anibasic.android.domain.model.ConflictResolution
import app.anibasic.android.domain.model.ProfileCustomization
import app.anibasic.android.domain.model.ProfileStats
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.SyncConflict
import app.anibasic.android.domain.model.SyncRecord
import app.anibasic.android.domain.model.SyncRunStatus
import app.anibasic.android.domain.model.SyncTrigger
import app.anibasic.android.domain.phase3.ProfileStatsCalculator
import app.anibasic.android.domain.model.TrackState
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.ui.components.AniActionRow
import app.anibasic.android.ui.components.AniBackground
import app.anibasic.android.ui.components.AniBasicEmblem
import app.anibasic.android.ui.components.AniCard
import app.anibasic.android.ui.components.AniDivider
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniPill
import app.anibasic.android.ui.components.AniPoster
import app.anibasic.android.ui.components.AniPrimaryButton
import app.anibasic.android.ui.components.AniProgressBar
import app.anibasic.android.ui.components.AniTonalButton
import app.anibasic.android.ui.components.GlassIconButton
import app.anibasic.android.ui.components.GlassSurface
import app.anibasic.android.ui.components.GlassVariant
import app.anibasic.android.ui.components.ProfileSkeleton
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.ScreenHeader
import app.anibasic.android.ui.components.SectionHeading
import app.anibasic.android.ui.components.SkeletonBone
import app.anibasic.android.ui.components.adaptiveStatusColor
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.StatusCancelled
import app.anibasic.android.ui.theme.StatusCompleted
import app.anibasic.android.ui.theme.StatusDropped
import app.anibasic.android.ui.theme.StatusNeutral
import app.anibasic.android.ui.theme.StatusOnHold
import app.anibasic.android.ui.theme.aniSurface
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ProfileScreen(
    onOpenAnime: (Long) -> Unit,
    onOpenActivity: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenProfileCustomizer: () -> Unit,
    onOpenNotifications: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dims = LocalAppDimensions.current
    val connectedCount = state.accounts.size

    // The profile banner (or avatar) tints the blurred backdrop when one is set.
    val profileArt = remember(state.profile.bannerUrl, state.profile.avatarUrl) {
        listOf(state.profile.bannerUrl, state.profile.avatarUrl)
            .firstOrNull { !it.isNullOrBlank() && it.trim().startsWith("https://") }
            ?.trim()
    }

    AniBackground(artworkUrl = profileArt) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = dims.bottomBarClearance + 28.dp),
        ) {
            item(key = "profile_header") {
                ScreenHeader(
                    title = "Profile",
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            GlassIconButton(
                                icon = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                onClick = onOpenSettings,
                            )
                            GlassIconButton(
                                icon = Icons.Rounded.Edit,
                                contentDescription = "Edit profile",
                                onClick = onOpenProfileCustomizer,
                            )
                        }
                    },
                )
            }

            if (!state.isLoading) {
                item(key = "profile_identity") {
                    ProfileIdentityCard(
                        profile = state.profile,
                        connectedProvider = state.accounts.firstOrNull()?.provider,
                        joinedAt = state.joinedAt,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }

            if (state.isLoading) {
                item(key = "profile_skeleton") {
                    ProfileSkeleton()
                }
            } else {
                if (state.profile.showStats) item(key = "summary") {
                    ProfileSummarySection(
                        totalAnime = state.totalAnime,
                        completedAnime = state.completedAnime,
                        episodesWatched = state.episodesWatched,
                        stats = state.stats,
                        overallProgressPercent = state.overallProgressPercent,
                        currentStreakDays = state.currentStreakDays,
                        averageRating = state.averageRating,
                        onOpenActivity = onOpenActivity,
                    )
                }

                if (state.profile.showStats || (state.profile.showCollections && state.collectionsCount > 0)) {
                    item(key = "profile_stats") {
                        ProfileStatsSection(
                            stats = state.stats,
                            collectionsCount = state.collectionsCount,
                            showStats = state.profile.showStats,
                            showCollections = state.profile.showCollections,
                            statusDistribution = state.statusDistribution,
                            genreDistribution = state.genreDistribution,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    }
                }

                if (state.favourites.isNotEmpty()) {
                    item(key = "favourites") {
                        Column(modifier = Modifier.padding(top = 26.dp)) {
                            SectionHeading(
                                title = "Favourites",
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                itemsIndexed(
                                    items = state.favourites,
                                    key = { _, item -> "fav_${item.anime.id}" },
                                ) { _, item ->
                                    AniPoster(
                                        anime = item.anime,
                                        onClick = { onOpenAnime(item.anime.id) },
                                        width = 118.dp,
                                        aspectRatio = 0.72f,
                                        isFavourite = true,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "accounts_heading") {
                    Column(modifier = Modifier.padding(top = 26.dp)) {
                        SectionHeading(
                            title = "Connected accounts",
                            subtitle = if (connectedCount > 0) {
                                "$connectedCount of ${Provider.entries.size} services linked"
                            } else {
                                "Link a list to keep AniBasic and your provider in step."
                            },
                        )
                    }
                }

                itemsIndexed(
                    items = Provider.entries,
                    key = { _, provider -> "account_${provider.name}" },
                ) { index, provider ->
                    AccountTile(
                        provider = provider,
                        account = state.accounts.firstOrNull { it.provider == provider },
                        isSyncing = state.isSyncing,
                        onSync = { viewModel.syncProviderAccount(provider) },
                        onManage = onOpenSettings,
                        modifier = Modifier.padding(
                            start = 20.dp,
                            end = 20.dp,
                            top = if (index == 0) 0.dp else 10.dp,
                        ),
                    )
                }

                item(key = "sync_actions") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 16.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AniPrimaryButton(
                                text = if (state.isSyncing) "Syncing…" else "Sync all accounts",
                                onClick = { viewModel.syncAll() },
                                icon = if (state.isSyncing) null else Icons.Rounded.Sync,
                                enabled = connectedCount > 0 && !state.isSyncing,
                            )
                            if (state.isSyncing) {
                                SkeletonBone(
                                    modifier = Modifier.size(24.dp),
                                    shape = AniShapes.pill,
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            TextButton(
                                onClick = onOpenActivity,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Activity",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }

                        state.syncMessage?.let { message ->
                            Spacer(Modifier.height(14.dp))
                            AniCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                contentPadding = PaddingValues(14.dp),
                            ) {
                                Text(
                                    text = "Last sync report",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                if (state.conflicts.isNotEmpty()) {
                    item(key = "conflicts_heading") {
                        Column(modifier = Modifier.padding(top = 28.dp)) {
                            SectionHeading(
                                title = "Needs your call",
                                subtitle = "Nothing is overwritten until you choose a side.",
                            )
                        }
                    }
                    itemsIndexed(
                        items = state.conflicts,
                        key = { _, conflict -> "conflict_${conflict.id}" },
                    ) { _, conflict ->
                        ConflictCard(
                            conflict = conflict,
                            onUseLocal = { viewModel.resolveConflict(conflict.id, ConflictResolution.USE_LOCAL) },
                            onUseRemote = { viewModel.resolveConflict(conflict.id, ConflictResolution.USE_REMOTE) },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        )
                    }
                }

                if (state.syncHistory.isNotEmpty()) {
                    item(key = "history_heading") {
                        Column(modifier = Modifier.padding(top = 28.dp)) {
                            SectionHeading(
                                title = "Sync history",
                            )
                        }
                    }
                    item(key = "history_card") {
                        AniCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            shape = MaterialTheme.shapes.large,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            state.syncHistory.forEachIndexed { index, record ->
                                HistoryRow(record = record)
                                if (index < state.syncHistory.lastIndex) AniDivider()
                            }
                        }
                    }
                }

                item(key = "links") {
                    Column(modifier = Modifier.padding(top = 28.dp)) {
                        SectionHeading(
                            title = "Make it yours",
                        )
                        AniActionRow(
                            icon = Icons.Rounded.Person,
                            title = "Edit profile",
                            subtitle = "Avatar, banner, display name, bio, favourites and profile accent",
                            onClick = onOpenProfileCustomizer,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        AniActionRow(
                            icon = Icons.Rounded.Schedule,
                            title = "Notifications",
                            subtitle = "Episode alerts, quiet hours and title filters",
                            onClick = onOpenNotifications,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        AniActionRow(
                            icon = Icons.Rounded.Settings,
                            title = "Settings",
                            subtitle = "Accounts, sync policy, catalog defaults and search history",
                            onClick = onOpenSettings,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        AniActionRow(
                            icon = Icons.Rounded.Palette,
                            title = "Appearance",
                            subtitle = "Theme, accent, surfaces, layout, typography and home sections",
                            onClick = onOpenAppearance,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }

                item(key = "profile_footer") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 30.dp, bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AniBasicEmblem(size = 24.dp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "AniBasic ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Artwork-first anime discovery and tracking",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileSubheading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge.copy(
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        ),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .padding(bottom = 10.dp)
            .semantics { heading() },
    )
}

private fun groupedNumber(value: Int): String =
    NumberFormat.getIntegerInstance(Locale.getDefault()).format(value)

@Composable
private fun ProfileSummarySection(
    totalAnime: Int,
    completedAnime: Int,
    episodesWatched: Int,
    stats: ProfileStats,
    overallProgressPercent: Int,
    currentStreakDays: Int,
    averageRating: Double?,
    onOpenActivity: () -> Unit,
) {
    val hours = stats.estimatedWatchMinutes / 60
    val streakLabel = "$currentStreakDays day${if (currentStreakDays == 1) "" else "s"} streak"
    val trackedLabel = when {
        episodesWatched <= 0 && stats.estimatedWatchMinutes <= 0 -> "No episodes tracked yet"
        hours <= 0 -> "\u2248 under 1 h tracked  \u00B7  $streakLabel"
        else -> "\u2248 ${groupedNumber(hours)} h tracked  \u00B7  $streakLabel"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp),
    ) {
        ProfileSubheading("Your episode history")
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            variant = GlassVariant.ELEVATED,
            shape = MaterialTheme.shapes.large,
            contentPadding = 16.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProgressRing(percent = overallProgressPercent)
                    Spacer(Modifier.width(12.dp))
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RingMetric(
                            value = groupedNumber(episodesWatched),
                            label = "Episodes",
                            modifier = Modifier.weight(1f),
                        )
                        RingMetric(
                            value = groupedNumber(hours),
                            label = "Hours",
                            modifier = Modifier.weight(1f),
                        )
                        RingMetric(
                            value = groupedNumber(completedAnime),
                            label = "Completed",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = trackedLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onOpenActivity,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "See activity",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ProfileStatTile(
                value = groupedNumber(totalAnime),
                label = "Titles",
                modifier = Modifier.weight(1f),
            )
            ProfileStatTile(
                value = groupedNumber(episodesWatched),
                label = "Episodes",
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ProfileStatTile(
                value = groupedNumber(completedAnime),
                label = "Completed",
                modifier = Modifier.weight(1f),
            )
            ProfileStatTile(
                value = groupedNumber(stats.currentlyWatching),
                label = "Watching",
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ProfileStatTile(
                value = averageRating?.let { formatRating(it) } ?: "\u2014",
                label = if (averageRating != null) "Avg rating" else "Not rated yet",
                modifier = Modifier.weight(1f),
                compact = true,
            )
            ProfileStatTile(
                value = ProfileStatsCalculator.formatWatchTime(stats.estimatedWatchMinutes),
                label = "Watch time",
                modifier = Modifier.weight(1f),
                compact = true,
            )
            ProfileStatTile(
                value = currentStreakDays.toString(),
                label = "Day streak",
                modifier = Modifier.weight(1f),
                compact = true,
            )
        }
    }
}

@Composable
private fun ProgressRing(percent: Int, modifier: Modifier = Modifier) {
    val target = percent.coerceIn(0, 100) / 100f
    val progress by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 700),
        label = "profileRing",
    )
    val trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
    val progressColor = MaterialTheme.colorScheme.primary
    Box(modifier = modifier.size(96.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 10.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (progress > 0f) {
                drawArc(
                    color = progressColor,
                    startAngle = 135f,
                    sweepAngle = 270f * progress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Overall",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RingMetric(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ProfileStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Column(
        modifier = modifier
            .aniSurface(shape = MaterialTheme.shapes.medium, elevated = false)
            .padding(
                horizontal = if (compact) 12.dp else 14.dp,
                vertical = if (compact) 10.dp else 12.dp,
            ),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = if (compact) 16.sp else 20.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun providerHint(provider: Provider): String = when (provider) {
    Provider.ANILIST -> "Sign in with AniList inside the app"
    Provider.MYANIMELIST -> "Sign in with MyAnimeList OAuth"
    Provider.KITSU -> "Sign in with your Kitsu email and password"
}

@Composable
private fun AccountTile(
    provider: Provider,
    account: ConnectedAccount?,
    isSyncing: Boolean,
    onSync: () -> Unit,
    onManage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AniCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (account != null) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                    )
                    .border(
                        1.dp,
                        if (account != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant,
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = provider.displayName.first().toString(),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = AniDisplay,
                        fontSize = 21.sp,
                    ),
                    color = if (account != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = provider.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (account != null) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(StatusCompleted),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Connected",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusCompleted,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (account != null) "Signed in as ${account.username}" else providerHint(provider),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            if (account != null) {
                AniIconButton(
                    icon = Icons.Rounded.Sync,
                    contentDescription = "Sync ${provider.displayName}",
                    onClick = onSync,
                    tint = MaterialTheme.colorScheme.primary,
                    size = 40.dp,
                )
            } else {
                AniPill(
                    label = "Connect",
                    selected = false,
                    onClick = onManage,
                )
            }
        }
        if (account == null) {
            Spacer(Modifier.height(2.dp))
        } else if (isSyncing) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Sync in progress…",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun ConflictCard(
    conflict: SyncConflict,
    onUseLocal: () -> Unit,
    onUseRemote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AniCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(StatusOnHold),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = "${conflict.provider.displayName}  ·  ${conflict.reason.label}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = conflict.animeTitle,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SnapshotColumn(
                title = "On this device",
                snapshot = conflict.localSnapshot,
                exists = conflict.localExists,
                modifier = Modifier.weight(1f),
            )
            SnapshotColumn(
                title = "On ${conflict.provider.displayName}",
                snapshot = conflict.remoteSnapshot,
                exists = conflict.remoteExists,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AniTonalButton(
                text = "Keep local",
                onClick = onUseLocal,
                modifier = Modifier.weight(1f),
            )
            AniPrimaryButton(
                text = "Keep remote",
                onClick = onUseRemote,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SnapshotColumn(
    title: String,
    snapshot: TrackState?,
    exists: Boolean,
    modifier: Modifier = Modifier,
) {
    val panelShape = RoundedCornerShape(AniRadius.compact)
    Column(
        modifier = modifier
            .clip(panelShape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, panelShape)
            .padding(10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(5.dp))
        if (snapshot == null) {
            Text(
                text = if (exists) "Details unavailable" else "Removed",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = snapshot.status.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = buildString {
                    append("EP ${snapshot.progress}")
                    snapshot.rating?.let { append("  ·  Rated ${formatRating(it)}") }
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (snapshot.notes.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = snapshot.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun triggerLabel(trigger: SyncTrigger): String = when (trigger) {
    SyncTrigger.MANUAL -> "Manual"
    SyncTrigger.CONNECT -> "On connect"
    SyncTrigger.AUTO -> "Automatic"
}

private fun runStatusColor(status: SyncRunStatus): Color = when (status) {
    SyncRunStatus.SUCCESS -> StatusCompleted
    SyncRunStatus.PARTIAL -> StatusOnHold
    SyncRunStatus.FAILED -> StatusDropped
    SyncRunStatus.CANCELLED -> StatusCancelled
}

private fun runStatusLabel(status: SyncRunStatus): String = when (status) {
    SyncRunStatus.SUCCESS -> "Success"
    SyncRunStatus.PARTIAL -> "Partial"
    SyncRunStatus.FAILED -> "Failed"
    SyncRunStatus.CANCELLED -> "Cancelled"
}

private fun relativeTime(epochMillis: Long): String {
    val diff = System.currentTimeMillis() - epochMillis
    if (diff < 0) return "Just now"
    val minutes = diff / 60_000
    val hours = diff / 3_600_000
    val days = diff / 86_400_000
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        else -> "${days / 7}w ago"
    }
}

@Composable
private fun HistoryRow(record: SyncRecord) {
    val color = runStatusColor(record.status)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.provider.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${triggerLabel(record.trigger)}  ·  ${relativeTime(record.finishedAt ?: record.startedAt)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(color),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = runStatusLabel(record.status),
                    style = MaterialTheme.typography.labelMedium,
                    color = color,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = buildString {
                append("Imported ${record.importedCount}  ·  Pulled ${record.pulledCount}  ·  Pushed ${record.pushedCount}")
                if (record.deletedCount > 0) append("  ·  Deleted ${record.deletedCount}")
                if (record.conflictCount > 0) append("  ·  Conflicts ${record.conflictCount}")
                if (record.failedCount > 0) append("  ·  Failed ${record.failedCount}")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        record.message?.takeIf { it.isNotBlank() }?.let { message ->
            Spacer(Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ProfileIdentityCard(
    profile: ProfileCustomization,
    connectedProvider: Provider?,
    joinedAt: String?,
    modifier: Modifier = Modifier,
) {
    AniCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        elevated = false,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), CircleShape)
                    .padding(2.dp)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                val avatar = profile.avatarUrl?.trim().orEmpty()
                if (avatar.startsWith("https://")) {
                    RemoteArtwork(
                        url = avatar,
                        modifier = Modifier.fillMaxSize(),
                        contentDescription = "Profile avatar",
                        sizePx = 220 to 220,
                    )
                } else {
                    AniBasicEmblem(size = 32.dp)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.displayName.trim().ifBlank { "Your display name" },
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = AniDisplay,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 21.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (connectedProvider != null) {
                    Spacer(Modifier.height(5.dp))
                    val pillShape = RoundedCornerShape(AniRadius.compact)
                    Row(
                        modifier = Modifier
                            .clip(pillShape)
                            .background(MidnightSuccess.copy(alpha = 0.14f))
                            .border(1.dp, MidnightSuccess.copy(alpha = 0.40f), pillShape)
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MidnightSuccess),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${connectedProvider.displayName} Connected",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MidnightSuccess,
                            maxLines = 1,
                        )
                    }
                }
                if (joinedAt != null) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "Joined $joinedAt",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        val bio = profile.bio.trim()
        val tags = listOfNotNull(
            profile.favouriteCharacter.trim().takeIf { it.isNotEmpty() }?.let { "Character: $it" },
            profile.favouriteStudio.trim().takeIf { it.isNotEmpty() }?.let { "Studio: $it" },
        ).joinToString("  \u00B7  ")
        if (bio.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = bio,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (tags.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = tags,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (profile.favouriteGenres.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Favourite genres: ${profile.favouriteGenres.joinToString(" \u00B7 ")}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ProfileStatsSection(
    stats: ProfileStats,
    collectionsCount: Int,
    showStats: Boolean,
    showCollections: Boolean,
    statusDistribution: List<Pair<TrackingStatus, Int>>,
    genreDistribution: List<Pair<String, Int>>,
    modifier: Modifier = Modifier,
) {
    val showCollectionsTile = showCollections && collectionsCount > 0
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        if (showStats || showCollectionsTile) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showStats) {
                    ProfileStatTile(
                        value = stats.mostWatchedYear?.toString() ?: "\u2014",
                        label = if (stats.mostWatchedYearEpisodes > 0) {
                            "Busiest year \u00B7 ${stats.mostWatchedYearEpisodes} ep"
                        } else {
                            "Busiest year"
                        },
                        modifier = Modifier.weight(1f),
                        compact = true,
                    )
                }
                if (showCollectionsTile) {
                    ProfileStatTile(
                        value = groupedNumber(collectionsCount),
                        label = "Collections",
                        modifier = Modifier.weight(1f),
                        compact = true,
                    )
                } else if (showStats) {
                    ProfileStatTile(
                        value = groupedNumber(stats.planned),
                        label = "Planned",
                        modifier = Modifier.weight(1f),
                        compact = true,
                    )
                }
            }
        }

        if (showStats) {
            Spacer(Modifier.height(22.dp))
            ProfileSubheading("Where your titles sit")
            StatusDistributionCard(distribution = statusDistribution)

            Spacer(Modifier.height(22.dp))
            ProfileSubheading("Genres you gravitate to")
            GenreDistributionCard(genres = genreDistribution)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatusDistributionCard(distribution: List<Pair<TrackingStatus, Int>>) {
    AniCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(16.dp),
    ) {
        val barShape = AniShapes.pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(barShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            distribution.forEach { (status, count) ->
                Box(
                    modifier = Modifier
                        .weight(count.toFloat().coerceAtLeast(0.001f))
                        .height(10.dp)
                        .clip(barShape)
                        .background(adaptiveStatusColor(status)),
                )
            }
        }
        if (distribution.isEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Track a title to see how your statuses split.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Spacer(Modifier.height(12.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                distribution.forEach { (status, count) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(adaptiveStatusColor(status)),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${status.label} ${groupedNumber(count)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GenreDistributionCard(genres: List<Pair<String, Int>>) {
    AniCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(16.dp),
    ) {
        if (genres.isEmpty()) {
            Text(
                text = "Add genres to your library and your top genres will appear here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val top = genres.take(5)
            val maxCount = top.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                top.forEach { (genre, count) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = genre,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(96.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        AniProgressBar(
                            progress = count.toFloat() / maxCount,
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = groupedNumber(count),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(38.dp),
                        )
                    }
                }
            }
        }
    }
}
