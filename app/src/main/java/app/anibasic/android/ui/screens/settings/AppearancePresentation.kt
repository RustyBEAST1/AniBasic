package app.anibasic.android.ui.screens.settings

import app.anibasic.android.domain.model.AccentPalette
import app.anibasic.android.domain.model.AppearanceSettings
import app.anibasic.android.domain.model.HomeSectionConfig
import app.anibasic.android.domain.model.HomeSectionType
import app.anibasic.android.ui.components.accentSwatchContentDescription
import kotlin.math.roundToInt

/** Destructive Appearance reset targets. Rewiring an existing reset must go through confirmation. */
enum class AppearanceResetTarget {
    THEME_AND_COLORS,
    SURFACE_STYLE,
    LAYOUT_AND_TYPE,
    EVERYTHING,
}

/** One accent swatch option: label, stored ARGB/dark hex value and spoken description. */
data class AppearanceAccentOption(
    val label: String,
    val argb: Long,
    val description: String,
)

internal data class CustomAccentPreset(
    val label: String,
    val argb: Long,
)

/** Custom shades shown only while the Custom palette is selected (preserved from the legacy screen). */
internal val CustomAccentPresets: List<CustomAccentPreset> = listOf(
    CustomAccentPreset("Gold", 0xFFF2CE7A),
    CustomAccentPreset("Steel", 0xFF8A99B2),
    CustomAccentPreset("Ice", 0xFF8FB8F0),
    CustomAccentPreset("Sky", 0xFF6DB6FF),
    CustomAccentPreset("Jade", 0xFF5CD6A4),
    CustomAccentPreset("Amber", 0xFFF0A94B),
    CustomAccentPreset("Coral", 0xFFFF6B7E),
    CustomAccentPreset("Lagoon", 0xFF4FD1C5),
)

internal fun appearanceAccentOption(palette: AccentPalette): AppearanceAccentOption =
    AppearanceAccentOption(
        label = palette.label,
        argb = palette.darkHex,
        description = accentSwatchContentDescription(palette.label),
    )

internal fun customAccentOption(preset: CustomAccentPreset): AppearanceAccentOption =
    AppearanceAccentOption(
        label = preset.label,
        argb = preset.argb,
        description = accentSwatchContentDescription(preset.label),
    )

internal fun canMoveHomeSectionUp(index: Int): Boolean = index > 0

/** Pure ordering transform used by AppearanceViewModel; a missing or first section is a no-op. */
internal fun moveHomeSectionUp(
    sections: List<HomeSectionConfig>,
    type: HomeSectionType,
): List<HomeSectionConfig> {
    val index = sections.indexOfFirst { it.type == type }
    if (!canMoveHomeSectionUp(index)) return sections
    val list = sections.toMutableList()
    val item = list.removeAt(index)
    list.add(index - 1, item)
    return list
}

internal fun appearancePercentText(value: Float): String = "${(value * 100).roundToInt()}%"

internal fun appearanceCornerRadiusText(dp: Int): String = "$dp dp"

internal fun resetThemeAndColorsSettings(current: AppearanceSettings): AppearanceSettings {
    val defaults = AppearanceSettings()
    return current.copy(
        themeMode = defaults.themeMode,
        accentPalette = defaults.accentPalette,
        customAccentArgb = defaults.customAccentArgb,
        backgroundStyle = defaults.backgroundStyle,
        dynamicDetailAtmosphere = defaults.dynamicDetailAtmosphere,
        backgroundTintStrength = defaults.backgroundTintStrength,
    )
}

internal fun resetSurfaceStyleSettings(current: AppearanceSettings): AppearanceSettings {
    val defaults = AppearanceSettings()
    return current.copy(
        glassIntensity = defaults.glassIntensity,
        glassOpacity = defaults.glassOpacity,
        glassBorderHighlight = defaults.glassBorderHighlight,
        glassDepthShadow = defaults.glassDepthShadow,
        cardCornerRadiusDp = defaults.cardCornerRadiusDp,
    )
}

internal fun resetLayoutAndTypeSettings(current: AppearanceSettings): AppearanceSettings {
    val defaults = AppearanceSettings()
    return current.copy(
        fontScale = defaults.fontScale,
        fontWeightPreset = defaults.fontWeightPreset,
        layoutDensity = defaults.layoutDensity,
        posterSize = defaults.posterSize,
        gridColumns = defaults.gridColumns,
        posterAspectRatio = defaults.posterAspectRatio,
        posterDisplay = defaults.posterDisplay,
        navBarStyle = defaults.navBarStyle,
        showNavLabels = defaults.showNavLabels,
        homeSections = defaults.homeSections,
    )
}

internal fun appearanceResetSettings(
    target: AppearanceResetTarget,
    current: AppearanceSettings,
): AppearanceSettings = when (target) {
    AppearanceResetTarget.THEME_AND_COLORS -> resetThemeAndColorsSettings(current)
    AppearanceResetTarget.SURFACE_STYLE -> resetSurfaceStyleSettings(current)
    AppearanceResetTarget.LAYOUT_AND_TYPE -> resetLayoutAndTypeSettings(current)
    AppearanceResetTarget.EVERYTHING -> AppearanceSettings()
}

internal fun appearanceResetTitle(target: AppearanceResetTarget): String = when (target) {
    AppearanceResetTarget.THEME_AND_COLORS -> "Reset theme & colours?"
    AppearanceResetTarget.SURFACE_STYLE -> "Reset surface style?"
    AppearanceResetTarget.LAYOUT_AND_TYPE -> "Reset layout & type?"
    AppearanceResetTarget.EVERYTHING -> "Reset everything?"
}

internal fun appearanceResetMessage(target: AppearanceResetTarget): String = when (target) {
    AppearanceResetTarget.THEME_AND_COLORS ->
        "Mode, accent, background style, detail atmosphere and ambient tint strength return to AniBasic's defaults. Your layout, motion and Discover section choices stay as they are."
    AppearanceResetTarget.SURFACE_STYLE ->
        "Surface chrome settings — intensity, floating chrome opacity, edge highlight, depth shadow and corner radius — return to defaults. Your chosen style preset, theme, colour and layout stay as they are."
    AppearanceResetTarget.LAYOUT_AND_TYPE ->
        "Text size, font weight, layout density, poster size, poster shape, poster display, grid columns, navigation bar and Discover section order and visibility return to defaults. Theme, colour and motion choices stay as they are."
    AppearanceResetTarget.EVERYTHING ->
        "Every theme, accent, surface, motion, layout, navigation and Discover section choice goes back to its default. You can still restore your previous look straight afterwards."
}

internal fun appearanceResetConfirmLabel(target: AppearanceResetTarget): String = when (target) {
    AppearanceResetTarget.THEME_AND_COLORS -> "Reset theme & colours"
    AppearanceResetTarget.SURFACE_STYLE -> "Reset surface style"
    AppearanceResetTarget.LAYOUT_AND_TYPE -> "Reset layout & type"
    AppearanceResetTarget.EVERYTHING -> "Reset everything"
}

internal fun appearanceResetSuccessMessage(target: AppearanceResetTarget): String = when (target) {
    AppearanceResetTarget.THEME_AND_COLORS -> "Theme & colours reset."
    AppearanceResetTarget.SURFACE_STYLE -> "Surface style reset."
    AppearanceResetTarget.LAYOUT_AND_TYPE -> "Layout & type reset."
    AppearanceResetTarget.EVERYTHING -> "Appearance reset to defaults."
}

internal fun appearanceResetFailureMessage(target: AppearanceResetTarget): String = when (target) {
    AppearanceResetTarget.THEME_AND_COLORS -> "Couldn't reset theme & colours. Try again."
    AppearanceResetTarget.SURFACE_STYLE -> "Couldn't reset surface style. Try again."
    AppearanceResetTarget.LAYOUT_AND_TYPE -> "Couldn't reset layout & type. Try again."
    AppearanceResetTarget.EVERYTHING -> "Couldn't reset appearance. Try again."
}

internal fun appearanceRestoreSuccessMessage(): String = "Previous look restored."

internal fun appearanceRestoreFailureMessage(): String = "Couldn't restore the previous look. Try again."
