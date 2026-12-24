package app.anibasic.android.ui.screens.details

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import app.anibasic.android.core.AppResult
import app.anibasic.android.core.userMessage
import app.anibasic.android.data.repository.PreferencesRepositoryImpl
import app.anibasic.android.domain.artwork.ArtworkPolicy
import app.anibasic.android.domain.artwork.ResolvedArtwork
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.CreditKind
import app.anibasic.android.domain.model.CreditProfile
import app.anibasic.android.domain.model.LibraryEntry
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.RelatedAnime
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.model.UserPreferences
import app.anibasic.android.domain.repository.AnimeRepository
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.usecase.AddToLibraryUseCase
import app.anibasic.android.domain.usecase.ResolveArtworkUseCase
import app.anibasic.android.domain.usecase.UpdateEpisodeProgressUseCase
import app.anibasic.android.ui.theme.AnimeAtmosphere
import app.anibasic.android.ui.theme.AtmosphereExtractor
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AnimeDetailsUiState(
    val anime: Anime? = null,
    val libraryEntry: LibraryEntry? = null,
    val resolvedArtwork: ResolvedArtwork? = null,
    val atmosphere: AnimeAtmosphere? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    /** Mirrors the persisted "Show Anime Trailers" preference; false hides the section entirely. */
    val showTrailers: Boolean = true,
    /** True while a related title is being resolved and opened. */
    val relatedLoading: Boolean = false,
    /** Set once a related title has a local AniBasic id; the screen navigates and consumes it. */
    val relatedTargetId: Long? = null,
)

private data class RelatedRequestState(
    val targetId: Long? = null,
    val loading: Boolean = false,
)

/**
 * State of the credit sheet's provider profile. [kind] and [remoteId] identify which credit the
 * state belongs to so the screen can ignore a late answer for a sheet the user already replaced.
 */
data class CreditProfileUiState(
    val kind: CreditKind? = null,
    val remoteId: Int? = null,
    val isLoading: Boolean = false,
    val profile: CreditProfile? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class AnimeDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
    private val animeRepository: AnimeRepository,
    private val libraryRepository: LibraryRepository,
    private val addToLibrary: AddToLibraryUseCase,
    private val updateEpisodeProgress: UpdateEpisodeProgressUseCase,
    private val resolveArtwork: ResolveArtworkUseCase,
    private val preferencesRepository: PreferencesRepositoryImpl,
) : ViewModel() {

    private val animeId: Long = savedStateHandle.get<Long>("animeId") ?: 0L
    private val atmosphereState = MutableStateFlow<AnimeAtmosphere?>(null)
    private val artworkState = MutableStateFlow<ResolvedArtwork?>(null)
    private val loadingState = MutableStateFlow(true)
    private val errorState = MutableStateFlow<String?>(null)
    private val messageState = MutableStateFlow<String?>(null)
    private val prefsState = MutableStateFlow(UserPreferences())
    private val relatedState = MutableStateFlow(RelatedRequestState())
    private val creditState = MutableStateFlow(CreditProfileUiState())

    /** Session-only cache (never persisted): reopening a credit is instant while the screen lives. */
    private val creditCache = LinkedHashMap<Pair<CreditKind, Int>, CreditProfile>()
    private var loadJob: Job? = null
    private var atmosphereJob: Job? = null
    private var atmosphereUrl: String? = null

    /** Provider profile for the credit currently open in the sheet (loading / profile / error). */
    val creditProfile: StateFlow<CreditProfileUiState> = creditState.asStateFlow()

    val uiState: StateFlow<AnimeDetailsUiState> = combine(
        combine(
            animeRepository.observeAnime(animeId),
            libraryRepository.observeEntry(animeId),
            artworkState,
            atmosphereState,
            loadingState,
        ) { anime, libraryItem, artwork, atmosphere, isLoading ->
            AnimeDetailsUiState(
                anime = anime,
                libraryEntry = libraryItem,
                resolvedArtwork = artwork,
                atmosphere = atmosphere,
                isLoading = isLoading && anime == null,
            )
        },
        combine(errorState, messageState, prefsState, relatedState) { error, message, prefs, related ->
            ExtraState(error, message, prefs.showTrailers, related.targetId, related.loading)
        },
    ) { base, extra ->
        base.copy(
            errorMessage = if (base.anime == null) extra.error else null,
            statusMessage = extra.message,
            showTrailers = extra.showTrailers,
            relatedTargetId = extra.targetId,
            relatedLoading = extra.loading,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AnimeDetailsUiState(),
    )

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefsState.value = it }
        }
        loadDetails()
    }

    fun retry() {
        loadDetails()
    }

    fun clearStatusMessage() {
        messageState.value = null
    }

    private fun loadDetails() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (animeId <= 0L) {
                loadingState.value = false
                errorState.value = "Invalid anime identifier."
                return@launch
            }
            loadingState.value = true
            errorState.value = null
            val local = animeRepository.getAnime(animeId)
            if (local != null) {
                extractAtmosphereFor(local)
            }
            // Read the persisted preference up front so a disabled trailer setting also skips
            // requesting trailer metadata (and therefore its thumbnail) from the provider.
            val includeTrailers = preferencesRepository.get().showTrailers
            val refreshed = animeRepository.refreshAnime(animeId, includeTrailers)
            val resolved = resolveArtwork(animeId)
            if (resolved is AppResult.Success) {
                artworkState.value = resolved.data
            }
            val targetAnime = (refreshed as? AppResult.Success)?.data ?: local
            if (targetAnime != null) {
                extractAtmosphereFor(targetAnime)
            } else if (refreshed is AppResult.Failure) {
                errorState.value = refreshed.error.userMessage()
            } else {
                errorState.value = "Unable to load anime details."
            }
            loadingState.value = false
        }
    }

    fun addOrUpdateStatus(status: TrackingStatus) {
        val anime = uiState.value.anime ?: return
        viewModelScope.launch {
            if (uiState.value.libraryEntry == null) {
                addToLibrary(anime, status)
            } else {
                libraryRepository.updateStatus(anime.id, status)
            }
        }
    }

    fun removeFromLibrary() {
        viewModelScope.launch {
            libraryRepository.removeAnime(animeId)
        }
    }

    fun incrementEpisode() {
        viewModelScope.launch {
            val result = updateEpisodeProgress.increment(animeId)
            reportProgressFailure(result)
        }
    }

    fun decrementEpisode() {
        viewModelScope.launch {
            val result = updateEpisodeProgress.decrement(animeId)
            reportProgressFailure(result)
        }
    }

    /**
     * Direct numeric progress entry. Clamps to 0..total when the episode total is known; any
     * non-negative number is accepted when it is unknown (ongoing / unlisted length).
     */
    fun setEpisode(episode: Int) {
        val state = uiState.value
        val total = state.libraryEntry?.totalEpisodes ?: state.anime?.episodeCount
        val safe = if (total != null && total > 0) episode.coerceIn(0, total) else episode.coerceAtLeast(0)
        viewModelScope.launch {
            val result = updateEpisodeProgress(animeId, safe)
            reportProgressFailure(result)
        }
    }

    private fun reportProgressFailure(result: AppResult<*>) {
        if (result is AppResult.Failure) {
            messageState.value = result.error.userMessage()
        }
    }

    /**
     * Opens a provider-supplied related title inside AniBasic. Uses the cached local record when
     * one exists, otherwise fetches provider details (which persists the record) and then
     * navigates. Failures surface a message instead of navigating to a blank screen.
     */
    fun openRelated(related: RelatedAnime) {
        val remoteId = related.anilistId?.toString() ?: return
        if (relatedState.value.loading) return
        viewModelScope.launch {
            relatedState.value = RelatedRequestState(loading = true, targetId = null)
            val local = animeRepository.findLocalByProviderId(Provider.ANILIST, remoteId)
            val targetId: Long? = if (local != null) {
                local.id
            } else {
                val includeTrailers = preferencesRepository.get().showTrailers
                when (val result = animeRepository.details(Provider.ANILIST, remoteId, includeTrailers)) {
                    is AppResult.Success -> result.data.id
                    is AppResult.Failure -> {
                        messageState.value = "Couldn't open \"${related.title}\": ${result.error.userMessage()}"
                        null
                    }
                }
            }
            relatedState.value = if (targetId != null && targetId > 0L) {
                RelatedRequestState(targetId = targetId, loading = false)
            } else {
                RelatedRequestState()
            }
        }
    }

    fun consumeRelatedTarget() {
        relatedState.value = relatedState.value.copy(targetId = null)
    }

    /**
     * Opens the provider profile for [info] in the credit sheet. Credits without a provider
     * identity (old caches, other providers) simply show the existing local summary. Cached
     * profiles are shown immediately; otherwise the profile is fetched once and retried on demand.
     */
    fun openCreditProfile(info: CreditInfo) {
        val kind = info.kind
        val remoteId = info.remoteId
        if (kind == null || remoteId == null || remoteId <= 0) {
            creditState.value = CreditProfileUiState()
            return
        }
        val cached = creditCache[kind to remoteId]
        creditState.value = CreditProfileUiState(
            kind = kind,
            remoteId = remoteId,
            isLoading = cached == null,
            profile = cached,
        )
        if (cached == null) loadCreditProfile(kind, remoteId)
    }

    fun retryCreditProfile() {
        val state = creditState.value
        val kind = state.kind ?: return
        val remoteId = state.remoteId ?: return
        if (state.isLoading) return
        creditState.value = state.copy(isLoading = true, errorMessage = null)
        loadCreditProfile(kind, remoteId)
    }

    fun closeCreditProfile() {
        creditState.value = CreditProfileUiState()
    }

    private fun loadCreditProfile(kind: CreditKind, remoteId: Int) {
        viewModelScope.launch {
            val result = animeRepository.creditProfile(kind, remoteId)
            val current = creditState.value
            // A late answer for a credit the user already closed or replaced is cached, not shown.
            val stillSelected = current.kind == kind && current.remoteId == remoteId
            when (result) {
                is AppResult.Success -> {
                    cacheCreditProfile(kind, remoteId, result.data)
                    if (stillSelected) {
                        creditState.value = current.copy(
                            isLoading = false,
                            profile = result.data,
                            errorMessage = null,
                        )
                    }
                }
                is AppResult.Failure -> {
                    if (stillSelected) {
                        creditState.value = current.copy(
                            isLoading = false,
                            profile = null,
                            errorMessage = result.error.userMessage(),
                        )
                    }
                }
            }
        }
    }

    private fun cacheCreditProfile(kind: CreditKind, remoteId: Int, profile: CreditProfile) {
        val key = kind to remoteId
        if (!creditCache.containsKey(key) && creditCache.size >= CREDIT_CACHE_LIMIT) {
            creditCache.keys.firstOrNull()?.let { creditCache.remove(it) }
        }
        creditCache[key] = profile
    }

    fun updateRating(rating: Double?) {
        viewModelScope.launch {
            libraryRepository.updateRating(animeId, rating)
        }
    }

    fun toggleFavourite() {
        viewModelScope.launch {
            libraryRepository.toggleFavourite(animeId)
        }
    }

    fun updateNotes(notes: String) {
        viewModelScope.launch {
            libraryRepository.updateNotes(animeId, notes)
        }
    }

    private fun extractAtmosphereFor(anime: Anime) {
        val url = artworkState.value?.poster?.url?.takeIf(ArtworkPolicy::isValidImageUrl)
            ?: anime.posterImage?.takeIf(ArtworkPolicy::isValidImageUrl)
            ?: anime.coverImage?.takeIf(ArtworkPolicy::isValidImageUrl)
            ?: return

        // Same artwork URL is already loaded/loading: avoid a duplicate Coil request.
        if (url == atmosphereUrl && (atmosphereState.value != null || atmosphereJob?.isActive == true)) return
        atmosphereUrl = url
        atmosphereJob?.cancel()

        AtmosphereExtractor.getCached(url)?.let {
            atmosphereState.value = it
            return
        }

        atmosphereJob = viewModelScope.launch {
            val loader = context.imageLoader
            val request = ImageRequest.Builder(context)
                .data(url)
                .allowHardware(false)
                .size(200)
                .build()
            val result = loader.execute(request)
            if (result is SuccessResult) {
                val bitmap = (result.drawable as? BitmapDrawable)?.bitmap
                if (bitmap != null) {
                    atmosphereState.value = AtmosphereExtractor.extract(url, bitmap)
                }
            }
        }
    }
}

private data class ExtraState(
    val error: String?,
    val message: String?,
    val showTrailers: Boolean,
    val targetId: Long?,
    val loading: Boolean,
)

private const val CREDIT_CACHE_LIMIT = 24
