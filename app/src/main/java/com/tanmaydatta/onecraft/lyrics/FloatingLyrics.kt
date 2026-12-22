package com.tanmaydatta.onecraft.lyrics

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

object FloatingLyrics {
    fun allowed(context: Context): Boolean = Settings.canDrawOverlays(context)
    fun permissionIntent(context: Context): Intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}"),
    )
}
