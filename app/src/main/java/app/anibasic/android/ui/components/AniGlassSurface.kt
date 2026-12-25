package app.anibasic.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import app.anibasic.android.ui.theme.AniBorders
import app.anibasic.android.ui.theme.AniElevation
import app.anibasic.android.ui.theme.AniGlass
import app.anibasic.android.ui.theme.AniGlassVariant
import app.anibasic.android.ui.theme.AniMotion
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.AppMotion
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.LocalAniWorld
import app.anibasic.android.ui.theme.LocalAppearanceSettings

/** Default shape for each glass variant (see [AniRadius] and [AniShapes]). */
fun AniGlassVariant.defaultShape(): Shape = when (this) {
    AniGlassVariant.DOCK -> AniShapes.nav
    AniGlassVariant.FLOATING_CONTROL -> AniShapes.featured
    AniGlassVariant.SHEET -> AniShapes.sheet
    AniGlassVariant.POPOVER -> AniShapes.card
    AniGlassVariant.INDICATOR -> AniShapes.pill
}

/**
 * Gilded Night selective Liquid Glass surface (Phase 1 material system).
 *
 * Layers, in order:
 * 1. Soft ambient/spot shadow derived from the token elevation ladder (never on INDICATOR or in
 *    reduced-effects mode).
 * 2. Translucent tonal fill derived from the active world and the spec fill alpha.
 * 3. Background-aware tint wash: [ambientTint] when supplied (for example the artwork atmosphere
 *    colour on Details) or the active world accent otherwise, animated over the standard motion
 *    duration. Under reduced motion [AppMotion.duration] returns 0ms, so the tint switches
 *    instantly while the static layers below stay untouched. The tint is capped by the variant's
 *    low alpha so the surface never turns into a gold or neon slab.
 * 4. Restrained top sheen.
 * 5. Fine edge highlight / rim gradient plus a 1dp hairline fallback border.
 *
 * This is intentionally NOT `Modifier.blur()` and does not capture or blur scrolling content in
 * real time: all layers are cheap draw-time fills/gradients that work on API 26+. When glass is
 * disabled for the active style or the user selects Simplified glass, the spec falls back to a
 * near-opaque tonal fill with a hairline cool-grey border and no sheen/rim/shadow.
 *
 * Put only porcelain primary text/icons on glass; secondary and muted copy belongs on
 * [app.anibasic.android.ui.theme.aniContentSurface].
 *
 * Use this only for [AniGlassVariant] surfaces (dock, floating controls, sheets, popovers and
 * small indicators). Content cards, lists, synopsis, statistics and empty states belong on
 * [app.anibasic.android.ui.theme.aniContentSurface].
 */
@Composable
fun AniGlassSurface(
    variant: AniGlassVariant,
    modifier: Modifier = Modifier,
    shape: Shape = variant.defaultShape(),
    ambientTint: Color? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    border: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val surfaces = LocalAniSurfaces.current
    val world = LocalAniWorld.current
    val settings = LocalAppearanceSettings.current
    // Reduced effects are about the glass material (glass disabled or Simplified intensity),
    // not reduced motion: reduced motion only zeroes the tint animation duration below.
    val reducedEffects = AniGlass.useReducedEffects(
        useGlass = surfaces.useGlass,
        glassIntensity = settings.glassIntensity,
    )
    val spec = remember(variant, surfaces.isDark, reducedEffects) {
        AniGlass.specFor(
            variant = variant,
            isDark = surfaces.isDark,
            reducedEffects = reducedEffects,
        )
    }
    val tintTarget = ambientTint ?: world.accent
    val tint by animateColorAsState(
        targetValue = tintTarget,
        animationSpec = tween(
            durationMillis = AppMotion.duration(AniMotion.standard, settings),
            easing = AniMotion.standardEasing,
        ),
        label = "aniGlassTint",
    )
    val baseFill = when {
        !spec.usesLayeredEffects -> if (surfaces.isDark) world.surfaceElevated else world.surface
        variant == AniGlassVariant.FLOATING_CONTROL ->
            if (surfaces.isDark) world.surfaceVariant else Color.White
        variant == AniGlassVariant.INDICATOR ->
            if (surfaces.isDark) world.surfaceElevated else Color.White
        else -> if (surfaces.isDark) world.surfaceElevated else Color.White
    }

    var surfaceModifier = modifier
    if (spec.usesLayeredEffects && spec.shadowElevation > 0.dp) {
        surfaceModifier = surfaceModifier.shadow(
            elevation = spec.shadowElevation,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = AniElevation.ambientAlpha),
            spotColor = (if (surfaces.isDark) Color.Black else world.shadow)
                .copy(alpha = AniElevation.spotAlpha),
        )
    }
    surfaceModifier = surfaceModifier
        .clip(shape)
        .background(baseFill.copy(alpha = spec.fillAlpha), shape)

    if (spec.usesLayeredEffects) {
        // A caller-supplied ambient tint brighter than the active accent is attenuated so the
        // top edge never lightens past the contrast band the spec was tuned for.
        val tintStrength = spec.tintAlpha * AniGlass.tintAlphaScale(tint, world.accent)
        if (tintStrength > 0f) {
            surfaceModifier = surfaceModifier.background(
                Brush.verticalGradient(
                    colors = listOf(tint.copy(alpha = tintStrength), tint.copy(alpha = 0f)),
                ),
                shape,
            )
        }
        if (spec.sheenAlpha > 0f) {
            val sheenTop = Color.White.copy(
                alpha = spec.sheenAlpha * if (surfaces.isDark) {
                    AniGlass.DARK_SHEEN_FACTOR
                } else {
                    AniGlass.LIGHT_SHEEN_FACTOR
                },
            )
            surfaceModifier = surfaceModifier.background(
                Brush.verticalGradient(listOf(sheenTop, Color.Transparent)),
                shape,
            )
        }
    }

    if (border) {
        surfaceModifier = if (spec.usesLayeredEffects && spec.rimAlpha > 0f) {
            val highlight = if (surfaces.isDark) world.glint else Color.White
            surfaceModifier.border(
                width = spec.borderWidth,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = spec.rimAlpha),
                        highlight.copy(alpha = spec.rimAlpha * 0.35f),
                        tint.copy(alpha = spec.rimAlpha * 0.20f),
                        Color.White.copy(alpha = spec.rimAlpha * 0.10f),
                    ),
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                ),
                shape = shape,
            )
        } else {
            surfaceModifier.border(AniBorders.hairline, AniBorders.subtle, shape)
        }
    }

    Box(
        modifier = surfaceModifier.padding(contentPadding),
        content = content,
    )
}
