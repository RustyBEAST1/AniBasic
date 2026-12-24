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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.ActivityItem
import app.anibasic.android.ui.components.ActivitySkeleton
import app.anibasic.android.ui.components.AniBackground
import app.anibasic.android.ui.components.AniCard
import app.anibasic.android.ui.components.AniMetaChip
import app.anibasic.android.ui.components.AniProgressBar
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.AniStatTile
import app.anibasic.android.ui.components.EmptyStateView
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.SectionHeading
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.pressScale
import app.anibasic.android.ui.theme.StatusCompleted
import app.anibasic.android.ui.theme.StatusDropped
import app.anibasic.android.ui.theme.StatusOnHold
import app.anibasic.android.ui.theme.StatusPlanning
import app.anibasic.android.ui.theme.StatusWatching
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.LocalAniWorld

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityScreen(
    onOpenAnime: (Long) -> Unit,
    onOpenLibrary: () -> Unit,
    viewModel: ActivityViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dims = LocalAppDimensions.current
    val stats = state.stats
    val isEmpty = !state.isLoading && stats.librarySize == 0 && !state.hasTimeline

    AniBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = dims.bottomBarClearance + 28.dp),
        ) {
            item(key = "activity_header") {
                AniScreenHeader(
                    title = "Your episode history.",
                    subtitle = "Every number here is derived from episode progress stored on this device.",
                )
            }

            when {
                state.isLoading -> {
                    item(key = "activity_skeleton") {
                        ActivitySkeleton()
                    }
                }

                isEmpty -> {
                    item(key = "activity_empty") {
                        EmptyStateView(
                            title = "No activity yet",
                            message = "Log an episode from your library and your timeline, streak and genre map will grow here.",
                            actionLabel = "Open library",
                            onAction = onOpenLibrary,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }

                else -> {
                    item(key = "overview") {
                        StatsOverviewCard(stats = stats)
                    }

                    if (stats.librarySize > 0) {
                        item(key = "mix") {
                            Column {
                                SectionHeading(
                                    title = "Where your titles sit",
                                    modifier = Modifier.padding(top = 26.dp),
                                )
                                StatusMixCard(stats = stats)
                            }
                        }
                    }

                    if (stats.topGenres.isNotEmpty()) {
                        item(key = "genres") {
                            Column {
                                SectionHeading(
                                    title = "Genres you gravitate to",
                                    modifier = Modifier.padding(top = 26.dp),
                                )
                                GenreCard(stats = stats)
                            }
                        }
                    }

                    if (stats.episodesWatched > 0) {
                        item(key = "months") {
                            Column {
                                SectionHeading(
                                    title = "Last six months",
                                    modifier = Modifier.padding(top = 26.dp),
                                )
                                MonthlyCard(stats = stats)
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
                            modifier = Modifier.padding(top = 26.dp),
                        )
                    }

                    state.days.forEach { day ->
                        item(key = "day_${day.date}") {
                            TimelineDay(
                                day = day,
                                onOpenAnime = onOpenAnime,
                            )
                        }
                    }

                    item(key = "activity_footnote") {
                        Text(
                            text = "Estimated watch time assumes 24 minutes per episode; providers don't expose exact episode lengths here.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp)
                                .padding(top = 24.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsOverviewCard(stats: ActivityStats) {
    val totalMinutes = stats.episodesWatched * stats.estimatedMinutesPerEpisode
    val watchTimeText = when {
        totalMinutes >= 60 -> "${stats.estimatedWatchHours} h"
        totalMinutes > 0 -> "$totalMinutes min"
        else -> "0 h"
    }
    val streakText = when (stats.currentStreakDays) {
        0 -> "—"
        1 -> "1 day"
        else -> "${stats.currentStreakDays} days"
    }

    val overallProgress = if (stats.librarySize > 0) {
        (stats.completed.toFloat() / stats.librarySize.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val percent = (overallProgress * 100f).let { kotlin.math.round(it).toInt() }
    val primary = MaterialTheme.colorScheme.primary
    val world = LocalAniWorld.current
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AniCard(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            elevated = true,
            contentPadding = PaddingValues(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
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
                        val stroke = 11.dp.toPx()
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
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OverviewMetric(
                            value = stats.episodesWatched.toString(),
                            label = "Episodes",
                            modifier = Modifier.weight(1f),
                        )
                        OverviewMetric(
                            value = stats.estimatedWatchHours.toString(),
                            label = "Hours",
                            modifier = Modifier.weight(1f),
                        )
                        OverviewMetric(
                            value = stats.completed.toString(),
                            label = "Completed",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = "≈ $watchTimeText tracked · $streakText streak",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AniStatTile(
                value = stats.watching.toString(),
                label = "Watching",
                modifier = Modifier.weight(1f),
            )
            AniStatTile(
                value = stats.averageRating?.let { formatRating(it) } ?: "—",
                label = "Avg rating",
                modifier = Modifier.weight(1f),
            )
            AniStatTile(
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatusMixCard(stats: ActivityStats) {
    val segments = listOf(
        Triple("Watching", stats.watching, StatusWatching),
        Triple("Completed", stats.completed, StatusCompleted),
        Triple("Planning", stats.planning, StatusPlanning),
        Triple("On hold", stats.onHold, StatusOnHold),
        Triple("Dropped", stats.dropped, StatusDropped),
    ).filter { it.second > 0 }

    if (segments.isEmpty()) return
    AniCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            segments.forEach { (_, count, color) ->
                Box(
                    modifier = Modifier
                        .weight(count.toFloat())
                        .fillMaxHeight()
                        .background(color),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            segments.forEach { (label, count, color) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(color),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "$label  $count",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun GenreCard(stats: ActivityStats) {
    val max = stats.topGenres.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    AniCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(18.dp),
    ) {
        stats.topGenres.forEachIndexed { index, slice ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = slice.genre,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(96.dp),
                )
                AniProgressBar(
                    progress = slice.count.toFloat() / max,
                    modifier = Modifier.weight(1f),
                    color = if (index == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                )
                Text(
                    text = slice.count.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(24.dp),
                    textAlign = TextAlign.End,
                )
            }
            if (index < stats.topGenres.lastIndex) Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun MonthlyCard(stats: ActivityStats) {
    val months = stats.monthlyEpisodes
    val max = months.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    AniCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            months.forEachIndexed { index, slice ->
                val fraction = slice.count.toFloat() / max
                val isLatest = index == months.lastIndex
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = slice.count.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (slice.count > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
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
                                .fillMaxHeight(if (slice.count == 0) 0.04f else fraction.coerceAtLeast(0.12f))
                                .clip(RoundedCornerShape(AniRadius.tiny))
                                .background(
                                    when {
                                        slice.count == 0 -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                        isLatest -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    },
                                ),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = slice.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLatest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun TimelineDay(
    day: ActivityDay,
    onOpenAnime: (Long) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = day.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
            Spacer(Modifier.width(10.dp))
            AniMetaChip(label = "${day.episodes.size} ep")
        }
        Spacer(Modifier.height(6.dp))
        day.episodes.forEach { episode ->
            TimelineRow(
                item = episode,
                dayLabel = day.label,
                onClick = { onOpenAnime(episode.animeId) },
            )
        }
    }
}

@Composable
private fun TimelineRow(
    item: ActivityItem,
    dayLabel: String,
    onClick: () -> Unit,
) {
    val zone = remember { ZoneId.systemDefault() }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()) }
    val timeText = remember(item.watchedAt) {
        Instant.ofEpochMilli(item.watchedAt).atZone(zone).toLocalTime().format(timeFormatter)
    }
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .pressScale(interactionSource, 0.985f)
            .clip(RoundedCornerShape(AniRadius.control))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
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
            AniMetaChip(
                label = "Episode ${item.episodeNumber}${item.totalEpisodes?.let { " / $it" } ?: ""}",
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = item.animeTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = "$dayLabel  ·  $timeText",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
