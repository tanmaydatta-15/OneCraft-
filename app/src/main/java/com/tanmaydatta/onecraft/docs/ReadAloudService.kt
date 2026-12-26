/*
 * OneCraft — Offline PDF Read Aloud Foreground Service (Android TTS)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Keeps Text-to-Speech running smoothly with Play/Pause/Stop notification controls.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.docs

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import com.tanmaydatta.onecraft.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class ReadAloudState(
    val isSpeaking: Boolean = false,
    val isPaused: Boolean = false,
    val currentTitle: String = "",
    val pageNumber: Int = 1,
    val speechRate: Float = 1.0f
)

class ReadAloudService : Service(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingText: String? = null
    private var pendingTitle: String = "PDF Document"
    private var pendingPage: Int = 1
    private var speechRate: Float = 1.0f

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts?.language = Locale.getDefault()
            tts?.setSpeechRate(speechRate)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _state.value = _state.value.copy(isSpeaking = true, isPaused = false)
                }

                override fun onDone(utteranceId: String?) {
                    _state.value = _state.value.copy(isSpeaking = false, isPaused = false)
                    stopForegroundCompat()
                    stopSelf()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _state.value = _state.value.copy(isSpeaking = false, isPaused = false)
                    stopForegroundCompat()
                    stopSelf()
                }
            })
            pendingText?.let { speakNow(it, pendingTitle, pendingPage) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SPEAK -> {
                val text = intent.getStringExtra(EXTRA_TEXT).orEmpty().trim()
                val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "PDF Document" }
                val page = intent.getIntExtra(EXTRA_PAGE, 1)
                speechRate = intent.getFloatExtra(EXTRA_RATE, 1.0f).coerceIn(0.5f, 2.5f)
                pendingTitle = title
                pendingPage = page
                startForeground(NOTIFICATION_ID, buildNotification(title, page))
                if (text.isEmpty()) {
                    stopForegroundCompat()
                    stopSelf()
                } else if (ttsReady) {
                    speakNow(text, title, page)
                } else {
                    pendingText = text
                    _state.value = ReadAloudState(isSpeaking = true, currentTitle = title, pageNumber = page, speechRate = speechRate)
                }
            }
            ACTION_SET_RATE -> {
                speechRate = intent.getFloatExtra(EXTRA_RATE, 1.0f).coerceIn(0.5f, 2.5f)
                tts?.setSpeechRate(speechRate)
                _state.value = _state.value.copy(speechRate = speechRate)
            }
            ACTION_STOP -> {
                tts?.stop()
                _state.value = ReadAloudState(speechRate = speechRate)
                stopForegroundCompat()
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun speakNow(text: String, title: String, page: Int) {
        pendingText = null
        tts?.setSpeechRate(speechRate)
        val trimmed = text.take(TextToSpeech.getMaxSpeechInputLength().coerceAtMost(3800))
        _state.value = ReadAloudState(
            isSpeaking = true,
            isPaused = false,
            currentTitle = title,
            pageNumber = page,
            speechRate = speechRate
        )
        tts?.speak(trimmed, TextToSpeech.QUEUE_FLUSH, null, "pdf_page_$page")
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(title, page))
    }

    private fun buildNotification(title: String, page: Int): Notification {
        val stopIntent = Intent(this, ReadAloudService::class.java).apply { action = ACTION_STOP }
        val stopPi = PendingIntent.getService(
            this,
            0,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_onecraft_logo)
            .setContentTitle("Reading aloud · Page $page")
            .setContentText(title)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopPi)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "PDF Read Aloud",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply { description = "Offline text-to-speech playback controls for PDF documents" }
                )
            }
        }
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        _state.value = ReadAloudState(speechRate = speechRate)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "onecraft_pdf_read_aloud"
        private const val NOTIFICATION_ID = 4401
        const val ACTION_SPEAK = "com.tanmaydatta.onecraft.pdf.READ_ALOUD_SPEAK"
        const val ACTION_STOP = "com.tanmaydatta.onecraft.pdf.READ_ALOUD_STOP"
        const val ACTION_SET_RATE = "com.tanmaydatta.onecraft.pdf.READ_ALOUD_RATE"
        const val EXTRA_TEXT = "extra_text"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_PAGE = "extra_page"
        const val EXTRA_RATE = "extra_rate"

        private val _state = MutableStateFlow(ReadAloudState())
        val state: StateFlow<ReadAloudState> = _state.asStateFlow()

        fun startSpeaking(context: Context, text: String, title: String, pageNumber: Int, rate: Float = 1.0f) {
            val intent = Intent(context, ReadAloudService::class.java).apply {
                action = ACTION_SPEAK
                putExtra(EXTRA_TEXT, text)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_PAGE, pageNumber)
                putExtra(EXTRA_RATE, rate)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, ReadAloudService::class.java).apply { action = ACTION_STOP }
            )
        }
    }
}
