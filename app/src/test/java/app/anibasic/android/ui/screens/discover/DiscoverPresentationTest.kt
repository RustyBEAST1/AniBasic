package app.anibasic.android.ui.screens.discover

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class DiscoverPresentationTest {

    @Test
    fun `discover subtitle prefers a real airing schedule and pluralizes counts`() {
        assertEquals(
            "Friday \u00B7 1 airing this week",
            buildDiscoverSubtitle("Friday", 1, true, true, 4),
        )
        assertEquals(
            "Friday \u00B7 6 airing this week",
            buildDiscoverSubtitle("Friday", 6, true, true, 0),
        )
    }

    @Test
    fun `discover subtitle names seasonal titles only when there is no schedule`() {
        assertEquals(
            "Monday \u00B7 1 title this season",
            buildDiscoverSubtitle("Monday", 1, true, false, 2),
        )
        assertEquals(
            "Monday \u00B7 3 titles this season",
            buildDiscoverSubtitle("Monday", 3, true, false, 2),
        )
    }

    @Test
    fun `discover subtitle falls back to weekly episodes then the neutral tagline`() {
        assertEquals(
            "Sunday \u00B7 1 ep logged this week",
            buildDiscoverSubtitle("Sunday", 0, false, true, 1),
        )
        assertEquals(
            "Sunday \u00B7 5 eps logged this week",
            buildDiscoverSubtitle("Sunday", 0, false, false, 5),
        )
        assertEquals(
            "Sunday \u00B7 Up next, airing and trending",
            buildDiscoverSubtitle("Sunday", 0, false, true, 0),
        )
    }

    @Test
    fun `airing summary never claims a schedule without one and handles empty counts`() {
        assertEquals("No scheduled episodes yet", buildAiringSummary(0, true))
        assertEquals("No scheduled episodes yet", buildAiringSummary(0, false))
        assertEquals("No scheduled episodes yet", buildAiringSummary(-2, true))
        assertEquals("1 show from your list", buildAiringSummary(1, true))
        assertEquals("4 shows from your list", buildAiringSummary(4, true))
        assertEquals("1 title this season", buildAiringSummary(1, false))
        assertEquals("12 titles this season", buildAiringSummary(12, false))
    }

    @Test
    fun `for you subtitle is omitted without genres and joins real genres with separators`() {
        assertNull(buildForYouSubtitle(emptyList()))
        assertEquals(
            "More of Action \u2014 outside your library",
            buildForYouSubtitle(listOf("Action")),
        )
        assertEquals(
            "More of Action \u00B7 Drama \u00B7 Fantasy \u2014 outside your library",
            buildForYouSubtitle(listOf("Action", "Drama", "Fantasy")),
        )
    }

    @Test
    fun `presentation copy contains no mojibake sequences`() {
        val samples = listOf(
            buildDiscoverSubtitle("Friday", 2, true, true, 0),
            buildDiscoverSubtitle("Friday", 2, true, false, 0),
            buildDiscoverSubtitle("Friday", 0, false, true, 3),
            buildAiringSummary(1, true),
            buildAiringSummary(2, false),
            buildForYouSubtitle(listOf("Action", "Drama")).orEmpty().also { assertFalse(it.isEmpty()) },
        )
        samples.forEach { text ->
            assertFalse("Mojibake in: $text", text.contains('\u00C2'))
            assertFalse("Mojibake in: $text", text.contains('\u00E2'))
        }
    }
}
