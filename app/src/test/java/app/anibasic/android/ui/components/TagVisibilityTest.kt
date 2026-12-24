package app.anibasic.android.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TagVisibilityTest {

    @Test
    fun `collapsed tag groups show only the leading provider tags until expanded`() {
        val tags = listOf("Action", "Adventure", "Drama", "Fantasy", "Mystery", "Slice of Life")

        assertTrue(canCollapseTags(tags.size, collapsedCount = 5))
        assertEquals(tags.take(5), visibleTagLabels(tags, collapsedCount = 5, expanded = false))
        assertEquals(tags, visibleTagLabels(tags, collapsedCount = 5, expanded = true))
    }

    @Test
    fun `short tag groups never collapse and keep every tag`() {
        val tags = listOf("Action", "Drama", "Fantasy")

        assertFalse(canCollapseTags(tags.size, collapsedCount = 5))
        assertEquals(tags, visibleTagLabels(tags, collapsedCount = 5, expanded = false))
        assertFalse(canCollapseTags(tags.size, collapsedCount = 5))
    }

    @Test
    fun `collapsed limit falls back to one and never drops all tags`() {
        val tags = listOf("Action", "Drama")

        assertEquals(1, collapsedTagLimit(0))
        assertEquals(listOf("Action"), visibleTagLabels(tags, collapsedCount = 0, expanded = false))
        assertTrue(canCollapseTags(tags.size, collapsedCount = 0))
    }
}
