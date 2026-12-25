package app.anibasic.android.ui.screens.collections

import androidx.lifecycle.SavedStateHandle
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeCollection
import app.anibasic.android.domain.model.CollectionAnime
import app.anibasic.android.domain.model.LibraryEntry
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.TrackingStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
class CollectionDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repo = FakePhase3CollectionsRepository()
    private val libraryFlow = MutableStateFlow<List<LibraryItem>>(emptyList())
    private val libraryRepo = FakeCollectionsLibraryRepository(libraryFlow)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun anime(id: Long = 10L, title: String = "Frieren") = Anime(id = id, title = title)

    private fun libraryItem(id: Long = 10L, title: String = "Frieren") = LibraryItem(
        entry = LibraryEntry(animeId = id, status = TrackingStatus.WATCHING),
        anime = anime(id, title),
    )

    private fun collection(
        items: List<CollectionAnime> = emptyList(),
        description: String = "Cozy picks",
        isPublic: Boolean = false,
    ) = AnimeCollection(
        id = COLLECTION_ID,
        name = "Rainy Day",
        description = description,
        isPublic = isPublic,
        items = items,
    )

    private fun createViewModel(): CollectionDetailViewModel = CollectionDetailViewModel(
        savedStateHandle = SavedStateHandle(mapOf("collectionId" to COLLECTION_ID)),
        phase3Repository = repo,
        libraryRepository = libraryRepo,
    )

    // ------------------------------------------------------------------ H-01 picker errors

    @Test
    fun `picker add failure keeps the picker open with an inline error and no screen message`() = runTest(testDispatcher) {
        repo.collectionFlow.value = collection()
        val vm = createViewModel()
        advanceUntilIdle()

        repo.failAdd = true
        vm.openPicker()
        vm.addAnime(anime())
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state.pickerOpen)
        assertEquals("Couldn't add Frieren. Try again.", state.pickerError)
        assertNull(state.message)
        assertNull(state.editorError)
    }

    @Test
    fun `retry resends the failed title and clears the picker error on success`() = runTest(testDispatcher) {
        repo.collectionFlow.value = collection()
        val vm = createViewModel()
        advanceUntilIdle()

        repo.failAdd = true
        vm.openPicker()
        vm.addAnime(anime())
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.pickerError)

        repo.failAdd = false
        vm.retryPendingAdd()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.pickerOpen)
        assertNull(state.pickerError)
        assertEquals("Added Frieren.", state.message)
        assertEquals(2, repo.added.size)
        assertEquals(listOf(10L, 10L), repo.added.map { it.second.animeId })
    }

    @Test
    fun `dismissing the picker clears its error and drops the retry candidate`() = runTest(testDispatcher) {
        repo.collectionFlow.value = collection()
        val vm = createViewModel()
        advanceUntilIdle()

        repo.failAdd = true
        vm.openPicker()
        vm.addAnime(anime())
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.pickerError)

        vm.dismissPicker()
        val closed = vm.uiState.value
        assertFalse(closed.pickerOpen)
        assertNull(closed.pickerError)

        vm.retryPendingAdd()
        advanceUntilIdle()
        assertEquals(1, repo.added.size)
        assertFalse(vm.uiState.value.pickerOpen)
    }

    @Test
    fun `reopening the picker starts without the previous error`() = runTest(testDispatcher) {
        repo.collectionFlow.value = collection()
        val vm = createViewModel()
        advanceUntilIdle()

        repo.failAdd = true
        vm.openPicker()
        vm.addAnime(anime())
        advanceUntilIdle()
        vm.dismissPicker()

        vm.openPicker()
        val reopened = vm.uiState.value
        assertTrue(reopened.pickerOpen)
        assertNull(reopened.pickerError)
        assertNull(reopened.message)
    }

    @Test
    fun `already added closes the picker with an informational message and no picker error`() = runTest(testDispatcher) {
        repo.collectionFlow.value = collection()
        val vm = createViewModel()
        advanceUntilIdle()

        repo.addResult = false
        vm.openPicker()
        vm.addAnime(anime())
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.pickerOpen)
        assertNull(state.pickerError)
        assertEquals("Frieren is already in this collection.", state.message)
    }

    // ------------------------------------------------------------------ H-01 editor errors

    @Test
    fun `editor validation and save failure stay inside the open editor`() = runTest(testDispatcher) {
        repo.collectionFlow.value = collection()
        val vm = createViewModel()
        advanceUntilIdle()

        vm.openEditor()
        vm.saveCollection("   ", "", "", 0xFFF2CE7A, false)
        var state = vm.uiState.value
        assertTrue(state.editorOpen)
        assertEquals("Couldn't save the collection: give it a name first.", state.editorError)
        assertNull(state.message)
        assertTrue(repo.updated.isEmpty())

        vm.saveCollection("Rainy Day", "", "http://example.com/c.jpg", 0xFFF2CE7A, false)
        state = vm.uiState.value
        assertTrue(state.editorOpen)
        assertEquals(
            "Couldn't save the collection: the cover image URL must start with https://.",
            state.editorError,
        )
        assertNull(state.message)
        assertTrue(repo.updated.isEmpty())

        repo.failUpdate = true
        vm.saveCollection("Rainy Day", "Cozy picks", "https://example.com/c.jpg", 0xFFF2CE7A, false)
        advanceUntilIdle()
        state = vm.uiState.value
        assertTrue(state.editorOpen)
        assertEquals(collectionSaveFailedMessage(), state.editorError)
        assertNull(state.message)

        repo.failUpdate = false
        vm.saveCollection("Rainy Day", "Cozy picks", "https://example.com/c.jpg", 0xFFF2CE7A, true)
        advanceUntilIdle()
        state = vm.uiState.value
        assertFalse(state.editorOpen)
        assertNull(state.editorError)
        assertEquals("Saved \"Rainy Day\".", state.message)
        assertEquals(1, repo.updated.size)
        assertTrue(repo.updated.single().isPublic)
        assertEquals("https://example.com/c.jpg", repo.updated.single().coverImageUrl)
    }

    @Test
    fun `dismissing and reopening the editor clears the stale validation error`() = runTest(testDispatcher) {
        repo.collectionFlow.value = collection()
        val vm = createViewModel()
        advanceUntilIdle()

        vm.openEditor()
        vm.saveCollection("", "", "", 0xFFF2CE7A, false)
        assertNotNull(vm.uiState.value.editorError)

        vm.dismissEditor()
        val dismissed = vm.uiState.value
        assertFalse(dismissed.editorOpen)
        assertNull(dismissed.editorError)

        vm.openEditor()
        val reopened = vm.uiState.value
        assertTrue(reopened.editorOpen)
        assertNull(reopened.editorError)
        assertNull(reopened.message)
    }

    // ------------------------------------------------------------------ list operations

    @Test
    fun `remove and move failures surface screen messages and success clears stale messages`() = runTest(testDispatcher) {
        repo.collectionFlow.value = collection(
            items = listOf(
                CollectionAnime(animeId = 10L, title = "Frieren"),
                CollectionAnime(animeId = 11L, title = "Dungeon Meshi"),
            ),
        )
        val vm = createViewModel()
        advanceUntilIdle()

        repo.failRemove = true
        vm.removeAnime(10L)
        advanceUntilIdle()
        assertEquals(collectionRemoveFailedMessage(), vm.uiState.value.message)

        repo.failRemove = false
        vm.removeAnime(10L)
        advanceUntilIdle()
        assertNull(vm.uiState.value.message)

        repo.failMove = true
        vm.moveUp(11L)
        advanceUntilIdle()
        assertEquals(collectionReorderFailedMessage(), vm.uiState.value.message)

        repo.failMove = false
        vm.moveDown(11L)
        advanceUntilIdle()
        assertNull(vm.uiState.value.message)

        assertEquals(listOf(11L, 11L), repo.moved.map { it.second })
        assertEquals(listOf(-1, 1), repo.moved.map { it.third })
        assertTrue(repo.moved.all { it.first == COLLECTION_ID })
    }

    @Test
    fun `delete failure closes the dialog with a message and success marks the collection deleted`() = runTest(testDispatcher) {
        repo.collectionFlow.value = collection()
        val vm = createViewModel()
        advanceUntilIdle()

        repo.failDelete = true
        vm.requestDelete()
        vm.confirmDelete()
        advanceUntilIdle()
        var state = vm.uiState.value
        assertFalse(state.confirmDelete)
        assertFalse(state.deleted)
        assertEquals(collectionDeleteFailedMessage(), state.message)

        repo.failDelete = false
        vm.requestDelete()
        assertTrue(vm.uiState.value.confirmDelete)
        vm.confirmDelete()
        advanceUntilIdle()
        state = vm.uiState.value
        assertFalse(state.confirmDelete)
        assertTrue(state.deleted)
        assertNull(state.message)
        assertEquals(listOf(COLLECTION_ID), repo.deleted)
    }

    @Test
    fun `picker candidates exclude titles already saved in the collection`() = runTest(testDispatcher) {
        repo.collectionFlow.value = collection(items = listOf(CollectionAnime(animeId = 10L, title = "Frieren")))
        libraryFlow.value = listOf(libraryItem(10L, "Frieren"), libraryItem(11L, "Dungeon Meshi"))
        val vm = createViewModel()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Rainy Day", state.collection?.name)
        assertEquals(listOf(11L), state.libraryCandidates.map { it.anime.id })
    }

    private companion object {
        const val COLLECTION_ID = 7L
    }
}
