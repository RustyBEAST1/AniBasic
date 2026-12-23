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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.anibasic.android.ui.theme.AniDisplay

/**
 * AniBasic emblem: an open ring cradling a minimal "A" — legs in porcelain/ink, crossbar in the
 * accent, so the mark reads as an initial and as a play/ember cue.
 */
@Composable
fun AniBasicEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.onBackground,
    contentDescription: String? = null,
) {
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
        val stroke = w * 0.055f

        drawArc(
            color = primaryColor,
            startAngle = -62f,
            sweepAngle = 286f,
            useCenter = false,
            topLeft = Offset(w * 0.06f, h * 0.06f),
            size = Size(w * 0.88f, h * 0.88f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )

        val legs = Path().apply {
            moveTo(w * 0.30f, h * 0.70f)
            lineTo(w * 0.50f, h * 0.27f)
            lineTo(w * 0.70f, h * 0.70f)
        }
        drawPath(
            path = legs,
            color = secondaryColor,
            style = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        drawLine(
            color = primaryColor,
            start = Offset(w * 0.39f, h * 0.56f),
            end = Offset(w * 0.61f, h * 0.56f),
            strokeWidth = w * 0.075f,
            cap = StrokeCap.Round,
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
        AniBasicEmblem(size = iconSize)
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = baseColor)) {
                    append("Ani")
                }
                withStyle(
                    SpanStyle(
                        color = accentColor,
                        fontStyle = FontStyle.Italic,
                    ),
                ) {
                    append("Basic")
                }
            },
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = AniDisplay,
                fontSize = textSize.value.sp,
            ),
        )
    }
}
