package com.tanmaydatta.onecraft

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.tanmaydatta.onecraft.converter.FfmpegKitEngine
import com.tanmaydatta.onecraft.ui.components.EmbeddedMediaCoverFetcher
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * OneCraft global Application entry point.
 * - Provides global Coil ImageLoader with EmbeddedMediaCoverFetcher prioritized before
 *   VideoFrameDecoder.Factory() so downloaded MP4/MKV/M4A/Opus files display embedded cover art
 *   directly without leaving loose .jpg files in Gallery, falling back seamlessly to real video frames.
 * - Warms up YoutubeDL, FFmpeg, and PDFBox on Dispatchers.IO and exposes isEngineReady.
 */
class OneCraftApplication : Application(), ImageLoaderFactory {

    companion object {
        private const val TAG = "OneCraftApplication"

        private val _isEngineReady = MutableStateFlow(false)
        val isEngineReady: StateFlow<Boolean> = _isEngineReady.asStateFlow()

        private val _isFfmpegReady = MutableStateFlow(false)
        val isFfmpegReady: StateFlow<Boolean> = _isFfmpegReady.asStateFlow()

        @Volatile
        lateinit var appContext: android.content.Context
            private set

        private const val CRASH_LOG_FILE = "last_crash.txt"

        fun readLastCrashLog(context: android.content.Context): String? = runCatching {
            val file = java.io.File(context.filesDir, CRASH_LOG_FILE)
            if (!file.exists()) return null
            file.readText(Charsets.UTF_8).trim().ifEmpty { null }
        }.getOrNull()

        fun clearLastCrashLog(context: android.content.Context) {
            runCatching {
                val file = java.io.File(context.filesDir, CRASH_LOG_FILE)
                if (file.exists()) file.delete()
            }
        }

        fun appendErrorLog(
            context: android.content.Context,
            tag: String,
            message: String,
            throwable: Throwable? = null,
        ) {
            runCatching {
                val timestamp = java.text.SimpleDateFormat(
                    "yyyy-MM-dd HH:mm:ss.SSS Z",
                    java.util.Locale.US
                ).format(java.util.Date())
                val entry = buildString {
                    appendLine("=== [$timestamp] $tag ===")
                    appendLine(message)
                    if (throwable != null) {
                        appendLine(Log.getStackTraceString(throwable))
                    }
                    appendLine()
                }
                val file = java.io.File(context.filesDir, CRASH_LOG_FILE)
                val existing = if (file.exists()) file.readText(Charsets.UTF_8) else ""
                val combined = (existing + entry).let {
                    if (it.length > 32_000) it.takeLast(32_000) else it
                }
                java.io.FileOutputStream(file, false).use { out ->
                    out.write(combined.toByteArray(Charsets.UTF_8))
                    out.flush()
                    runCatching { out.fd.sync() }
                }
            }
        }
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appContext = applicationContext
        installCrashLogger()
        FfmpegKitEngine.attachContext(applicationContext)

        appScope.launch {
            runCatching { PDFBoxResourceLoader.init(applicationContext) }
                .onFailure { Log.w(TAG, "PDFBox init deferred: ${it.message}") }

            val ytdlOk = com.tanmaydatta.onecraft.downloader.YtDlpEngine
                .ensureGlobalInitialized(applicationContext)
                .onFailure {
                    Log.w(TAG, "YoutubeDL init failed: ${it.message}")
                }
                .getOrDefault(false)

            val ffmpegOk = FfmpegKitEngine.ensureInitialized(applicationContext)
            if (!ffmpegOk) {
                Log.w(TAG, "youtubedl-ffmpeg init failed: ${FfmpegKitEngine.initFailureReason}")
            }

            _isFfmpegReady.value = ffmpegOk
            _isEngineReady.value = ytdlOk
        }
    }

    private fun installCrashLogger() {
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val timestamp = java.text.SimpleDateFormat(
                    "yyyy-MM-dd HH:mm:ss.SSS Z",
                    java.util.Locale.US
                ).format(java.util.Date())
                val trace = android.util.Log.getStackTraceString(throwable)
                val report = buildString {
                    appendLine("Timestamp: $timestamp")
                    appendLine("Thread: ${thread.name} (id=${thread.id})")
                    appendLine("App: OneCraft ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    appendLine("Device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} / Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})")
                    appendLine("Exception: ${throwable.javaClass.name}: ${throwable.message}")
                    appendLine()
                    appendLine(trace)
                }
                val crashFile = java.io.File(filesDir, CRASH_LOG_FILE)
                java.io.FileOutputStream(crashFile, false).use { out ->
                    out.write(report.toByteArray(Charsets.UTF_8))
                    out.flush()
                    runCatching { out.fd.sync() }
                }
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(EmbeddedMediaCoverFetcher.Factory())
                add(VideoFrameDecoder.Factory())
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("onecraft_image_cache"))
                    .maxSizePercent(0.05)
                    .build()
            }
            .crossfade(true)
            .build()
    }
}
