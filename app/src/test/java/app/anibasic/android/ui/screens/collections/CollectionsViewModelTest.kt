package app.anibasic.android.ui.screens.collections

import app.anibasic.android.domain.model.AnimeCollection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CollectionsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repo = FakePhase3CollectionsRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun existing(id: Long = 4L) = AnimeCollection(id = id, name = "Rainy Day", description = "Cozy picks")

    // ------------------------------------------------------------------ H-01 editor errors

    @Test
    fun `blank name keeps the editor open with an inline error and no behind dialogs message`() = runTest(testDispatcher) {
        repo.collectionsFlow.value = listOf(existing())
        val vm = CollectionsViewModel(repo)
        advanceUntilIdle()

        vm.openCreate()
        vm.saveCollection(null, "   ", "", "", 0xFFF2CE7A, false)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state.editorOpen)
        assertEquals("Couldn't save the collection: give it a name first.", state.editorError)
        assertNull(state.message)
        assertTrue(repo.created.isEmpty())
    }

    @Test
    fun `non https cover keeps the editor open with the cover validation error`() = runTest(testDispatcher) {
        val vm = CollectionsViewModel(repo)
        advanceUntilIdle()

        vm.openCreate()
        vm.saveCollection(null, "Rainy Day", "cozy", "http://example.com/cover.jpg", 0xFFF2CE7A, false)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state.editorOpen)
        assertEquals(
            "Couldn't save the collection: the cover image URL must start with https://.",
            state.editorError,
        )
        assertNull(state.message)
        assertTrue(repo.created.isEmpty())
    }

    @Test
    fun `create failure stays in the open editor then success closes it and clears the error`() = runTest(testDispatcher) {
        repo.failCreate = true
        val vm = CollectionsViewModel(repo)
        advanceUntilIdle()

        vm.openCreate()
        vm.saveCollection(null, "Rainy Day", "Cozy picks", "", 0xFFF2CE7A, false)
        advanceUntilIdle()

        var state = vm.uiState.value
        assertTrue(state.editorOpen)
        assertEquals(collectionCreateFailedMessage(), state.editorError)
        assertNull(state.message)

        // Create returning -1 (blank rejected by the repository) is also a failure inside the dialog.
        repo.failCreate = false
        repo.createResult = -1L
        vm.saveCollection(null, "Rainy Day", "Cozy picks", "", 0xFFF2CE7A, false)
        advanceUntilIdle()
        state = vm.uiState.value
        assertTrue(state.editorOpen)
        assertEquals(collectionCreateFailedMessage(), state.editorError)
        assertNull(state.message)

        repo.createResult = 12L
        vm.saveCollection(null, "Rainy Day", "Cozy picks", "", 0xFFF2CE7A, false)
        advanceUntilIdle()
        state = vm.uiState.value
        assertFalse(state.editorOpen)
        assertNull(state.editorError)
        assertNull(state.editing)
        assertEquals(collectionCreatedMessage("Rainy Day"), state.message)
    }

    @Test
    fun `edit failure stays in the open editor and success clears the stale error`() = runTest(testDispatcher) {
        repo.failUpdate = true
        val vm = CollectionsViewModel(repo)
        advanceUntilIdle()

        vm.openEdit(existing())
        vm.saveCollection(4L, "Rainy Day", "Updated", "https://example.com/c.jpg", 0xFFF2CE7A, true)
        advanceUntilIdle()

        var state = vm.uiState.value
        assertTrue(state.editorOpen)
        assertEquals(collectionSaveFailedMessage(), state.editorError)
        assertNull(state.message)
        assertTrue(repo.updated.isEmpty())

        repo.failUpdate = false
        vm.requestDelete(existing())
        vm.dismissDelete()
        vm.saveCollection(4L, "Rainy Day", "Updated", "https://example.com/c.jpg", 0xFFF2CE7A, true)
        advanceUntilIdle()

        state = vm.uiState.value
        assertFalse(state.editorOpen)
        assertNull(state.editorError)
        assertEquals(collectionSavedMessage("Rainy Day"), state.message)
        assertEquals(1, repo.updated.size)
        assertTrue(repo.updated.single().isPublic)
    }

    @Test
    fun `dismissing and reopening the editor clears the stale validation error`() = runTest(testDispatcher) {
        val vm = CollectionsViewModel(repo)
        advanceUntilIdle()

        vm.openCreate()
        vm.saveCollection(null, "", "", "", 0xFFF2CE7A, false)
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.editorError)

        vm.dismissEditor()
        val dismissed = vm.uiState.value
        assertFalse(dismissed.editorOpen)
        assertNull(dismissed.editorError)

        vm.openCreate()
        val reopened = vm.uiState.value
        assertTrue(reopened.editorOpen)
        assertNull(reopened.editorError)
        assertNull(reopened.message)
    }

    @Test
    fun `delete failure surfaces a screen message because the confirmation dialog is gone`() = runTest(testDispatcher) {
        repo.failDelete = true
        val vm = CollectionsViewModel(repo)
        advanceUntilIdle()

        vm.requestDelete(existing())
        vm.confirmDelete()
        advanceUntilIdle()

        val failed = vm.uiState.value
        assertNull(failed.pendingDelete)
        assertEquals(collectionDeleteFailedMessage(), failed.message)

        repo.failDelete = false
        vm.requestDelete(existing())
        vm.confirmDelete()
        advanceUntilIdle()

        val deleted = vm.uiState.value
        assertNull(deleted.pendingDelete)
        assertEquals(collectionDeletedMessage("Rainy Day"), deleted.message)
        assertEquals(listOf(4L), repo.deleted)
    }
}
