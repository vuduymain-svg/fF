package com.example.engine

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.roundToInt
import kotlin.math.sqrt

object ScreenColorMatcher {

    fun sampleAverageColor(
        bitmap: Bitmap,
        xNorm: Float,
        yNorm: Float,
        patchRadius: Int = 2
    ): Int? {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return null
        val cx = (xNorm.coerceIn(0f, 1f) * (bitmap.width - 1)).roundToInt()
        val cy = (yNorm.coerceIn(0f, 1f) * (bitmap.height - 1)).roundToInt()

        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var count = 0

        val minX = (cx - patchRadius).coerceAtLeast(0)
        val maxX = (cx + patchRadius).coerceAtMost(bitmap.width - 1)
        val minY = (cy - patchRadius).coerceAtLeast(0)
        val maxY = (cy + patchRadius).coerceAtMost(bitmap.height - 1)

        for (y in minY..maxY) {
            for (x in minX..maxX) {
                val pixel = bitmap.getPixel(x, y)
                sumR += Color.red(pixel)
                sumG += Color.green(pixel)
                sumB += Color.blue(pixel)
                count++
            }
        }
        if (count == 0) return null
        return Color.rgb(
            (sumR / count).toInt(),
            (sumG / count).toInt(),
            (sumB / count).toInt()
        )
    }

    /**
     * Normalized Euclidean RGB distance mapped to 0..255 scale so tolerance values
     * (e.g., 30..65) feel intuitive to calibrate.
     */
    fun colorDistance(colorA: Int, colorB: Int): Int {
        val dr = Color.red(colorA) - Color.red(colorB)
        val dg = Color.green(colorA) - Color.green(colorB)
        val db = Color.blue(colorA) - Color.blue(colorB)
        val raw = sqrt((dr * dr + dg * dg + db * db).toDouble())
        // Max RGB Euclidean distance is sqrt(255^2 * 3) ~= 441.67
        return ((raw / 441.673) * 255.0).roundToInt().coerceIn(0, 255)
    }

    fun matchConfidencePercent(distance: Int): Int {
        return (100 - ((distance / 255.0) * 100.0)).roundToInt().coerceIn(0, 100)
    }

    fun toHexString(colorInt: Int): String {
        return String.format("#%06X", 0xFFFFFF and colorInt)
    }
}
