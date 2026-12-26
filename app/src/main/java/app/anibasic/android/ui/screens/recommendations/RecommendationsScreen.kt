package app.anibasic.android.ui.screens.recommendations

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.RecommendationFeedbackAction
import app.anibasic.android.ui.components.AniActionPill
import app.anibasic.android.ui.components.AniContentCard
import app.anibasic.android.ui.components.AniEmptyState
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.Phase3NoticeCard
import app.anibasic.android.ui.components.RatingBadge
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.SectionHeading
import app.anibasic.android.ui.theme.AniLayout
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.LocalAniInsets
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.pressScale

/**
 * Smart Recommendations screen (Gilded Night, Phase 3M). Every section is computed on the device
 * by RecommendationEngine from the real library plus the selected provider's catalog, and each
 * pick carries its reason. Recommendation cards are solid content surfaces; feedback and library
 * actions are imperative action pills grouped in wrapping rows.
 */
@Composable
fun RecommendationsScreen(
    onBack: () -> Unit,
    onOpenAnime: (Long) -> Unit,
    viewModel: RecommendationsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    AniScreenScaffold {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = AniSpacingScale.space1,
                bottom = LocalAniInsets.current.contentBottom,
            ),
        ) {
            item(key = RECOMMENDATIONS_KEY_TOP) {
                AniScreenHeader(
                    title = RECOMMENDATIONS_TITLE,
                    onBack = onBack,
                    subtitle = recommendationsSubtitle(state.provider),
                    trailing = {
                        RecommendationsRefreshControl(
                            isRefreshing = state.isRefreshing,
                            onRefresh = viewModel::refresh,
                        )
                    },
                )
            }

            if (state.isLoading) {
                item(key = RECOMMENDATIONS_KEY_LOADING) {
                    RecommendationsSkeleton()
                }
                return@LazyColumn
            }

            // A picker-scoped error or operation must never also appear behind the open dialog.
            val pickerOpen = state.pendingCollectionAnime != null
            state.message?.takeIf { !pickerOpen }?.let { message ->
                item(key = RECOMMENDATIONS_KEY_MESSAGE) {
                    Phase3NoticeCard(
                        label = recommendationNoticeLabel(state.fromCache),
                        text = message,
                        modifier = Modifier
                            .padding(horizontal = AniLayout.screenHorizontal)
                            .padding(top = AniSpacingScale.space2),
                    )
                }
            }

            if (state.librarySize == 0 && state.sections.isNotEmpty()) {
                item(key = RECOMMENDATIONS_KEY_HINT) {
                    Phase3NoticeCard(
                        label = RECOMMENDATIONS_EMPTY_LIBRARY_TITLE,
                        text = emptyLibraryHint(),
                        modifier = Modifier
                            .padding(horizontal = AniLayout.screenHorizontal)
                            .padding(top = AniSpacingScale.space2),
                    )
                }
            }

            if (state.isEmpty) {
                item(key = RECOMMENDATIONS_KEY_EMPTY) {
                    val actionLabel = emptyStateActionLabel(state.isRefreshing)
                    AniEmptyState(
                        icon = Icons.Rounded.Lightbulb,
                        title = RECOMMENDATIONS_EMPTY_TITLE,
                        message = emptyRecommendationsMessage(state.provider, state.isRefreshing),
                        modifier = Modifier
                            .padding(horizontal = AniLayout.screenHorizontal)
                            .padding(top = AniSpacingScale.space5),
                        actionLabel = actionLabel,
                        onAction = if (actionLabel != null) ({ viewModel.refresh() }) else null,
                    )
                }
            }

            state.sections.forEach { sectionUi ->
                item(key = sectionHeaderKey(sectionUi.section)) {
                    SectionHeading(
                        title = sectionUi.section.title,
                        subtitle = sectionUi.section.subtitle,
                        modifier = Modifier.padding(top = AniSpacingScale.space5),
                    )
                }
                items(
                    items = sectionUi.items,
                    key = { card -> recommendationItemKey(sectionUi.section, card.anime.id) },
                ) { card ->
                    RecommendationRow(
                        card = card,
                        reaction = state.feedback[card.anime.id],
                        onOpen = { onOpenAnime(card.anime.id) },
                        onReact = { action -> viewModel.setFeedback(card.anime.id, action) },
                        onAddToPlanned = { viewModel.addToPlanned(card.anime) },
                        onAddToCollection = { viewModel.requestAddToCollection(card.anime) },
                        modifier = Modifier.padding(
                            horizontal = AniLayout.screenHorizontal,
                            vertical = AniSpacingScale.space1,
                        ),
                    )
                }
            }
        }
    }

    val pending = state.pendingCollectionAnime
    if (pending != null) {
        RecommendationCollectionPickerDialog(
            pending = pending,
            collections = state.collections,
            error = state.pickerError,
            onDismiss = viewModel::dismissCollectionPicker,
            onSelectCollection = { collectionId -> viewModel.addToCollection(collectionId) },
            onRetry = viewModel::retryAddToCollection,
        )
    }
}

/**
 * Header refresh entry point. While a refresh is actually in flight it becomes a non-clickable
 * 48dp disabled button with a spinner so the busy state is visible and duplicate taps are
 * impossible; it has no click handler at all in that state.
 */
@Composable
private fun RecommendationsRefreshControl(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val control = refreshControlPresentation(isRefreshing)
    if (!control.busy) {
        AniIconButton(
            icon = Icons.Rounded.Refresh,
            contentDescription = control.contentDescription,
            onClick = onRefresh,
            modifier = modifier,
            enabled = control.enabled,
        )
        return
    }
    val shape = CircleShape
    val outline = MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier = modifier
            .size(AniLayout.touchTargetMin)
            .clearAndSetSemantics {
                role = Role.Button
                contentDescription = control.contentDescription
                disabled()
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(shape)
                .background(LocalAniSurfaces.current.contentSurfaceRaised, shape)
                .border(1.dp, outline, shape),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.dp,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
    AniContentCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(AniSpacingScale.space3),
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
                    onClickLabel = "Open ${anime.preferredTitle}",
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
                            .padding(AniSpacingScale.space1),
                    )
                }
            }
            Spacer(Modifier.width(AniSpacingScale.space3))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = anime.preferredTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = recommendationMetaLine(anime)
                if (meta.isNotBlank()) {
                    Spacer(Modifier.height(AniSpacingScale.space1))
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(AniSpacingScale.space2))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(15.dp),
                    )
                    Spacer(Modifier.width(AniSpacingScale.space2))
                    Text(
                        text = card.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Spacer(Modifier.height(AniSpacingScale.space3))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
        ) {
            feedbackActions(reaction).forEach { item ->
                AniActionPill(
                    label = item.label,
                    onClick = { onReact(item.action) },
                )
            }
        }
        Spacer(Modifier.height(AniSpacingScale.space2))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
        ) {
            AniActionPill(
                label = "Add to Planned",
                onClick = onAddToPlanned,
            )
            AniActionPill(
                label = "Add to collection",
                onClick = onAddToCollection,
            )
        }
    }
}
