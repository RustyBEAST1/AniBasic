package app.anibasic.android.ui.screens.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anibasic.android.core.AppResult
import app.anibasic.android.core.userMessage
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.CreditKind
import app.anibasic.android.domain.model.CreditProfile
import app.anibasic.android.domain.repository.AnimeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CreditsUiState(
    val anime: Anime? = null,
    val isLoading: Boolean = true,
)

/**
 * Backs the Staff & Credits screen. Reads the already-persisted catalog record (with its real
 * staff, cast and studio credits) and loads provider profiles for the credit sheet on demand.
 */
@HiltViewModel
class CreditsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val animeRepository: AnimeRepository,
) : ViewModel() {

    private val animeId: Long = savedStateHandle.get<Long>("animeId") ?: 0L
    private val creditState = MutableStateFlow(CreditProfileUiState())
    private val creditCache = LinkedHashMap<Pair<CreditKind, Int>, CreditProfile>()

    val creditProfile: StateFlow<CreditProfileUiState> = creditState.asStateFlow()

    val uiState: StateFlow<CreditsUiState> = animeRepository.observeAnime(animeId)
        .map { anime -> CreditsUiState(anime = anime, isLoading = false) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CreditsUiState(),
        )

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

    private companion object {
        const val CREDIT_CACHE_LIMIT = 24
    }
}
