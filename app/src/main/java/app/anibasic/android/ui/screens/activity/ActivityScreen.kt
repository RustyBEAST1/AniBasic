package app.anibasic.android.ui.screens.activity

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.ui.components.AniContentCard
import app.anibasic.android.ui.components.AniEmptyState
import app.anibasic.android.ui.components.AniProgressBar
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.SectionHeading
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.LocalAniInsets
import app.anibasic.android.ui.theme.LocalAniWorld
import app.anibasic.android.ui.theme.LocalAppSpacing
import app.anibasic.android.ui.theme.StatusCompleted
import app.anibasic.android.ui.theme.StatusDropped
import app.anibasic.android.ui.theme.StatusOnHold
import app.anibasic.android.ui.theme.StatusPlanning
import app.anibasic.android.ui.theme.StatusWatching
import app.anibasic.android.ui.theme.pressScale

/**
 * Activity - Gilded Night viewing history: solid overview/stat cards, status mix, genre and
 * monthly bars, and a lazily flattened day-grouped timeline. All data comes from
 * ActivityViewModel; this screen only renders real state and forwards onOpenAnime/onOpenLibrary.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityScreen(
    onOpenAnime: (Long) -> Unit,
    onOpenLibrary: () -> Unit,
    viewModel: ActivityViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val stats = state.stats
    val spacing = LocalAppSpacing.current
    val horizontal = spacing.screenHorizontal
    val isEmpty = !state.isLoading && stats.librarySize == 0 && !state.hasTimeline
    val timeline = remember(state.days) { buildActivityTimelineEntries(state.days) }

    AniScreenScaffold {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 4.dp,
                bottom = LocalAniInsets.current.contentBottom,
            ),
        ) {
            item(key = "activity_header") {
                AniScreenHeader(
                    title = ACTIVITY_TITLE,
                    subtitle = ACTIVITY_SUBTITLE,
                )
            }

            when {
                state.isLoading -> {
                    item(key = "activity_skeleton") {
                        ActivityLoadingSkeleton()
                    }
                }

                isEmpty -> {
                    item(key = "activity_empty") {
                        AniEmptyState(
                            icon = Icons.Rounded.History,
                            title = ACTIVITY_EMPTY_TITLE,
                            message = ACTIVITY_EMPTY_MESSAGE,
                            actionLabel = ACTIVITY_EMPTY_ACTION,
                            onAction = onOpenLibrary,
                            modifier = Modifier.padding(horizontal = horizontal),
                        )
                    }
                }

                else -> {
                    item(key = "overview") {
                        StatsOverviewCard(
                            stats = stats,
                            modifier = Modifier.padding(horizontal = horizontal),
                        )
                    }

                    if (stats.librarySize > 0) {
                        item(key = "mix") {
                            Column {
                                SectionHeading(
                                    title = "Where your titles sit",
                                    modifier = Modifier.padding(top = spacing.sectionGap),
                                )
                                StatusMixCard(
                                    stats = stats,
                                    modifier = Modifier.padding(horizontal = horizontal),
                                )
                            }
                        }
                    }

                    if (stats.topGenres.isNotEmpty()) {
                        item(key = "genres") {
                            Column {
                                SectionHeading(
                                    title = "Genres you gravitate to",
                                    modifier = Modifier.padding(top = spacing.sectionGap),
                                )
                                GenreCard(
                                    stats = stats,
                                    modifier = Modifier.padding(horizontal = horizontal),
                                )
                            }
                        }
                    }

                    if (stats.episodesWatched > 0) {
                        item(key = "months") {
                            Column {
                                SectionHeading(
                                    title = "Last six months",
                                    modifier = Modifier.padding(top = spacing.sectionGap),
                                )
                                MonthlyCard(
                                    stats = stats,
                                    modifier = Modifier.padding(horizontal = horizontal),
                                )
                            }
                        }
                    }

                    item(key = "timeline_header") {
                        SectionHeading(
                            title = "Recently logged",
                            subtitle = if (!state.hasTimeline) {
                                "Episodes you log from now on will appear here, newest first."
                            } else {
                                null
                            },
                            modifier = Modifier.padding(top = spacing.sectionGap),
                        )
                    }

                    items(
                        items = timeline,
                        key = { entry -> entry.key },
                    ) { entry ->
                        when (entry) {
                            is ActivityTimelineEntry.DayHeader -> TimelineDayHeader(
                                entry = entry,
                                modifier = Modifier.padding(horizontal = horizontal),
                            )

                            is ActivityTimelineEntry.Episode -> TimelineRow(
                                entry = entry,
                                onClick = { onOpenAnime(entry.item.animeId) },
                                modifier = Modifier.padding(horizontal = horizontal),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsOverviewCard(
    stats: ActivityStats,
    modifier: Modifier = Modifier,
) {
    val totalMinutes = stats.episodesWatched * stats.estimatedMinutesPerEpisode
    val watchTimeText = activityWatchTimeText(totalMinutes)
    val streakText = activityStreakText(stats.currentStreakDays)
    val overallProgress = activityCompletionFraction(stats.completed, stats.librarySize)
    val percent = activityCompletionPercent(overallProgress)
    val metrics = activityOverviewMetrics(stats)
    val primary = MaterialTheme.colorScheme.primary
    val world = LocalAniWorld.current
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AniContentCard(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            raised = true,
            contentPadding = PaddingValues(AniSpacingScale.space4),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space4),
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .semantics {
                            contentDescription = "Overall completion $percent percent"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 10.dp.toPx()
                        val inset = stroke / 2f
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        val topLeft = Offset(inset, inset)
                        drawArc(
                            color = track,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                        if (overallProgress > 0f) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(primary, world.accentSecondary, primary),
                                    center = center,
                                ),
                                startAngle = -90f,
                                sweepAngle = 360f * overallProgress,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$percent%",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = AniDisplay,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Overall",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space3),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space3)) {
                        metrics.forEach { metric ->
                            OverviewMetric(
                                value = metric.value,
                                label = metric.label,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = activityOverviewSummary(watchTimeText, streakText),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = activityEstimateNote(stats.estimatedMinutesPerEpisode),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ActivityMetricTile(
                value = stats.watching.toString(),
                label = "Watching",
                modifier = Modifier.weight(1f),
            )
            ActivityMetricTile(
                value = stats.averageRating?.let { formatRating(it) } ?: "\u2014",
                label = "Avg rating",
                modifier = Modifier.weight(1f),
            )
            ActivityMetricTile(
                value = stats.currentStreakDays.toString(),
                label = "Day streak",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun OverviewMetric(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = AniDisplay),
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
private fun ActivityMetricTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    AniContentCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        raised = false,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = AniDisplay),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatusMixCard(
    stats: ActivityStats,
    modifier: Modifier = Modifier,
) {
    val slices = activityStatusSlices(stats)
    if (slices.isEmpty()) return
    val colors = mapOf(
        "Watching" to StatusWatching,
        "Completed" to StatusCompleted,
        "Planning" to StatusPlanning,
        "On hold" to StatusOnHold,
        "Dropped" to StatusDropped,
    )
    AniContentCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        raised = false,
        contentPadding = PaddingValues(AniSpacingScale.space4),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            slices.forEach { slice ->
                Box(
                    modifier = Modifier
                        .weight(slice.count.toFloat())
                        .fillMaxHeight()
                        .background(colors[slice.label] ?: MaterialTheme.colorScheme.primary),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space4),
            verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
        ) {
            slices.forEach { slice ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(colors[slice.label] ?: MaterialTheme.colorScheme.primary),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "${slice.label}  ${slice.count}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun GenreCard(
    stats: ActivityStats,
    modifier: Modifier = Modifier,
) {
    val bars = activityGenreBars(stats)
    if (bars.isEmpty()) return
    AniContentCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        raised = false,
        contentPadding = PaddingValues(AniSpacingScale.space4),
    ) {
        bars.forEachIndexed { index, bar ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space3),
            ) {
                Text(
                    text = bar.genre,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(96.dp),
                )
                AniProgressBar(
                    progress = bar.fraction,
                    modifier = Modifier.weight(1f),
                    color = if (bar.isLeading) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    },
                )
                Text(
                    text = bar.count.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(24.dp),
                    textAlign = TextAlign.End,
                )
            }
            if (index < bars.lastIndex) Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MonthlyCard(
    stats: ActivityStats,
    modifier: Modifier = Modifier,
) {
    val bars = activityMonthBars(stats)
    if (bars.isEmpty()) return
    AniContentCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        raised = false,
        contentPadding = PaddingValues(horizontal = AniSpacingScale.space4, vertical = AniSpacingScale.space4),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
        ) {
            bars.forEach { bar ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = bar.count.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (bar.count > 0) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .height(64.dp)
                            .fillMaxWidth(0.5f),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(if (bar.count == 0) 0.04f else bar.fraction)
                                .clip(RoundedCornerShape(AniRadius.tiny))
                                .background(
                                    when {
                                        bar.count == 0 -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                        bar.isLatest -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    },
                                ),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = bar.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (bar.isLatest) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Episodes with a recorded timestamp, by calendar month.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TimelineDayHeader(
    entry: ActivityTimelineEntry.DayHeader,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = AniSpacingScale.space4, bottom = AniSpacingScale.space1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = entry.label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = activityDayCountLabel(entry.episodeCount),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TimelineRow(
    entry: ActivityTimelineEntry.Episode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val item = entry.item
    val interactionSource = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.medium
    AniContentCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .pressScale(interactionSource, 0.985f)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = "Open ${item.animeTitle}",
                onClick = onClick,
            ),
        shape = shape,
        raised = false,
        contentPadding = PaddingValues(AniSpacingScale.space3),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AniSpacingScale.space3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(58.dp)
                    .height(82.dp)
                    .clip(RoundedCornerShape(AniRadius.control))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                RemoteArtwork(
                    url = item.artworkUrl,
                    modifier = Modifier.fillMaxSize(),
                    contentDescription = item.animeTitle,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activityEpisodeLabel(item),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.animeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${entry.dayLabel}  \u00B7  ${entry.timeText}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
