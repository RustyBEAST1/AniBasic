package app.anibasic.android.ui.screens.collections

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anibasic.android.core.runSuspendCatching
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
    /** Shown inside the open editor dialog; null whenever the editor has no current failure. */
    val editorError: String? = null,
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
        _uiState.value = _uiState.value.copy(
            editorOpen = true,
            editing = null,
            editorError = null,
            message = null,
        )
    }

    fun openEdit(collection: AnimeCollection) {
        _uiState.value = _uiState.value.copy(
            editorOpen = true,
            editing = collection,
            editorError = null,
            message = null,
        )
    }

    fun dismissEditor() {
        _uiState.value = _uiState.value.copy(editorOpen = false, editing = null, editorError = null)
    }

    fun requestDelete(collection: AnimeCollection) {
        _uiState.value = _uiState.value.copy(pendingDelete = collection, message = null)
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
        val validationError = collectionValidationError(name, coverImageUrl)
        if (validationError != null) {
            // Keep the editor open and show the reason inside it; never behind the dialog.
            _uiState.value = _uiState.value.copy(editorError = validationError, message = null)
            return
        }
        viewModelScope.launch {
            val cleanName = name.trim()
            val trimmedCover = normalizedCollectionCover(coverImageUrl)
            if (id == null) {
                val created = runSuspendCatching {
                    phase3Repository.createCollection(cleanName, description, trimmedCover, accentColor)
                }
                val newId = created.getOrNull()
                if (newId == null || newId == -1L) {
                    _uiState.value = _uiState.value.copy(
                        editorOpen = true,
                        editorError = collectionCreateFailedMessage(),
                        message = null,
                    )
                    return@launch
                }
                // createCollection has no public flag, so the optional sharing flag is applied right after.
                if (isPublic) {
                    runSuspendCatching {
                        phase3Repository.updateCollection(newId, cleanName, description, trimmedCover, accentColor, true)
                    }
                }
                _uiState.value = _uiState.value.copy(
                    editorOpen = false,
                    editing = null,
                    editorError = null,
                    message = collectionCreatedMessage(cleanName),
                )
            } else {
                val saved = runSuspendCatching {
                    phase3Repository.updateCollection(id, cleanName, description, trimmedCover, accentColor, isPublic)
                }
                if (saved.isFailure) {
                    _uiState.value = _uiState.value.copy(
                        editorOpen = true,
                        editorError = collectionSaveFailedMessage(),
                        message = null,
                    )
                    return@launch
                }
                _uiState.value = _uiState.value.copy(
                    editorOpen = false,
                    editing = null,
                    editorError = null,
                    message = collectionSavedMessage(cleanName),
                )
            }
        }
    }

    fun confirmDelete() {
        val target = _uiState.value.pendingDelete ?: return
        viewModelScope.launch {
            val deleted = runSuspendCatching { phase3Repository.deleteCollection(target.id) }
            _uiState.value = if (deleted.isSuccess) {
                _uiState.value.copy(
                    pendingDelete = null,
                    message = collectionDeletedMessage(target.name),
                )
            } else {
                _uiState.value.copy(
                    pendingDelete = null,
                    message = collectionDeleteFailedMessage(),
                )
            }
        }
    }
}
