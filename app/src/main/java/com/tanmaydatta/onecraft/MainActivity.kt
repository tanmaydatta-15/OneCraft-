package com.tanmaydatta.onecraft

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tanmaydatta.onecraft.data.local.ThemeModePref
import com.tanmaydatta.onecraft.ui.OneCraftApp
import com.tanmaydatta.onecraft.ui.OneCraftViewModel
import com.tanmaydatta.onecraft.ui.theme.OneCraftTheme
import com.tanmaydatta.onecraft.widget.OneCraftWidgetActions

class MainActivity : FragmentActivity() {

    private val echoViewModel: OneCraftViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        handleIncomingIntent(intent)
        setContent {
            val settings by echoViewModel.settings.collectAsStateWithLifecycle()
            val playbackState by echoViewModel.playbackState.collectAsStateWithLifecycle()
            val openTuneTheme by com.tanmaydatta.onecraft.data.settings.AppSettings.theme.collectAsStateWithLifecycle()
            androidx.compose.runtime.LaunchedEffect(Unit) {
                val seededMode = when (settings.themeMode) {
                    ThemeModePref.SYSTEM -> com.tanmaydatta.onecraft.data.settings.ThemeMode.SYSTEM
                    ThemeModePref.DARK -> com.tanmaydatta.onecraft.data.settings.ThemeMode.DARK
                    ThemeModePref.LIGHT -> com.tanmaydatta.onecraft.data.settings.ThemeMode.LIGHT
                }
                com.tanmaydatta.onecraft.data.settings.AppSettings.updateTheme { it.copy(mode = seededMode) }
            }
            val systemInDark = isSystemInDarkTheme()
            val useDarkTheme = when (openTuneTheme.mode) {
                com.tanmaydatta.onecraft.data.settings.ThemeMode.SYSTEM -> systemInDark
                com.tanmaydatta.onecraft.data.settings.ThemeMode.DARK -> true
                com.tanmaydatta.onecraft.data.settings.ThemeMode.LIGHT -> false
            }

            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !useDarkTheme
                    controller.isAppearanceLightNavigationBars = !useDarkTheme
                }
            }

            OneCraftTheme(
                darkTheme = useDarkTheme,
                pureBlackAmoled = settings.pureBlackAmoled,
                dynamicColor = settings.dynamicColor,
                useCoverArtAccent = settings.useCoverArtAccent,
                customAccentColorArgb = settings.customAccentColorArgb,
                activeArtworkUri = playbackState.currentTrack?.artworkUriString,
                activeArtworkResId = playbackState.currentTrack?.artworkResId,
                reduceDynamicBlur = settings.reduceDynamicBlur,
                reduceAnimation = settings.reduceAnimation,
                disableBlendEffects = settings.disableBlendEffects,
                liquidGlass = settings.liquidGlass,
                glassMode = settings.glassMode,
                springMotion = settings.springMotion,
                adaptiveGlassLuminance = settings.adaptiveGlassLuminance,
                glassHapticsEnabled = settings.glassHapticsEnabled,
                showTotalDuration = settings.showTotalDuration
            ) {
                OneCraftApp(
                    viewModel = echoViewModel,
                    onEnterPipMode = { triggerPictureInPicture() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(incoming: Intent?) {
        if (incoming == null) return
        val deepLinkTool = incoming.getStringExtra(OneCraftWidgetActions.EXTRA_DEEP_LINK_TOOL)
        if (!deepLinkTool.isNullOrBlank()) {
            echoViewModel.handleWidgetDeepLink(deepLinkTool)
            return
        }
        if (incoming.action == Intent.ACTION_VIEW) {
            incoming.data?.let { uri ->
                echoViewModel.openQuickPreview(uri, incoming.type)
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Guarantee Compose and Media3 PlayerView immediately re-measure to the new portrait/landscape bounds
        window.decorView.post {
            window.decorView.requestLayout()
            ViewCompat.requestApplyInsets(window.decorView)
        }
    }

    private fun triggerPictureInPicture() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val playback = echoViewModel.playbackState.value
        val autoPip = echoViewModel.settings.value.autoPipForVideo
        if (autoPip && playback.isVideoContent && playback.isPlaying) {
            triggerPictureInPicture()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        echoViewModel.setPipMode(isInPictureInPictureMode)
        window.decorView.post {
            window.decorView.requestLayout()
            ViewCompat.requestApplyInsets(window.decorView)
        }
    }
}
