package app.anibasic.android.ui.screens.details

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.anibasic.android.ui.components.AniScreenScaffold
import app.anibasic.android.ui.components.AniPrimaryButton
import app.anibasic.android.ui.components.AniTonalButton
import app.anibasic.android.ui.components.GlassIconButton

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
    var reloadKey by remember(videoId) { mutableStateOf(0) }
    var isLoading by remember(embedUrl, reloadKey) { mutableStateOf(embedUrl != null) }
    var errorMessage by remember(embedUrl, reloadKey) { mutableStateOf<String?>(null) }

    fun openExternal(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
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
                        val scheme = target.scheme?.lowercase()
                        if (scheme != "https" && scheme != "http") return true
                        val host = target.host?.lowercase().orEmpty()
                        val isYoutubeHost = host == "youtube.com" ||
                            host == "www.youtube.com" ||
                            host == "m.youtube.com" ||
                            host == "youtu.be" ||
                            host == "www.youtube-nocookie.com"
                        if (!isYoutubeHost) return true
                        // Keep only the official embed page inside the viewer. Anything else the
                        // player links to (watch page, channel, external site) leaves the app.
                        if (host == "www.youtube.com" && target.path?.startsWith("/embed/") == true) {
                            return false
                        }
                        openExternal(target.toString())
                        return true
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
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                ) {
                    Text(
                        text = "Trailer",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "Official YouTube player",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close trailer",
                    onClick = onBack,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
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
                        val currentError = errorMessage
                        when {
                            webView == null -> TrailerErrorPanel(
                                message = "This trailer link isn't a valid YouTube video.",
                            )

                            currentError != null -> TrailerErrorPanel(
                                message = currentError,
                                onRetry = {
                                    errorMessage = null
                                    isLoading = true
                                    reloadKey += 1
                                },
                            )

                            isLoading -> Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(28.dp),
                                )
                                Text(
                                    text = "Loading trailer\u2026",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (externalUrl != null) {
                        AniTonalButton(
                            text = "Open on YouTube",
                            onClick = { openExternal(externalUrl) },
                            icon = Icons.Rounded.OpenInNew,
                        )
                    }

                    Text(
                        text = "Playback uses YouTube's official embedded player and does not start automatically. If the player is blocked, open the trailer on YouTube.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TrailerErrorPanel(
    message: String,
    onRetry: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Trailer unavailable",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        if (onRetry != null) {
            Spacer(Modifier.height(12.dp))
            AniPrimaryButton(
                text = "Retry",
                onClick = onRetry,
                icon = Icons.Rounded.Refresh,
            )
        }
    }
}
