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
    CRIMSON("crimson", "Crimson", Color(0xFFFF6B7E), Color(0xFFC11F3F), Color(0xFFFFC2C8), Color(0xFF8C2A3E)),
    AZURE("azure", "Azure", Color(0xFF6DB6FF), Color(0xFF0B5CB0), Color(0xFFC2DFFF), Color(0xFF285784)),
    VERDANT("verdant", "Emerald", Color(0xFF5CD6A4), Color(0xFF0A7450), Color(0xFFB6EFD8), Color(0xFF256450)),
    AMBER("amber", "Ember", Color(0xFFF0A94B), Color(0xFFA65B0A), Color(0xFFFFD9A3), Color(0xFF7A4A12)),
    VIOLET("violet", "Violet", Color(0xFFB794FF), Color(0xFF6D3FE0), Color(0xFFE9DDFF), Color(0xFF4E3A7E));

    companion object {
        fun fromKey(key: String?): AccentPreset =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: VIOLET
    }
}

// AniBasic "Sakura Glass" dark palette — moonlit indigo ink with porcelain-lilac text.
val DarkBackground = Color(0xFF080514)
val DarkSurface = Color(0xFF110B25)
val DarkSurfaceVariant = Color(0xFF1A1235)
val DarkSurfaceElevated = Color(0xFF241944)
val DarkOnBackground = Color(0xFFF8F4FF)
val DarkOnSurface = Color(0xFFEFE9FF)
val DarkOnSurfaceVariant = Color(0xFFB9AEDD)
val DarkOutline = Color(0x33FFFFFF)
val DarkOutlineSubtle = Color(0x1AFFFFFF)

// Light palette — lilac paper and aubergine ink.
val LightBackground = Color(0xFFF5F1FF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEBE3FB)
val LightSurfaceElevated = Color(0xFFFDFBFF)
val LightOnBackground = Color(0xFF1B1230)
val LightOnSurface = Color(0xFF241A3A)
val LightOnSurfaceVariant = Color(0xFF655A80)
val LightOutline = Color(0x2E2D1E56)
val LightOutlineSubtle = Color(0x162D1E56)

// Signature hues — violet is the primary accent; sakura pink is used only for atmosphere.
val AniViolet = Color(0xFFB794FF)
val AniVioletDeep = Color(0xFF7A4DE0)
val SakuraPink = Color(0xFFF3A6D2)
val SakuraRose = Color(0xFFE879B8)
val AuroraBlue = Color(0xFF6C7BFF)
val AuroraMagenta = Color(0xFFB44BE0)
// Legacy aliases kept so existing call sites and previews compile unchanged.
val AniEmber = AniViolet
val AniInk = Color(0xFF0B0718)
val AniPorcelain = Color(0xFFF8F4FF)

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
val OverlayOnArtStrong = Color(0xFFF7F2E8)
val OverlayOnArt = Color(0xFFF3EEE4)
val OverlayOnArtMuted = Color(0xFFE9E4DA)
val OverlayScrim = Color(0xFF0B0C10)

// Appearance preview swatches (fixed miniature canvas inside style cards).
val PreviewCanvasDark = Color(0xFF120A28)
val PreviewCanvasLight = Color(0xFFF1EAFF)
val PreviewInkDark = Color(0xFFF8F4FF)
val PreviewInkLight = Color(0xFF1B1230)
val SwatchCheckInk = Color(0xFF140B2A)
