package app.anibasic.android.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-helper tests for the Phase 3I shared settings/content primitives. Compose rendering and
 * semantics require an instrumented/Compose test rule that this project does not currently
 * configure, so component interaction coverage is documented as a gap in PHASE_3I_VALIDATION.md.
 */
class SharedComponentsTest {

    @Test
    fun `accent swatch rows chunk into five columns by default and keep order`() {
        val colors = (0L until 12L).toList()
        val rows = accentSwatchRows(colors)

        assertEquals(3, rows.size)
        assertEquals(listOf(5, 5, 2), rows.map { it.size })
        assertEquals(colors, rows.flatten())
        assertEquals(AccentSwatchColumns, 5)
    }

    @Test
    fun `accent swatch rows respect an explicit column count and remainder`() {
        val colors = (0L until 7L).toList()
        val rows = accentSwatchRows(colors, columns = 3)

        assertEquals(listOf(listOf(0L, 1L, 2L), listOf(3L, 4L, 5L), listOf(6L)), rows)
    }

    @Test
    fun `accent swatch rows handle empty input and non-positive columns safely`() {
        assertTrue(accentSwatchRows(emptyList()).isEmpty())
        assertEquals(
            listOf(listOf(0L), listOf(1L)),
            accentSwatchRows(listOf(0L, 1L), columns = 0),
        )
    }

    @Test
    fun `named accent content description appends accent suffix`() {
        assertEquals("Midnight accent", accentSwatchContentDescription("Midnight"))
        assertEquals("Gold accent", accentSwatchContentDescription("Gold"))
    }

    @Test
    fun `unlabelled accent content description reports position and total`() {
        assertEquals("Accent colour 1 of 12", accentColorContentDescription(0, 12))
        assertEquals("Accent colour 12 of 12", accentColorContentDescription(11, 12))
    }
}
