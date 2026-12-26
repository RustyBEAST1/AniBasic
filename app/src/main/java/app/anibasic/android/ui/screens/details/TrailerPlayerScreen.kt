package app.anibasic.android.ui.screens.details

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import app.anibasic.android.ui.components.AniActionPill
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.AniType
import app.anibasic.android.ui.theme.LocalAniInsets
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.aniContentSurface

private val YoutubeVideoIdPattern = Regex("^[A-Za-z0-9_-]{6,20}$")

/** Accepts only the video id shape YouTube uses; anything else is rejected before building a URL. */
internal fun isSafeYoutubeVideoId(videoId: String?): Boolean =
    videoId != null && YoutubeVideoIdPattern.matches(videoId)

/**
 * Official YouTube embed URL for in-app playback. Autoplay is explicitly disabled and inline
 * playback is requested so the user starts the trailer themselves.
 */
internal fun youtubeEmbedUrl(videoId: String?): String? =
    videoId?.takeIf(::isSafeYoutubeVideoId)?.let { id ->
        "https://www.youtube.com/embed/$id?autoplay=0&playsinline=1&rel=0"
    }

/** Public watch URL used as the external fallback when the in-app player cannot load. */
internal fun youtubeExternalWatchUrl(videoId: String?): String? =
    videoId?.takeIf(::isSafeYoutubeVideoId)?.let { id -> "https://www.youtube.com/watch?v=$id" }

/**
 * Dedicated trailer player. The provider's real YouTube id is loaded into YouTube's own embed
 * page inside a WebView; nothing is scraped, no direct media stream is requested and no unofficial
 * endpoint is used. Loading, error and retry states sit above the player, with a clear external
 * fallback to the public YouTube watch page.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TrailerPlayerScreen(
    videoId: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val embedUrl = remember(videoId) { youtubeEmbedUrl(videoId) }
    val externalUrl = remember(videoId) { youtubeExternalWatchUrl(videoId) }
    var reloadKey by remember(videoId) { mutableIntStateOf(0) }
    var isLoading by remember(embedUrl, reloadKey) { mutableStateOf(embedUrl != null) }
    var errorMessage by remember(embedUrl, reloadKey) { mutableStateOf<String?>(null) }

    fun openExternal(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    val webView = remember(embedUrl, reloadKey, context) {
        embedUrl?.let { url ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.javaScriptCanOpenWindowsAutomatically = false
                settings.setSupportMultipleWindows(false)
                // No autoplay: the embed URL plus this gesture requirement mean the user taps play.
                settings.mediaPlaybackRequiresUserGesture = true
                settings.loadsImagesAutomatically = true
                setBackgroundColor(android.graphics.Color.BLACK)
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val target = request?.url ?: return true
                        return when (
                            trailerNavigationDecision(
                                scheme = target.scheme,
                                host = target.host,
                                path = target.path,
                            )
                        ) {
                            TrailerNavigationDecision.Block -> true
                            TrailerNavigationDecision.KeepInPlayer -> false
                            TrailerNavigationDecision.OpenExternal -> {
                                openExternal(target.toString())
                                true
                            }
                        }
                    }

                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                        super.onPageStarted(view, url, favicon)
                        if (errorMessage == null) isLoading = true
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        if (errorMessage == null) isLoading = false
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?,
                    ) {
                        super.onReceivedError(view, request, error)
                        if (request?.isForMainFrame == true) {
                            isLoading = false
                            errorMessage = error?.description?.toString()?.takeIf { it.isNotBlank() }
                                ?: "The trailer player could not load."
                        }
                    }

                    override fun onReceivedHttpError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        errorResponse: WebResourceResponse?,
                    ) {
                        super.onReceivedHttpError(view, request, errorResponse)
                        if (request?.isForMainFrame == true) {
                            isLoading = false
                            errorMessage = "The trailer player returned an error (${errorResponse?.statusCode ?: "unknown"})."
                        }
                    }
                }
                loadUrl(url)
            }
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView?.stopLoading()
            webView?.webViewClient = WebViewClient()
            webView?.destroy()
        }
    }

    AniScreenScaffold {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = LocalAniInsets.current.navigationBarBottom),
        ) {
            AniScreenHeader(
                title = "Trailer",
                subtitle = "Official YouTube player",
                onBack = onBack,
                trailing = {
                    AniIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close trailer",
                        onClick = onBack,
                    )
                },
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = AniSpacingScale.space5),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space3),
                ) {
                    val playerShape = MaterialTheme.shapes.large
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(playerShape)
                            .background(Color.Black)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), playerShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (webView != null) {
                            key(webView) {
                                AndroidView(
                                    factory = { webView },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        when (val uiState = trailerPlayerUiState(embedUrl, errorMessage, isLoading)) {
                            TrailerPlayerUiState.InvalidLink -> TrailerErrorPanel(
                                message = TRAILER_INVALID_LINK_MESSAGE,
                            )

                            is TrailerPlayerUiState.Error -> TrailerErrorPanel(
                                message = uiState.message,
                                onRetry = {
                                    errorMessage = null
                                    isLoading = true
                                    reloadKey += 1
                                },
                            )

                            TrailerPlayerUiState.Loading -> TrailerLoadingPanel()

                            TrailerPlayerUiState.Ready -> Unit
                        }
                    }

                    if (externalUrl != null) {
                        AniActionPill(
                            label = "Open on YouTube",
                            onClick = { openExternal(externalUrl) },
                            leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                        )
                    }

                    Text(
                        text = "Playback uses YouTube's official embedded player and does not start automatically. If the player is blocked, open the trailer on YouTube.",
                        style = AniType.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = AniSpacingScale.space2),
                    )
                }
            }
        }
    }
}

/** Solid loading panel shown over the black player frame while the embed page loads. */
@Composable
private fun TrailerLoadingPanel() {
    Column(
        modifier = Modifier
            .aniContentSurface(shape = RoundedCornerShape(AniRadius.control), raised = true)
            .padding(
                horizontal = AniSpacingScale.space4,
                vertical = AniSpacingScale.space3,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space2),
    ) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 2.dp,
            modifier = Modifier.size(26.dp),
        )
        Text(
            text = TRAILER_LOADING_MESSAGE,
            style = AniType.metadata,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Solid error panel filling the player frame; the retry action rebuilds the WebView. */
@Composable
private fun TrailerErrorPanel(
    message: String,
    onRetry: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalAniSurfaces.current.contentSurfaceRaised)
            .padding(
                horizontal = AniSpacingScale.space4,
                vertical = AniSpacingScale.space2,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(AniSpacingScale.space1))
        Text(
            text = "Trailer unavailable",
            style = AniType.cardTitleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(AniSpacingScale.space1))
        Text(
            text = message,
            style = AniType.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        if (onRetry != null) {
            Spacer(Modifier.height(AniSpacingScale.space2))
            AniActionPill(
                label = "Retry",
                onClick = onRetry,
                primary = true,
                leadingIcon = Icons.Rounded.Refresh,
            )
        }
    }
}
