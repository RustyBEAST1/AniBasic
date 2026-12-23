package app.anibasic.android.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AniGradientTokensTest {

    private val ember = Color(0xFFE08A46)
    private val darkBg = Color(0xFF0B0C10)
    private val lightBg = Color(0xFFF5EFE4)

    private fun dark(
        primary: Color = ember,
        cinematic: Boolean = true,
        glassOpacity: Float = 0.72f,
        tintStrength: Float = 0.28f,
    ) = AniGradientTokens.from(
        primary = primary,
        background = darkBg,
        isDark = true,
        cinematic = cinematic,
        glassOpacity = glassOpacity,
        tintStrength = tintStrength,
    )

    private fun light(
        primary: Color = ember,
        cinematic: Boolean = true,
        glassOpacity: Float = 0.72f,
        tintStrength: Float = 0.28f,
    ) = AniGradientTokens.from(
        primary = primary,
        background = lightBg,
        isDark = false,
        cinematic = cinematic,
        glassOpacity = glassOpacity,
        tintStrength = tintStrength,
    )

    @Test
    fun `every gradient list has the documented size`() {
        for (g in listOf(dark(), light())) {
            assertEquals(3, g.primary.size)
            assertEquals(2, g.selectedNav.size)
            assertEquals(2, g.focus.size)
            assertEquals(3, g.panelSheen.size)
            assertEquals(4, g.heroScrim.size)
            assertEquals(3, g.backdropScrim.size)
            assertEquals(3, g.featured.size)
        }
    }

    @Test
    fun `isDark flag is carried through`() {
        assertTrue(dark().isDark)
        assertFalse(light().isDark)
    }

    @Test
    fun `primary gradient runs from a lighter top through the accent to a darker bottom`() {
        for (g in listOf(dark(), light())) {
            val (top, mid, bottom) = g.primary
            assertEquals(ember, mid)
            assertTrue("top should be lighter than the accent", top.red > mid.red)
            assertTrue("bottom should be darker than the accent", bottom.red < mid.red)
        }
    }

    @Test
    fun `dark primary highlight is stronger than light primary highlight`() {
        val d = dark().primary.first()
        val l = light().primary.first()
        assertTrue(d.red > l.red)
    }

    @Test
    fun `selected navigation gradient goes from a bright top to a deep bottom`() {
        val (top, bottom) = dark().selectedNav
        assertTrue(top.red > ember.red)
        assertTrue(bottom.red < ember.red)
        assertTrue(top.red > bottom.red)
    }

    @Test
    fun `focus gradient starts at the accent and brightens`() {
        for (g in listOf(dark(), light())) {
            assertEquals(ember, g.focus.first())
            assertTrue(g.focus.last().red > g.focus.first().red)
            assertTrue(g.focus.last().green > g.focus.first().green)
        }
        // The dark theme pushes the focus tip further towards white than the light theme.
        assertTrue(dark().focus.last().green > light().focus.last().green)
    }

    @Test
    fun `panel sheen fades from a soft highlight to transparent`() {
        val d = dark()
        assertEquals(0.085f, d.panelSheen.first().alpha, 0.005f)
        assertEquals(0.02f, d.panelSheen[1].alpha, 0.005f)
        assertEquals(0f, d.panelSheen.last().alpha, 0.005f)
        assertTrue(d.panelSheen[0].alpha > d.panelSheen[1].alpha)

        val l = light()
        assertEquals(0.58f, l.panelSheen.first().alpha, 0.005f)
        assertEquals(0.20f, l.panelSheen[1].alpha, 0.005f)
        assertEquals(0f, l.panelSheen.last().alpha, 0.005f)
    }

    @Test
    fun `cinematic sheen is stronger than the non cinematic sheen`() {
        val cinematic = dark(cinematic = true)
        val plain = dark(cinematic = false)
        assertTrue(cinematic.panelSheen.first().alpha > plain.panelSheen.first().alpha)
        assertEquals(0.085f * 0.7f, plain.panelSheen.first().alpha, 0.005f)
        assertEquals(0.58f * 0.7f, light(cinematic = false).panelSheen.first().alpha, 0.005f)
    }

    @Test
    fun `hero scrim rises from transparent to near opaque themed ink`() {
        val d = dark()
        assertEquals(0f, d.heroScrim.first().alpha, 0.005f)
        assertEquals(0.22f, d.heroScrim[1].alpha, 0.005f)
        assertEquals(0.78f, d.heroScrim[2].alpha, 0.005f)
        assertEquals(0.98f, d.heroScrim[3].alpha, 0.005f)
        for (i in 0 until 3) assertTrue(d.heroScrim[i].alpha < d.heroScrim[i + 1].alpha)
        // Scrim ink is the theme background, not hard-coded black.
        assertEquals(darkBg.red, d.heroScrim.last().red, 0.005f)
        assertEquals(darkBg.green, d.heroScrim.last().green, 0.005f)

        val l = light()
        assertEquals(0.30f, l.heroScrim[1].alpha, 0.005f)
        assertEquals(0.86f, l.heroScrim[2].alpha, 0.005f)
        assertEquals(0.99f, l.heroScrim[3].alpha, 0.005f)
        assertEquals(lightBg.red, l.heroScrim.last().red, 0.005f)
        for (i in 0 until 3) assertTrue(l.heroScrim[i].alpha < l.heroScrim[i + 1].alpha)
    }

    @Test
    fun `backdrop scrim stays inside the readable alpha band and darkens towards the bottom`() {
        for (isDark in listOf(true, false)) {
            for (opacity in listOf(0f, 0.3f, 0.4f, 0.55f, 0.72f, 0.9f, 1f, 2f)) {
                val g = if (isDark) dark(glassOpacity = opacity) else light(glassOpacity = opacity)
                val alphas = g.backdropScrim.map { it.alpha }
                for (a in alphas) assertTrue("alpha $a out of band", a in 0.30f..0.98f)
                assertTrue(alphas[0] < alphas[1])
                assertTrue(alphas[1] < alphas[2])
                // The top of the scrim is always readable enough on its own.
                assertTrue(alphas[0] >= 0.48f)
            }
        }
    }

    @Test
    fun `glass opacity is clamped to the 0_4 to 1 range`() {
        val below = dark(glassOpacity = 0f).backdropScrim.map { it.alpha }
        val atMin = dark(glassOpacity = 0.4f).backdropScrim.map { it.alpha }
        assertEquals(atMin, below)

        val above = dark(glassOpacity = 5f).backdropScrim.map { it.alpha }
        val atMax = dark(glassOpacity = 1f).backdropScrim.map { it.alpha }
        assertEquals(atMax, above)
    }

    @Test
    fun `more transparent glass gets a slightly stronger scrim to keep text readable`() {
        val transparent = dark(glassOpacity = 0.4f).backdropScrim[1].alpha
        val opaque = dark(glassOpacity = 1f).backdropScrim[1].alpha
        assertTrue(transparent >= opaque)
        // 0.55 + (0.72 - 0.40) * 0.3 = 0.646 at the most transparent glass, 0.55 at opaque glass.
        assertEquals(0.646f, transparent, 0.005f)
        assertEquals(0.55f, opaque, 0.005f)
    }

    @Test
    fun `dark backdrop scrim ends darker than the light one`() {
        val d = dark(glassOpacity = 1f).backdropScrim.last().alpha
        val l = light(glassOpacity = 1f).backdropScrim.last().alpha
        assertEquals(0.85f, d, 0.005f)
        assertEquals(0.79f, l, 0.005f)
        assertTrue(d > l)
    }

    @Test
    fun `featured wash is accent tinted and fades to transparent`() {
        val g = dark(tintStrength = 0f)
        assertEquals(0.20f, g.featured.first().alpha, 0.005f)
        assertEquals(0.06f, g.featured[1].alpha, 0.005f)
        assertEquals(0f, g.featured.last().alpha, 0.005f)
        assertEquals(ember.red, g.featured.first().red, 0.005f)
        assertEquals(ember.green, g.featured.first().green, 0.005f)
    }

    @Test
    fun `tint strength is clamped to 0 to 0_6`() {
        val none = dark(tintStrength = -2f).featured
        val zero = dark(tintStrength = 0f).featured
        assertEquals(zero.map { it.alpha }, none.map { it.alpha })

        val max = dark(tintStrength = 0.6f).featured
        val over = dark(tintStrength = 9f).featured
        assertEquals(max.map { it.alpha }, over.map { it.alpha })
        assertEquals(0.38f, max.first().alpha, 0.005f)
        assertEquals(0.096f, max[1].alpha, 0.005f)
    }

    @Test
    fun `featured wash stays subtle for every tint strength`() {
        for (tint in listOf(0f, 0.1f, 0.28f, 0.5f, 0.6f, 1f)) {
            val first = dark(tintStrength = tint).featured.first()
            assertTrue("tint $tint too opaque", first.alpha in 0.20f..0.395f)
        }
    }

    @Test
    fun `a different accent recolours every derived gradient`() {
        val teal = Color(0xFF2FB7A6)
        val g = dark(primary = teal)
        assertEquals(teal, g.primary[1])
        assertEquals(teal, g.focus.first())
        assertEquals(teal.green, g.featured.first().green, 0.005f)
        assertFalse(g.primary[0].green == dark().primary[0].green)
    }
}
