package com.tanmaydatta.onecraft.ui.settings

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.ui.theme.AppIconManager
import com.tanmaydatta.onecraft.ui.theme.AppIconStyle

val DISCORD_BLURPLE = Color(0xFF5865F2)
val discordLogo: ImageVector = Icons.Rounded.Forum

enum class AppIcon(val style: AppIconStyle, val resource: Int) {
    Classic(AppIconStyle.CLASSIC, R.mipmap.ic_launcher),
    Midnight(AppIconStyle.MIDNIGHT, R.mipmap.ic_launcher_midnight),
    Pearl(AppIconStyle.PEARL, R.mipmap.ic_launcher_pearl),
    Sunset(AppIconStyle.SUNSET, R.mipmap.ic_launcher_sunset),
    Ocean(AppIconStyle.OCEAN, R.mipmap.ic_launcher_ocean),
    Aurora(AppIconStyle.AURORA, R.mipmap.ic_launcher_aurora),
    Gold(AppIconStyle.GOLD, R.mipmap.ic_launcher_gold),
    Neon(AppIconStyle.NEON, R.mipmap.ic_launcher_neon);

    companion object {
        fun selected(context: Context): AppIcon {
            val active = AppIconManager.currentStyle(context)
            return entries.firstOrNull { it.style == active } ?: Classic
        }
    }
}
