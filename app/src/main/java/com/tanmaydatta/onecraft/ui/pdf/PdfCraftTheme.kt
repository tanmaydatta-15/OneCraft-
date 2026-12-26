/*
 * OneCraft — Scoped PdfCraft Material 3 Theme (#1473E6 Adobe/PdfCraft Blue)
 * Strictly scoped to PDF/Docs screens only — never alters OneCraft's global media/player theme.
 */
package com.tanmaydatta.onecraft.ui.pdf

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object PdfCraftPalette {
    val PrimaryBlue = Color(0xFF1473E6)
    val PrimaryBlueDark = Color(0xFF4B9EFF)

    val LightBar = Color(0xFFFFFFFF)
    val LightCanvas = Color(0xFFF5F5F7)
    val LightCard = Color(0xFFFFFFFF)
    val LightBorder = Color(0xFFE3E5EA)

    val DarkBar = Color(0xFF1E1E1E)
    val DarkCanvas = Color(0xFF121212)
    val DarkCard = Color(0xFF242426)
    val DarkBorder = Color(0xFF343438)

    // Semantic Adobe Acrobat-style signature banner colors
    val SigValidFg = Color(0xFF137333)
    val SigValidBg = Color(0xFFE6F4EA)
    val SigValidDarkBg = Color(0xFF132A1B)

    val SigUnknownFg = Color(0xFFB06000)
    val SigUnknownBg = Color(0xFFFEF7E0)
    val SigUnknownDarkBg = Color(0xFF30240C)

    val SigInvalidFg = Color(0xFFC5221F)
    val SigInvalidBg = Color(0xFFFCE8E6)
    val SigInvalidDarkBg = Color(0xFF321616)
}

private val PdfLightColors = lightColorScheme(
    primary = PdfCraftPalette.PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBFF),
    onPrimaryContainer = Color(0xFF00326B),
    secondary = Color(0xFF4B5563),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9ECF2),
    onSecondaryContainer = Color(0xFF1F2937),
    background = PdfCraftPalette.LightCanvas,
    onBackground = Color(0xFF111827),
    surface = PdfCraftPalette.LightBar,
    onSurface = Color(0xFF111827),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF2F3F7),
    surfaceContainerHigh = Color(0xFFECEEF3),
    surfaceContainerHighest = Color(0xFFE4E7EE),
    onSurfaceVariant = Color(0xFF5F6672),
    outline = Color(0xFFD0D5DD),
    outlineVariant = PdfCraftPalette.LightBorder
)

private val PdfDarkColors = darkColorScheme(
    primary = PdfCraftPalette.PrimaryBlueDark,
    onPrimary = Color(0xFF002652),
    primaryContainer = Color(0xFF0B3D78),
    onPrimaryContainer = Color(0xFFD6E7FF),
    secondary = Color(0xFFB4BCC8),
    onSecondary = Color(0xFF1E2228),
    secondaryContainer = Color(0xFF2D3138),
    onSecondaryContainer = Color(0xFFE5E7EB),
    background = PdfCraftPalette.DarkCanvas,
    onBackground = Color(0xFFF3F4F6),
    surface = PdfCraftPalette.DarkBar,
    onSurface = Color(0xFFF3F4F6),
    surfaceContainerLowest = Color(0xFF101012),
    surfaceContainerLow = Color(0xFF1A1A1C),
    surfaceContainer = PdfCraftPalette.DarkCard,
    surfaceContainerHigh = Color(0xFF2A2A2E),
    surfaceContainerHighest = Color(0xFF333338),
    onSurfaceVariant = Color(0xFFA8B0BC),
    outline = Color(0xFF48484F),
    outlineVariant = PdfCraftPalette.DarkBorder
)

@Composable
fun PdfCraftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) PdfDarkColors else PdfLightColors,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content
    )
}
