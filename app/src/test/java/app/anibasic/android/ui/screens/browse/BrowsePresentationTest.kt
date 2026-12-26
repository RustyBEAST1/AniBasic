package app.anibasic.android.ui.screens.browse

import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeFormat
import app.anibasic.android.domain.model.Provider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowsePresentationTest {

    // ------------------------------------------------------------------ stable grid keys (M-07)

    @Test
    fun `grid key prefers the provider remote id per catalog`() {
        val anilist = Anime(anilistId = 154587, malId = 52991, title = "Frieren", sourceProvider = Provider.ANILIST)
        val mal = Anime(anilistId = 154587, malId = 52991, title = "Frieren", sourceProvider = Provider.MYANIMELIST)
        val kitsu = Anime(kitsuId = "k-42", title = "Frieren", sourceProvider = Provider.KITSU)

        assertEquals("browse_anilist_154587", anilist.browseGridKey())
        assertEquals("browse_myanimelist_52991", mal.browseGridKey())
        assertEquals("browse_kitsu_k-42", kitsu.browseGridKey())
        assertNotEquals(anilist.browseGridKey(), mal.browseGridKey())
    }

    @Test
    fun `grid key falls back to local id then trimmed title and year`() {
        val local = Anime(id = 7L, title = "Bocchi the Rock!", sourceProvider = Provider.ANILIST)
        assertEquals("browse_local_7", local.browseGridKey())

        val transient = Anime(title = "  Bocchi the Rock!  ", releaseYear = 2022)
        assertEquals("browse_title_bocchi the rock!_2022", transient.browseGridKey())

        val sameTitleNoYear = Anime(title = "Bocchi the Rock!")
        assertEquals("browse_title_bocchi the rock!_0", sameTitleNoYear.browseGridKey())
        assertNotEquals(transient.browseGridKey(), sameTitleNoYear.browseGridKey())
    }

    @Test
    fun `grid keys stay attached to items when filtering or sorting reorders them`() {
        val a = Anime(anilistId = 10, title = "Alpha", averageRating = 7.0, releaseYear = 2020, sourceProvider = Provider.ANILIST)
        val b = Anime(anilistId = 20, title = "Beta", averageRating = 9.0, releaseYear = 2023, sourceProvider = Provider.ANILIST)
        val c = Anime(anilistId = 30, title = "Gamma", averageRating = 8.0, releaseYear = 2021, sourceProvider = Provider.ANILIST)

        val feed = browseGridItems(listOf(a, b, c))
        val byRating = browseGridItems(listOf(b, c, a))
        val byTitle = browseGridItems(listOf(a, b, c).sortedBy { it.title })

        assertEquals(listOf("browse_anilist_10", "browse_anilist_20", "browse_anilist_30"), feed.map { it.key })
        assertEquals(
            byRating.associate { it.anime.title to it.key },
            feed.associate { it.anime.title to it.key },
        )
        assertEquals(
            byTitle.associate { it.anime.title to it.key },
            feed.associate { it.anime.title to it.key },
        )
    }

    @Test
    fun `identical fallback identities receive unique deterministic occurrence suffixes`() {
        val first = Anime(title = "Same Title", releaseYear = 2020)
        val second = Anime(title = "Same Title", releaseYear = 2020)
        val other = Anime(title = "Other", releaseYear = 2020)

        val entries = browseGridItems(listOf(first, second, other))

        assertEquals(
            listOf(
                "browse_title_same title_2020",
                "browse_title_same title_2020_2",
                "browse_title_other_2020",
            ),
            entries.map { it.key },
        )
        assertEquals(entries.size, entries.map { it.key }.toSet().size)
        // Recomputing the same input yields the same keys.
        assertEquals(entries.map { it.key }, browseGridItems(listOf(first, second, other)).map { it.key })
    }

    // ------------------------------------------------------------------ labels and copy

    @Test
    fun `result count label reflects count and whether more pages exist`() {
        assertEquals("0 titles", browseResultCountLabel(0, false))
        assertEquals("24 titles", browseResultCountLabel(24, false))
        assertEquals("24+ titles", browseResultCountLabel(24, true))
        assertEquals("0 titles", browseResultCountLabel(-3, false))
    }

    @Test
    fun `results context label switches between genre and sort`() {
        assertEquals("Sorted by", browseResultsContextLabel(null))
        assertEquals("Showing Action", browseResultsContextLabel("Action"))
    }

    @Test
    fun `genre selection matches case-insensitively and never when unselected`() {
        assertTrue(browseGenreMatches("Action", "action"))
        assertTrue(browseGenreMatches("Sci-Fi", "SCI-FI"))
        assertFalse(browseGenreMatches("Action", "Drama"))
        assertFalse(browseGenreMatches("Action", null))
    }

    @Test
    fun `card metadata excludes the rating and the genre line keeps two genres`() {
        val anime = Anime(
            title = "Frieren",
            format = AnimeFormat.TV,
            releaseYear = 2023,
            episodeCount = 28,
            averageRating = 9.1,
            genres = listOf("Adventure", "Drama", "Fantasy"),
        )

        val meta = browseMetaLine(anime)
        assertTrue(meta.contains("TV"))
        assertTrue(meta.contains("2023"))
        assertTrue(meta.contains("28 eps"))
        assertFalse(meta.contains("9.1"))
        assertEquals("Adventure \u00B7 Drama", browseGenreLine(anime))
        assertEquals("", browseGenreLine(Anime(title = "No genres")))
    }

    @Test
    fun `initial loading and error predicates only apply while the list is empty`() {
        assertTrue(browseInitialLoading(true, 0))
        assertFalse(browseInitialLoading(true, 3))
        assertFalse(browseInitialLoading(false, 0))

        assertTrue(browseInitialError("offline", 0))
        assertFalse(browseInitialError("offline", 3))
        assertFalse(browseInitialError(null, 0))
    }

    @Test
    fun `empty, no-genre and footer copy preserve existing wording`() {
        assertEquals("Nothing here yet", BROWSE_EMPTY_TITLE)
        assertEquals(
            "This catalog returned no titles for this season. Try another category or provider.",
            browseEmptyMessage("This Season"),
        )
        assertEquals("No Action titles on this page", browseNoGenreTitle("Action"))
        assertEquals("Clear the genre filter or load more results.", BROWSE_NO_GENRE_MESSAGE)
        assertEquals("Clear genre", BROWSE_NO_GENRE_ACTION)
        assertEquals("Refresh", BROWSE_EMPTY_ACTION)
        assertEquals("You've reached the end", browseFooterEndMessage(null))
        assertEquals("End of loaded results", browseFooterEndMessage("Action"))
    }

    // ------------------------------------------------------------------ pagination trigger

    @Test
    fun `pagination triggers near the end and stays idle for empty or short lists`() {
        assertFalse(browseShouldLoadNextPage(lastVisibleIndex = 0, totalItems = 0))
        assertFalse(browseShouldLoadNextPage(lastVisibleIndex = -1, totalItems = 20))
        assertFalse(browseShouldLoadNextPage(lastVisibleIndex = 4, totalItems = 20))
        assertTrue(browseShouldLoadNextPage(lastVisibleIndex = 15, totalItems = 20))
        assertTrue(browseShouldLoadNextPage(lastVisibleIndex = 19, totalItems = 20))
        assertTrue(browseShouldLoadNextPage(lastVisibleIndex = 0, totalItems = 5))
        assertFalse(browseShouldLoadNextPage(lastVisibleIndex = 3, totalItems = 20, threshold = 2))
        assertTrue(browseShouldLoadNextPage(lastVisibleIndex = 18, totalItems = 20, threshold = 2))
    }
}
