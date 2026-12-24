package app.anibasic.android.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.lerp
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.LocalAniWorld
import app.anibasic.android.ui.theme.OverlayOnArtStrong

/**
 * AniBasic emblem: a five-petal sakura blossom drawn as an authored vector mark. Petals are lit
 * from the top-left with the accent gradient and meet at a warm centre, so the logo reads at
 * launcher, navigation and splash sizes.
 */
@Composable
fun AniBasicEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.onBackground,
    contentDescription: String? = null,
) {
    val world = LocalAniWorld.current
    Canvas(
        modifier = modifier
            .size(size)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            ),
    ) {
        val w = this.size.width
        val h = this.size.height
        val r = minOf(w, h) * 0.46f
        val center = Offset(w / 2f, h / 2f)
        val petal = Path().apply {
            moveTo(0f, 0f)
            cubicTo(-r * 0.30f, -r * 0.20f, -r * 0.56f, -r * 0.62f, -r * 0.34f, -r * 0.94f)
            cubicTo(-r * 0.20f, -r * 1.08f, -r * 0.05f, -r * 1.04f, 0f, -r * 0.86f)
            cubicTo(r * 0.05f, -r * 1.04f, r * 0.20f, -r * 1.08f, r * 0.34f, -r * 0.94f)
            cubicTo(r * 0.56f, -r * 0.62f, r * 0.30f, -r * 0.20f, 0f, 0f)
            close()
        }
        repeat(5) { index ->
            rotate(degrees = index * 72f, pivot = center) {
                translate(left = center.x, top = center.y) {
                    drawPath(
                        path = petal,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                lerp(primaryColor, OverlayOnArtStrong, 0.58f),
                                primaryColor,
                                lerp(primaryColor, world.accentDeep, 0.42f),
                            ),
                            center = Offset(0f, -r * 0.52f),
                            radius = r * 1.15f,
                        ),
                    )
                    // A soft inner vein catches the light down each petal.
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, OverlayOnArtStrong.copy(alpha = 0.22f)),
                            startY = -r * 0.25f,
                            endY = -r * 0.74f,
                        ),
                        start = Offset(0f, -r * 0.25f),
                        end = Offset(0f, -r * 0.74f),
                        strokeWidth = (w * 0.022f).coerceAtLeast(1f),
                    )
                }
            }
        }
        drawCircle(
            color = lerp(world.glowWarm, secondaryColor, 0.28f),
            radius = r * 0.14f,
            center = center,
        )
        drawCircle(
            color = OverlayOnArtStrong.copy(alpha = 0.58f),
            radius = r * 0.055f,
            center = center,
        )
    }
}

@Composable
fun AniBasicWordmark(
    modifier: Modifier = Modifier,
    iconSize: Dp = 26.dp,
    textSize: Dp = 26.dp,
    baseColor: Color = MaterialTheme.colorScheme.onBackground,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        AniBasicEmblem(
            size = iconSize,
            primaryColor = accentColor,
            secondaryColor = baseColor,
        )
        Text(
            text = "AniBasic",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = AniDisplay,
                fontWeight = FontWeight.SemiBold,
                fontSize = textSize.value.sp,
                letterSpacing = (-0.3).sp,
            ),
            color = baseColor,
            maxLines = 1,
        )
    }
}


