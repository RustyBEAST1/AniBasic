package app.anibasic.android.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * One gradient family for the whole app, derived from the single accent colour ("Ink & Ember"):
 * charcoal and near-black ink, warm porcelain highlights and a restrained ember accent.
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
)

object AniGradientTokens {
    private const val MIN_READABLE_SCRIM = 0.55f

    fun from(
        primary: Color,
        background: Color,
        isDark: Boolean,
        cinematic: Boolean,
        glassOpacity: Float,
        tintStrength: Float,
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
