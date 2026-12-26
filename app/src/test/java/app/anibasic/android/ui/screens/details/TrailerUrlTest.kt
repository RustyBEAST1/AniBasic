package app.anibasic.android.ui.screens.details

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrailerUrlTest {

    @Test
    fun `official embed URL disables autoplay for a real YouTube id`() {
        val id = "b7SgLqN0HrE"
        assertTrue(isSafeYoutubeVideoId(id))
        val embed = youtubeEmbedUrl(id)
        assertEquals(
            "https://www.youtube.com/embed/b7SgLqN0HrE?autoplay=0&playsinline=1&rel=0",
            embed,
        )
        assertTrue(embed!!.contains("autoplay=0"))
        assertEquals("https://www.youtube.com/watch?v=b7SgLqN0HrE", youtubeExternalWatchUrl(id))
    }

    @Test
    fun `unsafe or missing ids never build player or external URLs`() {
        listOf(null, "", "abc", "../evil", "id/with/slash", "id?autoplay=1", "id with space", "b7SgLqN0HrE&x=1")
            .forEach { raw ->
                assertFalse("expected rejection for $raw", isSafeYoutubeVideoId(raw))
                assertNull(youtubeEmbedUrl(raw))
                assertNull(youtubeExternalWatchUrl(raw))
            }
    }
}
