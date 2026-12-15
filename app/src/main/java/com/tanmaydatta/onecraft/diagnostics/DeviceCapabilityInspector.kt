package com.tanmaydatta.onecraft.diagnostics

import android.content.Context
import android.hardware.display.DisplayManager
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build
import android.view.Display
import androidx.core.content.pm.PackageInfoCompat
import com.tanmaydatta.onecraft.BuildConfig
import com.tanmaydatta.onecraft.data.local.VideoCodecPreference
import com.tanmaydatta.onecraft.nativecore.NativeCodecRadarInput
import com.tanmaydatta.onecraft.nativecore.NativeCodecRadarSummary
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import java.io.File
import kotlin.math.roundToInt

enum class CodecSupportLevel(val label: String) {
    HARDWARE("Hardware"),
    SOFTWARE_ONLY("Software only"),
    UNAVAILABLE("Unavailable")
}

enum class FiletypeCategory(val label: String) {
    VIDEO("Video"),
    AUDIO("Audio"),
    IMAGE("Image")
}

data class HdrDisplayProfile(
    val supportedStandards: List<String> = emptyList(),
    val maxLuminanceNits: Float? = null,
    val maxAverageLuminanceNits: Float? = null,
    val minLuminanceNits: Float? = null,
    val isWideColorGamut: Boolean = false
) {
    val isHdrCapable: Boolean get() = supportedStandards.isNotEmpty()
}

data class RawMediaCodecInfoEntry(
    val name: String,
    val canonicalName: String,
    val mimeType: String,
    val isEncoder: Boolean,
    val isVideo: Boolean,
    val isHardwareAccelerated: Boolean,
    val isVendor: Boolean,
    val isAlias: Boolean,
    val maxWidth: Int = 0,
    val maxHeight: Int = 0,
    val maxResolutionLabel: String? = null,
    val maxFrameRate: Int? = null,
    val bitrateRangeLabel: String? = null,
    val maxInstances: Int? = null,
    val supports8k: Boolean = false,
    val supports4k60: Boolean = false,
    val supports4k30: Boolean = false,
    val supports1440p60: Boolean = false,
    val supports1080p60: Boolean = false,
    val hdrProfiles: List<String> = emptyList(),
    val supports10Bit: Boolean = false
)

data class CodecCapability(
    val displayName: String,
    val shortBadge: String,
    val mimeType: String,
    val isAudio: Boolean,
    val decodeSupport: CodecSupportLevel,
    val encodeSupport: CodecSupportLevel,
    val primaryDecoderName: String? = null,
    val media3ExtensionNote: String? = null,
    val hardwareDecoders: List<String> = emptyList(),
    val softwareDecoders: List<String> = emptyList(),
    val maxResolutionLabel: String? = null,
    val maxWidth: Int = 0,
    val maxHeight: Int = 0,
    val maxFrameRate: Int? = null,
    val maxInstances: Int? = null,
    val primaryEncoderName: String? = null,
    val hardwareEncoders: List<String> = emptyList(),
    val softwareEncoders: List<String> = emptyList(),
    val bitrateRangeLabel: String? = null,
    val supports10Bit: Boolean = false,
    val hdrProfiles: List<String> = emptyList(),
    val supports8k: Boolean = false,
    val supports4k60: Boolean = false,
    val supports4k30: Boolean = false,
    val supports1440p60: Boolean = false,
    val supports1080p60: Boolean = false,
    val fileExtensions: List<String> = emptyList()
)

data class FiletypeCapability(
    val extension: String,
    val containerName: String,
    val mimeType: String,
    val category: FiletypeCategory,
    val decodeSupport: CodecSupportLevel,
    val encodeSupport: CodecSupportLevel,
    val engineNote: String,
    val relatedCodecs: List<String> = emptyList()
)

data class DeviceDiagnosticsReport(
    val deviceModel: String,
    val manufacturer: String,
    val androidVersion: String,
    val buildNumber: String,
    val kernelVersion: String,
    val supportedAbis: String,
    val displayResolution: String,
    val displayDensityDpi: Int,
    val refreshRateHz: Int,
    val hdrCapabilities: String,
    val hdrDisplayProfile: HdrDisplayProfile = HdrDisplayProfile(),
    val codecs: List<CodecCapability>,
    val rawMediaCodecs: List<RawMediaCodecInfoEntry> = emptyList(),
    val radarSummary: NativeCodecRadarSummary = OneCraftCoreBridge.computeCodecRadarSummary(
        NativeCodecRadarInput(false, 0, false, 0, false, 0, false, 0, 0, 0, 0, 0)
    ),
    val media3Av1ExtensionAvailable: Boolean,
    val appVersionLabel: String = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
    val appBuildType: String = BuildConfig.BUILD_TYPE,
    val installedFrom: String = "Direct install",
    val packageName: String = BuildConfig.APPLICATION_ID,
    val filetypeMatrix: List<FiletypeCapability> = emptyList(),
    val totalDiscoveredMediaCodecs: Int = 0,
    val scannedAtEpochMs: Long = System.currentTimeMillis()
) {
    val videoCodecs: List<CodecCapability>
        get() = codecs.filter { !it.isAudio }

    val audioCodecs: List<CodecCapability>
        get() = codecs.filter { it.isAudio }

    val hardwareVideoDecoderCount: Int
        get() = videoCodecs.count { it.decodeSupport == CodecSupportLevel.HARDWARE }

    val hardwareVideoEncoderCount: Int
        get() = videoCodecs.count { it.encodeSupport == CodecSupportLevel.HARDWARE }

    val hardwareAudioCodecCount: Int
        get() = audioCodecs.count {
            it.decodeSupport == CodecSupportLevel.HARDWARE || it.encodeSupport == CodecSupportLevel.HARDWARE
        }

    val playableFiletypeCount: Int
        get() = filetypeMatrix.count { it.decodeSupport != CodecSupportLevel.UNAVAILABLE }

    val av1Capability: CodecCapability?
        get() = codecs.firstOrNull { it.mimeType == "video/av01" }

    val isAv1SoftwareOnly: Boolean
        get() = av1Capability?.decodeSupport != CodecSupportLevel.HARDWARE

    fun recommendedAutoVideoCodec(): VideoCodecPreference {
        val hwMap = codecs.associate { it.mimeType to it.decodeSupport }
        return when {
            hwMap["video/av01"] == CodecSupportLevel.HARDWARE -> VideoCodecPreference.AV1
            hwMap["video/hevc"] == CodecSupportLevel.HARDWARE -> VideoCodecPreference.HEVC
            hwMap["video/x-vnd.on2.vp9"] == CodecSupportLevel.HARDWARE -> VideoCodecPreference.VP9
            else -> VideoCodecPreference.H264
        }
    }

    fun toClipboardSummary(): String = buildString {
        appendLine("OneCraft — Real-Time MediaCodecList & Filetype Diagnostics")
        appendLine("Device: $deviceModel")
        appendLine("Android: $androidVersion")
        appendLine("Build: $buildNumber")
        appendLine("Kernel: $kernelVersion")
        appendLine("CPU ABIs: $supportedAbis")
        appendLine("Total MediaCodecList Drivers: $totalDiscoveredMediaCodecs")
        appendLine()
        appendLine("Display:")
        appendLine("  Resolution: $displayResolution")
        appendLine("  Density: $displayDensityDpi dpi")
        appendLine("  Refresh rate: $refreshRateHz Hz")
        appendLine("  HDR: $hdrCapabilities")
        appendLine()
        appendLine("Video Codecs (Decode / Encode):")
        videoCodecs.forEach { codec ->
            val maxSpec = listOfNotNull(codec.maxResolutionLabel, codec.maxFrameRate?.let { "${it}fps" }, codec.bitrateRangeLabel)
                .joinToString(" • ")
                .takeIf { it.isNotBlank() }
                ?.let { " [$it]" }
                .orEmpty()
            appendLine("  ${codec.shortBadge}: ${codec.decodeSupport.label} • Encode: ${codec.encodeSupport.label}$maxSpec")
        }
        appendLine("  Media3 dav1d extension: ${if (media3Av1ExtensionAvailable) "Active" else "Inactive"}")
        appendLine()
        appendLine("Audio Codecs (Decode / Encode):")
        audioCodecs.forEach { codec ->
            val driver = codec.primaryDecoderName?.let { " ($it)" }.orEmpty()
            appendLine("  ${codec.shortBadge} [${codec.mimeType}]: Decode=${codec.decodeSupport.label}, Encode=${codec.encodeSupport.label}$driver")
        }
        if (filetypeMatrix.isNotEmpty()) {
            appendLine()
            appendLine("Filetypes & Container Matrix:")
            filetypeMatrix.forEach { ft ->
                appendLine("  ${ft.extension} (${ft.containerName}): Play=${ft.decodeSupport.label}, Export=${ft.encodeSupport.label} — ${ft.engineNote}")
            }
        }
        appendLine()
        appendLine("App:")
        appendLine("  Version: $appVersionLabel")
        appendLine("  Build type: $appBuildType")
        appendLine("  Installed from: $installedFrom")
        appendLine("  Package: $packageName")
    }.trim()
}

object DeviceCapabilityInspector {

    private data class TargetCodecSpec(
        val displayName: String,
        val shortBadge: String,
        val mimeType: String,
        val isAudio: Boolean,
        val fileExtensions: List<String>
    )

    private val inspectedCodecs = listOf(
        // Video Codecs
        TargetCodecSpec("AV1 (AOMedia)", "AV1", "video/av01", isAudio = false, fileExtensions = listOf(".mp4", ".mkv", ".webm")),
        TargetCodecSpec("HEVC / H.265", "HEVC", "video/hevc", isAudio = false, fileExtensions = listOf(".mp4", ".mkv", ".mov")),
        TargetCodecSpec("VP9", "VP9", "video/x-vnd.on2.vp9", isAudio = false, fileExtensions = listOf(".webm", ".mkv")),
        TargetCodecSpec("H.264 / AVC", "H.264", "video/avc", isAudio = false, fileExtensions = listOf(".mp4", ".mkv", ".mov")),
        TargetCodecSpec("VP8", "VP8", "video/x-vnd.on2.vp8", isAudio = false, fileExtensions = listOf(".webm", ".mkv")),
        TargetCodecSpec("MPEG-4 Visual", "MP4V", "video/mp4v-es", isAudio = false, fileExtensions = listOf(".mp4", ".avi", ".mkv")),
        TargetCodecSpec("Dolby Vision", "DoVi", "video/dolby-vision", isAudio = false, fileExtensions = listOf(".mp4", ".mkv", ".mov")),
        // Audio Codecs
        TargetCodecSpec("Opus", "OPUS", "audio/opus", isAudio = true, fileExtensions = listOf(".opus", ".webm", ".mkv", ".ogg")),
        TargetCodecSpec("AAC (LC / HE)", "AAC", "audio/mp4a-latm", isAudio = true, fileExtensions = listOf(".m4a", ".mp4", ".aac")),
        TargetCodecSpec("FLAC Lossless", "FLAC", "audio/flac", isAudio = true, fileExtensions = listOf(".flac", ".mkv")),
        TargetCodecSpec("MP3 (MPEG-1 L3)", "MP3", "audio/mpeg", isAudio = true, fileExtensions = listOf(".mp3")),
        TargetCodecSpec("Ogg Vorbis", "OGG", "audio/vorbis", isAudio = true, fileExtensions = listOf(".ogg", ".webm")),
        TargetCodecSpec("AOMedia IAMF", "IAMF", "audio/iamf", isAudio = true, fileExtensions = listOf(".mp4", ".iamf")),
        TargetCodecSpec("Dolby AC-3", "AC-3", "audio/ac3", isAudio = true, fileExtensions = listOf(".mkv", ".mp4", ".ac3")),
        TargetCodecSpec("Dolby E-AC-3", "E-AC3", "audio/eac3", isAudio = true, fileExtensions = listOf(".mkv", ".mp4", ".eac3"))
    )

    fun isMedia3Av1DecoderPresent(): Boolean {
        val candidates = listOf(
            "io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory",
            "androidx.media3.decoder.av1.Libdav1dVideoRenderer",
            "androidx.media3.decoder.av1.Libgav1VideoRenderer"
        )
        return candidates.any { className ->
            runCatching {
                Class.forName(className)
                true
            }.getOrDefault(false)
        }
    }

    fun isMedia3IamfDecoderPresent(): Boolean {
        val candidates = listOf(
            "androidx.media3.decoder.iamf.IamfAudioRenderer",
            "androidx.media3.decoder.iamf.IamfLibrary"
        )
        return candidates.any { className ->
            runCatching {
                Class.forName(className)
                true
            }.getOrDefault(false)
        }
    }

    fun isBundledFfmpegPresent(): Boolean {
        val candidates = listOf(
            "com.yausername.ffmpeg.FFmpeg",
            "com.tanmaydatta.onecraft.converter.FfmpegKitEngine"
        )
        return candidates.any { className ->
            runCatching {
                Class.forName(className)
                true
            }.getOrDefault(false)
        }
    }

    fun inspect(context: Context): DeviceDiagnosticsReport {
        val allCodecs = runCatching {
            MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos.toList()
        }.getOrDefault(emptyList())

        val media3Av1Present = isMedia3Av1DecoderPresent()
        val media3IamfPresent = isMedia3IamfDecoderPresent()
        val ffmpegPresent = isBundledFfmpegPresent()

        val codecReports = inspectedCodecs.map { spec ->
            val matchingDecoders = allCodecs.filter { info ->
                !info.isEncoder && info.supportedTypes.any { it.equals(spec.mimeType, ignoreCase = true) }
            }
            val matchingEncoders = allCodecs.filter { info ->
                info.isEncoder && info.supportedTypes.any { it.equals(spec.mimeType, ignoreCase = true) }
            }

            val hwDecoders = matchingDecoders.filter { isHardwareAccelerated(it) }
            val swDecoders = matchingDecoders.filter { !isHardwareAccelerated(it) }
            val hwDecoder = hwDecoders.firstOrNull()
            val swDecoder = swDecoders.firstOrNull()

            val hwEncoders = matchingEncoders.filter { isHardwareAccelerated(it) }
            val swEncoders = matchingEncoders.filter { !isHardwareAccelerated(it) }
            val hwEncoder = hwEncoders.firstOrNull()
            val swEncoder = swEncoders.firstOrNull()

            val decodeLevel = when {
                hwDecoder != null -> CodecSupportLevel.HARDWARE
                swDecoder != null -> CodecSupportLevel.SOFTWARE_ONLY
                spec.mimeType == "video/av01" && media3Av1Present -> CodecSupportLevel.SOFTWARE_ONLY
                spec.mimeType == "audio/iamf" && media3IamfPresent -> CodecSupportLevel.SOFTWARE_ONLY
                (spec.mimeType == "audio/ac3" || spec.mimeType == "audio/eac3" || spec.mimeType == "audio/flac") && media3Av1Present ->
                    CodecSupportLevel.SOFTWARE_ONLY
                else -> CodecSupportLevel.UNAVAILABLE
            }

            val encodeLevel = when {
                hwEncoder != null -> CodecSupportLevel.HARDWARE
                swEncoder != null -> CodecSupportLevel.SOFTWARE_ONLY
                ffmpegPresent && spec.mimeType in setOf("audio/opus", "audio/flac", "audio/mpeg", "audio/mp4a-latm", "video/avc", "video/hevc") ->
                    CodecSupportLevel.SOFTWARE_ONLY
                else -> CodecSupportLevel.UNAVAILABLE
            }

            val primaryInfo = hwDecoder ?: swDecoder ?: hwEncoder ?: swEncoder
            val videoDetail = if (!spec.isAudio && primaryInfo != null) {
                extractVideoCapabilities(primaryInfo, spec.mimeType)
            } else {
                VideoCapabilityDetail()
            }
            val audioBitrate = if (spec.isAudio && primaryInfo != null) {
                extractAudioBitrateLabel(primaryInfo, spec.mimeType)
            } else {
                null
            }

            val primaryDecoder = hwDecoder?.name
                ?: swDecoder?.name
                ?: when {
                    spec.mimeType == "video/av01" && media3Av1Present -> "NextLib / Media3 dav1d (SW)"
                    spec.mimeType == "audio/iamf" && media3IamfPresent -> "Media3 IamfAudioRenderer (SW)"
                    (spec.mimeType == "audio/ac3" || spec.mimeType == "audio/eac3") && media3Av1Present -> "NextLib FFmpeg Audio (SW)"
                    else -> null
                }

            val primaryEncoder = hwEncoder?.name
                ?: swEncoder?.name
                ?: if (encodeLevel == CodecSupportLevel.SOFTWARE_ONLY && ffmpegPresent) {
                    "Bundled FFmpegKit Encoder (SW)"
                } else null

            val swDecoderNames = buildList {
                addAll(swDecoders.map { it.name }.distinct())
                if (spec.mimeType == "video/av01" && media3Av1Present) {
                    add("NextLib FFmpeg / dav1d (Media3)")
                }
                if (spec.mimeType == "audio/iamf" && media3IamfPresent) {
                    add("Media3 IamfAudioRenderer")
                }
                if ((spec.mimeType == "audio/ac3" || spec.mimeType == "audio/eac3") && media3Av1Present) {
                    add("NextLib FFmpeg Audio Decoder")
                }
            }

            val swEncoderNames = buildList {
                addAll(swEncoders.map { it.name }.distinct())
                if (swEncoders.isEmpty() && hwEncoders.isEmpty() && encodeLevel == CodecSupportLevel.SOFTWARE_ONLY && ffmpegPresent) {
                    add("Bundled FFmpegKit Software Encoder")
                }
            }

            val extNote = when {
                spec.mimeType == "video/av01" && decodeLevel != CodecSupportLevel.HARDWARE && media3Av1Present ->
                    "Accelerated via Media3 NextLib / dav1d software extension"
                spec.mimeType == "audio/iamf" && decodeLevel != CodecSupportLevel.HARDWARE && media3IamfPresent ->
                    "Decoded via Media3 IamfAudioRenderer software extension"
                (spec.mimeType == "audio/ac3" || spec.mimeType == "audio/eac3") && decodeLevel != CodecSupportLevel.HARDWARE && media3Av1Present ->
                    "Decoded via NextLib FFmpeg audio extension"
                else -> null
            }

            CodecCapability(
                displayName = spec.displayName,
                shortBadge = spec.shortBadge,
                mimeType = spec.mimeType,
                isAudio = spec.isAudio,
                decodeSupport = decodeLevel,
                encodeSupport = encodeLevel,
                primaryDecoderName = primaryDecoder,
                media3ExtensionNote = extNote,
                hardwareDecoders = hwDecoders.map { it.name }.distinct(),
                softwareDecoders = swDecoderNames,
                maxResolutionLabel = videoDetail.maxResolutionLabel,
                maxWidth = videoDetail.maxWidth,
                maxHeight = videoDetail.maxHeight,
                maxFrameRate = videoDetail.maxFrameRate,
                maxInstances = videoDetail.maxInstances,
                primaryEncoderName = primaryEncoder,
                hardwareEncoders = hwEncoders.map { it.name }.distinct(),
                softwareEncoders = swEncoderNames,
                bitrateRangeLabel = videoDetail.bitrateLabel ?: audioBitrate,
                supports10Bit = videoDetail.supports10Bit,
                hdrProfiles = videoDetail.hdrProfiles,
                supports8k = videoDetail.supports8k,
                supports4k60 = videoDetail.supports4k60,
                supports4k30 = videoDetail.supports4k30,
                supports1440p60 = videoDetail.supports1440p60,
                supports1080p60 = videoDetail.supports1080p60,
                fileExtensions = spec.fileExtensions
            )
        }

        val rawCodecEntries = buildRawMediaCodecEntries(allCodecs)

        val filetypeMatrix = buildFiletypeMatrix(
            codecs = codecReports,
            sdkInt = Build.VERSION.SDK_INT,
            media3NextLibAvailable = media3Av1Present,
            ffmpegAvailable = ffmpegPresent
        )

        val dm = context.resources.displayMetrics
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val defaultDisplay = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)

        val displayDetails = extractDisplayDetails(defaultDisplay, dm.widthPixels, dm.heightPixels)

        val byMime = codecReports.associateBy { it.mimeType }
        val av1Cap = byMime["video/av01"]
        val hevcCap = byMime["video/hevc"]
        val vp9Cap = byMime["video/x-vnd.on2.vp9"]
        val h264Cap = byMime["video/avc"]
        val radarSummary = OneCraftCoreBridge.computeCodecRadarSummary(
            NativeCodecRadarInput(
                av1Hw = av1Cap?.decodeSupport == CodecSupportLevel.HARDWARE,
                av1MaxHeight = av1Cap?.maxHeight ?: 0,
                hevcHw = hevcCap?.decodeSupport == CodecSupportLevel.HARDWARE,
                hevcMaxHeight = hevcCap?.maxHeight ?: 0,
                vp9Hw = vp9Cap?.decodeSupport == CodecSupportLevel.HARDWARE,
                vp9MaxHeight = vp9Cap?.maxHeight ?: 0,
                h264Hw = h264Cap?.decodeSupport == CodecSupportLevel.HARDWARE,
                h264MaxHeight = h264Cap?.maxHeight ?: 0,
                hdrStandardsCount = displayDetails.hdrProfile.supportedStandards.size,
                tenBitDecodersCount = codecReports.count { !it.isAudio && (it.supports10Bit || it.hdrProfiles.isNotEmpty()) },
                audioCodecsSupported = codecReports.count { it.isAudio && it.decodeSupport != CodecSupportLevel.UNAVAILABLE },
                maxVideoFps = codecReports.mapNotNull { it.maxFrameRate }.maxOrNull() ?: 60
            )
        )

        val pkgInfo = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
        val vName = pkgInfo?.versionName ?: BuildConfig.VERSION_NAME
        val vCode = pkgInfo?.let { PackageInfoCompat.getLongVersionCode(it) } ?: BuildConfig.VERSION_CODE.toLong()
        val installer = resolveInstallerPackage(context)

        return DeviceDiagnosticsReport(
            deviceModel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}".trim(),
            manufacturer = Build.MANUFACTURER,
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            buildNumber = Build.DISPLAY.ifBlank { Build.ID },
            kernelVersion = readKernelVersion(),
            supportedAbis = Build.SUPPORTED_ABIS.joinToString(", ").ifBlank { "unknown" },
            displayResolution = "${displayDetails.width} × ${displayDetails.height}",
            displayDensityDpi = dm.densityDpi,
            refreshRateHz = displayDetails.refreshRateHz,
            hdrCapabilities = displayDetails.hdrLabel,
            hdrDisplayProfile = displayDetails.hdrProfile,
            codecs = codecReports,
            rawMediaCodecs = rawCodecEntries,
            radarSummary = radarSummary,
            media3Av1ExtensionAvailable = media3Av1Present,
            appVersionLabel = "$vName ($vCode)",
            appBuildType = "github ${BuildConfig.BUILD_TYPE}",
            installedFrom = installer,
            packageName = context.packageName,
            filetypeMatrix = filetypeMatrix,
            totalDiscoveredMediaCodecs = allCodecs.size,
            scannedAtEpochMs = System.currentTimeMillis()
        )
    }

    /**
     * Pure, JVM-testable container & filetype capability matrix derived from live MediaCodecList
     * codec capabilities + MediaMuxer / NextLib / FFmpegKit availability.
     */
    fun buildFiletypeMatrix(
        codecs: List<CodecCapability>,
        sdkInt: Int = Build.VERSION.SDK_INT,
        media3NextLibAvailable: Boolean = true,
        ffmpegAvailable: Boolean = true
    ): List<FiletypeCapability> {
        val byMime = codecs.associateBy { it.mimeType }
        fun bestDecode(vararg mimes: String): CodecSupportLevel {
            val levels = mimes.mapNotNull { byMime[it]?.decodeSupport }
            return when {
                CodecSupportLevel.HARDWARE in levels -> CodecSupportLevel.HARDWARE
                CodecSupportLevel.SOFTWARE_ONLY in levels -> CodecSupportLevel.SOFTWARE_ONLY
                else -> CodecSupportLevel.UNAVAILABLE
            }
        }
        fun bestEncode(vararg mimes: String): CodecSupportLevel {
            val levels = mimes.mapNotNull { byMime[it]?.encodeSupport }
            return when {
                CodecSupportLevel.HARDWARE in levels -> CodecSupportLevel.HARDWARE
                CodecSupportLevel.SOFTWARE_ONLY in levels -> CodecSupportLevel.SOFTWARE_ONLY
                else -> CodecSupportLevel.UNAVAILABLE
            }
        }

        val mp4Decode = bestDecode("video/avc", "video/hevc", "video/av01")
        val mp4Encode = bestEncode("video/avc", "video/hevc")
        val mkvDecode = bestDecode("video/hevc", "video/avc", "video/av01", "video/x-vnd.on2.vp9")
        val mkvEncode = if (ffmpegAvailable) {
            if (bestEncode("video/hevc", "video/avc") == CodecSupportLevel.HARDWARE) CodecSupportLevel.HARDWARE
            else CodecSupportLevel.SOFTWARE_ONLY
        } else bestEncode("video/avc")
        val webmDecode = bestDecode("video/x-vnd.on2.vp9", "video/av01", "video/x-vnd.on2.vp8")
        val webmEncode = bestEncode("video/x-vnd.on2.vp9", "video/x-vnd.on2.vp8")
        val movDecode = bestDecode("video/hevc", "video/avc")
        val movEncode = bestEncode("video/hevc", "video/avc")

        val m4aDecode = bestDecode("audio/mp4a-latm")
        val m4aEncode = bestEncode("audio/mp4a-latm")
        val opusDecode = bestDecode("audio/opus", "audio/vorbis")
        val opusEncode = bestEncode("audio/opus", "audio/vorbis")
        val flacDecode = bestDecode("audio/flac")
        val flacEncode = bestEncode("audio/flac")
        val mp3Decode = bestDecode("audio/mpeg")
        val mp3Encode = bestEncode("audio/mpeg")

        val avifDecode = when {
            byMime["video/av01"]?.decodeSupport == CodecSupportLevel.HARDWARE && sdkInt >= 31 -> CodecSupportLevel.HARDWARE
            sdkInt >= 31 || media3NextLibAvailable -> CodecSupportLevel.SOFTWARE_ONLY
            else -> CodecSupportLevel.UNAVAILABLE
        }
        val webpDecode = CodecSupportLevel.HARDWARE
        val webpEncode = if (sdkInt >= 30) CodecSupportLevel.HARDWARE else CodecSupportLevel.SOFTWARE_ONLY

        return listOf(
            FiletypeCapability(
                extension = ".MP4",
                containerName = "MPEG-4 Container",
                mimeType = "video/mp4",
                category = FiletypeCategory.VIDEO,
                decodeSupport = mp4Decode,
                encodeSupport = mp4Encode,
                engineNote = "Media3 ExoPlayer + MediaMuxer + FFmpeg cover-art mux",
                relatedCodecs = listOf("H.264", "HEVC", "AV1", "AAC")
            ),
            FiletypeCapability(
                extension = ".MKV",
                containerName = "Matroska Video",
                mimeType = "video/x-matroska",
                category = FiletypeCategory.VIDEO,
                decodeSupport = if (mkvDecode == CodecSupportLevel.UNAVAILABLE && media3NextLibAvailable) CodecSupportLevel.SOFTWARE_ONLY else mkvDecode,
                encodeSupport = mkvEncode,
                engineNote = "Media3 MatroskaExtractor + NextLib + FFmpegKit remux",
                relatedCodecs = listOf("HEVC", "AV1", "VP9", "Opus", "AC-3")
            ),
            FiletypeCapability(
                extension = ".WEBM",
                containerName = "WebM Open Media",
                mimeType = "video/webm",
                category = FiletypeCategory.VIDEO,
                decodeSupport = webmDecode,
                encodeSupport = if (webmEncode == CodecSupportLevel.UNAVAILABLE && ffmpegAvailable) CodecSupportLevel.SOFTWARE_ONLY else webmEncode,
                engineNote = "Media3 + MediaMuxer WebM + Opus audio stream",
                relatedCodecs = listOf("VP9", "AV1", "VP8", "Opus")
            ),
            FiletypeCapability(
                extension = ".MOV",
                containerName = "QuickTime Movie",
                mimeType = "video/quicktime",
                category = FiletypeCategory.VIDEO,
                decodeSupport = movDecode,
                encodeSupport = movEncode,
                engineNote = "Media3 Mp4Extractor + hardware video playback/export",
                relatedCodecs = listOf("HEVC", "H.264", "AAC")
            ),
            FiletypeCapability(
                extension = ".M4A",
                containerName = "MPEG-4 Audio",
                mimeType = "audio/mp4",
                category = FiletypeCategory.AUDIO,
                decodeSupport = m4aDecode,
                encodeSupport = m4aEncode,
                engineNote = "Native Android AAC + ID3/MP4 cover embedding",
                relatedCodecs = listOf("AAC")
            ),
            FiletypeCapability(
                extension = ".OPUS",
                containerName = "Opus / OGG Audio",
                mimeType = "audio/ogg",
                category = FiletypeCategory.AUDIO,
                decodeSupport = opusDecode,
                encodeSupport = if (opusEncode == CodecSupportLevel.UNAVAILABLE && ffmpegAvailable) CodecSupportLevel.SOFTWARE_ONLY else opusEncode,
                engineNote = "High-efficiency WebM/OGG Opus audio pipeline",
                relatedCodecs = listOf("OPUS", "OGG")
            ),
            FiletypeCapability(
                extension = ".FLAC",
                containerName = "Free Lossless Audio",
                mimeType = "audio/flac",
                category = FiletypeCategory.AUDIO,
                decodeSupport = flacDecode,
                encodeSupport = if (flacEncode == CodecSupportLevel.UNAVAILABLE && ffmpegAvailable) CodecSupportLevel.SOFTWARE_ONLY else flacEncode,
                engineNote = "Bit-perfect lossless decode + FFmpeg transcode",
                relatedCodecs = listOf("FLAC")
            ),
            FiletypeCapability(
                extension = ".MP3",
                containerName = "MPEG Layer-3 Audio",
                mimeType = "audio/mpeg",
                category = FiletypeCategory.AUDIO,
                decodeSupport = mp3Decode,
                encodeSupport = if (mp3Encode == CodecSupportLevel.UNAVAILABLE && ffmpegAvailable) CodecSupportLevel.SOFTWARE_ONLY else mp3Encode,
                engineNote = "Universal playback + FFmpegKit 320 kbps MP3 export",
                relatedCodecs = listOf("MP3")
            ),
            FiletypeCapability(
                extension = ".AVIF",
                containerName = "AV1 Image Format",
                mimeType = "image/avif",
                category = FiletypeCategory.IMAGE,
                decodeSupport = avifDecode,
                encodeSupport = CodecSupportLevel.UNAVAILABLE,
                engineNote = "Android platform AV1 still decode",
                relatedCodecs = listOf("AV1")
            ),
            FiletypeCapability(
                extension = ".WEBP",
                containerName = "WebP Lossy / Lossless",
                mimeType = "image/webp",
                category = FiletypeCategory.IMAGE,
                decodeSupport = webpDecode,
                encodeSupport = webpEncode,
                engineNote = "Native Android Bitmap.CompressFormat.WEBP_LOSSY/LOSSLESS",
                relatedCodecs = listOf("VP8")
            )
        )
    }

    internal fun formatBitrateRange(upperBps: Int): String? {
        if (upperBps <= 0) return null
        return when {
            upperBps >= 1_000_000 -> "${(upperBps / 1_000_000.0).roundToInt()} Mbps max"
            upperBps >= 1_000 -> "${upperBps / 1_000} kbps max"
            else -> "$upperBps bps"
        }
    }

    private fun resolveInstallerPackage(context: Context): String {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getInstallerPackageName(context.packageName)
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Direct APK / Sideload"
    }

    fun isAv1SoftwareOnly(context: Context): Boolean = inspect(context).isAv1SoftwareOnly

    fun recommendedAutoVideoCodec(context: Context): VideoCodecPreference =
        inspect(context).recommendedAutoVideoCodec()

    internal fun isHardwareAccelerated(info: MediaCodecInfo): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (info.isHardwareAccelerated) return true
            if (info.isSoftwareOnly) return false
        }
        val lower = info.name.lowercase()
        val isSoftwareName = lower.startsWith("omx.google.") ||
            lower.startsWith("c2.android.") ||
            lower.contains(".sw.") ||
            lower.contains("ffmpeg") ||
            lower.contains("dav1d") ||
            lower.contains("gav1")
        return !isSoftwareName
    }

    private fun buildRawMediaCodecEntries(allCodecs: List<MediaCodecInfo>): List<RawMediaCodecInfoEntry> {
        val entries = mutableListOf<RawMediaCodecInfoEntry>()
        for (info in allCodecs) {
            val isAlias = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) info.isAlias else false
            if (isAlias) continue
            val isVendor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) info.isVendor else isHardwareAccelerated(info)
            val canonical = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) info.canonicalName else info.name
            val isHw = isHardwareAccelerated(info)
            for (mime in info.supportedTypes) {
                val isVideo = mime.startsWith("video/", ignoreCase = true)
                val isAudio = mime.startsWith("audio/", ignoreCase = true)
                if (!isVideo && !isAudio) continue
                val vDetail = if (isVideo) extractVideoCapabilities(info, mime) else VideoCapabilityDetail()
                val aBitrate = if (isAudio) extractAudioBitrateLabel(info, mime) else null
                val maxInst = if (!isVideo) {
                    runCatching { info.getCapabilitiesForType(mime)?.maxSupportedInstances?.takeIf { it > 0 } }.getOrNull()
                } else {
                    vDetail.maxInstances
                }
                entries += RawMediaCodecInfoEntry(
                    name = info.name,
                    canonicalName = canonical,
                    mimeType = mime.lowercase(),
                    isEncoder = info.isEncoder,
                    isVideo = isVideo,
                    isHardwareAccelerated = isHw,
                    isVendor = isVendor,
                    isAlias = false,
                    maxWidth = vDetail.maxWidth,
                    maxHeight = vDetail.maxHeight,
                    maxResolutionLabel = vDetail.maxResolutionLabel,
                    maxFrameRate = vDetail.maxFrameRate,
                    bitrateRangeLabel = vDetail.bitrateLabel ?: aBitrate,
                    maxInstances = maxInst,
                    supports8k = vDetail.supports8k,
                    supports4k60 = vDetail.supports4k60,
                    supports4k30 = vDetail.supports4k30,
                    supports1440p60 = vDetail.supports1440p60,
                    supports1080p60 = vDetail.supports1080p60,
                    hdrProfiles = vDetail.hdrProfiles,
                    supports10Bit = vDetail.supports10Bit
                )
            }
        }
        return entries.sortedWith(
            compareByDescending<RawMediaCodecInfoEntry> { !it.isEncoder }
                .thenByDescending { it.isVideo }
                .thenByDescending { it.isHardwareAccelerated }
                .thenByDescending { it.maxHeight }
                .thenBy { it.name }
        )
    }

    private data class VideoCapabilityDetail(
        val maxResolutionLabel: String? = null,
        val maxWidth: Int = 0,
        val maxHeight: Int = 0,
        val maxFrameRate: Int? = null,
        val bitrateLabel: String? = null,
        val maxInstances: Int? = null,
        val supports10Bit: Boolean = false,
        val hdrProfiles: List<String> = emptyList(),
        val supports8k: Boolean = false,
        val supports4k60: Boolean = false,
        val supports4k30: Boolean = false,
        val supports1440p60: Boolean = false,
        val supports1080p60: Boolean = false
    )

    private fun extractVideoCapabilities(info: MediaCodecInfo, mimeType: String): VideoCapabilityDetail {
        return runCatching {
            val caps = info.getCapabilitiesForType(mimeType) ?: return VideoCapabilityDetail()
            val vCaps = caps.videoCapabilities ?: return VideoCapabilityDetail()
            val maxW = vCaps.supportedWidths.upper
            val maxH = vCaps.supportedHeights.upper
            val maxFps = vCaps.supportedFrameRates.upper
            val bitrateLabel = formatBitrateRange(vCaps.bitrateRange.upper)
            val maxInstances = caps.maxSupportedInstances.takeIf { it > 0 }
            val tier = when {
                maxW >= 7680 || maxH >= 4320 -> "8K UHD"
                maxW >= 3840 || maxH >= 2160 -> "4K UHD"
                maxW >= 2560 || maxH >= 1440 -> "1440p QHD"
                maxW >= 1920 || maxH >= 1080 -> "1080p FHD"
                else -> "${maxW}×${maxH}"
            }
            val label = "$tier (${maxW}×${maxH})"
            val supports8k = runCatching { vCaps.isSizeSupported(7680, 4320) || vCaps.isSizeSupported(4320, 7680) }.getOrDefault(false)
            val supports4k60 = runCatching { vCaps.areSizeAndRateSupported(3840, 2160, 60.0) }.getOrDefault(false)
            val supports4k30 = supports4k60 || runCatching { vCaps.areSizeAndRateSupported(3840, 2160, 30.0) || vCaps.isSizeSupported(3840, 2160) }.getOrDefault(false)
            val supports1440p60 = runCatching { vCaps.areSizeAndRateSupported(2560, 1440, 60.0) }.getOrDefault(false)
            val supports1080p60 = runCatching { vCaps.areSizeAndRateSupported(1920, 1080, 60.0) }.getOrDefault(false)

            val hdrProfiles = linkedSetOf<String>()
            var has10Bit = false
            caps.profileLevels.orEmpty().forEach { pl ->
                when (mimeType.lowercase()) {
                    "video/hevc" -> {
                        if (pl.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10) {
                            has10Bit = true
                        }
                        if (pl.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10) {
                            has10Bit = true
                            hdrProfiles += "HDR10"
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                            pl.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10Plus
                        ) {
                            has10Bit = true
                            hdrProfiles += "HDR10+"
                        }
                    }
                    "video/av01" -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            if (pl.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10) {
                                has10Bit = true
                            }
                            if (pl.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10HDR10) {
                                has10Bit = true
                                hdrProfiles += "HDR10"
                            }
                            if (pl.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10HDR10Plus) {
                                has10Bit = true
                                hdrProfiles += "HDR10+"
                            }
                        }
                    }
                    "video/x-vnd.on2.vp9" -> {
                        if (pl.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile2 ||
                            pl.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile3
                        ) {
                            has10Bit = true
                        }
                        if (pl.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile2HDR ||
                            pl.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile3HDR
                        ) {
                            has10Bit = true
                            hdrProfiles += "HDR10 / HLG"
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                            (pl.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile2HDR10Plus ||
                                pl.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile3HDR10Plus)
                        ) {
                            has10Bit = true
                            hdrProfiles += "HDR10+"
                        }
                    }
                    "video/dolby-vision" -> {
                        has10Bit = true
                        hdrProfiles += "Dolby Vision"
                    }
                }
            }
            if (has10Bit && hdrProfiles.isEmpty()) {
                hdrProfiles += "10-bit"
            }

            VideoCapabilityDetail(
                maxResolutionLabel = label,
                maxWidth = maxW,
                maxHeight = maxH,
                maxFrameRate = maxFps.takeIf { it in 1..240 },
                bitrateLabel = bitrateLabel,
                maxInstances = maxInstances,
                supports10Bit = has10Bit,
                hdrProfiles = hdrProfiles.toList(),
                supports8k = supports8k,
                supports4k60 = supports4k60,
                supports4k30 = supports4k30,
                supports1440p60 = supports1440p60,
                supports1080p60 = supports1080p60
            )
        }.getOrDefault(VideoCapabilityDetail())
    }

    private fun extractAudioBitrateLabel(info: MediaCodecInfo, mimeType: String): String? {
        return runCatching {
            val aCaps = info.getCapabilitiesForType(mimeType)?.audioCapabilities ?: return null
            formatBitrateRange(aCaps.bitrateRange.upper)
        }.getOrNull()
    }

    private data class DisplayDetails(
        val width: Int,
        val height: Int,
        val refreshRateHz: Int,
        val hdrLabel: String,
        val hdrProfile: HdrDisplayProfile
    )

    private fun extractDisplayDetails(
        display: Display?,
        fallbackWidth: Int,
        fallbackHeight: Int
    ): DisplayDetails {
        val mode = display?.mode
        val w = mode?.physicalWidth?.takeIf { it > 0 } ?: fallbackWidth
        val h = mode?.physicalHeight?.takeIf { it > 0 } ?: fallbackHeight
        val hz = (mode?.refreshRate ?: display?.refreshRate ?: 60f).roundToInt().coerceAtLeast(30)

        val hdrLabels = mutableListOf<String>()
        var maxLum: Float? = null
        var maxAvgLum: Float? = null
        var minLum: Float? = null
        var wideGamut = false

        if (display != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                wideGamut = runCatching { display.isWideColorGamut }.getOrDefault(false)
            }
            @Suppress("DEPRECATION")
            val hdrCaps = runCatching { display.hdrCapabilities }.getOrNull()
            if (hdrCaps != null) {
                maxLum = hdrCaps.desiredMaxLuminance.takeIf { it > 0f && it.isFinite() }
                maxAvgLum = hdrCaps.desiredMaxAverageLuminance.takeIf { it > 0f && it.isFinite() }
                minLum = hdrCaps.desiredMinLuminance.takeIf { it >= 0f && it.isFinite() }
            }
            @Suppress("DEPRECATION")
            val supportedTypes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                display.mode?.supportedHdrTypes ?: hdrCaps?.supportedHdrTypes
            } else {
                hdrCaps?.supportedHdrTypes
            } ?: IntArray(0)

            supportedTypes.forEach { type ->
                when (type) {
                    Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> hdrLabels += "Dolby Vision"
                    Display.HdrCapabilities.HDR_TYPE_HDR10 -> hdrLabels += "HDR10"
                    Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS -> hdrLabels += "HDR10+"
                    Display.HdrCapabilities.HDR_TYPE_HLG -> hdrLabels += "HLG"
                }
            }
        }
        val distinctHdr = hdrLabels.distinct()
        val hdrText = if (distinctHdr.isEmpty()) "SDR only (No HDR)" else distinctHdr.joinToString(" • ")
        return DisplayDetails(
            width = w,
            height = h,
            refreshRateHz = hz,
            hdrLabel = hdrText,
            hdrProfile = HdrDisplayProfile(
                supportedStandards = distinctHdr,
                maxLuminanceNits = maxLum,
                maxAverageLuminanceNits = maxAvgLum,
                minLuminanceNits = minLum,
                isWideColorGamut = wideGamut
            )
        )
    }

    private fun readKernelVersion(): String {
        val procVersion = runCatching {
            val f = File("/proc/version")
            if (f.exists() && f.canRead()) {
                f.readText().trim().lineSequence().firstOrNull()?.take(96)
            } else null
        }.getOrNull()
        return procVersion?.takeIf { it.isNotBlank() }
            ?: System.getProperty("os.version")?.takeIf { it.isNotBlank() }
            ?: "Linux"
    }
}
