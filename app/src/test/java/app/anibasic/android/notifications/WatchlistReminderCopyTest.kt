package app.anibasic.android.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class WatchlistReminderCopyTest {

    @Test
    fun `single title with episode progress renders values instead of placeholders`() {
        val body = watchlistReminderBody(listOf(12 to "Frieren: Beyond Journey's End"))

        assertEquals("You're on episode 12 of Frieren: Beyond Journey's End.", body)
        assertFalse(body.contains("\${"))
        assertFalse(body.contains("{only."))
    }

    @Test
    fun `single title without progress renders waiting text instead of placeholders`() {
        val body = watchlistReminderBody(listOf(0 to "Frieren"))

        assertEquals("Frieren is waiting for you in Watching.", body)
        assertFalse(body.contains("\${"))
        assertFalse(body.contains("{only."))
    }

    @Test
    fun `multiple titles join preferred titles`() {
        val body = watchlistReminderBody(listOf(3 to "Frieren", 0 to "Monster"))

        assertEquals("Frieren, Monster are waiting in Watching.", body)
    }
}
