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
    VIOLET("violet", "Violet", Color(0xFFB794FF), Color(0xFF5E36B5), Color(0xFFDCCBFF), Color(0xFF4E3A7E));

    companion object {
        fun fromKey(key: String?): AccentPreset =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: AMBER
    }
}

// AniBasic dark palette — deep ink with warm porcelain text.
val DarkBackground = Color(0xFF08090C)
val DarkSurface = Color(0xFF101217)
val DarkSurfaceVariant = Color(0xFF171A21)
val DarkSurfaceElevated = Color(0xFF1D212A)
val DarkOnBackground = Color(0xFFF3EEE4)
val DarkOnSurface = Color(0xFFEAE5DC)
val DarkOnSurfaceVariant = Color(0xFF989EAB)
val DarkOutline = Color(0x2BFFFFFF)
val DarkOutlineSubtle = Color(0x14FFFFFF)

// Light palette — warm paper and ink.
val LightBackground = Color(0xFFF2EEE6)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE8E3D9)
val LightSurfaceElevated = Color(0xFFFFFCF7)
val LightOnBackground = Color(0xFF14151A)
val LightOnSurface = Color(0xFF1C1D23)
val LightOnSurfaceVariant = Color(0xFF5E6370)
val LightOutline = Color(0x2614151A)
val LightOutlineSubtle = Color(0x1214151A)

// Signature hues
val AniEmber = Color(0xFFF0A94B)
val AniInk = Color(0xFF0B0C10)
val AniPorcelain = Color(0xFFF3EEE4)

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

/** Neutral hue for cancelled sync runs and other inert outcomes where no tracking status applies. */
val StatusCancelled = Color(0xFF989EAB)

/** Near-black ink used for glyphs and selection dots placed on bright accent swatches. */
val AniSwatchInk = Color(0xFF14110B)
