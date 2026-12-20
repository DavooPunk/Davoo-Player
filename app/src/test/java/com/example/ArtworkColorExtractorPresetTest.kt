package com.example

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.example.ui.theme.ArtworkColorExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArtworkColorExtractorPresetTest {

    private fun makeBitmap(
        width: Int = 100,
        height: Int = 100,
        baseColor: Int,
        rects: List<Pair<IntArray, Int>> = emptyList()
    ): Bitmap {
        val pixels = IntArray(width * height) { baseColor }
        for ((bounds, color) in rects) {
            val (left, top, right, bottom) = bounds
            for (y in top until bottom) {
                val rowOffset = y * width
                for (x in left until right) {
                    pixels[rowOffset + x] = color
                }
            }
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    @Test
    fun `pure black artwork returns dark neutral charcoal gradient`() {
        val bitmap = makeBitmap(baseColor = android.graphics.Color.BLACK)

        val result = ArtworkColorExtractor.computeDominantColorsFromBitmap(
            bitmap = bitmap,
            fallbackAccent = Color(0xFFFA243C)
        )
        bitmap.recycle()

        assertEquals(0xFF16161A.toInt(), result.gradientTopColor.toArgb())
        assertEquals(0xFF0B0B0E.toInt(), result.gradientMidColor.toArgb())
        assertEquals(0xFF050507.toInt(), result.gradientBottomColor.toArgb())
        assertEquals(0xFF222226.toInt(), result.vibrantCardColor.toArgb())
    }

    @Test
    fun `pure white artwork returns light neutral slate gradient with dark base for contrast`() {
        val bitmap = makeBitmap(baseColor = android.graphics.Color.WHITE)

        val result = ArtworkColorExtractor.computeDominantColorsFromBitmap(
            bitmap = bitmap,
            fallbackAccent = Color(0xFFFA243C)
        )
        bitmap.recycle()

        assertEquals(0xFF4C5057.toInt(), result.gradientTopColor.toArgb())
        assertEquals(0xFF2E3137.toInt(), result.gradientMidColor.toArgb())
        assertEquals(0xFF1B1D21.toInt(), result.gradientBottomColor.toArgb())
        assertEquals(0xFF3A3E45.toInt(), result.vibrantCardColor.toArgb())
    }

    @Test
    fun `balanced black and white artwork returns neutral graphite gradient`() {
        val bitmap = makeBitmap(
            baseColor = android.graphics.Color.BLACK,
            rects = listOf(intArrayOf(0, 0, 50, 100) to android.graphics.Color.WHITE)
        )

        val result = ArtworkColorExtractor.computeDominantColorsFromBitmap(
            bitmap = bitmap,
            fallbackAccent = Color(0xFFFA243C)
        )
        bitmap.recycle()

        assertEquals(0xFF2A2A30.toInt(), result.gradientTopColor.toArgb())
        assertEquals(0xFF18181C.toInt(), result.gradientMidColor.toArgb())
        assertEquals(0xFF0D0D10.toInt(), result.gradientBottomColor.toArgb())
        assertEquals(0xFF2C2C31.toInt(), result.vibrantCardColor.toArgb())
    }

    @Test
    fun `colorful subject on black background extracts chromatic gradient instead of gray`() {
        // Simulates covers like Paramore: predominantly pure black background with vibrant
        // orange and blue subject patches representing >12% of non-black pixels.
        val orange = android.graphics.Color.rgb(245, 118, 28)
        val blue = android.graphics.Color.rgb(32, 112, 232)
        val bitmap = makeBitmap(
            baseColor = android.graphics.Color.BLACK,
            rects = listOf(
                intArrayOf(30, 25, 68, 62) to orange,
                intArrayOf(38, 62, 62, 84) to blue
            )
        )

        val result = ArtworkColorExtractor.computeDominantColorsFromBitmap(
            bitmap = bitmap,
            fallbackAccent = Color(0xFFFA243C)
        )
        bitmap.recycle()

        val topHsl = FloatArray(3)
        val midHsl = FloatArray(3)
        ColorUtils.colorToHSL(result.gradientTopColor.toArgb(), topHsl)
        ColorUtils.colorToHSL(result.gradientMidColor.toArgb(), midHsl)

        assertTrue(
            "Expected chromatic top gradient saturation >= 0.45f, got ${topHsl[1]} (color=${Integer.toHexString(result.gradientTopColor.toArgb())})",
            topHsl[1] >= 0.45f
        )
        assertTrue(
            "Expected chromatic mid gradient saturation >= 0.30f, got ${midHsl[1]} (color=${Integer.toHexString(result.gradientMidColor.toArgb())})",
            midHsl[1] >= 0.30f
        )
    }
}
