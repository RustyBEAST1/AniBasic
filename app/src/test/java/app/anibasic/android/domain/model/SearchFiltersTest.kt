package app.anibasic.android.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Year

class SearchFiltersTest {

    @Test
    fun `default filters are inactive`() {
        val filters = SearchFilters.Default
        assertEquals(0, filters.activeCount)
        assertFalse(filters.isActive)
    }

    @Test
    fun `toggleGenre adds and removes genres case-insensitively`() {
        val withAction = SearchFilters.Default.toggleGenre("Action")
        assertEquals(setOf("Action"), withAction.genres)

        val withTwo = withAction.toggleGenre("Fantasy")
        assertEquals(setOf("Action", "Fantasy"), withTwo.genres)

        val removed = withTwo.toggleGenre("action")
        assertEquals(setOf("Fantasy"), removed.genres)

        val backToNone = removed.toggleGenre("FANTASY")
        assertTrue(backToNone.genres.isEmpty())
        // Original instance is untouched (immutable updates).
        assertEquals(setOf("Action", "Fantasy"), withTwo.genres)
    }

    @Test
    fun `activeCount counts each active field once and ignores unknown enums and default sort`() {
        val all = SearchFilters(
            genres = setOf("Action", "Drama", "Fantasy"),
            year = 2023,
            season = AnimeSeason.FALL,
            format = AnimeFormat.TV,
            airingStatus = AiringStatus.FINISHED,
            minRating = 8.0,
            sort = SearchSort.RATING,
        )
        assertEquals(7, all.activeCount)
        assertTrue(all.isActive)

        val unknownOnly = SearchFilters(
            season = AnimeSeason.UNKNOWN,
            format = AnimeFormat.UNKNOWN,
            airingStatus = AiringStatus.UNKNOWN,
            sort = SearchSort.RELEVANCE,
        )
        assertEquals(0, unknownOnly.activeCount)
        assertFalse(unknownOnly.isActive)
    }

    @Test
    fun `normalized drops placeholders, non-positive ratings, out-of-range years and blank genres`() {
        val noisy = SearchFilters(
            genres = setOf(" Action ", "   ", "", "Drama"),
            year = 1800,
            season = AnimeSeason.UNKNOWN,
            format = AnimeFormat.UNKNOWN,
            airingStatus = AiringStatus.UNKNOWN,
            minRating = 0.0,
            sort = SearchSort.POPULARITY,
        )
        val clean = noisy.normalized()
        assertEquals(setOf("Action", "Drama"), clean.genres)
        assertNull(clean.year)
        assertNull(clean.season)
        assertNull(clean.format)
        assertNull(clean.airingStatus)
        assertNull(clean.minRating)
        assertEquals(SearchSort.POPULARITY, clean.sort)
        assertEquals(2, clean.activeCount)

        val valid = SearchFilters(
            genres = setOf("Action"),
            year = 2024,
            season = AnimeSeason.WINTER,
            format = AnimeFormat.MOVIE,
            airingStatus = AiringStatus.AIRING,
            minRating = 7.5,
        ).normalized()
        assertEquals(valid, valid.copy(genres = valid.genres.map { it.trim() }.toSet()))
        assertEquals(6, valid.activeCount)

        assertNull(SearchFilters(year = 2101).normalized().year)
        assertNull(SearchFilters(year = 1916).normalized().year)
        assertEquals(1917, SearchFilters(year = 1917).normalized().year)
        assertNull(SearchFilters(minRating = -1.0).normalized().minRating)
    }

    @Test
    fun `sort options map to AniList MediaSort values`() {
        assertEquals("SEARCH_MATCH", SearchSort.RELEVANCE.anilistSort)
        assertEquals("POPULARITY_DESC", SearchSort.POPULARITY.anilistSort)
        assertEquals("SCORE_DESC", SearchSort.RATING.anilistSort)
        assertEquals("START_DATE_DESC", SearchSort.NEWEST.anilistSort)
        assertEquals("TITLE_ROMAJI", SearchSort.TITLE.anilistSort)
        assertEquals(5, SearchSort.entries.size)
        assertTrue(SearchSort.entries.all { it.label.isNotBlank() })
        assertEquals(5, SearchSort.entries.map { it.anilistSort }.distinct().size)
    }

    @Test
    fun `selectable years start next year and descend to 1940`() {
        val years = SearchFilters.selectableYears
        assertEquals(Year.now().value + 1, years.first())
        assertEquals(1940, years.last())
        assertEquals(years.sortedDescending(), years)
        assertTrue(years.distinct().size == years.size)
    }

    @Test
    fun `selectable ratings descend on the 0 to 10 scale`() {
        val ratings = SearchFilters.selectableRatings
        assertEquals(ratings.sortedDescending(), ratings)
        assertTrue(ratings.all { it > 0.0 && it <= 10.0 })
        assertEquals(9.0, ratings.first(), 0.0)
    }
}
