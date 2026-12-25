package app.anibasic.android.ui.screens.profile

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.BuildConfig
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.ConnectedAccount
import app.anibasic.android.domain.model.ConflictResolution
import app.anibasic.android.domain.model.ProfileCustomization
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.SyncConflict
import app.anibasic.android.domain.model.SyncRecord
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.ui.components.AniBasicEmblem
import app.anibasic.android.ui.components.AniDivider
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniListPosterImage
import app.anibasic.android.ui.components.AniPrimaryButton
import app.anibasic.android.ui.components.AniProgressBar
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.AniTonalButton
import app.anibasic.android.ui.components.ProfileSkeleton
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.adaptiveStatusColor
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.LocalAniInsets
import app.anibasic.android.ui.theme.LocalAppSpacing
import app.anibasic.android.ui.theme.MidnightSuccess
import app.anibasic.android.ui.theme.StatusCompleted
import app.anibasic.android.ui.theme.StatusDropped
import app.anibasic.android.ui.theme.StatusNeutral
import app.anibasic.android.ui.theme.StatusOnHold
import app.anibasic.android.ui.theme.aniContentSurface
import app.anibasic.android.ui.theme.pressScale

/**
 * Profile - the local identity, de-duplicated tracking overview, favourites, connected accounts,
 * sync status/history, conflicts and settings shortcuts. All values come from the existing
 * ProfileViewModel state; this screen only arranges them in the Gilded Night presentation layer.
 */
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
    val spacing = LocalAppSpacing.current
    val connectedCount = state.accounts.size

    // The profile banner (or avatar) tints the blurred backdrop when one is set.
    val backdropArt = remember(state.profile.bannerUrl, state.profile.avatarUrl) {
        profileBackdropArt(state.profile)
    }
    val identity = remember(state.profile, state.accounts, state.joinedAt) {
        profileIdentity(
            profile = state.profile,
            connectedProvider = state.accounts.firstOrNull()?.provider,
            joinedAt = state.joinedAt,
        )
    }
    val overview = remember(
        state.totalAnime,
        state.completedAnime,
        state.episodesWatched,
        state.stats,
        state.averageRating,
        state.currentStreakDays,
        state.collectionsCount,
        state.profile.showCollections,
    ) {
        profileOverview(
            totalAnime = state.totalAnime,
            completedAnime = state.completedAnime,
            episodesWatched = state.episodesWatched,
            currentlyWatching = state.stats.currentlyWatching,
            planned = state.stats.planned,
            estimatedWatchMinutes = state.stats.estimatedWatchMinutes,
            averageRating = state.averageRating,
            currentStreakDays = state.currentStreakDays,
            mostWatchedYear = state.stats.mostWatchedYear,
            mostWatchedYearEpisodes = state.stats.mostWatchedYearEpisodes,
            collectionsCount = state.collectionsCount,
            showCollections = state.profile.showCollections,
        )
    }

    AniScreenScaffold(artworkUrl = backdropArt) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = 4.dp,
                bottom = LocalAniInsets.current.contentBottom,
            ),
        ) {
            item(key = "profile_header") {
                AniScreenHeader(
                    title = PROFILE_TITLE,
                    statusBarsPadding = false,
                    applyHorizontalPadding = false,
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            ProfileIconButton(
                                icon = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                onClick = onOpenSettings,
                            )
                            ProfileIconButton(
                                icon = Icons.Rounded.Edit,
                                contentDescription = "Edit profile",
                                onClick = onOpenProfileCustomizer,
                            )
                        }
                    },
                )
            }

            if (state.isLoading) {
                item(key = "profile_skeleton") {
                    ProfileSkeleton(
                        modifier = Modifier.padding(top = 8.dp),
                        applyHorizontalPadding = false,
                    )
                }
                return@LazyColumn
            }

            item(key = "profile_identity") {
                ProfileIdentityCard(
                    profile = state.profile,
                    identity = identity,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            if (state.favourites.isNotEmpty()) {
                item(key = "favourites") {
                    FavouritesRail(
                        favourites = state.favourites,
                        onOpenAnime = onOpenAnime,
                        modifier = Modifier.padding(top = 24.dp),
                    )
                }
            }

            if (state.profile.showStats) {
                item(key = "profile_overview") {
                    Column(modifier = Modifier.padding(top = 24.dp)) {
                        ProfileSectionHeading(title = PROFILE_OVERVIEW_HEADING)
                        Spacer(Modifier.height(10.dp))
                        if (overview.hasTrackedTitles) {
                            ProfileOverviewCard(overview = overview)
                        } else {
                            ProfileEmptyStateCard()
                        }
                    }
                }

                if (overview.hasTrackedTitles && state.statusDistribution.isNotEmpty()) {
                    item(key = "profile_status") {
                        Column(modifier = Modifier.padding(top = 22.dp)) {
                            ProfileSectionHeading(title = PROFILE_STATUS_HEADING)
                            Spacer(Modifier.height(10.dp))
                            StatusDistributionCard(distribution = state.statusDistribution)
                        }
                    }
                }

                if (overview.hasTrackedTitles && state.genreDistribution.isNotEmpty()) {
                    item(key = "profile_genres") {
                        Column(modifier = Modifier.padding(top = 22.dp)) {
                            ProfileSectionHeading(title = PROFILE_GENRE_HEADING)
                            Spacer(Modifier.height(10.dp))
                            GenreDistributionCard(genres = state.genreDistribution.take(5))
                        }
                    }
                }
            }

            item(key = "accounts_heading") {
                ProfileSectionHeading(
                    title = PROFILE_ACCOUNTS_HEADING,
                    subtitle = profileAccountsSubtitle(connectedCount),
                    modifier = Modifier.padding(top = 26.dp),
                )
            }

            itemsIndexed(
                items = Provider.entries,
                key = { _, provider -> profileAccountKey(provider) },
            ) { index, provider ->
                AccountRow(
                    provider = provider,
                    account = state.accounts.firstOrNull { it.provider == provider },
                    isSyncing = state.isSyncing,
                    onSync = { viewModel.syncProviderAccount(provider) },
                    onManage = onOpenSettings,
                    modifier = Modifier.padding(top = if (index == 0) 10.dp else 8.dp),
                )
            }

            item(key = "sync_actions") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AniPrimaryButton(
                            text = syncAllLabel(state.isSyncing),
                            onClick = { viewModel.syncAll() },
                            icon = if (state.isSyncing) null else Icons.Rounded.Sync,
                            enabled = connectedCount > 0 && !state.isSyncing,
                            modifier = Modifier.weight(1f),
                        )
                        if (state.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.dp,
                            )
                        }
                        ProfileTextAction(
                            icon = Icons.Rounded.History,
                            label = PROFILE_ACTIVITY_LABEL,
                            onClick = onOpenActivity,
                        )
                    }

                    state.syncMessage?.let { message ->
                        Spacer(Modifier.height(12.dp))
                        SyncReportCard(message = message)
                    }
                }
            }

            if (state.conflicts.isNotEmpty()) {
                item(key = "conflicts_heading") {
                    ProfileSectionHeading(
                        title = PROFILE_CONFLICTS_HEADING,
                        subtitle = PROFILE_CONFLICTS_SUBTITLE,
                        modifier = Modifier.padding(top = 26.dp),
                    )
                }
                itemsIndexed(
                    items = state.conflicts,
                    key = { _, conflict -> profileConflictKey(conflict.id) },
                ) { _, conflict ->
                    ConflictCard(
                        conflict = conflict,
                        onUseLocal = { viewModel.resolveConflict(conflict.id, ConflictResolution.USE_LOCAL) },
                        onUseRemote = { viewModel.resolveConflict(conflict.id, ConflictResolution.USE_REMOTE) },
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }

            if (state.syncHistory.isNotEmpty()) {
                item(key = "history_heading") {
                    ProfileSectionHeading(
                        title = PROFILE_HISTORY_HEADING,
                        modifier = Modifier.padding(top = 26.dp),
                    )
                }
                item(key = "history_card") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .aniContentSurface(shape = MaterialTheme.shapes.large, raised = false)
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        state.syncHistory.forEachIndexed { index, record ->
                            HistoryRow(record = record)
                            if (index < state.syncHistory.lastIndex) AniDivider()
                        }
                    }
                }
            }

            item(key = "links") {
                Column(modifier = Modifier.padding(top = 26.dp)) {
                    ProfileSectionHeading(title = PROFILE_SHORTCUTS_HEADING)
                    Spacer(Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aniContentSurface(shape = MaterialTheme.shapes.large, raised = false),
                    ) {
                        ProfileShortcutRow(
                            icon = Icons.Rounded.Person,
                            title = "Edit profile",
                            subtitle = "Avatar, banner, display name, bio, favourites and profile accent",
                            onClick = onOpenProfileCustomizer,
                        )
                        AniDivider(Modifier.padding(horizontal = 14.dp))
                        ProfileShortcutRow(
                            icon = Icons.Rounded.Schedule,
                            title = "Notifications",
                            subtitle = "Episode alerts, quiet hours and title filters",
                            onClick = onOpenNotifications,
                        )
                        AniDivider(Modifier.padding(horizontal = 14.dp))
                        ProfileShortcutRow(
                            icon = Icons.Rounded.Settings,
                            title = "Settings",
                            subtitle = "Accounts, sync policy, catalog defaults and search history",
                            onClick = onOpenSettings,
                        )
                        AniDivider(Modifier.padding(horizontal = 14.dp))
                        ProfileShortcutRow(
                            icon = Icons.Rounded.Palette,
                            title = "Appearance",
                            subtitle = "Theme, accent, surfaces, layout, typography and home sections",
                            onClick = onOpenAppearance,
                        )
                    }
                }
            }

            item(key = "profile_footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 28.dp, bottom = 8.dp),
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

@Composable
private fun ProfileSectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ProfileIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(48.dp)
            .semantics {
                role = Role.Button
                this.contentDescription = contentDescription
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .pressScale(interaction, 0.92f)
                .aniContentSurface(shape = CircleShape, raised = true),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ProfileIdentityCard(
    profile: ProfileCustomization,
    identity: ProfileIdentityText,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.large, raised = true)
            .padding(16.dp),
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
                if (identity.avatarUrl != null) {
                    RemoteArtwork(
                        url = identity.avatarUrl,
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
                    text = identity.displayName,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = AniDisplay,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                identity.connectedLabel?.let { label ->
                    Spacer(Modifier.height(5.dp))
                    ConnectedBadge(label = label)
                }
                identity.joinedLabel?.let { label ->
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        identity.bio?.let { bio ->
            Spacer(Modifier.height(10.dp))
            Text(
                text = bio,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        identity.characterStudioLine?.let { line ->
            Spacer(Modifier.height(6.dp))
            Text(
                text = line,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        identity.favouriteGenresLine?.let { line ->
            Spacer(Modifier.height(6.dp))
            Text(
                text = line,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ConnectedBadge(label: String, modifier: Modifier = Modifier) {
    val pillShape = RoundedCornerShape(AniRadius.compact)
    Row(
        modifier = modifier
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
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MidnightSuccess,
            maxLines = 1,
        )
    }
}

@Composable
private fun FavouritesRail(
    favourites: List<app.anibasic.android.domain.model.LibraryItem>,
    onOpenAnime: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        ProfileSectionHeading(title = PROFILE_FAVOURITES_HEADING)
        Spacer(Modifier.height(10.dp))
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(
                items = favourites,
                key = { _, item -> profileFavouriteKey(item.anime.id) },
            ) { _, item ->
                FavouritePoster(
                    anime = item.anime,
                    onClick = { onOpenAnime(item.anime.id) },
                )
            }
        }
    }
}

@Composable
private fun FavouritePoster(
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val posterShape = MaterialTheme.shapes.medium
    Column(
        modifier = modifier
            .width(108.dp)
            .pressScale(interaction, 0.97f)
            .clip(posterShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(posterShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            AniListPosterImage(
                anime = anime,
                contentDescription = anime.preferredTitle,
                modifier = Modifier.fillMaxSize(),
                sizePx = 300 to 420,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = anime.preferredTitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileOverviewCard(
    overview: ProfileOverview,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.large, raised = true)
            .padding(16.dp),
    ) {
        if (overview.primary.isNotEmpty()) {
            overview.primary.chunked(2).forEachIndexed { index, metrics ->
                if (index > 0) {
                    Spacer(Modifier.height(12.dp))
                    AniDivider()
                    Spacer(Modifier.height(12.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    metrics.forEach { metric ->
                        OverviewPrimaryMetric(
                            metric = metric,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (metrics.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        if (overview.details.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            AniDivider()
            Spacer(Modifier.height(12.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                overview.details.forEach { metric ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = metric.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Text(
                            text = metric.value,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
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
private fun OverviewPrimaryMetric(
    metric: ProfileMetric,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = metric.value,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = metric.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ProfileEmptyStateCard(modifier: Modifier = Modifier) {
    val gold = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.large, raised = true)
            .padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(gold.copy(alpha = 0.14f))
                .border(1.dp, gold.copy(alpha = 0.34f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = gold,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = PROFILE_EMPTY_TITLE,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = PROFILE_EMPTY_MESSAGE,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun StatusDistributionCard(
    distribution: List<Pair<TrackingStatus, Int>>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.large, raised = false)
            .padding(16.dp),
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
                        text = "${status.label} ${groupedProfileCount(count)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun GenreDistributionCard(
    genres: List<Pair<String, Int>>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.large, raised = false)
            .padding(16.dp),
    ) {
        val maxCount = genres.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            genres.forEach { (genre, count) ->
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
                        text = groupedProfileCount(count),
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

@Composable
private fun AccountRow(
    provider: Provider,
    account: ConnectedAccount?,
    isSyncing: Boolean,
    onSync: () -> Unit,
    onManage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.medium, raised = false)
            .padding(horizontal = 14.dp, vertical = 12.dp),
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
                        if (account != null) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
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
                    color = if (account != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = provider.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (account != null) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MidnightSuccess),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Connected",
                            style = MaterialTheme.typography.labelSmall,
                            color = MidnightSuccess,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = profileAccountSubtitle(provider, account?.username),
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
                ProfileChipButton(
                    text = "Connect",
                    onClick = onManage,
                )
            }
        }
        if (account != null && isSyncing) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = PROFILE_SYNC_IN_PROGRESS_LABEL,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun ProfileChipButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = AniShapes.pill
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(interaction, 0.96f)
            .clip(shape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), shape)
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f), shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
        )
    }
}

@Composable
private fun ProfileTextAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(interaction, 0.95f)
            .clip(AniShapes.pill)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
        )
    }
}

@Composable
private fun SyncReportCard(
    message: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.medium, raised = false)
            .padding(14.dp),
    ) {
        Text(
            text = PROFILE_SYNC_REPORT_LABEL,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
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

@Composable
private fun ConflictCard(
    conflict: SyncConflict,
    onUseLocal: () -> Unit,
    onUseRemote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.large, raised = true)
            .padding(16.dp),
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
                text = conflictMeta(conflict),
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
                title = PROFILE_LOCAL_SNAPSHOT_TITLE,
                snapshotText = conflictSnapshotText(conflict.localSnapshot, conflict.localExists),
                modifier = Modifier.weight(1f),
            )
            SnapshotColumn(
                title = conflictRemoteTitle(conflict.provider),
                snapshotText = conflictSnapshotText(conflict.remoteSnapshot, conflict.remoteExists),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AniTonalButton(
                text = PROFILE_KEEP_LOCAL_LABEL,
                onClick = onUseLocal,
                modifier = Modifier.weight(1f),
            )
            AniPrimaryButton(
                text = PROFILE_KEEP_REMOTE_LABEL,
                onClick = onUseRemote,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SnapshotColumn(
    title: String,
    snapshotText: ConflictSnapshotText,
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
        val emptyLabel = snapshotText.emptyLabel
        if (emptyLabel != null) {
            Text(
                text = emptyLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = snapshotText.statusLabel.orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            snapshotText.detail?.let { detail ->
                Spacer(Modifier.height(2.dp))
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            snapshotText.notes?.let { notes ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = notes,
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
private fun HistoryRow(record: SyncRecord) {
    val color = when (syncRunTone(record.status)) {
        SyncRunTone.SUCCESS -> StatusCompleted
        SyncRunTone.WARNING -> StatusOnHold
        SyncRunTone.ERROR -> StatusDropped
        SyncRunTone.NEUTRAL -> StatusNeutral
    }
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
                    text = "${syncTriggerLabel(record.trigger)}  \u00B7  ${relativeSyncTime(record.finishedAt ?: record.startedAt)}",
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
                    text = syncRunStatusLabel(record.status),
                    style = MaterialTheme.typography.labelMedium,
                    color = color,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = syncHistoryLine(record),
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
private fun ProfileShortcutRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .pressScale(interaction, 0.985f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(AniRadius.compact))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            modifier = Modifier.size(18.dp),
        )
    }
}