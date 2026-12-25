package app.anibasic.android.ui.screens.collections

import app.anibasic.android.domain.model.AnimeCollection
import app.anibasic.android.domain.model.CollectionAnime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CollectionsPresentationTest {

    private fun collection(
        name: String = "Rainy Day",
        coverImageUrl: String? = null,
        items: List<CollectionAnime> = emptyList(),
    ) = AnimeCollection(id = 1L, name = name, coverImageUrl = coverImageUrl, items = items)

    private fun item(
        id: Long = 1L,
        title: String = "Test Title",
        posterUrl: String? = null,
        genres: List<String> = listOf("Action", "Drama", "Fantasy"),
        averageRating: Double? = 8.4,
        releaseYear: Int? = 2020,
    ) = CollectionAnime(
        animeId = id,
        title = title,
        posterUrl = posterUrl,
        genres = genres,
        averageRating = averageRating,
        releaseYear = releaseYear,
    )

    // ------------------------------------------------------------------ H-02 reorder copy

    @Test
    fun `reorder instruction names the arrows and never mentions dragging`() {
        assertEquals("Use the arrows to change the order.", COLLECTION_REORDER_INSTRUCTION)
        assertFalse(COLLECTION_REORDER_INSTRUCTION.contains("drag", ignoreCase = true))
        assertFalse(COLLECTION_EMPTY_MESSAGE.contains("drag", ignoreCase = true))
        assertTrue(COLLECTION_EMPTY_MESSAGE.contains("use the arrows to change the order"))
        val subtitle = collectionOrderSubtitle(3)
        assertEquals("3 titles · Use the arrows to change the order.", subtitle)
        assertFalse(subtitle.contains("drag", ignoreCase = true))
    }

    @Test
    fun `move boundaries disable up on the first row and down on the last row`() {
        assertFalse(canMoveCollectionItemUp(0, 3))
        assertTrue(canMoveCollectionItemUp(1, 3))
        assertTrue(canMoveCollectionItemUp(2, 3))
        assertFalse(canMoveCollectionItemUp(3, 3))

        assertTrue(canMoveCollectionItemDown(0, 3))
        assertTrue(canMoveCollectionItemDown(1, 3))
        assertFalse(canMoveCollectionItemDown(2, 3))
        assertFalse(canMoveCollectionItemDown(-1, 3))

        // A single-item collection can never move in either direction.
        assertFalse(canMoveCollectionItemUp(0, 1))
        assertFalse(canMoveCollectionItemDown(0, 1))
        // Empty list guards.
        assertFalse(canMoveCollectionItemUp(0, 0))
        assertFalse(canMoveCollectionItemDown(0, 0))
    }

    @Test
    fun `arrow labels name the title and direction`() {
        assertEquals("Move Frieren up", collectionMoveUpLabel("Frieren"))
        assertEquals("Move Frieren down", collectionMoveDownLabel("Frieren"))
        assertEquals("Remove Frieren from collection", collectionRemoveLabel("Frieren"))
        assertEquals("Open Frieren", collectionOpenLabel("Frieren"))
    }

    // ------------------------------------------------------------------ H-01 validation + errors

    @Test
    fun `validation rejects blank names before any repository call`() {
        val error = collectionValidationError("   ", null)
        assertEquals("Couldn't save the collection: give it a name first.", error)
        assertEquals(error, collectionValidationError("", ""))
        assertNull(collectionValidationError("Rainy Day", null))
        assertNull(collectionValidationError(" Rainy Day ", "  "))
    }

    @Test
    fun `validation only accepts https cover links`() {
        assertEquals(
            "Couldn't save the collection: the cover image URL must start with https://.",
            collectionValidationError("Rainy Day", "http://example.com/a.jpg"),
        )
        assertNull(collectionValidationError("Rainy Day", "https://example.com/a.jpg"))
        assertNull(collectionValidationError("Rainy Day", "  https://example.com/a.jpg  "))
    }

    @Test
    fun `error messages identify the failed operation`() {
        assertTrue(collectionCreateFailedMessage().startsWith("Couldn't create the collection"))
        assertTrue(collectionSaveFailedMessage().startsWith("Couldn't save the collection"))
        assertTrue(collectionDeleteFailedMessage().startsWith("Couldn't delete the collection"))
        assertEquals("Couldn't add Frieren. Try again.", collectionAddFailedMessage("Frieren"))
        assertEquals("Frieren is already in this collection.", collectionAlreadyAddedMessage("Frieren"))
        assertTrue(collectionRemoveFailedMessage().startsWith("Couldn't remove that title"))
        assertTrue(collectionReorderFailedMessage().startsWith("Couldn't reorder that title"))
    }

    @Test
    fun `success messages are specific and do not reuse error copy`() {
        assertEquals("Created \"Rainy Day\".", collectionCreatedMessage("Rainy Day"))
        assertEquals("Saved \"Rainy Day\".", collectionSavedMessage("Rainy Day"))
        assertTrue(collectionDeletedMessage("Rainy Day").contains("library and tracked anime were not touched"))
        assertEquals("Added Frieren.", collectionAddedMessage("Frieren"))
    }

    @Test
    fun `delete dialog copy uses the real saved title count and promises library safety`() {
        assertEquals("Delete \"Rainy Day\"?", deleteCollectionTitle("Rainy Day"))
        val one = deleteCollectionMessage(collection(items = listOf(item())))
        assertTrue(one.contains("1 saved title"))
        assertFalse(one.contains("1 saved titles"))
        assertTrue(one.contains("Nothing is removed from your library"))
        val many = deleteCollectionMessage(collection(items = listOf(item(1), item(2))))
        assertTrue(many.contains("2 saved titles"))
    }

    // ------------------------------------------------------------------ presentation helpers

    @Test
    fun `count subtitle and visibility labels use real state`() {
        assertEquals("Loading collections…", collectionsSubtitle(3, isLoading = true))
        assertEquals("Saved on this device - separate from your tracking statuses", collectionsSubtitle(0))
        assertEquals("1 collection saved on this device", collectionsSubtitle(1))
        assertEquals("3 collections saved on this device", collectionsSubtitle(3))
        assertEquals("1 title", collectionCountLabel(1))
        assertEquals("2 titles", collectionCountLabel(2))
        assertEquals("0 titles", collectionCountLabel(-4))
        assertEquals("Private", collectionVisibilityLabel(false))
        assertEquals("Marked public", collectionVisibilityLabel(true))
    }

    @Test
    fun `cover falls back to the first poster then to a safe initial`() {
        val withCover = collection(coverImageUrl = "https://example.com/cover.jpg", items = listOf(item(posterUrl = "https://example.com/p1.jpg")))
        assertEquals("https://example.com/cover.jpg", collectionCoverUrl(withCover))
        val blankCover = collection(coverImageUrl = "  ", items = listOf(item(posterUrl = "https://example.com/p1.jpg")))
        assertEquals("https://example.com/p1.jpg", collectionCoverUrl(blankCover))
        val empty = collection(items = listOf(item(posterUrl = null)))
        assertNull(collectionCoverUrl(empty))
        assertEquals("R", collectionInitial(" rainy day"))
        assertEquals("?", collectionInitial("   "))
        assertNull(normalizedCollectionCover("   "))
        assertEquals("https://x", normalizedCollectionCover(" https://x "))
    }

    @Test
    fun `editor title and confirm label distinguish create from edit`() {
        assertEquals("New collection", collectionEditorTitle(null))
        assertEquals("Create", collectionEditorConfirmLabel(null))
        val existing = collection()
        assertEquals("Edit collection", collectionEditorTitle(existing))
        assertEquals("Save", collectionEditorConfirmLabel(existing))
    }

    @Test
    fun `item meta shows year and at most two genres and never repeats the rating`() {
        assertEquals("2020  ·  Action  ·  Drama", collectionItemMeta(item()))
        assertEquals("Action", collectionItemMeta(item(releaseYear = null, genres = listOf(" Action ", ""))))
        assertEquals("", collectionItemMeta(item(releaseYear = null, genres = emptyList())))
        val meta = collectionItemMeta(item(averageRating = 9.1))
        assertFalse(meta.contains("9.1"))
    }

    @Test
    fun `position labels are zero padded and lazy keys are id based`() {
        assertEquals("01", collectionItemPositionLabel(1))
        assertEquals("12", collectionItemPositionLabel(12))
        assertEquals("01", collectionItemPositionLabel(0))
        assertEquals("col_42", collectionListKey(42L))
        assertEquals("cd_item_7", collectionItemKey(7L))
        assertEquals("picker_9", collectionCandidateKey(9L))
    }

    @Test
    fun `public flag note is honest about not uploading`() {
        assertTrue(COLLECTION_PUBLIC_FLAG_NOTE.contains("nothing is uploaded"))
        assertTrue(COLLECTION_PUBLIC_TOGGLE_DESCRIPTION.contains("nothing is uploaded"))
    }
}
