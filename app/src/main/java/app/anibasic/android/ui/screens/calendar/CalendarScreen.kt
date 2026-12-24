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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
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
import app.anibasic.android.ui.components.AppBackground
import app.anibasic.android.ui.components.CalendarSkeleton
import app.anibasic.android.ui.components.EmptyState
import app.anibasic.android.ui.components.GlassIconButton
import app.anibasic.android.ui.components.GlassSegment
import app.anibasic.android.ui.components.GlassSegmentedControl
import app.anibasic.android.ui.components.GlassSurface
import app.anibasic.android.ui.components.GlassVariant
import app.anibasic.android.ui.components.RemoteArtwork
import app.anibasic.android.ui.components.ScreenHeader
import app.anibasic.android.ui.components.SectionHeading
import app.anibasic.android.ui.components.SkeletonBone
import app.anibasic.android.ui.components.StatusPill
import app.anibasic.android.ui.components.formatRating
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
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
    val scheduleSubtitle = if (airingTitles > 0) {
        "Release schedule \u00B7 $airingTitles title${if (airingTitles == 1) "" else "s"} airing this season"
    } else {
        "Release schedule \u00B7 your watching list"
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
            item(key = "cal_header") {
                ScreenHeader(
                    title = "Calendar",
                    subtitle = scheduleSubtitle,
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            SeasonMenuChip(
                                selected = state.seasonFilter,
                                seasons = state.seasons,
                                onSelect = { viewModel.selectSeason(it) },
                            )
                            GlassIconButton(
                                icon = Icons.Rounded.Notifications,
                                contentDescription = "Notification settings",
                                onClick = onOpenNotifications,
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

            item(key = "cal_modes") {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassSegmentedControl(
                            segments = CalendarMode.entries.map { GlassSegment(it.label) },
                            selectedIndex = CalendarMode.entries.indexOf(state.mode).coerceAtLeast(0),
                            onSelect = { index ->
                                CalendarMode.entries.getOrNull(index)?.let { viewModel.setMode(it) }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        GlassIconButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "Refresh release schedule",
                            onClick = { viewModel.refresh() },
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TitleFilterChip(
                            filters = state.filters,
                            selectedAnimeId = state.selectedAnimeId,
                            onSelect = { viewModel.selectAnime(it) },
                        )
                        if (state.isRefreshing) {
                            Spacer(Modifier.width(10.dp))
                            SkeletonBone(
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(12.dp),
                                shape = AniShapes.pill,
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

            state.nextEvent?.let { next ->
                item(key = "cal_next_airing") {
                    NextAiringCard(
                        event = next,
                        nowMillis = nowMillis,
                        today = today,
                        onOpenAnime = onOpenAnime,
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .padding(top = 14.dp),
                    )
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
                            count = state.selectedDayEvents.map { it.anime.id }.distinct().size,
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
                            count = state.selectedDayEvents.map { it.anime.id }.distinct().size,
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
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
    } else {
        events.forEachIndexed { index, event ->
            val keyBase = "${event.anime.id}_${event.episode}"
            item(key = "day_time_$keyBase") {
                EventTimeLabel(
                    event = event,
                    nowMillis = nowMillis,
                    today = today,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .padding(top = if (index == 0) 2.dp else 10.dp, bottom = 2.dp),
                )
            }
            item(key = "day_$keyBase") {
                CalendarEventRow(
                    event = event,
                    today = today,
                    onOpenAnime = onOpenAnime,
                    onHide = { onHide(event.anime.id) },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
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
    modifier: Modifier = Modifier,
) {
    val remaining = event.airingMillis() - nowMillis
    val whenFormatter = remember {
        DateTimeFormatter.ofPattern("EEE, MMM d \u00B7 HH:mm", Locale.getDefault())
    }
    val countdown = if (remaining > 0L) {
        "In ${CalendarPlanner.countdownText(remaining)}"
    } else {
        countdownStatusText(event, nowMillis, today)
    }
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
        contentPadding = 14.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RemoteArtwork(
                url = event.anime.posterImage ?: event.anime.coverImage,
                modifier = Modifier
                    .size(width = 56.dp, height = 78.dp)
                    .clip(RoundedCornerShape(AniRadius.control)),
                contentDescription = "${event.anime.preferredTitle} poster",
                sizePx = 168 to 234,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = "UP NEXT",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = event.anime.preferredTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Episode ${event.episode} \u00B7 ${event.localDateTime.format(whenFormatter)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = countdown,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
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
    val dayFormatter = remember { DateTimeFormatter.ofPattern("EEEEE", Locale.getDefault()) }
    val rangeLabel = if (first != null && last != null) {
        "${first.format(rangeFormatter)} - ${last.format(rangeFormatter)}"
    } else {
        ""
    }
    AniCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CalendarNavButton(label = "Previous week", icon = Icons.Rounded.ChevronLeft, onClick = onPrevious)
            Text(
                text = rangeLabel,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onToday,
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = "Today",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            CalendarNavButton(label = "Next week", icon = Icons.Rounded.ChevronRight, onClick = onNext)
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            days.forEach { cell ->
                val date = cell.date
                if (date != null) {
                    val selected = date == state.selectedDate
                    val shape = RoundedCornerShape(AniRadius.control)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 68.dp)
                            .clip(shape)
                            .background(
                                when {
                                    selected -> MaterialTheme.colorScheme.primary
                                    cell.isToday -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                                    else -> Color.Transparent
                                },
                            )
                            .then(
                                if (!selected && cell.isToday) {
                                    Modifier.border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                        shape = shape,
                                    )
                                } else {
                                    Modifier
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
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = date.format(dayFormatter),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.80f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier.height(12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                cell.isToday -> Text(
                                    text = "TODAY",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                    ),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    maxLines = 1,
                                )
                                cell.count > 0 -> Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                )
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
