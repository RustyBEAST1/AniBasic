package app.anibasic.android.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import app.anibasic.android.domain.model.AccentPalette
import app.anibasic.android.domain.model.GlassIntensity
import app.anibasic.android.domain.model.LayoutDensity
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GildedNightTokensTest {

    @Test
    fun `palette matches the Gilded Night reference values`() {
        assertEquals(Color(0xFF0B0E12), GildedNightPalette.Background)
        assertEquals(Color(0xFF111720), GildedNightPalette.BackgroundElevated)
        assertEquals(Color(0xFF151E28), GildedNightPalette.Surface)
        assertEquals(Color(0xFF1B2632), GildedNightPalette.SurfaceRaised)
        assertEquals(Color(0xFFF2CE7A), GildedNightPalette.Gold)
        assertEquals(Color(0xFFF0D99F), GildedNightPalette.GoldSoft)
        assertEquals(Color(0xFF9D793A), GildedNightPalette.GoldDeep)
        assertEquals(Color(0xFFF4F2EC), GildedNightPalette.TextPrimary)
        assertEquals(Color(0xFFAAB3BE), GildedNightPalette.TextSecondary)
        assertEquals(Color(0xFF34404C), GildedNightPalette.Divider)
        assertEquals(Color(0xFF72C6A1), GildedNightPalette.Success)
        assertEquals(Color(0xFFE5B66D), GildedNightPalette.Warning)
        assertEquals(Color(0xFFE18484), GildedNightPalette.Error)
        assertEquals(Color(0xFFE6E9EC), GildedNightPalette.DockInactive)
        // Color.value packs ARGB into the high 32 bits (shifted left 32 by Color(Long)).
        assertEquals(0xB5, ((GildedNightPalette.GlassTint.value shr 56) and 0xFFUL).toInt())
    }

    @Test
    fun `dark text and accent pairs meet WCAG AA contrast on Gilded Night surfaces`() {
        val bg = GildedNightPalette.Background
        val surface = GildedNightPalette.Surface
        val raised = GildedNightPalette.SurfaceRaised
        assertContrast("primary on background", GildedNightPalette.TextPrimary, bg, 7.0)
        assertContrast("primary on surface", GildedNightPalette.TextPrimary, surface, 7.0)
        assertContrast("primary on raised", GildedNightPalette.TextPrimary, raised, 7.0)
        assertContrast("secondary on surface", GildedNightPalette.TextSecondary, surface, 4.5)
        assertContrast("secondary on raised", GildedNightPalette.TextSecondary, raised, 4.5)
        assertContrast("muted on surface", GildedNightPalette.TextMuted, surface, 4.5)
        assertContrast("muted on raised", GildedNightPalette.TextMuted, raised, 4.5)
        assertContrast("gold on background", GildedNightPalette.Gold, bg, 4.5)
        assertContrast("gold on surface", GildedNightPalette.Gold, surface, 4.5)
        assertContrast("ink on gold", GildedNightPalette.OnGold, GildedNightPalette.Gold, 4.5)
        assertContrast("success on surface", GildedNightPalette.Success, surface, 4.5)
        assertContrast("warning on surface", GildedNightPalette.Warning, surface, 4.5)
        assertContrast("error on surface", GildedNightPalette.Error, surface, 4.5)
    }

    @Test
    fun `spacing tokens sit on the 4dp grid`() {
        val expected = listOf(4, 8, 12, 16, 20, 24, 32)
        val actual = listOf(
            AniSpacingScale.space1,
            AniSpacingScale.space2,
            AniSpacingScale.space3,
            AniSpacingScale.space4,
            AniSpacingScale.space5,
            AniSpacingScale.space6,
            AniSpacingScale.space8,
        ).map { it.value.toInt() }
        assertEquals(expected, actual)
        assertEquals(0, AniSpacingScale.none.value.toInt())
    }

    @Test
    fun `every density spacing value is a multiple of 4dp`() {
        for (density in LayoutDensity.entries) {
            val spacing = AppSpacing.forDensity(density)
            val values = listOf(
                spacing.xs,
                spacing.sm,
                spacing.md,
                spacing.lg,
                spacing.xl,
                spacing.screenHorizontal,
                spacing.sectionGap,
                spacing.cardGap,
                spacing.itemGap,
            )
            for (value in values) {
                assertTrue(
                    "${density.name}: $value is not on the 4dp grid",
                    value.value.toInt() % 4 == 0,
                )
                assertTrue(value.value > 0f)
            }
        }
    }

    @Test
    fun `density variants scale spacing monotonically`() {
        val compact = AppSpacing.forDensity(LayoutDensity.COMPACT)
        val comfortable = AppSpacing.forDensity(LayoutDensity.COMFORTABLE)
        val spacious = AppSpacing.forDensity(LayoutDensity.SPACIOUS)
        assertTrue(compact.sectionGap < comfortable.sectionGap)
        assertTrue(comfortable.sectionGap < spacious.sectionGap)
        assertTrue(compact.screenHorizontal < comfortable.screenHorizontal)
        assertTrue(comfortable.screenHorizontal <= spacious.screenHorizontal)
    }

    @Test
    fun `radii and border tokens follow the Gilded Night ladder`() {
        assertEquals(10.dp, AniRadius.compact)
        assertEquals(12.dp, AniRadius.control)
        assertEquals(16.dp, AniRadius.card)
        assertEquals(20.dp, AniRadius.featured)
        assertEquals(24.dp, AniRadius.sheet)
        assertEquals(28.dp, AniRadius.dock)
        assertEquals(1.dp, AniBorders.hairline)
        assertEquals(GildedNightPalette.Gold, AniBorders.focusColor)
        assertEquals(0.dp, AniElevation.level0)
        assertTrue(AniElevation.level1 < AniElevation.level5)
    }

    @Test
    fun `motion tokens stay ordered and reduced motion keeps zero duration helper`() {
        assertTrue(AniMotion.instant < AniMotion.fast)
        assertTrue(AniMotion.fast < AniMotion.standard)
        assertTrue(AniMotion.standard < AniMotion.emphasized)
        assertTrue(AniMotion.emphasized < AniMotion.backdropFade)
        assertEquals(0, AppMotion.duration(AniMotion.standard, app.anibasic.android.domain.model.AppearanceSettings(reducedMotionOverride = true)))
    }

    @Test
    fun `glass variants produce layered specs in normal mode`() {
        for (variant in AniGlassVariant.entries) {
            val spec = AniGlass.specFor(variant, isDark = true, reducedEffects = false)
            assertEquals(variant, spec.variant)
            assertTrue(spec.usesLayeredEffects)
            assertTrue("fill alpha for $variant", spec.fillAlpha in 0.55f..0.95f)
            assertTrue("tint alpha for $variant", spec.tintAlpha in 0.10f..0.45f)
            assertTrue(spec.rimAlpha > 0f)
            assertEquals(1.dp, spec.borderWidth)
        }
    }

    @Test
    fun `glass variants fall back to near opaque fills without sheen or shadow`() {
        for (variant in AniGlassVariant.entries) {
            val layered = AniGlass.specFor(variant, isDark = true, reducedEffects = false)
            val fallback = AniGlass.specFor(variant, isDark = true, reducedEffects = true)
            assertFalse(fallback.usesLayeredEffects)
            assertTrue(fallback.fillAlpha > layered.fillAlpha)
            assertTrue(fallback.fillAlpha >= 0.96f)
            assertEquals(0f, fallback.sheenAlpha, 0.0001f)
            assertEquals(0f, fallback.rimAlpha, 0.0001f)
            assertEquals(0.dp, fallback.shadowElevation)
        }
    }

    @Test
    fun `porcelain text on dark glass keeps AA contrast over canvas, mid-tone and white backdrops`() {
        val backdrops = listOf(
            "canvas" to GildedNightPalette.Background,
            "dark artwork" to Color(0xFF404040),
            "mid artwork" to Color(0xFF808080),
            "white artwork" to Color.White,
        )
        for (variant in AniGlassVariant.entries) {
            val spec = AniGlass.specFor(variant, isDark = true, reducedEffects = false)
            val baseFill = if (variant == AniGlassVariant.FLOATING_CONTROL) {
                GildedNightPalette.BackgroundElevated
            } else {
                GildedNightPalette.SurfaceRaised
            }
            for ((name, backdrop) in backdrops) {
                for (fraction in listOf(0f, 0.25f, 0.5f, 1f)) {
                    val rendered = AniGlass.renderedFill(
                        spec = spec,
                        baseFill = baseFill,
                        backdrop = backdrop,
                        tint = GildedNightPalette.Gold,
                        isDark = true,
                        fraction = fraction,
                    )
                    assertContrast(
                        "$variant primary over $name at $fraction",
                        GildedNightPalette.TextPrimary,
                        rendered,
                        4.5,
                    )
                }
            }
        }
    }

    @Test
    fun `primary text on light glass keeps AA contrast over ivory, white and mid-tone backdrops`() {
        val backdrops = listOf(
            "ivory" to Color(0xFFF3F1EC),
            "white" to Color.White,
            "mid grey" to Color(0xFF808080),
        )
        for (variant in AniGlassVariant.entries) {
            val spec = AniGlass.specFor(variant, isDark = false, reducedEffects = false)
            for ((name, backdrop) in backdrops) {
                val rendered = AniGlass.renderedFill(
                    spec = spec,
                    baseFill = Color.White,
                    backdrop = backdrop,
                    tint = Color(0xFF8E6B2D),
                    isDark = false,
                    fraction = 0f,
                )
                assertContrast("light $variant primary over $name", Color(0xFF15181D), rendered, 4.5)
            }
        }
    }

    @Test
    fun `fallback glass ignores tint and sheen and keeps high contrast for porcelain text`() {
        for (variant in AniGlassVariant.entries) {
            val fallback = AniGlass.specFor(variant, isDark = true, reducedEffects = true)
            val baseFill = GildedNightPalette.SurfaceRaised
            val top = AniGlass.renderedFill(
                spec = fallback,
                baseFill = baseFill,
                backdrop = Color.White,
                tint = GildedNightPalette.Gold,
                isDark = true,
                fraction = 0f,
            )
            val bottom = AniGlass.renderedFill(
                spec = fallback,
                baseFill = baseFill,
                backdrop = Color.White,
                tint = Color(0xFF00FF00),
                isDark = true,
                fraction = 1f,
            )
            // No tint wash and no sheen: top and bottom are identical flat fills, regardless of tint.
            assertEquals(top, bottom)
            assertEquals(lerp(Color.White, baseFill, fallback.fillAlpha), top)
            assertContrast("$variant fallback primary over white", GildedNightPalette.TextPrimary, top, 7.0)
        }
    }

    @Test
    fun `bright caller ambient tint is attenuated so porcelain text stays AA`() {
        // Tints at or below the accent luminance are untouched; brighter tints are scaled down.
        assertEquals(1f, AniGlass.tintAlphaScale(GildedNightPalette.Gold, GildedNightPalette.Gold), 0.0001f)
        assertEquals(1f, AniGlass.tintAlphaScale(Color(0xFF1A2B3C), GildedNightPalette.Gold), 0.0001f)
        assertTrue(AniGlass.tintAlphaScale(Color.White, GildedNightPalette.Gold) < 1f)

        val backdrops = listOf(
            GildedNightPalette.Background,
            Color(0xFF404040),
            Color(0xFF808080),
            Color.White,
        )
        for (variant in AniGlassVariant.entries) {
            val spec = AniGlass.specFor(variant, isDark = true, reducedEffects = false)
            val baseFill = if (variant == AniGlassVariant.FLOATING_CONTROL) {
                GildedNightPalette.BackgroundElevated
            } else {
                GildedNightPalette.SurfaceRaised
            }
            val attenuated = spec.tintAlpha * AniGlass.tintAlphaScale(Color.White, GildedNightPalette.Gold)
            for (backdrop in backdrops) {
                for (fraction in listOf(0f, 0.25f, 0.5f, 1f)) {
                    val rendered = AniGlass.renderedFill(
                        spec = spec,
                        baseFill = baseFill,
                        backdrop = backdrop,
                        tint = Color.White,
                        isDark = true,
                        fraction = fraction,
                        tintAlpha = attenuated,
                    )
                    assertContrast(
                        "$variant white ambient tint at $fraction",
                        GildedNightPalette.TextPrimary,
                        rendered,
                        4.5,
                    )
                }
            }
        }
    }

    @Test
    fun `simplified glass and disabled glass trigger the fallback independently`() {
        // Glass disabled for the active style, normal intensity.
        assertTrue(AniGlass.useReducedEffects(useGlass = false, glassIntensity = GlassIntensity.BALANCED))
        assertTrue(AniGlass.useReducedEffects(useGlass = false, glassIntensity = GlassIntensity.RICH))
        // Glass enabled, but the user chose Simplified intensity.
        assertTrue(AniGlass.useReducedEffects(useGlass = true, glassIntensity = GlassIntensity.SIMPLIFIED))
        // Normal glass paths.
        assertFalse(AniGlass.useReducedEffects(useGlass = true, glassIntensity = GlassIntensity.SUBTLE))
        assertFalse(AniGlass.useReducedEffects(useGlass = true, glassIntensity = GlassIntensity.BALANCED))
        assertFalse(AniGlass.useReducedEffects(useGlass = true, glassIntensity = GlassIntensity.RICH))
        // Reduced motion zeroes animation durations separately and does not force the flat material.
        val reduced = app.anibasic.android.domain.model.AppearanceSettings(reducedMotionOverride = true)
        assertEquals(0, AppMotion.duration(AniMotion.standard, reduced))
    }

    @Test
    fun `glass variant radii map to the shape tokens`() {
        assertEquals(AniRadius.dock, AniGlass.specFor(AniGlassVariant.DOCK, true, false).cornerRadius)
        assertEquals(AniRadius.featured, AniGlass.specFor(AniGlassVariant.FLOATING_CONTROL, true, false).cornerRadius)
        assertEquals(AniRadius.sheet, AniGlass.specFor(AniGlassVariant.SHEET, true, false).cornerRadius)
        assertEquals(AniRadius.card, AniGlass.specFor(AniGlassVariant.POPOVER, true, false).cornerRadius)
        assertEquals(AniRadius.control, AniGlass.specFor(AniGlassVariant.INDICATOR, true, false).cornerRadius)
    }

    @Test
    fun `insets derive from density spacing and the live dock reservation`() {
        val spacing = AppSpacing.forDensity(LayoutDensity.COMFORTABLE)
        val dimensions = AppDimensions()
        // Theme-level base insets: dock visible, no navigation-bar inset measured yet.
        val insets = AniInsets.from(spacing)
        assertEquals(spacing.screenHorizontal, insets.screenHorizontal)
        assertEquals(AniLayout.screenTop, insets.contentTop)
        assertEquals(AniLayout.bottomClearance(dockVisible = true), insets.contentBottom)
        assertEquals(spacing.sectionGap, insets.sectionGap)
        assertEquals(spacing.cardGap, insets.cardGap)
        assertEquals(spacing.itemGap, insets.itemGap)
        assertTrue(insets.dockVisible)
        assertEquals(AniLayout.dockHeight, insets.dockHeight)
        assertEquals(0.dp, insets.navigationBarBottom)
        // Legacy field stays in sync with the static token for source compatibility.
        assertEquals(AniLayout.dockClearance, dimensions.bottomBarClearance)
    }

    @Test
    fun `layout tokens cover the dock separation and touch target`() {
        assertTrue(AniLayout.touchTargetMin >= 48.dp)
        assertTrue(AniLayout.dockClearance > AniLayout.dockHeight)
        assertEquals(68.dp, AniLayout.dockHeight)
        assertEquals(16.dp, AniLayout.dockSideMargin)
        assertEquals(12.dp, AniLayout.dockBottomMargin)
        assertEquals(8.dp, AniLayout.dockInnerPadding)
        assertEquals(52.dp, AniLayout.dockTileMinHeight)
        assertTrue(AniLayout.dockTileMinHeight >= AniLayout.touchTargetMin)
        assertEquals(16.dp, AniLayout.dockContentGap)
        assertTrue(AniLayout.dockDockedSideMargin < AniLayout.dockSideMargin)
        assertTrue(AniLayout.dockDockedBottomMargin < AniLayout.dockBottomMargin)
        assertTrue(AniLayout.dockMaxWidth >= 480.dp)
        assertTrue(AniLayout.screenHorizontal >= 16.dp)
        assertTrue(AniLayout.contentMaxWidth >= 600.dp)
        assertTrue(AniIconSize.xs < AniIconSize.md)
        assertTrue(AniIconSize.md < AniIconSize.xxl)
    }

    @Test
    fun `dock clearance always covers the dock, its margin, the navigation inset and the content gap`() {
        val nav = 24.dp
        val expectedWithDock =
            AniLayout.dockHeight + AniLayout.dockBottomMargin + nav + AniLayout.dockContentGap
        assertEquals(expectedWithDock, AniLayout.bottomClearance(dockVisible = true, navigationBarBottom = nav))

        val shellInsets = AniInsets.from(
            spacing = AppSpacing(),
            dockVisible = true,
            navigationBarBottom = nav,
        )
        assertEquals(expectedWithDock, shellInsets.contentBottom)
        assertTrue(shellInsets.dockVisible)
        assertEquals(nav, shellInsets.navigationBarBottom)
        // The dock top edge is nav + bottom margin + height; clearance must sit above it.
        val dockTop = nav + AniLayout.dockBottomMargin + AniLayout.dockHeight
        assertTrue(shellInsets.contentBottom > dockTop)

        // Taller navigation bar (three-button) and a taller measured dock both grow the clearance.
        assertTrue(
            AniLayout.bottomClearance(dockVisible = true, navigationBarBottom = 48.dp) >
                AniLayout.bottomClearance(dockVisible = true, navigationBarBottom = nav),
        )
        assertEquals(
            80.dp + AniLayout.dockBottomMargin + nav + AniLayout.dockContentGap,
            AniLayout.bottomClearance(dockVisible = true, navigationBarBottom = nav, dockHeight = 80.dp),
        )
        // The docked-bar style uses a smaller bottom margin, so its clearance shrinks to match.
        assertEquals(
            68.dp + AniLayout.dockDockedBottomMargin + nav + AniLayout.dockContentGap,
            AniLayout.bottomClearance(
                dockVisible = true,
                navigationBarBottom = nav,
                dockBottomMargin = AniLayout.dockDockedBottomMargin,
            ),
        )

        // Dock hidden (secondary routes): only the navigation-bar inset plus the end-of-scroll gap.
        assertEquals(
            nav + AniLayout.scrollEndGap,
            AniLayout.bottomClearance(dockVisible = false, navigationBarBottom = nav),
        )
        val hiddenInsets = AniInsets.from(spacing = AppSpacing(), dockVisible = false, navigationBarBottom = nav)
        assertFalse(hiddenInsets.dockVisible)
        assertEquals(nav + AniLayout.scrollEndGap, hiddenInsets.contentBottom)
        assertEquals(AniLayout.scrollEndGap, AniLayout.bottomClearance(dockVisible = false, navigationBarBottom = 0.dp))
        assertTrue(
            AniLayout.bottomClearance(dockVisible = false, navigationBarBottom = 0.dp) <
                AniLayout.bottomClearance(dockVisible = true, navigationBarBottom = 0.dp),
        )
    }

    @Test
    fun `dock inactive and selected foregrounds keep AA on the rendered dock glass`() {
        val backdrops = listOf(
            "canvas" to GildedNightPalette.Background,
            "dark artwork" to Color(0xFF404040),
            "mid artwork" to Color(0xFF808080),
            "white artwork" to Color.White,
        )
        val dockSpec = AniGlass.specFor(AniGlassVariant.DOCK, isDark = true, reducedEffects = false)
        val tileSpec = AniGlass.specFor(AniGlassVariant.INDICATOR, isDark = true, reducedEffects = false)
        for ((name, backdrop) in backdrops) {
            for (fraction in listOf(0f, 0.25f, 0.5f, 0.75f, 1f)) {
                val dock = AniGlass.renderedFill(
                    spec = dockSpec,
                    baseFill = GildedNightPalette.SurfaceRaised,
                    backdrop = backdrop,
                    tint = GildedNightPalette.Gold,
                    isDark = true,
                    fraction = fraction,
                )
                assertContrast(
                    "dock inactive over $name at $fraction",
                    GildedNightPalette.DockInactive,
                    dock,
                    4.5,
                )
                // The selected indicator tile sits on top of the dock at the same canvas fraction.
                val tile = AniGlass.renderedFill(
                    spec = tileSpec,
                    baseFill = GildedNightPalette.SurfaceRaised,
                    backdrop = dock,
                    tint = GildedNightPalette.Gold,
                    isDark = true,
                    fraction = fraction,
                )
                assertContrast(
                    "dock selected over $name at $fraction",
                    GildedNightPalette.TextPrimary,
                    tile,
                    4.5,
                )
            }
        }

        // Disabled / Simplified glass fallback: both states keep AA over a white backdrop.
        val dockFallback = AniGlass.renderedFill(
            spec = AniGlass.specFor(AniGlassVariant.DOCK, isDark = true, reducedEffects = true),
            baseFill = GildedNightPalette.SurfaceRaised,
            backdrop = Color.White,
            tint = GildedNightPalette.Gold,
            isDark = true,
            fraction = 0f,
        )
        val tileFallback = AniGlass.renderedFill(
            spec = AniGlass.specFor(AniGlassVariant.INDICATOR, isDark = true, reducedEffects = true),
            baseFill = GildedNightPalette.SurfaceRaised,
            backdrop = dockFallback,
            tint = GildedNightPalette.Gold,
            isDark = true,
            fraction = 0f,
        )
        assertContrast("fallback dock inactive over white", GildedNightPalette.DockInactive, dockFallback, 4.5)
        assertContrast("fallback dock selected over white", GildedNightPalette.TextPrimary, tileFallback, 4.5)
    }

    @Test
    fun `default dark world is retuned to Gilded Night while keeping the Midnight key`() {
        val world = AniColorWorlds.resolve(AccentPalette.MIDNIGHT, 0xFFF2CE7A, isDark = true)
        assertEquals("midnight", world.key)
        assertEquals(GildedNightPalette.Background, world.background)
        assertEquals(GildedNightPalette.Surface, world.surface)
        assertEquals(GildedNightPalette.BackgroundElevated, world.surfaceVariant)
        assertEquals(GildedNightPalette.SurfaceRaised, world.surfaceElevated)
        assertEquals(GildedNightPalette.TextPrimary, world.onBackground)
        assertEquals(GildedNightPalette.TextSecondary, world.muted)
        assertEquals(GildedNightPalette.Gold, world.accent)
        assertEquals(GildedNightPalette.GoldSoft, world.accentSecondary)
        assertEquals(GildedNightPalette.GoldDeep, world.accentDeep)
    }

    @Test
    fun `light Midnight world stays warm ivory`() {
        val world = AniColorWorlds.resolve(AccentPalette.MIDNIGHT, 0xFFF2CE7A, isDark = false)
        assertFalse(world.isDark)
        assertTrue(world.background.red > world.background.blue)
        assertTrue(world.accent.luminance() < 0.5f)
    }

    private fun assertContrast(label: String, foreground: Color, background: Color, minimum: Double) {
        val ratio = contrastRatio(foreground, background)
        assertTrue("$label contrast $ratio is below $minimum", ratio >= minimum)
    }

    private fun contrastRatio(a: Color, b: Color): Double {
        val la = relativeLuminance(a)
        val lb = relativeLuminance(b)
        val lighter = maxOf(la, lb)
        val darker = minOf(la, lb)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }
}
