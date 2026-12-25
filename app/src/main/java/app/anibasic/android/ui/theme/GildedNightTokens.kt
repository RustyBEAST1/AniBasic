package app.anibasic.android.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.anibasic.android.domain.model.GlassIntensity

/**
 * AniBasic — Gilded Night design tokens (Phase 1).
 *
 * This file is the single source of truth for the visual language: the restrained champagne-gold
 * palette, the 4dp spacing scale, borders, depth, motion, icon sizes, layout insets and the
 * selective Liquid Glass material specification. Screens should consume these tokens (and the
 * Material/Local* values derived from them) instead of introducing unrelated literals.
 *
 * Tokens in this file are intentionally plain values so they can be unit-tested without Android.
 * See `docs/GILDED_NIGHT_DESIGN_SYSTEM.md` for usage guidance.
 */
object GildedNightPalette {
    /** Main dark canvas: deep charcoal with a cool midnight bias. */
    val Background = Color(0xFF0B0E12)

    /** Elevated screen regions (top bars, section backdrops, alternate rows). */
    val BackgroundElevated = Color(0xFF111720)

    /** Standard content surfaces: solid, readable, content-first. */
    val Surface = Color(0xFF151E28)

    /** Raised cards, menus and transient surfaces. */
    val SurfaceRaised = Color(0xFF1B2632)

    /** Translucent glass tint base (alpha 0.71). Prefer AniGlass variants over raw use. */
    val GlassTint = Color(0xB51A2632)

    /** Muted champagne-gold accent: the single primary/selected accent colour. */
    val Gold = Color(0xFFF2CE7A)

    /** Small highlights and secondary selected states. */
    val GoldSoft = Color(0xFFF0D99F)

    /** Subtle tonal borders and pressed/deep gold details; never a large fill. */
    val GoldDeep = Color(0xFF9D793A)

    /** Porcelain-white primary text. */
    val TextPrimary = Color(0xFFF4F2EC)

    /** Muted grey secondary text. */
    val TextSecondary = Color(0xFFAAB3BE)

    /**
     * Low-priority metadata; do not use for essential labels. Nudged from the roadmap starting
     * value (#778391) to keep WCAG AA (>= 4.5:1) on raised surfaces as well as the background.
     */
    val TextMuted = Color(0xFF808D9B)

    /** Cool-grey separators and hairline outlines. */
    val Divider = Color(0xFF34404C)

    /** Subtle cool-grey border for content cards and controls. */
    val Border = Color(0x339AA8B8)

    /** Stronger cool-grey border for focused or raised elements. */
    val BorderStrong = Color(0x4D9AA8B8)

    /** Top-edge specular highlight used by glass and raised content. */
    val EdgeHighlight = Color(0x40FFFFFF)

    val Success = Color(0xFF72C6A1)
    val Warning = Color(0xFFE5B66D)
    val Error = Color(0xFFE18484)

    /** Scrim ink over artwork or dimmed content. */
    val Scrim = Color(0xFF0B0E12)

    /** Ink paired with a filled gold button/pill. */
    val OnGold = Color(0xFF0D0D0F)

    /**
     * Inactive destination icon/label on the dark floating dock. Lighter than [TextSecondary] so
     * it clears WCAG AA (4.5:1) even on the brightest (top) edge of the DOCK glass over a white
     * artwork backdrop. The dark dock keeps porcelain [TextPrimary] for the selected destination
     * on its gold-tinted indicator tile; light theme worlds use their own ink/muted colours.
     */
    val DockInactive = Color(0xFFE6E9EC)
}

/**
 * 4dp-based spacing scale. [AppSpacing] maps these onto density-aware semantic gaps; screens
 * should normally use [LocalAppSpacing] values, not raw dp.
 */
object AniSpacingScale {
    val space1: Dp = 4.dp
    val space2: Dp = 8.dp
    val space3: Dp = 12.dp
    val space4: Dp = 16.dp
    val space5: Dp = 20.dp
    val space6: Dp = 24.dp
    val space8: Dp = 32.dp
    val none: Dp = 0.dp
}

/** Stroke widths and semantic border colours. */
@Immutable
data class AniBorderTokens(
    val hairline: Dp = 1.dp,
    val focus: Dp = 1.5.dp,
    val divider: Dp = 1.dp,
    val subtle: Color = GildedNightPalette.Border,
    val strong: Color = GildedNightPalette.BorderStrong,
    val highlight: Color = GildedNightPalette.EdgeHighlight,
    val dividerColor: Color = GildedNightPalette.Divider,
    val focusColor: Color = GildedNightPalette.Gold,
)

val AniBorders = AniBorderTokens()

/** Depth ladder used for cards, floating controls, sheets and the dock. */
@Immutable
data class AniElevationTokens(
    val level0: Dp = 0.dp,
    val level1: Dp = 2.dp,
    val level2: Dp = 4.dp,
    val level3: Dp = 8.dp,
    val level4: Dp = 12.dp,
    val level5: Dp = 20.dp,
    val ambientAlpha: Float = 0.30f,
    val spotAlpha: Float = 0.38f,
)

val AniElevation = AniElevationTokens()

/** Shared animation durations (ms) and easing curves. Runtime scaling stays in [AppMotion]. */
@Immutable
data class AniMotionTokens(
    val instant: Int = 0,
    val fast: Int = 140,
    val standard: Int = 240,
    val emphasized: Int = 320,
    val slow: Int = 420,
    val backdropFade: Int = 520,
    val standardEasing: Easing = FastOutSlowInEasing,
    val emphasizedEasing: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f),
    val decelerateEasing: Easing = LinearOutSlowInEasing,
)

val AniMotion = AniMotionTokens()

/** Shared icon size ladder. Icons should also meet the 48dp minimum touch target when clickable. */
object AniIconSize {
    val xs: Dp = 14.dp
    val sm: Dp = 18.dp
    val md: Dp = 20.dp
    val lg: Dp = 24.dp
    val xl: Dp = 28.dp
    val xxl: Dp = 32.dp
}

/**
 * Screen layout constants. The shared shell ([app.anibasic.android.ui.components.AniAppScaffold])
 * and the per-screen scaffold ([app.anibasic.android.ui.components.AniScreenScaffold]) consume
 * these through [LocalAniInsets]; new code should not invent its own dock or clearance values.
 */
object AniLayout {
    /** Horizontal content inset for standard phones. */
    val screenHorizontal: Dp = AniSpacingScale.space5

    /** Top gap between the system status bar and the first content block. */
    val screenTop: Dp = AniSpacingScale.space3

    /** Standard top-bar height (excluding system bars). */
    val topBarHeight: Dp = 56.dp

    /** Minimum touch target. */
    val touchTargetMin: Dp = 48.dp

    /** Floating dock body height (including its inner padding). */
    val dockHeight: Dp = 68.dp

    /** Inner padding of the dock glass around the destination tiles. */
    val dockInnerPadding: Dp = AniSpacingScale.space2

    /** Minimum height of one destination tile inside the dock (52dp, above the 48dp target). */
    val dockTileMinHeight: Dp = dockHeight - dockInnerPadding * 2

    /** Side and bottom margins of the floating dock (and the compact style). */
    val dockSideMargin: Dp = AniSpacingScale.space4
    val dockBottomMargin: Dp = AniSpacingScale.space3

    /** Margins for the "Docked bar" style: wider and closer to the system navigation bar. */
    val dockDockedSideMargin: Dp = AniSpacingScale.space2
    val dockDockedBottomMargin: Dp = AniSpacingScale.space2

    /** Gap between the top of the dock and the last scrollable item when scrolled to the end. */
    val dockContentGap: Dp = AniSpacingScale.space4

    /** Preferred maximum dock width on tablets / landscape (the dock stays centred). */
    val dockMaxWidth: Dp = 560.dp

    /**
     * Legacy fixed dock reservation (126dp), kept only for [AppDimensions.bottomBarClearance]
     * compatibility. Live screens read the measured [AniInsets.contentBottom] instead.
     */
    val dockClearance: Dp = 126.dp

    /** End-of-scroll breathing room when no dock is on screen (secondary routes). */
    val scrollEndGap: Dp = AniSpacingScale.space6

    /** Preferred maximum content width on tablets / landscape. */
    val contentMaxWidth: Dp = 720.dp

    /**
     * Scroll clearance below the final item of a scrollable screen.
     *
     * - Dock visible: measured dock height + its bottom margin + the system navigation-bar inset
     *   + [dockContentGap], so the dock never covers the last item or CTA.
     * - Dock hidden: system navigation-bar inset + [scrollEndGap].
     *
     * Pure so it can be unit-tested without Android.
     */
    fun bottomClearance(
        dockVisible: Boolean,
        navigationBarBottom: Dp = 0.dp,
        dockHeight: Dp = this.dockHeight,
        dockBottomMargin: Dp = this.dockBottomMargin,
        dockContentGap: Dp = this.dockContentGap,
        scrollEndGap: Dp = this.scrollEndGap,
    ): Dp = if (dockVisible) {
        dockHeight + dockBottomMargin + navigationBarBottom + dockContentGap
    } else {
        navigationBarBottom + scrollEndGap
    }
}

/**
 * Consistent screen insets and content spacing provided by [AniBasicTheme] through
 * [LocalAniInsets] and refined by the app shell ([AniAppScaffold]) with the live dock height,
 * dock visibility and system navigation-bar inset. Screens read [contentBottom] for their
 * scrollable bottom clearance instead of hard-coding 126dp conventions.
 */
@Immutable
data class AniInsets(
    val screenHorizontal: Dp,
    val contentTop: Dp,
    val contentBottom: Dp,
    val sectionGap: Dp,
    val cardGap: Dp,
    val itemGap: Dp,
    val dockVisible: Boolean = true,
    val dockHeight: Dp = AniLayout.dockHeight,
    val navigationBarBottom: Dp = 0.dp,
) {
    companion object {
        fun from(
            spacing: AppSpacing,
            dockVisible: Boolean = true,
            navigationBarBottom: Dp = 0.dp,
            dockHeight: Dp = AniLayout.dockHeight,
            dockBottomMargin: Dp = AniLayout.dockBottomMargin,
        ): AniInsets = AniInsets(
            screenHorizontal = spacing.screenHorizontal,
            contentTop = AniLayout.screenTop,
            contentBottom = AniLayout.bottomClearance(
                dockVisible = dockVisible,
                navigationBarBottom = navigationBarBottom,
                dockHeight = dockHeight,
                dockBottomMargin = dockBottomMargin,
            ),
            sectionGap = spacing.sectionGap,
            cardGap = spacing.cardGap,
            itemGap = spacing.itemGap,
            dockVisible = dockVisible,
            dockHeight = dockHeight,
            navigationBarBottom = navigationBarBottom,
        )
    }
}

val LocalAniInsets = staticCompositionLocalOf {
    AniInsets.from(AppSpacing())
}

/**
 * The only places glass is allowed. Content (synopsis, lists, statistics, empty states) uses
 * solid/tinted content surfaces instead of these variants.
 */
enum class AniGlassVariant {
    /** Floating bottom navigation dock. */
    DOCK,

    /** Floating back/overflow/filter/search controls. */
    FLOATING_CONTROL,

    /** Modal bottom sheets and transient menus. */
    SHEET,

    /** Small popover/overflow menus and compact overlays. */
    POPOVER,

    /** Small selected indicator or pill inside chrome. */
    INDICATOR,
}

/**
 * Resolved material parameters for a glass surface. `usesLayeredEffects = false` is the
 * reduced-effects fallback: a near-opaque tonal fill with a hairline border and no sheen/rim
 * gradients or shadow.
 */
@Immutable
data class AniGlassSpec(
    val variant: AniGlassVariant,
    val fillAlpha: Float,
    val tintAlpha: Float,
    val sheenAlpha: Float,
    val rimAlpha: Float,
    val shadowElevation: Dp,
    val borderWidth: Dp,
    val cornerRadius: Dp,
    val usesLayeredEffects: Boolean,
)

object AniGlass {
    /** Fraction of [AniGlassSpec.sheenAlpha] used for the top sheen on dark surfaces. */
    const val DARK_SHEEN_FACTOR: Float = 0.14f

    /** Fraction of [AniGlassSpec.sheenAlpha] used for the top sheen on light surfaces. */
    const val LIGHT_SHEEN_FACTOR: Float = 0.40f

    /**
     * Whether the glass material should fall back to the flat near-opaque surface.
     *
     * Two independent triggers, both about the glass material itself — NOT reduced motion:
     * - `useGlass == false`: glass is disabled for the active style (Minimal / non-Liquid Glass).
     * - `glassIntensity == GlassIntensity.SIMPLIFIED`: the user asked for simplified glass.
     *
     * Reduced motion is handled separately: it zeroes the tint animation duration through
     * [AppMotion.duration] and keeps the static layered material (sheen, rim, shadow).
     */
    fun useReducedEffects(useGlass: Boolean, glassIntensity: GlassIntensity): Boolean =
        !useGlass || glassIntensity == GlassIntensity.SIMPLIFIED

    /**
     * Deterministic glass material spec. Advanced blur/backdrop sampling is deliberately not
     * part of the base spec: the app uses layered translucent tint, restrained gradient, edge
     * highlight and shadow, which works on API 26+ without per-frame full-screen blur.
     *
     * Dark fill alphas are tuned so porcelain [GildedNightPalette.TextPrimary] keeps WCAG AA
     * (>= 4.5:1) at the brightest point of the rendered glass (the top edge, where tint and sheen
     * overlap) over the canvas, mid-tone artwork and white backdrops alike. Secondary/muted text
     * is not placed on glass — it belongs on solid content surfaces.
     */
    fun specFor(
        variant: AniGlassVariant,
        isDark: Boolean,
        reducedEffects: Boolean,
    ): AniGlassSpec {
        val base = when (variant) {
            AniGlassVariant.DOCK -> AniGlassSpec(
                variant = variant,
                fillAlpha = if (isDark) 0.90f else 0.90f,
                tintAlpha = 0.22f,
                sheenAlpha = 0.50f,
                rimAlpha = if (isDark) 0.42f else 0.70f,
                shadowElevation = AniElevation.level4,
                borderWidth = AniBorders.hairline,
                cornerRadius = AniRadius.dock,
                usesLayeredEffects = true,
            )

            AniGlassVariant.FLOATING_CONTROL -> AniGlassSpec(
                variant = variant,
                fillAlpha = if (isDark) 0.88f else 0.88f,
                tintAlpha = 0.20f,
                sheenAlpha = 0.42f,
                rimAlpha = if (isDark) 0.38f else 0.66f,
                shadowElevation = AniElevation.level3,
                borderWidth = AniBorders.hairline,
                cornerRadius = AniRadius.featured,
                usesLayeredEffects = true,
            )

            AniGlassVariant.SHEET -> AniGlassSpec(
                variant = variant,
                fillAlpha = if (isDark) 0.92f else 0.94f,
                tintAlpha = 0.16f,
                sheenAlpha = 0.32f,
                rimAlpha = if (isDark) 0.32f else 0.60f,
                shadowElevation = AniElevation.level4,
                borderWidth = AniBorders.hairline,
                cornerRadius = AniRadius.sheet,
                usesLayeredEffects = true,
            )

            AniGlassVariant.POPOVER -> AniGlassSpec(
                variant = variant,
                fillAlpha = if (isDark) 0.90f else 0.92f,
                tintAlpha = 0.14f,
                sheenAlpha = 0.28f,
                rimAlpha = if (isDark) 0.30f else 0.56f,
                shadowElevation = AniElevation.level3,
                borderWidth = AniBorders.hairline,
                cornerRadius = AniRadius.card,
                usesLayeredEffects = true,
            )

            AniGlassVariant.INDICATOR -> AniGlassSpec(
                variant = variant,
                fillAlpha = if (isDark) 0.86f else 0.86f,
                tintAlpha = 0.26f,
                sheenAlpha = 0.22f,
                rimAlpha = if (isDark) 0.30f else 0.50f,
                shadowElevation = AniElevation.level0,
                borderWidth = AniBorders.hairline,
                cornerRadius = AniRadius.control,
                usesLayeredEffects = true,
            )
        }
        return if (reducedEffects) {
            base.copy(
                fillAlpha = if (isDark) 0.96f else 0.98f,
                sheenAlpha = 0f,
                rimAlpha = 0f,
                shadowElevation = AniElevation.level0,
                usesLayeredEffects = false,
            )
        } else {
            base
        }
    }

    /**
     * Attenuates a caller-supplied [tint] (for example an artwork atmosphere colour) so it never
     * renders brighter than the active [worldAccent]. Brighter ambient tints would lighten the
     * glass top and push porcelain text below AA contrast; tints at or below the accent
     * luminance (and therefore all darkening tints) are used at full strength.
     */
    fun tintAlphaScale(tint: Color, worldAccent: Color): Float {
        val requested = tint.luminance()
        val cap = worldAccent.luminance()
        return if (requested <= cap || requested <= 0f) 1f else (cap / requested).coerceIn(0f, 1f)
    }

    /**
     * Approximates the rendered glass fill colour at a vertical [fraction] of the surface
     * (0 = top edge, 1 = bottom edge) over [backdrop], using the same layer order as
     * `AniGlassSurface`: tonal fill, vertical tint wash and top sheen (one-way gradients that
     * fade to transparent at the bottom). The flat fallback ignores tint and sheen.
     *
     * [tintAlpha] defaults to the spec value; pass
     * `spec.tintAlpha * AniGlass.tintAlphaScale(ambientTint, worldAccent)` to model an
     * attenuated ambient tint.
     *
     * Used by unit tests to check text contrast on translucent glass without a device.
     */
    fun renderedFill(
        spec: AniGlassSpec,
        baseFill: Color,
        backdrop: Color,
        tint: Color,
        isDark: Boolean,
        fraction: Float = 0f,
        tintAlpha: Float = spec.tintAlpha,
    ): Color {
        val filled = lerp(backdrop, baseFill, spec.fillAlpha)
        if (!spec.usesLayeredEffects) return filled
        val remaining = 1f - fraction.coerceIn(0f, 1f)
        val tinted = lerp(filled, tint, tintAlpha * remaining)
        val sheenFactor = if (isDark) DARK_SHEEN_FACTOR else LIGHT_SHEEN_FACTOR
        return lerp(tinted, Color.White, spec.sheenAlpha * sheenFactor * remaining)
    }
}

/**
 * Semantic typography roles. Every getter reads [MaterialTheme.typography], which already carries
 * the runtime font-scale, weight and line-height scaling from [AppTypography.from].
 *
 * Role targets (base values): screen title 28-32sp, section title 18-21sp, card title 15-17sp,
 * body 14-16sp, metadata 11-13sp, labels 11-12sp.
 */
object AniType {
    /** Screen titles: 29sp semibold base. */
    val screenTitle: TextStyle
        @Composable get() = MaterialTheme.typography.headlineLarge

    /** Section titles: 20sp semibold base. */
    val sectionTitle: TextStyle
        @Composable get() = MaterialTheme.typography.headlineSmall

    /** Card and list-row titles: 17sp semibold base. */
    val cardTitle: TextStyle
        @Composable get() = MaterialTheme.typography.titleLarge

    /** Emphasised card titles / compact titles: 15sp medium base. */
    val cardTitleSmall: TextStyle
        @Composable get() = MaterialTheme.typography.titleMedium

    /** Primary body copy: 15sp base. */
    val body: TextStyle
        @Composable get() = MaterialTheme.typography.bodyLarge

    /** Secondary body copy: 14sp base. */
    val bodySmall: TextStyle
        @Composable get() = MaterialTheme.typography.bodyMedium

    /** Metadata and supporting text: 12sp medium base. */
    val metadata: TextStyle
        @Composable get() = MaterialTheme.typography.labelMedium

    /** Tiny labels (never essential information): 11sp base. */
    val tinyLabel: TextStyle
        @Composable get() = MaterialTheme.typography.labelSmall

    /** Large statistics: 24sp semibold base. */
    val statistic: TextStyle
        @Composable get() = MaterialTheme.typography.headlineMedium

    /** Button labels: 14sp medium base. */
    val button: TextStyle
        @Composable get() = MaterialTheme.typography.labelLarge
}
