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
import app.anibasic.android.ui.theme.AuroraBlue
import app.anibasic.android.ui.theme.AuroraMagenta
import app.anibasic.android.ui.theme.LocalAniGradients
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.SakuraPink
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
 * 4. a warm ember wash near the bottom to blend the artwork into the canvas.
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
    val accent = MaterialTheme.colorScheme.primary
    val reducedMotion = rememberReducedMotion()
    val backdropAlpha = surfaces.backdropAlpha.coerceIn(0f, 1f)
    val glowVisible = surfaces.glowAlpha > 0.001f

    val explicit = artworkUrl?.trim()?.takeIf { it.isNotEmpty() }
    val remembered = BackdropMemory.url
    val effectiveUrl = explicit ?: remembered

    LaunchedEffect(explicit) { BackdropMemory.remember(explicit) }

    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(effectiveUrl, backdropAlpha) {
        if (backdropAlpha <= 0.001f || effectiveUrl == null) {
            bitmap = null
            return@LaunchedEffect
        }
        bitmap = BackdropCache.get(effectiveUrl) ?: loadBlurredBackdrop(context, effectiveUrl)
    }
    val fade by animateFloatAsState(
        targetValue = if (bitmap != null && backdropAlpha > 0.001f) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 520,
            easing = FastOutSlowInEasing,
        ),
        label = "backdropFade",
    )

    val glow = glowColor ?: accent
    Box(
        modifier = modifier.drawBehind {
            if (!glowVisible && backdropAlpha <= 0.001f) return@drawBehind
            val glassField = surfaces.useGlass && backdropAlpha > 0.001f
            val darkField = surfaces.isDark

            // Silver Chrome field: a graphite-blue canvas carries the brushed silver pools while
            // the light canvas stays cool porcelain. Skipped for Minimal/Solid backgrounds
            // (no glass or no backdrop alpha).
            if (glassField) {
                drawRect(
                    brush = Brush.verticalGradient(
                        if (darkField) {
                            listOf(Color(0xFF0E1118), Color(0xFF06080C), Color(0xFF12161F))
                        } else {
                            listOf(Color(0xFFFAFCFF), Color(0xFFEEF3FA), Color(0xFFF3F7FC))
                        },
                    ),
                )
            }

            val glowAlpha = surfaces.glowAlpha * if (surfaces.isDark) 1.35f else 0.55f
            val atmosphere = if (surfaces.isDark) 1f else 0.42f
            if (glowVisible) {
                // Silver wash: a platinum halo top-left, an ice-blue sheen top-right and a
                // cooler steel falloff near the bottom, echoing the Silver Chrome field.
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
                            SakuraPink.copy(alpha = 0.16f * atmosphere),
                            AuroraMagenta.copy(alpha = 0.07f * atmosphere),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.94f, size.height * 0.04f),
                        radius = size.width * 0.82f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AuroraBlue.copy(alpha = 0.14f * atmosphere),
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
                            AuroraBlue.copy(alpha = 0.12f * layerAlpha),
                            SakuraPink.copy(alpha = 0.07f * layerAlpha),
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
                            Color.White.copy(alpha = if (surfaces.isDark) 0.035f else 0.22f),
                            Color.Transparent,
                            Color.Black.copy(alpha = if (surfaces.isDark) 0.20f else 0.0f),
                        ),
                    ),
                )
            }

            if (glassField) {
                // Silver Chrome: brushed silver, steel-blue and ice pools sit under each bento
                // tile (plus white pin glints) so the glass visibly refracts light, while the
                // light theme keeps a cooler porcelain field.
                val u = minOf(size.width / 316f, size.height / 656f)
                fun pool(
                    xPct: Float,
                    yPct: Float,
                    radiusX: Float,
                    radiusY: Float,
                    color: Color,
                    alpha: Float,
                ) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(color.copy(alpha = alpha), Color.Transparent),
                            center = Offset(size.width * xPct, size.height * yPct),
                            radius = ((radiusX + radiusY) / 2f) * u,
                        ),
                    )
                }
                if (darkField) {
                    pool(0.86f, 0.08f, 84f, 60f, Color(0xFFD6E2F6), 0.86f)
                    pool(0.06f, 0.14f, 130f, 108f, Color(0xFF687EA8), 0.96f)
                    pool(1.00f, 0.34f, 138f, 120f, Color(0xFF8EBEF4), 0.74f)
                    pool(0.46f, 0.41f, 140f, 116f, Color(0xFFB8C8E2), 0.62f)
                    pool(0.03f, 0.62f, 156f, 126f, Color(0xFFACBCD6), 0.56f)
                    pool(0.93f, 0.72f, 172f, 148f, Color(0xFF7088B6), 0.82f)
                    pool(0.44f, 1.00f, 194f, 142f, Color(0xFFCEDCF4), 0.74f)
                    pool(0.12f, 0.88f, 40f, 20f, Color(0xFFAAD2FF), 0.42f)
                    pool(0.79f, 0.19f, 34f, 16f, Color.White, 0.56f)
                    pool(0.06f, 0.48f, 24f, 11f, Color(0xFFF0F6FF), 0.44f)
                    pool(0.94f, 0.58f, 22f, 10f, Color(0xFFC8DEFA), 0.46f)
                } else {
                    pool(0.86f, 0.08f, 92f, 66f, Color(0xFFC6D6EE), 0.78f)
                    pool(0.06f, 0.14f, 132f, 110f, Color(0xFF96AACC), 0.54f)
                    pool(1.00f, 0.34f, 140f, 124f, Color(0xFFA6C6F0), 0.54f)
                    pool(0.46f, 0.41f, 142f, 118f, Color(0xFFD6E0F0), 0.58f)
                    pool(0.03f, 0.62f, 158f, 128f, Color(0xFFC4D2E8), 0.56f)
                    pool(0.93f, 0.72f, 176f, 152f, Color(0xFFA0B4D6), 0.56f)
                    pool(0.44f, 1.00f, 196f, 142f, Color(0xFFCEDCF2), 0.62f)
                    pool(0.62f, 0.22f, 120f, 120f, Color.White, 0.52f)
                    pool(0.79f, 0.19f, 38f, 17f, Color.White, 0.88f)
                    pool(0.06f, 0.48f, 26f, 12f, Color.White, 0.72f)
                }
            }
        },
    )
}
