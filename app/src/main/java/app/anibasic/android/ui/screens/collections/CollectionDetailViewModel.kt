package app.anibasic.android.ui.screens.collections

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anibasic.android.core.runSuspendCatching
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeCollection
import app.anibasic.android.domain.model.CollectionAnime
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.LibrarySort
import app.anibasic.android.domain.repository.LibraryRepository
import app.anibasic.android.domain.repository.Phase3Repository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CollectionDetailUiState(
    val isLoading: Boolean = true,
    val collection: AnimeCollection? = null,
    val libraryCandidates: List<LibraryItem> = emptyList(),
    val pickerOpen: Boolean = false,
    /** Shown inside the open picker dialog when adding a title failed; null otherwise. */
    val pickerError: String? = null,
    val editorOpen: Boolean = false,
    /** Shown inside the open editor dialog; null whenever the editor has no current failure. */
    val editorError: String? = null,
    val confirmDelete: Boolean = false,
    val deleted: Boolean = false,
    val message: String? = null,
)

/** One collection: artwork poster list with manual reordering, add-from-library picker, edit and delete. */
@HiltViewModel
class CollectionDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val phase3Repository: Phase3Repository,
    libraryRepository: LibraryRepository,
) : ViewModel() {

    val collectionId: Long = savedStateHandle.get<Long>("collectionId") ?: -1L

    private val _uiState = MutableStateFlow(CollectionDetailUiState())
    val uiState: StateFlow<CollectionDetailUiState> = _uiState.asStateFlow()

    private var collection: AnimeCollection? = null
    private var library: List<LibraryItem> = emptyList()
    private var collectionLoaded = false
    /** Title whose add failed while the picker stayed open, so the dialog's retry can resend it. */
    private var pendingAddAnime: Anime? = null

    init {
        viewModelScope.launch {
            phase3Repository.observeCollection(collectionId).collect { value ->
                collection = value
                collectionLoaded = true
                recompute()
            }
        }
        viewModelScope.launch {
            libraryRepository.observeLibrary(LibraryQuery(sort = LibrarySort.TITLE_ASC)).collect { items ->
                library = items
                recompute()
            }
        }
    }

    private fun recompute() {
        val current = collection
        val existing = current?.items?.map { it.animeId }?.toSet().orEmpty()
        _uiState.value = _uiState.value.copy(
            isLoading = !collectionLoaded,
            collection = current,
            libraryCandidates = library.filter { it.anime.id !in existing },
        )
    }

    fun dismissMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    fun openPicker() {
        _uiState.value = _uiState.value.copy(pickerOpen = true, pickerError = null, message = null)
    }

    fun dismissPicker() {
        pendingAddAnime = null
        _uiState.value = _uiState.value.copy(pickerOpen = false, pickerError = null)
    }

    fun addAnime(anime: Anime) {
        viewModelScope.launch {
            val result = runSuspendCatching {
                phase3Repository.addAnimeToCollection(collectionId, CollectionAnime.from(anime))
            }
            when {
                result.isFailure -> {
                    pendingAddAnime = anime
                    _uiState.value = _uiState.value.copy(
                        pickerOpen = true,
                        pickerError = collectionAddFailedMessage(anime.preferredTitle),
                        message = null,
                    )
                }
                result.getOrNull() == true -> {
                    pendingAddAnime = null
                    _uiState.value = _uiState.value.copy(
                        pickerOpen = false,
                        pickerError = null,
                        message = collectionAddedMessage(anime.preferredTitle),
                    )
                }
                else -> {
                    pendingAddAnime = null
                    _uiState.value = _uiState.value.copy(
                        pickerOpen = false,
                        pickerError = null,
                        message = collectionAlreadyAddedMessage(anime.preferredTitle),
                    )
                }
            }
        }
    }

    /** Retries the last failed add from the picker's inline error panel. */
    fun retryPendingAdd() {
        val pending = pendingAddAnime ?: return
        addAnime(pending)
    }

    fun removeAnime(animeId: Long) {
        viewModelScope.launch {
            runSuspendCatching {
                phase3Repository.removeAnimeFromCollection(collectionId, animeId)
            }.onSuccess {
                _uiState.value = _uiState.value.copy(message = null)
            }.onFailure {
                _uiState.value = _uiState.value.copy(message = collectionRemoveFailedMessage())
            }
        }
    }

    fun moveUp(animeId: Long) = move(animeId, -1)

    fun moveDown(animeId: Long) = move(animeId, 1)

    private fun move(animeId: Long, direction: Int) {
        viewModelScope.launch {
            runSuspendCatching {
                phase3Repository.moveCollectionItem(collectionId, animeId, direction)
            }.onSuccess {
                _uiState.value = _uiState.value.copy(message = null)
            }.onFailure {
                _uiState.value = _uiState.value.copy(message = collectionReorderFailedMessage())
            }
        }
    }

    fun openEditor() {
        _uiState.value = _uiState.value.copy(editorOpen = true, editorError = null, message = null)
    }

    fun dismissEditor() {
        _uiState.value = _uiState.value.copy(editorOpen = false, editorError = null)
    }

    fun saveCollection(
        name: String,
        description: String,
        coverImageUrl: String?,
        accentColor: Long,
        isPublic: Boolean,
    ) {
        val validationError = collectionValidationError(name, coverImageUrl)
        if (validationError != null) {
            // Keep the editor open and show the reason inside it; never behind the dialog.
            _uiState.value = _uiState.value.copy(editorOpen = true, editorError = validationError, message = null)
            return
        }
        viewModelScope.launch {
            val cleanName = name.trim()
            val trimmedCover = normalizedCollectionCover(coverImageUrl)
            val saved = runSuspendCatching {
                phase3Repository.updateCollection(collectionId, cleanName, description, trimmedCover, accentColor, isPublic)
            }
            _uiState.value = if (saved.isSuccess) {
                _uiState.value.copy(
                    editorOpen = false,
                    editorError = null,
                    message = collectionSavedMessage(cleanName),
                )
            } else {
                _uiState.value.copy(
                    editorOpen = true,
                    editorError = collectionSaveFailedMessage(),
                    message = null,
                )
            }
        }
    }

    fun requestDelete() {
        _uiState.value = _uiState.value.copy(confirmDelete = true, message = null)
    }

    fun dismissDelete() {
        _uiState.value = _uiState.value.copy(confirmDelete = false)
    }

    fun confirmDelete() {
        viewModelScope.launch {
            val deleted = runSuspendCatching { phase3Repository.deleteCollection(collectionId) }
            _uiState.value = if (deleted.isSuccess) {
                _uiState.value.copy(confirmDelete = false, deleted = true, message = null)
            } else {
                _uiState.value.copy(confirmDelete = false, message = collectionDeleteFailedMessage())
            }
        }
    }
}
