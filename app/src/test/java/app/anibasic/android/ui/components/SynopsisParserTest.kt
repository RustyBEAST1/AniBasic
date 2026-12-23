package app.anibasic.android.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SynopsisParserTest {

    @Test
    fun `br tags become paragraph breaks without literal BR artefacts`() {
        val raw = "A lone swordsman wanders.<br><br>He meets a fox spirit.<BR/>Their journey begins."
        val blocks = SynopsisParser.parse(raw)
        assertEquals(
            listOf("A lone swordsman wanders.", "He meets a fox spirit.", "Their journey begins."),
            blocks.map { it.plainText },
        )
        assertEquals(
            "A lone swordsman wanders.\n\nHe meets a fox spirit.\n\nTheir journey begins.",
            SynopsisParser.plainText(raw),
        )
        val plain = SynopsisParser.plainText(raw).orEmpty()
        assertFalse(plain.contains("BR"))
        assertFalse(plain.contains("<"))
    }

    @Test
    fun `author-written BR text is preserved as content`() {
        assertEquals("Studio BR note: airing on Fridays.", SynopsisParser.plainText("Studio BR note: airing on Fridays."))
        assertEquals("A BR note\n\nNext line", SynopsisParser.plainText("A <b>BR</b> note<br>Next line"))
    }

    @Test
    fun `spaces around styled runs survive`() {
        val blocks = SynopsisParser.parse("A <b>bold</b> move, then <i>gently</i> onwards.")
        assertEquals(1, blocks.size)
        assertEquals("A bold move, then gently onwards.", blocks.single().plainText)
        assertEquals(listOf("bold", "gently"), blocks.single().segments.filter { it.bold || it.italic }.map { it.text })
    }

    @Test
    fun `paragraph tags split blocks and wrapper tags are stripped`() {
        val raw = "<p>First paragraph with <a href=\"https://example.com\">a link</a>.</p>" +
            "<p>Second <span class=\"x\">paragraph</span>.</p>"
        val blocks = SynopsisParser.parse(raw)
        assertEquals(listOf("First paragraph with a link.", "Second paragraph."), blocks.map { it.plainText })
    }

    @Test
    fun `bold and italic runs are flagged and keep their text`() {
        val blocks = SynopsisParser.parse("A <b>bold</b> and <i>italic</i> and <strong>strong</strong> <em>em</em> word.")
        assertEquals(1, blocks.size)
        val segments = blocks.first().segments
        assertEquals("A bold and italic and strong em word.", blocks.first().plainText)
        assertEquals("bold", segments.first { it.bold && !it.italic }.text)
        assertEquals("italic", segments.first { it.italic && !it.bold }.text)
        assertTrue(segments.any { it.bold && it.text.trim() == "strong" })
        assertTrue(segments.any { it.italic && it.text == "em" })
        assertTrue(segments.first().text.startsWith("A "))
        assertFalse(segments.first().bold || segments.first().italic)
    }

    @Test
    fun `named decimal and hex entities are decoded`() {
        val raw = "Tom &amp; Jerry&#39;s &quot;great&quot; &mdash; caf&#xE9; &hellip; 5&nbsp;&lt; 6 &amp; 7 &gt; 4 &amp;amp;"
        assertEquals("Tom & Jerry's \"great\" \u2014 caf\u00E9 \u2026 5 < 6 & 7 > 4 &amp;", SynopsisParser.plainText(raw))
    }

    @Test
    fun `escaped markup stays literal and never turns into emphasis`() {
        val blocks = SynopsisParser.parse("Use &lt;b&gt;tags&lt;/b&gt; literally &amp; safely")
        assertEquals("Use <b>tags</b> literally & safely", blocks.single().plainText)
        assertTrue(blocks.single().segments.none { it.bold || it.italic })
    }

    @Test
    fun `blank and null input produce no blocks`() {
        assertTrue(SynopsisParser.parse(null).isEmpty())
        assertTrue(SynopsisParser.parse("").isEmpty())
        assertTrue(SynopsisParser.parse("   \n <br> \n ").isEmpty())
        assertNull(SynopsisParser.plainText("  "))
        assertNull(SynopsisParser.plainText("<p></p>"))
        assertNull(null.asSynopsis())
        assertNull("   ".asSynopsis())
        assertEquals("Kept", " <p>Kept</p> ".asSynopsis())
    }

    @Test
    fun `excess whitespace and non-breaking spaces collapse while paragraphs survive`() {
        val raw = "  Line   one\n\n\nLine&nbsp;&nbsp;two  "
        assertEquals(listOf("Line one", "Line two"), SynopsisParser.parse(raw).map { it.plainText })
    }

    @Test
    fun `comments and unknown tags are removed but their text remains`() {
        val raw = "<!-- hidden -->Visible <unknown attr=\"1\">text</unknown> here"
        assertEquals("Visible text here", SynopsisParser.plainText(raw))
    }
}
