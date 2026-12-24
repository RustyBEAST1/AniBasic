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
    val editorOpen: Boolean = false,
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
        _uiState.value = _uiState.value.copy(pickerOpen = true, message = null)
    }

    fun dismissPicker() {
        _uiState.value = _uiState.value.copy(pickerOpen = false)
    }

    fun addAnime(anime: Anime) {
        viewModelScope.launch {
            val result = runSuspendCatching {
                phase3Repository.addAnimeToCollection(collectionId, CollectionAnime.from(anime))
            }
            val added = result.getOrNull()
            val message = when {
                result.isFailure -> "Couldn't add ${anime.preferredTitle}. Try again."
                added == true -> "Added ${anime.preferredTitle}."
                else -> "${anime.preferredTitle} is already in this collection."
            }
            _uiState.value = _uiState.value.copy(
                pickerOpen = result.isFailure,
                message = message,
            )
        }
    }

    fun removeAnime(animeId: Long) {
        viewModelScope.launch {
            runSuspendCatching {
                phase3Repository.removeAnimeFromCollection(collectionId, animeId)
            }.onFailure {
                _uiState.value = _uiState.value.copy(message = "Couldn't remove that title. Try again.")
            }
        }
    }

    fun moveUp(animeId: Long) = move(animeId, -1)

    fun moveDown(animeId: Long) = move(animeId, 1)

    private fun move(animeId: Long, direction: Int) {
        viewModelScope.launch {
            runSuspendCatching {
                phase3Repository.moveCollectionItem(collectionId, animeId, direction)
            }.onFailure {
                _uiState.value = _uiState.value.copy(message = "Couldn't reorder that title. Try again.")
            }
        }
    }

    fun openEditor() {
        _uiState.value = _uiState.value.copy(editorOpen = true, message = null)
    }

    fun dismissEditor() {
        _uiState.value = _uiState.value.copy(editorOpen = false)
    }

    fun saveCollection(
        name: String,
        description: String,
        coverImageUrl: String?,
        accentColor: Long,
        isPublic: Boolean,
    ) {
        viewModelScope.launch {
            val cleanName = name.trim()
            if (cleanName.isEmpty()) {
                _uiState.value = _uiState.value.copy(message = "Give the collection a name first.")
                return@launch
            }
            val trimmedCover = coverImageUrl?.trim()?.takeIf { it.isNotEmpty() }
            if (trimmedCover != null && !trimmedCover.startsWith("https://")) {
                _uiState.value = _uiState.value.copy(message = "Cover image URL must start with https://.")
                return@launch
            }
            val saved = runSuspendCatching {
                phase3Repository.updateCollection(collectionId, cleanName, description, trimmedCover, accentColor, isPublic)
            }
            _uiState.value = if (saved.isSuccess) {
                _uiState.value.copy(editorOpen = false, message = "Saved \"$cleanName\".")
            } else {
                _uiState.value.copy(message = "Couldn't save the collection. Try again.")
            }
        }
    }

    fun requestDelete() {
        _uiState.value = _uiState.value.copy(confirmDelete = true)
    }

    fun dismissDelete() {
        _uiState.value = _uiState.value.copy(confirmDelete = false)
    }

    fun confirmDelete() {
        viewModelScope.launch {
            val deleted = runSuspendCatching { phase3Repository.deleteCollection(collectionId) }
            _uiState.value = if (deleted.isSuccess) {
                _uiState.value.copy(confirmDelete = false, deleted = true)
            } else {
                _uiState.value.copy(confirmDelete = false, message = "Couldn't delete the collection. Try again.")
            }
        }
    }
}
