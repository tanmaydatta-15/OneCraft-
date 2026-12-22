package com.tanmaydatta.onecraft.converter

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import com.tanmaydatta.onecraft.data.model.AudioTargetFormat
import com.tanmaydatta.onecraft.data.model.Mp3BitrateOption
import com.tanmaydatta.onecraft.data.model.VideoContainerOption
import com.yausername.ffmpeg.FFmpeg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap

data class ProbedMediaInfo(
    val durationMs: Long = 0L,
    val videoCodecBadge: String? = null,
    val audioCodecBadge: String? = null,
    val containerFormat: String? = null,
    val width: Int = 0,
    val height: Int = 0,
    val bitrateBps: Long = 0L,
    val sampleRateHz: Int = 0,
    val channelCount: Int = 0
)

/**
 * Native FFmpeg command engine powered exclusively by `youtubedl-android:ffmpeg`
 * (`com.yausername.ffmpeg.FFmpeg`) and Android `MediaExtractor` / `MediaMetadataRetriever`.
 * Eliminates `com.arthenica:ffmpeg-kit` JNI symbol conflicts (`av_log_default_callback`).
 */
object FfmpegKitEngine {

    private val activeProcesses = ConcurrentHashMap<String, Process>()
    private val TIME_REGEX = Regex("""time=(\d{2}):(\d{2}):(\d{2})\.(\d{2})""")

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var initAttempted: Boolean = false

    @Volatile
    private var initAvailable: Boolean = false

    @Volatile
    private var resolvedFfmpegBinary: File? = null

    @Volatile
    private var resolvedLibDir: String? = null

    @Volatile
    var initFailureReason: String? = null
        private set

    fun attachContext(context: Context) {
        appContext = context.applicationContext
    }

    fun ensureInitialized(context: Context? = appContext): Boolean {
        if (context != null) appContext = context.applicationContext
        if (initAttempted && initAvailable) return true
        val ctx = appContext ?: return false
        synchronized(this) {
            if (initAttempted && initAvailable) return true
            return try {
                runCatching { FFmpeg.getInstance().init(ctx) }
                val bin = findFfmpegBinary(ctx)
                if (bin != null && bin.exists()) {
                    runCatching { bin.setExecutable(true, false) }
                    resolvedFfmpegBinary = bin
                    resolvedLibDir = resolveLibraryPath(ctx, bin)
                    initAvailable = true
                    initFailureReason = null
                } else {
                    initAvailable = false
                    initFailureReason = "youtubedl-ffmpeg binary not yet unpacked on this device"
                }
                initAttempted = true
                initAvailable
            } catch (t: Throwable) {
                val root = generateSequence(t) { it.cause }.last()
                initFailureReason = "FFmpeg binary unavailable (${root.javaClass.simpleName}: ${root.message ?: "init failed"})"
                initAvailable = false
                initAttempted = true
                false
            }
        }
    }

    private fun findFfmpegBinary(ctx: Context): File? {
        val candidates = listOf(
            File(ctx.noBackupFilesDir, "youtubedl-android/packages/ffmpeg/usr/bin/ffmpeg"),
            File(ctx.filesDir, "youtubedl-android/packages/ffmpeg/usr/bin/ffmpeg"),
            File(ctx.applicationInfo.nativeLibraryDir, "libffmpeg.so")
        )
        return candidates.firstOrNull { it.exists() && it.length() > 0L }
    }

    private fun resolveLibraryPath(ctx: Context, bin: File): String {
        val dirs = linkedSetOf<String>()
        bin.parentFile?.parentFile?.resolve("lib")?.takeIf { it.isDirectory }?.let { dirs += it.absolutePath }
        File(ctx.noBackupFilesDir, "youtubedl-android/packages/ffmpeg/usr/lib")
            .takeIf { it.isDirectory }?.let { dirs += it.absolutePath }
        ctx.applicationInfo.nativeLibraryDir?.takeIf { it.isNotBlank() }?.let { dirs += it }
        return dirs.joinToString(File.pathSeparator)
    }

    fun cancelTask(taskId: String) {
        val proc = activeProcesses.remove(taskId) ?: return
        runCatching { proc.destroyForcibly() }
    }

    fun probeMedia(file: File): ProbedMediaInfo {
        if (!file.exists() || file.length() == 0L) return ProbedMediaInfo()
        var durationMs = 0L
        var width = 0
        var height = 0
        var bitrateBps = 0L
        var vCodec: String? = null
        var aCodec: String? = null
        var sampleRate = 0
        var channels = 0

        runCatching {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(file.absolutePath)
                durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                width = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                height = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                bitrateBps = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: 0L
            } finally {
                runCatching { mmr.release() }
            }
        }

        runCatching {
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(file.absolutePath)
                for (i in 0 until extractor.trackCount) {
                    val fmt = extractor.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty().lowercase()
                    if (mime.startsWith("video/") && vCodec == null) {
                        vCodec = normalizeCodecBadge(mime)
                        if (width == 0 && fmt.containsKey(MediaFormat.KEY_WIDTH)) {
                            width = fmt.getInteger(MediaFormat.KEY_WIDTH)
                        }
                        if (height == 0 && fmt.containsKey(MediaFormat.KEY_HEIGHT)) {
                            height = fmt.getInteger(MediaFormat.KEY_HEIGHT)
                        }
                        if (durationMs == 0L && fmt.containsKey(MediaFormat.KEY_DURATION)) {
                            durationMs = fmt.getLong(MediaFormat.KEY_DURATION) / 1000L
                        }
                    } else if (mime.startsWith("audio/") && aCodec == null) {
                        aCodec = normalizeCodecBadge(mime)
                        if (fmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (fmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channels = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                        if (durationMs == 0L && fmt.containsKey(MediaFormat.KEY_DURATION)) {
                            durationMs = fmt.getLong(MediaFormat.KEY_DURATION) / 1000L
                        }
                    }
                }
            } finally {
                runCatching { extractor.release() }
            }
        }

        return ProbedMediaInfo(
            durationMs = durationMs.coerceAtLeast(0L),
            videoCodecBadge = vCodec,
            audioCodecBadge = aCodec,
            containerFormat = file.extension.lowercase().ifBlank { null },
            width = width,
            height = height,
            bitrateBps = bitrateBps,
            sampleRateHz = sampleRate,
            channelCount = channels
        )
    }

    internal fun normalizeCodecBadge(rawCodec: String): String {
        val c = rawCodec.lowercase()
        return when {
            c.contains("av1") || c.contains("av01") || c.contains("dav1d") || c.contains("svtav1") -> "AV1"
            c.contains("hevc") || c.contains("h265") || c.contains("hvc1") || c.contains("hev1") -> "HEVC"
            c.contains("vp9") || c.contains("vp09") -> "VP9"
            c.contains("h264") || c.contains("avc") -> "H.264"
            c.contains("iamf") -> "IAMF"
            c.contains("opus") -> "OPUS"
            c.contains("mp3") || c.contains("mpeg") || c.contains("lame") -> "MP3"
            c.contains("flac") -> "FLAC"
            c.contains("aac") || c.contains("mp4a") -> "AAC"
            else -> rawCodec.substringAfter('/').uppercase().take(6)
        }
    }

    internal fun quoteArg(arg: String): String {
        if (arg.isEmpty()) return "\"\""
        val escaped = arg.replace("\"", "\\\"")
        return "\"$escaped\""
    }

    internal fun buildArgsCommand(args: List<String>): String = args.joinToString(" ") { arg ->
        if (arg.any { it.isWhitespace() || it == '"' || it == '\'' || it == '(' || it == ')' || it == '&' }) {
            quoteArg(arg)
        } else {
            arg
        }
    }

    internal fun buildMuxArgs(
        videoFile: File,
        audioFile: File,
        outputFile: File,
        container: VideoContainerOption,
        subtitleFile: File? = null,
        thumbnailFile: File? = null,
        title: String? = null,
        artist: String? = null,
        reencodeVideoToH264: Boolean = false
    ): List<String> {
        val hasSubtitle = subtitleFile != null && subtitleFile.exists()
        val hasThumb = thumbnailFile != null && thumbnailFile.exists() && thumbnailFile.length() > 256L
        val args = mutableListOf(
            "-y",
            "-i", videoFile.absolutePath,
            "-i", audioFile.absolutePath
        )
        var nextInputIdx = 2
        val subInputIdx = if (hasSubtitle) {
            args += listOf("-i", subtitleFile!!.absolutePath)
            nextInputIdx++
        } else -1
        val thumbInputIdx = if (hasThumb && container == VideoContainerOption.MP4) {
            args += listOf("-i", thumbnailFile!!.absolutePath)
            nextInputIdx++
        } else -1

        args += listOf("-map", "0:v:0", "-map", "1:a:0")
        if (hasSubtitle && subInputIdx >= 0) {
            args += listOf("-map", "$subInputIdx:s:0")
        }
        if (thumbInputIdx >= 0) {
            args += listOf("-map", "$thumbInputIdx:v:0")
        }

        when (container) {
            VideoContainerOption.MKV -> {
                args += listOf("-c:v", "copy", "-c:a", "copy")
                if (hasSubtitle) {
                    args += listOf("-c:s", "srt")
                }
                if (hasThumb) {
                    args += listOf(
                        "-attach", thumbnailFile!!.absolutePath,
                        "-metadata:s:t", "mimetype=image/jpeg",
                        "-metadata:s:t", "filename=cover.jpg"
                    )
                }
            }
            VideoContainerOption.WEBM -> {
                args += listOf("-c:v", "copy", "-c:a", "copy")
            }
            VideoContainerOption.MP4 -> {
                val videoCodecFlag = if (thumbInputIdx >= 0) "-c:v:0" else "-c:v"
                if (reencodeVideoToH264) {
                    args += listOf(videoCodecFlag, "libx264", "-preset", "veryfast", "-pix_fmt", "yuv420p")
                } else {
                    args += listOf(videoCodecFlag, "copy")
                }
                if (thumbInputIdx >= 0) {
                    args += listOf("-c:v:1", "mjpeg", "-disposition:v:1", "attached_pic")
                }
                args += listOf("-c:a", "aac", "-b:a", "192k")
                if (hasSubtitle) {
                    args += listOf("-c:s", "mov_text")
                }
                args += listOf("-movflags", "+faststart")
            }
        }

        if (!title.isNullOrBlank()) args += listOf("-metadata", "title=$title")
        if (!artist.isNullOrBlank()) args += listOf("-metadata", "artist=$artist")
        args += outputFile.absolutePath
        return args
    }

    suspend fun muxStreams(
        taskId: String,
        videoFile: File,
        audioFile: File,
        outputFile: File,
        container: VideoContainerOption,
        subtitleFile: File? = null,
        thumbnailFile: File? = null,
        title: String? = null,
        artist: String? = null,
        expectedDurationMs: Long = 0L,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        val primaryArgs = buildMuxArgs(
            videoFile = videoFile,
            audioFile = audioFile,
            outputFile = outputFile,
            container = container,
            subtitleFile = subtitleFile,
            thumbnailFile = thumbnailFile,
            title = title,
            artist = artist,
            reencodeVideoToH264 = false
        )
        val primary = executeCommand(taskId, primaryArgs, expectedDurationMs, onProgress, outputFile)
        if (primary.isSuccess) return@withContext primary
        val errMsg = primary.exceptionOrNull()?.message.orEmpty()
        if (errMsg.contains("Cancelled", ignoreCase = true)) {
            return@withContext primary
        }

        // If thumbnail attachment failed on an exotic stream, retry cleanly without thumbnail first
        if (thumbnailFile != null) {
            val noThumbArgs = buildMuxArgs(
                videoFile = videoFile,
                audioFile = audioFile,
                outputFile = outputFile,
                container = container,
                subtitleFile = subtitleFile,
                thumbnailFile = null,
                title = title,
                artist = artist,
                reencodeVideoToH264 = false
            )
            val noThumbRes = executeCommand(taskId, noThumbArgs, expectedDurationMs, onProgress, outputFile)
            if (noThumbRes.isSuccess || container != VideoContainerOption.MP4) {
                return@withContext noThumbRes
            }
        } else if (container != VideoContainerOption.MP4) {
            return@withContext primary
        }

        val fallbackArgs = buildMuxArgs(
            videoFile = videoFile,
            audioFile = audioFile,
            outputFile = outputFile,
            container = VideoContainerOption.MP4,
            subtitleFile = subtitleFile,
            thumbnailFile = null,
            title = title,
            artist = artist,
            reencodeVideoToH264 = true
        )
        executeCommand(taskId, fallbackArgs, expectedDurationMs, onProgress, outputFile)
    }

    /**
     * Losslessly embeds a JPEG poster/cover image into an existing MP4, M4A, or MKV container.
     */
    suspend fun embedThumbnailIntoMediaFile(
        taskId: String,
        inputFile: File,
        thumbnailFile: File,
        outputFile: File,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!inputFile.exists() || !thumbnailFile.exists()) {
            return@withContext Result.failure(IllegalArgumentException("Input media or thumbnail file missing"))
        }
        val ext = inputFile.extension.lowercase()
        val args = if (ext == "mkv") {
            listOf(
                "-y",
                "-i", inputFile.absolutePath,
                "-map", "0",
                "-c", "copy",
                "-attach", thumbnailFile.absolutePath,
                "-metadata:s:t", "mimetype=image/jpeg",
                "-metadata:s:t", "filename=cover.jpg",
                outputFile.absolutePath
            )
        } else {
            listOf(
                "-y",
                "-i", inputFile.absolutePath,
                "-i", thumbnailFile.absolutePath,
                "-map", "0:v:0?",
                "-map", "0:a:0?",
                "-map", "1:v:0",
                "-c", "copy",
                "-disposition:v:1", "attached_pic",
                "-movflags", "+faststart",
                outputFile.absolutePath
            )
        }
        executeCommand(taskId, args, 0L, onProgress, outputFile)
    }

    suspend fun remuxContainer(
        taskId: String,
        inputFile: File,
        outputFile: File,
        targetContainer: VideoContainerOption,
        expectedDurationMs: Long = 0L,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        if (targetContainer == VideoContainerOption.MP4) {
            val mp4Args = listOf(
                "-y",
                "-i", inputFile.absolutePath,
                "-map", "0:v:0",
                "-map", "0:a:0?",
                "-c:v", "copy",
                "-c:a", "aac",
                "-b:a", "192k",
                "-movflags", "+faststart",
                outputFile.absolutePath
            )
            val mp4Res = executeCommand(taskId, mp4Args, expectedDurationMs, onProgress, outputFile)
            if (mp4Res.isSuccess) return@withContext mp4Res
            val errMsg = mp4Res.exceptionOrNull()?.message.orEmpty()
            if (errMsg.contains("Cancelled", ignoreCase = true)) return@withContext mp4Res

            val h264Fallback = listOf(
                "-y",
                "-i", inputFile.absolutePath,
                "-map", "0:v:0",
                "-map", "0:a:0?",
                "-c:v", "libx264",
                "-preset", "veryfast",
                "-pix_fmt", "yuv420p",
                "-c:a", "aac",
                "-b:a", "192k",
                "-movflags", "+faststart",
                outputFile.absolutePath
            )
            return@withContext executeCommand(taskId, h264Fallback, expectedDurationMs, onProgress, outputFile)
        }

        val copyArgs = listOf(
            "-y",
            "-i", inputFile.absolutePath,
            "-map", "0:v:0",
            "-map", "0:a:0?",
            "-c:v", "copy",
            "-c:a", "copy",
            outputFile.absolutePath
        )
        val copyRes = executeCommand(taskId, copyArgs, expectedDurationMs, onProgress, outputFile)
        if (copyRes.isSuccess) return@withContext copyRes

        val fallbackAudioCodec = if (targetContainer == VideoContainerOption.MKV) "libopus" else "aac"
        val fallbackArgs = listOf(
            "-y",
            "-i", inputFile.absolutePath,
            "-map", "0:v:0",
            "-map", "0:a:0?",
            "-c:v", "copy",
            "-c:a", fallbackAudioCodec,
            "-b:a", "192k",
            outputFile.absolutePath
        )
        executeCommand(taskId, fallbackArgs, expectedDurationMs, onProgress, outputFile)
    }

    suspend fun transcodeVideo(
        taskId: String,
        inputFile: File,
        outputFile: File,
        targetHeightPx: Int,
        bitrateMbps: Float,
        codec: VideoCodecOption,
        container: VideoContainerOption,
        removeAudio: Boolean,
        preferOpusAudio: Boolean = container == VideoContainerOption.MKV,
        expectedDurationMs: Long = 0L,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        val bitrateKbps = (bitrateMbps * 1000f).toInt().coerceIn(400, 25_000)
        val args = mutableListOf("-y", "-i", inputFile.absolutePath)

        if (targetHeightPx > 0) {
            args += listOf("-vf", "scale=-2:min(ih\\,$targetHeightPx)")
        }

        val resolvedCodec = if (codec == VideoCodecOption.AUTO) VideoCodecOption.H264 else codec
        when (resolvedCodec) {
            VideoCodecOption.AV1 -> {
                args += listOf("-c:v", "libsvtav1", "-b:v", "${bitrateKbps}k", "-preset", "8", "-pix_fmt", "yuv420p")
            }
            VideoCodecOption.HEVC -> {
                args += listOf("-c:v", "libx265", "-b:v", "${bitrateKbps}k", "-preset", "fast", "-tag:v", "hvc1", "-pix_fmt", "yuv420p")
            }
            VideoCodecOption.VP9 -> {
                args += listOf("-c:v", "libvpx-vp9", "-b:v", "${bitrateKbps}k", "-deadline", "realtime", "-cpu-used", "4")
            }
            VideoCodecOption.H264,
            VideoCodecOption.AUTO -> {
                args += listOf("-c:v", "libx264", "-b:v", "${bitrateKbps}k", "-preset", "veryfast", "-pix_fmt", "yuv420p")
            }
        }

        if (removeAudio) {
            args += "-an"
        } else if (preferOpusAudio && container != VideoContainerOption.MP4) {
            args += listOf("-c:a", "libopus", "-b:a", "160k")
        } else {
            args += listOf("-c:a", "aac", "-b:a", "160k")
        }

        if (container == VideoContainerOption.MP4) {
            args += listOf("-movflags", "+faststart")
        }
        args += outputFile.absolutePath

        executeCommand(taskId, args, expectedDurationMs, onProgress, outputFile)
    }

    /**
     * Executes a pre-built FFmpeg CLI argument list generated by the Rust `onecraft-media`
     * video conversion planner (`OneCraftCoreBridge.buildVideoConvertPlan`).
     */
    suspend fun executePlannedArgs(
        taskId: String,
        args: List<String>,
        outputFile: File,
        expectedDurationMs: Long = 0L,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        executeCommand(taskId, args, expectedDurationMs, onProgress, outputFile)
    }

    suspend fun convertOrExtractAudio(
        taskId: String,
        inputFile: File,
        outputFile: File,
        targetFormat: AudioTargetFormat,
        mp3Bitrate: Mp3BitrateOption = Mp3BitrateOption.KBPS_320,
        title: String? = null,
        artist: String? = null,
        expectedDurationMs: Long = 0L,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        val args = mutableListOf("-y", "-i", inputFile.absolutePath, "-vn")
        val opusKbps = (mp3Bitrate.kbps ?: 192).coerceIn(96, 320)
        when (targetFormat) {
            AudioTargetFormat.IAMF,
            AudioTargetFormat.OPUS -> {
                args += listOf("-c:a", "libopus", "-b:a", "${opusKbps}k", "-vbr", "on")
            }
            AudioTargetFormat.MP3 -> {
                args += listOf("-c:a", "libmp3lame")
                args += mp3Bitrate.ffmpegArg
            }
            AudioTargetFormat.M4A -> {
                args += listOf("-c:a", "aac", "-b:a", "256k", "-movflags", "+faststart")
            }
            AudioTargetFormat.FLAC -> {
                args += listOf("-c:a", "flac", "-compression_level", "5")
            }
        }
        if (!title.isNullOrBlank()) args += listOf("-metadata", "title=$title")
        if (!artist.isNullOrBlank()) args += listOf("-metadata", "artist=$artist")
        args += outputFile.absolutePath

        executeCommand(taskId, args, expectedDurationMs, onProgress, outputFile)
    }

    suspend fun remuxHlsToFile(
        taskId: String,
        hlsUrl: String,
        outputFile: File,
        container: VideoContainerOption,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        val args = mutableListOf("-y", "-i", hlsUrl, "-c", "copy")
        if (container == VideoContainerOption.MP4) {
            args += listOf("-bsf:a", "aac_adtstoasc", "-movflags", "+faststart")
        }
        args += outputFile.absolutePath
        executeCommand(taskId, args, 0L, onProgress, outputFile)
    }

    suspend fun executeRawArgs(
        taskId: String,
        args: List<String>,
        outputFile: File,
        expectedDurationMs: Long = 0L,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        executeCommand(taskId, args, expectedDurationMs, onProgress, outputFile)
    }

    private fun executeCommand(
        taskId: String,
        args: List<String>,
        expectedDurationMs: Long,
        onProgress: (Float) -> Unit,
        outputFile: File
    ): Result<File> {
        return runCatching {
            if (!ensureInitialized()) {
                error(initFailureReason ?: "FFmpeg binary unavailable on this device")
            }
            val bin = resolvedFfmpegBinary ?: error("FFmpeg binary path missing")
            val command = buildList {
                add(bin.absolutePath)
                addAll(args)
            }
            val pb = ProcessBuilder(command).redirectErrorStream(true)
            val libDirs = linkedSetOf<String>()
            appContext?.applicationInfo?.nativeLibraryDir?.takeIf { it.isNotBlank() }?.let { libDirs += it }
            bin.parentFile?.parentFile?.resolve("lib")?.takeIf { it.isDirectory }?.let { libDirs += it.absolutePath }
            appContext?.let { ctx ->
                File(ctx.noBackupFilesDir, "youtubedl-android/packages/ffmpeg/usr/lib")
                    .takeIf { it.isDirectory }?.let { libDirs += it.absolutePath }
                File(ctx.filesDir, "youtubedl-android/packages/ffmpeg/usr/lib")
                    .takeIf { it.isDirectory }?.let { libDirs += it.absolutePath }
            }
            resolvedLibDir?.split(File.pathSeparator)?.filter { it.isNotBlank() }?.let { libDirs.addAll(it) }
            if (libDirs.isNotEmpty()) {
                val existing = pb.environment()["LD_LIBRARY_PATH"].orEmpty()
                val joined = libDirs.joinToString(File.pathSeparator)
                pb.environment()["LD_LIBRARY_PATH"] = if (existing.isBlank()) joined else "$joined${File.pathSeparator}$existing"
            }

            val process = pb.start()
            activeProcesses[taskId] = process
            val fullLogs = StringBuilder()
            val tailLogs = ArrayDeque<String>(64)
            try {
                BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        val l = line.orEmpty()
                        if (fullLogs.length < 32_768) {
                            fullLogs.appendLine(l)
                        }
                        if (tailLogs.size >= 64) tailLogs.removeFirst()
                        tailLogs.addLast(l)
                        if (expectedDurationMs > 0L) {
                            TIME_REGEX.find(l)?.let { m ->
                                val hh = m.groupValues[1].toLongOrNull() ?: 0L
                                val mm = m.groupValues[2].toLongOrNull() ?: 0L
                                val ss = m.groupValues[3].toLongOrNull() ?: 0L
                                val cs = m.groupValues[4].toLongOrNull() ?: 0L
                                val currentMs = ((hh * 3600L + mm * 60L + ss) * 1000L) + (cs * 10L)
                                val frac = (currentMs.toFloat() / expectedDurationMs.toFloat()).coerceIn(0.02f, 0.98f)
                                onProgress(frac)
                            }
                        }
                    }
                }
                val exitCode = process.waitFor()
                val wasCancelled = !activeProcesses.containsKey(taskId)
                activeProcesses.remove(taskId)
                if (wasCancelled) {
                    runCatching { outputFile.delete() }
                    error("Cancelled")
                }
                if (exitCode != 0 || !outputFile.exists() || outputFile.length() <= 256L) {
                    runCatching { outputFile.delete() }
                    val fullStderr = fullLogs.toString().trim()
                    if (fullStderr.isNotBlank()) {
                        android.util.Log.e("FfmpegKitEngine", "FFmpeg failed (exit=$exitCode) cmd=${command.joinToString(" ")}\n$fullStderr")
                    }
                    val snippet = fullStderr.ifBlank { tailLogs.joinToString("\n") }
                    error("FFmpeg exited ($exitCode): $snippet")
                }
                onProgress(1f)
                outputFile
            } finally {
                activeProcesses.remove(taskId)
            }
        }
    }
}
