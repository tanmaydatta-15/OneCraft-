/*
 * OneCraft — Dynamic Cover-Art Color Extraction (OpenTune Engine)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Extracts vibrant, dominant, and tonal surface colors from album artwork and seeds Material 3 ColorSchemes.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import coil.Coil
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class ArtworkPaletteColors(
    val vibrant: Color,
    val dominant: Color,
    val deepBackdrop: Color,
    val surfaceTint: Color,
    val onAccent: Color
) {
    companion object {
        fun default(accent: Color = OpenTuneIndigo): ArtworkPaletteColors {
            val darkDom = Color(
                red = (accent.red * 0.36f).coerceIn(0.05f, 0.28f),
                green = (accent.green * 0.32f).coerceIn(0.04f, 0.24f),
                blue = (accent.blue * 0.38f).coerceIn(0.06f, 0.30f),
                alpha = 1f
            )
            val deep = Color(
                red = (accent.red * 0.14f).coerceIn(0.03f, 0.12f),
                green = (accent.green * 0.12f).coerceIn(0.03f, 0.10f),
                blue = (accent.blue * 0.16f).coerceIn(0.04f, 0.14f),
                alpha = 1f
            )
            return ArtworkPaletteColors(
                vibrant = accent,
                dominant = darkDom,
                deepBackdrop = deep,
                surfaceTint = accent.copy(alpha = 0.16f),
                onAccent = if (accent.luminance() > 0.52f) Color(0xFF111114) else Color.White
            )
        }
    }
}

private object ArtworkPaletteCache {
    private val cache = LruCache<String, ArtworkPaletteColors>(96)

    fun get(key: String): ArtworkPaletteColors? = cache.get(key)
    fun put(key: String, value: ArtworkPaletteColors) {
        cache.put(key, value)
    }
}

/**
 * Extracts vibrantSwatch and dominantSwatch asynchronously via Coil + AndroidX Palette
 * on [Dispatchers.Default] with smooth 450ms [animateColorAsState] transitions.
 */
@Composable
fun rememberArtworkPalette(
    artworkUri: String?,
    artworkResId: Int?,
    fallbackAccent: Color = OpenTuneIndigo
): ArtworkPaletteColors {
    val context = LocalContext.current
    val cacheKey = remember(artworkUri, artworkResId) {
        when {
            !artworkUri.isNullOrBlank() -> "uri:$artworkUri"
            artworkResId != null && artworkResId != 0 -> "res:$artworkResId"
            else -> ""
        }
    }

    var targetPalette by remember(fallbackAccent) {
        mutableStateOf(
            if (cacheKey.isNotEmpty()) {
                ArtworkPaletteCache.get(cacheKey) ?: ArtworkPaletteColors.default(fallbackAccent)
            } else {
                ArtworkPaletteColors.default(fallbackAccent)
            }
        )
    }

    LaunchedEffect(cacheKey, fallbackAccent) {
        if (cacheKey.isEmpty()) {
            targetPalette = ArtworkPaletteColors.default(fallbackAccent)
            return@LaunchedEffect
        }
        ArtworkPaletteCache.get(cacheKey)?.let { cached ->
            targetPalette = cached
            return@LaunchedEffect
        }
        val extracted = extractPaletteForArtwork(
            context = context,
            artworkUri = artworkUri,
            artworkResId = artworkResId,
            fallbackAccent = fallbackAccent
        )
        ArtworkPaletteCache.put(cacheKey, extracted)
        targetPalette = extracted
    }

    val animSpec = remember { tween<Color>(durationMillis = 450) }
    val vibrant by animateColorAsState(targetPalette.vibrant, animSpec, label = "palette_vibrant")
    val dominant by animateColorAsState(targetPalette.dominant, animSpec, label = "palette_dominant")
    val deepBackdrop by animateColorAsState(targetPalette.deepBackdrop, animSpec, label = "palette_deep")
    val surfaceTint by animateColorAsState(targetPalette.surfaceTint, animSpec, label = "palette_tint")
    val onAccent by animateColorAsState(targetPalette.onAccent, animSpec, label = "palette_on_accent")

    return ArtworkPaletteColors(
        vibrant = vibrant,
        dominant = dominant,
        deepBackdrop = deepBackdrop,
        surfaceTint = surfaceTint,
        onAccent = onAccent
    )
}

/**
 * Generates an OpenTune-tuned M3 ColorScheme seeded from either a user-selected accent swatch or
 * the active track's extracted cover-art hue.
 */
fun ColorScheme.withOpenTuneAccentSeed(
    seedColor: Color,
    darkTheme: Boolean
): ColorScheme {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seedColor.toArgb(), hsl)
    val sat = hsl[1]

    // Handle near-achromatic monochrome seed cleanly
    if (sat < 0.08f) {
        return if (darkTheme) {
            copy(
                primary = Color.White,
                onPrimary = Color(0xFF111114),
                primaryContainer = Color(0xFF2B2B33),
                onPrimaryContainer = Color.White
            )
        } else {
            copy(
                primary = Color(0xFF111827),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFE5E7EB),
                onPrimaryContainer = Color(0xFF111827)
            )
        }
    }

    val primaryHsl = floatArrayOf(
        hsl[0],
        sat.coerceIn(0.45f, 0.88f),
        if (darkTheme) 0.68f else 0.46f
    )
    val containerHsl = floatArrayOf(
        hsl[0],
        (sat * 0.65f).coerceIn(0.28f, 0.65f),
        if (darkTheme) 0.24f else 0.90f
    )
    val onContainerHsl = floatArrayOf(
        hsl[0],
        (sat * 0.72f).coerceIn(0.35f, 0.75f),
        if (darkTheme) 0.92f else 0.16f
    )

    val primary = Color(ColorUtils.HSLToColor(primaryHsl))
    val onPrimary = if (primary.luminance() > 0.54f) Color(0xFF0E1016) else Color.White
    val primaryContainer = Color(ColorUtils.HSLToColor(containerHsl))
    val onPrimaryContainer = Color(ColorUtils.HSLToColor(onContainerHsl))

    return copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = primaryContainer
    )
}

private suspend fun extractPaletteForArtwork(
    context: Context,
    artworkUri: String?,
    artworkResId: Int?,
    fallbackAccent: Color
): ArtworkPaletteColors = withContext(Dispatchers.IO) {
    val bitmap = loadPaletteBitmap(context, artworkUri, artworkResId)
        ?: return@withContext ArtworkPaletteColors.default(fallbackAccent)
    if (bitmap.isRecycled || bitmap.width < 1 || bitmap.height < 1) {
        return@withContext ArtworkPaletteColors.default(fallbackAccent)
    }

    try {
        val palette = Palette.from(bitmap)
            .maximumColorCount(16)
            .resizeBitmapArea(64 * 64)
            .generate()

        val rawVibrant = palette.vibrantSwatch?.rgb
            ?: palette.lightVibrantSwatch?.rgb
            ?: palette.mutedSwatch?.rgb
        val rawDominant = palette.dominantSwatch?.rgb
            ?: palette.darkVibrantSwatch?.rgb
            ?: palette.darkMutedSwatch?.rgb

        val hsl = FloatArray(3)
        val chosenVibrant = if (rawVibrant != null) {
            ColorUtils.colorToHSL(rawVibrant, hsl)
            hsl[1] = hsl[1].coerceIn(0.42f, 0.92f)
            hsl[2] = hsl[2].coerceIn(0.48f, 0.68f)
            Color(ColorUtils.HSLToColor(hsl))
        } else {
            fallbackAccent
        }

        val chosenDominant = if (rawDominant != null) {
            ColorUtils.colorToHSL(rawDominant, hsl)
            hsl[1] = hsl[1].coerceIn(0.24f, 0.72f)
            hsl[2] = hsl[2].coerceIn(0.14f, 0.28f)
            Color(ColorUtils.HSLToColor(hsl))
        } else {
            ArtworkPaletteColors.default(fallbackAccent).dominant
        }

        val deepBackdrop = if (rawDominant != null) {
            ColorUtils.colorToHSL(rawDominant, hsl)
            hsl[1] = hsl[1].coerceIn(0.18f, 0.58f)
            hsl[2] = hsl[2].coerceIn(0.06f, 0.12f)
            Color(ColorUtils.HSLToColor(hsl))
        } else {
            Color(0xFF0A0A0E)
        }

        val onAccent = if (chosenVibrant.luminance() > 0.52f) Color(0xFF101014) else Color.White

        ArtworkPaletteColors(
            vibrant = chosenVibrant,
            dominant = chosenDominant,
            deepBackdrop = deepBackdrop,
            surfaceTint = chosenVibrant.copy(alpha = 0.18f),
            onAccent = onAccent
        )
    } catch (_: Throwable) {
        ArtworkPaletteColors.default(fallbackAccent)
    }
}

private suspend fun loadPaletteBitmap(
    context: Context,
    artworkUri: String?,
    artworkResId: Int?
): Bitmap? {
    if (!artworkUri.isNullOrBlank()) {
        val request = ImageRequest.Builder(context)
            .data(artworkUri)
            .size(96, 96)
            .allowHardware(false)
            .build()
        val result = runCatching { Coil.imageLoader(context).execute(request) }.getOrNull()
        val drawable = (result as? SuccessResult)?.drawable
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
    }
    if (artworkResId != null && artworkResId != 0) {
        val opts = BitmapFactory.Options().apply {
            inSampleSize = 4
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return runCatching {
            BitmapFactory.decodeResource(context.resources, artworkResId, opts)
        }.getOrNull()
    }
    return null
}
