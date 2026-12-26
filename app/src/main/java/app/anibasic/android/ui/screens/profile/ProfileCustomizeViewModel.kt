package app.anibasic.android.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anibasic.android.core.runSuspendCatching
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.LibrarySort
import app.anibasic.android.domain.model.ProfileCustomization
import app.anibasic.android.domain.model.ProfileStats
import app.anibasic.android.domain.model.ThemeMode
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.phase3.ProfileStatsCalculator
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.repository.Phase3Repository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GenreOption(val name: String, val count: Int)

data class ProfileCustomizeUiState(
    val isLoading: Boolean = true,
    val profile: ProfileCustomization = ProfileCustomization(),
    val stats: ProfileStats = ProfileStats(),
    val animeCandidates: List<LibraryItem> = emptyList(),
    val genreOptions: List<GenreOption> = emptyList(),
    val message: String? = null,
    val isSaving: Boolean = false,
)

/**
 * Profile customisation editor. The draft lives in memory and is written to the local profile
 * table on save. Nothing here touches accounts: tokens and email addresses are never part of the
 * profile model, and nothing is uploaded anywhere.
 */
@HiltViewModel
class ProfileCustomizeViewModel @Inject constructor(
    private val phase3Repository: Phase3Repository,
    libraryRepository: LibraryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileCustomizeUiState())
    val uiState: StateFlow<ProfileCustomizeUiState> = _uiState.asStateFlow()

    private var library: List<LibraryItem> = emptyList()

    init {
        viewModelScope.launch {
            val profile = runSuspendCatching { phase3Repository.getProfile() }.getOrDefault(ProfileCustomization())
            _uiState.value = _uiState.value.copy(isLoading = false, profile = profile)
        }
        viewModelScope.launch {
            libraryRepository.observeLibrary(LibraryQuery(sort = LibrarySort.UPDATED_DESC)).collect { items ->
                library = items
                recompute()
            }
        }
        viewModelScope.launch {
            libraryRepository.observeRecentActivity(200).collect { activity ->
                val stats = ProfileStatsCalculator.compute(library, activity)
                _uiState.value = _uiState.value.copy(stats = stats)
            }
        }
    }

    private fun recompute() {
        val favourites = library.filter { it.entry.isFavourite }
        val others = library.filter { !it.entry.isFavourite && it.entry.status != TrackingStatus.DROPPED }
        val candidates = (favourites + others).distinctBy { it.anime.id }.take(24)
        val genreCounts = mutableMapOf<String, Int>()
        library.filter { it.entry.status != TrackingStatus.DROPPED }.forEach { item ->
            item.anime.genres.forEach { genre -> genreCounts[genre] = (genreCounts[genre] ?: 0) + 1 }
        }
        val genres = genreCounts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(12)
            .map { GenreOption(it.key, it.value) }
        val stats = ProfileStatsCalculator.compute(library)
        _uiState.value = _uiState.value.copy(
            animeCandidates = candidates,
            genreOptions = genres,
            stats = if (_uiState.value.stats.totalEpisodesWatched == 0 && stats.totalEpisodesWatched > 0) stats else _uiState.value.stats,
        )
    }

    private fun edit(transform: (ProfileCustomization) -> ProfileCustomization) {
        // A successful edit is a new operation, so any stale notice/limit error is cleared.
        _uiState.value = _uiState.value.copy(
            profile = transform(_uiState.value.profile),
            message = null,
        )
    }

    fun setDisplayName(value: String) = edit { it.copy(displayName = value.take(MAX_NAME)) }

    fun setBio(value: String) = edit { it.copy(bio = value.take(MAX_BIO)) }

    fun setAvatarUrl(value: String) = edit { it.copy(avatarUrl = value) }

    fun setBannerUrl(value: String) = edit { it.copy(bannerUrl = value) }

    fun setFavouriteCharacter(value: String) = edit { it.copy(favouriteCharacter = value.take(MAX_SHORT)) }

    fun setFavouriteStudio(value: String) = edit { it.copy(favouriteStudio = value.take(MAX_SHORT)) }

    fun setAccentColor(color: Long) = edit { it.copy(accentColor = color) }

    fun setThemeMode(mode: ThemeMode) = edit { it.copy(themeMode = mode) }

    fun setPublic(value: Boolean) = edit { it.copy(isPublic = value) }

    fun setShowStats(value: Boolean) = edit { it.copy(showStats = value) }

    fun setShowCollections(value: Boolean) = edit { it.copy(showCollections = value) }

    fun dismissMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    fun toggleFavouriteAnime(animeId: Long) {
        val current = _uiState.value.profile.favouriteAnimeIds
        if (animeId !in current && current.size >= MAX_FAVOURITE_ANIME) {
            _uiState.value = _uiState.value.copy(message = favouriteAnimeLimitMessage())
            return
        }
        edit { it.copy(favouriteAnimeIds = if (animeId in current) current - animeId else current + animeId) }
    }

    fun toggleFavouriteGenre(genre: String) {
        val current = _uiState.value.profile.favouriteGenres
        if (genre !in current && current.size >= MAX_FAVOURITE_GENRES) {
            _uiState.value = _uiState.value.copy(message = favouriteGenreLimitMessage())
            return
        }
        edit { it.copy(favouriteGenres = if (genre in current) current - genre else current + genre) }
    }

    fun save() {
        val state = _uiState.value
        // Prevent repeated submissions while a save is running (or before the draft has loaded).
        if (state.isLoading || state.isSaving) return
        val p = state.profile
        validateProfileDraft(p)?.let { error ->
            _uiState.value = state.copy(message = error)
            return
        }
        val clean = cleanProfileForSave(p)
        _uiState.value = state.copy(
            profile = clean,
            message = null,
            isSaving = true,
        )
        viewModelScope.launch {
            val saved = runSuspendCatching { phase3Repository.saveProfile(clean) }.isSuccess
            _uiState.value = _uiState.value.copy(
                isSaving = false,
                message = if (saved) PROFILE_SAVE_SUCCESS_MESSAGE else PROFILE_SAVE_FAILURE_MESSAGE,
            )
        }
    }

    companion object {
        const val MAX_FAVOURITE_ANIME = 6
        const val MAX_FAVOURITE_GENRES = 5
        const val MAX_NAME = 40
        const val MAX_BIO = 200
        const val MAX_SHORT = 60
    }
}
