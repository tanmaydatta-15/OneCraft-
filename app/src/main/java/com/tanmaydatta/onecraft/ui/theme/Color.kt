/*
 * OneCraft — OpenTune Compose Design System Palette
 * Copyright (C) 2025-2026 Tanmay Datta
 * Theme system & color architecture adapted from OpenTune (justshivv/Opentune, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.theme

import androidx.compose.ui.graphics.Color

data class AccentSwatch(
    val name: String,
    val argb: Long
) {
    val color: Color get() = Color(argb.toInt())
}

// Curated OpenTune Expressive Accent Swatches (0L = Cover-Art / System Default)
val OpenTuneAccentSwatches: List<AccentSwatch> = listOf(
    AccentSwatch("Cover Art / Indigo", 0L),
    AccentSwatch("Electric Violet", 0xFF8B5CF6L),
    AccentSwatch("OpenTune Emerald", 0xFF10B981L),
    AccentSwatch("Ocean Blue", 0xFF3B82F6L),
    AccentSwatch("Crimson Coral", 0xFFF43F5EL),
    AccentSwatch("Amber Gold", 0xFFF59E0BL),
    AccentSwatch("Cyan Teal", 0xFF06B6D4L),
    AccentSwatch("Monochrome", 0xFFFFFFFFL)
)

// Core Brand & Utility Tokens
val OpenTuneIndigo = Color(0xFF6366F1)
val OpenTuneViolet = Color(0xFF8B5CF6)
val OpenTuneEmerald = Color(0xFF10B981)
val OpenTuneEmeraldLight = Color(0xFF059669)
val OpenTuneCoral = Color(0xFFF24E42)
val OpenTuneReplayAccent = Color(0xFFFF375F)
val OpenTuneAmber = Color(0xFFF59E0B)
val OpenTuneBlue = Color(0xFF3B82F6)

// Switch / Pill Helpers
val OneCraftGreenLight = Color(0xFF10B981)
val OneCraftGreenDark = Color(0xFF34D399)
val OneCraftSwitchOffLight = Color(0xFFE2E8F0)
val OneCraftSwitchOffDark = Color(0xFF2D2D35)

val OneCraftBackPillLight = Color(0xFFEAECEF)
val OneCraftBackPillDark = Color(0xFF1E1E24)

val OneCraftNavActiveLight = Color(0xFFE2E6F3)
val OneCraftNavActiveDark = Color(0xFF272730)

val OneCraftDividerLight = Color(0xFFE4E6EB)
val OneCraftDividerDark = Color(0xFF23232B)

val OneCraftGlassBorderDark = Color(0x22FFFFFF)
val OneCraftGlassBorderLight = Color(0x14000000)

// Compatibility Aliases
val OneCraftAccentPrimary = OpenTuneIndigo
val OneCraftAccentSurface = Color(0xFF17171C)
val OneCraftAccentContainer = Color(0xFF23232B)
val OneCraftObsidian = Color(0xFF000000)

// OpenTune Light Palette
val OpenTuneLightPrimary = Color(0xFF4F46E5)
val OpenTuneLightOnPrimary = Color(0xFFFFFFFF)
val OpenTuneLightPrimaryContainer = Color(0xFFE0E7FF)
val OpenTuneLightOnPrimaryContainer = Color(0xFF1E1B4B)

val OpenTuneLightSecondary = Color(0xFF059669)
val OpenTuneLightOnSecondary = Color(0xFFFFFFFF)
val OpenTuneLightSecondaryContainer = Color(0xFFD1FAE5)
val OpenTuneLightOnSecondaryContainer = Color(0xFF064E3B)

val OpenTuneLightTertiary = Color(0xFF0284C7)
val OpenTuneLightOnTertiary = Color(0xFFFFFFFF)
val OpenTuneLightTertiaryContainer = Color(0xFFE0F2FE)
val OpenTuneLightOnTertiaryContainer = Color(0xFF0C4A6E)

val OpenTuneLightError = Color(0xFFDC2626)
val OpenTuneLightOnError = Color(0xFFFFFFFF)
val OpenTuneLightErrorContainer = Color(0xFFFEE2E2)
val OpenTuneLightOnErrorContainer = Color(0xFF7F1D1D)

val OpenTuneLightBackground = Color(0xFFF6F7FA)
val OpenTuneLightOnBackground = Color(0xFF111827)
val OpenTuneLightSurface = Color(0xFFF6F7FA)
val OpenTuneLightSurfaceDim = Color(0xFFE8EBF0)
val OpenTuneLightSurfaceBright = Color(0xFFFFFFFF)
val OpenTuneLightSurfaceContainerLowest = Color(0xFFFFFFFF)
val OpenTuneLightSurfaceContainerLow = Color(0xFFFFFFFF)
val OpenTuneLightSurfaceContainer = Color(0xFFEEF0F5)
val OpenTuneLightSurfaceContainerHigh = Color(0xFFE5E8F0)
val OpenTuneLightSurfaceContainerHighest = Color(0xFFD8DCE6)

val OpenTuneLightOnSurface = Color(0xFF111827)
val OpenTuneLightSurfaceVariant = Color(0xFFEEF0F5)
val OpenTuneLightOnSurfaceVariant = Color(0xFF6B7280)
val OpenTuneLightOutline = Color(0xFFC4C9D4)
val OpenTuneLightOutlineVariant = Color(0xFFE2E5EC)
val OpenTuneLightInverseSurface = Color(0xFF18181D)
val OpenTuneLightInverseOnSurface = Color(0xFFF9FAFB)
val OpenTuneLightInversePrimary = Color(0xFFA5B4FC)

// OpenTune Elevated Dark Palette (#111114 canvas, #1A1A20 cards)
val OpenTuneDarkPrimary = Color(0xFF818CF8)
val OpenTuneDarkOnPrimary = Color(0xFF0B0E24)
val OpenTuneDarkPrimaryContainer = Color(0xFF282A4D)
val OpenTuneDarkOnPrimaryContainer = Color(0xFFE0E7FF)

val OpenTuneDarkSecondary = Color(0xFF34D399)
val OpenTuneDarkOnSecondary = Color(0xFF022C22)
val OpenTuneDarkSecondaryContainer = Color(0xFF14382C)
val OpenTuneDarkOnSecondaryContainer = Color(0xFFD1FAE5)

val OpenTuneDarkTertiary = Color(0xFF38BDF8)
val OpenTuneDarkOnTertiary = Color(0xFF082F49)
val OpenTuneDarkTertiaryContainer = Color(0xFF142D42)
val OpenTuneDarkOnTertiaryContainer = Color(0xFFE0F2FE)

val OpenTuneDarkError = Color(0xFFF87171)
val OpenTuneDarkOnError = Color(0xFF450A0A)
val OpenTuneDarkErrorContainer = Color(0xFF4C1414)
val OpenTuneDarkOnErrorContainer = Color(0xFFFEE2E2)

val OpenTuneDarkBackground = Color(0xFF111114)
val OpenTuneDarkOnBackground = Color(0xFFF4F4F6)
val OpenTuneDarkSurface = Color(0xFF111114)
val OpenTuneDarkSurfaceDim = Color(0xFF0C0C0F)
val OpenTuneDarkSurfaceBright = Color(0xFF24242C)
val OpenTuneDarkSurfaceContainerLowest = Color(0xFF0B0B0E)
val OpenTuneDarkSurfaceContainerLow = Color(0xFF17171C)
val OpenTuneDarkSurfaceContainer = Color(0xFF1E1E24)
val OpenTuneDarkSurfaceContainerHigh = Color(0xFF26262E)
val OpenTuneDarkSurfaceContainerHighest = Color(0xFF31313B)

val OpenTuneDarkOnSurface = Color(0xFFF4F4F6)
val OpenTuneDarkSurfaceVariant = Color(0xFF22222A)
val OpenTuneDarkOnSurfaceVariant = Color(0xFF9CA3AF)
val OpenTuneDarkOutline = Color(0xFF444452)
val OpenTuneDarkOutlineVariant = Color(0xFF282832)
val OpenTuneDarkInverseSurface = Color(0xFFF4F4F6)
val OpenTuneDarkInverseOnSurface = Color(0xFF111114)
val OpenTuneDarkInversePrimary = Color(0xFF4F46E5)
