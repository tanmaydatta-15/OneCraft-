package com.tanmaydatta.onecraft.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes as PlatformAudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioMixerAttributes
import android.os.Build
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.tanmaydatta.onecraft.MainActivity
import com.tanmaydatta.onecraft.data.local.PreferencesManager
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class OneCraftMediaSessionService : MediaSessionService() {

    companion object {
        const val CMD_SET_SKIP_SILENCE = "com.tanmaydatta.onecraft.playback.SET_SKIP_SILENCE"
        const val CMD_SET_NOISY_PAUSE = "com.tanmaydatta.onecraft.playback.SET_NOISY_PAUSE"
        const val CMD_APPLY_AUDIO_EFFECTS = "com.tanmaydatta.onecraft.playback.APPLY_AUDIO_EFFECTS"
        const val CMD_SET_BIT_PERFECT_USB = "com.tanmaydatta.onecraft.playback.SET_BIT_PERFECT_USB"
        const val EXTRA_ENABLED = "enabled"

        fun isUsbDacConnected(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return false
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            return outputs.any { dev ->
                dev.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                    dev.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && dev.type == AudioDeviceInfo.TYPE_USB_ACCESSORY)
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private val audioEffectsController = AudioEffectsController()

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        // Hardware MediaCodec decoders first for instant track switching, NextLib fallback when needed
        val renderersFactory = runCatching {
            NextRenderersFactory(this)
                .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
                .setEnableDecoderFallback(true)
        }.getOrElse {
            DefaultRenderersFactory(this)
                .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
                .setEnableDecoderFallback(true)
        }

        val player = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
        exoPlayer = player

        val initialSessionId = runCatching { player.audioSessionId }.getOrDefault(C.AUDIO_SESSION_ID_UNSET)
        if (initialSessionId != C.AUDIO_SESSION_ID_UNSET && initialSessionId > 0) {
            serviceScope.launch(Dispatchers.IO) {
                try {
                    audioEffectsController.attachToSession(initialSessionId)
                } catch (_: Throwable) {
                }
            }
        }
        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId > 0) {
                    serviceScope.launch(Dispatchers.IO) {
                        try {
                            audioEffectsController.attachToSession(audioSessionId)
                        } catch (_: Throwable) {
                        }
                    }
                }
            }
        })

        serviceScope.launch(Dispatchers.IO) {
            try {
                val saved = PreferencesManager(applicationContext).settings.first()
                audioEffectsController.applyState(saved.toEqualizerState())
                applyBitPerfectUsbMixer(saved.bitPerfectUsbDac)
            } catch (_: Throwable) {
            }
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val callback = object : MediaSession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo
            ): MediaSession.ConnectionResult {
                val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                    .add(SessionCommand(CMD_SET_SKIP_SILENCE, Bundle.EMPTY))
                    .add(SessionCommand(CMD_SET_NOISY_PAUSE, Bundle.EMPTY))
                    .add(SessionCommand(CMD_APPLY_AUDIO_EFFECTS, Bundle.EMPTY))
                    .add(SessionCommand(CMD_SET_BIT_PERFECT_USB, Bundle.EMPTY))
                    .build()
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(sessionCommands)
                    .build()
            }

            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle
            ): ListenableFuture<SessionResult> {
                try {
                    val enabled = args.getBoolean(EXTRA_ENABLED, false)
                    when (customCommand.customAction) {
                        CMD_SET_SKIP_SILENCE -> exoPlayer?.skipSilenceEnabled = enabled
                        CMD_SET_NOISY_PAUSE -> exoPlayer?.setHandleAudioBecomingNoisy(enabled)
                        CMD_SET_BIT_PERFECT_USB -> {
                            serviceScope.launch(Dispatchers.IO) {
                                try {
                                    applyBitPerfectUsbMixer(enabled)
                                } catch (_: Throwable) {
                                }
                            }
                        }
                        CMD_APPLY_AUDIO_EFFECTS -> {
                            val eqState = EqualizerState.fromBundle(args)
                            val sid = runCatching { exoPlayer?.audioSessionId ?: C.AUDIO_SESSION_ID_UNSET }
                                .getOrDefault(C.AUDIO_SESSION_ID_UNSET)
                            serviceScope.launch(Dispatchers.IO) {
                                try {
                                    if (sid != C.AUDIO_SESSION_ID_UNSET && sid > 0) {
                                        audioEffectsController.attachToSession(sid)
                                    }
                                    audioEffectsController.applyState(eqState)
                                } catch (_: Throwable) {
                                }
                            }
                        }
                    }
                } catch (_: Throwable) {
                }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
        }

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(callback)
            .build()
    }

    private fun applyBitPerfectUsbMixer(enabled: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val platformAttrs = PlatformAudioAttributes.Builder()
                .setUsage(PlatformAudioAttributes.USAGE_MEDIA)
                .setContentType(PlatformAudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val usbDevices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).filter {
                it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET
            }
            usbDevices.forEach { device ->
                try {
                    if (enabled) {
                        val supported = am.getSupportedMixerAttributes(device)
                        val bitPerfect = supported.firstOrNull {
                            it.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT
                        }
                        if (bitPerfect != null) {
                            am.setPreferredMixerAttributes(platformAttrs, device, bitPerfect)
                        } else {
                            val pcmFloat = supported.firstOrNull {
                                it.format.encoding == AudioFormat.ENCODING_PCM_FLOAT ||
                                    it.format.encoding == AudioFormat.ENCODING_PCM_24BIT_PACKED
                            }
                            if (pcmFloat != null) {
                                am.setPreferredMixerAttributes(platformAttrs, device, pcmFloat)
                            }
                        }
                    } else {
                        am.clearPreferredMixerAttributes(platformAttrs, device)
                    }
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        audioEffectsController.release()
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        exoPlayer = null
        super.onDestroy()
    }
}
