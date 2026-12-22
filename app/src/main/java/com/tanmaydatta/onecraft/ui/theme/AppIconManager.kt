package com.tanmaydatta.onecraft.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.Color

enum class AppIconStyle(
    val id: String,
    val label: String,
    val aliasClassName: String,
    val backgroundColors: List<Color>,
    val foregroundTint: Color,
    val foregroundGradient: List<Color>? = null
) {
    CLASSIC(
        id = "classic",
        label = "Classic",
        aliasClassName = "com.tanmaydatta.onecraft.LauncherClassic",
        backgroundColors = listOf(Color(0xFF000000), Color(0xFF0A0A0D)),
        foregroundTint = Color(0xFFFFFFFF)
    ),
    MIDNIGHT(
        id = "midnight",
        label = "Midnight",
        aliasClassName = "com.tanmaydatta.onecraft.LauncherMidnight",
        backgroundColors = listOf(Color(0xFF090D1A), Color(0xFF172554)),
        foregroundTint = Color(0xFFFFFFFF)
    ),
    PEARL(
        id = "pearl",
        label = "Pearl",
        aliasClassName = "com.tanmaydatta.onecraft.LauncherPearl",
        backgroundColors = listOf(Color(0xFFFFFFFF), Color(0xFFE2E8F0)),
        foregroundTint = Color(0xFF0F172A)
    ),
    SUNSET(
        id = "sunset",
        label = "Sunset",
        aliasClassName = "com.tanmaydatta.onecraft.LauncherSunset",
        backgroundColors = listOf(Color(0xFFFF8A65), Color(0xFFEC4899), Color(0xFF9333EA)),
        foregroundTint = Color(0xFFFFFFFF)
    ),
    OCEAN(
        id = "ocean",
        label = "Ocean",
        aliasClassName = "com.tanmaydatta.onecraft.LauncherOcean",
        backgroundColors = listOf(Color(0xFF38BDF8), Color(0xFF2563EB), Color(0xFF1E40AF)),
        foregroundTint = Color(0xFFFFFFFF)
    ),
    AURORA(
        id = "aurora",
        label = "Aurora",
        aliasClassName = "com.tanmaydatta.onecraft.LauncherAurora",
        backgroundColors = listOf(Color(0xFF047857), Color(0xFF0F766E), Color(0xFF312E81)),
        foregroundTint = Color(0xFFFFFFFF)
    ),
    GOLD(
        id = "gold",
        label = "Gold",
        aliasClassName = "com.tanmaydatta.onecraft.LauncherGold",
        backgroundColors = listOf(Color(0xFF111113), Color(0xFF1A1710)),
        foregroundTint = Color(0xFFF59E0B),
        foregroundGradient = listOf(Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFFB45309))
    ),
    NEON(
        id = "neon",
        label = "Neon",
        aliasClassName = "com.tanmaydatta.onecraft.LauncherNeon",
        backgroundColors = listOf(Color(0xFF0B0B14), Color(0xFF151226)),
        foregroundTint = Color(0xFF22D3EE),
        foregroundGradient = listOf(Color(0xFF22D3EE), Color(0xFFA855F7), Color(0xFFF472B6))
    )
}

object AppIconManager {
    fun currentStyle(context: Context): AppIconStyle {
        val pm = context.packageManager
        val pkg = context.packageName
        for (style in AppIconStyle.entries) {
            val component = ComponentName(pkg, style.aliasClassName)
            val state = runCatching { pm.getComponentEnabledSetting(component) }.getOrDefault(
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            )
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return style
            }
        }
        return AppIconStyle.CLASSIC
    }

    fun applyStyle(context: Context, target: AppIconStyle): Boolean {
        val pm = context.packageManager
        val pkg = context.packageName
        return runCatching {
            AppIconStyle.entries.forEach { style ->
                val newState = if (style == target) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, style.aliasClassName),
                    newState,
                    PackageManager.DONT_KILL_APP
                )
            }
            true
        }.getOrDefault(false)
    }
}
