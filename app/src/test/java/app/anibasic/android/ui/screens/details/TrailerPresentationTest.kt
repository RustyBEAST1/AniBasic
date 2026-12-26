package app.anibasic.android.ui.screens.details

import org.junit.Assert.assertEquals
import org.junit.Test

class TrailerPresentationTest {

    @Test
    fun `state prefers invalid link, then error, then loading, then ready`() {
        assertEquals(
            TrailerPlayerUiState.InvalidLink,
            trailerPlayerUiState(embedUrl = null, errorMessage = "boom", isLoading = true),
        )
        assertEquals(
            TrailerPlayerUiState.Error("boom"),
            trailerPlayerUiState(
                embedUrl = "https://www.youtube.com/embed/b7SgLqN0HrE",
                errorMessage = "boom",
                isLoading = true,
            ),
        )
        assertEquals(
            TrailerPlayerUiState.Loading,
            trailerPlayerUiState(
                embedUrl = "https://www.youtube.com/embed/b7SgLqN0HrE",
                errorMessage = null,
                isLoading = true,
            ),
        )
        assertEquals(
            TrailerPlayerUiState.Ready,
            trailerPlayerUiState(
                embedUrl = "https://www.youtube.com/embed/b7SgLqN0HrE",
                errorMessage = null,
                isLoading = false,
            ),
        )
    }

    @Test
    fun `navigation blocks missing and non-http schemes and non-YouTube hosts`() {
        val blocked = listOf(
            Triple(null, "www.youtube.com", "/embed/b7SgLqN0HrE"),
            Triple("", "www.youtube.com", "/embed/b7SgLqN0HrE"),
            Triple("ftp", "www.youtube.com", "/embed/b7SgLqN0HrE"),
            Triple("javascript", "www.youtube.com", "/embed/b7SgLqN0HrE"),
            Triple("file", "www.youtube.com", "/embed/b7SgLqN0HrE"),
            Triple("https", null, "/embed/b7SgLqN0HrE"),
            Triple("https", "", "/embed/b7SgLqN0HrE"),
            Triple("https", "example.com", "/embed/b7SgLqN0HrE"),
            Triple("https", "youtube.com.evil.test", "/embed/b7SgLqN0HrE"),
            Triple("https", "www.youtube.com.attacker.example", "/embed/b7SgLqN0HrE"),
            Triple("https", "m.youtube.com.evil.test", "/embed/b7SgLqN0HrE"),
            Triple("https", "www.youtube.com.", "/embed/b7SgLqN0HrE"),
            Triple("https", "notyoutube.com", "/embed/b7SgLqN0HrE"),
        )
        blocked.forEach { (scheme, host, path) ->
            assertEquals(
                "expected block for $scheme://$host$path",
                TrailerNavigationDecision.Block,
                trailerNavigationDecision(scheme, host, path),
            )
        }
    }

    @Test
    fun `only the official www youtube embed page stays inside the player`() {
        assertEquals(
            TrailerNavigationDecision.KeepInPlayer,
            trailerNavigationDecision("https", "www.youtube.com", "/embed/b7SgLqN0HrE"),
        )
        assertEquals(
            TrailerNavigationDecision.KeepInPlayer,
            trailerNavigationDecision("HTTPS", "WWW.YOUTUBE.COM", "/embed/b7SgLqN0HrE"),
        )
        val external = listOf(
            Triple("https", "www.youtube.com", "/watch?v=b7SgLqN0HrE"),
            Triple("https", "www.youtube.com", null),
            Triple("https", "youtube.com", "/embed/b7SgLqN0HrE"),
            Triple("https", "m.youtube.com", "/embed/b7SgLqN0HrE"),
            Triple("https", "youtu.be", "/b7SgLqN0HrE"),
            Triple("https", "www.youtube-nocookie.com", "/embed/b7SgLqN0HrE"),
            Triple("http", "www.youtube.com", "/watch?v=b7SgLqN0HrE"),
        )
        external.forEach { (scheme, host, path) ->
            assertEquals(
                "expected external open for $scheme://$host$path",
                TrailerNavigationDecision.OpenExternal,
                trailerNavigationDecision(scheme, host, path),
            )
        }
    }
}
