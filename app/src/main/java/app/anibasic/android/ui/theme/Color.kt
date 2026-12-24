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
    SILVER("silver", "Silver", Color(0xFFD2DDEE), Color(0xFF44536C), Color(0xFFEAF2FF), Color(0xFF5E6F8A)),
    CRIMSON("crimson", "Crimson", Color(0xFFFF6B7E), Color(0xFFC11F3F), Color(0xFFFFC2C8), Color(0xFF8C2A3E)),
    AZURE("azure", "Azure", Color(0xFF6DB6FF), Color(0xFF0B5CB0), Color(0xFFC2DFFF), Color(0xFF285784)),
    VERDANT("verdant", "Emerald", Color(0xFF5CD6A4), Color(0xFF0A7450), Color(0xFFB6EFD8), Color(0xFF256450)),
    AMBER("amber", "Ember", Color(0xFFF0A94B), Color(0xFFA65B0A), Color(0xFFFFD9A3), Color(0xFF7A4A12)),
    VIOLET("violet", "Violet", Color(0xFFB794FF), Color(0xFF6D3FE0), Color(0xFFE9DDFF), Color(0xFF4E3A7E));

    companion object {
        fun fromKey(key: String?): AccentPreset =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: SILVER
    }
}

// AniBasic "Silver Chrome" dark palette — deep graphite-blue ink with silver-white text.
val DarkBackground = Color(0xFF0E1118)
val DarkSurface = Color(0xFF191F2C)
val DarkSurfaceVariant = Color(0xFF262F41)
val DarkSurfaceElevated = Color(0xFF2A3448)
val DarkOnBackground = Color(0xFFF7FAFF)
val DarkOnSurface = Color(0xFFF7FAFF)
val DarkOnSurfaceVariant = Color(0xFFB8C2D2)
val DarkOutline = Color(0x3DECF2FF)
val DarkOutlineSubtle = Color(0x1FECF2FF)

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

// Signature hues — cool silver platinum is the accent; ice blue is used only for atmosphere.
val AniViolet = Color(0xFFD2DDEE)
val AniVioletDeep = Color(0xFF8A99B2)
val SakuraPink = Color(0xFFC4D6F2)
val SakuraRose = Color(0xFFB8CCEA)
val AuroraBlue = Color(0xFF8FB8F0)
val AuroraMagenta = Color(0xFF7C96C4)
// Legacy aliases kept so existing call sites and previews compile unchanged.
val AniEmber = AniViolet
val AniInk = Color(0xFF06080C)
val AniPorcelain = Color(0xFFF7FAFF)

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
val PreviewCanvasDark = Color(0xFF0E1118)
val PreviewCanvasLight = Color(0xFFF5F8FC)
val PreviewInkDark = Color(0xFFF7FAFF)
val PreviewInkLight = Color(0xFF151C2A)
val SwatchCheckInk = Color(0xFF0D1320)
