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
import app.anibasic.android.ui.theme.LocalAniWorld
import app.anibasic.android.ui.theme.rememberReducedMotion
import androidx.compose.ui.graphics.lerp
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
 * Cinematic launch: smoked ink -> warm gold bloom light -> a thin gold streak crossing the frame ->
 * blossom emblem and wordmark rising into view -> dissolve into Discover. Discover initialises
 * underneath, so this overlay never gates navigation or data loading. Reduced-motion users get a
 * short, still title card with no streak or movement.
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
    val world = LocalAniWorld.current
    val ink = world.background
    val blossom = world.accent
    val sakura = world.glowWarm
    val porcelain = world.onBackground
    val coolGlow = world.glowCool
    val deepInk = world.accentDeep
    val streakLight = world.accentSecondary
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        lerp(world.background, world.accent, 0.10f),
                        ink,
                        world.fieldBase.lastOrNull() ?: ink,
                    ),
                ),
            )
            .clearAndSetSemantics { contentDescription = "AniBasic" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.46f)
            val radius = max(size.width, size.height) * 0.58f
            // Warm gold bloom wash in the upper corners, independent of the reveal clock so the
            // first frame already carries the smoked-gold atmosphere.
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(sakura.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.08f),
                    radius = size.width * 0.85f,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(coolGlow.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.08f, size.height * 0.96f),
                    radius = size.width * 0.9f,
                ),
            )
            if (ember > 0f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            blossom.copy(alpha = 0.26f * ember),
                            deepInk.copy(alpha = 0.10f * ember),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = radius,
                    ),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(sakura.copy(alpha = 0.18f * ember), Color.Transparent),
                        center = center,
                        radius = 230f,
                    ),
                    radius = 230f,
                    center = center,
                )
            }
            if (!reduced && streakFade > 0f) {
                val y = center.y - size.height * 0.07f
                val x = -size.width * 0.25f + streak * size.width * 1.5f
                val half = size.width * 0.22f
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, streakLight.copy(alpha = 0.9f * streakFade), Color.Transparent),
                        startX = x - half,
                        endX = x + half,
                    ),
                    start = Offset(x - half, y),
                    end = Offset(x + half, y),
                    strokeWidth = 2.2f,
                )
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, sakura.copy(alpha = 0.32f * streakFade), Color.Transparent),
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
                size = 68.dp,
                primaryColor = blossom,
                secondaryColor = porcelain,
            )
            Text(
                text = "AniBasic",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 46.sp,
                    lineHeight = 50.sp,
                    letterSpacing = (-0.8).sp,
                ),
                color = porcelain,
            )
            Box(
                modifier = Modifier
                    .size(width = 30.dp, height = 2.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(blossom, sakura))),
            )
            Text(
                text = "Track. Organise. Enjoy.",
                style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 0.4.sp),
                color = porcelain.copy(alpha = 0.80f),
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
