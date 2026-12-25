package app.anibasic.android.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppShapesTest {

    @Test
    fun `global radius scale matches the Gilded Night spec`() {
        assertEquals(6.dp, AniRadius.tiny)
        assertEquals(10.dp, AniRadius.compact)
        assertEquals(12.dp, AniRadius.control)
        assertEquals(16.dp, AniRadius.card)
        assertEquals(20.dp, AniRadius.featured)
        assertEquals(24.dp, AniRadius.panel)
        assertEquals(24.dp, AniRadius.sheet)
        assertEquals(28.dp, AniRadius.dock)
    }

    @Test
    fun `card radius preference is clamped to the 16 to 24 band`() {
        assertEquals(16, AppShapes.cardRadiusDp(0))
        assertEquals(16, AppShapes.cardRadiusDp(-8))
        assertEquals(16, AppShapes.cardRadiusDp(12))
        assertEquals(16, AppShapes.cardRadiusDp(15))
        assertEquals(16, AppShapes.cardRadiusDp(16))
        assertEquals(20, AppShapes.cardRadiusDp(20))
        assertEquals(24, AppShapes.cardRadiusDp(24))
        assertEquals(24, AppShapes.cardRadiusDp(25))
        assertEquals(24, AppShapes.cardRadiusDp(100))
    }

    @Test
    fun `card radius clamp is idempotent`() {
        for (r in -50..50) {
            val once = AppShapes.cardRadiusDp(r)
            assertEquals(once, AppShapes.cardRadiusDp(once))
            assertTrue(once in 16..24)
        }
    }

    @Test
    fun `AppShapes maps the fixed roles to the global radius tokens`() {
        val shapes = AppShapes.from(20)
        assertEquals(RoundedCornerShape(AniRadius.compact), shapes.extraSmall)
        assertEquals(RoundedCornerShape(AniRadius.control), shapes.small)
        assertEquals(RoundedCornerShape(AniRadius.panel), shapes.large)
        assertEquals(RoundedCornerShape(AniRadius.sheet), shapes.extraLarge)
        assertEquals(RoundedCornerShape(20.dp), shapes.medium)
    }

    @Test
    fun `AppShapes medium follows the clamped card radius preference`() {
        assertEquals(RoundedCornerShape(16.dp), AppShapes.from(8).medium)
        assertEquals(RoundedCornerShape(18.dp), AppShapes.from(18).medium)
        assertEquals(RoundedCornerShape(24.dp), AppShapes.from(40).medium)
    }

    @Test
    fun `AppShapes leaves the non-card roles unchanged when the card radius changes`() {
        val a = AppShapes.from(16)
        val b = AppShapes.from(24)
        assertEquals(a.extraSmall, b.extraSmall)
        assertEquals(a.small, b.small)
        assertEquals(a.large, b.large)
        assertEquals(a.extraLarge, b.extraLarge)
        assertTrue(a.medium != b.medium)
    }

    @Test
    fun `default AniBasicShapes uses the 16dp card token and the shared role tokens`() {
        assertEquals(RoundedCornerShape(AniRadius.compact), AniBasicShapes.extraSmall)
        assertEquals(RoundedCornerShape(AniRadius.control), AniBasicShapes.small)
        assertEquals(RoundedCornerShape(AniRadius.card), AniBasicShapes.medium)
        assertEquals(RoundedCornerShape(AniRadius.panel), AniBasicShapes.large)
        assertEquals(RoundedCornerShape(AniRadius.sheet), AniBasicShapes.extraLarge)
        assertEquals(RoundedCornerShape(16.dp), AniBasicShapes.medium)
    }

    @Test
    fun `pill stays fully rounded and the dock uses the 28dp dock token`() {
        assertEquals(RoundedCornerShape(percent = 50), AniShapes.pill)
        assertEquals(RoundedCornerShape(28.dp), AniShapes.nav)
        assertEquals(RoundedCornerShape(AniRadius.dock), AniShapes.nav)
        assertEquals(RoundedCornerShape(AniRadius.featured), AniShapes.featured)
    }

    @Test
    fun `sheet shape rounds only the 24dp top corners`() {
        assertEquals(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), AniShapes.sheet)
        assertEquals(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 0.dp, bottomStart = 0.dp), AniShapes.sheet)
    }
}
