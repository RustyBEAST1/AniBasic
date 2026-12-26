package app.anibasic.android.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
enum class ExtendedThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED"),
}

@Serializable
enum class AccentPalette(val label: String, val darkHex: Long, val lightHex: Long) {
    // Smoked Gold is the first-boot default: smoked navy canvas with a restrained warm gold accent.
    MIDNIGHT("Smoked Gold", 0xFFF2CE7A, 0xFF8E6B2D),
    // The six V8 color worlds kept for existing preferences.
    SILVER("Silver", 0xFFD2DDEE, 0xFF44536C),
    RED("Red", 0xFFFF9AA2, 0xFFC8283E),
    YELLOW("Yellow", 0xFFFFD964, 0xFFB87E05),
    BROWN("Brown", 0xFFE8B48A, 0xFF95562E),
    GOLD("Gold", 0xFFF2CE7A, 0xFF9A7018),
    EMERALD("Emerald", 0xFF8CE8B8, 0xFF1A7A52),
    // Legacy accents kept for stored preferences; each gets a generated world from its hex.
    CRIMSON("Crimson", 0xFFFF5A79, 0xFFC81E4A),
    VIOLET("Violet", 0xFFB794FF, 0xFF6D3FE0),
    AZURE("Azure", 0xFF63B3FF, 0xFF0B62B8),
    AMBER("Amber", 0xFFFFBE55, 0xFFB36B00),
    ROSE("Rose", 0xFFFF7EB6, 0xFFB8266A),
    MONOCHROME("Monochrome", 0xFFE5E7EB, 0xFF1F2937),
    CUSTOM("Custom", 0xFFFF5A79, 0xFFC81E4A),
}

@Serializable
enum class AppearanceStyle(val label: String, val subtitle: String) {
    LIQUID_GLASS("Liquid Glass", "Translucent depth, light & refraction"),
    CINEMATIC("Cinematic", "Rich ambient artwork glow"),
    MINIMAL("Minimal", "Clean surfaces, zero clutter"),
}

@Serializable
enum class AnimationIntensity(val label: String) {
    REDUCED("Reduced"),
    BALANCED("Balanced"),
    FLUID("Fluid"),
}

@Serializable
enum class BackgroundStyle(val label: String) {
    SOLID("Minimal Solid"),
    SUBTLE_TINT("Subtle Tint"),
    ATMOSPHERE_GLOW("Ambient Glow"),
}

@Serializable
enum class GlassIntensity(val label: String) {
    SIMPLIFIED("Simplified"),
    SUBTLE("Subtle"),
    BALANCED("Balanced"),
    RICH("Rich"),
}

@Serializable
enum class FontWeightPreset(val label: String) {
    LIGHT("Light"),
    REGULAR("Regular"),
    MEDIUM("Medium"),
    BOLD("Bold"),
}

@Serializable
enum class LayoutDensity(val label: String) {
    COMPACT("Compact"),
    COMFORTABLE("Comfortable"),
    SPACIOUS("Spacious"),
}

@Serializable
enum class PosterSize(val label: String, val widthDp: Int) {
    COMPACT("Compact", 116),
    MEDIUM("Medium", 140),
    LARGE("Large", 168),
}

/**
 * What a poster slot shows when no artwork can be loaded (or before it arrives):
 * clean typographic title tile ([TEXT], the default) or the illustrated brand fallback ([ARTWORK]).
 * This never replaces loaded posters.
 */
@Serializable
enum class PosterDisplay(val label: String) {
    TEXT("Text"),
    ARTWORK("Artwork"),
}

@Serializable
enum class GridColumns(val label: String, val count: Int) {
    AUTO("Auto", 0),
    TWO("2 Cols", 2),
    THREE("3 Cols", 3),
    FOUR("4 Cols", 4),
}

@Serializable
enum class PosterAspectRatio(val label: String, val ratio: Float) {
    PORTRAIT_2_3("2:3", 0.67f),
    CINEMA_3_4("3:4", 0.75f),
    CLASSIC_5_7("5:7", 0.71f),
}

@Serializable
enum class NavBarStyle(val label: String) {
    FLOATING_PILL("Floating Pill"),
    DOCKED_BAR("Docked Bar"),
    COMPACT_ICONS("Compact"),
}

@Serializable
enum class HomeSectionType(val label: String) {
    FEATURED("Featured Hero"),
    CONTINUE_WATCHING("Continue Watching"),
    TRENDING("Trending Now"),
    SEASONAL("This Season"),
    POPULAR("All-Time Popular"),
    RECENTLY_UPDATED("Recently Updated"),
}

@Serializable
@Immutable
data class HomeSectionConfig(
    val type: HomeSectionType,
    val visible: Boolean = true,
)

@Serializable
@Immutable
data class AppearanceSettings(
    val themeMode: ExtendedThemeMode = ExtendedThemeMode.DARK,
    val accentPalette: AccentPalette = AccentPalette.MIDNIGHT,
    val customAccentArgb: Long = 0xFFF2CE7A,
    val style: AppearanceStyle = AppearanceStyle.LIQUID_GLASS,
    val animationIntensity: AnimationIntensity = AnimationIntensity.FLUID,
    val reducedMotionOverride: Boolean = false,
    val backgroundStyle: BackgroundStyle = BackgroundStyle.ATMOSPHERE_GLOW,
    val dynamicDetailAtmosphere: Boolean = true,
    val backgroundTintStrength: Float = 0.28f,
    val glassIntensity: GlassIntensity = GlassIntensity.BALANCED,
    val glassOpacity: Float = 0.72f,
    val glassBorderHighlight: Boolean = true,
    val glassDepthShadow: Boolean = true,
    val cardCornerRadiusDp: Int = 20,
    val fontScale: Float = 1.0f,
    val fontWeightPreset: FontWeightPreset = FontWeightPreset.REGULAR,
    val layoutDensity: LayoutDensity = LayoutDensity.COMFORTABLE,
    val posterSize: PosterSize = PosterSize.MEDIUM,
    val gridColumns: GridColumns = GridColumns.AUTO,
    val posterAspectRatio: PosterAspectRatio = PosterAspectRatio.PORTRAIT_2_3,
    val posterDisplay: PosterDisplay = PosterDisplay.TEXT,
    val navBarStyle: NavBarStyle = NavBarStyle.FLOATING_PILL,
    val showNavLabels: Boolean = true,
    val homeSections: List<HomeSectionConfig> = DEFAULT_HOME_SECTIONS,
) {
    fun withStylePreset(preset: AppearanceStyle): AppearanceSettings = when (preset) {
        AppearanceStyle.MINIMAL -> copy(
            style = preset,
            glassIntensity = GlassIntensity.SIMPLIFIED,
            backgroundStyle = BackgroundStyle.SOLID,
            glassBorderHighlight = false,
            glassDepthShadow = false,
            cardCornerRadiusDp = 16,
            backgroundTintStrength = 0.08f,
        )

        AppearanceStyle.LIQUID_GLASS -> copy(
            style = preset,
            glassIntensity = GlassIntensity.BALANCED,
            backgroundStyle = BackgroundStyle.SUBTLE_TINT,
            glassBorderHighlight = true,
            glassDepthShadow = true,
            cardCornerRadiusDp = 22,
            backgroundTintStrength = 0.28f,
        )

        AppearanceStyle.CINEMATIC -> copy(
            style = preset,
            glassIntensity = GlassIntensity.RICH,
            backgroundStyle = BackgroundStyle.ATMOSPHERE_GLOW,
            glassBorderHighlight = true,
            glassDepthShadow = true,
            cardCornerRadiusDp = 24,
            backgroundTintStrength = 0.36f,
        )
    }

    companion object {
        val DEFAULT_HOME_SECTIONS = HomeSectionType.entries.map { HomeSectionConfig(it, visible = true) }
    }
}
