/*
 * OneCraft — Lightweight MaterialKolor Compatibility Shim (Pure Compose / zero extra dependency)
 * Provides PaletteStyle, Hct, QuantizerCelebi, themeColorOrNull, and rememberDynamicColorScheme
 * matching the exact com.materialkolor API used by OpenTune's Theme.kt, Expressive.kt, and ArtworkColors.kt.
 */
package com.materialkolor

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.hct.Hct

enum class PaletteStyle {
    TonalSpot,
    Neutral,
    Vibrant,
    Expressive,
    Rainbow,
    FruitSalad,
    Monochrome,
    Fidelity,
    Content,
}

@Composable
fun rememberDynamicColorScheme(
    seedColor: Color,
    isDark: Boolean,
    isAmoled: Boolean = false,
    style: PaletteStyle = PaletteStyle.TonalSpot,
): ColorScheme = remember(seedColor, isDark, isAmoled, style) {
    val hct = Hct.fromInt(seedColor.toArgb())
    val hue = hct.hue
    val chromaScale = when (style) {
        PaletteStyle.Monochrome -> 0.0
        PaletteStyle.Neutral -> 0.35
        PaletteStyle.TonalSpot -> 0.85
        PaletteStyle.Fidelity, PaletteStyle.Content -> 1.0
        PaletteStyle.Vibrant, PaletteStyle.Rainbow, PaletteStyle.FruitSalad -> 1.25
        PaletteStyle.Expressive -> 1.15
    }
    fun tone(h: Double, c: Double, t: Double): Color =
        Color(Hct.from((h % 360.0 + 360.0) % 360.0, (c * chromaScale).coerceIn(0.0, 96.0), t).toInt())

    val secHue = when (style) {
        PaletteStyle.Expressive -> hue + 30.0
        PaletteStyle.Rainbow -> hue + 45.0
        PaletteStyle.FruitSalad -> hue - 50.0
        else -> hue + 8.0
    }
    val terHue = when (style) {
        PaletteStyle.Expressive, PaletteStyle.Vibrant -> hue + 60.0
        PaletteStyle.Rainbow -> hue + 90.0
        PaletteStyle.FruitSalad -> hue + 50.0
        else -> hue + 40.0
    }

    if (isDark) {
        darkColorScheme(
            primary = tone(hue, 56.0, 80.0),
            onPrimary = tone(hue, 48.0, 20.0),
            primaryContainer = tone(hue, 40.0, 30.0),
            onPrimaryContainer = tone(hue, 48.0, 90.0),
            inversePrimary = tone(hue, 48.0, 40.0),
            secondary = tone(secHue, 24.0, 78.0),
            onSecondary = tone(secHue, 24.0, 20.0),
            secondaryContainer = tone(secHue, 24.0, 28.0),
            onSecondaryContainer = tone(secHue, 24.0, 90.0),
            tertiary = tone(terHue, 42.0, 80.0),
            onTertiary = tone(terHue, 36.0, 20.0),
            tertiaryContainer = tone(terHue, 34.0, 30.0),
            onTertiaryContainer = tone(terHue, 40.0, 90.0),
            background = if (isAmoled) Color.Black else tone(hue, 6.0, 6.0),
            onBackground = tone(hue, 4.0, 92.0),
            surface = if (isAmoled) Color.Black else tone(hue, 6.0, 6.0),
            onSurface = tone(hue, 4.0, 92.0),
            surfaceVariant = tone(hue, 8.0, 26.0),
            onSurfaceVariant = tone(hue, 8.0, 78.0),
            surfaceContainerLowest = if (isAmoled) Color.Black else tone(hue, 6.0, 4.0),
            surfaceContainerLow = if (isAmoled) Color(0xFF0E0E0F) else tone(hue, 6.0, 10.0),
            surfaceContainer = if (isAmoled) Color(0xFF1B1B1D) else tone(hue, 6.0, 12.0),
            surfaceContainerHigh = if (isAmoled) Color(0xFF232325) else tone(hue, 6.0, 17.0),
            surfaceContainerHighest = if (isAmoled) Color(0xFF2D2D30) else tone(hue, 6.0, 22.0),
            outline = tone(hue, 8.0, 56.0),
            outlineVariant = tone(hue, 8.0, 28.0),
            inverseSurface = tone(hue, 4.0, 90.0),
            inverseOnSurface = tone(hue, 6.0, 18.0),
        )
    } else {
        lightColorScheme(
            primary = tone(hue, 56.0, 40.0),
            onPrimary = Color.White,
            primaryContainer = tone(hue, 40.0, 90.0),
            onPrimaryContainer = tone(hue, 48.0, 12.0),
            inversePrimary = tone(hue, 48.0, 80.0),
            secondary = tone(secHue, 24.0, 42.0),
            onSecondary = Color.White,
            secondaryContainer = tone(secHue, 24.0, 90.0),
            onSecondaryContainer = tone(secHue, 24.0, 14.0),
            tertiary = tone(terHue, 42.0, 42.0),
            onTertiary = Color.White,
            tertiaryContainer = tone(terHue, 34.0, 90.0),
            onTertiaryContainer = tone(terHue, 40.0, 12.0),
            background = tone(hue, 4.0, 98.0),
            onBackground = tone(hue, 6.0, 10.0),
            surface = tone(hue, 4.0, 98.0),
            onSurface = tone(hue, 6.0, 10.0),
            surfaceVariant = tone(hue, 8.0, 90.0),
            onSurfaceVariant = tone(hue, 8.0, 30.0),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = tone(hue, 4.0, 96.0),
            surfaceContainer = tone(hue, 4.0, 94.0),
            surfaceContainerHigh = tone(hue, 4.0, 92.0),
            surfaceContainerHighest = tone(hue, 4.0, 89.0),
            outline = tone(hue, 8.0, 48.0),
            outlineVariant = tone(hue, 8.0, 78.0),
            inverseSurface = tone(hue, 6.0, 20.0),
            inverseOnSurface = tone(hue, 4.0, 95.0),
        )
    }
}
