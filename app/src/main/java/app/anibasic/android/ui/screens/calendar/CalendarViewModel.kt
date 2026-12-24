package app.anibasic.android.ui.screens.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anibasic.android.core.runSuspendCatching
import app.anibasic.android.data.local.datastore.KeyValueStore
import app.anibasic.android.domain.model.AiringEpisode
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.CachedSchedule
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.LibrarySort
import app.anibasic.android.domain.model.ScheduleState
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.phase3.CalendarEvent
import app.anibasic.android.domain.phase3.CalendarHiddenIds
import app.anibasic.android.domain.phase3.CalendarPlanner
import app.anibasic.android.domain.phase3.CalendarScheduleEntry
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.repository.Phase3Repository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

enum class CalendarMode(val label: String) {
    MONTH("Month"),
    WEEK("Week"),
    UPCOMING("Upcoming"),
}

data class CalendarAnimeFilter(val animeId: Long, val title: String)

data class CalendarDayCell(
    val date: LocalDate?,
    val count: Int,
    val isToday: Boolean,
)

data class CalendarUnavailable(val anime: Anime, val state: ScheduleState)

data class CalendarUiState(
    val isLoading: Boolean = true,
    val mode: CalendarMode = CalendarMode.WEEK,
    val month: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val today: LocalDate = LocalDate.now(),
    val seasonFilter: AnimeSeason? = null,
    val seasons: List<AnimeSeason> = emptyList(),
    val events: List<CalendarEvent> = emptyList(),
    val nextEvent: CalendarEvent? = null,
    val selectedDayEvents: List<CalendarEvent> = emptyList(),
    val upcoming: List<CalendarEvent> = emptyList(),
    val monthCells: List<CalendarDayCell> = emptyList(),
    val weekDays: List<CalendarDayCell> = emptyList(),
    val filters: List<CalendarAnimeFilter> = emptyList(),
    val selectedAnimeId: Long? = null,
    val hiddenTitles: List<Pair<Long, String>> = emptyList(),
    val unavailable: List<CalendarUnavailable> = emptyList(),
    val watchingCount: Int = 0,
    val hasCachedSchedule: Boolean = false,
    val lastRefreshedAt: Long? = null,
    val isRefreshing: Boolean = false,
    val message: String? = null,
)

/**
 * Release Calendar state. Events come only from verified provider airing timestamps cached by
 * Phase3Repository for titles in the Watching list; titles without a schedule are listed as
 * unavailable and never get invented dates. Hidden titles are stored in DataStore.
 */
@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val phase3Repository: Phase3Repository,
    private val libraryRepository: LibraryRepository,
    private val keyValueStore: KeyValueStore,
) : ViewModel() {

    private val zone: ZoneId = ZoneId.systemDefault()
    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private var watching: List<LibraryItem> = emptyList()
    private var libraryLoaded = false
    private var schedules: Map<Long, CachedSchedule> = emptyMap()
    private var hiddenIds: Set<Long> = emptySet()
    private var hiddenLoaded = false
    private var selectedAnimeId: Long? = null
    private var selectedDate: LocalDate = LocalDate.now(zone)
    private var month: YearMonth = YearMonth.now(zone)
    private var weekOffset: Int = 0
    private var mode: CalendarMode = CalendarMode.WEEK
    private var seasonFilter: AnimeSeason? = null
    private var isRefreshing = false
    private var message: String? = null

    init {
        viewModelScope.launch {
            hiddenIds = CalendarHiddenIds.decode(runSuspendCatching { keyValueStore.get(CalendarHiddenIds.KEY) }.getOrNull())
            hiddenLoaded = true
            recompute()
        }
        viewModelScope.launch {
            libraryRepository.observeLibrary(
                LibraryQuery(status = TrackingStatus.WATCHING, sort = LibrarySort.TITLE_ASC),
            ).collect { items ->
                watching = items
                if (selectedAnimeId != null && items.none { it.anime.id == selectedAnimeId }) {
                    selectedAnimeId = null
                }
                libraryLoaded = true
                recompute()
            }
        }
        viewModelScope.launch {
            phase3Repository.observeScheduleCache().collect { cache ->
                schedules = cache
                recompute()
            }
        }
        viewModelScope.launch {
            // First visit without any cached schedule: look schedules up once automatically.
            val items = libraryRepository.observeLibrary(LibraryQuery(status = TrackingStatus.WATCHING)).first()
            val cache = phase3Repository.observeScheduleCache().first()
            if (items.isNotEmpty() && items.none { cache[it.anime.id] != null }) {
                refreshInternal(initial = true)
            }
        }
    }

    fun setMode(next: CalendarMode) {
        if (mode == next) return
        mode = next
        recompute()
    }

    fun selectDate(date: LocalDate) {
        selectedDate = date
        recompute()
    }

    fun showPreviousMonth() {
        month = month.minusMonths(1)
        recompute()
    }

    fun showNextMonth() {
        month = month.plusMonths(1)
        recompute()
    }

    fun showPreviousWeek() {
        weekOffset -= 1
        recompute()
    }

    fun showNextWeek() {
        weekOffset += 1
        recompute()
    }

    fun goToToday() {
        val today = LocalDate.now(zone)
        month = YearMonth.from(today)
        weekOffset = 0
        selectedDate = today
        recompute()
    }

    fun selectAnime(animeId: Long?) {
        selectedAnimeId = animeId
        recompute()
    }

    /** Season selector: narrows the schedule to titles whose provider season matches. */
    fun selectSeason(season: AnimeSeason?) {
        seasonFilter = season
        recompute()
    }

    fun refresh() = refreshInternal(initial = false)

    fun hideAnime(animeId: Long) {
        if (animeId in hiddenIds) return
        hiddenIds = hiddenIds + animeId
        recompute()
        persistHidden()
    }

    fun unhideAnime(animeId: Long) {
        if (animeId !in hiddenIds) return
        hiddenIds = hiddenIds - animeId
        recompute()
        persistHidden()
    }

    private fun persistHidden() {
        val encoded = CalendarHiddenIds.encode(hiddenIds)
        viewModelScope.launch {
            runSuspendCatching { keyValueStore.put(CalendarHiddenIds.KEY, encoded) }
        }
    }

    private fun refreshInternal(initial: Boolean) {
        if (isRefreshing) return
        isRefreshing = true
        if (!initial) message = null
        recompute()
        viewModelScope.launch {
            val nowSec = System.currentTimeMillis() / 1000L
            val result = runSuspendCatching {
                phase3Repository.refreshScheduleForWatching(
                    fromEpochSeconds = nowSec - 86_400L,
                    toEpochSeconds = nowSec + 14L * 86_400L,
                )
            }.getOrNull()
            isRefreshing = false
            val currentWatching = watching
            message = when {
                result == null -> "Couldn't refresh the schedule. Showing what's saved on this device."
                currentWatching.isEmpty() -> "Add an anime to Watching to see its release schedule."
                result.refreshed == 0 && result.unavailable > 0 ->
                    "Schedule unavailable for ${result.unavailable} title${if (result.unavailable == 1) "" else "s"}. Nothing is guessed."
                result.refreshed == 0 -> null
                result.unavailable > 0 ->
                    "Updated ${result.refreshed} of ${result.refreshed + result.unavailable} titles. The rest have no provider schedule."
                else -> "Updated ${result.refreshed} title${if (result.refreshed == 1) "" else "s"}."
            }
            recompute()
        }
    }

    private fun recompute() {
        val now = System.currentTimeMillis()
        val zoneNow = LocalDate.now(zone)
        val scoped = seasonFilter?.let { season -> watching.filter { it.anime.season == season } } ?: watching
        val entries = scoped.map { item ->
            val cached = schedules[item.anime.id]
            CalendarScheduleEntry(
                anime = item.anime,
                state = cached?.stateEnum ?: ScheduleState.UNAVAILABLE,
                episodes = cached?.episodes.orEmpty().map { AiringEpisode(it.episode, it.airingAtEpochSeconds) },
            )
        }
        val allEvents = CalendarPlanner.events(entries, hiddenIds, zone)
        val filtered = if (selectedAnimeId != null) {
            allEvents.filter { it.anime.id == selectedAnimeId }
        } else {
            allEvents
        }
        val countsByDate = filtered.groupingBy { it.localDateTime.toLocalDate() }.eachCount()
        val titleById = watching.associate { it.anime.id to it.anime.preferredTitle }
        _uiState.value = CalendarUiState(
            isLoading = !libraryLoaded,
            mode = mode,
            month = month,
            selectedDate = selectedDate,
            today = zoneNow,
            seasonFilter = seasonFilter,
            seasons = watching.map { it.anime.season }
                .filter { it != AnimeSeason.UNKNOWN }
                .distinct(),
            events = filtered,
            nextEvent = CalendarPlanner.nextEvent(filtered, now),
            selectedDayEvents = CalendarPlanner.eventsOnDate(filtered, selectedDate),
            upcoming = CalendarPlanner.upcomingEvents(filtered, now),
            monthCells = CalendarPlanner.monthCells(month).map { date ->
                CalendarDayCell(
                    date = date,
                    count = if (date == null) 0 else countsByDate[date] ?: 0,
                    isToday = date == zoneNow,
                )
            },
            weekDays = CalendarPlanner.weekDays(zoneNow, weekOffset).map { date ->
                CalendarDayCell(
                    date = date,
                    count = countsByDate[date] ?: 0,
                    isToday = date == zoneNow,
                )
            },
            filters = scoped.map { CalendarAnimeFilter(it.anime.id, it.anime.preferredTitle) },
            selectedAnimeId = selectedAnimeId,
            hiddenTitles = if (hiddenLoaded) {
                hiddenIds.map { it to calendarHiddenTitleLabel(it, titleById) }.sortedBy { it.second }
            } else {
                emptyList()
            },
            unavailable = entries.filter { it.state != ScheduleState.OK }
                .map { CalendarUnavailable(it.anime, it.state) },
            watchingCount = watching.size,
            hasCachedSchedule = watching.any { schedules[it.anime.id] != null },
            lastRefreshedAt = watching.mapNotNull { schedules[it.anime.id]?.fetchedAt }.maxOrNull(),
            isRefreshing = isRefreshing,
            message = message,
        )
    }
}

/** Display label for a hidden calendar title, falling back to the numeric id when it is no longer loaded. */
internal fun calendarHiddenTitleLabel(animeId: Long, titleById: Map<Long, String>): String =
    titleById[animeId] ?: "Anime #$animeId"
