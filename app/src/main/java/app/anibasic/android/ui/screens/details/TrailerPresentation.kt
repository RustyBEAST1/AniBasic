package app.anibasic.android.ui.screens.details

/** Top-level state of the trailer player derived from the embed URL and WebView callbacks. */
internal sealed interface TrailerPlayerUiState {
    /** The route carried an id that is not a safe YouTube video id, so no player was built. */
    data object InvalidLink : TrailerPlayerUiState

    /** The official embed page is still loading. */
    data object Loading : TrailerPlayerUiState

    /** The embed page failed; [message] is shown in the solid error panel. */
    data class Error(val message: String) : TrailerPlayerUiState

    /** The embed page finished loading and the WebView is showing it. */
    data object Ready : TrailerPlayerUiState
}

/**
 * Maps the player's inputs to exactly one visible state, preserving the original precedence:
 * invalid link first, then a recorded error, then loading, otherwise the player itself.
 */
internal fun trailerPlayerUiState(
    embedUrl: String?,
    errorMessage: String?,
    isLoading: Boolean,
): TrailerPlayerUiState = when {
    embedUrl == null -> TrailerPlayerUiState.InvalidLink
    errorMessage != null -> TrailerPlayerUiState.Error(errorMessage)
    isLoading -> TrailerPlayerUiState.Loading
    else -> TrailerPlayerUiState.Ready
}

/** What the in-app WebView should do with a navigation request while a trailer is playing. */
internal enum class TrailerNavigationDecision {
    /** Ignore the request: non-http(s) schemes and non-YouTube hosts never leave the viewer. */
    Block,

    /** Keep the official YouTube embed page inside the WebView. */
    KeepInPlayer,

    /** Hand the YouTube page to the system browser / YouTube app. */
    OpenExternal,
}

private val TrailerYoutubeHosts = setOf(
    "youtube.com",
    "www.youtube.com",
    "m.youtube.com",
    "youtu.be",
    "www.youtube-nocookie.com",
)

/**
 * Navigation policy for the trailer WebView. Only http(s) YouTube hosts are allowed; only the
 * official www.youtube.com/embed/ page stays inside the viewer, while every other allowed YouTube
 * link opens externally. Null or malformed targets are blocked.
 */
internal fun trailerNavigationDecision(
    scheme: String?,
    host: String?,
    path: String?,
): TrailerNavigationDecision {
    val normalizedScheme = scheme?.lowercase()
    if (normalizedScheme != "https" && normalizedScheme != "http") {
        return TrailerNavigationDecision.Block
    }
    val normalizedHost = host?.lowercase().orEmpty()
    if (normalizedHost !in TrailerYoutubeHosts) {
        return TrailerNavigationDecision.Block
    }
    if (normalizedHost == "www.youtube.com" && path?.startsWith("/embed/") == true) {
        return TrailerNavigationDecision.KeepInPlayer
    }
    return TrailerNavigationDecision.OpenExternal
}

internal const val TRAILER_LOADING_MESSAGE = "Loading trailer\u2026"
internal const val TRAILER_INVALID_LINK_MESSAGE = "This trailer link isn't a valid YouTube video."
