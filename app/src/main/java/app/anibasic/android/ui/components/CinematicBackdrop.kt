package app.anibasic.android.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.util.LruCache
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.scale
import app.anibasic.android.core.runSuspendCatching
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import app.anibasic.android.ui.theme.LocalAniGradients
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.LocalAniWorld
import app.anibasic.android.ui.theme.OverlayOnArtStrong
import app.anibasic.android.ui.theme.OverlayScrim
import app.anibasic.android.ui.theme.rememberReducedMotion
import kotlin.math.roundToInt

/**
 * Remembers the artwork that most recently drove a screen's backdrop (Discover hero, Details
 * poster, Profile banner, Library focus item). Screens that do not pass their own artwork inherit
 * this URL, so the blurred colour field stays continuous while navigating instead of flashing to
 * a flat canvas.
 */
object BackdropMemory {
    private var current by mutableStateOf<String?>(null)

    val url: String? get() = current

    /** Stores [url] as the shared backdrop when it is non-blank; ignores blank values. */
    fun remember(url: String?) {
        val clean = url?.trim()?.takeIf { it.isNotEmpty() } ?: return
        if (clean != current) current = clean
    }
}

/** Tiny in-memory LRU of already-blurred backdrops (64x96 ARGB is ~24 KB per entry). */
internal object BackdropCache {
    private const val MAX_ENTRIES = 10
    private val cache = object : LruCache<String, ImageBitmap>(MAX_ENTRIES) {}

    fun get(url: String): ImageBitmap? = cache.get(url)

    fun put(url: String, image: ImageBitmap) {
        cache.put(url, image)
    }

    fun clear() {
        cache.evictAll()
    }
}

/**
 * Downsample -> blur -> cache. Loading and blurring run off the main thread; when the same URL is
 * requested again the cached result is returned immediately.
 */
internal suspend fun loadBlurredBackdrop(context: Context, url: String): ImageBitmap? {
    BackdropCache.get(url)?.let { return it }
    return withContext(Dispatchers.IO) {
        runSuspendCatching {
            val request = ImageRequest.Builder(context)
                .data(url)
                .size(BackdropMath.TARGET_MAX_WIDTH, BackdropMath.TARGET_MAX_HEIGHT)
                .allowHardware(false)
                .build()
            when (val result = context.imageLoader.execute(request)) {
                is SuccessResult -> (result.drawable as? BitmapDrawable)?.bitmap
                    ?.let(::blurBitmapForBackdrop)
                    ?.also { BackdropCache.put(url, it) }

                else -> null
            }
        }.getOrNull()
    }
}

/** Downsamples [source] to the backdrop target size and blurs it into a cached-ready bitmap. */
internal fun blurBitmapForBackdrop(source: Bitmap): ImageBitmap? {
    val (targetWidth, targetHeight) = BackdropMath.targetSize(source.width, source.height) ?: return null
    val scaled = if (source.width == targetWidth && source.height == targetHeight) {
        source
    } else {
        source.scale(targetWidth, targetHeight, filter = true)
    }
    return try {
        val pixels = IntArray(targetWidth * targetHeight)
        scaled.getPixels(pixels, 0, targetWidth, 0, 0, targetWidth, targetHeight)
        val blurred = BackdropMath.blurArgb(
            pixels = pixels,
            width = targetWidth,
            height = targetHeight,
            radius = BackdropMath.BLUR_RADIUS,
            passes = BackdropMath.BLUR_PASSES,
        )
        Bitmap.createBitmap(blurred, targetWidth, targetHeight, Bitmap.Config.ARGB_8888).asImageBitmap()
    } finally {
        if (scaled !== source) scaled.recycle()
    }
}

/**
 * Draws the shared cinematic backdrop behind foreground content:
 * 1. a restrained radial ambient glow in the accent / art-derived tint,
 * 2. the pre-blurred, downsampled artwork stretched to fill the screen and cross-faded in,
 * 3. a tonal scrim (from [LocalAniGradients]) on top so text and controls stay readable,
 * 4. a warm gold-ink wash near the bottom to blend the artwork into the canvas.
 *
 * When the chosen style/background is flat (Minimal / Minimal Solid) the backdrop is skipped.
 * Foreground artwork, text and controls are drawn above this layer and are never blurred.
 */
@Composable
fun CinematicBackdrop(
    modifier: Modifier = Modifier,
    artworkUrl: String? = null,
    glowColor: Color? = null,
) {
    val surfaces = LocalAniSurfaces.current
    val gradients = LocalAniGradients.current
    val world = LocalAniWorld.current
    val accent = MaterialTheme.colorScheme.primary
    val reducedMotion = rememberReducedMotion()
    val backdropAlpha = surfaces.backdropAlpha.coerceIn(0f, 1f)
    val glowVisible = surfaces.glowAlpha > 0.001f
    // AMOLED: the canvas is true black, so no color field, glows, pools or artwork are layered
    // over it. The world still colours buttons, chrome and text.
    val amoled = surfaces.isAmoled

    val explicit = artworkUrl?.trim()?.takeIf { it.isNotEmpty() }
    val remembered = BackdropMemory.url
    val effectiveUrl = explicit ?: remembered

    LaunchedEffect(explicit) { BackdropMemory.remember(explicit) }

    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(effectiveUrl, backdropAlpha, amoled) {
        if (amoled || backdropAlpha <= 0.001f || effectiveUrl == null) {
            bitmap = null
            return@LaunchedEffect
        }
        bitmap = BackdropCache.get(effectiveUrl) ?: loadBlurredBackdrop(context, effectiveUrl)
    }
    val fade by animateFloatAsState(
        targetValue = if (!amoled && bitmap != null && backdropAlpha > 0.001f) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 520,
            easing = FastOutSlowInEasing,
        ),
        label = "backdropFade",
    )

    val glow = glowColor ?: accent
    Box(
        modifier = modifier.drawBehind {
            if (amoled || (!glowVisible && backdropAlpha <= 0.001f)) return@drawBehind
            val glassField = surfaces.useGlass && backdropAlpha > 0.001f

            // Active color-world field: a vertical gradient carries the world's pools while the
            // light canvas stays soft and warm-ivory-tinted. Skipped for Minimal/Solid backgrounds
            // (no glass or no backdrop alpha).
            if (glassField) {
                drawRect(brush = Brush.verticalGradient(world.fieldBase))
            }

            val glowAlpha = surfaces.glowAlpha * if (surfaces.isDark) 1.35f else 0.55f
            val atmosphere = if (surfaces.isDark) 1f else 0.42f
            if (glowVisible) {
                // Ambient wash tuned to the active world: accent halo top-left, secondary sheen
                // top-right and a deeper falloff near the bottom.
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(glow.copy(alpha = glowAlpha), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.06f),
                        radius = size.width * 1.25f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            world.glowWarm.copy(alpha = 0.16f * atmosphere),
                            world.glowMid.copy(alpha = 0.07f * atmosphere),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.94f, size.height * 0.04f),
                        radius = size.width * 0.82f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            world.glowCool.copy(alpha = 0.14f * atmosphere),
                            glow.copy(alpha = 0.07f * atmosphere),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.86f, size.height * 0.94f),
                        radius = size.width * 1.05f,
                    ),
                )
            }

            val image = bitmap
            if (image != null && fade > 0.001f && backdropAlpha > 0.001f) {
                val layerAlpha = fade * backdropAlpha
                drawImage(
                    image = image,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    alpha = layerAlpha,
                    filterQuality = FilterQuality.Low,
                )
                drawRect(
                    brush = Brush.verticalGradient(gradients.backdropScrim),
                    alpha = layerAlpha,
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            world.glowCool.copy(alpha = 0.12f * layerAlpha),
                            world.glowWarm.copy(alpha = 0.07f * layerAlpha),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.9f, size.height * 0.95f),
                        radius = size.width,
                    ),
                )
            } else if (!glassField && backdropAlpha > 0.001f) {
                // Artwork not ready yet (or unavailable): a quiet ink wash keeps the canvas alive
                // without ever showing a blank flash or a spinner.
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            OverlayOnArtStrong.copy(alpha = if (surfaces.isDark) 0.035f else 0.22f),
                            Color.Transparent,
                            OverlayScrim.copy(alpha = if (surfaces.isDark) 0.20f else 0.0f),
                        ),
                    ),
                )
            }

            if (glassField) {
                // Color-world pools (Smoked Gold by default) sit under each tile plus pin
                // glints so glass visibly refracts the world's palette.
                val u = minOf(size.width / 316f, size.height / 656f)
                world.pools.forEach { pool ->
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(pool.color.copy(alpha = pool.alpha), Color.Transparent),
                            center = Offset(size.width * pool.x, size.height * pool.y),
                            radius = ((pool.radiusX + pool.radiusY) / 2f) * u,
                        ),
                    )
                }
            }
        },
    )
}
