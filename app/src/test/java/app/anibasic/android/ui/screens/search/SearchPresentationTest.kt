package app.anibasic.android.ui.screens.search

import app.anibasic.android.domain.model.AiringStatus
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeFormat
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.SearchFilters
import app.anibasic.android.domain.model.SearchSort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchPresentationTest {

    // ------------------------------------------------------------------ active filter chips

    @Test
    fun `active filters cover every supported field with stable removable ids`() {
        val filters = SearchFilters(
            genres = setOf("Romance", "Action"),
            year = 2024,
            season = AnimeSeason.SPRING,
            format = AnimeFormat.MOVIE,
            airingStatus = AiringStatus.AIRING,
            minRating = 7.5,
            sort = SearchSort.RATING,
        )

        val chips = activeSearchFilters(filters)

        assertEquals(
            listOf("Action", "Romance", "2024", AnimeSeason.SPRING.label, AnimeFormat.MOVIE.label, AiringStatus.AIRING.label, "7.5+ rating", "Sort: " + SearchSort.RATING.label),
            chips.map { it.label },
        )
        assertEquals(
            listOf("genre:action", "genre:romance", "year", "season", "format", "airing", "rating", "sort"),
            chips.map { it.id },
        )
        // activeCount counts the genre group as one field; chips expose each genre separately.
        assertEquals(8, chips.size)
        assertEquals(7, filters.activeCount)
    }

    @Test
    fun `default and unknown-only filters produce no active chips`() {
        assertTrue(activeSearchFilters(SearchFilters.Default).isEmpty())
        val unknown = SearchFilters(
            season = AnimeSeason.UNKNOWN,
            format = AnimeFormat.UNKNOWN,
            airingStatus = AiringStatus.UNKNOWN,
            sort = SearchSort.RELEVANCE,
        )
        assertTrue(activeSearchFilters(unknown).isEmpty())
    }

    @Test
    fun `withoutActiveFilter removes only the chosen field and keeps the rest`() {
        val base = SearchFilters(
            genres = setOf("Action", "Romance"),
            year = 2024,
            season = AnimeSeason.SPRING,
            format = AnimeFormat.TV,
            airingStatus = AiringStatus.AIRING,
            minRating = 8.0,
            sort = SearchSort.POPULARITY,
        )

        assertEquals(
            base.copy(genres = setOf("Romance")),
            base.withoutActiveFilter("genre:action"),
        )
        assertEquals(base.copy(year = null), base.withoutActiveFilter("year"))
        assertEquals(base.copy(season = null), base.withoutActiveFilter("season"))
        assertEquals(base.copy(format = null), base.withoutActiveFilter("format"))
        assertEquals(base.copy(airingStatus = null), base.withoutActiveFilter("airing"))
        assertEquals(base.copy(minRating = null), base.withoutActiveFilter("rating"))
        assertEquals(base.copy(sort = SearchSort.RELEVANCE), base.withoutActiveFilter("sort"))
    }

    @Test
    fun `genre chip ids remove case-insensitively and unknown ids change nothing`() {
        val base = SearchFilters(genres = setOf("Sci-Fi", "Action"))
        assertEquals(SearchFilters(genres = setOf("Action")), base.withoutActiveFilter("genre:sci-fi"))
        assertEquals(base.normalized(), base.withoutActiveFilter("does_not_exist"))
    }

    // ------------------------------------------------------------------ stable grid keys

    @Test
    fun `result key prefers the provider remote id per catalog`() {
        val anilist = Anime(anilistId = 154587, malId = 52991, title = "Frieren", sourceProvider = Provider.ANILIST)
        val mal = Anime(anilistId = 154587, malId = 52991, title = "Frieren", sourceProvider = Provider.MYANIMELIST)
        val kitsu = Anime(kitsuId = "k-42", title = "Frieren", sourceProvider = Provider.KITSU)

        assertEquals("result_anilist_154587", anilist.searchResultKey())
        assertEquals("result_myanimelist_52991", mal.searchResultKey())
        assertEquals("result_kitsu_k-42", kitsu.searchResultKey())
        assertNotEquals(anilist.searchResultKey(), mal.searchResultKey())
    }

    @Test
    fun `result key falls back to local id then trimmed title and year`() {
        val local = Anime(id = 7L, title = "Bocchi the Rock!", sourceProvider = Provider.ANILIST)
        assertEquals("result_local_7", local.searchResultKey())

        val transient = Anime(title = "  Bocchi the Rock!  ", releaseYear = 2022)
        assertEquals("result_title_bocchi the rock!_2022", transient.searchResultKey())

        val sameTitleNoYear = Anime(title = "Bocchi the Rock!")
        assertEquals(transient.searchResultKey().substringBeforeLast("_") + "_0", sameTitleNoYear.searchResultKey())
        assertNotEquals(transient.searchResultKey(), sameTitleNoYear.searchResultKey())
    }

    // ------------------------------------------------------------------ browse categories

    @Test
    fun `browse categories are real presets tied to the current season`() {
        val categories = searchBrowseCategories(AnimeSeason.WINTER)

        assertEquals(
            listOf(
                SearchBrowseCategoryKind.TOP_RATED,
                SearchBrowseCategoryKind.SEASONAL_AIRING,
                SearchBrowseCategoryKind.POPULAR_MOVIES,
                SearchBrowseCategoryKind.UPCOMING,
            ),
            categories.map { it.kind },
        )
        assertEquals(SearchFilters(sort = SearchSort.RATING), categories[0].filters)
        assertEquals(
            SearchFilters(
                season = AnimeSeason.WINTER,
                airingStatus = AiringStatus.AIRING,
                sort = SearchSort.POPULARITY,
            ),
            categories[1].filters,
        )
        assertEquals(
            SearchFilters(format = AnimeFormat.MOVIE, sort = SearchSort.POPULARITY),
            categories[2].filters,
        )
        assertEquals(
            SearchFilters(airingStatus = AiringStatus.NOT_YET_AIRED, sort = SearchSort.POPULARITY),
            categories[3].filters,
        )
        categories.forEach { category ->
            assertTrue(category.label.isNotBlank())
            assertTrue(category.subtitle.isNotBlank())
        }
    }

    @Test
    fun `every browse category preset produces active removable filter chips`() {
        searchBrowseCategories(AnimeSeason.SUMMER).forEach { category ->
            val chips = activeSearchFilters(category.filters)
            assertTrue(category.kind.name, chips.isNotEmpty())
            assertEquals(category.kind.name, category.filters.activeCount, chips.size)
            chips.forEach { chip ->
                assertNotEquals(
                    "Removing ${chip.id} should change ${category.kind}",
                    category.filters,
                    category.filters.withoutActiveFilter(chip.id),
                )
            }
        }
    }

    // ------------------------------------------------------------------ result and loading copy

    @Test
    fun `result summary reflects real count, next-page state and provider`() {
        assertEquals("20+ on AniList", searchResultSummary(20, hasNextPage = true, provider = Provider.ANILIST))
        assertEquals("12 on MyAnimeList", searchResultSummary(12, hasNextPage = false, provider = Provider.MYANIMELIST))
        assertEquals("0 on Kitsu", searchResultSummary(-3, hasNextPage = false, provider = Provider.KITSU))
    }

    @Test
    fun `sort summary describes every real sort option`() {
        assertEquals("Sorted by best match", searchSortSummary(SearchSort.RELEVANCE))
        assertEquals("Sorted by most popular", searchSortSummary(SearchSort.POPULARITY))
        assertEquals("Sorted by highest rated", searchSortSummary(SearchSort.RATING))
        assertEquals("Sorted by newest", searchSortSummary(SearchSort.NEWEST))
        assertEquals("Sorted by title A-Z", searchSortSummary(SearchSort.TITLE))
    }

    @Test
    fun `loading message names provider, trimmed query and filters truthfully`() {
        assertEquals(
            "Searching AniList for \u201CFrieren\u201D\u2026",
            searchLoadingMessage(Provider.ANILIST, "  Frieren  ", hasFilters = false),
        )
        assertEquals(
            "Applying filters on Kitsu\u2026",
            searchLoadingMessage(Provider.KITSU, "   ", hasFilters = true),
        )
        assertEquals(
            "Searching MyAnimeList\u2026",
            searchLoadingMessage(Provider.MYANIMELIST, "", hasFilters = false),
        )
    }

    @Test
    fun `empty copy adapts to query and filters without inventing data`() {
        assertEquals(
            "No matches for \u201Cfrieren\u201D",
            searchEmptyTitle("  frieren  ", SearchFilters.Default),
        )
        assertEquals(
            "Nothing matches these filters",
            searchEmptyTitle("", SearchFilters(minRating = 9.0)),
        )
        assertEquals(
            "No Action titles found",
            searchEmptyTitle("", SearchFilters(genres = setOf("Action"))),
        )
        assertEquals(
            "No Action titles found",
            searchEmptyTitle("", SearchFilters(genres = setOf("Action"), sort = SearchSort.POPULARITY)),
        )

        assertTrue(searchEmptyMessage(SearchFilters.Default).contains("shorter title"))
        assertTrue(searchEmptyMessage(SearchFilters(genres = setOf("Action"))).contains("removing a filter"))
        assertNull(searchEmptyActionLabel(SearchFilters.Default))
        assertEquals("Clear filters", searchEmptyActionLabel(SearchFilters(genres = setOf("Action"))))
    }

    // ------------------------------------------------------------------ provider differences & labels

    @Test
    fun `provider filter notes appear only for catalogs where filters are not fully supported`() {
        assertNull(searchProviderFilterNote(Provider.ANILIST, filtersActive = true))
        assertNull(searchProviderFilterNote(Provider.MYANIMELIST, filtersActive = false))
        assertNull(searchProviderFilterNote(Provider.KITSU, filtersActive = false))
        assertTrue(searchProviderFilterNote(Provider.MYANIMELIST, filtersActive = true)!!.contains("MyAnimeList"))
        assertTrue(searchProviderFilterNote(Provider.KITSU, filtersActive = true)!!.contains("Kitsu"))

        assertNull(searchFilterSheetNote(Provider.ANILIST))
        assertTrue(searchFilterSheetNote(Provider.MYANIMELIST)!!.contains("MyAnimeList"))
        assertTrue(searchFilterSheetNote(Provider.KITSU)!!.contains("Kitsu"))
    }

    @Test
    fun `filter action labels reflect the draft active count`() {
        assertEquals("Show results", searchFilterApplyLabel(0))
        assertEquals("Show results (1)", searchFilterApplyLabel(1))
        assertEquals("Show results (4)", searchFilterApplyLabel(4))
        assertEquals("0 active", searchActiveCountLabel(0))
        assertEquals("3 active", searchActiveCountLabel(3))
    }

    // ------------------------------------------------------------------ copy hygiene

    @Test
    fun `search copy contains no mojibake sequences`() {
        val samples = listOf(
            SEARCH_TITLE,
            SEARCH_SUBTITLE,
            SEARCH_FIELD_HINT,
            SEARCH_IDLE_HINT,
            SEARCH_SHORT_QUERY_HINT,
            searchSortSummary(SearchSort.TITLE),
            searchLoadingMessage(Provider.ANILIST, "Frieren", hasFilters = false),
            searchLoadingMessage(Provider.ANILIST, "", hasFilters = true),
            searchEmptyTitle("frieren", SearchFilters.Default),
            searchEmptyTitle("", SearchFilters(genres = setOf("Action"))),
            searchEmptyMessage(SearchFilters.Default),
            searchEmptyMessage(SearchFilters(genres = setOf("Action"))),
            searchProviderFilterNote(Provider.MYANIMELIST, filtersActive = true).orEmpty().also { assertFalse(it.isEmpty()) },
            searchFilterSheetNote(Provider.KITSU).orEmpty().also { assertFalse(it.isEmpty()) },
            searchResultSummary(20, hasNextPage = true, provider = Provider.ANILIST),
            searchFilterApplyLabel(2),
            searchActiveCountLabel(2),
            activeSearchFilters(
                SearchFilters(
                    genres = setOf("Action"),
                    year = 2024,
                    season = AnimeSeason.SPRING,
                    format = AnimeFormat.MOVIE,
                    airingStatus = AiringStatus.AIRING,
                    minRating = 7.5,
                    sort = SearchSort.RATING,
                ),
            ).joinToString(" ") { it.label + " " + it.id },
        )
        samples.forEach { text ->
            assertFalse("Mojibake in: $text", text.contains('\u00C2'))
            assertFalse("Mojibake in: $text", text.contains('\u00E2'))
            assertFalse("Mojibake in: $text", text.contains('\uFFFD'))
        }
    }
}
