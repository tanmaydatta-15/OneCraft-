package com.tanmaydatta.onecraft

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
            val settingsLoaded by echoViewModel.settingsLoaded.collectAsStateWithLifecycle()
            val playbackState by echoViewModel.playbackState.collectAsStateWithLifecycle()
            val uiState by echoViewModel.uiState.collectAsStateWithLifecycle()
            val openTuneTheme by com.tanmaydatta.onecraft.data.settings.AppSettings.theme.collectAsStateWithLifecycle()
            val openTuneUi by com.tanmaydatta.onecraft.data.settings.AppSettings.ui.collectAsStateWithLifecycle()
            var themeSeeded by remember { mutableStateOf(false) }

            LaunchedEffect(settingsLoaded) {
                if (settingsLoaded && !themeSeeded) {
                    val s = echoViewModel.settings.value
                    val seededMode = when (s.themeMode) {
                        ThemeModePref.SYSTEM -> com.tanmaydatta.onecraft.data.settings.ThemeMode.SYSTEM
                        ThemeModePref.DARK -> com.tanmaydatta.onecraft.data.settings.ThemeMode.DARK
                        ThemeModePref.LIGHT -> com.tanmaydatta.onecraft.data.settings.ThemeMode.LIGHT
                    }
                    com.tanmaydatta.onecraft.data.settings.AppSettings.updateTheme { current ->
                        val seededPalette = runCatching {
                            com.tanmaydatta.onecraft.data.settings.PaletteStyleOption.valueOf(s.paletteStyle)
                        }.getOrDefault(com.tanmaydatta.onecraft.data.settings.PaletteStyleOption.TonalSpot)
                        current.copy(
                            mode = seededMode,
                            pureBlack = s.pureBlackAmoled,
                            dynamicColor = s.dynamicColor,
                            colorFromArtwork = s.useCoverArtAccent,
                            seedColor = if (s.customAccentColorArgb != 0L) s.customAccentColorArgb.toInt() else current.seedColor,
                            paletteStyle = seededPalette,
                        )
                    }
                    com.tanmaydatta.onecraft.data.settings.AppSettings.updateUi { current ->
                        current.copy(
                            reduceBlur = s.reduceDynamicBlur,
                            reduceAnimation = s.reduceAnimation,
                            glassStyle = if (s.liquidGlass) com.tanmaydatta.onecraft.data.settings.GlassStyle.LIQUID else com.tanmaydatta.onecraft.data.settings.GlassStyle.FROSTED,
                            materialLook = s.materialLook,
                            miniPlayerTint = s.miniPlayerTint,
                        )
                    }
                    themeSeeded = true
                }
            }

            LaunchedEffect(
                themeSeeded,
                openTuneTheme.mode,
                openTuneTheme.pureBlack,
                openTuneTheme.dynamicColor,
                openTuneTheme.colorFromArtwork,
                openTuneTheme.seedColor,
                openTuneTheme.paletteStyle,
                openTuneUi.reduceBlur,
                openTuneUi.reduceAnimation,
                openTuneUi.glassStyle,
                openTuneUi.materialLook,
                openTuneUi.miniPlayerTint,
            ) {
                if (!themeSeeded) return@LaunchedEffect
                val mappedMode = when (openTuneTheme.mode) {
                    com.tanmaydatta.onecraft.data.settings.ThemeMode.SYSTEM -> ThemeModePref.SYSTEM
                    com.tanmaydatta.onecraft.data.settings.ThemeMode.DARK -> ThemeModePref.DARK
                    com.tanmaydatta.onecraft.data.settings.ThemeMode.LIGHT -> ThemeModePref.LIGHT
                }
                val current = echoViewModel.settings.value
                if (current.themeMode != mappedMode) echoViewModel.setThemeMode(mappedMode)
                if (current.pureBlackAmoled != openTuneTheme.pureBlack) echoViewModel.setPureBlackAmoled(openTuneTheme.pureBlack)
                if (current.dynamicColor != openTuneTheme.dynamicColor) echoViewModel.setDynamicColor(openTuneTheme.dynamicColor)
                if (current.useCoverArtAccent != openTuneTheme.colorFromArtwork) echoViewModel.setUseCoverArtAccent(openTuneTheme.colorFromArtwork)
                val wantedSeedArgb = openTuneTheme.seedColor.toLong() and 0xFFFFFFFFL
                val defaultSeedArgb = com.tanmaydatta.onecraft.data.settings.ThemeSettings().seedColor.toLong() and 0xFFFFFFFFL
                if ((current.customAccentColorArgb != 0L || wantedSeedArgb != defaultSeedArgb) &&
                    current.customAccentColorArgb != wantedSeedArgb
                ) {
                    echoViewModel.setCustomAccentColorArgb(wantedSeedArgb)
                }
                if (current.paletteStyle != openTuneTheme.paletteStyle.name) echoViewModel.setPaletteStyleName(openTuneTheme.paletteStyle.name)
                if (current.reduceDynamicBlur != openTuneUi.reduceBlur) echoViewModel.setReduceDynamicBlur(openTuneUi.reduceBlur)
                if (current.reduceAnimation != openTuneUi.reduceAnimation) echoViewModel.setReduceAnimation(openTuneUi.reduceAnimation)
                if (current.materialLook != openTuneUi.materialLook) echoViewModel.setMaterialLook(openTuneUi.materialLook)
                if (current.miniPlayerTint != openTuneUi.miniPlayerTint) echoViewModel.setMiniPlayerTint(openTuneUi.miniPlayerTint)
                val wantLiquid = openTuneUi.glassStyle != com.tanmaydatta.onecraft.data.settings.GlassStyle.FROSTED
                if (current.liquidGlass != wantLiquid) echoViewModel.setLiquidGlass(wantLiquid)
            }

            val systemInDark = isSystemInDarkTheme()
            val useDarkTheme = when (openTuneTheme.mode) {
                com.tanmaydatta.onecraft.data.settings.ThemeMode.SYSTEM -> systemInDark
                com.tanmaydatta.onecraft.data.settings.ThemeMode.DARK -> true
                com.tanmaydatta.onecraft.data.settings.ThemeMode.LIGHT -> false
            }

            val view = LocalView.current
            val isPlayerExpanded = uiState.isPlayerExpanded
            if (!view.isInEditMode) {
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !useDarkTheme && !isPlayerExpanded
                    controller.isAppearanceLightNavigationBars = !useDarkTheme && !isPlayerExpanded
                }
            }

            OneCraftTheme(
                darkTheme = useDarkTheme,
                pureBlackAmoled = openTuneTheme.pureBlack,
                dynamicColor = openTuneTheme.dynamicColor,
                useCoverArtAccent = openTuneTheme.colorFromArtwork,
                customAccentColorArgb = openTuneTheme.seedColor.toLong(),
                activeArtworkUri = playbackState.currentTrack?.artworkUriString,
                activeArtworkResId = playbackState.currentTrack?.artworkResId,
                reduceDynamicBlur = openTuneUi.reduceBlur,
                reduceAnimation = openTuneUi.reduceAnimation,
                disableBlendEffects = settings.disableBlendEffects,
                liquidGlass = openTuneUi.glassStyle != com.tanmaydatta.onecraft.data.settings.GlassStyle.FROSTED,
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
        } else if (incoming.action == Intent.ACTION_SEND && incoming.type == "application/pdf") {
            val sharedUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                incoming.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                incoming.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
            }
            sharedUri?.let { uri ->
                echoViewModel.openQuickPreview(uri, "application/pdf")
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
