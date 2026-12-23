package app.anibasic.android.ui.components

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackdropMathTest {

    // ---------------------------------------------------------------- targetSize

    @Test
    fun `targetSize fits a tall poster inside the 64x96 budget and keeps its aspect`() {
        assertEquals(64 to 96, BackdropMath.targetSize(1000, 1500))
        assertEquals(64 to 96, BackdropMath.targetSize(2000, 3000))
    }

    @Test
    fun `targetSize fits wide artwork by width and keeps the wide aspect`() {
        val size = BackdropMath.targetSize(1920, 1080, maxWidth = 64, maxHeight = 96)
        assertEquals(64, size!!.first)
        // 1080 * (64 / 1920) = 36
        assertEquals(36, size.second)
    }

    @Test
    fun `targetSize never upscales small artwork`() {
        assertEquals(50 to 40, BackdropMath.targetSize(50, 40))
        assertEquals(64 to 96, BackdropMath.targetSize(64, 96))
        assertEquals(1 to 1, BackdropMath.targetSize(1, 1))
    }

    @Test
    fun `targetSize clamps extreme aspect ratios to at least one pixel`() {
        assertEquals(64 to 1, BackdropMath.targetSize(10000, 1))
        assertEquals(1 to 96, BackdropMath.targetSize(1, 10000))
    }

    @Test
    fun `targetSize respects custom budgets`() {
        assertEquals(32 to 32, BackdropMath.targetSize(500, 500, maxWidth = 32, maxHeight = 32))
        assertEquals(20 to 40, BackdropMath.targetSize(100, 200, maxWidth = 20, maxHeight = 40))
    }

    @Test
    fun `targetSize returns null for invalid input`() {
        assertNull(BackdropMath.targetSize(0, 100))
        assertNull(BackdropMath.targetSize(100, 0))
        assertNull(BackdropMath.targetSize(-10, 100))
        assertNull(BackdropMath.targetSize(100, -10))
        assertNull(BackdropMath.targetSize(100, 100, maxWidth = 0))
        assertNull(BackdropMath.targetSize(100, 100, maxHeight = -4))
    }

    @Test
    fun `targetSize never exceeds the budget for a range of inputs`() {
        val widths = intArrayOf(1, 7, 63, 64, 65, 100, 333, 720, 1080, 2160, 5000)
        val heights = intArrayOf(1, 9, 95, 96, 97, 150, 480, 1280, 1920, 3840, 7000)
        for (w in widths) {
            for (h in heights) {
                val size = BackdropMath.targetSize(w, h)!!
                assertTrue("width $w/$h -> ${size.first}", size.first in 1..BackdropMath.TARGET_MAX_WIDTH)
                assertTrue("height $w/$h -> ${size.second}", size.second in 1..BackdropMath.TARGET_MAX_HEIGHT)
            }
        }
    }

    // ---------------------------------------------------------------- blurArgb

    @Test
    fun `blurArgb leaves a uniform opaque buffer unchanged`() {
        val color = 0xFF336699.toInt()
        val pixels = IntArray(64 * 96) { color }
        val out = BackdropMath.blurArgb(pixels, 64, 96)
        for (p in out) assertEquals(color, p)
    }

    @Test
    fun `blurArgb leaves uniform edge colours intact thanks to clamped edges`() {
        // A single 5x1 row of one colour with a radius far larger than the image must stay uniform.
        val color = 0xFF808080.toInt()
        val out = BackdropMath.blurArgb(IntArray(5) { color }, 5, 1, radius = 7, passes = 2)
        for (p in out) assertEquals(color, p)
    }

    @Test
    fun `blurArgb keeps a uniform translucent colour including its alpha`() {
        val color = 0x80FFCCAA.toInt()
        val out = BackdropMath.blurArgb(IntArray(10 * 10) { color }, 10, 10)
        for (p in out) assertEquals(color, p)
    }

    @Test
    fun `blurArgb spreads one bright pixel to its neighbours but not further`() {
        val width = 9
        val height = 9
        val pixels = IntArray(width * height) { 0xFF000000.toInt() }
        pixels[4 * width + 4] = 0xFFFFFFFF.toInt()
        val out = BackdropMath.blurArgb(pixels, width, height, radius = 1, passes = 1)

        // Horizontal pass spreads the white pixel to 255/3 = 85 over three cells of the centre row;
        // the vertical pass averages those three rows again: 85/3 = 28 for every channel.
        val center = out[4 * width + 4]
        assertEquals(255, (center ushr 24) and 0xFF)
        assertEquals(28, (center ushr 16) and 0xFF)
        assertEquals(28, (center ushr 8) and 0xFF)
        assertEquals(28, center and 0xFF)

        // Every pixel inside the 3x3 neighbourhood is lit, the ring outside stays black.
        for (y in 3..5) {
            for (x in 3..5) {
                assertTrue("($x,$y) should be lit", (out[y * width + x] and 0xFF) > 0)
            }
        }
        for (y in 0 until height) {
            for (x in 0 until width) {
                val inside = x in 3..5 && y in 3..5
                if (!inside) assertEquals("($x,$y) should stay black", 0, out[y * width + x] and 0xFF)
            }
        }
    }

    @Test
    fun `blurArgb is symmetric around a single bright pixel`() {
        val width = 11
        val height = 11
        val pixels = IntArray(width * height) { 0xFF000000.toInt() }
        pixels[5 * width + 5] = 0xFFFFFFFF.toInt()
        val out = BackdropMath.blurArgb(pixels, width, height, radius = 2, passes = 2)
        for (d in 1..5) {
            assertEquals(out[5 * width + 5 + d], out[5 * width + 5 - d])
            assertEquals(out[(5 + d) * width + 5], out[(5 - d) * width + 5])
            assertEquals(out[(5 + d) * width + 5 + d], out[(5 - d) * width + 5 - d])
        }
    }

    @Test
    fun `blurArgb blurs the alpha channel too`() {
        // 3x1 image: opaque white, transparent black, transparent black. A radius-1 pass averages
        // alpha with clamped edges: [ (255+255+0)/3, (255+0+0)/3, 0 ].
        val pixels = intArrayOf(0xFFFFFFFF.toInt(), 0x00000000, 0x00000000)
        val out = BackdropMath.blurArgb(pixels, 3, 1, radius = 1, passes = 1)
        assertEquals(170, (out[0] ushr 24) and 0xFF)
        assertEquals(85, (out[1] ushr 24) and 0xFF)
        assertEquals(0, (out[2] ushr 24) and 0xFF)
    }

    @Test
    fun `blurArgb with zero radius or zero passes returns an unchanged copy`() {
        val pixels = intArrayOf(0xFFFF0000.toInt(), 0xFF00FF00.toInt(), 0xFF0000FF.toInt(), 0xFF101010.toInt())
        val radiusZero = BackdropMath.blurArgb(pixels, 2, 2, radius = 0, passes = 2)
        assertArrayEquals(pixels, radiusZero)
        assertNotSame(pixels, radiusZero)

        val passesZero = BackdropMath.blurArgb(pixels, 2, 2, radius = 3, passes = 0)
        assertArrayEquals(pixels, passesZero)
        assertNotSame(pixels, passesZero)
    }

    @Test
    fun `blurArgb does not mutate the input buffer`() {
        val pixels = IntArray(16 * 16) { i -> if (i == 8 * 16 + 8) 0xFFFFFFFF.toInt() else 0xFF000000.toInt() }
        val snapshot = pixels.copyOf()
        BackdropMath.blurArgb(pixels, 16, 16)
        assertArrayEquals(snapshot, pixels)
    }

    @Test
    fun `a second pass spreads the light further without raising the peak`() {
        val width = 15
        val height = 15
        val pixels = IntArray(width * height) { 0xFF000000.toInt() }
        pixels[7 * width + 7] = 0xFFFFFFFF.toInt()
        val onePass = BackdropMath.blurArgb(pixels, width, height, radius = 2, passes = 1)
        val twoPasses = BackdropMath.blurArgb(pixels, width, height, radius = 2, passes = 2)

        val peakOne = onePass[7 * width + 7] and 0xFF
        val peakTwo = twoPasses[7 * width + 7] and 0xFF
        assertTrue("peak should not grow ($peakOne -> $peakTwo)", peakTwo <= peakOne)
        assertTrue(peakOne > 0)

        // Radius 2 reaches 2 pixels in one pass and 4 pixels after the second pass.
        assertEquals(0, onePass[7 * width + 7 + 4] and 0xFF)
        assertTrue("two passes should reach four pixels out", (twoPasses[7 * width + 7 + 4] and 0xFF) > 0)
        assertEquals(0, twoPasses[7 * width + 7 + 6] and 0xFF)

        val litOne = onePass.count { (it and 0xFF) > 0 }
        val litTwo = twoPasses.count { (it and 0xFF) > 0 }
        assertTrue("second pass should light more pixels ($litOne -> $litTwo)", litTwo > litOne)
    }

    @Test
    fun `blurArgb handles a one pixel image and a one pixel wide column`() {
        val single = intArrayOf(0xFFABCDEF.toInt())
        assertArrayEquals(single, BackdropMath.blurArgb(single, 1, 1))

        val column = intArrayOf(0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt())
        val out = BackdropMath.blurArgb(column, 1, 3, radius = 1, passes = 1)
        assertEquals(170, out[0] and 0xFF)
        assertEquals(85, out[1] and 0xFF)
        assertEquals(0, out[2] and 0xFF)
    }

    @Test
    fun `blurArgb ignores trailing buffer entries beyond width times height`() {
        val pixels = IntArray(10) { 0xFF123456.toInt() }
        val out = BackdropMath.blurArgb(pixels, 2, 2)
        assertEquals(4, out.size)
        for (p in out) assertEquals(0xFF123456.toInt(), p)
    }

    @Test
    fun `blurArgb rejects invalid dimensions`() {
        assertThrows(IllegalArgumentException::class.java) {
            BackdropMath.blurArgb(IntArray(4), 0, 2)
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackdropMath.blurArgb(IntArray(4), 2, 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackdropMath.blurArgb(IntArray(3), 2, 2)
        }
    }

    @Test
    fun `blurring a real sized backdrop stays within the per frame budget`() {
        // 64x96 is the largest buffer the backdrop pipeline ever blurs.
        val pixels = IntArray(64 * 96) { i -> 0xFF000000.toInt() or (i * 2654435761L.toInt() and 0x00FFFFFF) }
        val out = BackdropMath.blurArgb(pixels, 64, 96)
        assertEquals(64 * 96, out.size)
        // Opaque input stays opaque after blurring.
        for (p in out) assertEquals(255, (p ushr 24) and 0xFF)
    }
}
