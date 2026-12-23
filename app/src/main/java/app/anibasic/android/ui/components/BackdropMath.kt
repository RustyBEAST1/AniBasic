package app.anibasic.android.ui.components

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure-Kotlin downsampling and box-blur math for the blurred cinematic backdrop.
 *
 * The backdrop is never blurred at screen resolution: artwork is decoded at a tiny target size
 * (at most [TARGET_MAX_WIDTH] x [TARGET_MAX_HEIGHT]), blurred once with [BLUR_PASSES] separable
 * box-blur passes on a background thread, cached, and then stretched behind the UI where the
 * upscaling itself adds to the softness. Kept free of Android types so it can be unit tested on
 * the JVM.
 */
object BackdropMath {
    const val TARGET_MAX_WIDTH = 64
    const val TARGET_MAX_HEIGHT = 96
    const val BLUR_RADIUS = 7
    const val BLUR_PASSES = 2

    /**
     * Downsampled source size before blurring: preserves the source aspect ratio, never upscales,
     * and keeps the result within [maxWidth] x [maxHeight]. Returns null for invalid input.
     */
    fun targetSize(
        srcWidth: Int,
        srcHeight: Int,
        maxWidth: Int = TARGET_MAX_WIDTH,
        maxHeight: Int = TARGET_MAX_HEIGHT,
    ): Pair<Int, Int>? {
        if (srcWidth <= 0 || srcHeight <= 0 || maxWidth <= 0 || maxHeight <= 0) return null
        val scale = min(1f, min(maxWidth.toFloat() / srcWidth, maxHeight.toFloat() / srcHeight))
        val width = max(1, (srcWidth * scale).roundToInt())
        val height = max(1, (srcHeight * scale).roundToInt())
        return width to height
    }

    /**
     * Blurs an ARGB pixel buffer with repeated separable box blur (two passes approximate a
     * Gaussian). Edge pixels are repeated (clamped) so borders do not darken. The alpha channel
     * is blurred as well, which keeps the colour field soft even for transparent artwork.
     */
    fun blurArgb(
        pixels: IntArray,
        width: Int,
        height: Int,
        radius: Int = BLUR_RADIUS,
        passes: Int = BLUR_PASSES,
    ): IntArray {
        require(width > 0 && height > 0 && pixels.size >= width * height) {
            "pixel buffer smaller than $width x $height"
        }
        if (radius <= 0 || passes <= 0) return pixels.copyOf(width * height)
        val radiusX = radius.coerceAtMost((width - 1).coerceAtLeast(0))
        val radiusY = radius.coerceAtMost((height - 1).coerceAtLeast(0))
        if (radiusX == 0 && radiusY == 0) return pixels.copyOf(width * height)

        var current = pixels.copyOf(width * height)
        val scratch = IntArray(width * height)
        repeat(passes) {
            if (radiusX > 0) {
                boxBlurHorizontal(current, scratch, width, height, radiusX)
            } else {
                System.arraycopy(current, 0, scratch, 0, current.size)
            }
            if (radiusY > 0) {
                boxBlurVertical(scratch, current, width, height, radiusY)
            } else {
                System.arraycopy(scratch, 0, current, 0, scratch.size)
            }
        }
        return current
    }

    private fun boxBlurHorizontal(src: IntArray, dst: IntArray, width: Int, height: Int, radius: Int) {
        val window = radius * 2 + 1
        val last = width - 1
        for (y in 0 until height) {
            val row = y * width
            var a = 0
            var r = 0
            var g = 0
            var b = 0
            for (i in -radius..radius) {
                val p = src[row + i.coerceIn(0, last)]
                a += (p ushr 24) and 0xFF
                r += (p ushr 16) and 0xFF
                g += (p ushr 8) and 0xFF
                b += p and 0xFF
            }
            for (x in 0 until width) {
                dst[row + x] = ((a / window) shl 24) or
                    ((r / window) shl 16) or
                    ((g / window) shl 8) or
                    (b / window)
                val out = src[row + (x - radius).coerceIn(0, last)]
                val inc = src[row + (x + radius + 1).coerceIn(0, last)]
                a += ((inc ushr 24) and 0xFF) - ((out ushr 24) and 0xFF)
                r += ((inc ushr 16) and 0xFF) - ((out ushr 16) and 0xFF)
                g += ((inc ushr 8) and 0xFF) - ((out ushr 8) and 0xFF)
                b += (inc and 0xFF) - (out and 0xFF)
            }
        }
    }

    private fun boxBlurVertical(src: IntArray, dst: IntArray, width: Int, height: Int, radius: Int) {
        val window = radius * 2 + 1
        val last = height - 1
        for (x in 0 until width) {
            var a = 0
            var r = 0
            var g = 0
            var b = 0
            for (i in -radius..radius) {
                val p = src[i.coerceIn(0, last) * width + x]
                a += (p ushr 24) and 0xFF
                r += (p ushr 16) and 0xFF
                g += (p ushr 8) and 0xFF
                b += p and 0xFF
            }
            for (y in 0 until height) {
                dst[y * width + x] = ((a / window) shl 24) or
                    ((r / window) shl 16) or
                    ((g / window) shl 8) or
                    (b / window)
                val out = src[(y - radius).coerceIn(0, last) * width + x]
                val inc = src[(y + radius + 1).coerceIn(0, last) * width + x]
                a += ((inc ushr 24) and 0xFF) - ((out ushr 24) and 0xFF)
                r += ((inc ushr 16) and 0xFF) - ((out ushr 16) and 0xFF)
                g += ((inc ushr 8) and 0xFF) - ((out ushr 8) and 0xFF)
                b += (inc and 0xFF) - (out and 0xFF)
            }
        }
    }
}
