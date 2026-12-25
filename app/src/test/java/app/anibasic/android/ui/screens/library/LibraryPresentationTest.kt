package app.anibasic.android.ui.screens.library

import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.LibraryEntry
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryQuery
import app.anibasic.android.domain.model.LibrarySort
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.repository.LibraryCounts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryPresentationTest {

    private class FakeCounts(
        override val total: Int = 0,
        override val watching: Int = 0,
        override val completed: Int = 0,
        override val planning: Int = 0,
        override val onHold: Int = 0,
        override val dropped: Int = 0,
        override val favourites: Int = 0,
    ) : LibraryCounts

    private fun item(
        id: Long = 1L,
        status: TrackingStatus = TrackingStatus.WATCHING,
        current: Int = 0,
        totalEpisodes: Int? = null,
        animeEpisodes: Int? = null,
        favourite: Boolean = false,
        rating: Double? = null,
        animeRating: Double? = null,
        title: String = "Test Title",
        studios: List<String> = emptyList(),
        genres: List<String> = emptyList(),
        season: AnimeSeason = AnimeSeason.UNKNOWN,
        releaseYear: Int? = null,
    ): LibraryItem = LibraryItem(
        entry = LibraryEntry(
            animeId = id,
            status = status,
            currentEpisode = current,
            totalEpisodes = totalEpisodes,
            personalRating = rating,
            isFavourite = favourite,
        ),
        anime = Anime(
            id = id,
            title = title,
            genres = genres,
            studios = studios,
            season = season,
            releaseYear = releaseYear,
            episodeCount = animeEpisodes,
            averageRating = animeRating,
        ),
    )

    // ------------------------------------------------------------------ status navigation

    @Test
    fun `status tabs include every supported status in order with real counts`() {
        val counts = FakeCounts(
            total = 9,
            watching = 2,
            completed = 3,
            planning = 2,
            onHold = 1,
            dropped = 1,
            favourites = 4,
        )

        val tabs = libraryStatusTabs(counts)

        assertEquals(
            listOf("All", "Watching", "Planning", "Completed", "On hold", "Dropped"),
            tabs.map { it.label },
        )
        assertEquals(
            listOf(null, TrackingStatus.WATCHING, TrackingStatus.PLANNING, TrackingStatus.COMPLETED, TrackingStatus.ON_HOLD, TrackingStatus.DROPPED),
            tabs.map { it.status },
        )
        assertEquals(listOf(9, 2, 2, 3, 1, 1), tabs.map { it.count })
        assertFalse(tabs.any { it.label.equals("Paused", ignoreCase = true) })
        // No invented statuses beyond TrackingStatus.entries.
        assertEquals(TrackingStatus.entries.size, tabs.count { it.status != null })
    }

    @Test
    fun `status tabs keep null counts while loading`() {
        val tabs = libraryStatusTabs(null)
        assertEquals(6, tabs.size)
        assertTrue(tabs.all { it.count == null })
        assertEquals(null, libraryCountFor(null, TrackingStatus.WATCHING))
    }

    // ------------------------------------------------------------------ header subtitle

    @Test
    fun `subtitle is hidden while loading and uses real totals once loaded`() {
        assertNull(librarySubtitle(null, 0))

        val empty = librarySubtitle(FakeCounts(total = 0), 0)
        assertEquals("Nothing tracked yet \u2014 start building your shelves", empty)

        assertEquals("1 title \u00B7 1 episode watched", librarySubtitle(FakeCounts(total = 1), 1))
        assertEquals("5 titles \u00B7 21 episodes watched", librarySubtitle(FakeCounts(total = 5), 21))
        assertEquals("1 title \u00B7 0 episodes watched", librarySubtitle(FakeCounts(total = 1), -3))
    }

    // ------------------------------------------------------------------ empty states

    @Test
    fun `empty library empty state offers the real Discover action`() {
        val state = libraryEmptyState(LibraryQuery(), FakeCounts(total = 0))
        assertNotNull(state)
        assertEquals("Your library is waiting", state!!.title)
        assertEquals(LIBRARY_EMPTY_LIBRARY_ACTION, state.actionLabel)
        assertEquals(LibraryEmptyAction.DISCOVER, state.action)
        assertTrue(state.message.contains("Discover or Search"))

        assertNull(libraryEmptyState(LibraryQuery(), null))
    }

    @Test
    fun `search empty state quotes the trimmed query and clears filters`() {
        val state = libraryEmptyState(
            LibraryQuery(search = "  frieren  "),
            FakeCounts(total = 4),
        )
        assertNotNull(state)
        assertEquals("No matches for \u201Cfrieren\u201D", state!!.title)
        assertEquals(LIBRARY_CLEAR_FILTERS_LABEL, state.actionLabel)
        assertEquals(LibraryEmptyAction.CLEAR_FILTERS, state.action)
    }

    @Test
    fun `favourites empty states distinguish status and favourites-only`() {
        val onlyFavourites = libraryEmptyState(
            LibraryQuery(favouritesOnly = true),
            FakeCounts(total = 4),
        )!!
        assertEquals("No favourites yet", onlyFavourites.title)
        assertEquals(LibraryEmptyAction.CLEAR_FILTERS, onlyFavourites.action)

        val statusFavourites = libraryEmptyState(
            LibraryQuery(status = TrackingStatus.ON_HOLD, favouritesOnly = true),
            FakeCounts(total = 4),
        )!!
        assertEquals("No favourites in On hold", statusFavourites.title)
        assertTrue(statusFavourites.message.contains("On hold"))
        assertEquals(LibraryEmptyAction.CLEAR_FILTERS, statusFavourites.action)
    }

    @Test
    fun `each empty status has its own copy and clear-filters action`() {
        val counts = FakeCounts(total = 4)
        val titles = TrackingStatus.entries.associateWith { status ->
            val state = libraryEmptyState(LibraryQuery(status = status), counts)!!
            assertEquals(LibraryEmptyAction.CLEAR_FILTERS, state.action)
            assertEquals(LIBRARY_CLEAR_FILTERS_LABEL, state.actionLabel)
            assertTrue(state.message.isNotBlank())
            state.title
        }
        assertEquals(TrackingStatus.entries.size, titles.values.toSet().size)
        assertEquals("Nothing in progress", titles[TrackingStatus.WATCHING])
        assertEquals("Nothing planned yet", titles[TrackingStatus.PLANNING])
        assertEquals("Nothing completed yet", titles[TrackingStatus.COMPLETED])
        assertEquals("Nothing on hold", titles[TrackingStatus.ON_HOLD])
        assertEquals("Nothing dropped", titles[TrackingStatus.DROPPED])
    }

    @Test
    fun `unfiltered non-zero empty state falls back to the neutral copy`() {
        val state = libraryEmptyState(LibraryQuery(), FakeCounts(total = 4))!!
        assertEquals("No titles match", state.title)
        assertEquals(LibraryEmptyAction.CLEAR_FILTERS, state.action)
    }

    // ------------------------------------------------------------------ collection heading / count

    @Test
    fun `collection heading reflects the active query`() {
        assertEquals("All titles", libraryCollectionHeading(LibraryQuery()))
        assertEquals("Watching", libraryCollectionHeading(LibraryQuery(status = TrackingStatus.WATCHING)))
        assertEquals("Favourites", libraryCollectionHeading(LibraryQuery(favouritesOnly = true)))
        assertEquals(
            "Completed favourites",
            libraryCollectionHeading(LibraryQuery(status = TrackingStatus.COMPLETED, favouritesOnly = true)),
        )
        assertEquals("Search results", libraryCollectionHeading(LibraryQuery(search = "  mappa ")))
        assertEquals(
            "Search results",
            libraryCollectionHeading(LibraryQuery(status = TrackingStatus.WATCHING, search = "mappa")),
        )
    }

    @Test
    fun `collection count is real and singular or plural`() {
        assertEquals("3 titles", libraryCollectionCount(3, 10, filtered = false))
        assertEquals("1 title", libraryCollectionCount(1, 1, filtered = false))
        assertEquals("0 titles", libraryCollectionCount(-2, 10, filtered = false))
        assertEquals("3 of 10", libraryCollectionCount(3, 10, filtered = true))
    }

    @Test
    fun `filters flag ignores sort and blank search`() {
        assertFalse(isLibraryFiltered(LibraryQuery()))
        assertFalse(isLibraryFiltered(LibraryQuery(search = "   ")))
        assertFalse(isLibraryFiltered(LibraryQuery(sort = LibrarySort.TITLE_ASC)))
        assertTrue(isLibraryFiltered(LibraryQuery(search = "x")))
        assertTrue(isLibraryFiltered(LibraryQuery(status = TrackingStatus.PLANNING)))
        assertTrue(isLibraryFiltered(LibraryQuery(favouritesOnly = true)))
    }

    // ------------------------------------------------------------------ identity, progress and metadata

    @Test
    fun `lazy keys derive from the persisted anime id`() {
        assertEquals("lib_42", libraryItemKey(Anime(id = 42L, title = "Anything")))
        assertEquals("lib_42", libraryItemKey(item(id = 42L).anime))
    }

    @Test
    fun `progress and episode labels use tracked totals with anime fallback`() {
        val tracked = item(current = 3, totalEpisodes = 12)
        assertEquals(12, libraryTotalEpisodes(tracked))
        assertEquals(0.25f, libraryProgress(tracked), 0.0001f)
        assertEquals("EP 3 / 12", libraryGridEpisodeLabel(tracked))
        assertEquals("Watching \u00B7 EP 3 / 12", libraryRowEpisodeLabel(tracked))

        val fallbackTotal = item(current = 5, animeEpisodes = 10)
        assertEquals(10, libraryTotalEpisodes(fallbackTotal))
        assertEquals(0.5f, libraryProgress(fallbackTotal), 0.0001f)
        assertEquals("EP 5 / 10", libraryGridEpisodeLabel(fallbackTotal))
        assertEquals("Watching \u00B7 EP 5 / 10", libraryRowEpisodeLabel(fallbackTotal))

        val noTotal = item(status = TrackingStatus.ON_HOLD, current = 4)
        assertNull(libraryTotalEpisodes(noTotal))
        assertEquals(0f, libraryProgress(noTotal), 0.0001f)
        assertEquals("EP 4", libraryGridEpisodeLabel(noTotal))
        assertEquals("On hold \u00B7 EP 4", libraryRowEpisodeLabel(noTotal))

        val untouched = item(status = TrackingStatus.PLANNING, current = 0)
        assertEquals(0f, libraryProgress(untouched), 0.0001f)
        assertEquals("Planning", libraryGridEpisodeLabel(untouched))
        assertEquals("Planning", libraryRowEpisodeLabel(untouched))
    }

    @Test
    fun `row meta joins studio and genre with a clean middot`() {
        val item = item(studios = listOf("  ", "MAPPA"), genres = listOf("Action", "Drama"))
        assertEquals("MAPPA \u00B7 Action", libraryRowMetaLine(item))
        assertEquals("", libraryRowMetaLine(item(studios = listOf(" "), genres = emptyList())))

        assertEquals("SPRING \u00B7 2024 \u00B7 DRAMA", libraryFeatureMeta(
            Anime(
                title = "X",
                season = AnimeSeason.SPRING,
                releaseYear = 2024,
                genres = listOf("Drama"),
            ),
        ))
        assertEquals("", libraryFeatureMeta(Anime(title = "X")))
    }

    // ------------------------------------------------------------------ feature card helpers

    @Test
    fun `feature card helpers follow real episode progress`() {
        val inProgress = item(
            current = 11,
            totalEpisodes = 12,
            rating = 8.5,
            animeRating = 7.0,
            studios = listOf("Bones"),
        )
        assertTrue(libraryHasNextEpisode(inProgress))
        assertEquals(12, libraryFeatureNextEpisode(inProgress))
        assertEquals("Bones \u00B7 Next Ep 12", libraryFeatureEpisodeLine(inProgress))
        assertEquals("11 / 12", libraryFeatureProgressLabel(inProgress))
        assertEquals(12, libraryFeatureSegments(inProgress))
        assertEquals(8.5, libraryFeatureRating(inProgress)!!, 0.0001)

        val finished = item(current = 12, totalEpisodes = 12, animeRating = 7.4)
        assertFalse(libraryHasNextEpisode(finished))
        assertEquals("Final episode logged", libraryFeatureEpisodeLine(finished))
        assertEquals(7.4, libraryFeatureRating(finished)!!, 0.0001)

        val unknownTotal = item(current = 4, animeEpisodes = null)
        assertTrue(libraryHasNextEpisode(unknownTotal))
        assertEquals("Next Ep 05", libraryFeatureEpisodeLine(unknownTotal))
        assertEquals("4 / ?", libraryFeatureProgressLabel(unknownTotal))
        assertEquals(24, libraryFeatureSegments(unknownTotal))
        assertEquals(6, libraryFeatureSegments(item(totalEpisodes = 2)))
        assertEquals(24, libraryFeatureSegments(item(totalEpisodes = 60)))
    }

    // ------------------------------------------------------------------ collections summary

    @Test
    fun `collections summary uses real saved collection names`() {
        val empty = collectionsSummary(emptyList())
        assertEquals("Collections", empty.title)
        assertEquals("Group titles into your own curated shelves", empty.subtitle)

        val one = collectionsSummary(listOf("Favourites"))
        assertEquals("Collections \u00B7 1 shelf", one.title)
        assertEquals("Favourites", one.subtitle)

        val two = collectionsSummary(listOf("Favourites", "Seasonal"))
        assertEquals("Collections \u00B7 2 shelves", two.title)
        assertEquals("Favourites, Seasonal", two.subtitle)

        val five = collectionsSummary(listOf("A", "B", "C", "D", "E"))
        assertEquals("Collections \u00B7 5 shelves", five.title)
        assertEquals("A, B, C +2 more", five.subtitle)
    }

    // ------------------------------------------------------------------ copy hygiene

    @Test
    fun `generated library copy avoids mojibake sequences`() {
        val copies = buildList {
            add(librarySubtitle(FakeCounts(total = 0), 0).orEmpty())
            add(librarySubtitle(FakeCounts(total = 2), 5).orEmpty())
            add(LIBRARY_SEARCH_HINT)
            add(LIBRARY_EMPTY_LIBRARY_MESSAGE)
            add(libraryCollectionCount(2, 5, filtered = true))
            add(libraryRowEpisodeLabel(item(current = 2, totalEpisodes = 8)))
            add(libraryRowMetaLine(item(studios = listOf("Studio"), genres = listOf("Genre"))))
            add(libraryFeatureEpisodeLine(item(current = 1, totalEpisodes = 3, studios = listOf("Studio"))))
            TrackingStatus.entries.forEach { status ->
                libraryEmptyState(LibraryQuery(status = status), FakeCounts(total = 3))?.let { add(it.title); add(it.message) }
            }
            listOf(listOf("A"), listOf("A", "B", "C", "D")).forEach { names ->
                val summary = collectionsSummary(names)
                add(summary.title)
                add(summary.subtitle)
            }
        }
        copies.forEach { copy ->
            assertFalse("Mojibake in: $copy", copy.contains('\u00C2'))
            assertFalse("Mojibake in: $copy", copy.contains("\u00E2\u20AC"))
            assertFalse("Replacement char in: $copy", copy.contains('\uFFFD'))
        }
    }
}
