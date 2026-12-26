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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.ProfileCustomization
import app.anibasic.android.domain.model.ProfileStats
import app.anibasic.android.domain.model.ThemeMode
import app.anibasic.android.domain.phase3.ProfileStatsCalculator
import app.anibasic.android.ui.components.AccentColorPicker
import app.anibasic.android.ui.components.AniBasicEmblem
import app.anibasic.android.ui.components.AniChoiceRow
import app.anibasic.android.ui.components.AniContentCard
import app.anibasic.android.ui.components.AniDivider
import app.anibasic.android.ui.components.AniPrimaryButton
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.AniSettingsCard
import app.anibasic.android.ui.components.AniSettingsSectionLabel
import app.anibasic.android.ui.components.AniSettingsToggleRow
import app.anibasic.android.ui.components.ChoiceRowKind
import app.anibasic.android.ui.components.Phase3NoticeCard
import app.anibasic.android.ui.components.ProfileSkeleton
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.phase3FieldColors
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.AniType
import app.anibasic.android.ui.theme.LocalAniInsets

/**
 * Profile customisation: avatar, banner, display name, bio, favourite anime/genres/character/studio,
 * accent colour, theme preference and visibility flags, with a live preview and real stored stats.
 * Everything is local; there is no profile sharing service and no account secret is involved.
 *
 * Phase 3L redesign: compact Gilded Night header, solid grouped cards with checkbox/radio choice
 * rows, lazy candidate rows and a solid live preview built from the shared profile identity
 * helpers. Draft/save semantics are unchanged; there is no image picker in this screen.
 */
@Composable
fun ProfileCustomizeScreen(
    onBack: () -> Unit,
    viewModel: ProfileCustomizeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val profile = state.profile

    AniScreenScaffold {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = LocalAniInsets.current.contentBottom),
        ) {
            item(key = "pc_top") {
                AniScreenHeader(
                    title = PROFILE_CUSTOMIZE_HEADER_TITLE,
                    onBack = onBack,
                    subtitle = PROFILE_CUSTOMIZE_HEADER_SUBTITLE,
                )
            }

            if (state.isLoading) {
                item(key = "pc_loading") {
                    ProfileSkeleton(modifier = Modifier.padding(top = 12.dp))
                }
            } else {
                state.message?.let { message ->
                    item(key = "pc_message") {
                        Phase3NoticeCard(
                            label = "Profile",
                            text = message,
                            onDismiss = { viewModel.dismissMessage() },
                            modifier = Modifier
                                .padding(horizontal = AniSpacingScale.space5)
                                .padding(bottom = AniSpacingScale.space2),
                        )
                    }
                }

                item(key = "pc_preview") {
                    ProfilePreviewCard(
                        profile = profile,
                        modifier = Modifier
                            .padding(horizontal = AniSpacingScale.space5)
                            .padding(top = AniSpacingScale.space1),
                    )
                }

                item(key = "pc_identity") {
                    Column {
                        AniSettingsSectionLabel("Identity")
                        AniSettingsCard {
                            Spacer(Modifier.height(AniSpacingScale.space3))
                            OutlinedTextField(
                                value = profile.displayName,
                                onValueChange = { viewModel.setDisplayName(it) },
                                label = { Text("Display name") },
                                singleLine = true,
                                colors = phase3FieldColors(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(AniSpacingScale.space3))
                            OutlinedTextField(
                                value = profile.bio,
                                onValueChange = { viewModel.setBio(it) },
                                label = { Text("Bio") },
                                minLines = 2,
                                maxLines = 4,
                                colors = phase3FieldColors(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(AniSpacingScale.space1))
                            Text(
                                text = profileBioCountLabel(profile.bio.length),
                                style = AniType.tinyLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(AniSpacingScale.space3))
                            val avatarError = profileAvatarValidationError(profile.avatarUrl)
                            OutlinedTextField(
                                value = profile.avatarUrl.orEmpty(),
                                onValueChange = { viewModel.setAvatarUrl(it) },
                                label = { Text("Avatar image URL (optional)") },
                                placeholder = { Text("https://...") },
                                singleLine = true,
                                isError = avatarError != null,
                                colors = phase3FieldColors(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (avatarError != null) {
                                Spacer(Modifier.height(AniSpacingScale.space1))
                                Text(
                                    text = avatarError,
                                    style = AniType.tinyLabel,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            Spacer(Modifier.height(AniSpacingScale.space3))
                            val bannerError = profileBannerValidationError(profile.bannerUrl)
                            OutlinedTextField(
                                value = profile.bannerUrl.orEmpty(),
                                onValueChange = { viewModel.setBannerUrl(it) },
                                label = { Text("Banner image URL (optional)") },
                                placeholder = { Text("https://...") },
                                singleLine = true,
                                isError = bannerError != null,
                                colors = phase3FieldColors(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (bannerError != null) {
                                Spacer(Modifier.height(AniSpacingScale.space1))
                                Text(
                                    text = bannerError,
                                    style = AniType.tinyLabel,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            Spacer(Modifier.height(AniSpacingScale.space2))
                            Text(
                                text = PROFILE_IMAGE_HELP,
                                style = AniType.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(AniSpacingScale.space1))
                        }
                    }
                }

                item(key = "pc_anime_header") {
                    Column {
                        AniSettingsSectionLabel("Favourite anime")
                        AniSettingsCard {
                            Text(
                                text = profileFavouriteAnimeSummary(profile.favouriteAnimeIds.size),
                                style = AniType.metadata,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = AniSpacingScale.space3, bottom = AniSpacingScale.space1),
                            )
                            if (state.animeCandidates.isEmpty()) {
                                Text(
                                    text = "Nothing available yet. Track a few titles and they will appear here - favourites are listed first.",
                                    style = AniType.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = AniSpacingScale.space3),
                                )
                            } else {
                                Spacer(Modifier.height(AniSpacingScale.space1))
                            }
                        }
                    }
                }

                if (state.animeCandidates.isNotEmpty()) {
                    items(
                        items = state.animeCandidates,
                        key = { item -> "pc_anime_${item.anime.id}" },
                    ) { item ->
                        ProfileAnimeCandidateRow(
                            item = item,
                            selected = item.anime.id in profile.favouriteAnimeIds,
                            onToggle = { viewModel.toggleFavouriteAnime(item.anime.id) },
                        )
                    }
                }

                item(key = "pc_genres") {
                    Column {
                        AniSettingsSectionLabel("Favourite genres")
                        AniSettingsCard {
                            if (state.genreOptions.isEmpty()) {
                                Text(
                                    text = "Genres from your library will appear here once you track a few titles.",
                                    style = AniType.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = AniSpacingScale.space3),
                                )
                            } else {
                                Text(
                                    text = profileFavouriteGenresSummary(profile.favouriteGenres.size),
                                    style = AniType.metadata,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = AniSpacingScale.space3, bottom = AniSpacingScale.space1),
                                )
                                state.genreOptions.forEachIndexed { index, option ->
                                    AniChoiceRow(
                                        title = option.name,
                                        description = genreOptionDescription(option.count),
                                        kind = ChoiceRowKind.Checkbox,
                                        selected = option.name in profile.favouriteGenres,
                                        onClick = { viewModel.toggleFavouriteGenre(option.name) },
                                    )
                                    if (index < state.genreOptions.lastIndex) AniDivider()
                                }
                            }
                        }
                    }
                }

                item(key = "pc_character") {
                    Column {
                        AniSettingsSectionLabel("Favourite character and studio")
                        AniSettingsCard {
                            Spacer(Modifier.height(AniSpacingScale.space3))
                            OutlinedTextField(
                                value = profile.favouriteCharacter,
                                onValueChange = { viewModel.setFavouriteCharacter(it) },
                                label = { Text("Favourite character") },
                                singleLine = true,
                                colors = phase3FieldColors(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(AniSpacingScale.space3))
                            OutlinedTextField(
                                value = profile.favouriteStudio,
                                onValueChange = { viewModel.setFavouriteStudio(it) },
                                label = { Text("Favourite studio") },
                                singleLine = true,
                                colors = phase3FieldColors(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(AniSpacingScale.space2))
                            Text(
                                text = "Free text shown on your profile header.",
                                style = AniType.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(AniSpacingScale.space1))
                        }
                    }
                }

                item(key = "pc_accent") {
                    Column {
                        AniSettingsSectionLabel("Accent and theme preference")
                        AniSettingsCard {
                            Spacer(Modifier.height(AniSpacingScale.space3))
                            Text(
                                text = "Accent colour",
                                style = AniType.cardTitleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(AniSpacingScale.space2))
                            AccentColorPicker(
                                selected = profile.accentColor,
                                onSelect = { viewModel.setAccentColor(it) },
                            )
                            Spacer(Modifier.height(AniSpacingScale.space3))
                            AniDivider()
                            Text(
                                text = "Theme preference",
                                style = AniType.cardTitleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(
                                    top = AniSpacingScale.space3,
                                    bottom = AniSpacingScale.space1,
                                ),
                            )
                            ThemeMode.entries.forEachIndexed { index, mode ->
                                AniChoiceRow(
                                    title = themeModeLabel(mode),
                                    description = themeModeDescription(mode),
                                    kind = ChoiceRowKind.Radio,
                                    selected = profile.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                )
                                if (index < ThemeMode.entries.lastIndex) AniDivider()
                            }
                            Spacer(Modifier.height(AniSpacingScale.space2))
                            Text(
                                text = PROFILE_ACCENT_THEME_NOTICE,
                                style = AniType.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = AniSpacingScale.space2),
                            )
                        }
                    }
                }

                item(key = "pc_stats") {
                    Column {
                        AniSettingsSectionLabel("Your stats, from stored data")
                        AniSettingsCard {
                            Spacer(Modifier.height(AniSpacingScale.space3))
                            ProfileStatsPreview(stats = state.stats)
                            Spacer(Modifier.height(AniSpacingScale.space2))
                            AniDivider()
                            AniSettingsToggleRow(
                                title = "Show stats on profile",
                                description = "Controls whether the stats cards appear on your Profile tab.",
                                checked = profile.showStats,
                                onCheckedChange = { viewModel.setShowStats(it) },
                            )
                            AniDivider()
                            AniSettingsToggleRow(
                                title = "Show collections on profile",
                                description = "Controls whether your collections count appears on the Profile tab.",
                                checked = profile.showCollections,
                                onCheckedChange = { viewModel.setShowCollections(it) },
                            )
                        }
                    }
                }

                item(key = "pc_visibility") {
                    Column {
                        AniSettingsSectionLabel("Visibility")
                        AniSettingsCard {
                            AniSettingsToggleRow(
                                title = "Public profile",
                                description = PROFILE_PUBLIC_DESCRIPTION,
                                checked = profile.isPublic,
                                onCheckedChange = { viewModel.setPublic(it) },
                            )
                        }
                    }
                }

                item(key = "pc_save") {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = AniSpacingScale.space5)
                            .padding(top = AniSpacingScale.space5)
                            .padding(bottom = AniSpacingScale.space2),
                    ) {
                        AniPrimaryButton(
                            text = profileSaveButtonLabel(state.isSaving),
                            onClick = { viewModel.save() },
                            enabled = !state.isSaving,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(AniSpacingScale.space2))
                        Text(
                            text = PROFILE_SAVE_FOOTNOTE,
                            style = AniType.tinyLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileAnimeCandidateRow(
    item: LibraryItem,
    selected: Boolean,
    onToggle: () -> Unit,
) {
    AniContentCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AniSpacingScale.space5)
            .padding(bottom = AniSpacingScale.space1),
        contentPadding = PaddingValues(horizontal = AniSpacingScale.space3, vertical = 0.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RemoteArtwork(
                url = item.anime.posterImage ?: item.anime.coverImage,
                modifier = Modifier
                    .size(width = 36.dp, height = 50.dp)
                    .clip(RoundedCornerShape(AniRadius.tiny)),
                contentDescription = null,
                sizePx = 108 to 150,
            )
            Spacer(Modifier.width(AniSpacingScale.space2))
            AniChoiceRow(
                title = item.anime.preferredTitle,
                description = favouriteAnimeCandidateDescription(item),
                kind = ChoiceRowKind.Checkbox,
                selected = selected,
                onClick = onToggle,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ProfilePreviewCard(
    profile: ProfileCustomization,
    modifier: Modifier = Modifier,
) {
    val identity = remember(profile) {
        profileIdentity(
            profile = profile,
            connectedProvider = null,
            joinedAt = null,
        )
    }
    val accent = Color(profile.accentColor)
    AniContentCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        raised = true,
        contentPadding = PaddingValues(0.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.50f), MaterialTheme.colorScheme.surfaceVariant),
                    ),
                ),
        ) {
            val banner = profilePreviewBannerUrl(profile)
            if (banner != null) {
                RemoteArtwork(
                    url = banner,
                    modifier = Modifier.fillMaxSize(),
                    contentDescription = "Profile banner preview",
                    sizePx = 900 to 320,
                )
            }
        }
        Column(modifier = Modifier.padding(AniSpacingScale.space4)) {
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
                            contentDescription = "Profile avatar preview",
                            sizePx = 192 to 192,
                        )
                    } else {
                        AniBasicEmblem(size = 32.dp)
                    }
                }
                Spacer(Modifier.width(AniSpacingScale.space3))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = identity.displayName,
                        style = AniType.sectionTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    identity.characterStudioLine?.let { line ->
                        Spacer(Modifier.height(AniSpacingScale.space1))
                        Text(
                            text = line,
                            style = AniType.tinyLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.height(AniSpacingScale.space3))
            Text(
                text = profilePreviewBio(profile),
                style = AniType.bodySmall,
                color = if (profile.bio.isBlank()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            identity.favouriteGenresLine?.let { line ->
                Spacer(Modifier.height(AniSpacingScale.space2))
                Text(
                    text = line,
                    style = AniType.tinyLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ProfileStatsPreview(stats: ProfileStats) {
    Column(verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2)) {
        PreviewRow("Completed", stats.totalCompleted.toString())
        PreviewRow("Currently watching", stats.currentlyWatching.toString())
        PreviewRow("Planned", stats.planned.toString())
        PreviewRow("Episodes logged", stats.totalEpisodesWatched.toString())
        PreviewRow("Estimated watch time", ProfileStatsCalculator.formatWatchTime(stats.estimatedWatchMinutes))
        PreviewRow(
            label = "Favourite genres",
            value = if (stats.favouriteGenres.isEmpty()) {
                "None yet"
            } else {
                stats.favouriteGenres.joinToString(", ") { "${it.first} (${it.second})" }
            },
        )
        PreviewRow(
            label = "Busiest year",
            value = stats.mostWatchedYear?.let { "$it  \u00B7  ${stats.mostWatchedYearEpisodes} episodes" } ?: "No history yet",
        )
    }
    Spacer(Modifier.height(AniSpacingScale.space1))
    Text(
        text = "Computed from your library statuses, episode progress and episode history. Watch time assumes 24 minutes per episode.",
        style = AniType.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PreviewRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = AniType.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(AniSpacingScale.space3))
        Text(
            text = value,
            style = AniType.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1.2f),
        )
    }
}
