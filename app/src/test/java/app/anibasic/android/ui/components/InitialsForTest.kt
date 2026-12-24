package app.anibasic.android.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class InitialsForTest {

    @Test
    fun `middle-dot separated titles use letters not punctuation`() {
        assertEquals("DS", initialsFor("Dandadan \u00B7 Season 2"))
        assertEquals("BB", initialsFor("Blue Box \u00B7 Cour 2"))
        assertEquals("SL", initialsFor("Solo Leveling \u2022 Part 2"))
    }

    @Test
    fun `single word titles take the first two letters`() {
        assertEquals("DA", initialsFor("Dandadan"))
        assertEquals("FR", initialsFor("\"Frieren\""))
    }

    @Test
    fun `separator-only and blank names fall back to a question mark`() {
        assertEquals("?", initialsFor(""))
        assertEquals("?", initialsFor("   "))
        assertEquals("?", initialsFor("\u00B7 \u2022 / \\"))
    }

    @Test
    fun `slashes and leading punctuation are stripped`() {
        assertEquals("FS", initialsFor("Fate/stay night"))
        assertEquals("AD", initialsFor("(Apothecary) Diaries"))
    }
}
