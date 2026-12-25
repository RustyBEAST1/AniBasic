package app.anibasic.android.ui.screens.collections

import app.anibasic.android.domain.model.AnimeCollection
import app.anibasic.android.domain.model.CollectionAnime

/**
 * Compose-free presentation rules for Collections and CollectionDetail (Phase 3J).
 *
 * Copy, ordering labels, validation and stable keys live here so the screens and ViewModels share
 * one source of truth and the behaviour can be unit-tested without an Android runtime.
 */

internal const val COLLECTION_NAME_MAX_LENGTH = 80
internal const val COLLECTION_DESCRIPTION_MAX_LENGTH = 400

internal const val COLLECTION_REORDER_INSTRUCTION = "Use the arrows to change the order."
internal const val COLLECTION_COVER_HELP =
    "Leave the cover blank to use the first poster in the collection. Only https:// links are saved."
internal const val COLLECTION_PUBLIC_TOGGLE_DESCRIPTION =
    "Marks the collection as shareable. AniBasic has no public profile links yet, so this flag is stored with the collection and nothing is uploaded."
internal const val COLLECTION_PUBLIC_FLAG_NOTE =
    "AniBasic has no public profile or sharing links yet, so 'public' is only a saved flag on this device - nothing is uploaded."
internal const val COLLECTION_PICKER_EMPTY_MESSAGE =
    "Every title in your library is already in this collection. Add more anime from Discover or Search first."
internal const val COLLECTION_PICKER_HINT =
    "Pick a title to append it to the end of the collection."
internal const val COLLECTION_EMPTY_MESSAGE =
    "Add titles from your library, then use the arrows to change the order. Titles keep their own tracking status - being in a collection doesn't change it."
internal const val COLLECTION_NOT_FOUND_MESSAGE =
    "It may have been deleted. Your library and tracked anime are unaffected."

internal fun collectionCountLabel(count: Int): String {
    val safe = count.coerceAtLeast(0)
    return "$safe title${if (safe == 1) "" else "s"}"
}

internal fun collectionsSubtitle(count: Int, isLoading: Boolean = false): String = when {
    isLoading -> "Loading collections\u2026"
    count <= 0 -> "Saved on this device - separate from your tracking statuses"
    count == 1 -> "1 collection saved on this device"
    else -> "$count collections saved on this device"
}

internal fun collectionVisibilityLabel(isPublic: Boolean): String =
    if (isPublic) "Marked public" else "Private"

internal fun collectionInitial(name: String): String =
    name.trim().take(1).uppercase().ifEmpty { "?" }

internal fun collectionCoverUrl(collection: AnimeCollection): String? =
    collection.coverImageUrl?.trim()?.takeIf { it.isNotEmpty() }
        ?: collection.items.firstOrNull()?.posterUrl?.trim()?.takeIf { it.isNotEmpty() }

internal fun collectionEditorTitle(editing: AnimeCollection?): String =
    if (editing == null) "New collection" else "Edit collection"

internal fun collectionEditorConfirmLabel(editing: AnimeCollection?): String =
    if (editing == null) "Create" else "Save"

internal fun normalizedCollectionCover(coverImageUrl: String?): String? =
    coverImageUrl?.trim()?.takeIf { it.isNotEmpty() }

/**
 * Validation shared by create and edit. Returns the exact message to show inside the open editor
 * (never a screen-level notice hidden behind the dialog), or null when the draft is valid.
 */
internal fun collectionValidationError(name: String, coverImageUrl: String?): String? {
    if (name.trim().isEmpty()) {
        return "Couldn't save the collection: give it a name first."
    }
    val cover = normalizedCollectionCover(coverImageUrl)
    if (cover != null && !cover.startsWith("https://")) {
        return "Couldn't save the collection: the cover image URL must start with https://."
    }
    return null
}

internal fun collectionCreatedMessage(name: String): String = "Created \"$name\"."
internal fun collectionSavedMessage(name: String): String = "Saved \"$name\"."
internal fun collectionDeletedMessage(name: String): String =
    "Deleted \"$name\". Your library and tracked anime were not touched."

internal fun collectionCreateFailedMessage(): String = "Couldn't create the collection. Try again."
internal fun collectionSaveFailedMessage(): String = "Couldn't save the collection. Try again."
internal fun collectionDeleteFailedMessage(): String = "Couldn't delete the collection. Try again."

internal fun collectionAddedMessage(title: String): String = "Added $title."
internal fun collectionAlreadyAddedMessage(title: String): String =
    "$title is already in this collection."
internal fun collectionAddFailedMessage(title: String): String =
    "Couldn't add $title. Try again."
internal fun collectionRemoveFailedMessage(): String = "Couldn't remove that title. Try again."
internal fun collectionReorderFailedMessage(): String = "Couldn't reorder that title. Try again."

internal fun deleteCollectionTitle(name: String): String = "Delete \"$name\"?"

internal fun deleteCollectionMessage(collection: AnimeCollection): String {
    val count = collection.items.size.coerceAtLeast(0)
    val saved = "$count saved title${if (count == 1) "" else "s"}"
    return "This removes the collection and its $saved. Nothing is removed from your library, your tracking entries or any connected provider account."
}

/** Subtitle above the ordered poster list: real count plus the real arrow reorder instruction. */
internal fun collectionOrderSubtitle(count: Int): String =
    "${collectionCountLabel(count)} \u00B7 $COLLECTION_REORDER_INSTRUCTION"

/** Boundary guards so move-up is disabled on the first row and move-down on the last. */
internal fun canMoveCollectionItemUp(index: Int, itemCount: Int): Boolean =
    index > 0 && index < itemCount

internal fun canMoveCollectionItemDown(index: Int, itemCount: Int): Boolean =
    index >= 0 && index < itemCount - 1

internal fun collectionMoveUpLabel(title: String): String = "Move $title up"
internal fun collectionMoveDownLabel(title: String): String = "Move $title down"
internal fun collectionRemoveLabel(title: String): String = "Remove $title from collection"
internal fun collectionOpenLabel(title: String): String = "Open $title"

internal fun collectionItemPositionLabel(position: Int): String =
    position.coerceAtLeast(1).toString().padStart(2, '0')

/**
 * Metadata line for a collection row. Rating stays on the poster badge only, so the same score is
 * never announced twice.
 */
internal fun collectionItemMeta(item: CollectionAnime): String = buildList {
    item.releaseYear?.let { add(it.toString()) }
    item.genres
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .take(2)
        .forEach { add(it) }
}.joinToString("  \u00B7  ")

/** Stable lazy keys: identity is the saved id, never the row index or list position. */
internal fun collectionListKey(id: Long): String = "col_$id"
internal fun collectionItemKey(animeId: Long): String = "cd_item_$animeId"
internal fun collectionCandidateKey(animeId: Long): String = "picker_$animeId"
