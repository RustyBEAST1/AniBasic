package app.anibasic.android.ui.screens.settings

import app.anibasic.android.domain.model.AccentPalette
import app.anibasic.android.domain.model.AnimationIntensity
import app.anibasic.android.domain.model.AppearanceSettings
import app.anibasic.android.domain.model.AppearanceStyle
import app.anibasic.android.domain.model.BackgroundStyle
import app.anibasic.android.domain.model.ExtendedThemeMode
import app.anibasic.android.domain.model.FontWeightPreset
import app.anibasic.android.domain.model.GlassIntensity
import app.anibasic.android.domain.model.GridColumns
import app.anibasic.android.domain.model.HomeSectionConfig
import app.anibasic.android.domain.model.HomeSectionType
import app.anibasic.android.domain.model.LayoutDensity
import app.anibasic.android.domain.model.NavBarStyle
import app.anibasic.android.domain.model.PosterAspectRatio
import app.anibasic.android.domain.model.PosterDisplay
import app.anibasic.android.domain.model.PosterSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearancePresentationTest {

    private val nonDefaultSettings = AppearanceSettings(
        themeMode = ExtendedThemeMode.AMOLED,
        accentPalette = AccentPalette.CUSTOM,
        customAccentArgb = 0xFF5CD6A4,
        style = AppearanceStyle.CINEMATIC,
        animationIntensity = AnimationIntensity.FLUID,
        reducedMotionOverride = true,
        backgroundStyle = BackgroundStyle.SUBTLE_TINT,
        dynamicDetailAtmosphere = false,
        backgroundTintStrength = 0.55f,
        glassIntensity = GlassIntensity.RICH,
        glassOpacity = 0.95f,
        glassBorderHighlight = false,
        glassDepthShadow = false,
        cardCornerRadiusDp = 24,
        fontScale = 1.2f,
        fontWeightPreset = FontWeightPreset.BOLD,
        layoutDensity = LayoutDensity.COMPACT,
        posterSize = PosterSize.LARGE,
        gridColumns = GridColumns.FOUR,
        posterAspectRatio = PosterAspectRatio.CINEMA_3_4,
        posterDisplay = PosterDisplay.ARTWORK,
        navBarStyle = NavBarStyle.DOCKED_BAR,
        showNavLabels = false,
        homeSections = AppearanceSettings.DEFAULT_HOME_SECTIONS.reversed().map { it.copy(visible = !it.visible) },
    )

    @Test
    fun `every supported accent palette maps to a labelled option with its dark swatch`() {
        AccentPalette.entries.forEach { palette ->
            val option = appearanceAccentOption(palette)
            assertEquals(palette.label, option.label)
            assertEquals(palette.darkHex, option.argb)
            assertTrue(option.description.contains(palette.label))
        }
    }

    @Test
    fun `custom accent presets expose eight distinct labelled shades`() {
        assertEquals(8, CustomAccentPresets.size)
        assertEquals(8, CustomAccentPresets.map { it.argb }.distinct().size)
        CustomAccentPresets.forEach { preset ->
            val option = customAccentOption(preset)
            assertEquals(preset.label, option.label)
            assertEquals(preset.argb, option.argb)
            assertTrue(option.description.contains(preset.label))
        }
    }

    @Test
    fun `first and missing Discover sections cannot move up`() {
        assertFalse(canMoveHomeSectionUp(-1))
        assertFalse(canMoveHomeSectionUp(0))
        assertTrue(canMoveHomeSectionUp(1))
        assertTrue(canMoveHomeSectionUp(5))

        val sections = AppearanceSettings.DEFAULT_HOME_SECTIONS
        val movedFirst = moveHomeSectionUp(sections, HomeSectionType.FEATURED)
        assertEquals(sections, movedFirst)
        val withoutPopular = sections.filterNot { it.type == HomeSectionType.POPULAR }
        assertEquals(withoutPopular, moveHomeSectionUp(withoutPopular, HomeSectionType.POPULAR))
    }

    @Test
    fun `moving a later Discover section up swaps only with its predecessor`() {
        val sections = AppearanceSettings.DEFAULT_HOME_SECTIONS
        val moved = moveHomeSectionUp(sections, HomeSectionType.TRENDING)
        assertEquals(
            listOf(
                HomeSectionType.FEATURED,
                HomeSectionType.TRENDING,
                HomeSectionType.CONTINUE_WATCHING,
                HomeSectionType.SEASONAL,
                HomeSectionType.POPULAR,
                HomeSectionType.RECENTLY_UPDATED,
            ),
            moved.map { it.type },
        )
        assertEquals(sections.size, moved.size)
        assertEquals(sections.map { it.type }.toSet(), moved.map { it.type }.toSet())

        // Moving the second item up to first leaves the new first item at index 0.
        val movedTwice = moveHomeSectionUp(moved, HomeSectionType.TRENDING)
        assertEquals(HomeSectionType.TRENDING, movedTwice.first().type)
        assertEquals(HomeSectionType.FEATURED, movedTwice[1].type)
    }

    @Test
    fun `slider and corner radius value labels use whole percentages and dp`() {
        assertEquals("28%", appearancePercentText(0.28f))
        assertEquals("0%", appearancePercentText(0f))
        assertEquals("100%", appearancePercentText(1f))
        assertEquals("20 dp", appearanceCornerRadiusText(20))
    }

    @Test
    fun `theme and colour reset touches only its own group`() {
        val defaults = AppearanceSettings()
        val reset = resetThemeAndColorsSettings(nonDefaultSettings)
        assertEquals(defaults.themeMode, reset.themeMode)
        assertEquals(defaults.accentPalette, reset.accentPalette)
        assertEquals(defaults.customAccentArgb, reset.customAccentArgb)
        assertEquals(defaults.backgroundStyle, reset.backgroundStyle)
        assertEquals(defaults.dynamicDetailAtmosphere, reset.dynamicDetailAtmosphere)
        assertEquals(defaults.backgroundTintStrength, reset.backgroundTintStrength)

        // Everything outside the theme/colour group is preserved.
        assertEquals(nonDefaultSettings.style, reset.style)
        assertEquals(nonDefaultSettings.glassIntensity, reset.glassIntensity)
        assertEquals(nonDefaultSettings.glassOpacity, reset.glassOpacity)
        assertEquals(nonDefaultSettings.cardCornerRadiusDp, reset.cardCornerRadiusDp)
        assertEquals(nonDefaultSettings.animationIntensity, reset.animationIntensity)
        assertEquals(nonDefaultSettings.reducedMotionOverride, reset.reducedMotionOverride)
        assertEquals(nonDefaultSettings.fontScale, reset.fontScale)
        assertEquals(nonDefaultSettings.homeSections, reset.homeSections)
    }

    @Test
    fun `surface style reset touches only chrome and corner radius`() {
        val defaults = AppearanceSettings()
        val reset = resetSurfaceStyleSettings(nonDefaultSettings)
        assertEquals(defaults.glassIntensity, reset.glassIntensity)
        assertEquals(defaults.glassOpacity, reset.glassOpacity)
        assertEquals(defaults.glassBorderHighlight, reset.glassBorderHighlight)
        assertEquals(defaults.glassDepthShadow, reset.glassDepthShadow)
        assertEquals(defaults.cardCornerRadiusDp, reset.cardCornerRadiusDp)

        assertEquals(nonDefaultSettings.style, reset.style)
        assertEquals(nonDefaultSettings.themeMode, reset.themeMode)
        assertEquals(nonDefaultSettings.accentPalette, reset.accentPalette)
        assertEquals(nonDefaultSettings.backgroundStyle, reset.backgroundStyle)
        assertEquals(nonDefaultSettings.layoutDensity, reset.layoutDensity)
        assertEquals(nonDefaultSettings.homeSections, reset.homeSections)
    }

    @Test
    fun `layout and type reset touches typography, layout, navigation and Discover order`() {
        val defaults = AppearanceSettings()
        val reset = resetLayoutAndTypeSettings(nonDefaultSettings)
        assertEquals(defaults.fontScale, reset.fontScale)
        assertEquals(defaults.fontWeightPreset, reset.fontWeightPreset)
        assertEquals(defaults.layoutDensity, reset.layoutDensity)
        assertEquals(defaults.posterSize, reset.posterSize)
        assertEquals(defaults.gridColumns, reset.gridColumns)
        assertEquals(defaults.posterAspectRatio, reset.posterAspectRatio)
        assertEquals(defaults.posterDisplay, reset.posterDisplay)
        assertEquals(defaults.navBarStyle, reset.navBarStyle)
        assertEquals(defaults.showNavLabels, reset.showNavLabels)
        assertEquals(defaults.homeSections, reset.homeSections)

        assertEquals(nonDefaultSettings.themeMode, reset.themeMode)
        assertEquals(nonDefaultSettings.accentPalette, reset.accentPalette)
        assertEquals(nonDefaultSettings.style, reset.style)
        assertEquals(nonDefaultSettings.animationIntensity, reset.animationIntensity)
        assertEquals(nonDefaultSettings.glassOpacity, reset.glassOpacity)
    }

    @Test
    fun `reset everything returns defaults and dispatch maps every target`() {
        assertEquals(
            resetThemeAndColorsSettings(nonDefaultSettings),
            appearanceResetSettings(AppearanceResetTarget.THEME_AND_COLORS, nonDefaultSettings),
        )
        assertEquals(AppearanceSettings(), appearanceResetSettings(AppearanceResetTarget.EVERYTHING, nonDefaultSettings))
        assertEquals(
            resetSurfaceStyleSettings(nonDefaultSettings),
            appearanceResetSettings(AppearanceResetTarget.SURFACE_STYLE, nonDefaultSettings),
        )
        assertEquals(
            resetLayoutAndTypeSettings(nonDefaultSettings),
            appearanceResetSettings(AppearanceResetTarget.LAYOUT_AND_TYPE, nonDefaultSettings),
        )
    }

    @Test
    fun `reset copy names the action and its consequence for every target`() {
        val titles = AppearanceResetTarget.entries.map { appearanceResetTitle(it) }
        assertEquals(AppearanceResetTarget.entries.size, titles.distinct().size)
        titles.forEach { assertTrue(it.endsWith("?")) }

        assertTrue(appearanceResetMessage(AppearanceResetTarget.THEME_AND_COLORS).contains("Mode, accent, background"))
        assertTrue(appearanceResetMessage(AppearanceResetTarget.THEME_AND_COLORS).contains("layout, motion"))
        assertTrue(appearanceResetMessage(AppearanceResetTarget.SURFACE_STYLE).contains("corner radius"))
        assertTrue(appearanceResetMessage(AppearanceResetTarget.SURFACE_STYLE).contains("style preset"))
        assertTrue(appearanceResetMessage(AppearanceResetTarget.LAYOUT_AND_TYPE).contains("Discover section"))
        assertTrue(appearanceResetMessage(AppearanceResetTarget.LAYOUT_AND_TYPE).contains("Theme, colour and motion"))
        assertTrue(appearanceResetMessage(AppearanceResetTarget.EVERYTHING).contains("Every theme"))
        assertTrue(appearanceResetMessage(AppearanceResetTarget.EVERYTHING).contains("restore your previous look"))

        AppearanceResetTarget.entries.forEach { target ->
            assertTrue(appearanceResetConfirmLabel(target).isNotBlank())
            assertTrue(appearanceResetSuccessMessage(target).isNotBlank())
            assertTrue(appearanceResetFailureMessage(target).contains("Couldn't"))
        }
        assertNotEquals(
            appearanceResetConfirmLabel(AppearanceResetTarget.EVERYTHING),
            appearanceResetConfirmLabel(AppearanceResetTarget.SURFACE_STYLE),
        )
        assertTrue(appearanceRestoreSuccessMessage().contains("restored"))
        assertTrue(appearanceRestoreFailureMessage().contains("Couldn't restore"))
    }

    @Test
    fun `revealed Discover section state is preserved when a section moves`() {
        val hidden = HomeSectionConfig(HomeSectionType.SEASONAL, visible = false)
        val sections = listOf(
            HomeSectionConfig(HomeSectionType.FEATURED, visible = true),
            HomeSectionConfig(HomeSectionType.CONTINUE_WATCHING, visible = true),
            hidden,
        )
        val moved = moveHomeSectionUp(sections, HomeSectionType.SEASONAL)
        assertEquals(hidden, moved[1])
        assertEquals(HomeSectionType.CONTINUE_WATCHING, moved[2].type)
    }
}
