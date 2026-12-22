package com.materialkolor.hct

import kotlin.math.abs

/**
 * Lightweight HCT-compatible perceptual color model backed by Android Color HSV/luminance.
 */
class Hct private constructor(
    val hue: Double,
    val chroma: Double,
    val tone: Double,
    private val argb: Int,
) {
    fun toInt(): Int = argb

    companion object {
        fun fromInt(argb: Int): Hct {
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(argb, hsv)
            val r = android.graphics.Color.red(argb) / 255.0
            val g = android.graphics.Color.green(argb) / 255.0
            val b = android.graphics.Color.blue(argb) / 255.0
            val luma = (0.2126 * r + 0.7152 * g + 0.0722 * b) * 100.0
            val max = maxOf(r, g, b)
            val min = minOf(r, g, b)
            val chroma = (max - min) * 100.0
            return Hct(hsv[0].toDouble(), chroma, luma, argb)
        }

        fun from(hue: Double, chroma: Double, tone: Double): Hct {
            val normH = ((hue % 360.0) + 360.0) % 360.0
            val t = (tone / 100.0).coerceIn(0.0, 1.0)
            // Map chroma & tone smoothly into HSV saturation & value.
            val sat = (chroma / 100.0 * (1.0 - abs(t - 0.5) * 0.65)).coerceIn(0.0, 1.0)
            val value = (t * 0.88 + 0.12 * (1.0 - sat * 0.25)).coerceIn(0.0, 1.0)
            val argb = android.graphics.Color.HSVToColor(floatArrayOf(normH.toFloat(), sat.toFloat(), value.toFloat()))
            return Hct(normH, chroma, tone, argb)
        }
    }
}
