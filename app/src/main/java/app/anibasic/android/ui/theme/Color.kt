package app.anibasic.android.ui.theme

import androidx.compose.ui.graphics.Color

enum class AccentPreset(
    val key: String,
    val label: String,
    val primaryDark: Color,
    val primaryLight: Color,
    val secondaryDark: Color,
    val secondaryLight: Color,
) {
    MIDNIGHT("midnight", "Smoked Gold", Color(0xFFF2CE7A), Color(0xFF8E6B2D), Color(0xFFE8C77E), Color(0xFFB8944A)),
    SILVER("silver", "Silver", Color(0xFFD2DDEE), Color(0xFF44536C), Color(0xFFEAF2FF), Color(0xFF5E6F8A)),
    RED("red", "Red", Color(0xFFFF9AA2), Color(0xFFC8283E), Color(0xFFFFC9B4), Color(0xFFE86A4E)),
    YELLOW("yellow", "Yellow", Color(0xFFFFD964), Color(0xFFB87E05), Color(0xFFFFF0A8), Color(0xFFD99A18)),
    BROWN("brown", "Brown", Color(0xFFE8B48A), Color(0xFF95562E), Color(0xFFFFD9B8), Color(0xFFB87A4E)),
    GOLD("gold", "Gold", Color(0xFFF2CE7A), Color(0xFF9A7018), Color(0xFFFFE9B0), Color(0xFFB98C2E)),
    VERDANT("verdant", "Emerald", Color(0xFF8CE8B8), Color(0xFF1A7A52), Color(0xFFC9F7D8), Color(0xFF2E9468));

    companion object {
        fun fromKey(key: String?): AccentPreset =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: MIDNIGHT
    }
}

// AniBasic "Smoked Gold" dark palette — smoked navy canvas with layered frosted glass.
val DarkBackground = Color(0xFF080D14)
val DarkSurface = Color(0xFF101925)
val DarkSurfaceVariant = Color(0xFF142030)
val DarkSurfaceElevated = Color(0xFF172433)
val DarkOnBackground = Color(0xFFFFFFFF)
val DarkOnSurface = Color(0xFFFFFFFF)
val DarkOnSurfaceVariant = Color(0xFFAAB5C2)
val DarkOutline = Color(0x66526171)
val DarkOutlineSubtle = Color(0x33526171)

// Smoked Gold semantic accents. The legacy *Cyan names are kept so existing call sites compile;
// their values now carry the warm-gold accent family.
val MidnightCyan = Color(0xFFF2CE7A)
val MidnightCyanSecondary = Color(0xFFE8C77E)
val MidnightCyanDeep = Color(0xFF8E6B2D)
val MidnightMuted = Color(0xFF7A8796)
val MidnightSuccess = Color(0xFF57C99A)
val MidnightWarning = Color(0xFFE8C77E)
val MidnightError = Color(0xFFF07178)
val MidnightInk = Color(0xFF0D0D0F)

// Light palette — warm ivory paper and slate ink.
val LightBackground = Color(0xFFF8F5EE)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEAE6DC)
val LightSurfaceElevated = Color(0xFFFBF8F1)
val LightOnBackground = Color(0xFF15181D)
val LightOnSurface = Color(0xFF1B1F25)
val LightOnSurfaceVariant = Color(0xFF5E6670)
val LightOutline = Color(0x66526171)
val LightOutlineSubtle = Color(0x33526171)

// Signature hues — soft gold and deep gold over a smoked navy canvas.
val AniViolet = MidnightCyan
val AniVioletDeep = MidnightCyanDeep
val SakuraPink = MidnightCyanSecondary
val SakuraRose = Color(0xFFB8944A)
val AuroraBlue = Color(0xFFD9B45E)
val AuroraMagenta = Color(0xFF8E6B2D)
// Legacy aliases kept so existing call sites and previews compile unchanged.
val AniEmber = AniViolet
val AniInk = Color(0xFF080D14)
val AniPorcelain = Color(0xFFFFFFFF)

// Semantic status tokens (dark theme): Watching green, Planned blue, Completed purple,
// On Hold amber, Dropped red. *Light variants are darker so text stays readable on paper surfaces.
val StatusWatching = Color(0xFF3DDC97)
val StatusPlanning = Color(0xFF5AA9FF)
val StatusCompleted = Color(0xFFB388FF)
val StatusOnHold = Color(0xFFF5B04C)
val StatusDropped = Color(0xFFF26D6D)
val StatusWatchingLight = Color(0xFF0B7A52)
val StatusPlanningLight = Color(0xFF1A5FC4)
val StatusCompletedLight = Color(0xFF6437BD)
val StatusOnHoldLight = Color(0xFF955600)
val StatusDroppedLight = Color(0xFFC22B2B)
val RatingGold = Color(0xFFF2CE7A)
val StatusNeutral = Color(0xFF989EAB)

// Artwork overlay tokens: fixed light ink and shadow scrims that stay legible over any poster.
val OverlayOnArtStrong = Color(0xFFFFFFFF)
val OverlayOnArt = Color(0xFFFFFFFF)
val OverlayOnArtMuted = Color(0xFFE8ECF1)
val OverlayScrim = Color(0xFF080D14)

// Appearance preview swatches (fixed miniature canvas inside style cards).
val PreviewCanvasDark = Color(0xFF080D14)
val PreviewCanvasLight = Color(0xFFF8F5EE)
val PreviewInkDark = Color(0xFFFFFFFF)
val PreviewInkLight = Color(0xFF15181D)
val SwatchCheckInk = Color(0xFF0D0D0F)
