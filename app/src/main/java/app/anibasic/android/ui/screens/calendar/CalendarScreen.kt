package app.anibasic.android.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.phase3.CalendarEvent
import app.anibasic.android.domain.phase3.CalendarPlanner
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.ui.components.AniCard
import app.anibasic.android.ui.components.AniMetaChip
import app.anibasic.android.ui.components.AniPill
import app.anibasic.android.ui.components.AppBackground
import app.anibasic.android.ui.components.CalendarSkeleton
import app.anibasic.android.ui.components.EmptyState
import app.anibasic.android.ui.components.GlassIconButton
import app.anibasic.android.ui.components.RatingBadge
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.ScreenHeader
import app.anibasic.android.ui.components.SectionHeading
import app.anibasic.android.ui.components.SkeletonBone
import app.anibasic.android.ui.components.StatusPill
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.pressScale
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Release Calendar - Month, Week and Upcoming views of verified airing times for titles in
 * Watching. All timestamps are converted from epoch seconds to the device's local time zone by
 * CalendarPlanner; titles without a provider schedule are shown as unavailable, never estimated.
 */
@Composable
fun CalendarScreen(
    onOpenAnime: (Long) -> Unit,
    onOpenNotifications: () -> Unit = {},
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dims = LocalAppDimensions.current
    val zone = remember { ZoneId.systemDefault() }
    val today = state.today

    // Tick the clock only while a countdown is on screen so countdowns stay truthful.
    val nowMillis by produceState(
        initialValue = System.currentTimeMillis(),
        key1 = state.nextEvent?.let { it.anime.id to it.episode },
    ) {
        value = System.currentTimeMillis()
        if (state.nextEvent != null) {
            while (true) {
                delay(15_000L)
                value = System.currentTimeMillis()
            }
        }
    }

    AppBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = dims.bottomBarClearance + 28.dp),
        ) {
            item(key = "cal_header") {
                ScreenHeader(
                    title = "Release Calendar",
                    subtitle = "New episodes for titles in Watching, shown in your local time (${zone.id}).",
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GlassIconButton(
                                icon = Icons.Rounded.Notifications,
                                contentDescription = "Notification settings",
                                onClick = onOpenNotifications,
                            )
                            GlassIconButton(
                                icon = Icons.Rounded.Refresh,
                                contentDescription = "Refresh release schedule",
                                onClick = { viewModel.refresh() },
                            )
                        }
                    },
                )
            }

            if (state.isLoading) {
                item(key = "cal_loading") {
                    CalendarSkeleton(modifier = Modifier.padding(top = 8.dp))
                }
                return@LazyColumn
            }

            if (state.watchingCount == 0) {
                item(key = "cal_empty") {
                    EmptyState(
                        title = "Nothing airing yet",
                        message = "Move an anime to Watching and its release schedule will appear here. Only real provider timestamps are shown - nothing is estimated.",
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
                return@LazyColumn
            }

            if (state.nextEvent != null) {
                item(key = "cal_next") {
                    NextEpisodeCard(
                        event = state.nextEvent!!,
                        nowMillis = nowMillis,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }

            item(key = "cal_modes") {
                Column(modifier = Modifier.padding(top = 20.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CalendarMode.entries.forEach { entry ->
                            AniPill(
                                label = entry.label,
                                selected = state.mode == entry,
                                onClick = { viewModel.setMode(entry) },
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        if (state.isRefreshing) {
                            SkeletonBone(
                                modifier = Modifier.width(60.dp).height(12.dp),
                                shape = AniShapes.pill,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (state.seasons.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item(key = "season_all") {
                                AniPill(
                                    label = "All seasons",
                                    selected = state.seasonFilter == null,
                                    onClick = { viewModel.selectSeason(null) },
                                )
                            }
                            items(state.seasons, key = { "season_${it.name}" }) { season ->
                                AniPill(
                                    label = season.label,
                                    selected = state.seasonFilter == season,
                                    onClick = { viewModel.selectSeason(season) },
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item(key = "filter_all") {
                            AniPill(
                                label = "All titles",
                                selected = state.selectedAnimeId == null,
                                onClick = { viewModel.selectAnime(null) },
                            )
                        }
                        items(state.filters, key = { "filter_${it.animeId}" }) { filter ->
                            AniPill(
                                label = filter.title,
                                selected = state.selectedAnimeId == filter.animeId,
                                onClick = { viewModel.selectAnime(filter.animeId) },
                            )
                        }
                    }
                }
            }

            state.message?.let { message ->
                item(key = "cal_message") {
                    AniCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 14.dp),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Text(
                            text = "Schedule status",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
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

            when (state.mode) {
                CalendarMode.MONTH -> {
                    item(key = "cal_month_grid") {
                        MonthGrid(
                            state = state,
                            onPrevious = { viewModel.showPreviousMonth() },
                            onNext = { viewModel.showNextMonth() },
                            onToday = { viewModel.goToToday() },
                            onSelectDate = { viewModel.selectDate(it) },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        )
                    }
                    item(key = "cal_day_heading") {
                        DayHeading(
                            date = state.selectedDate,
                            today = today,
                            count = state.selectedDayEvents.size,
                        )
                    }
                    dayEvents(
                        events = state.selectedDayEvents,
                        nowMillis = nowMillis,
                        today = today,
                        onOpenAnime = onOpenAnime,
                        onHide = { viewModel.hideAnime(it) },
                        emptyText = "No scheduled episodes on this day for the current filter.",
                    )
                }

                CalendarMode.WEEK -> {
                    item(key = "cal_week_strip") {
                        WeekStrip(
                            state = state,
                            onPrevious = { viewModel.showPreviousWeek() },
                            onNext = { viewModel.showNextWeek() },
                            onToday = { viewModel.goToToday() },
                            onSelectDate = { viewModel.selectDate(it) },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        )
                    }
                    item(key = "cal_day_heading") {
                        DayHeading(
                            date = state.selectedDate,
                            today = today,
                            count = state.selectedDayEvents.size,
                        )
                    }
                    dayEvents(
                        events = state.selectedDayEvents,
                        nowMillis = nowMillis,
                        today = today,
                        onOpenAnime = onOpenAnime,
                        onHide = { viewModel.hideAnime(it) },
                        emptyText = "No scheduled episodes on this day for the current filter.",
                    )
                }

                CalendarMode.UPCOMING -> {
                    val upcoming = state.upcoming.filter { it.airingAtMillis >= nowMillis }
                    if (upcoming.isEmpty()) {
                        item(key = "cal_upcoming_empty") {
                            AniCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .padding(top = 16.dp),
                                contentPadding = PaddingValues(16.dp),
                            ) {
                                Text(
                                    text = if (state.hasCachedSchedule) {
                                        "No more scheduled episodes for the current filter. Pull the list again later - schedules update as providers publish them."
                                    } else {
                                        "No schedule data yet. Pull the list to ask the provider for airing times."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        val grouped = upcoming.groupBy { it.localDateTime.toLocalDate() }
                        grouped.forEach { (date, events) ->
                            item(key = "upcoming_head_$date") {
                                DayHeading(
                                    date = date,
                                    today = today,
                                    count = events.size,
                                    modifier = Modifier.padding(top = 18.dp),
                                )
                            }
                            items(events, key = { "upcoming_${it.anime.id}_${it.episode}" }) { event ->
                                CalendarEventRow(
                                    event = event,
                                    nowMillis = nowMillis,
                                    today = today,
                                    onOpenAnime = onOpenAnime,
                                    onHide = { viewModel.hideAnime(event.anime.id) },
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (state.unavailable.isNotEmpty()) {
                item(key = "cal_unavailable") {
                    UnavailableSection(
                        state = state,
                        onOpenAnime = onOpenAnime,
                    )
                }
            }

            if (state.hiddenTitles.isNotEmpty()) {
                item(key = "cal_hidden") {
                    HiddenSection(
                        hiddenTitles = state.hiddenTitles,
                        onUnhide = { viewModel.unhideAnime(it) },
                    )
                }
            }

            item(key = "cal_footnote") {
                val lastChecked = state.lastRefreshedAt?.let { stamp ->
                    DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.getDefault())
                        .format(LocalDateTime.ofInstant(Instant.ofEpochMilli(stamp), zone))
                }
                Text(
                    text = buildString {
                        append("Airing times are provider-published and converted to your local zone. Refresh after schedules change; cached times stay available offline.")
                        if (lastChecked != null) append("\nLast checked $lastChecked.")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp)
                        .padding(top = 26.dp),
                )
            }
        }
    }
}

private fun unavailableReason(anilistId: Int?, stateLabel: String): String = when {
    anilistId == null -> "No AniList match for this catalog entry - schedule unavailable."
    stateLabel == "No upcoming episodes listed" -> "AniList lists no upcoming episodes for this title."
    else -> "AniList schedule couldn't be loaded. Nothing is guessed."
}

@Composable
private fun NextEpisodeCard(
    event: CalendarEvent,
    nowMillis: Long,
    modifier: Modifier = Modifier,
) {
    val remaining = event.airingMillis() - nowMillis
    val formatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()) }
    AniCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        elevated = true,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RemoteArtwork(
                url = event.anime.posterImage ?: event.anime.coverImage,
                modifier = Modifier
                    .size(width = 64.dp, height = 90.dp)
                    .clip(RoundedCornerShape(AniRadius.control)),
                contentDescription = "${event.anime.preferredTitle} poster",
                sizePx = 192 to 270,
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Next episode",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = event.anime.preferredTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Episode ${event.episode}  \u00B7  ${event.localDateTime.format(formatter)} at ${event.localDateTime.format(timeFormatter)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                val countdownShape = AniShapes.pill
                Row(
                    modifier = Modifier
                        .clip(countdownShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.40f), countdownShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (remaining <= 0L) "Airing now" else "in ${CalendarPlanner.countdownText(remaining)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun DayHeading(
    date: LocalDate,
    today: LocalDate,
    count: Int,
    modifier: Modifier = Modifier,
) {
    val formatter = remember { DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault()) }
    val shortFormatter = remember { DateTimeFormatter.ofPattern("MMMM d", Locale.getDefault()) }
    val label = when (date) {
        today -> "Today, ${date.format(shortFormatter)}"
        today.plusDays(1) -> "Tomorrow, ${date.format(shortFormatter)}"
        else -> date.format(formatter)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .semantics { heading() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        AniMetaChip(
            label = "$count episode${if (count == 1) "" else "s"}",
            accent = MaterialTheme.colorScheme.primary,
        )
    }
    Spacer(Modifier.height(8.dp))
}

private fun LazyListScope.dayEvents(
    events: List<CalendarEvent>,
    nowMillis: Long,
    today: LocalDate,
    onOpenAnime: (Long) -> Unit,
    onHide: (Long) -> Unit,
    emptyText: String,
) {
    if (events.isEmpty()) {
        item(key = "day_empty") {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
    } else {
        items(events, key = { "day_${it.anime.id}_${it.episode}" }) { event ->
            CalendarEventRow(
                event = event,
                nowMillis = nowMillis,
                today = today,
                onOpenAnime = onOpenAnime,
                onHide = { onHide(event.anime.id) },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun UnavailableSection(
    state: CalendarUiState,
    onOpenAnime: (Long) -> Unit,
) {
    val scheduled = state.watchingCount - state.unavailable.size
    Column(modifier = Modifier.padding(top = 26.dp)) {
        SectionHeading(
            title = "Without a schedule",
            subtitle = "${state.unavailable.size} watching title${if (state.unavailable.size == 1) "" else "s"} can't be placed on the calendar yet.",
        )
        if (scheduled == 0) {
            Text(
                text = "Airing schedules are read from AniList only. Titles catalogued from other providers, or listings without upcoming episodes, stay off the calendar instead of receiving guessed dates.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 10.dp),
            )
        }
        AniCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = MaterialTheme.shapes.large,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
        ) {
            state.unavailable.forEachIndexed { index, entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(AniRadius.compact))
                        .clickable { onOpenAnime(entry.anime.id) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.anime.preferredTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = unavailableReason(entry.anime.anilistId, entry.state.label),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Details",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (index < state.unavailable.lastIndex) {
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

@Composable
private fun HiddenSection(
    hiddenTitles: List<Pair<Long, String>>,
    onUnhide: (Long) -> Unit,
) {
    Column(modifier = Modifier.padding(top = 26.dp)) {
        SectionHeading(
            title = "Hidden from calendar",
        )
        AniCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = MaterialTheme.shapes.large,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
        ) {
            hiddenTitles.forEachIndexed { index, (animeId, title) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { onUnhide(animeId) }) {
                        Text(
                            text = "Show again",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (index < hiddenTitles.lastIndex) {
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

@Composable
private fun MonthGrid(
    state: CalendarUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
    val cellFormatter = remember { DateTimeFormatter.ofPattern("MMMM d", Locale.getDefault()) }
    AniCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CalendarNavButton(label = "Previous month", icon = Icons.Rounded.ChevronLeft, onClick = onPrevious)
            Text(
                text = state.month.format(monthFormatter),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            CalendarNavButton(label = "Next month", icon = Icons.Rounded.ChevronRight, onClick = onNext)
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { day ->
                Text(
                    text = day,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        state.monthCells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { cell ->
                    val date = cell.date
                    if (date == null) {
                        Spacer(
                            Modifier
                                .weight(1f)
                                .height(46.dp),
                        )
                    } else {
                        val selected = date == state.selectedDate
                        val isToday = cell.isToday
                        val shape = RoundedCornerShape(AniRadius.compact)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .padding(2.dp)
                                .clip(shape)
                                .background(
                                    when {
                                        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                                        isToday -> MaterialTheme.colorScheme.surfaceVariant
                                        else -> Color.Transparent
                                    },
                                )
                                .then(
                                    if (selected) {
                                        Modifier.border(1.dp, MaterialTheme.colorScheme.primary, shape)
                                    } else {
                                        Modifier
                                    },
                                )
                                .semantics(mergeDescendants = true) {
                                    role = Role.Button
                                    this.selected = selected
                                    contentDescription = buildString {
                                        append(date.format(cellFormatter))
                                        if (isToday) append(", today")
                                        if (cell.count > 0) {
                                            append(", ${cell.count} episode${if (cell.count == 1) "" else "s"}")
                                        } else {
                                            append(", nothing scheduled")
                                        }
                                    }
                                }
                                .clickable { onSelectDate(date) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Normal,
                                color = when {
                                    selected -> MaterialTheme.colorScheme.primary
                                    isToday -> MaterialTheme.colorScheme.onSurface
                                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f)
                                },
                            )
                            Spacer(Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (cell.count > 0) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    ),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Has a scheduled episode",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onToday) {
                Text(
                    text = "Today",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun WeekStrip(
    state: CalendarUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val days = state.weekDays
    val first = days.firstOrNull()?.date
    val last = days.lastOrNull()?.date
    val rangeFormatter = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }
    val rangeLabel = if (first != null && last != null) {
        "${first.format(rangeFormatter)} - ${last.format(rangeFormatter)}"
    } else {
        ""
    }
    AniCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CalendarNavButton(label = "Previous week", icon = Icons.Rounded.ChevronLeft, onClick = onPrevious)
            Text(
                text = rangeLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            CalendarNavButton(label = "Next week", icon = Icons.Rounded.ChevronRight, onClick = onNext)
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            days.forEach { cell ->
                val date = cell.date
                if (date != null) {
                    val selected = date == state.selectedDate
                    val shape = RoundedCornerShape(AniRadius.control)
                    val dayFormatter = remember(date) { DateTimeFormatter.ofPattern("EEE", Locale.getDefault()) }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp)
                            .heightIn(min = 60.dp)
                            .clip(shape)
                            .background(
                                when {
                                    selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                                    cell.isToday -> MaterialTheme.colorScheme.surface.copy(alpha = 0.38f)
                                    else -> Color.Transparent
                                },
                            )
                            .then(
                                when {
                                    selected -> Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f), shape)
                                    cell.isToday -> Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                                    else -> Modifier
                                },
                            )
                            .semantics(mergeDescendants = true) {
                                role = Role.Button
                                this.selected = selected
                                contentDescription = buildString {
                                    append(date.format(dayFormatter))
                                    append(" ${date.dayOfMonth}")
                                    if (cell.isToday) append(", today")
                                    if (cell.count > 0) {
                                        append(", ${cell.count} episode${if (cell.count == 1) "" else "s"}")
                                    }
                                }
                            }
                            .clickable { onSelectDate(date) }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = date.format(dayFormatter),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (selected || cell.isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (cell.count > 0) MaterialTheme.colorScheme.primary else Color.Transparent),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onToday) {
                Text(
                    text = "This week",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun CalendarNavButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .semantics {
                role = Role.Button
                contentDescription = label
            }
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .pressScale(interactionSource, 0.92f)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun CalendarEventRow(
    event: CalendarEvent,
    nowMillis: Long,
    today: LocalDate,
    onOpenAnime: (Long) -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dateTimeFormatter = remember {
        DateTimeFormatter.ofPattern("EEE, MMM d, HH:mm", Locale.getDefault())
    }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()) }
    val date = event.localDateTime.toLocalDate()
    val whenText = if (date != today) {
        event.localDateTime.format(dateTimeFormatter)
    } else {
        event.localDateTime.format(timeFormatter)
    }
    val remaining = event.airingMillis() - nowMillis
    val countdown = when {
        remaining > 0L -> "in ${CalendarPlanner.countdownText(remaining)}"
        nowMillis - event.airingMillis() <= 6L * 3_600_000L -> "aired"
        else -> null
    }
    val interactionSource = remember { MutableInteractionSource() }
    AniCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        contentPadding = PaddingValues(0.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .pressScale(interactionSource, 0.985f)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = { onOpenAnime(event.anime.id) },
                    )
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RemoteArtwork(
                    url = event.anime.posterImage ?: event.anime.coverImage,
                    modifier = Modifier
                        .size(width = 50.dp, height = 70.dp)
                        .clip(RoundedCornerShape(AniRadius.compact)),
                    contentDescription = "${event.anime.preferredTitle} poster",
                    sizePx = 150 to 210,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = event.anime.preferredTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Episode ${event.episode}  \u00B7  $whenText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(5.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        event.anime.averageRating?.let { rating ->
                            RatingBadge(rating = rating)
                        }
                        StatusPill(status = TrackingStatus.WATCHING)
                    }
                    if (countdown != null) {
                        Spacer(Modifier.height(5.dp))
                        AniMetaChip(label = countdown)
                    }
                }
            }
            TextButton(
                onClick = onHide,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .padding(end = 4.dp),
            ) {
                Text(
                    text = "Hide",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun CalendarEvent.airingMillis(): Long = airingAtMillis
