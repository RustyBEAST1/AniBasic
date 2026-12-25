package app.anibasic.android.ui.screens.profile

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.ProfileCustomization
import app.anibasic.android.domain.model.ProfileStats
import app.anibasic.android.domain.model.ThemeMode
import app.anibasic.android.domain.phase3.ProfileStatsCalculator
import app.anibasic.android.ui.components.AccentColorPicker
import app.anibasic.android.ui.components.AniBackground
import app.anibasic.android.ui.theme.aniSurface
import app.anibasic.android.ui.components.ProfileSkeleton
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.components.AniBasicEmblem
import app.anibasic.android.ui.components.AniCard
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniPill
import app.anibasic.android.ui.components.AniPrimaryButton
import app.anibasic.android.ui.components.Phase3NoticeCard
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.phase3FieldColors
import app.anibasic.android.ui.screens.settings.SectionLabel
import app.anibasic.android.ui.screens.settings.SettingsCard
import app.anibasic.android.ui.screens.settings.ToggleRow
import app.anibasic.android.ui.theme.LocalAppDimensions

/**
 * Profile customisation: avatar, banner, display name, bio, favourite anime/genres/character/studio,
 * accent colour, theme preference and visibility flags, with a live preview and real stored stats.
 * Everything is local; there is no profile sharing service and no account secret is involved.
 */
@Composable
fun ProfileCustomizeScreen(
    onBack: () -> Unit,
    viewModel: ProfileCustomizeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dims = LocalAppDimensions.current
    val profile = state.profile

    AniBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(top = 10.dp, bottom = dims.bottomBarClearance + 44.dp),
        ) {
            item(key = "pc_top") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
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
                            text = "PROFILE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.8.sp,
                        )
                        Text(
                            text = "Edit profile",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }

            item(key = "pc_intro") {
                Text(
                    text = "Your profile lives on this device. It never includes sign-in tokens or email addresses, and nothing is uploaded from this screen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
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
                        label = "PROFILE",
                        text = message,
                        onDismiss = { viewModel.dismissMessage() },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }
            }

            item(key = "pc_preview") {
                ProfilePreviewCard(
                    profile = profile,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
            }

            item(key = "pc_identity") {
                Column {
                    SectionLabel("Identity")
                    SettingsCard {
                        OutlinedTextField(
                            value = profile.displayName,
                            onValueChange = { viewModel.setDisplayName(it) },
                            label = { Text("Display name") },
                            singleLine = true,
                            colors = phase3FieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = profile.bio,
                            onValueChange = { viewModel.setBio(it) },
                            label = { Text("Bio") },
                            minLines = 2,
                            maxLines = 4,
                            colors = phase3FieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${profile.bio.length} / ${ProfileCustomizeViewModel.MAX_BIO} characters",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = profile.avatarUrl.orEmpty(),
                            onValueChange = { viewModel.setAvatarUrl(it) },
                            label = { Text("Avatar image URL (optional)") },
                            placeholder = { Text("https://...") },
                            singleLine = true,
                            colors = phase3FieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = profile.bannerUrl.orEmpty(),
                            onValueChange = { viewModel.setBannerUrl(it) },
                            label = { Text("Banner image URL (optional)") },
                            placeholder = { Text("https://...") },
                            singleLine = true,
                            colors = phase3FieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Images load from https:// links only. Leave a field blank for the default emblem and ink banner.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "pc_anime") {
                Column {
                    SectionLabel("Favourite anime")
                    SettingsCard {
                        Text(
                            text = "${profile.favouriteAnimeIds.size} of ${ProfileCustomizeViewModel.MAX_FAVOURITE_ANIME} featured from your library",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        if (state.animeCandidates.isEmpty()) {
                            Text(
                                text = "Nothing available yet. Track a few titles and they will appear here - favourites are listed first.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            state.animeCandidates.forEachIndexed { index, item ->
                                val selected = item.anime.id in profile.favouriteAnimeIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(AniRadius.compact))
                                        .clickable { viewModel.toggleFavouriteAnime(item.anime.id) }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RemoteArtwork(
                                        url = item.anime.posterImage ?: item.anime.coverImage,
                                        modifier = Modifier
                                            .size(width = 36.dp, height = 50.dp)
                                            .clip(RoundedCornerShape(7.dp)),
                                        contentDescription = null,
                                        sizePx = 108 to 150,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.anime.preferredTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (item.entry.isFavourite) "Library favourite  \u00B7  ${item.entry.status.label}" else item.entry.status.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    AniPill(
                                        label = if (selected) "Featured" else "Pick",
                                        selected = selected,
                                        onClick = { viewModel.toggleFavouriteAnime(item.anime.id) },
                                    )
                                }
                                if (index < state.animeCandidates.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(MaterialTheme.colorScheme.outlineVariant),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "pc_genres") {
                Column {
                    SectionLabel("Favourite genres")
                    SettingsCard {
                        if (state.genreOptions.isEmpty()) {
                            Text(
                                text = "Genres from your library will appear here once you track a few titles.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Text(
                                text = "${profile.favouriteGenres.size} of ${ProfileCustomizeViewModel.MAX_FAVOURITE_GENRES} chosen - ordered by how many tracked titles carry each genre",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.genreOptions.forEach { option ->
                                    AniPill(
                                        label = "${option.name}  \u00B7  ${option.count}",
                                        selected = option.name in profile.favouriteGenres,
                                        onClick = { viewModel.toggleFavouriteGenre(option.name) },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "pc_character") {
                Column {
                    SectionLabel("Favourite character and studio")
                    SettingsCard {
                        OutlinedTextField(
                            value = profile.favouriteCharacter,
                            onValueChange = { viewModel.setFavouriteCharacter(it) },
                            label = { Text("Favourite character") },
                            singleLine = true,
                            colors = phase3FieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = profile.favouriteStudio,
                            onValueChange = { viewModel.setFavouriteStudio(it) },
                            label = { Text("Favourite studio") },
                            singleLine = true,
                            colors = phase3FieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Free text shown on your profile header.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "pc_accent") {
                Column {
                    SectionLabel("Accent and theme preference")
                    SettingsCard {
                        AccentColorPicker(
                            selected = profile.accentColor,
                            onSelect = { viewModel.setAccentColor(it) },
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                AniPill(
                                    label = when (mode) {
                                        ThemeMode.SYSTEM -> "System"
                                        ThemeMode.LIGHT -> "Light"
                                        ThemeMode.DARK -> "Dark"
                                    },
                                    selected = profile.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Both are saved with your profile and shown in the preview above. The interface colours and dark/light theme used by the rest of AniBasic are still controlled from Appearance, so these two choices are not applied app-wide yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "pc_stats") {
                Column {
                    SectionLabel("Your stats, from stored data")
                    SettingsCard {
                        ProfileStatsPreview(stats = state.stats)
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant),
                        )
                        ToggleRow(
                            title = "Show stats on profile",
                            description = "Controls whether the stats cards appear on your Profile tab.",
                            checked = profile.showStats,
                            onCheckedChange = { viewModel.setShowStats(it) },
                        )
                        ToggleRow(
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
                    SectionLabel("Visibility")
                    SettingsCard {
                        ToggleRow(
                            title = "Public profile",
                            description = "Marks the profile as public. AniBasic has no online profile or sharing service yet, so this flag is stored on this device and nothing is published.",
                            checked = profile.isPublic,
                            onCheckedChange = { viewModel.setPublic(it) },
                        )
                    }
                }
            }

            item(key = "pc_save") {
                Column(modifier = Modifier.padding(horizontal = 20.dp).padding(top = 22.dp)) {
                    AniPrimaryButton(
                        text = "Save profile",
                        onClick = { viewModel.save() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Theme preference is stored with the profile; the active app theme is still the one chosen in Appearance.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun ProfilePreviewCard(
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
                .height(132.dp)
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.55f), MaterialTheme.colorScheme.surfaceVariant),
                    ),
                ),
        ) {
            val banner = profile.bannerUrl?.trim().orEmpty()
            if (banner.startsWith("https://")) {
                RemoteArtwork(
                    url = banner,
                    modifier = Modifier.fillMaxSize(),
                    contentDescription = "Profile banner preview",
                    sizePx = 900 to 320,
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accent),
            )
        }
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    val avatar = profile.avatarUrl?.trim().orEmpty()
                    if (avatar.startsWith("https://")) {
                        RemoteArtwork(
                            url = avatar,
                            modifier = Modifier.fillMaxSize(),
                            contentDescription = "Profile avatar preview",
                            sizePx = 192 to 192,
                        )
                    } else {
                        AniBasicEmblem(size = 34.dp)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.displayName.trim().ifBlank { "Your display name" },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val tags = listOfNotNull(
                        profile.favouriteCharacter.trim().takeIf { it.isNotEmpty() }?.let { "Character: $it" },
                        profile.favouriteStudio.trim().takeIf { it.isNotEmpty() }?.let { "Studio: $it" },
                    ).joinToString("  \u00B7  ")
                    if (tags.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tags,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = profile.bio.trim().ifBlank { "No bio yet. Tell people what you are watching." },
                style = MaterialTheme.typography.bodyMedium,
                color = if (profile.bio.isBlank()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            if (profile.favouriteGenres.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "FAVOURITE GENRES",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.5.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = profile.favouriteGenres.joinToString("  \u00B7  "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun ProfileStatsPreview(stats: ProfileStats) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PreviewRow("Completed", stats.totalCompleted.toString())
        PreviewRow("Currently watching", stats.currentlyWatching.toString())
        PreviewRow("Planned", stats.planned.toString())
        PreviewRow("Episodes watched", stats.totalEpisodesWatched.toString())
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
            label = "Most-watched year",
            value = stats.mostWatchedYear?.let { "$it  \u00B7  ${stats.mostWatchedYearEpisodes} episodes" } ?: "No history yet",
        )
    }
    Spacer(Modifier.height(4.dp))
    Text(
        text = "Computed from your library statuses, episode progress and watch history. Watch time assumes 24 minutes per episode.",
        style = MaterialTheme.typography.bodySmall,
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
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1.2f),
        )
    }
}
