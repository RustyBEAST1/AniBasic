package app.anibasic.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

/** Process-wide gate so the launch reveal plays once per process, never on rotation or tab changes. */
object LaunchGate {
    @Volatile private var shown = false

    fun consume(): Boolean {
        if (shown) return false
        shown = true
        return true
    }

    internal fun resetForTests() {
        shown = false
    }
}

/**
 * Cinematic launch: deep charcoal -> warm ember light -> a thin streak crossing the frame ->
 * emblem and wordmark rising into view -> dissolve into Discover. Discover initialises underneath,
 * so this overlay never gates navigation or data loading. Reduced-motion users get a short, still
 * title card with no streak or movement.
 */
@Composable
fun CinematicLaunchOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduced = rememberReducedMotion()
    val progress = remember { Animatable(0f) }
    LaunchedEffect(reduced) {
        if (reduced) {
            delay(320)
            onFinished()
        } else {
            progress.animateTo(1f, tween(durationMillis = 1650, easing = FastOutSlowInEasing))
            delay(140)
            onFinished()
        }
    }
    val p = if (reduced) 1f else progress.value
    val logoIn = ((p - 0.34f) / 0.36f).coerceIn(0f, 1f)
    val logoAlpha = logoIn * logoIn * (3f - 2f * logoIn)
    val exit = ((p - 0.9f) / 0.1f).coerceIn(0f, 1f)
    val ember = when {
        reduced -> 0.55f
        p < 0.35f -> (p / 0.35f) * 0.75f
        else -> (0.75f * (1f - exit)).coerceAtLeast(0f)
    }
    val streak = if (reduced) 1f else ((p - 0.04f) / 0.46f).coerceIn(0f, 1f)
    val streakFade = if (reduced) 0f else (sin(streak * PI).toFloat()).coerceIn(0f, 1f)
    val ink = Color(0xFF0B0C0F)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ink)
            .clearAndSetSemantics { contentDescription = "AniBasic" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.48f)
            val radius = max(size.width, size.height) * 0.58f
            if (ember > 0f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFE08A46).copy(alpha = 0.20f * ember),
                            Color(0xFFB85C2A).copy(alpha = 0.08f * ember),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = radius,
                    ),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFB56B).copy(alpha = 0.16f * ember), Color.Transparent),
                        center = center,
                        radius = 220f,
                    ),
                    radius = 220f,
                    center = center,
                )
            }
            if (!reduced && streakFade > 0f) {
                val y = center.y - size.height * 0.07f
                val x = -size.width * 0.25f + streak * size.width * 1.5f
                val half = size.width * 0.22f
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color(0xFFFFC48A).copy(alpha = 0.85f * streakFade), Color.Transparent),
                        startX = x - half,
                        endX = x + half,
                    ),
                    start = Offset(x - half, y),
                    end = Offset(x + half, y),
                    strokeWidth = 2.2f,
                )
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color(0xFFE08A46).copy(alpha = 0.3f * streakFade), Color.Transparent),
                        startX = x - half * 0.8f,
                        endX = x + half * 0.8f,
                    ),
                    start = Offset(x - half * 0.8f, y),
                    end = Offset(x + half * 0.8f, y),
                    strokeWidth = 9f,
                )
            }
        }
        val fade = 1f - exit
        Column(
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .graphicsLayer {
                    alpha = logoAlpha * fade
                    scaleX = 0.94f + 0.06f * logoAlpha
                    scaleY = 0.94f + 0.06f * logoAlpha
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AniBasicEmblem(
                size = 64.dp,
                primaryColor = Color(0xFFE08A46),
                secondaryColor = Color(0xFFF2ECE2),
            )
            Text(
                text = "AniBasic",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 46.sp,
                    lineHeight = 50.sp,
                    letterSpacing = (-0.8).sp,
                ),
                color = Color(0xFFF2ECE2),
            )
            Box(
                modifier = Modifier
                    .size(width = 30.dp, height = 2.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE08A46)),
            )
            Text(
                text = "YOUR ANIME, IN FOCUS",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.6.sp),
                color = Color(0xFFF2ECE2).copy(alpha = 0.62f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Static shimmer-backed artwork placeholder used while image bytes or poster URLs resolve.
 * The shimmer clock comes from the nearest SkeletonShimmer (or a single shared bone clock) and
 * stops under reduced motion. [markSize] is kept for call-site compatibility with remote artwork.
 */
@Composable
@Suppress("UNUSED_PARAMETER")
fun SkeletonTile(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    markSize: Dp = 24.dp,
) {
    SkeletonBone(modifier = modifier, shape = shape)
}
