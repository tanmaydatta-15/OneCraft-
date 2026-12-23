package com.tanmaydatta.onecraft.downloader

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.content.pm.ServiceInfo
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tanmaydatta.onecraft.data.local.OneCraftDatabase
import com.tanmaydatta.onecraft.data.local.AudioFormatPref
import com.tanmaydatta.onecraft.data.local.FilenameTemplatePref
import com.tanmaydatta.onecraft.data.local.PreferredVideoFormatPref
import com.tanmaydatta.onecraft.data.local.VideoCodecPreference
import com.tanmaydatta.onecraft.data.model.DownloadFormatPreset
import com.tanmaydatta.onecraft.data.model.MediaType
import com.tanmaydatta.onecraft.data.model.Mp3BitrateOption
import com.tanmaydatta.onecraft.data.model.VideoContainerOption
import com.tanmaydatta.onecraft.data.repository.OneCraftRepository
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

class MediaDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val CHANNEL_ID = "onecraft_downloads"
        const val KEY_TASK_ID = "task_id"
        const val KEY_URL = "url"
        const val KEY_CUSTOM_TITLE = "custom_title"
        const val KEY_PRESET = "preset"
        const val KEY_MAX_HEIGHT = "max_height"
        const val KEY_PREFERRED_VIDEO_FMT = "pref_video_fmt"
        const val KEY_PREFERRED_CODEC = "pref_codec"
        const val KEY_VIDEO_CONTAINER = "video_container"
        const val KEY_AUDIO_FORMAT = "audio_format"
        const val KEY_MP3_BITRATE = "mp3_bitrate"
        const val KEY_EMBED_METADATA = "embed_metadata"
        const val KEY_EMBED_SUBS = "embed_subs"
        const val KEY_SAVE_THUMB = "save_thumb"
        const val KEY_RESTRICT_NAMES = "restrict_names"
        const val KEY_FILENAME_TEMPLATE = "filename_template"
        const val KEY_CUSTOM_FLAGS = "custom_flags"
        const val KEY_AUTO_IMPORT = "auto_import"

        const val KEY_PROGRESS = "progress"
        const val KEY_SPEED = "speed"
        const val KEY_ETA = "eta"
        const val KEY_ENGINE = "engine"
        const val KEY_DOWNLOADED_BYTES = "downloaded_bytes"
        const val KEY_TOTAL_BYTES = "total_bytes"
        const val KEY_TITLE = "title"
        const val KEY_BADGE = "badge"
        const val KEY_OUTPUT_URI = "output_uri"
        const val KEY_ERROR = "error"

        internal fun formatExportFilenameBase(
            base: String,
            channelName: String?,
            restrictFilenames: Boolean,
            template: FilenameTemplatePref
        ): String {
            val cleanChannel = channelName?.trim()?.takeIf {
                it.isNotBlank() && !it.equals("OneCraft", true) && !it.equals("NA", true)
            }
            val alreadyPrefixed = !cleanChannel.isNullOrBlank() &&
                base.startsWith("$cleanChannel -", ignoreCase = true)
            val templated = when {
                alreadyPrefixed -> base
                !cleanChannel.isNullOrBlank() && template == FilenameTemplatePref.TITLE_ARTIST ->
                    "$cleanChannel - $base"
                !cleanChannel.isNullOrBlank() && template == FilenameTemplatePref.ARTIST_TITLE ->
                    "$cleanChannel - $base"
                template == FilenameTemplatePref.TITLE_ONLY -> base
                template == FilenameTemplatePref.TITLE_TIMESTAMP -> "${base}_${System.currentTimeMillis() / 1000}"
                !cleanChannel.isNullOrBlank() -> "$cleanChannel - $base"
                else -> base
            }
            return if (restrictFilenames) {
                templated.replace(Regex("[^A-Za-z0-9_\\- ]"), "_")
                    .replace(Regex("_+"), "_")
                    .replace(Regex("\\s+"), " ")
                    .trim('_', ' ')
                    .take(88)
                    .ifBlank { "OneCraft_${System.currentTimeMillis() / 1000}" }
            } else {
                templated.replace("/", "_").replace("\\", "_").trim().take(88)
            }
        }
    }

    private val router = HybridExtractionRouter.getInstance(appContext)
    private val notificationId = (inputData.getString(KEY_TASK_ID)?.hashCode() ?: id.hashCode()).let {
        2000 + (it and 0x0FFF)
    }

    override suspend fun doWork(): Result {
        val taskId = inputData.getString(KEY_TASK_ID) ?: id.toString()
        val url = inputData.getString(KEY_URL) ?: return Result.failure()
        val customTitle = inputData.getString(KEY_CUSTOM_TITLE)
        val preset = parseEnum(inputData.getString(KEY_PRESET), DownloadFormatPreset.VIDEO_MP4_HIGH)
        val maxHeight = inputData.getInt(KEY_MAX_HEIGHT, 1080)
        val prefVideoFmt = parseEnum(inputData.getString(KEY_PREFERRED_VIDEO_FMT), PreferredVideoFormatPref.QUALITY)
        val prefCodec = parseEnum(inputData.getString(KEY_PREFERRED_CODEC), VideoCodecPreference.AUTO)
        val container = parseEnum(inputData.getString(KEY_VIDEO_CONTAINER), VideoContainerOption.MP4)
        val audioFormat = parseEnum(inputData.getString(KEY_AUDIO_FORMAT), AudioFormatPref.NOT_SPECIFIED)
        val mp3Bitrate = parseEnum(inputData.getString(KEY_MP3_BITRATE), Mp3BitrateOption.KBPS_320)
        val embedMetadata = inputData.getBoolean(KEY_EMBED_METADATA, true)
        val embedSubs = inputData.getBoolean(KEY_EMBED_SUBS, false)
        val saveThumb = inputData.getBoolean(KEY_SAVE_THUMB, true)
        val restrictNames = inputData.getBoolean(KEY_RESTRICT_NAMES, true)
        val filenameTemplate = parseEnum(inputData.getString(KEY_FILENAME_TEMPLATE), FilenameTemplatePref.TITLE_ARTIST)
        val customFlags = inputData.getString(KEY_CUSTOM_FLAGS)
        val autoImport = inputData.getBoolean(KEY_AUTO_IMPORT, true)

        val initialTitle = customTitle?.takeIf { it.isNotBlank() } ?: "OneCraft Download"
        var activeRouteBadge = "Preparing"
        var lastNotifTime = 0L

        ensureNotificationChannel()
        runCatching {
            setForeground(createForegroundInfo(initialTitle, 2, null, null, activeRouteBadge))
        }

        val workDir = File(applicationContext.cacheDir, "dl_work/wm_$taskId").apply { mkdirs() }
        var pausedByRequest = false
        return try {
            val req = HybridDownloadRequest(
                taskId = taskId,
                url = url,
                workDir = workDir,
                preset = preset,
                maxVideoHeightPx = maxHeight,
                preferredVideoFormat = prefVideoFmt,
                preferredCodec = prefCodec,
                videoContainer = container,
                audioFormat = audioFormat,
                mp3Bitrate = mp3Bitrate,
                embedMetadata = embedMetadata,
                embedSubtitles = embedSubs,
                saveThumbnail = saveThumb,
                restrictFilenames = restrictNames,
                customCommandFlags = customFlags
            )

            val outputResult = router.execute(
                req = req,
                onRouteSelected = { route ->
                    activeRouteBadge = route.badge
                },
                onProgress = { tp ->
                    if (isStopped) {
                        if (router.isPaused(taskId)) {
                            pausedByRequest = true
                            router.pause(taskId)
                        } else {
                            router.cancel(taskId)
                        }
                        return@execute
                    }
                    val pct = (tp.fraction * 100f).toInt().coerceIn(0, 99)
                    setProgressAsync(
                        Data.Builder()
                            .putFloat(KEY_PROGRESS, tp.fraction)
                            .putString(KEY_SPEED, tp.speedLabel)
                            .putString(KEY_ETA, tp.etaLabel)
                            .putString(KEY_ENGINE, activeRouteBadge)
                            .putLong(KEY_DOWNLOADED_BYTES, tp.downloadedBytes)
                            .putLong(KEY_TOTAL_BYTES, tp.totalBytes)
                            .build()
                    )
                    val now = System.currentTimeMillis()
                    if (now - lastNotifTime >= 450L) {
                        lastNotifTime = now
                        updateNotification(initialTitle, pct, tp.speedLabel, tp.etaLabel, activeRouteBadge)
                    }
                }
            )

            if (isStopped || router.isPaused(taskId)) {
                if (router.isPaused(taskId)) {
                    pausedByRequest = true
                    router.pause(taskId)
                    return Result.failure(Data.Builder().putString(KEY_ERROR, "Paused").build())
                }
                router.cancel(taskId)
                return Result.failure(Data.Builder().putString(KEY_ERROR, "Cancelled").build())
            }

            if (outputResult.isFailure) {
                val ex = outputResult.exceptionOrNull()
                val err = ex?.message ?: "Download failed"
                if (err.equals("Paused", ignoreCase = true) || router.isPaused(taskId)) {
                    pausedByRequest = true
                    return Result.failure(Data.Builder().putString(KEY_ERROR, "Paused").build())
                }
                if (!err.equals("Cancelled", ignoreCase = true)) {
                    com.tanmaydatta.onecraft.OneCraftApplication.appendErrorLog(
                        applicationContext,
                        "MediaDownloadWorker",
                        "Download failed for $url: $err",
                        ex
                    )
                }
                return Result.failure(Data.Builder().putString(KEY_ERROR, err).build())
            }

            val out = outputResult.getOrThrow()
            val rawBase = customTitle?.takeIf { it.isNotBlank() }
                ?: out.title?.takeIf { it.isNotBlank() }
                ?: "OneCraft_${System.currentTimeMillis() / 1000}"
            val realChannel = out.artist?.trim()?.takeIf { ch ->
                ch.isNotBlank() &&
                    !ch.equals("NA", true) &&
                    !ch.equals("Unknown", true) &&
                    !ch.equals("YouTube", true) &&
                    !ch.equals("Direct", true)
            }
            val cleanBase = formatDisplayName(
                base = rawBase,
                channelName = realChannel,
                restrictFilenames = restrictNames,
                template = filenameTemplate
            )
            val ext = out.extension.lowercase().ifBlank { if (out.isVideo) "mp4" else "m4a" }
            val mimeType = mimeForExtension(ext, out.isVideo)
            val fileName = "$cleanBase.$ext"

            val exportedUri = exportToMediaLibrary(
                sourceFile = out.file,
                fileName = fileName,
                mimeType = mimeType,
                isVideo = out.isVideo
            )

            // Clean any temporary loose thumbnail images inside workDir so nothing leaks
            workDir.listFiles()?.filter { f ->
                f.isFile && f.extension.lowercase() in setOf("jpg", "jpeg", "webp", "png")
            }?.forEach { tmpThumb ->
                // Copy into private app filesDir ONLY if needed for internal UI fallback; never export to Gallery
                if (tmpThumb == out.thumbnailFile && tmpThumb.length() > 256L) {
                    runCatching {
                        val thumbDir = File(applicationContext.filesDir, "thumbnails").apply { mkdirs() }
                        val destThumb = File(thumbDir, "thumb_${taskId.take(16)}.jpg")
                        tmpThumb.copyTo(destThumb, overwrite = true)
                    }
                }
                runCatching { tmpThumb.delete() }
            }

            val badgeText = listOfNotNull(
                out.codecBadge?.takeIf { it.isNotBlank() },
                ext.uppercase()
            ).distinct().joinToString(" • ")

            val privateThumbFile = File(File(applicationContext.filesDir, "thumbnails"), "thumb_${taskId.take(16)}.jpg")
            val savedThumbUriString: String? = privateThumbFile.takeIf { it.exists() && it.length() > 256L }
                ?.let { Uri.fromFile(it).toString() }

            if (autoImport) {
                val dao = OneCraftDatabase.getInstance(applicationContext).oneCraftDao()
                val repo = OneCraftRepository(applicationContext, dao)
                val channelOrPlatform = realChannel ?: out.artist?.takeIf { it.isNotBlank() } ?: out.route.badge
                val importedTrackId = "dl_${taskId.take(12)}"
                repo.markDownloaded(
                    trackId = importedTrackId,
                    title = rawBase,
                    artist = "$channelOrPlatform • $badgeText",
                    uriString = exportedUri.toString(),
                    mediaType = if (out.isVideo) MediaType.VIDEO else MediaType.AUDIO,
                    mimeType = mimeType,
                    sizeBytes = out.file.length(),
                    artworkUriString = savedThumbUriString,
                    durationMs = out.durationMs
                )
                runCatching {
                    val resolver = com.tanmaydatta.onecraft.metadata.SmartMetadataResolver(applicationContext, dao)
                    resolver.saveChannelAvatar(
                        trackId = importedTrackId,
                        channelAvatarUrl = out.channelAvatarUrl,
                        uploaderName = channelOrPlatform,
                        title = rawBase,
                        localThumbPath = savedThumbUriString?.removePrefix("file://")
                    )
                }
            }

            Result.success(
                Data.Builder()
                    .putString(KEY_TITLE, cleanBase)
                    .putString(KEY_OUTPUT_URI, exportedUri.toString())
                    .putString(KEY_ENGINE, out.route.badge)
                    .putString(KEY_BADGE, badgeText)
                    .build()
            )
        } catch (t: Throwable) {
            if (router.isPaused(taskId)) pausedByRequest = true
            val msg = if (pausedByRequest) "Paused" else (t.message ?: "Download failed")
            if (!pausedByRequest && !msg.equals("Cancelled", ignoreCase = true)) {
                com.tanmaydatta.onecraft.OneCraftApplication.appendErrorLog(
                    applicationContext,
                    "MediaDownloadWorker",
                    "Worker exception for $url: $msg",
                    t
                )
            }
            Result.failure(Data.Builder().putString(KEY_ERROR, msg).build())
        } finally {
            if (!pausedByRequest && !router.isPaused(taskId)) {
                runCatching { workDir.deleteRecursively() }
            }
        }
    }

    private fun exportToMediaLibrary(
        sourceFile: File,
        fileName: String,
        mimeType: String,
        isVideo: Boolean
    ): Uri {
        val resolver = applicationContext.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val collection = if (isVideo) {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }
            val relativeDir = if (isVideo) {
                "${Environment.DIRECTORY_MOVIES}/OneCraft"
            } else {
                "${Environment.DIRECTORY_MUSIC}/OneCraft"
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativeDir)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val inserted = runCatching { resolver.insert(collection, values) }.getOrNull()
            if (inserted != null) {
                runCatching {
                    resolver.openOutputStream(inserted)?.use { out ->
                        FileInputStream(sourceFile).use { input -> input.copyTo(out, 256 * 1024) }
                    }
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(inserted, values, null, null)
                }.onSuccess {
                    return inserted
                }
            }
            // Fallback to MediaStore.Downloads if container MIME (e.g. .mkv / .opus) is rejected by Audio/Video table on an OEM
            val dlValues = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/OneCraft")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val dlUri = runCatching { resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, dlValues) }.getOrNull()
            if (dlUri != null) {
                resolver.openOutputStream(dlUri)?.use { out ->
                    FileInputStream(sourceFile).use { input -> input.copyTo(out, 256 * 1024) }
                }
                dlValues.clear()
                dlValues.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(dlUri, dlValues, null, null)
                return dlUri
            }
        }

        val dirType = if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_MUSIC
        val outDir = File(
            applicationContext.getExternalFilesDir(dirType) ?: applicationContext.filesDir,
            "OneCraft"
        ).apply { mkdirs() }
        val outFile = File(outDir, fileName)
        FileInputStream(sourceFile).use { input ->
            FileOutputStream(outFile).use { output -> input.copyTo(output, 256 * 1024) }
        }
        MediaScannerConnection.scanFile(
            applicationContext,
            arrayOf(outFile.absolutePath),
            arrayOf(mimeType),
            null
        )
        return Uri.fromFile(outFile)
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "OneCraft Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active media downloads, stream muxing, and codec transcoding"
            }
            nm?.createNotificationChannel(channel)
        }
    }

    private fun createForegroundInfo(
        title: String,
        progressPct: Int,
        speed: String?,
        eta: String?,
        routeBadge: String
    ): ForegroundInfo {
        val notification = buildNotification(title, progressPct, speed, eta, routeBadge)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(notificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }

    private fun updateNotification(
        title: String,
        progressPct: Int,
        speed: String?,
        eta: String?,
        routeBadge: String
    ) {
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching {
            nm.notify(notificationId, buildNotification(title, progressPct, speed, eta, routeBadge))
        }
    }

    private fun buildNotification(
        title: String,
        progressPct: Int,
        speed: String?,
        eta: String?,
        routeBadge: String
    ): Notification {
        val cancelPendingIntent = WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)
        val details = buildList {
            add(routeBadge)
            add("$progressPct%")
            if (!speed.isNullOrBlank()) add(speed)
            if (!eta.isNullOrBlank()) add("ETA $eta")
        }.joinToString(" • ")

        return NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(details)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, progressPct, progressPct <= 2)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancel", cancelPendingIntent)
            .build()
    }

    private fun formatDisplayName(
        base: String,
        channelName: String?,
        restrictFilenames: Boolean,
        template: FilenameTemplatePref
    ): String = formatExportFilenameBase(base, channelName, restrictFilenames, template)

    private fun mimeForExtension(ext: String, isVideo: Boolean): String = when (ext.lowercase()) {
        "mp4" -> if (isVideo) "video/mp4" else "audio/mp4"
        "mkv" -> "video/x-matroska"
        "webm" -> if (isVideo) "video/webm" else "audio/webm"
        "m4a" -> "audio/mp4"
        "mp3" -> "audio/mpeg"
        "opus" -> "audio/opus"
        "ogg" -> "audio/ogg"
        "flac" -> "audio/flac"
        else -> if (isVideo) "video/mp4" else "audio/mp4"
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T =
        raw?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: fallback
}
