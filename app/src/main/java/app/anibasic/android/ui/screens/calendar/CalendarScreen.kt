package app.anibasic.android.ui.screens.calendar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.phase3.CalendarEvent
import app.anibasic.android.domain.phase3.CalendarPlanner
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.ui.components.AniCard
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniInitialsTile
import app.anibasic.android.ui.components.AppBackground
import app.anibasic.android.ui.components.CalendarSkeleton
import app.anibasic.android.ui.components.EmptyState
import app.anibasic.android.ui.components.GlassIconButton
import app.anibasic.android.ui.components.GlassSegment
import app.anibasic.android.ui.components.GlassSegmentedControl
import app.anibasic.android.ui.components.GlassSurface
import app.anibasic.android.ui.components.GlassVariant
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.SectionHeading
import app.anibasic.android.ui.components.SegmentProgressBar
import app.anibasic.android.ui.components.SkeletonBone
import app.anibasic.android.ui.components.StatusPill
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.components.initialsPaletteIndex
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.LocalAniGradients
import app.anibasic.android.ui.theme.LocalAppDimensions
import app.anibasic.android.ui.theme.RatingGold
import app.anibasic.android.ui.theme.aniSurface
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
    val tomorrow = remember(today) { today.plusDays(1) }
    val tomorrowEvents = remember(state.events, today) {
        CalendarPlanner.eventsOnDate(state.events, today.plusDays(1))
    }
    val airingTitles = remember(state.events) { state.events.map { it.anime.id }.distinct().size }
    val seasonLabel = (state.seasonFilter ?: AnimeSeason.fromMonth(today.monthValue)).label
    val scheduleSubtitle = if (airingTitles > 0) {
        "$seasonLabel ${today.year} \u00B7 $airingTitles title${if (airingTitles == 1) "" else "s"} this season"
    } else {
        "$seasonLabel ${today.year} \u00B7 your watching list"
    }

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
            item(key = "cal_topbar") {
                ScheduleTopBar(
                    mode = state.mode,
                    seasonFilter = state.seasonFilter,
                    seasons = state.seasons,
                    isRefreshing = state.isRefreshing,
                    onSelectSeason = { viewModel.selectSeason(it) },
                    onSetMode = { viewModel.setMode(it) },
                    onPrevious = {
                        if (state.mode == CalendarMode.MONTH) viewModel.showPreviousMonth()
                        else viewModel.showPreviousWeek()
                    },
                    onNext = {
                        if (state.mode == CalendarMode.MONTH) viewModel.showNextMonth()
                        else viewModel.showNextWeek()
                    },
                    onToday = { viewModel.goToToday() },
                    onRefresh = { viewModel.refresh() },
                    onOpenNotifications = onOpenNotifications,
                )
            }

            item(key = "cal_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 6.dp, bottom = 2.dp),
                ) {
                    Text(
                        text = "Airing Calendar",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = scheduleSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        )
                    }
                    item(key = "cal_day_heading") {
                        DayFilterHeader(
                            date = state.selectedDate,
                            count = state.selectedDayEvents.size,
                            filters = state.filters,
                            selectedAnimeId = state.selectedAnimeId,
                            onSelectAnime = { viewModel.selectAnime(it) },
                            showDate = true,
                        )
                    }
                    state.nextEvent?.let { next ->
                        item(key = "cal_next_airing") {
                            NextAiringCard(
                                event = next,
                                nowMillis = nowMillis,
                                today = today,
                                onOpenAnime = onOpenAnime,
                                onOpenNotifications = onOpenNotifications,
                                modifier = Modifier
                                    .padding(horizontal = 20.dp)
                                    .padding(top = 10.dp),
                            )
                        }
                    }
                    dayEvents(
                        events = state.selectedDayEvents,
                        nowMillis = nowMillis,
                        today = today,
                        onOpenAnime = onOpenAnime,
                        onHide = { viewModel.hideAnime(it) },
                        emptyText = "No scheduled episodes on this day for the current filter.",
                    )
                    if (state.selectedDate == today && tomorrowEvents.isNotEmpty()) {
                        item(key = "cal_tomorrow_preview") {
                            TomorrowPreviewCard(
                                events = tomorrowEvents,
                                today = today,
                                onClick = { viewModel.selectDate(tomorrow) },
                                modifier = Modifier.padding(top = 16.dp),
                            )
                        }
                    }
                }

                CalendarMode.WEEK -> {
                    item(key = "cal_week_strip") {
                        WeekStrip(
                            state = state,
                            onSelectDate = { viewModel.selectDate(it) },
                            modifier = Modifier
                                .padding(horizontal = 20.dp)
                                .padding(top = 14.dp),
                        )
                    }
                    item(key = "cal_day_heading") {
                        DayFilterHeader(
                            date = state.selectedDate,
                            count = state.selectedDayEvents.size,
                            filters = state.filters,
                            selectedAnimeId = state.selectedAnimeId,
                            onSelectAnime = { viewModel.selectAnime(it) },
                            showDate = false,
                        )
                    }
                    state.nextEvent?.let { next ->
                        item(key = "cal_next_airing") {
                            NextAiringCard(
                                event = next,
                                nowMillis = nowMillis,
                                today = today,
                                onOpenAnime = onOpenAnime,
                                onOpenNotifications = onOpenNotifications,
                                modifier = Modifier
                                    .padding(horizontal = 20.dp)
                                    .padding(top = 4.dp, bottom = 12.dp),
                            )
                        }
                    }
                    dayEvents(
                        events = state.selectedDayEvents,
                        nowMillis = nowMillis,
                        today = today,
                        onOpenAnime = onOpenAnime,
                        onHide = { viewModel.hideAnime(it) },
                        emptyText = "No scheduled episodes on this day for the current filter.",
                    )
                    val weekTotal = state.weekDays.sumOf { it.count }
                    val remainingThisWeek = (weekTotal - state.selectedDayEvents.size).coerceAtLeast(0)
                    if (remainingThisWeek > 0) {
                        item(key = "cal_week_remaining") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 14.dp, bottom = 2.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "$remainingThisWeek more episode${if (remainingThisWeek == 1) "" else "s"} this week",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    if (state.selectedDate == today && tomorrowEvents.isNotEmpty()) {
                        item(key = "cal_tomorrow_preview") {
                            TomorrowPreviewCard(
                                events = tomorrowEvents,
                                today = today,
                                onClick = { viewModel.selectDate(tomorrow) },
                                modifier = Modifier.padding(top = 16.dp),
                            )
                        }
                    }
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
                                    count = events.map { it.anime.id }.distinct().size,
                                    modifier = Modifier.padding(top = 18.dp),
                                )
                            }
                            events.forEachIndexed { index, event ->
                                item(key = "upcoming_time_${event.anime.id}_${event.episode}") {
                                    EventTimeLabel(
                                        event = event,
                                        nowMillis = nowMillis,
                                        today = today,
                                        modifier = Modifier
                                            .padding(horizontal = 20.dp)
                                            .padding(top = if (index == 0) 2.dp else 10.dp, bottom = 2.dp),
                                    )
                                }
                                item(key = "upcoming_${event.anime.id}_${event.episode}") {
                                    CalendarEventRow(
                                        event = event,
                                        today = today,
                                        onOpenAnime = onOpenAnime,
                                        onHide = { viewModel.hideAnime(event.anime.id) },
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                                    )
                                }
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
                        append("Airing times are provider-published and converted to your local zone (${zone.id}). Refresh after schedules change; cached times stay available offline.")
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

@Composable
private fun ScheduleTopBar(
    mode: CalendarMode,
    seasonFilter: AnimeSeason?,
    seasons: List<AnimeSeason>,
    isRefreshing: Boolean,
    onSelectSeason: (AnimeSeason?) -> Unit,
    onSetMode: (CalendarMode) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onRefresh: () -> Unit,
    onOpenNotifications: () -> Unit,
) {
    var seasonOpen by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            GlassIconButton(
                icon = Icons.Rounded.Tune,
                contentDescription = if (seasonFilter != null) "Filter by season, ${seasonFilter.label}" else "Filter by season",
                onClick = { seasonOpen = true },
                selected = seasonFilter != null,
            )
            DropdownMenu(
                expanded = seasonOpen,
                onDismissRequest = { seasonOpen = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "All seasons",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (seasonFilter == null) primary else onSurface,
                        )
                    },
                    trailingIcon = if (seasonFilter == null) {
                        { MenuCheckIcon() }
                    } else {
                        null
                    },
                    onClick = {
                        seasonOpen = false
                        onSelectSeason(null)
                    },
                )
                seasons.forEach { season ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = season.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (season == seasonFilter) primary else onSurface,
                            )
                        },
                        trailingIcon = if (season == seasonFilter) {
                            { MenuCheckIcon() }
                        } else {
                            null
                        },
                        onClick = {
                            seasonOpen = false
                            onSelectSeason(season)
                        },
                    )
                }
            }
        }
        Text(
            text = "Schedule",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        Box {
            GlassIconButton(
                icon = Icons.Rounded.CalendarMonth,
                contentDescription = "Schedule options",
                onClick = { menuOpen = true },
            )
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                CalendarMode.entries.forEach { option ->
                    val label = when (option) {
                        CalendarMode.MONTH -> "Month view"
                        CalendarMode.WEEK -> "Week view"
                        CalendarMode.UPCOMING -> "Upcoming view"
                    }
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (option == mode) primary else onSurface,
                            )
                        },
                        trailingIcon = if (option == mode) {
                            { MenuCheckIcon() }
                        } else {
                            null
                        },
                        onClick = {
                            menuOpen = false
                            onSetMode(option)
                        },
                    )
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (mode == CalendarMode.MONTH) "Previous month" else "Previous week",
                            style = MaterialTheme.typography.bodyMedium,
                            color = onSurface,
                        )
                    },
                    onClick = {
                        menuOpen = false
                        onPrevious()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.bodyMedium,
                            color = onSurface,
                        )
                    },
                    onClick = {
                        menuOpen = false
                        onToday()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (mode == CalendarMode.MONTH) "Next month" else "Next week",
                            style = MaterialTheme.typography.bodyMedium,
                            color = onSurface,
                        )
                    },
                    onClick = {
                        menuOpen = false
                        onNext()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (isRefreshing) "Refreshing\u2026" else "Refresh schedule",
                            style = MaterialTheme.typography.bodyMedium,
                            color = primary,
                        )
                    },
                    onClick = {
                        menuOpen = false
                        onRefresh()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Notification settings",
                            style = MaterialTheme.typography.bodyMedium,
                            color = onSurface,
                        )
                    },
                    onClick = {
                        menuOpen = false
                        onOpenNotifications()
                    },
                )
            }
        }
    }
}

@Composable
private fun DayFilterHeader(
    date: LocalDate,
    count: Int,
    filters: List<CalendarAnimeFilter>,
    selectedAnimeId: Long?,
    onSelectAnime: (Long?) -> Unit,
    showDate: Boolean,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val formatter = remember(showDate) {
        DateTimeFormatter.ofPattern(if (showDate) "EEE, MMM d" else "EEEE", Locale.getDefault())
    }
    val label = "${date.format(formatter)} \u00B7 $count airing"
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        Spacer(Modifier.width(10.dp))
        Box {
            GlassSegmentedControl(
                segments = listOf(GlassSegment("All Airing"), GlassSegment("My Library")),
                selectedIndex = if (selectedAnimeId == null) 0 else 1,
                onSelect = { index ->
                    if (index == 0) onSelectAnime(null) else menuOpen = true
                },
                modifier = Modifier.width(184.dp),
                scrollable = false,
            )
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "All titles",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selectedAnimeId == null) primary else onSurface,
                        )
                    },
                    trailingIcon = if (selectedAnimeId == null) {
                        { MenuCheckIcon() }
                    } else {
                        null
                    },
                    onClick = {
                        menuOpen = false
                        onSelectAnime(null)
                    },
                )
                filters.forEach { filter ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = filter.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (filter.animeId == selectedAnimeId) primary else onSurface,
                            )
                        },
                        trailingIcon = if (filter.animeId == selectedAnimeId) {
                            { MenuCheckIcon() }
                        } else {
                            null
                        },
                        onClick = {
                            menuOpen = false
                            onSelectAnime(filter.animeId)
                        },
                    )
                }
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
private fun SeasonMenuChip(
    selected: AnimeSeason?,
    seasons: List<AnimeSeason>,
    onSelect: (AnimeSeason?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val label = "Season: ${selected?.label ?: "All"}"
    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(AniRadius.compact))
                .clickable(role = Role.Button, onClickLabel = "Change season filter") { expanded = true },
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 132.dp)
                    .aniSurface(shape = RoundedCornerShape(AniRadius.compact), floating = true, shadow = false)
                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "All seasons",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selected == null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                },
                trailingIcon = if (selected == null) {
                    { MenuCheckIcon() }
                } else {
                    null
                },
                onClick = {
                    expanded = false
                    onSelect(null)
                },
            )
            seasons.forEach { season ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = season.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (season == selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    },
                    trailingIcon = if (season == selected) {
                        { MenuCheckIcon() }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onSelect(season)
                    },
                )
            }
        }
    }
}

@Composable
private fun MenuCheckIcon() {
    Icon(
        imageVector = Icons.Rounded.Check,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
    )
}

@Composable
private fun TitleFilterChip(
    filters: List<CalendarAnimeFilter>,
    selectedAnimeId: Long?,
    onSelect: (Long?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedTitle = filters.firstOrNull { it.animeId == selectedAnimeId }?.title
    Box {
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(AniRadius.compact))
                .clickable(role = Role.Button, onClickLabel = "Filter calendar by title") { expanded = true },
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 250.dp)
                    .aniSurface(shape = RoundedCornerShape(AniRadius.compact), floating = true, shadow = false)
                    .padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FilterList,
                    contentDescription = null,
                    tint = if (selectedAnimeId != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = selectedTitle ?: "All titles",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "All titles",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selectedAnimeId == null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                },
                trailingIcon = if (selectedAnimeId == null) {
                    { MenuCheckIcon() }
                } else {
                    null
                },
                onClick = {
                    expanded = false
                    onSelect(null)
                },
            )
            filters.forEach { filter ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = filter.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (filter.animeId == selectedAnimeId) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    },
                    trailingIcon = if (filter.animeId == selectedAnimeId) {
                        { MenuCheckIcon() }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onSelect(filter.animeId)
                    },
                )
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
    val todayFormatter = remember { DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()) }
    val formatter = remember { DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault()) }
    val label = when (date) {
        today -> "Airing Today (${date.format(todayFormatter)})"
        today.plusDays(1) -> "Airing Tomorrow (${date.format(todayFormatter)})"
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
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = "$count title${if (count == 1) "" else "s"}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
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
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(vertical = 8.dp),
            )
        }
    } else {
        item(key = "day_timeline") {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                variant = GlassVariant.STANDARD,
                shape = MaterialTheme.shapes.medium,
                contentPadding = 0.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    events.forEachIndexed { index, event ->
                        TimelineEventRow(
                            event = event,
                            today = today,
                            isFirst = index == 0,
                            isLast = index == events.lastIndex,
                            onOpen = { onOpenAnime(event.anime.id) },
                            onHide = { onHide(event.anime.id) },
                        )
                        if (index != events.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 34.dp, end = 16.dp)
                                    .height(1.dp)
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineEventRow(
    event: CalendarEvent,
    today: LocalDate,
    isFirst: Boolean,
    isLast: Boolean,
    onOpen: () -> Unit,
    onHide: () -> Unit,
) {
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()) }
    val studioGenre = buildList {
        event.anime.studios.firstOrNull()?.takeIf { it.isNotBlank() }?.let { add(it) }
        event.anime.genres.firstOrNull()?.takeIf { it.isNotBlank() }?.let { add(it) }
    }.joinToString(" \u00B7 ")
    val primary = MaterialTheme.colorScheme.primary
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(34.dp)
                .fillMaxHeight(),
        ) {
            val surfaceColor = MaterialTheme.colorScheme.surface
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val centerY = size.height / 2f
                val lineColor = primary.copy(alpha = 0.32f)
                val strokeWidth = 1.5.dp.toPx()
                // Only draw the line between dots so it never extends past the first/last row.
                if (!isFirst) {
                    drawLine(
                        color = lineColor,
                        start = Offset(centerX, 0f),
                        end = Offset(centerX, centerY),
                        strokeWidth = strokeWidth,
                    )
                }
                if (!isLast) {
                    drawLine(
                        color = lineColor,
                        start = Offset(centerX, centerY),
                        end = Offset(centerX, size.height),
                        strokeWidth = strokeWidth,
                    )
                }
                val center = Offset(centerX, centerY)
                drawCircle(color = surfaceColor, radius = 5.5.dp.toPx(), center = center)
                drawCircle(color = primary, radius = 3.5.dp.toPx(), center = center)
            }
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .pressScale(interactionSource, 0.99f)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = "Open ${event.anime.preferredTitle}",
                    onClick = onOpen,
                )
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AniInitialsTile(
                name = event.anime.preferredTitle,
                paletteIndex = initialsPaletteIndex(event.anime.preferredTitle),
                size = 52.dp,
                shape = RoundedCornerShape(16.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = "${event.localDateTime.format(timeFormatter)} \u00B7 EP ${event.episode.toString().padStart(2, '0')}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                    ),
                    color = primary,
                    maxLines = 1,
                )
                Text(
                    text = event.anime.preferredTitle,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (studioGenre.isNotBlank()) {
                    Text(
                        text = studioGenre,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        TrackedPill(
            onHide = onHide,
            modifier = Modifier.padding(end = 12.dp),
        )
    }
}

@Composable
private fun TrackedPill(
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val gradients = LocalAniGradients.current
    val fill = if (gradients.selectedNav.isNotEmpty()) gradients.selectedNav else listOf(primary)
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .heightIn(min = 40.dp)
                .clip(AniShapes.pill)
                .background(Brush.verticalGradient(fill), AniShapes.pill)
                .border(1.dp, primary.copy(alpha = 0.55f), AniShapes.pill)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Tracked, episode options",
                    onClick = { expanded = true },
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "Tracked",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = onPrimary,
                maxLines = 1,
            )
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = onPrimary,
                modifier = Modifier.size(14.dp),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Hide from calendar",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                },
                onClick = {
                    expanded = false
                    onHide()
                },
            )
        }
    }
}

@Composable
private fun EventTimeLabel(
    event: CalendarEvent,
    nowMillis: Long,
    today: LocalDate,
    modifier: Modifier = Modifier,
) {
    val timeFormatter = remember { DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault()) }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = event.localDateTime.format(timeFormatter),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Text(
            text = "\u00B7",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = countdownStatusText(event, nowMillis, today),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

private fun countdownStatusText(
    event: CalendarEvent,
    nowMillis: Long,
    today: LocalDate,
): String {
    val date = event.localDateTime.toLocalDate()
    val remaining = event.airingMillis() - nowMillis
    return when {
        date < today -> "Aired"
        date > today -> "Scheduled"
        remaining > 0L -> when {
            remaining < 60_000L -> "In under a minute"
            remaining < 3_600_000L -> {
                val minutes = remaining / 60_000L
                "In $minutes min${if (minutes == 1L) "" else "s"}"
            }
            else -> "In ${CalendarPlanner.countdownText(remaining)}"
        }
        nowMillis - event.airingMillis() <= 6L * 3_600_000L -> "Airing today"
        else -> "Aired"
    }
}

/**
 * Restrained "Up next" feature card built from the real next scheduled event. Times are already
 * converted to the device zone by CalendarPlanner; the countdown ticks with [nowMillis].
 */
@Composable
private fun NextAiringCard(
    event: CalendarEvent,
    nowMillis: Long,
    today: LocalDate,
    onOpenAnime: (Long) -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val remaining = event.airingMillis() - nowMillis
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()) }
    val countdown = if (remaining > 0L) {
        "In ${CalendarPlanner.countdownText(remaining)}"
    } else {
        countdownStatusText(event, nowMillis, today)
    }
    val total = event.anime.episodeCount
    val progress = if (total != null && total > 0) {
        (event.episode.toFloat() / total).coerceIn(0f, 1f)
    } else {
        0f
    }
    val segments = (total ?: 24).coerceIn(6, 24)
    val studioGenre = buildList {
        event.anime.studios.firstOrNull()?.takeIf { it.isNotBlank() }?.let { add(it) }
        event.anime.genres.firstOrNull()?.takeIf { it.isNotBlank() }?.let { add(it) }
    }.joinToString(" \u00B7 ")
    val primary = MaterialTheme.colorScheme.primary
    val interactionSource = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.medium
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interactionSource, 0.985f)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = "Open ${event.anime.preferredTitle}",
                onClick = { onOpenAnime(event.anime.id) },
            ),
        variant = GlassVariant.ELEVATED,
        shape = shape,
        contentPadding = 16.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(primary),
                )
                Text(
                    text = "UP NEXT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                    color = primary,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    modifier = Modifier
                        .clip(AniShapes.pill)
                        .background(primary.copy(alpha = 0.10f))
                        .border(1.dp, primary.copy(alpha = 0.42f), AniShapes.pill)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = countdown,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
                AniIconButton(
                    icon = Icons.Rounded.Notifications,
                    contentDescription = "Notification settings",
                    onClick = onOpenNotifications,
                    filled = true,
                    size = 42.dp,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RemoteArtwork(
                    url = event.anime.posterImage ?: event.anime.coverImage,
                    modifier = Modifier
                        .size(width = 78.dp, height = 108.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    contentDescription = "${event.anime.preferredTitle} poster",
                    sizePx = 234 to 324,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "${event.localDateTime.format(timeFormatter)} \u00B7 EP ${event.episode.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                        ),
                        color = primary,
                        maxLines = 1,
                    )
                    Text(
                        text = event.anime.preferredTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (studioGenre.isNotBlank()) {
                        Text(
                            text = studioGenre,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SegmentProgressBar(
                    progress = progress,
                    segments = segments,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "EP ${event.episode} / ${total?.toString() ?: "?"}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TomorrowPreviewCard(
    events: List<CalendarEvent>,
    today: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tomorrow = remember(today) { today.plusDays(1) }
    val posters = remember(events) { events.map { it.anime }.distinctBy { it.id }.take(3) }
    val count = remember(events) { events.map { it.anime.id }.distinct().size }
    val interactionSource = remember { MutableInteractionSource() }
    Column(modifier = modifier.fillMaxWidth()) {
        DayHeading(date = tomorrow, today = today, count = count)
        AniCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .pressScale(interactionSource, 0.985f)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = "Show tomorrow's schedule",
                    onClick = onClick,
                ),
            shape = MaterialTheme.shapes.medium,
            contentPadding = PaddingValues(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    posters.forEach { anime ->
                        RemoteArtwork(
                            url = anime.posterImage ?: anime.coverImage,
                            modifier = Modifier
                                .size(width = 46.dp, height = 64.dp)
                                .clip(RoundedCornerShape(AniRadius.control)),
                            contentDescription = null,
                            sizePx = 138 to 192,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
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
                                        selected -> MaterialTheme.colorScheme.primary
                                        isToday -> MaterialTheme.colorScheme.surfaceVariant
                                        else -> Color.Transparent
                                    },
                                )
                                .then(
                                    if (isToday && !selected) {
                                        Modifier.border(
                                            1.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                            shape,
                                        )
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
                                    selected -> MaterialTheme.colorScheme.onPrimary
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
                                        when {
                                            cell.count <= 0 -> Color.Transparent
                                            selected -> MaterialTheme.colorScheme.onPrimary
                                            else -> MaterialTheme.colorScheme.primary
                                        },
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
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val days = state.weekDays
    val weekdayFormatter = remember { DateTimeFormatter.ofPattern("EEE", Locale.US) }
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val gradients = LocalAniGradients.current
    val selectedFill = Brush.verticalGradient(
        if (gradients.selectedNav.isNotEmpty()) gradients.selectedNav else listOf(primary),
    )
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        variant = GlassVariant.STANDARD,
        shape = RoundedCornerShape(26.dp),
        contentPadding = 6.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            days.forEach { cell ->
                val date = cell.date
                if (date != null) {
                    val selected = date == state.selectedDate
                    val shape = RoundedCornerShape(20.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp)
                            .clip(shape)
                            .then(if (selected) Modifier.background(selectedFill) else Modifier)
                            .semantics(mergeDescendants = true) {
                                role = Role.Button
                                this.selected = selected
                                contentDescription = buildString {
                                    append(date.format(weekdayFormatter))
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
                            text = date.format(weekdayFormatter),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) onPrimary else onSurfaceVariant,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.height(5.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val dots = cell.count.coerceAtMost(4)
                            if (dots > 0) {
                                repeat(dots) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) onPrimary
                                                else onSurfaceVariant.copy(alpha = 0.75f),
                                            ),
                                    )
                                }
                            } else {
                                Box(Modifier.size(4.dp))
                            }
                        }
                    }
                }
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
    val whenText = when (date) {
        today -> "Today ${event.localDateTime.format(timeFormatter)}"
        today.plusDays(1) -> "Tomorrow ${event.localDateTime.format(timeFormatter)}"
        else -> event.localDateTime.format(dateTimeFormatter)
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
                        .size(width = 62.dp, height = 86.dp)
                        .clip(RoundedCornerShape(AniRadius.control)),
                    contentDescription = "${event.anime.preferredTitle} poster",
                    sizePx = 186 to 258,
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
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = "Episode ${event.episode}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        event.anime.averageRating?.let { rating ->
                            Text(
                                text = "\u00B7",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = RatingGold,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = formatRating(rating),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${event.anime.format.label} \u00B7 $whenText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(8.dp))
                    StatusPill(status = TrackingStatus.WATCHING)
                }
            }
            AniIconButton(
                icon = Icons.Rounded.VisibilityOff,
                contentDescription = "Hide ${event.anime.preferredTitle} from calendar",
                onClick = onHide,
                modifier = Modifier.padding(end = 2.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                size = 36.dp,
            )
        }
    }
}

private fun CalendarEvent.airingMillis(): Long = airingAtMillis
