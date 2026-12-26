package app.anibasic.android.ui.screens.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CalendarHiddenTitleTest {

    @Test
    fun `known anime uses its preferred title`() {
        assertEquals(
            "Frieren",
            calendarHiddenTitleLabel(animeId = 7L, titleById = mapOf(7L to "Frieren")),
        )
    }

    @Test
    fun `missing anime falls back to interpolated numeric id`() {
        val label = calendarHiddenTitleLabel(animeId = 42L, titleById = emptyMap())

        assertEquals("Anime #42", label)
        assertFalse(label.contains("\${"))
    }
}
