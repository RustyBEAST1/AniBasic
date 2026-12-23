package app.anibasic.android.ui.screens.collections

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anibasic.android.domain.model.AnimeCollection
import app.anibasic.android.domain.repository.Phase3Repository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CollectionsUiState(
    val isLoading: Boolean = true,
    val collections: List<AnimeCollection> = emptyList(),
    val editorOpen: Boolean = false,
    val editing: AnimeCollection? = null,
    val pendingDelete: AnimeCollection? = null,
    val message: String? = null,
)

/**
 * Custom collections list. Collections hold display snapshots only; creating, editing or deleting
 * one never touches library entries or cached anime.
 */
@HiltViewModel
class CollectionsViewModel @Inject constructor(
    private val phase3Repository: Phase3Repository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CollectionsUiState())
    val uiState: StateFlow<CollectionsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            phase3Repository.observeCollections().collect { list ->
                _uiState.value = _uiState.value.copy(isLoading = false, collections = list)
            }
        }
    }

    fun openCreate() {
        _uiState.value = _uiState.value.copy(editorOpen = true, editing = null, message = null)
    }

    fun openEdit(collection: AnimeCollection) {
        _uiState.value = _uiState.value.copy(editorOpen = true, editing = collection, message = null)
    }

    fun dismissEditor() {
        _uiState.value = _uiState.value.copy(editorOpen = false, editing = null)
    }

    fun requestDelete(collection: AnimeCollection) {
        _uiState.value = _uiState.value.copy(pendingDelete = collection)
    }

    fun dismissDelete() {
        _uiState.value = _uiState.value.copy(pendingDelete = null)
    }

    fun dismissMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    fun saveCollection(
        id: Long?,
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
            val message = if (id == null) {
                val newId = phase3Repository.createCollection(cleanName, description, trimmedCover, accentColor)
                if (newId == -1L) {
                    "Couldn't create the collection."
                } else {
                    // createCollection has no public flag, so the optional sharing flag is applied right after.
                    if (isPublic) {
                        phase3Repository.updateCollection(newId, cleanName, description, trimmedCover, accentColor, true)
                    }
                    "Created \"$cleanName\"."
                }
            } else {
                phase3Repository.updateCollection(id, cleanName, description, trimmedCover, accentColor, isPublic)
                "Saved \"$cleanName\"."
            }
            _uiState.value = _uiState.value.copy(editorOpen = false, editing = null, message = message)
        }
    }

    fun confirmDelete() {
        val target = _uiState.value.pendingDelete ?: return
        viewModelScope.launch {
            phase3Repository.deleteCollection(target.id)
            _uiState.value = _uiState.value.copy(
                pendingDelete = null,
                message = "Deleted \"${target.name}\". Your library and tracked anime were not touched.",
            )
        }
    }
}
