package app.anibasic.android.ui.screens.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.ActivityItem
import app.anibasic.android.ui.components.ActivitySkeleton
import app.anibasic.android.ui.components.AniBackground
import app.anibasic.android.ui.theme.aniSurface
import app.anibasic.android.ui.components.AniCard
import app.anibasic.android.ui.components.AniDivider
import app.anibasic.android.ui.components.AniProgressBar
import app.anibasic.android.ui.components.EmptyStateView
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.components.statusColor
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.LocalAppDimensions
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
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(top = 14.dp, bottom = dims.bottomBarClearance + 28.dp),
        ) {
            item(key = "activity_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .aniSurface(shape = MaterialTheme.shapes.large, elevated = true)
                        .padding(18.dp),
                ) {
                    Text(
                        text = "ACTIVITY",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.8.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Your watch story.",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Every number here is derived from episode progress stored on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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
                            Column(modifier = Modifier.padding(top = 26.dp)) {
                                SubHeading(eyebrow = "Library mix", title = "Where your titles sit")
                                StatusMixCard(stats = stats)
                            }
                        }
                    }

                    if (stats.topGenres.isNotEmpty()) {
                        item(key = "genres") {
                            Column(modifier = Modifier.padding(top = 26.dp)) {
                                SubHeading(eyebrow = "Taste map", title = "Genres you gravitate to")
                                GenreCard(stats = stats)
                            }
                        }
                    }

                    if (stats.episodesWatched > 0) {
                        item(key = "months") {
                            Column(modifier = Modifier.padding(top = 26.dp)) {
                                SubHeading(eyebrow = "Momentum", title = "Last six months")
                                MonthlyCard(stats = stats)
                            }
                        }
                    }

                    item(key = "timeline_header") {
                        Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp)) {
                            Text(
                                text = "THE TIMELINE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 1.8.sp,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Recently watched",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            if (!state.hasTimeline) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Episodes you log from now on will appear here, newest first.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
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
private fun SubHeading(
    eyebrow: String,
    title: String,
) {
    Column(
        modifier = Modifier.padding(horizontal = 20.dp),
    ) {
        Text(
            text = eyebrow.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 1.8.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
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

    AniCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = MaterialTheme.shapes.large,
        elevated = true,
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "EPISODES LOGGED",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.4.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stats.episodesWatched.toString(),
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = AniDisplay,
                        fontSize = 50.sp,
                        lineHeight = 52.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "EST. WATCH TIME",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.4.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "≈ $watchTimeText",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = AniDisplay,
                        fontSize = 26.sp,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        AniDivider()
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            StatBlock(label = "STREAK", value = streakText)
            StatBlock(label = "COMPLETED", value = stats.completed.toString())
            StatBlock(label = "WATCHING", value = stats.watching.toString(), accent = StatusWatching)
        }
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            StatBlock(label = "PLANNING", value = stats.planning.toString(), accent = StatusPlanning)
            StatBlock(label = "ON HOLD", value = stats.onHold.toString(), accent = StatusOnHold)
            StatBlock(
                label = "AVG RATING",
                value = stats.averageRating?.let { formatRating(it) } ?: "—",
            )
        }
    }
}

@Composable
private fun RowScope.StatBlock(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(modifier = Modifier.weight(1f)) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = AniDisplay,
                fontSize = 24.sp,
                lineHeight = 27.sp,
            ),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.1.sp,
            maxLines = 1,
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
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp),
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
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp),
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
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp),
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
            Text(
                text = "${day.episodes.size} ep",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(58.dp)
                .height(82.dp)
                .clip(RoundedCornerShape(AniRadius.compact))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(AniRadius.compact)),
        ) {
            RemoteArtwork(
                url = item.artworkUrl,
                modifier = Modifier.fillMaxSize(),
                contentDescription = item.animeTitle,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "EPISODE ${item.episodeNumber}${item.totalEpisodes?.let { " / $it" } ?: ""}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.4.sp,
            )
            Spacer(Modifier.height(3.dp))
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
