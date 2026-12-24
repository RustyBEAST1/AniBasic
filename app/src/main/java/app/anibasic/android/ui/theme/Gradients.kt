package app.anibasic.android.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * One gradient family for the whole app, derived from the single accent colour ("Silver Chrome"):
 * graphite-blue ink, silver porcelain highlights, ice-blue refraction and a restrained platinum
 * accent.
 *
 * Nothing else should introduce unrelated gradient hues; every gradient in the UI is picked from
 * this token set so buttons, selected navigation, focus rings, artwork scrims and featured blocks
 * stay in the same family across dark, AMOLED and light themes.
 */
@Immutable
data class AniGradients(
    val isDark: Boolean,
    /** Primary buttons, active toggles and filled controls (top-to-bottom). */
    val primary: List<Color>,
    /** Selected indicator in the floating bottom navigation. */
    val selectedNav: List<Color>,
    /** Focus ring / selected-border stroke for inputs and selected cards. */
    val focus: List<Color>,
    /** Top sheen over floating cards and panels. */
    val panelSheen: List<Color>,
    /** Bottom-up overlay drawn on top of hero artwork so text stays readable. */
    val heroScrim: List<Color>,
    /** Tonal overlay drawn on top of the blurred backdrop. */
    val backdropScrim: List<Color>,
    /** Soft accent wash for featured blocks and selected collection elements. */
    val featured: List<Color>,
    /**
     * Liquid Glass body: a diagonal light-to-shadow wash laid over the translucent glass fill so
     * the surface reads as lit from the top-left rather than as a flat rectangle.
     */
    val glassFill: List<Color> = emptyList(),
    /**
     * Liquid Glass rim: specular highlight at the top-left, fading through the sides into a faint
     * accent catch-light at the bottom-right. Drawn as a hairline border on glass surfaces.
     */
    val glassRim: List<Color> = emptyList(),
    /**
     * Liquid Glass call-to-action: the signature silver-chrome gradient used by primary
     * buttons, selected destinations and progress fills while the glass style is active.
     */
    val glassCta: List<Color> = emptyList(),
    /**
     * Liquid Glass dock body: a slightly brighter translucent wash reserved for the floating
     * bottom navigation and other chrome that sits above the content.
     */
    val glassDockFill: List<Color> = emptyList(),
    /** Ink paired with [glassCta]; filled from the active color world. */
    val glassCtaInk: Color = if (isDark) Color(0xFF0D1320) else Color.White,
) {
    /**
     * Ink colour paired with [glassCta]. Dark worlds use their deep ink on the bright CTA pill;
     * light worlds keep white text on the deeper gradient.
     */
    val glassCtaContent: Color
        get() = glassCtaInk
}

object AniGradientTokens {
    private const val MIN_READABLE_SCRIM = 0.55f

    fun from(
        primary: Color,
        background: Color,
        isDark: Boolean,
        cinematic: Boolean,
        glassOpacity: Float,
        tintStrength: Float,
        world: AniColorWorld? = null,
    ): AniGradients {
        val opacity = glassOpacity.coerceIn(0.4f, 1f)
        val tint = tintStrength.coerceIn(0f, 0.6f)
        val topHighlight = if (isDark) 0.10f else 0.05f
        val bottomShade = if (isDark) 0.24f else 0.18f
        val primaryTop = lerp(primary, Color.White, topHighlight)
        val primaryBottom = lerp(primary, Color.Black, bottomShade)
        val sheenBoost = if (cinematic) 1f else 0.7f
        val scrimBase = (MIN_READABLE_SCRIM + (0.72f - opacity).coerceAtLeast(0f) * 0.3f)
            .coerceIn(MIN_READABLE_SCRIM, 0.74f)
        return AniGradients(
            isDark = isDark,
            primary = listOf(primaryTop, primary, primaryBottom),
            selectedNav = listOf(
                lerp(primary, Color.White, topHighlight * 0.8f),
                lerp(primary, Color.Black, bottomShade * 0.85f),
            ),
            focus = listOf(primary, lerp(primary, Color.White, if (isDark) 0.32f else 0.18f)),
            panelSheen = if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.085f * sheenBoost),
                    Color.White.copy(alpha = 0.02f * sheenBoost),
                    Color.Transparent,
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.58f * sheenBoost),
                    Color.White.copy(alpha = 0.20f * sheenBoost),
                    Color.Transparent,
                )
            },
            heroScrim = if (isDark) {
                listOf(
                    Color.Transparent,
                    background.copy(alpha = 0.22f),
                    background.copy(alpha = 0.78f),
                    background.copy(alpha = 0.98f),
                )
            } else {
                listOf(
                    Color.Transparent,
                    background.copy(alpha = 0.30f),
                    background.copy(alpha = 0.86f),
                    background.copy(alpha = 0.99f),
                )
            },
            backdropScrim = listOf(
                background.copy(alpha = (scrimBase - 0.06f).coerceIn(0.3f, 0.9f)),
                background.copy(alpha = scrimBase),
                background.copy(alpha = (scrimBase + if (isDark) 0.30f else 0.24f).coerceAtMost(0.98f)),
            ),
            featured = listOf(
                primary.copy(alpha = (0.20f + tint * 0.30f).coerceAtMost(0.40f)),
                primary.copy(alpha = 0.06f + tint * 0.06f),
                Color.Transparent,
            ),
            // Liquid Glass body: stops and tint come from the active color world (Silver Chrome by
            // default). The legacy formula is kept for callers that pass no world.
            glassFill = if (world != null) {
                if (isDark) {
                    listOf(
                        Color.White.copy(alpha = world.glassWhiteAlphas[0]),
                        Color.White.copy(alpha = world.glassWhiteAlphas[1]),
                        Color.White.copy(alpha = world.glassWhiteAlphas[2]),
                        lerp(world.glassTintTop, primary, tint * 0.4f).copy(alpha = world.glassTintTopAlpha),
                        world.glassTintBottom.copy(alpha = world.glassTintBottomAlpha),
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = world.glassWhiteAlphas[0]),
                        Color.White.copy(alpha = world.glassWhiteAlphas[1]),
                        Color.White.copy(alpha = world.glassWhiteAlphas[2]),
                        lerp(world.glassTintTop, world.glassTintBottom, 0.4f)
                            .copy(alpha = world.glassTintTopAlpha + tint * 0.06f),
                        world.glassTintBottom.copy(alpha = world.glassTintBottomAlpha),
                    )
                }
            } else if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.125f),
                    Color.White.copy(alpha = 0.052f),
                    Color.White.copy(alpha = 0.072f),
                    lerp(Color(0xFF222C40), primary, tint * 0.4f).copy(alpha = 0.34f),
                    Color(0xFF0C1018).copy(alpha = 0.22f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.66f),
                    Color.White.copy(alpha = 0.44f),
                    Color.White.copy(alpha = 0.56f),
                    lerp(Color(0xFFC8D6F0), SakuraPink, 0.4f).copy(alpha = 0.12f + tint * 0.06f),
                )
            },
            // Refraction rim: world-authored highlight stops, softened by the sheen boost.
            glassRim = if (world != null) {
                world.rim.map { it.copy(alpha = (it.alpha * sheenBoost).coerceAtMost(1f)) }
            } else if (isDark) {
                listOf(
                    Color(0xFFFAFCFF).copy(alpha = sheenBoost.coerceAtMost(1f)),
                    Color.White.copy(alpha = (0.82f * sheenBoost).coerceAtMost(1f)),
                    Color(0xFFC4D6F2).copy(alpha = 0.18f * sheenBoost),
                    Color.White.copy(alpha = 0.035f),
                    Color(0xFFB4CCF0).copy(alpha = 0.26f * sheenBoost),
                    Color(0xFFF0F6FF).copy(alpha = (0.96f * sheenBoost).coerceAtMost(1f)),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 1f),
                    Color.White.copy(alpha = (0.88f * sheenBoost).coerceAtMost(1f)),
                    Color(0xFFC6D6F0).copy(alpha = 0.26f * sheenBoost),
                    Color.White.copy(alpha = 0.18f),
                    Color(0xFFACC4E8).copy(alpha = 0.28f * sheenBoost),
                    Color.White.copy(alpha = sheenBoost.coerceAtMost(1f)),
                )
            },
            // World CTA gradient (brushed silver by default; cherry, saffron, cocoa, gilded or jade
            // when another world is selected).
            glassCta = when {
                world != null -> world.cta
                isDark -> listOf(Color(0xFFF7FAFF), Color(0xFFCBD8EC), Color(0xFFA3B4D0))
                else -> listOf(Color(0xFF66758E), Color(0xFF414E66), Color(0xFF8A9AB4))
            },
            glassDockFill = if (world != null) {
                if (isDark) {
                    listOf(
                        Color.White.copy(alpha = world.dockWhiteAlphas[0]),
                        Color.White.copy(alpha = world.dockWhiteAlphas[1]),
                        Color.White.copy(alpha = world.dockWhiteAlphas[2]),
                        lerp(world.dockTintTop, primary, tint * 0.35f).copy(alpha = world.dockTintTopAlpha),
                        world.dockTintBottom.copy(alpha = world.dockTintBottomAlpha),
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = world.dockWhiteAlphas[0]),
                        Color.White.copy(alpha = world.dockWhiteAlphas[1]),
                        Color.White.copy(alpha = world.dockWhiteAlphas[2]),
                        lerp(world.dockTintTop, world.dockTintBottom, 0.4f).copy(alpha = world.dockTintTopAlpha),
                        world.dockTintBottom.copy(alpha = world.dockTintBottomAlpha),
                    )
                }
            } else if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.115f),
                    Color.White.copy(alpha = 0.042f),
                    Color.White.copy(alpha = 0.088f),
                    lerp(Color(0xFF263048), primary, tint * 0.35f).copy(alpha = 0.40f),
                    Color(0xFF0C101A).copy(alpha = 0.28f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.84f),
                    Color.White.copy(alpha = 0.52f),
                    Color.White.copy(alpha = 0.70f),
                    lerp(Color(0xFFCCDAF2), SakuraPink, 0.4f).copy(alpha = 0.14f),
                )
            },
            glassCtaInk = world?.ctaInk ?: if (isDark) Color(0xFF0D1320) else Color.White,
        )
    }
}

val LocalAniGradients = staticCompositionLocalOf {
    AniGradientTokens.from(
        primary = AniEmber,
        background = DarkBackground,
        isDark = true,
        cinematic = true,
        glassOpacity = 0.72f,
        tintStrength = 0.28f,
    )
}
