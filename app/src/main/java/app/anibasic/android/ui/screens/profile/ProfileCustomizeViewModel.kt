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
        _uiState.value = _uiState.value.copy(profile = transform(_uiState.value.profile))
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
            _uiState.value = _uiState.value.copy(
                message = "You can feature up to $MAX_FAVOURITE_ANIME favourite anime on your profile. Remove one first.",
            )
            return
        }
        edit { it.copy(favouriteAnimeIds = if (animeId in current) current - animeId else current + animeId) }
    }

    fun toggleFavouriteGenre(genre: String) {
        val current = _uiState.value.profile.favouriteGenres
        if (genre !in current && current.size >= MAX_FAVOURITE_GENRES) {
            _uiState.value = _uiState.value.copy(
                message = "You can feature up to $MAX_FAVOURITE_GENRES favourite genres. Remove one first.",
            )
            return
        }
        edit { it.copy(favouriteGenres = if (genre in current) current - genre else current + genre) }
    }

    fun save() {
        val p = _uiState.value.profile
        val avatar = p.avatarUrl?.trim()?.takeIf { it.isNotEmpty() }
        val banner = p.bannerUrl?.trim()?.takeIf { it.isNotEmpty() }
        if (avatar != null && !avatar.startsWith("https://")) {
            _uiState.value = _uiState.value.copy(message = "Avatar image URL must start with https://.")
            return
        }
        if (banner != null && !banner.startsWith("https://")) {
            _uiState.value = _uiState.value.copy(message = "Banner image URL must start with https://.")
            return
        }
        val clean = p.copy(
            displayName = p.displayName.trim().take(MAX_NAME),
            bio = p.bio.trim().take(MAX_BIO),
            avatarUrl = avatar,
            bannerUrl = banner,
            favouriteCharacter = p.favouriteCharacter.trim().take(MAX_SHORT),
            favouriteStudio = p.favouriteStudio.trim().take(MAX_SHORT),
            updatedAt = System.currentTimeMillis(),
        )
        _uiState.value = _uiState.value.copy(profile = clean)
        viewModelScope.launch {
            val saved = runSuspendCatching { phase3Repository.saveProfile(clean) }.isSuccess
            _uiState.value = _uiState.value.copy(
                message = if (saved) "Profile saved. It stays on this device - nothing is uploaded." else "Couldn't save the profile. Try again.",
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
