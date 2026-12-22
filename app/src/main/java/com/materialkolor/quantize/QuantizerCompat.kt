package com.materialkolor.quantize

/**
 * Lightweight color quantizer bucketing ARGB pixels into 5-bit-per-channel bins.
 */
object QuantizerCelebi {
    fun quantize(pixels: IntArray, maxColors: Int): Map<Int, Int> {
        if (pixels.isEmpty() || maxColors <= 0) return emptyMap()
        val bins = HashMap<Int, Int>()
        val step = (pixels.size / 4096).coerceAtLeast(1)
        var i = 0
        while (i < pixels.size) {
            val p = pixels[i]
            val a = p ushr 24
            if (a >= 128) {
                val r = ((p shr 16) and 0xF8)
                val g = ((p shr 8) and 0xF8)
                val b = (p and 0xF8)
                val key = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                bins[key] = (bins[key] ?: 0) + 1
            }
            i += step
        }
        return bins.entries
            .sortedByDescending { it.value }
            .take(maxColors)
            .associate { it.key to it.value }
    }
}
