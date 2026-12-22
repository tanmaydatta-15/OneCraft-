package com.materialkolor.ktx

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import com.materialkolor.hct.Hct
import com.materialkolor.quantize.QuantizerCelebi

fun ImageBitmap.themeColorOrNull(): Color? = runCatching {
    val bmp = asAndroidBitmap()
    val w = bmp.width.coerceAtLeast(1)
    val h = bmp.height.coerceAtLeast(1)
    val pixels = IntArray(w * h)
    bmp.getPixels(pixels, 0, w, 0, 0, w, h)
    val counts = QuantizerCelebi.quantize(pixels, 16)
    val total = counts.values.sum().toFloat().coerceAtLeast(1f)
    counts.entries
        .map { Hct.fromInt(it.key) to (it.value / total) }
        .filter { (hct, _) -> hct.tone in 12.0..92.0 }
        .maxByOrNull { (hct, share) -> share * (1f + hct.chroma.toFloat() / 20f) }
        ?.first
        ?.let { Color(it.toInt()) }
}.getOrNull()
