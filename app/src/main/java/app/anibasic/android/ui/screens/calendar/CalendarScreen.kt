package app.anibasic.android.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.phase3.CalendarEvent
import app.anibasic.android.domain.phase3.CalendarPlanner
import app.anibasic.android.ui.components.AniListPosterImage
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.CalendarSkeleton
import app.anibasic.android.ui.components.SegmentProgressBar
import app.anibasic.android.ui.components.StatusBadge
import app.anibasic.android.ui.components.adaptiveStatusColor
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.LocalAniInsets
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.LocalAppSpacing
import app.anibasic.android.ui.theme.RatingGold
import app.anibasic.android.ui.theme.aniContentSurface
import app.anibasic.android.ui.theme.pressScale
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Release Calendar - Month, Week and Upcoming views of verified airing times for titles in
 * Watching. All timestamps are converted from epoch seconds to the device's local time zone by
 * CalendarPlanner; titles without a provider schedule are shown as unavailable, never estimated.
 * Gilded Night layout: compact header, solid navigation and cards, lazy keyed schedule rows.
 */
@Composable
fun CalendarScreen(
    onOpenAnime: (Long) -> Unit,
    onOpenNotifications: () -> Unit = {},
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val spacing = LocalAppSpacing.current
    val today = state.today
    val tomorrowEvents = remember(state.events, today) {
        CalendarPlanner.eventsOnDate(state.events, today.plusDays(1))
    }
    val airingTitles = remember(state.events) { state.events.map { it.anime.id }.distinct().size }
    val seasonLabel = (state.seasonFilter ?: AnimeSeason.fromMonth(today.monthValue)).label
    val scheduleSubtitle = calendarSubtitle(seasonLabel, today.year, airingTitles)
    val emptyCopy = calendarEmptyState(state.isLoading, state.watchingCount)
    val upcomingEvents = remember(state.upcoming, state.today) {
        calendarUpcomingEvents(state.upcoming, System.currentTimeMillis())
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
    val stillUpcoming = remember(upcomingEvents, nowMillis) {
        calendarUpcomingEvents(upcomingEvents, nowMillis)
    }
    val upcomingDays = remember(stillUpcoming) { calendarGroupUpcoming(stillUpcoming) }

    AniScreenScaffold {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = 4.dp,
                bottom = LocalAniInsets.current.contentBottom,
            ),
        ) {
            item(key = "cal_header") {
                AniScreenHeader(
                    title = CALENDAR_TITLE,
                    subtitle = if (state.isLoading) null else scheduleSubtitle,
                    statusBarsPadding = false,
                    applyHorizontalPadding = false,
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            CalendarIconButton(
                                icon = Icons.Rounded.Refresh,
                                contentDescription = if (state.isRefreshing) "Refreshing schedule" else "Refresh schedule",
                                onClick = { viewModel.refresh() },
                                showProgress = state.isRefreshing,
                            )
                            CalendarIconButton(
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
                    CalendarSkeleton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        monthView = state.mode == CalendarMode.MONTH,
                    )
                }
                return@LazyColumn
            }

            if (emptyCopy != null) {
                item(key = "cal_empty") {
                    CalendarEmptyStateCard(
                        copy = emptyCopy,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
                return@LazyColumn
            }

            item(key = "cal_modes") {
                CalendarModeSelector(
                    mode = state.mode,
                    onSetMode = { viewModel.setMode(it) },
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            item(key = "cal_filters") {
                CalendarFilterRow(
                    state = state,
                    onSelectSeason = { viewModel.selectSeason(it) },
                    onSelectAnime = { viewModel.selectAnime(it) },
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            state.message?.let { message ->
                item(key = "cal_message") {
                    CalendarStatusMessage(
                        message = message,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }

            when (state.mode) {
                CalendarMode.MONTH -> {
                    item(key = "cal_month_grid") {
                        MonthCard(
                            state = state,
                            onPrevious = { viewModel.showPreviousMonth() },
                            onNext = { viewModel.showNextMonth() },
                            onToday = { viewModel.goToToday() },
                            onSelectDate = { viewModel.selectDate(it) },
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                    item(key = "cal_day_heading") {
                        SelectedDayHeading(
                            text = calendarSelectedDayHeading(
                                date = state.selectedDate,
                                today = today,
                                count = state.selectedDayEvents.size,
                                includeDate = true,
                            ),
                            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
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
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                    dayTimeline(
                        events = state.selectedDayEvents,
                        onOpenAnime = onOpenAnime,
                        onHide = { viewModel.hideAnime(it) },
                    )
                    if (state.selectedDate == today && tomorrowEvents.isNotEmpty()) {
                        item(key = "cal_tomorrow_preview") {
                            TomorrowPreviewCard(
                                events = tomorrowEvents,
                                today = today,
                                onClick = { viewModel.selectDate(today.plusDays(1)) },
                            )
                        }
                    }
                }

                CalendarMode.WEEK -> {
                    item(key = "cal_week_strip") {
                        WeekCard(
                            state = state,
                            onPrevious = { viewModel.showPreviousWeek() },
                            onNext = { viewModel.showNextWeek() },
                            onToday = { viewModel.goToToday() },
                            onSelectDate = { viewModel.selectDate(it) },
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                    item(key = "cal_day_heading") {
                        SelectedDayHeading(
                            text = calendarSelectedDayHeading(
                                date = state.selectedDate,
                                today = today,
                                count = state.selectedDayEvents.size,
                                includeDate = false,
                            ),
                            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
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
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                    dayTimeline(
                        events = state.selectedDayEvents,
                        onOpenAnime = onOpenAnime,
                        onHide = { viewModel.hideAnime(it) },
                    )
                    val weekTotal = calendarWeekEpisodeCount(state.weekDays)
                    val remainingThisWeek = (weekTotal - state.selectedDayEvents.size).coerceAtLeast(0)
                    if (remainingThisWeek > 0) {
                        item(key = "cal_week_remaining") {
                            CalendarWeekRemainingRow(
                                label = calendarWeekRemainingLabel(remainingThisWeek),
                                modifier = Modifier.padding(top = 12.dp),
                            )
                        }
                    }
                    if (state.selectedDate == today && tomorrowEvents.isNotEmpty()) {
                        item(key = "cal_tomorrow_preview") {
                            TomorrowPreviewCard(
                                events = tomorrowEvents,
                                today = today,
                                onClick = { viewModel.selectDate(today.plusDays(1)) },
                            )
                        }
                    }
                }

                CalendarMode.UPCOMING -> {
                    item(key = "cal_upcoming_heading") {
                        UpcomingSummaryHeading(
                            events = stillUpcoming,
                            modifier = Modifier.padding(top = 16.dp),
                        )
                    }
                    if (stillUpcoming.isEmpty()) {
                        item(key = "cal_upcoming_empty") {
                            CalendarEmptyMessageCard(
                                message = calendarUpcomingEmptyMessage(state.hasCachedSchedule),
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    } else {
                        upcomingDays.forEach { day ->
                            item(key = calendarUpcomingDayKey(day.date)) {
                                UpcomingDayHeadingRow(
                                    label = calendarUpcomingDayHeading(day.date, today),
                                    countLabel = calendarUpcomingDayCount(day.titleCount),
                                    modifier = Modifier.padding(top = 18.dp),
                                )
                            }
                            day.events.forEachIndexed { index, event ->
                                item(key = calendarUpcomingTimeKey(event)) {
                                    EventTimeLabel(
                                        event = event,
                                        nowMillis = nowMillis,
                                        today = today,
                                        modifier = Modifier.padding(
                                            top = if (index == 0) 8.dp else 12.dp,
                                            bottom = 4.dp,
                                        ),
                                    )
                                }
                                item(key = calendarUpcomingEventKey(event)) {
                                    UpcomingEventRow(
                                        event = event,
                                        today = today,
                                        onOpenAnime = onOpenAnime,
                                        onHide = { viewModel.hideAnime(event.anime.id) },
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
                        modifier = Modifier.padding(top = 24.dp),
                    )
                }
            }

            if (state.hiddenTitles.isNotEmpty()) {
                item(key = "cal_hidden") {
                    HiddenSection(
                        hiddenTitles = state.hiddenTitles,
                        onUnhide = { viewModel.unhideAnime(it) },
                        modifier = Modifier.padding(top = 24.dp),
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Header actions, mode selector and filters
// ---------------------------------------------------------------------------------------------

@Composable
private fun CalendarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    showProgress: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(48.dp)
            .semantics {
                role = Role.Button
                this.contentDescription = contentDescription
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .pressScale(interaction, 0.92f)
                .aniContentSurface(shape = CircleShape, raised = true),
            contentAlignment = Alignment.Center,
        ) {
            if (showProgress) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun CalendarModeSelector(
    mode: CalendarMode,
    onSetMode: (CalendarMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = AniShapes.pill, raised = false)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CalendarMode.entries.forEach { option ->
            CalendarModeTab(
                label = calendarModeLabel(option),
                selected = option == mode,
                onClick = { onSetMode(option) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CalendarModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = AniShapes.pill
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(interaction, 0.96f)
            .clip(shape)
            .then(if (selected) Modifier.background(MaterialTheme.colorScheme.primary, shape) else Modifier)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CalendarFilterRow(
    state: CalendarUiState,
    onSelectSeason: (AnimeSeason?) -> Unit,
    onSelectAnime: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val seasonLabel = calendarSeasonFilterLabel(state.seasonFilter)
    val titleLabel = calendarTitleFilterLabel(state.selectedAnimeId, state.filters)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CalendarFilterMenuChip(
            label = seasonLabel,
            contentDescription = calendarSeasonFilterDescription(state.seasonFilter),
            icon = Icons.Rounded.Tune,
            active = state.seasonFilter != null,
        ) { dismiss ->
            CalendarMenuItem(
                label = CALENDAR_ALL_SEASONS,
                selected = state.seasonFilter == null,
                onClick = {
                    dismiss()
                    onSelectSeason(null)
                },
            )
            state.seasons.forEach { season ->
                CalendarMenuItem(
                    label = season.label,
                    selected = season == state.seasonFilter,
                    onClick = {
                        dismiss()
                        onSelectSeason(season)
                    },
                )
            }
        }
        CalendarFilterMenuChip(
            label = titleLabel,
            contentDescription = calendarTitleFilterDescription(state.selectedAnimeId, state.filters),
            icon = Icons.Rounded.FilterList,
            active = state.selectedAnimeId != null,
        ) { dismiss ->
            CalendarMenuItem(
                label = CALENDAR_ALL_TITLES,
                selected = state.selectedAnimeId == null,
                onClick = {
                    dismiss()
                    onSelectAnime(null)
                },
            )
            state.filters.forEach { filter ->
                CalendarMenuItem(
                    label = filter.title,
                    selected = filter.animeId == state.selectedAnimeId,
                    onClick = {
                        dismiss()
                        onSelectAnime(filter.animeId)
                    },
                )
            }
        }
    }
}

@Composable
private fun CalendarFilterMenuChip(
    label: String,
    contentDescription: String,
    icon: ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    menuContent: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val shape = AniShapes.pill
    val primary = MaterialTheme.colorScheme.primary
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .widthIn(max = 236.dp)
                .pressScale(interaction, 0.97f)
                .aniContentSurface(shape = shape, raised = true)
                .then(if (active) Modifier.border(1.dp, primary.copy(alpha = 0.55f), shape) else Modifier)
                .semantics {
                    role = Role.Button
                    this.contentDescription = contentDescription
                }
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = { expanded = true },
                )
                .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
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
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = LocalAniSurfaces.current.contentSurfaceRaised,
        ) {
            menuContent { expanded = false }
        }
    }
}

@Composable
private fun CalendarMenuItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            null
        },
        onClick = onClick,
    )
}

@Composable
private fun CalendarStatusMessage(
    message: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.medium, raised = false)
            .padding(14.dp),
    ) {
        Text(
            text = CALENDAR_SCHEDULE_STATUS_LABEL,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Date navigation: month grid and week strip
// ---------------------------------------------------------------------------------------------

@Composable
private fun MonthCard(
    state: CalendarUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val monthLabel = remember(state.month) { calendarMonthLabel(state.month) }
    val cellFormatter = remember { DateTimeFormatter.ofPattern("MMMM d", Locale.getDefault()) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.large, raised = false)
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CalendarIconButton(
                icon = Icons.Rounded.ChevronLeft,
                contentDescription = calendarPreviousNavLabel(CalendarMode.MONTH),
                onClick = onPrevious,
            )
            Text(
                text = monthLabel,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            CalendarIconButton(
                icon = Icons.Rounded.ChevronRight,
                contentDescription = calendarNextNavLabel(CalendarMode.MONTH),
                onClick = onNext,
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            CALENDAR_WEEKDAY_HEADERS.forEach { day ->
                Text(
                    text = day,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        state.monthCells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { cell ->
                    MonthDayCell(
                        cell = cell,
                        selectedDate = state.selectedDate,
                        cellFormatter = cellFormatter,
                        onSelectDate = onSelectDate,
                        modifier = Modifier.weight(1f),
                    )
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
            CalendarTextButton(
                text = CALENDAR_TODAY_LABEL,
                onClick = onToday,
            )
        }
    }
}

@Composable
private fun MonthDayCell(
    cell: CalendarDayCell,
    selectedDate: LocalDate,
    cellFormatter: DateTimeFormatter,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val date = cell.date
    if (date == null) {
        Spacer(
            modifier
                .heightIn(min = 48.dp),
        )
        return
    }
    val dayState = calendarDayState(date, selectedDate, cell.isToday)
    val selected = dayState == CalendarDayState.SELECTED || dayState == CalendarDayState.SELECTED_TODAY
    val shape = RoundedCornerShape(AniRadius.control)
    val primary = MaterialTheme.colorScheme.primary
    val description = buildString {
        append(date.format(cellFormatter))
        if (cell.isToday) append(", today")
        if (cell.count > 0) {
            append(", ${cell.count} episode${if (cell.count == 1) "" else "s"}")
        } else {
            append(", nothing scheduled")
        }
    }
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .padding(2.dp)
            .clip(shape)
            .background(
                when (dayState) {
                    CalendarDayState.SELECTED, CalendarDayState.SELECTED_TODAY -> primary.copy(alpha = 0.18f)
                    CalendarDayState.TODAY, CalendarDayState.NORMAL -> Color.Transparent
                },
            )
            .then(
                when (dayState) {
                    CalendarDayState.SELECTED, CalendarDayState.SELECTED_TODAY ->
                        Modifier.border(1.dp, primary.copy(alpha = 0.68f), shape)
                    CalendarDayState.TODAY ->
                        Modifier.border(1.dp, primary.copy(alpha = 0.32f), shape)
                    CalendarDayState.NORMAL -> Modifier
                },
            )
            .semantics(mergeDescendants = true) {
                role = Role.Button
                this.selected = selected
                contentDescription = description
            }
            .clickable(onClick = { onSelectDate(date) })
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected || dayState == CalendarDayState.TODAY) FontWeight.Bold else FontWeight.Normal,
            color = if (dayState == CalendarDayState.NORMAL) {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f)
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (cell.count > 0) primary else Color.Transparent),
        )
    }
}

@Composable
private fun WeekCard(
    state: CalendarUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val weekLabel = remember(state.weekDays) { calendarWeekRangeLabel(state.weekDays) }
    val weekTotal = remember(state.weekDays) { calendarWeekEpisodeCount(state.weekDays) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.large, raised = false)
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CalendarIconButton(
                icon = Icons.Rounded.ChevronLeft,
                contentDescription = calendarPreviousNavLabel(CalendarMode.WEEK),
                onClick = onPrevious,
            )
            Text(
                text = weekLabel,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            CalendarIconButton(
                icon = Icons.Rounded.ChevronRight,
                contentDescription = calendarNextNavLabel(CalendarMode.WEEK),
                onClick = onNext,
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.weekDays.forEach { cell ->
                WeekDayCell(
                    cell = cell,
                    selectedDate = state.selectedDate,
                    onSelectDate = onSelectDate,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = calendarEpisodeCountLabel(weekTotal),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            CalendarTextButton(
                text = CALENDAR_TODAY_LABEL,
                onClick = onToday,
            )
        }
    }
}

@Composable
private fun WeekDayCell(
    cell: CalendarDayCell,
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val date = cell.date ?: return
    val dayState = calendarDayState(date, selectedDate, cell.isToday)
    val selected = dayState == CalendarDayState.SELECTED || dayState == CalendarDayState.SELECTED_TODAY
    val shape = RoundedCornerShape(AniRadius.control)
    val primary = MaterialTheme.colorScheme.primary
    val weekdayFormatter = remember { DateTimeFormatter.ofPattern("EEE", Locale.US) }
    val description = buildString {
        append(date.format(weekdayFormatter))
        append(" ${date.dayOfMonth}")
        if (cell.isToday) append(", today")
        if (cell.count > 0) {
            append(", ${cell.count} episode${if (cell.count == 1) "" else "s"}")
        } else {
            append(", nothing scheduled")
        }
    }
    Column(
        modifier = modifier
            .heightIn(min = 72.dp)
            .clip(shape)
            .background(
                when (dayState) {
                    CalendarDayState.SELECTED, CalendarDayState.SELECTED_TODAY -> primary.copy(alpha = 0.18f)
                    CalendarDayState.TODAY, CalendarDayState.NORMAL -> Color.Transparent
                },
            )
            .then(
                when (dayState) {
                    CalendarDayState.SELECTED, CalendarDayState.SELECTED_TODAY ->
                        Modifier.border(1.dp, primary.copy(alpha = 0.68f), shape)
                    CalendarDayState.TODAY ->
                        Modifier.border(1.dp, primary.copy(alpha = 0.32f), shape)
                    CalendarDayState.NORMAL -> Modifier
                },
            )
            .semantics(mergeDescendants = true) {
                role = Role.Button
                this.selected = selected
                contentDescription = description
            }
            .clickable(onClick = { onSelectDate(date) })
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = date.format(weekdayFormatter),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected || dayState == CalendarDayState.TODAY) {
                primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (selected || dayState == CalendarDayState.TODAY) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Spacer(Modifier.height(4.dp))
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
                            .background(primary),
                    )
                }
            } else {
                Box(Modifier.size(4.dp))
            }
        }
    }
}

@Composable
private fun CalendarTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(interaction, 0.95f)
            .clip(AniShapes.pill)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
        )
    }
}

@Composable
private fun SelectedDayHeading(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .fillMaxWidth()
            .semantics { heading() },
    )
}

// ---------------------------------------------------------------------------------------------
// Schedule rows and secondary overview cards
// ---------------------------------------------------------------------------------------------

private fun LazyListScope.dayTimeline(
    events: List<CalendarEvent>,
    onOpenAnime: (Long) -> Unit,
    onHide: (Long) -> Unit,
) {
    if (events.isEmpty()) {
        item(key = "cal_day_empty") {
            CalendarEmptyMessageCard(
                message = CALENDAR_DAY_EMPTY_MESSAGE,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    } else {
        events.forEach { event ->
            item(key = calendarTimelineKey(event)) {
                TimelineEventRow(
                    event = event,
                    onOpen = { onOpenAnime(event.anime.id) },
                    onHide = { onHide(event.anime.id) },
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun TimelineEventRow(
    event: CalendarEvent,
    onOpen: () -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = event.anime.preferredTitle
    val meta = calendarStudioGenre(event.anime)
    val timeEpisode = calendarTimeEpisodeLabel(event.localDateTime, event.episode)
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.medium, raised = false),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .pressScale(interaction, 0.985f)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = "Open $title",
                    onClick = onOpen,
                )
                .padding(start = 10.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AniListPosterImage(
                anime = event.anime,
                contentDescription = null,
                modifier = Modifier
                    .size(width = 52.dp, height = 72.dp)
                    .clip(RoundedCornerShape(AniRadius.compact))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                sizePx = 156 to 216,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = timeEpisode,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(adaptiveStatusColor(TrackingStatus.WATCHING)),
                    )
                    Text(
                        text = TrackingStatus.WATCHING.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        CalendarIconButton(
            icon = Icons.Rounded.VisibilityOff,
            contentDescription = "Hide $title from calendar",
            onClick = onHide,
            modifier = Modifier.padding(end = 4.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NextAiringCard(
    event: CalendarEvent,
    nowMillis: Long,
    today: LocalDate,
    onOpenAnime: (Long) -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val countdown = calendarNextCountdown(event, nowMillis, today)
    val timeEpisode = calendarTimeEpisodeLabel(event.localDateTime, event.episode)
    val meta = calendarStudioGenre(event.anime)
    val progress = calendarNextProgress(event)
    val segments = calendarNextSegments(event)
    val progressLabel = calendarNextProgressLabel(event)
    val interaction = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.large
    val primary = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction, 0.985f)
            .aniContentSurface(shape = shape, raised = true)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "Open ${event.anime.preferredTitle}",
                onClick = { onOpenAnime(event.anime.id) },
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
            Box(
                modifier = Modifier
                    .clip(AniShapes.pill)
                    .background(primary.copy(alpha = 0.10f))
                    .border(1.dp, primary.copy(alpha = 0.38f), AniShapes.pill)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = countdown,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
            CalendarIconButton(
                icon = Icons.Rounded.Notifications,
                contentDescription = "Notification settings",
                onClick = onOpenNotifications,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AniListPosterImage(
                anime = event.anime,
                contentDescription = null,
                modifier = Modifier
                    .size(width = 78.dp, height = 108.dp)
                    .clip(RoundedCornerShape(AniRadius.compact))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                sizePx = 234 to 324,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = timeEpisode,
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
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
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
                activeColor = primary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = progressLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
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
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = calendarAmPmTimeText(event.localDateTime),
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
            text = calendarCountdownStatusText(event, nowMillis, today),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun UpcomingSummaryHeading(
    events: List<CalendarEvent>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = CALENDAR_UPCOMING_HEADING,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        if (events.isNotEmpty()) {
            Text(
                text = calendarUpcomingSummary(events),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun UpcomingDayHeadingRow(
    label: String,
    countLabel: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = countLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun UpcomingEventRow(
    event: CalendarEvent,
    today: LocalDate,
    onOpenAnime: (Long) -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = event.anime.preferredTitle
    val episodeLabel = calendarEpisodeNumberLabel(event.episode)
    val ratingText = event.anime.averageRating?.let { calendarFormatRating(it) }
    val whenText = calendarWhenText(event.localDateTime, today)
    val formatWhen = "${event.anime.format.label} \u00B7 $whenText"
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.medium, raised = false),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .pressScale(interaction, 0.985f)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = "Open $title",
                    onClick = { onOpenAnime(event.anime.id) },
                )
                .padding(start = 10.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AniListPosterImage(
                anime = event.anime,
                contentDescription = null,
                modifier = Modifier
                    .size(width = 62.dp, height = 86.dp)
                    .clip(RoundedCornerShape(AniRadius.control))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                sizePx = 186 to 258,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = episodeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    if (ratingText != null) {
                        Text(
                            text = "\u00B7",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Rating",
                            tint = RatingGold,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = ratingText,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Text(
                    text = formatWhen,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                StatusBadge(status = TrackingStatus.WATCHING)
            }
        }
        CalendarIconButton(
            icon = Icons.Rounded.VisibilityOff,
            contentDescription = "Hide $title from calendar",
            onClick = onHide,
            modifier = Modifier.padding(end = 4.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
    val interaction = remember { MutableInteractionSource() }
    Column(modifier = modifier.fillMaxWidth()) {
        UpcomingDayHeadingRow(
            label = calendarUpcomingDayHeading(tomorrow, today),
            countLabel = calendarUpcomingDayCount(count),
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pressScale(interaction, 0.985f)
                .aniContentSurface(shape = MaterialTheme.shapes.medium, raised = false)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = "Show tomorrow's schedule",
                    onClick = onClick,
                )
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                posters.forEach { anime ->
                    AniListPosterImage(
                        anime = anime,
                        contentDescription = null,
                        modifier = Modifier
                            .size(width = 46.dp, height = 64.dp)
                            .clip(RoundedCornerShape(AniRadius.compact))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        sizePx = 138 to 192,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = calendarEpisodeCountLabel(events.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun CalendarWeekRemainingRow(
    label: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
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
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Empty, unavailable and hidden sections
// ---------------------------------------------------------------------------------------------

@Composable
private fun CalendarEmptyStateCard(
    copy: CalendarEmptyCopy,
    modifier: Modifier = Modifier,
) {
    val gold = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.large, raised = true)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(gold.copy(alpha = 0.14f))
                .border(1.dp, gold.copy(alpha = 0.34f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = gold,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = copy.title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = copy.message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CalendarEmptyMessageCard(
    message: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .aniContentSurface(shape = MaterialTheme.shapes.medium, raised = false)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(AniRadius.compact))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CalendarSectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun UnavailableSection(
    state: CalendarUiState,
    onOpenAnime: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheduled = state.watchingCount - state.unavailable.size
    Column(modifier = modifier.fillMaxWidth()) {
        CalendarSectionHeading(
            title = CALENDAR_UNAVAILABLE_HEADING,
            subtitle = calendarUnavailableSubtitle(state.unavailable.size),
        )
        if (scheduled == 0) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Airing schedules are read from AniList only. Titles catalogued from other providers, or listings without upcoming episodes, stay off the calendar instead of receiving guessed dates.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aniContentSurface(shape = MaterialTheme.shapes.large, raised = false)
                .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
            state.unavailable.forEachIndexed { index, entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(AniRadius.compact))
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "Open ${entry.anime.preferredTitle}",
                            onClick = { onOpenAnime(entry.anime.id) },
                        )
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
                            text = calendarUnavailableReason(entry.anime.anilistId, entry.state.label),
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
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        CalendarSectionHeading(title = CALENDAR_HIDDEN_HEADING)
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aniContentSurface(shape = MaterialTheme.shapes.large, raised = false)
                .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
            hiddenTitles.forEachIndexed { index, (animeId, title) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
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
                    Spacer(Modifier.width(8.dp))
                    CalendarTextButton(
                        text = "Show again",
                        onClick = { onUnhide(animeId) },
                    )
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
