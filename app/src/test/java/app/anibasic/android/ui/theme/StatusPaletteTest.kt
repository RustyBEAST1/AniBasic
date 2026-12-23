package app.anibasic.android.ui.theme

import androidx.compose.ui.graphics.Color
import app.anibasic.android.domain.model.AppearanceSettings
import app.anibasic.android.domain.model.PosterDisplay
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.ui.components.statusColor
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class StatusPaletteTest {

    @Test
    fun `dark theme status colours follow the semantic palette`() {
        assertEquals(Color(0xFF3DDC97), statusColor(TrackingStatus.WATCHING, isDark = true))
        assertEquals(Color(0xFF5AA9FF), statusColor(TrackingStatus.PLANNING, isDark = true))
        assertEquals(Color(0xFFB388FF), statusColor(TrackingStatus.COMPLETED, isDark = true))
        assertEquals(Color(0xFFF5B04C), statusColor(TrackingStatus.ON_HOLD, isDark = true))
        assertEquals(Color(0xFFF26D6D), statusColor(TrackingStatus.DROPPED, isDark = true))
    }

    @Test
    fun `light theme status colours use the deeper readable variants`() {
        assertEquals(Color(0xFF0B7A52), statusColor(TrackingStatus.WATCHING, isDark = false))
        assertEquals(Color(0xFF1A5FC4), statusColor(TrackingStatus.PLANNING, isDark = false))
        assertEquals(Color(0xFF6437BD), statusColor(TrackingStatus.COMPLETED, isDark = false))
        assertEquals(Color(0xFF955600), statusColor(TrackingStatus.ON_HOLD, isDark = false))
        assertEquals(Color(0xFFC22B2B), statusColor(TrackingStatus.DROPPED, isDark = false))
    }

    @Test
    fun `default statusColor is the dark palette`() {
        TrackingStatus.entries.forEach { status ->
            assertEquals(statusColor(status, isDark = true), statusColor(status))
        }
    }

    @Test
    fun `every status has a distinct colour in both themes and the palettes differ`() {
        TrackingStatus.entries.forEach { status ->
            val dark = statusColor(status, isDark = true)
            val light = statusColor(status, isDark = false)
            assertNotEquals("dark and light must differ for $status", dark, light)
        }
        assertEquals(5, TrackingStatus.entries.map { statusColor(it, true) }.distinct().size)
        assertEquals(5, TrackingStatus.entries.map { statusColor(it, false) }.distinct().size)
    }

    @Test
    fun `status hues are recognisably green blue purple amber and red`() {
        // Hue check keeps future token tweaks honest without pinning exact RGB values.
        val darkHues = TrackingStatus.entries.associateWith { hueOf(statusColor(it, true)) }
        assertTrue(darkHues.getValue(TrackingStatus.WATCHING) in 120.0..175.0)
        assertTrue(darkHues.getValue(TrackingStatus.PLANNING) in 190.0..235.0)
        assertTrue(darkHues.getValue(TrackingStatus.COMPLETED) in 250.0..290.0)
        assertTrue(darkHues.getValue(TrackingStatus.ON_HOLD) in 25.0..48.0)
        val dropped = darkHues.getValue(TrackingStatus.DROPPED)
        assertTrue(dropped <= 12.0 || dropped >= 350.0)
    }

    @Test
    fun `light variants stay readable on paper surfaces`() {
        // Relative luminance of the light-mode text colour must be low enough for contrast on paper.
        TrackingStatus.entries.forEach { status ->
            val light = statusColor(status, isDark = false)
            val dark = statusColor(status, isDark = true)
            assertTrue("$status light variant should be darker than the dark-theme hue", luminance(light) < luminance(dark))
            assertTrue("$status light variant should be readable on paper", luminance(light) < 0.25)
        }
    }

    @Test
    fun `poster display defaults to the typographic Text preference and round-trips`() {
        val defaults = AppearanceSettings()
        assertEquals(PosterDisplay.TEXT, defaults.posterDisplay)
        assertEquals("Text", PosterDisplay.TEXT.label)
        assertEquals("Artwork", PosterDisplay.ARTWORK.label)

        val custom = defaults.copy(posterDisplay = PosterDisplay.ARTWORK)
        val decoded = Json.decodeFromString<AppearanceSettings>(Json.encodeToString(custom))
        assertEquals(PosterDisplay.ARTWORK, decoded.posterDisplay)
        // Older stored JSON without the field falls back to the TEXT default.
        val legacy = Json.decodeFromString<AppearanceSettings>("""{"themeMode":"DARK"}""")
        assertEquals(PosterDisplay.TEXT, legacy.posterDisplay)
    }

    private fun luminance(color: Color): Double {
        fun channel(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun hueOf(color: Color): Double {
        val r = color.red.toDouble()
        val g = color.green.toDouble()
        val b = color.blue.toDouble()
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        if (delta == 0.0) return 0.0
        val hue = when (max) {
            r -> 60.0 * (((g - b) / delta) % 6.0)
            g -> 60.0 * (((b - r) / delta) + 2.0)
            else -> 60.0 * (((r - g) / delta) + 4.0)
        }
        return if (hue < 0) hue + 360.0 else hue
    }
}
