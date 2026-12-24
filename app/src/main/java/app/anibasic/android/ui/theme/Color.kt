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
    MIDNIGHT("midnight", "Midnight Glass", Color(0xFF45C5E3), Color(0xFF127C96), Color(0xFF66D7EB), Color(0xFF2A9BB8)),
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

// AniBasic "Midnight Glass" dark palette — deep navy canvas with frosted blue-grey glass.
val DarkBackground = Color(0xFF101722)
val DarkSurface = Color(0xFF172332)
val DarkSurfaceVariant = Color(0xFF1C2B3B)
val DarkSurfaceElevated = Color(0xFF203246)
val DarkOnBackground = Color(0xFFF3F6FA)
val DarkOnSurface = Color(0xFFF3F6FA)
val DarkOnSurfaceVariant = Color(0xFFAAB7C7)
val DarkOutline = Color(0x4D9BB5CC)
val DarkOutlineSubtle = Color(0x339BB5CC)

// Midnight Glass semantic accents.
val MidnightCyan = Color(0xFF45C5E3)
val MidnightCyanSecondary = Color(0xFF66D7EB)
val MidnightCyanDeep = Color(0xFF127C96)
val MidnightMuted = Color(0xFF78899B)
val MidnightSuccess = Color(0xFF42C99A)
val MidnightWarning = Color(0xFFE9B45F)
val MidnightError = Color(0xFFF07178)
val MidnightInk = Color(0xFF08161D)

// Light palette — cool porcelain paper and slate ink.
val LightBackground = Color(0xFFF5F8FC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE8EEF7)
val LightSurfaceElevated = Color(0xFFF7FAFD)
val LightOnBackground = Color(0xFF151C2A)
val LightOnSurface = Color(0xFF1B2333)
val LightOnSurfaceVariant = Color(0xFF5F6B7E)
val LightOutline = Color(0x2E44536C)
val LightOutlineSubtle = Color(0x1A44536C)

// Signature hues — restrained cyan and turquoise are the accents over a deep navy canvas.
val AniViolet = MidnightCyan
val AniVioletDeep = MidnightCyanDeep
val SakuraPink = MidnightCyanSecondary
val SakuraRose = Color(0xFF3AAFCB)
val AuroraBlue = Color(0xFF5BCBE4)
val AuroraMagenta = Color(0xFF2A9BB8)
// Legacy aliases kept so existing call sites and previews compile unchanged.
val AniEmber = AniViolet
val AniInk = Color(0xFF0B111A)
val AniPorcelain = Color(0xFFF3F6FA)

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
val RatingGold = Color(0xFFF0A94B)
val StatusNeutral = Color(0xFF989EAB)

// Artwork overlay tokens: fixed light ink and shadow scrims that stay legible over any poster.
val OverlayOnArtStrong = Color(0xFFF7FAFF)
val OverlayOnArt = Color(0xFFEEF3FA)
val OverlayOnArtMuted = Color(0xFFDCE5F2)
val OverlayScrim = Color(0xFF080B12)

// Appearance preview swatches (fixed miniature canvas inside style cards).
val PreviewCanvasDark = Color(0xFF101722)
val PreviewCanvasLight = Color(0xFFF5F8FC)
val PreviewInkDark = Color(0xFFF3F6FA)
val PreviewInkLight = Color(0xFF151C2A)
val SwatchCheckInk = Color(0xFF08161D)
