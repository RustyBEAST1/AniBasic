package app.anibasic.android.ui.screens.recommendations

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.RecommendationFeedbackAction
import app.anibasic.android.domain.model.RecommendationSection
import app.anibasic.android.ui.components.AniBackground
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.components.ListRowsSkeleton
import app.anibasic.android.ui.components.AniCard
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniPill
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.EmptyStateView
import app.anibasic.android.ui.components.RatingBadge
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.SectionHeading
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.components.metaLine
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.aniSurface
import app.anibasic.android.ui.theme.pressScale

/**
 * Smart Recommendations screen. Every section is computed on the device by RecommendationEngine
 * from the real library plus the selected provider's catalog, and each pick carries its reason.
 */
@Composable
fun RecommendationsScreen(
    onBack: () -> Unit,
    onOpenAnime: (Long) -> Unit,
    viewModel: RecommendationsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dims = LocalAppDimensions.current

    AniBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = dims.bottomBarClearance + 28.dp),
        ) {
            item(key = "rec_top") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .aniSurface(shape = MaterialTheme.shapes.large, elevated = true)
                        .padding(start = 8.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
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
                            text = "FOR YOU",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.8.sp,
                        )
                    },
                )
            }

            if (state.isLoading) {
                item(key = "rec_loading") {
                    ListRowsSkeleton(rows = 4, rowHeight = 100.dp, contentPadding = PaddingValues(vertical = 4.dp))
                }
                return@LazyColumn
            }

            state.message?.let { message ->
                item(key = "rec_message") {
                    AniCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 8.dp),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Text(
                            text = if (state.fromCache) "Cached picks" else "Recommendation notes",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() },
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            if (state.librarySize == 0 && state.sections.isNotEmpty()) {
                item(key = "rec_hint") {
                    AniCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 8.dp),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Text(
                            text = "Your library is empty",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() },
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = "With nothing tracked, picks come only from what is airing or well rated in the provider catalog. Add a few titles to your library to unlock Because You Watched, Similar Anime and favourite-genre picks.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (state.isEmpty) {
                item(key = "rec_empty") {
                    Column(modifier = Modifier.padding(top = 20.dp)) {
                        EmptyStateView(
                            title = "No picks yet",
                            message = "Nothing in the ${state.provider.displayName} catalog matched your library without repeating something you already track. Refresh after the catalog or your library changes.",
                            actionLabel = "Refresh",
                            onAction = { viewModel.refresh() },
                        )
                    }
                }
            }

            state.sections.forEach { sectionUi ->
                item(key = "rec_head_${sectionUi.section.name}") {
                    SectionHeading(
                        title = sectionUi.section.title,
                        subtitle = sectionUi.section.subtitle,
                        modifier = Modifier.padding(top = 20.dp),
                    )
                }
                items(
                    items = sectionUi.items,
                    key = { "rec_${sectionUi.section.name}_${it.anime.id}" },
                ) { card ->
                    RecommendationRow(
                        card = card,
                        reaction = state.feedback[card.anime.id],
                        onOpen = { onOpenAnime(card.anime.id) },
                        onReact = { action -> viewModel.setFeedback(card.anime.id, action) },
                        onAddToPlanned = { viewModel.addToPlanned(card.anime) },
                        onAddToCollection = { viewModel.requestAddToCollection(card.anime) },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }

    val pending = state.pendingCollectionAnime
    if (pending != null) {
        AlertDialog(
            shape = MaterialTheme.shapes.extraLarge,
            onDismissRequest = { viewModel.dismissCollectionPicker() },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = "Add to collection",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Column {
                    Text(
                        text = "Choose a collection for ${pending.preferredTitle}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    state.collections.forEach { collection ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(AniRadius.compact))
                                .clickable { viewModel.addToCollection(collection.id) }
                                .padding(vertical = 10.dp),
                        ) {
                            Text(
                                text = collection.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${collection.items.size} title${if (collection.items.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissCollectionPicker() }) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
    }
}

@Composable
private fun RecommendationRow(
    card: RecommendationCard,
    reaction: RecommendationFeedbackAction?,
    onOpen: () -> Unit,
    onReact: (RecommendationFeedbackAction) -> Unit,
    onAddToPlanned: () -> Unit,
    onAddToCollection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val anime = card.anime
    val interactionSource = remember { MutableInteractionSource() }
    AniCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pressScale(interactionSource, 0.985f)
                .clip(RoundedCornerShape(AniRadius.compact))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onOpen,
                ),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 76.dp, height = 108.dp)
                    .clip(RoundedCornerShape(AniRadius.control)),
            ) {
                RemoteArtwork(
                    url = anime.posterImage ?: anime.coverImage,
                    modifier = Modifier.fillMaxSize(),
                    contentDescription = "${anime.preferredTitle} poster",
                    sizePx = 228 to 324,
                )
                anime.averageRating?.let { rating ->
                    RatingBadge(
                        rating = rating,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(4.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = anime.preferredTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                val meta = listOfNotNull(
                    anime.metaLine().takeIf { it.isNotBlank() },
                    anime.averageRating?.let { "${formatRating(it)}/10" },
                ).joinToString("  \u00B7  ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aniSurface(
                            shape = RoundedCornerShape(AniRadius.compact),
                            floating = false,
                            shadow = false,
                        )
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = card.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AniPill(
                label = "Like",
                selected = reaction == RecommendationFeedbackAction.LIKE,
                onClick = { onReact(RecommendationFeedbackAction.LIKE) },
            )
            AniPill(
                label = "Dislike",
                selected = reaction == RecommendationFeedbackAction.DISLIKE,
                onClick = { onReact(RecommendationFeedbackAction.DISLIKE) },
            )
            AniPill(
                label = "Hide",
                selected = reaction == RecommendationFeedbackAction.HIDE,
                onClick = { onReact(RecommendationFeedbackAction.HIDE) },
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AniPill(
                label = "Add to Planned",
                selected = false,
                onClick = onAddToPlanned,
            )
            AniPill(
                label = "Add to collection",
                selected = false,
                onClick = onAddToCollection,
            )
        }
    }
}
