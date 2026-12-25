package app.anibasic.android.ui.theme

import android.animation.ValueAnimator
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.anibasic.android.data.repository.AniListPosterRepository
import app.anibasic.android.domain.model.AnimationIntensity
import app.anibasic.android.domain.model.AppearanceSettings
import app.anibasic.android.domain.model.FontWeightPreset
import app.anibasic.android.domain.model.LayoutDensity

val LocalAppearanceSettings = staticCompositionLocalOf { AppearanceSettings() }
val LocalAppSpacing = staticCompositionLocalOf { AppSpacing() }
val LocalAppDimensions = staticCompositionLocalOf { AppDimensions() }
val LocalAniListPosterRepository = staticCompositionLocalOf<AniListPosterRepository?> { null }

/**
 * Density-aware spacing scale snapped to the Gilded Night 4dp grid
 * (4, 8, 12, 16, 20, 24, 32dp). Every value in every density variant is a multiple of 4dp.
 */
@Immutable
data class AppSpacing(
    val xs: Dp = AniSpacingScale.space1,
    val sm: Dp = AniSpacingScale.space2,
    val md: Dp = AniSpacingScale.space3,
    val lg: Dp = AniSpacingScale.space5,
    val xl: Dp = AniSpacingScale.space8,
    val screenHorizontal: Dp = AniLayout.screenHorizontal,
    val sectionGap: Dp = AniSpacingScale.space6,
    val cardGap: Dp = AniSpacingScale.space3,
    /** Smallest gap between stacked items inside a card, chip row or list section. */
    val itemGap: Dp = AniSpacingScale.space2,
) {
    companion object {
        fun forDensity(density: LayoutDensity): AppSpacing = when (density) {
            LayoutDensity.COMPACT -> AppSpacing(
                xs = AniSpacingScale.space1,
                sm = AniSpacingScale.space2,
                md = AniSpacingScale.space3,
                lg = AniSpacingScale.space4,
                xl = AniSpacingScale.space6,
                screenHorizontal = AniSpacingScale.space4,
                sectionGap = AniSpacingScale.space4,
                cardGap = AniSpacingScale.space2,
                itemGap = AniSpacingScale.space1,
            )

            LayoutDensity.COMFORTABLE -> AppSpacing()

            LayoutDensity.SPACIOUS -> AppSpacing(
                xs = AniSpacingScale.space1,
                sm = AniSpacingScale.space2,
                md = AniSpacingScale.space4,
                lg = AniSpacingScale.space6,
                xl = AniSpacingScale.space8,
                screenHorizontal = AniSpacingScale.space6,
                sectionGap = AniSpacingScale.space8,
                cardGap = AniSpacingScale.space5,
                itemGap = AniSpacingScale.space3,
            )
        }
    }
}

@Immutable
data class AppDimensions(
    val cardCornerRadius: Dp = AniRadius.card,
    val posterWidth: Dp = 140.dp,
    val posterAspectRatio: Float = 0.67f,
    val heroHeight: Dp = 268.dp,
    val bottomBarClearance: Dp = AniLayout.dockClearance,
) {
    companion object {
        fun from(settings: AppearanceSettings): AppDimensions = AppDimensions(
            cardCornerRadius = settings.cardCornerRadiusDp.dp,
            posterWidth = settings.posterSize.widthDp.dp,
            posterAspectRatio = settings.posterAspectRatio.ratio,
            heroHeight = when (settings.layoutDensity) {
                LayoutDensity.COMPACT -> 232.dp
                LayoutDensity.COMFORTABLE -> 268.dp
                LayoutDensity.SPACIOUS -> 300.dp
            },
        )
    }
}

object AppMotion {
    fun isReducedMotion(): Boolean = !ValueAnimator.areAnimatorsEnabled()

    fun duration(baseMillis: Int, settings: AppearanceSettings): Int {
        if (isReducedMotion() || settings.reducedMotionOverride) return 0
        return when (settings.animationIntensity) {
            AnimationIntensity.REDUCED -> (baseMillis * 0.45f).toInt()
            AnimationIntensity.BALANCED -> (baseMillis * 0.8f).toInt()
            AnimationIntensity.FLUID -> baseMillis
        }
    }

    fun <T> standardTween(durationMillis: Int = AniMotion.emphasized): TweenSpec<T> =
        tween(
            durationMillis = if (isReducedMotion()) 0 else durationMillis,
            easing = AniMotion.standardEasing,
        )
}

@Composable
fun rememberReducedMotion(): Boolean {
    val settings = LocalAppearanceSettings.current
    return remember(settings.reducedMotionOverride, settings.animationIntensity) {
        AppMotion.isReducedMotion() || settings.reducedMotionOverride || settings.animationIntensity == AnimationIntensity.REDUCED
    }
}

fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    targetScale: Float = 0.97f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val reduced = rememberReducedMotion()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) targetScale else 1f,
        animationSpec = AppMotion.standardTween(AniMotion.fast),
        label = "pressScale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

object AppShapes {
    /** Clamps the user's card radius preference into the supported 16..24dp band. */
    fun cardRadiusDp(radiusDp: Int): Int = radiusDp.coerceIn(16, 24)

    /**
     * Maps the global shape scale onto Material's [Shapes]:
     * extraSmall = compact 10dp, small = control 12dp, medium = card (preference 16..24dp,
     * default 20), large = panel 24dp, extraLarge = sheet 24dp. Use [AniShapes.featured] (20dp)
     * and [AniShapes.nav] (28dp) for featured cards and the dock.
     */
    fun from(radiusDp: Int): Shapes {
        val card = cardRadiusDp(radiusDp)
        return Shapes(
            extraSmall = RoundedCornerShape(AniRadius.compact),
            small = RoundedCornerShape(AniRadius.control),
            medium = RoundedCornerShape(card.dp),
            large = RoundedCornerShape(AniRadius.panel),
            extraLarge = RoundedCornerShape(AniRadius.sheet),
        )
    }
}

object AppTypography {
    fun from(settings: AppearanceSettings): Typography {
        val scale = settings.fontScale.coerceIn(0.85f, 1.25f)
        val baseWeight = when (settings.fontWeightPreset) {
            FontWeightPreset.LIGHT -> FontWeight.Light
            FontWeightPreset.REGULAR -> FontWeight.Normal
            FontWeightPreset.MEDIUM -> FontWeight.Medium
            FontWeightPreset.BOLD -> FontWeight.Bold
        }
        val titleWeight = when (settings.fontWeightPreset) {
            FontWeightPreset.LIGHT -> FontWeight.Medium
            FontWeightPreset.REGULAR -> FontWeight.SemiBold
            FontWeightPreset.MEDIUM -> FontWeight.Bold
            FontWeightPreset.BOLD -> FontWeight.Bold
        }
        val lineScale = when (settings.layoutDensity) {
            LayoutDensity.COMPACT -> 0.94f
            LayoutDensity.COMFORTABLE -> 1.0f
            LayoutDensity.SPACIOUS -> 1.08f
        }

        val labelWeight = when (settings.fontWeightPreset) {
            FontWeightPreset.LIGHT -> FontWeight.Normal
            FontWeightPreset.REGULAR -> FontWeight.Medium
            FontWeightPreset.MEDIUM -> FontWeight.SemiBold
            FontWeightPreset.BOLD -> FontWeight.Bold
        }

        fun sized(base: TextStyle): TextStyle = base.copy(
            fontSize = (base.fontSize.value * scale).sp,
            lineHeight = (base.lineHeight.value * scale * lineScale).sp,
        )

        val base = AniBasicTypography
        return Typography(
            displayLarge = sized(base.displayLarge),
            displayMedium = sized(base.displayMedium),
            displaySmall = sized(base.displaySmall),
            headlineLarge = sized(base.headlineLarge),
            headlineMedium = sized(base.headlineMedium),
            headlineSmall = sized(base.headlineSmall),
            titleLarge = sized(base.titleLarge).copy(fontWeight = titleWeight),
            titleMedium = sized(base.titleMedium).copy(fontWeight = titleWeight),
            titleSmall = sized(base.titleSmall).copy(fontWeight = titleWeight),
            bodyLarge = sized(base.bodyLarge).copy(fontWeight = baseWeight),
            bodyMedium = sized(base.bodyMedium).copy(fontWeight = baseWeight),
            bodySmall = sized(base.bodySmall).copy(fontWeight = baseWeight),
            labelLarge = sized(base.labelLarge).copy(fontWeight = labelWeight),
            labelMedium = sized(base.labelMedium).copy(fontWeight = labelWeight),
            labelSmall = sized(base.labelSmall).copy(fontWeight = labelWeight),
        )
    }
}

object AppColors {
    val AmoledBackground = Color(0xFF000000)
    val AmoledSurface = Color(0xFF08090C)
    val AmoledSurfaceVariant = Color(0xFF111319)
    val AmoledSurfaceElevated = Color(0xFF161922)
}
