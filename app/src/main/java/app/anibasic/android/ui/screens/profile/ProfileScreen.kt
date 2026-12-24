package app.anibasic.android.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timelapse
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.components.SkeletonBone
import app.anibasic.android.ui.components.AniBasicEmblem
import app.anibasic.android.ui.components.AniCard
import app.anibasic.android.ui.components.AniDivider
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniPill
import app.anibasic.android.ui.components.AniPoster
import app.anibasic.android.ui.components.AniPrimaryButton
import app.anibasic.android.ui.components.AniTonalButton
import app.anibasic.android.ui.components.EpisodeProgressBar
import app.anibasic.android.ui.components.GlassIconButton
import app.anibasic.android.ui.components.GlassSurface
import app.anibasic.android.ui.components.GlassVariant
import app.anibasic.android.ui.components.ProfileSkeleton
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.ScreenHeader
import app.anibasic.android.ui.components.SectionHeader
import app.anibasic.android.ui.components.SectionHeading
import app.anibasic.android.ui.components.StatCard
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.StatusCompleted
import app.anibasic.android.ui.theme.StatusDropped
import app.anibasic.android.ui.theme.StatusNeutral
import app.anibasic.android.ui.theme.StatusOnHold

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
                    subtitle = "Your shelf, your numbers, your corner of anime.",
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            GlassIconButton(
                                icon = Icons.Rounded.Palette,
                                contentDescription = "Appearance",
                                onClick = onOpenAppearance,
                            )
                            GlassIconButton(
                                icon = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                onClick = onOpenSettings,
                            )
                        }
                    },
                )
            }

            if (!state.isLoading && state.profile != ProfileCustomization()) {
                item(key = "profile_identity") {
                    ProfileIdentityCard(
                        profile = state.profile,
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
                        favourites = state.favourites.size,
                        overallProgressPercent = state.overallProgressPercent,
                        onOpenActivity = onOpenActivity,
                    )
                }

                if (state.profile.showStats || (state.profile.showCollections && state.collectionsCount > 0)) {
                    item(key = "profile_stats") {
                        ProfileStatsSection(
                            stats = state.stats,
                            collectionsCount = state.collectionsCount,
                            showCollections = state.profile.showCollections,
                            averageRating = state.averageRating,
                            ratedCount = state.ratedCount,
                            statusDistribution = state.statusDistribution,
                            genreDistribution = state.genreDistribution,
                            totalTitles = state.totalAnime,
                            modifier = Modifier.padding(top = 24.dp),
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
                                        width = 132.dp,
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
private fun ProfileSummarySection(
    totalAnime: Int,
    completedAnime: Int,
    episodesWatched: Int,
    favourites: Int,
    overallProgressPercent: Int,
    onOpenActivity: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            variant = GlassVariant.ELEVATED,
            shape = MaterialTheme.shapes.large,
            contentPadding = 18.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Overall progress",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "$overallProgressPercent%",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    TextButton(
                        onClick = onOpenActivity,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Activity",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                EpisodeProgressBar(
                    progress = overallProgressPercent / 100f,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (totalAnime == 0) {
                        "Your shelf is empty — start with Discover."
                    } else {
                        "$completedAnime of $totalAnime titles completed on this device."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatCard(
                value = totalAnime.toString(),
                label = "Titles",
                icon = Icons.Rounded.Movie,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                value = completedAnime.toString(),
                label = "Completed",
                icon = Icons.Rounded.CheckCircle,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatCard(
                value = episodesWatched.toString(),
                label = "Episodes",
                icon = Icons.Rounded.PlayArrow,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                value = favourites.toString(),
                label = "Favourites",
                icon = Icons.Rounded.Favorite,
                accent = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f),
            )
        }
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
    SyncRunStatus.CANCELLED -> StatusNeutral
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
    modifier: Modifier = Modifier,
) {
    val accent = Color(profile.accentColor)
    AniCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        elevated = true,
        contentPadding = PaddingValues(0.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.34f),
                            MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    ),
                ),
        ) {
            val banner = profile.bannerUrl?.trim().orEmpty()
            if (banner.startsWith("https://")) {
                RemoteArtwork(
                    url = banner,
                    modifier = Modifier.fillMaxSize(),
                    contentDescription = "Profile banner",
                    sizePx = 900 to 300,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            ),
                        ),
                    ),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .offset(y = (-34).dp)
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), CircleShape)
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
                    AniBasicEmblem(size = 38.dp)
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-24).dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = profile.displayName.trim().ifBlank { "Your display name" },
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = AniDisplay),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                val tags = listOfNotNull(
                    profile.favouriteCharacter.trim().takeIf { it.isNotEmpty() }?.let { "Character: $it" },
                    profile.favouriteStudio.trim().takeIf { it.isNotEmpty() }?.let { "Studio: $it" },
                ).joinToString("  \u00B7  ")
                if (tags.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tags,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
                val bio = profile.bio.trim()
                if (bio.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                }
                if (profile.favouriteGenres.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Favourite genres",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = profile.favouriteGenres.joinToString("  \u00B7  "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileStatsSection(
    stats: ProfileStats,
    collectionsCount: Int,
    showCollections: Boolean,
    averageRating: Double?,
    ratedCount: Int,
    statusDistribution: List<Pair<TrackingStatus, Int>>,
    genreDistribution: List<Pair<String, Int>>,
    totalTitles: Int,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(
            title = "Statistics",
            subtitle = "Derived from your stored statuses, episode progress and episode history. Watch time assumes 24 minutes per episode.",
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatCard(
                    value = ProfileStatsCalculator.formatWatchTime(stats.estimatedWatchMinutes),
                    label = "Watch time",
                    icon = Icons.Rounded.Timelapse,
                    modifier = Modifier.weight(1f),
                )
                StatCard(
                    value = averageRating?.let { formatRating(it) } ?: "—",
                    label = if (ratedCount > 0) "Avg rating" else "Not rated yet",
                    icon = Icons.Rounded.Star,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatCard(
                    value = stats.mostWatchedYear?.toString() ?: "—",
                    label = if (stats.mostWatchedYearEpisodes > 0) {
                        "Busiest year · ${stats.mostWatchedYearEpisodes} ep"
                    } else {
                        "Busiest year"
                    },
                    icon = Icons.Rounded.CalendarMonth,
                    modifier = Modifier.weight(1f),
                )
                if (showCollections) {
                    StatCard(
                        value = collectionsCount.toString(),
                        label = "Collections",
                        icon = Icons.Rounded.Bookmark,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    StatCard(
                        value = stats.planned.toString(),
                        label = "Planned",
                        icon = Icons.Rounded.Schedule,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (statusDistribution.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    contentPadding = 16.dp,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Status distribution",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() },
                        )
                        Spacer(Modifier.height(12.dp))
                        val maxCount = statusDistribution.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                        val total = totalTitles.coerceAtLeast(1)
                        statusDistribution.forEachIndexed { index, (status, count) ->
                            if (index > 0) Spacer(Modifier.height(12.dp))
                            DistributionBarRow(
                                label = status.label,
                                valueLabel = count.toString(),
                                shareLabel = "${count * 100 / total}%",
                                fraction = count.toFloat() / maxCount,
                                color = statusDistributionColor(status),
                            )
                        }
                    }
                }
            }

            if (genreDistribution.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    contentPadding = 16.dp,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Genre distribution",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() },
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Titles per genre across non-dropped entries.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        val maxCount = genreDistribution.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                        genreDistribution.take(8).forEachIndexed { index, (genre, count) ->
                            if (index > 0) Spacer(Modifier.height(12.dp))
                            DistributionBarRow(
                                label = genre,
                                valueLabel = count.toString(),
                                shareLabel = null,
                                fraction = count.toFloat() / maxCount,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (genreDistribution.size > 8) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "+${genreDistribution.size - 8} more genres",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DistributionBarRow(
    label: String,
    valueLabel: String,
    shareLabel: String?,
    fraction: Float,
    color: Color,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (shareLabel != null) "$valueLabel  \u00B7  $shareLabel" else valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(6.dp))
        EpisodeProgressBar(
            progress = fraction,
            modifier = Modifier.fillMaxWidth(),
            color = color,
        )
    }
}

@Composable
private fun statusDistributionColor(status: TrackingStatus): Color = when (status) {
    TrackingStatus.WATCHING -> MaterialTheme.colorScheme.primary
    TrackingStatus.COMPLETED -> StatusCompleted
    TrackingStatus.PLANNING -> StatusNeutral
    TrackingStatus.ON_HOLD -> StatusOnHold
    TrackingStatus.DROPPED -> StatusDropped
}
