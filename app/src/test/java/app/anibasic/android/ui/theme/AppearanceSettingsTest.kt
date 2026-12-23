package app.anibasic.android.ui.theme

import app.anibasic.android.domain.model.AccentPalette
import app.anibasic.android.domain.model.AnimationIntensity
import app.anibasic.android.domain.model.AppearanceSettings
import app.anibasic.android.domain.model.AppearanceStyle
import app.anibasic.android.domain.model.BackgroundStyle
import app.anibasic.android.domain.model.ExtendedThemeMode
import app.anibasic.android.domain.model.GlassIntensity
import app.anibasic.android.domain.model.GridColumns
import app.anibasic.android.domain.model.LayoutDensity
import app.anibasic.android.domain.model.NavBarStyle
import app.anibasic.android.domain.model.PosterSize
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceSettingsTest {

    @Test
    fun `AppearanceSettings round-trips through JSON serialization`() {
        val custom = AppearanceSettings(
            themeMode = ExtendedThemeMode.AMOLED,
            accentPalette = AccentPalette.CUSTOM,
            customAccentArgb = 0xFF10B981,
            glassIntensity = GlassIntensity.SIMPLIFIED,
            cardCornerRadiusDp = 26,
            fontScale = 1.15f,
            layoutDensity = LayoutDensity.COMPACT,
            posterSize = PosterSize.LARGE,
            gridColumns = GridColumns.THREE,
            navBarStyle = NavBarStyle.DOCKED_BAR,
            showNavLabels = false,
        )

        val encoded = Json.encodeToString(custom)
        val decoded = Json.decodeFromString<AppearanceSettings>(encoded)
        assertEquals(custom, decoded)
    }

    @Test
    fun `AppSpacing and AppTypography scale cleanly with density and fontScale`() {
        val compactSpacing = AppSpacing.forDensity(LayoutDensity.COMPACT)
        val spaciousSpacing = AppSpacing.forDensity(LayoutDensity.SPACIOUS)
        assertTrue(compactSpacing.sectionGap < spaciousSpacing.sectionGap)

        val scaledType = AppTypography.from(AppearanceSettings(fontScale = 1.2f))
        val defaultType = AppTypography.from(AppearanceSettings(fontScale = 1.0f))
        assertTrue(scaledType.bodyMedium.fontSize.value > defaultType.bodyMedium.fontSize.value)
    }

    @Test
    fun `style presets configure cohesive glass, background, and radius tokens`() {
        val base = AppearanceSettings()
        val minimal = base.withStylePreset(AppearanceStyle.MINIMAL)
        val liquid = base.withStylePreset(AppearanceStyle.LIQUID_GLASS)
        val cinematic = base.withStylePreset(AppearanceStyle.CINEMATIC)

        assertEquals(GlassIntensity.SIMPLIFIED, minimal.glassIntensity)
        assertEquals(BackgroundStyle.SOLID, minimal.backgroundStyle)
        assertEquals(GlassIntensity.BALANCED, liquid.glassIntensity)
        assertEquals(GlassIntensity.RICH, cinematic.glassIntensity)
        assertEquals(BackgroundStyle.ATMOSPHERE_GLOW, cinematic.backgroundStyle)
        assertTrue(minimal.cardCornerRadiusDp < cinematic.cardCornerRadiusDp)
    }
}
