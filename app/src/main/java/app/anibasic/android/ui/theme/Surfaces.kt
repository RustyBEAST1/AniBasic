package app.anibasic.android.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.anibasic.android.domain.model.AppearanceSettings
import app.anibasic.android.domain.model.AppearanceStyle
import app.anibasic.android.domain.model.BackgroundStyle
import app.anibasic.android.domain.model.GlassIntensity

/**
 * Tonal surface tokens for AniBasic's Smoked Liquid Glass (Warm Gold) system.
 *
 * Every card, panel and bar is a translucent floating layer above the blurred backdrop: a soft
 * tonal fill, a hairline highlight border, a top sheen from [LocalAniGradients] and a gentle
 * shadow. The Minimal style trades translucency for near-opaque flat surfaces, and Liquid Glass
 * adds extra translucency driven by the user's glass opacity preference.
 */
@Immutable
data class AniSurfaces(
    val isDark: Boolean,
    val card: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val floatingBar: Color,
    val floatingBorder: Color,
    /** True only for Liquid Glass; adds the stronger glass highlight. */
    val useGlass: Boolean,
    val showBorder: Boolean,
    val depthShadow: Boolean,
    val glowAlpha: Float,
    /** Strength of the top sheen on floating surfaces (0 = off, Minimal). */
    val sheenAlpha: Float = 1f,
    /** Strength of the blurred artwork backdrop (0 = off, solid/Minimal). */
    val backdropAlpha: Float = 1f,
    /** Whether Liquid Glass draws its specular rim (the user's "Edge highlight" preference). */
    val glassBorderHighlight: Boolean = true,
    /** True for the AMOLED theme: the canvas stays pure black and the color field is skipped. */
    val isAmoled: Boolean = false,
    /**
     * Solid content-first surface for cards, list rows, synopsis, statistics and other readable
     * content. Content surfaces are not glass: use [aniContentSurface] for these, and reserve
     * [LocalAniSurfaces.current] card/floating glass fills for [aniSurface] chrome and the
     * selective [app.anibasic.android.ui.components.AniGlassSurface] variants.
     */
    val contentSurface: Color = GildedNightPalette.Surface,

    /** Raised solid content surface for menus, selected rows and emphasised content cards. */
    val contentSurfaceRaised: Color = GildedNightPalette.SurfaceRaised,
)

val LocalAniSurfaces = staticCompositionLocalOf {
    AniSurfaces(
        isDark = true,
        card = Color(0xCC172433),
        cardElevated = Color(0xD91B2A3B),
        cardBorder = Color(0x40526171),
        floatingBar = Color(0xE60C141E),
        floatingBorder = Color(0x66526171),
        useGlass = false,
        showBorder = true,
        depthShadow = true,
        glowAlpha = 0.14f,
        sheenAlpha = 1f,
        backdropAlpha = 1f,
        glassBorderHighlight = true,
        isAmoled = false,
    )
}

@Composable
fun rememberAniSurfaces(
    isDark: Boolean,
    isAmoled: Boolean,
    world: AniColorWorld,
    appearance: AppearanceSettings,
): AniSurfaces {
    val style = appearance.style
    val glass = style == AppearanceStyle.LIQUID_GLASS && appearance.glassIntensity != GlassIntensity.SIMPLIFIED
    val minimal = style == AppearanceStyle.MINIMAL
    val opacity = appearance.glassOpacity.coerceIn(0.4f, 1f)
    val tint = appearance.backgroundTintStrength.coerceIn(0f, 0.6f)
    val glow = when (style) {
        AppearanceStyle.MINIMAL -> 0f
        AppearanceStyle.LIQUID_GLASS -> 0.06f + tint * 0.15f
        AppearanceStyle.CINEMATIC -> 0.10f + tint * 0.30f
    }
    val sheen = when (style) {
        AppearanceStyle.MINIMAL -> 0f
        AppearanceStyle.LIQUID_GLASS -> 0.65f
        AppearanceStyle.CINEMATIC -> 1f
    }
    val backdrop = when {
        minimal || appearance.backgroundStyle == BackgroundStyle.SOLID -> 0f
        appearance.backgroundStyle == BackgroundStyle.SUBTLE_TINT -> 0.55f
        else -> 1f
    }
    // Glass intensity sets how much of the blurred backdrop shows through; the opacity slider
    // then scales the fill inside a readable band so text stays legible at every setting.
    // Simplified and Minimal act as reduced-effects fallbacks: opaque tonal fills, no glass wash.
    val glassBase = when (appearance.glassIntensity) {
        GlassIntensity.SIMPLIFIED -> 0.94f
        GlassIntensity.SUBTLE -> 0.72f
        GlassIntensity.BALANCED -> 0.58f
        GlassIntensity.RICH -> 0.46f
    }
    // Liquid Glass stays visibly translucent: the blurred backdrop and colour field show through
    // smoked panes. The slider still scales the fill, but inside a genuinely see-through band.
    val glassAlpha = (glassBase - 0.25f + 0.25f * opacity).coerceIn(0.34f, 0.94f)
    val cardAlpha = when (style) {
        AppearanceStyle.MINIMAL -> 0.95f
        AppearanceStyle.LIQUID_GLASS -> if (glass) glassAlpha else 0.92f
        AppearanceStyle.CINEMATIC -> 0.74f
    }
    val floatingAlpha = when (style) {
        AppearanceStyle.MINIMAL -> 0.97f
        AppearanceStyle.LIQUID_GLASS -> (glassAlpha + 0.12f).coerceAtMost(0.82f)
        AppearanceStyle.CINEMATIC -> 0.78f
    }
    val depth = !minimal && appearance.glassDepthShadow
    val rim = appearance.glassBorderHighlight
    return if (isDark) {
        // AMOLED keeps neutral near-black panels over the true black canvas; other dark themes
        // take their card, elevated and bar tones from the active color world.
        val cardBase = if (isAmoled) Color(0xFF0C1016) else world.surface
        val elevatedBase = if (isAmoled) Color(0xFF141A24) else world.surfaceElevated
        val barBase = if (isAmoled) Color(0xFF080B11) else lerp(world.background, world.surface, 0.35f)
        AniSurfaces(
            isDark = true,
            card = cardBase.copy(alpha = cardAlpha),
            cardElevated = elevatedBase.copy(alpha = (cardAlpha + 0.04f).coerceAtMost(0.95f)),
            cardBorder = if (isAmoled) Color(0x33E6EDFA) else world.border.copy(alpha = 0.22f),
            floatingBar = barBase.copy(alpha = floatingAlpha),
            floatingBorder = if (isAmoled) Color(0x4DE6EDFA) else world.border.copy(alpha = 0.32f),
            useGlass = glass,
            showBorder = true,
            depthShadow = depth,
            glowAlpha = glow,
            sheenAlpha = sheen,
            backdropAlpha = backdrop,
            glassBorderHighlight = rim,
            isAmoled = isAmoled,
            contentSurface = if (isAmoled) Color(0xFF07080A) else world.surface,
            contentSurfaceRaised = if (isAmoled) Color(0xFF121419) else world.surfaceElevated,
        )
    } else {
        AniSurfaces(
            isDark = false,
            card = Color(0xFFFFFFFF).copy(alpha = cardAlpha),
            cardElevated = world.surfaceElevated.copy(alpha = (cardAlpha + 0.05f).coerceAtMost(0.97f)),
            cardBorder = world.accent.copy(alpha = 0.20f),
            floatingBar = world.surfaceElevated.copy(alpha = floatingAlpha),
            floatingBorder = world.accent.copy(alpha = 0.28f),
            useGlass = glass,
            showBorder = true,
            depthShadow = depth,
            glowAlpha = glow * 0.7f,
            sheenAlpha = sheen * 0.8f,
            backdropAlpha = backdrop,
            glassBorderHighlight = rim,
            isAmoled = false,
            contentSurface = world.surface,
            contentSurfaceRaised = world.surfaceElevated,
        )
    }
}

/**
 * Floating surface: soft shadow, translucent tonal fill, restrained top sheen and a hairline
 * border. `elevated` raises the tonal fill slightly; `floating` uses the bar tint reserved for
 * bars, sheets and other chrome that floats above content.
 */
@Composable
fun Modifier.aniSurface(
    shape: Shape = MaterialTheme.shapes.medium,
    elevated: Boolean = false,
    floating: Boolean = false,
    border: Boolean = true,
    shadow: Boolean = true,
): Modifier {
    val tokens = LocalAniSurfaces.current
    val gradients = LocalAniGradients.current
    val world = LocalAniWorld.current
    val shadowElevation: Dp = when {
        !shadow -> 0.dp
        floating -> 12.dp
        !tokens.depthShadow -> 0.dp
        tokens.useGlass && elevated -> 6.dp
        tokens.useGlass -> 4.dp
        elevated -> 4.dp
        else -> 2.dp
    }
    var modifier = this
    if (shadowElevation > 0.dp) {
        modifier = modifier.shadow(
            elevation = shadowElevation,
            shape = shape,
            clip = false,
            ambientColor = if (tokens.isDark) {
                Color.Black.copy(alpha = 0.34f)
            } else {
                world.shadow.copy(alpha = 0.12f)
            },
            spotColor = if (tokens.isDark) {
                world.shadow.copy(alpha = 0.38f)
            } else {
                world.shadow.copy(alpha = 0.18f)
            },
        )
    }
    modifier = modifier.clip(shape)
    modifier = if (floating) {
        modifier.background(tokens.floatingBar, shape)
    } else {
        modifier.background(if (elevated) tokens.cardElevated else tokens.card, shape)
    }
    // Liquid Glass body: a diagonal light wash over the translucent fill, so the pane catches
    // light from the top-left and deepens toward the bottom-right instead of reading flat.
    // Floating chrome gets the slightly brighter dock wash.
    if (tokens.useGlass) {
        val glassBody = if (floating && gradients.glassDockFill.isNotEmpty()) {
            gradients.glassDockFill
        } else {
            gradients.glassFill
        }
        if (glassBody.isNotEmpty()) {
            modifier = modifier.background(Brush.linearGradient(glassBody), shape)
        }
    }
    if (tokens.sheenAlpha > 0.01f) {
        val sheen = if (tokens.sheenAlpha >= 0.999f) {
            gradients.panelSheen
        } else {
            gradients.panelSheen.map { it.copy(alpha = it.alpha * tokens.sheenAlpha) }
        }
        modifier = modifier.background(Brush.verticalGradient(sheen), shape)
    }
    // Smoked Liquid Glass refraction: a restrained top-left light wash, a faint gold glint catching
    // the top-right corner and a soft warm bounce rising from the bottom-right. Drawn after the
    // body fills so the glass reads as lit rather than tinted.
    if (tokens.useGlass) {
        val sheenStrength = tokens.sheenAlpha.coerceIn(0f, 1f)
        if (sheenStrength > 0.01f) {
            val topSheen = Color.White.copy(alpha = (if (tokens.isDark) 0.14f else 0.42f) * sheenStrength)
            val coolGlint = world.glint.copy(alpha = (if (tokens.isDark) 0.07f else 0.06f) * sheenStrength)
            val pinkBounce = world.bounce.copy(alpha = (if (tokens.isDark) 0.075f else 0.08f) * sheenStrength)
            modifier = modifier.drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(topSheen, Color.Transparent),
                        center = Offset(size.width * 0.16f, -size.height * 0.11f),
                        radius = size.width * 0.90f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(coolGlint, Color.Transparent),
                        center = Offset(size.width * 0.94f, -size.height * 0.08f),
                        radius = size.width * 0.62f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(pinkBounce, Color.Transparent),
                        center = Offset(size.width * 0.86f, size.height * 1.10f),
                        radius = size.width * 0.96f,
                    ),
                )
            }
        }
    }
    if (border) {
        modifier = if (tokens.useGlass && tokens.glassBorderHighlight && gradients.glassRim.isNotEmpty()) {
            // Fine warm-gold rim: subtle catch-light top-left fading to a faint edge bottom-right.
            modifier.border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = gradients.glassRim,
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                ),
                shape = shape,
            )
        } else {
            modifier.border(
                width = 1.dp,
                color = if (floating) tokens.floatingBorder else tokens.cardBorder,
                shape = shape,
            )
        }
    }
    return modifier
}

/**
 * Content surface: a solid/tinted, content-first panel with a fine cool-grey hairline border and
 * no glass wash, sheen or rim gradient. Use this (not glass) for synopsis text, staff and cast
 * lists, library rows, search results, statistics and empty-state content.
 *
 * `raised` steps the fill from [AniSurfaces.contentSurface] to
 * [AniSurfaces.contentSurfaceRaised] and strengthens the border.
 */
@Composable
fun Modifier.aniContentSurface(
    shape: Shape = MaterialTheme.shapes.medium,
    raised: Boolean = false,
    border: Boolean = true,
): Modifier {
    val tokens = LocalAniSurfaces.current
    val fill = if (raised) tokens.contentSurfaceRaised else tokens.contentSurface
    var modifier = this.clip(shape).background(fill, shape)
    if (border) {
        modifier = modifier.border(
            width = AniBorders.hairline,
            color = if (raised) AniBorders.strong else AniBorders.subtle,
            shape = shape,
        )
    }
    return modifier
}
