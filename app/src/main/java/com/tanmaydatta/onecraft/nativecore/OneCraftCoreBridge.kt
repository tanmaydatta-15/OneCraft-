/*
 * OneCraft — Unified Offline-First Media & Document Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Unified Kotlin JNI facade to the 9-crate Rust Native Core Workspace
 * (`libonecraft_core.so` from `crates/onecraft-core`)
 * with bit-identical pure-Kotlin fallbacks whenever the precompiled native shared library is absent.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.nativecore

import com.tanmaydatta.onecraft.docs.BatesStampConfig
import com.tanmaydatta.onecraft.docs.DiffLineKind
import com.tanmaydatta.onecraft.docs.PdfTextDiffLine
import com.tanmaydatta.onecraft.docs.QrCodeMatrix
import java.net.URLEncoder
import java.security.MessageDigest
import kotlin.math.abs

data class RustCoreModuleInfo(
    val id: String,
    val name: String,
    val runtime: String,
    val path: String = "crates/$id"
)

data class NativeMediaSearchInput(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = ""
)

data class NativeRankedHit(
    val id: String,
    val score: Int
)

data class NativeLyricLine(
    val timeMs: Long,
    val text: String
)

data class OfflineSummaryResult(
    val headline: String,
    val bullets: List<String>,
    val keywords: List<String>,
    val sentenceCount: Int
)

data class NativePdfHeaderInfo(
    val validPdf: Boolean,
    val version: String,
    val estimatedPages: Int,
    val encrypted: Boolean,
    val hasEof: Boolean,
    val title: String? = null,
    val author: String? = null
)

data class NativeCodecScore(
    val codec: String,
    val score: Int,
    val tier: String,
    val notes: String
)

data class NativeDocumentClassification(
    val category: String,
    val mimeType: String,
    val badge: String
)

data class NativeDocumentDedupKey(
    val id: String,
    val canonicalPath: String,
    val displayName: String,
    val sizeBytes: Long,
    val modifiedAt: Long
)

data class NativeVideoConvertRequest(
    val sourceName: String,
    val sourceWidth: Int,
    val sourceHeight: Int,
    val sourceDurationMs: Long,
    val sourceSizeBytes: Long,
    val targetHeight: Int,
    val targetCodec: String,
    val targetContainer: String,
    val bitrateMbps: Float,
    val targetFps: Int = 0,
    val rotationDeg: Int = 0,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val stripAudio: Boolean = false,
    val remuxOnly: Boolean = false
)

data class NativeVideoConvertEstimate(
    val targetWidth: Int,
    val targetHeight: Int,
    val effectiveDurationMs: Long,
    val estimatedBytes: Long,
    val savingsPercent: Int,
    val normalizedContainer: String,
    val normalizedCodec: String,
    val useHardwareMedia3: Boolean,
    val recommendedFilename: String,
    val warnings: List<String> = emptyList()
)

data class NativeTranscodePlan(
    val args: List<String>,
    val outputExtension: String,
    val losslessStreamCopy: Boolean
)

data class NativeCodecRadarInput(
    val av1Hw: Boolean,
    val av1MaxHeight: Int,
    val hevcHw: Boolean,
    val hevcMaxHeight: Int,
    val vp9Hw: Boolean,
    val vp9MaxHeight: Int,
    val h264Hw: Boolean,
    val h264MaxHeight: Int,
    val hdrStandardsCount: Int,
    val tenBitDecodersCount: Int,
    val audioCodecsSupported: Int,
    val maxVideoFps: Int
)

data class NativeCodecRadarAxis(
    val key: String,
    val label: String,
    val score: Int,
    val detail: String
)

data class NativeCodecRadarSummary(
    val overallScore: Int,
    val tier: String,
    val headline: String,
    val axes: List<NativeCodecRadarAxis>
)

data class NativeStorageAnalyticsInput(
    val downloadedVideoBytes: Long,
    val downloadedVideoCount: Int,
    val downloadedAudioBytes: Long,
    val downloadedAudioCount: Int,
    val exportedMediaBytes: Long,
    val exportedMediaCount: Int,
    val cachedDocumentsBytes: Long,
    val cachedDocumentsCount: Int,
    val trashedDocumentsBytes: Long,
    val trashedDocumentsCount: Int,
    val artworkCacheBytes: Long,
    val lyricsCacheBytes: Long,
    val tempFilesBytes: Long,
    val tempFilesCount: Int,
    val deviceTotalBytes: Long,
    val deviceAvailableBytes: Long
)

data class NativeStorageAnalyticsSlice(
    val id: String,
    val label: String,
    val bytes: Long,
    val fileCount: Int,
    val percent: Float,
    val formattedSize: String,
    val reclaimable: Boolean
)

data class NativeStorageAnalyticsSummary(
    val totalAppBytes: Long,
    val formattedTotal: String,
    val downloadedMediaBytes: Long,
    val cachedDocumentsBytes: Long,
    val temporaryFilesBytes: Long,
    val reclaimableBytes: Long,
    val formattedReclaimable: String,
    val deviceUsedPercent: Float,
    val healthLabel: String,
    val slices: List<NativeStorageAnalyticsSlice>,
    val subBars: List<NativeStorageAnalyticsSlice>
)

object OneCraftCoreBridge {
    @Volatile
    var isNativeLoaded: Boolean = false
        private set

    init {
        isNativeLoaded = runCatching {
            System.loadLibrary("onecraft_core")
            true
        }.getOrDefault(false)
    }

    // --- Rust JNI Declarations (49 exports in `crates/onecraft-core/src/lib.rs`) ---
    private external fun nativeCoreVersion(): String
    private external fun nativeCoreModulesJson(): String
    private external fun nativeValidateMediaMagic(fileName: String, header: ByteArray, sizeBytes: Long, durationMs: Long): Boolean
    private external fun nativeDetectMagicContainer(header: ByteArray): String
    private external fun nativeSanitizeFilename(raw: String): String
    private external fun nativeSha256Hex(bytes: ByteArray): String
    private external fun nativeVerifySha256(bytes: ByteArray, expectedHex: String): Boolean
    private external fun nativeRankMediaJson(query: String, itemsJson: String): String
    private external fun nativeCleanMediaTitle(rawTitle: String, fallbackArtist: String): String
    private external fun nativeShouldSkipWikipedia(rawTitle: String): Boolean
    private external fun nativeParseLrcJson(rawLrc: String): String
    private external fun nativeHasNonLatinScript(text: String): Boolean
    private external fun nativeRomanizeLyrics(text: String): String
    private external fun nativeConvertSrtToVtt(rawSrt: String): String
    private external fun nativeExtractChaptersJson(description: String): String
    private external fun nativeSolveToneMatrix(normX: Float, normY: Float): FloatArray
    private external fun nativeInterpolateBandMillibels(targetFreqHz: Int, uiBandsDb: FloatArray, minLevelMb: Short, maxLevelMb: Short): Short
    private external fun nativeScoreCodecJson(codecName: String, isHardware: Boolean, maxHeight: Int): String
    private external fun nativePlanParallelChunks(totalBytes: Long, maxSliceBytes: Long): LongArray
    private external fun nativeResolveOutputContainer(requested: String, presetExt: String, videoCodec: String, audioCodec: String, audioExt: String): String
    private external fun nativeNormalizeBrowserUrl(raw: String): String
    private external fun nativeNormalizeBrowserUrlWithEngine(raw: String, searchEngine: String): String
    private external fun nativeStripTrackingParams(url: String): String
    private external fun nativeIsDetectableMediaUrl(url: String): Boolean
    private external fun nativeIsBlockedTrackerHost(host: String): Boolean
    private external fun nativeEvaluateMath(expression: String): Double
    private external fun nativeSolveMathLines(markdown: String): String
    private external fun nativeSummarizeTextJson(text: String, maxBullets: Int): String
    private external fun nativeEvalFormula(formula: String, gridJson: String): Double
    private external fun nativeEvaluateSheetGridJson(cellsJson: String): String
    private external fun nativeBuildXlsxSheetXml(rowsJson: String): String
    private external fun nativeBuildPptxSlideXml(title: String, bodyLinesJson: String): String
    private external fun nativeBuildDocxXml(title: String, paragraphsJson: String): String
    private external fun nativeFormatBatesNumber(prefix: String, suffix: String, startNumber: Int, zeroPadDigits: Int, pageIndex: Int): String
    private external fun nativeParsePageRanges(spec: String, totalPages: Int): IntArray
    private external fun nativeBuildOddEvenInterleave(oddCount: Int, evenCount: Int, reverseEven: Boolean): IntArray
    private external fun nativeComputeLineDiffJson(linesAJson: String, linesBJson: String): String
    private external fun nativeEncodeQrMatrix(text: String): ByteArray
    private external fun nativeInspectPdfBytesJson(pdfBytes: ByteArray): String
    private external fun nativeBuildMinimalPdfBytes(title: String, pagesJson: String): ByteArray
    private external fun nativeDeduplicateDocumentsJson(entriesJson: String): String
    private external fun nativeClassifyDocumentExtJson(extOrName: String): String
    private external fun nativeApplyVcdiffPatch(sourceBytes: ByteArray, patchBytes: ByteArray): ByteArray?
    private external fun nativeResolveDeepLinkJson(uriOrPath: String, mimeType: String): String
    private external fun nativeEstimateVideoConversionJson(requestJson: String): String
    private external fun nativeBuildVideoConvertPlanJson(inputPath: String, outputPath: String, requestJson: String): String
    private external fun nativePlanPdfVerticalWindow(currentPage: Int, totalPages: Int, radius: Int): IntArray
    private external fun nativeComputeCodecRadarJson(inputJson: String): String
    private external fun nativeComputeStorageAnalyticsJson(inputJson: String): String

    fun coreVersion(): String =
        if (isNativeLoaded) runCatching { nativeCoreVersion() }.getOrDefault("onecraft-core v4.1.0 (9-Crate Rust Workspace)")
        else "onecraft-core v4.1.0 (9-Crate Rust Workspace • Kotlin Fallback)"

    fun coreModules(): List<RustCoreModuleInfo> {
        val runtime = if (isNativeLoaded) "Rust Native (.so)" else "Kotlin Bridge Fallback"
        if (isNativeLoaded) {
            runCatching {
                val arr = org.json.JSONArray(nativeCoreModulesJson())
                if (arr.length() > 0) {
                    return List(arr.length()) { i ->
                        val obj = arr.getJSONObject(i)
                        RustCoreModuleInfo(
                            id = obj.optString("id"),
                            name = obj.optString("summary"),
                            runtime = runtime,
                            path = obj.optString("path", "crates/${obj.optString("id")}")
                        )
                    }
                }
            }
        }
        return listOf(
            RustCoreModuleInfo("onecraft-types", "Shared Domain Models, IPC DTOs & Error Types", runtime, "crates/onecraft-types"),
            RustCoreModuleInfo("onecraft-pdf", "Pure-Rust PDF Parser/Writer, Vertical Scroll, N-Up, Redaction, Diff & QR", runtime, "crates/onecraft-pdf"),
            RustCoreModuleInfo("onecraft-office", "WordCraft DOCX, GridCraft 20+ Formulas/CSV/XLSX, DeckCraft PPTX & Templates", runtime, "crates/onecraft-office"),
            RustCoreModuleInfo("onecraft-notes", "Scientific Math Solver, Extractive Summarizer, Tags & Section PIN Lock", runtime, "crates/onecraft-notes"),
            RustCoreModuleInfo("onecraft-media", "Video Converter Planner, MP4/FLAC/ID3 Parser, 6-Script Lyrics, Biquad DSP & Codecs", runtime, "crates/onecraft-media"),
            RustCoreModuleInfo("onecraft-browser", "Omnibox, Tracker Stripper, Adblock, HLS Sniffer, Downloader Planner & Tabs", runtime, "crates/onecraft-browser"),
            RustCoreModuleInfo("onecraft-storage", "Canonical Vault Dedup, Pure-Rust RFC 3284 VCDIFF OTA Patcher & App Lock", runtime, "crates/onecraft-storage"),
            RustCoreModuleInfo("onecraft-app-state", "Navigation Router, Deep Links, Unified Offline Settings & Player Queue State", runtime, "crates/onecraft-app-state"),
            RustCoreModuleInfo("onecraft-core", "Unified Android JNI Bridge (libonecraft_core.so • 47 Exports)", runtime, "crates/onecraft-core")
        )
    }

    // =========================================================================
    // 1. Media Core (`onecraft-media`)
    // =========================================================================

    private val rejectedExts = setOf(
        "js", "mjs", "cjs", "ts", "tsx", "json", "html", "htm", "css", "xml",
        "map", "log", "tmp", "part", "bak", "ini", "cfg", "sh", "bat", "py", "kt", "java", "rs"
    )

    fun validateMediaCandidate(
        fileName: String,
        headerBytes: ByteArray,
        sizeBytes: Long,
        durationMs: Long
    ): Boolean {
        if (isNativeLoaded) {
            runCatching { return nativeValidateMediaMagic(fileName, headerBytes, sizeBytes, durationMs) }
        }
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext in rejectedExts) return false
        if (sizeBytes < 100L * 1024L) return false
        if (durationMs in 1L until 2_000L) return false
        if (headerBytes.size < 4) return false
        val headText = String(headerBytes.take(24).toByteArray()).trimStart()
        if (headText.startsWith("<!DOCTYPE", true) || headText.startsWith("<html", true) || headText.startsWith("{\"")) {
            return false
        }
        return true
    }

    fun detectMagicContainer(headerBytes: ByteArray): String {
        if (isNativeLoaded) {
            runCatching { return nativeDetectMagicContainer(headerBytes) }
        }
        if (headerBytes.size >= 12 &&
            headerBytes[4] == 'f'.code.toByte() && headerBytes[5] == 't'.code.toByte() &&
            headerBytes[6] == 'y'.code.toByte() && headerBytes[7] == 'p'.code.toByte()
        ) return "MP4/ISOBMFF"
        if (headerBytes.size >= 4 &&
            headerBytes[0] == 0x1A.toByte() && headerBytes[1] == 0x45.toByte() &&
            headerBytes[2] == 0xDF.toByte() && headerBytes[3] == 0xA3.toByte()
        ) return "MKV/WebM"
        if (headerBytes.size >= 4 && String(headerBytes.copyOfRange(0, 4)) == "fLaC") return "FLAC"
        if (headerBytes.size >= 4 && String(headerBytes.copyOfRange(0, 4)) == "OggS") return "OGG/Opus"
        if (headerBytes.size >= 12 &&
            String(headerBytes.copyOfRange(0, 4)) == "RIFF" &&
            String(headerBytes.copyOfRange(8, 12)) == "WAVE"
        ) return "WAV"
        if (headerBytes.size >= 3 && String(headerBytes.copyOfRange(0, 3)) == "ID3") return "MP3"
        if (headerBytes.size >= 4 && String(headerBytes.copyOfRange(0, 4)) == "%PDF") return "PDF"
        return "UNKNOWN"
    }

    fun sanitizeFilename(raw: String): String {
        if (isNativeLoaded) {
            runCatching { return nativeSanitizeFilename(raw) }
        }
        val cleaned = raw.replace(Regex("[/\\\\:*?\"<>|\\n\\r\\t]"), "_").trim().trim('.')
        return if (cleaned.isEmpty()) "OneCraft_Export" else cleaned.take(120)
    }

    fun verifySha256(bytes: ByteArray, expectedHex: String): Boolean {
        if (isNativeLoaded) {
            runCatching { return nativeVerifySha256(bytes, expectedHex) }
        }
        val hex = sha256Hex(bytes)
        return hex.equals(expectedHex.trim(), ignoreCase = true)
    }

    fun sha256Hex(bytes: ByteArray): String {
        if (isNativeLoaded) {
            runCatching { return nativeSha256Hex(bytes) }
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun sha256Hex(input: String): String = sha256Hex(input.toByteArray(Charsets.UTF_8))

    fun rankMediaQuery(query: String, items: List<NativeMediaSearchInput>): List<NativeRankedHit> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return items.map { NativeRankedHit(it.id, 1) }
        if (isNativeLoaded) {
            val json = items.joinToString(prefix = "[", postfix = "]") { item ->
                """{"id":${quoteJson(item.id)},"title":${quoteJson(item.title)},"artist":${quoteJson(item.artist)},"album":${quoteJson(item.album)}}"""
            }
            runCatching {
                val resJson = nativeRankMediaJson(q, json)
                val parsed = parseRankedHitsJson(resJson)
                if (parsed != null) return parsed
            }
        }
        val tokens = q.split(Regex("\\s+")).filter { it.isNotEmpty() }
        return items.mapNotNull { item ->
            val t = item.title.lowercase()
            val a = item.artist.lowercase()
            val al = item.album.lowercase()
            var score = 0
            when {
                t == q -> score += 120
                t.startsWith(q) -> score += 90
                q in t -> score += 70
            }
            if (q in a) score += 45
            if (q in al) score += 25
            var matched = 0
            for (tok in tokens) {
                if (tok in t) { score += 18; matched++ }
                else if (tok in a || tok in al) { score += 10; matched++ }
            }
            if (matched == tokens.size && tokens.size > 1) score += 20
            if (score == 0 && isSubsequence(q, t)) score = 15
            if (score > 0) NativeRankedHit(item.id, score) else null
        }.sortedWith(compareByDescending<NativeRankedHit> { it.score }.thenBy { it.id })
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        var idx = 0
        for (ch in haystack) {
            if (idx < needle.length && ch == needle[idx]) idx++
        }
        return idx == needle.length
    }

    fun scoreHardwareCodec(codecName: String, isHardware: Boolean, maxHeight: Int = 2160): NativeCodecScore {
        if (isNativeLoaded) {
            runCatching {
                val obj = org.json.JSONObject(nativeScoreCodecJson(codecName, isHardware, maxHeight))
                return NativeCodecScore(
                    codec = obj.optString("codec", codecName),
                    score = obj.optInt("score", 75),
                    tier = obj.optString("tier", "Optimal"),
                    notes = obj.optString("notes", "")
                )
            }
        }
        val lower = codecName.lowercase()
        val base = when {
            "av1" in lower || "av01" in lower -> if (isHardware) 98 else 84
            "hevc" in lower || "h265" in lower || "h.265" in lower -> if (isHardware) 95 else 72
            "vp9" in lower -> if (isHardware) 92 else 70
            "avc" in lower || "h264" in lower || "h.264" in lower -> if (isHardware) 90 else 68
            "flac" in lower || "opus" in lower -> 96
            else -> 75
        }
        val score = (base + if (maxHeight >= 2160) 2 else 0).coerceAtMost(100)
        val tier = when {
            score >= 90 -> "Flagship"
            score >= 75 -> "Optimal"
            else -> "Baseline"
        }
        val notes = when {
            isHardware -> "Hardware-accelerated $codecName decoder (${maxHeight.coerceAtLeast(1080)}p ready)"
            "av1" in lower || "dav1d" in lower -> "dav1d SIMD software AV1 fallback active"
            else -> "Software fallback decoder"
        }
        return NativeCodecScore(codecName, score, tier, notes)
    }

    // =========================================================================
    // 2. Smart Title Cleaner (`onecraft-media`)
    // =========================================================================

    fun cleanMediaTitle(
        rawTitle: String,
        fallbackArtist: String? = null,
        kotlinFallback: () -> String
    ): String {
        if (isNativeLoaded) {
            runCatching {
                val res = nativeCleanMediaTitle(rawTitle, fallbackArtist.orEmpty())
                if (res.isNotBlank()) return res
            }
        }
        return kotlinFallback()
    }

    fun shouldSkipWikipediaLookup(rawTitle: String, kotlinFallback: () -> Boolean): Boolean {
        if (isNativeLoaded) {
            runCatching { return nativeShouldSkipWikipedia(rawTitle) }
        }
        return kotlinFallback()
    }

    // =========================================================================
    // 3. Lyrics Engine (`onecraft-media`)
    // =========================================================================

    fun parseLrc(rawLrc: String): List<NativeLyricLine> {
        if (isNativeLoaded) {
            runCatching {
                val json = nativeParseLrcJson(rawLrc)
                val parsed = parseLrcLinesJson(json)
                if (parsed != null) return parsed
            }
        }
        val out = mutableListOf<NativeLyricLine>()
        val tagRegex = Regex("""\[(\d{1,3}):(\d{2})(?:\.(\d{1,3}))?]""")
        for (line in rawLrc.lines()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            val matches = tagRegex.findAll(trimmed).toList()
            if (matches.isEmpty()) continue
            val text = trimmed.substring(matches.last().range.last + 1).trim()
            if (text.isEmpty()) continue
            for (m in matches) {
                val min = m.groupValues[1].toLongOrNull() ?: continue
                val sec = m.groupValues[2].toLongOrNull() ?: continue
                val frac = m.groupValues[3]
                val ms = when (frac.length) {
                    0 -> 0L
                    1 -> (frac.toLongOrNull() ?: 0L) * 100L
                    2 -> (frac.toLongOrNull() ?: 0L) * 10L
                    else -> frac.take(3).toLongOrNull() ?: 0L
                }
                out += NativeLyricLine(min * 60_000L + sec * 1_000L + ms, text)
            }
        }
        return out.sortedBy { it.timeMs }
    }

    fun hasNonLatinScript(text: String, kotlinFallback: () -> Boolean): Boolean {
        if (isNativeLoaded) {
            runCatching { return nativeHasNonLatinScript(text) }
        }
        return kotlinFallback()
    }

    fun romanizeLyrics(text: String, kotlinFallback: () -> String): String {
        if (isNativeLoaded) {
            runCatching { return nativeRomanizeLyrics(text) }
        }
        return kotlinFallback()
    }

    // =========================================================================
    // 4. DSP 10-Band Tone Matrix & Hardware EQ Interpolator (`onecraft-media`)
    // =========================================================================

    fun solveToneMatrix10Band(normX: Float, normY: Float): FloatArray {
        if (isNativeLoaded) {
            runCatching { return nativeSolveToneMatrix(normX, normY) }
        }
        val x = normX.coerceIn(-1f, 1f)
        val y = normY.coerceIn(-1f, 1f)
        val positions = floatArrayOf(-1f, -0.78f, -0.56f, -0.33f, -0.11f, 0.11f, 0.33f, 0.56f, 0.78f, 1f)
        return FloatArray(10) { idx ->
            val p = positions[idx]
            ((x * p * 6f) + (y * (p * p * 7.5f - 3f))).coerceIn(-12f, 12f)
        }
    }

    fun interpolateBandMillibels(
        targetFreqHz: Int,
        uiBandsDb: List<Float>,
        minLevelMb: Short,
        maxLevelMb: Short,
        kotlinFallback: () -> Short
    ): Short {
        if (isNativeLoaded) {
            runCatching {
                return nativeInterpolateBandMillibels(
                    targetFreqHz,
                    uiBandsDb.toFloatArray(),
                    minLevelMb,
                    maxLevelMb
                )
            }
        }
        return kotlinFallback()
    }

    // =========================================================================
    // 5. Browser & Downloader Planner (`onecraft-browser`)
    // =========================================================================

    private val trackerSuffixes = listOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "google-analytics.com", "googletagmanager.com", "facebook.net",
        "connect.facebook.net", "ads-twitter.com", "scorecardresearch.com",
        "taboola.com", "outbrain.com", "adnxs.com", "criteo.com",
        "amazon-adsystem.com", "hotjar.com", "mixpanel.com", "segment.io"
    )

    fun planParallelChunks(
        totalBytes: Long,
        maxSliceBytes: Long,
        kotlinFallback: () -> List<LongRange>
    ): List<LongRange> {
        if (isNativeLoaded) {
            runCatching {
                val flat = nativePlanParallelChunks(totalBytes, maxSliceBytes)
                if (flat.size % 2 == 0) {
                    val out = ArrayList<LongRange>(flat.size / 2)
                    var i = 0
                    while (i + 1 < flat.size) {
                        out += flat[i]..flat[i + 1]
                        i += 2
                    }
                    return out
                }
            }
        }
        return kotlinFallback()
    }

    fun resolveOutputContainerName(
        requested: String,
        presetExt: String,
        videoCodec: String?,
        audioCodec: String?,
        audioExt: String?,
        kotlinFallback: () -> String
    ): String {
        if (isNativeLoaded) {
            runCatching {
                val res = nativeResolveOutputContainer(
                    requested,
                    presetExt,
                    videoCodec.orEmpty(),
                    audioCodec.orEmpty(),
                    audioExt.orEmpty()
                )
                if (res.isNotBlank()) return res
            }
        }
        return kotlinFallback()
    }

    fun normalizeBrowserUrl(raw: String, kotlinFallback: () -> String): String {
        if (isNativeLoaded) {
            runCatching { return nativeNormalizeBrowserUrl(raw) }
        }
        return kotlinFallback()
    }

    fun normalizeBrowserUrl(
        raw: String,
        searchEngine: String,
        kotlinFallback: (() -> String)? = null
    ): String {
        if (isNativeLoaded) {
            runCatching { return nativeNormalizeBrowserUrlWithEngine(raw, searchEngine) }
        }
        if (kotlinFallback != null) return kotlinFallback()
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "https://duckduckgo.com"
        if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true) ||
            trimmed.startsWith("about:", true) || trimmed.startsWith("onecraft://", true)
        ) return trimmed
        if (!trimmed.contains(' ') && trimmed.contains('.')) return "https://$trimmed"
        val q = URLEncoder.encode(trimmed, "UTF-8")
        return when (searchEngine.trim().lowercase()) {
            "google" -> "https://www.google.com/search?q=$q"
            "bing" -> "https://www.bing.com/search?q=$q"
            "brave" -> "https://search.brave.com/search?q=$q"
            "startpage" -> "https://www.startpage.com/do/search?q=$q"
            else -> "https://duckduckgo.com/?q=$q"
        }
    }

    fun isDetectableMediaUrl(url: String, kotlinFallback: () -> Boolean): Boolean {
        if (isNativeLoaded) {
            runCatching { return nativeIsDetectableMediaUrl(url) }
        }
        return kotlinFallback()
    }

    fun isBlockedTrackerHost(host: String): Boolean {
        if (isNativeLoaded) {
            runCatching { return nativeIsBlockedTrackerHost(host) }
        }
        val cleaned = host.trim().lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore('/')
            .substringBefore(':')
        if (cleaned.isEmpty()) return false
        return trackerSuffixes.any { suffix -> cleaned == suffix || cleaned.endsWith(".$suffix") }
    }

    fun stripTrackingParams(url: String): String {
        if (isNativeLoaded) {
            runCatching { return nativeStripTrackingParams(url) }
        }
        val qIdx = url.indexOf('?')
        if (qIdx < 0) return url
        val base = url.substring(0, qIdx)
        val rest = url.substring(qIdx + 1)
        val fragIdx = rest.indexOf('#')
        val query = if (fragIdx >= 0) rest.substring(0, fragIdx) else rest
        val frag = if (fragIdx >= 0) rest.substring(fragIdx) else ""
        val blocked = setOf("utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "fbclid", "gclid", "si", "igsh", "igshid")
        val kept = query.split('&').filter { pair ->
            val key = pair.substringBefore('=').lowercase()
            key.isNotEmpty() && key !in blocked
        }
        return buildString {
            append(base)
            if (kept.isNotEmpty()) {
                append('?')
                append(kept.joinToString("&"))
            }
            append(frag)
        }
    }

    fun convertSrtToWebVtt(rawSrt: String): String {
        if (isNativeLoaded) {
            runCatching { return nativeConvertSrtToVtt(rawSrt) }
        }
        val body = rawSrt.replace("\r\n", "\n")
            .replace(Regex("""(\d{2}:\d{2}:\d{2}),(\d{3})"""), "$1.$2")
        return "WEBVTT\n\n$body"
    }

    fun resolveDeepLinkRoute(uriOrPath: String, mimeType: String = ""): String {
        if (isNativeLoaded) {
            runCatching { return nativeResolveDeepLinkJson(uriOrPath, mimeType) }
        }
        val u = uriOrPath.trim().lowercase()
        val m = mimeType.trim().lowercase()
        return when {
            u.startsWith("http://") || u.startsWith("https://") -> "Browser"
            "pdf" in m || u.endsWith(".pdf") -> "PdfCraft"
            "wordprocessingml" in m || u.endsWith(".docx") || u.endsWith(".doc") -> "WordCraft"
            "spreadsheetml" in m || u.endsWith(".xlsx") || u.endsWith(".csv") -> "GridCraft"
            "presentationml" in m || u.endsWith(".pptx") -> "DeckCraft"
            m.startsWith("video/") || u.endsWith(".mp4") || u.endsWith(".mkv") -> "VideoPlayer"
            m.startsWith("audio/") || u.endsWith(".mp3") || u.endsWith(".flac") || u.endsWith(".m4a") -> "NowPlaying"
            else -> "Docs"
        }
    }

    fun buildXlsxSheetXml(rows: List<List<String>>): String {
        if (isNativeLoaded) {
            runCatching {
                val json = rows.joinToString(prefix = "[", postfix = "]") { row ->
                    row.joinToString(prefix = "[", postfix = "]") { quoteJson(it) }
                }
                val xml = nativeBuildXlsxSheetXml(json)
                if (xml.isNotBlank()) return xml
            }
        }
        val sb = StringBuilder()
        rows.forEachIndexed { rIdx, row ->
            val rNum = rIdx + 1
            sb.append("""<row r="$rNum">""")
            row.forEachIndexed { cIdx, raw ->
                val col = ('A'.code + (cIdx % 26)).toChar()
                val ref = "$col$rNum"
                val trimmed = raw.trim()
                if (trimmed.startsWith("=")) {
                    sb.append("""<c r="$ref"><f>${escapeXml(trimmed.removePrefix("="))}</f></c>""")
                } else if (trimmed.toDoubleOrNull() != null) {
                    sb.append("""<c r="$ref"><v>$trimmed</v></c>""")
                } else {
                    sb.append("""<c r="$ref" t="inlineStr"><is><t>${escapeXml(raw)}</t></is></c>""")
                }
            }
            sb.append("</row>")
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>$sb</sheetData></worksheet>"""
    }

    /**
     * Prioritized vertical-scroll page prefetch order (`onecraft-pdf::plan_vertical_prefetch_window`)
     * returning current page, then +1, -1, +2, -2, ... within `radius`.
     */
    fun planPdfVerticalWindow(currentPage: Int, totalPages: Int, radius: Int = 4): List<Int> {
        if (totalPages <= 0) return emptyList()
        if (isNativeLoaded) {
            runCatching { return nativePlanPdfVerticalWindow(currentPage, totalPages, radius).toList() }
        }
        val clamped = currentPage.coerceIn(0, totalPages - 1)
        val r = radius.coerceIn(1, 10)
        val out = ArrayList<Int>(r * 2 + 1)
        out += clamped
        for (step in 1..r) {
            if (clamped + step < totalPages) out += clamped + step
            if (clamped - step >= 0) out += clamped - step
        }
        return out
    }

    /**
     * Estimates video conversion dimensions, file size, storage savings, codec/container compatibility,
     * and Media3 hardware acceleration eligibility (`onecraft-media::estimate_video_conversion`).
     */
    fun estimateVideoConversion(req: NativeVideoConvertRequest): NativeVideoConvertEstimate {
        if (isNativeLoaded) {
            runCatching {
                val json = nativeEstimateVideoConversionJson(serializeVideoConvertRequest(req))
                val obj = org.json.JSONObject(json)
                if (obj.has("target_height")) {
                    val warnArr = obj.optJSONArray("warnings")
                    val warnings = List(warnArr?.length() ?: 0) { warnArr!!.optString(it) }
                    return NativeVideoConvertEstimate(
                        targetWidth = obj.optInt("target_width"),
                        targetHeight = obj.optInt("target_height"),
                        effectiveDurationMs = obj.optLong("effective_duration_ms"),
                        estimatedBytes = obj.optLong("estimated_bytes"),
                        savingsPercent = obj.optInt("savings_percent"),
                        normalizedContainer = obj.optString("normalized_container", "mp4"),
                        normalizedCodec = obj.optString("normalized_codec", "h264"),
                        useHardwareMedia3 = obj.optBoolean("use_hardware_media3", false),
                        recommendedFilename = obj.optString("recommended_filename"),
                        warnings = warnings
                    )
                }
            }
        }
        fun snapEven(px: Int): Int {
            val c = px.coerceAtLeast(64)
            return if (c % 2 == 0) c else c - 1
        }
        val warnings = mutableListOf<String>()
        val cont = when (req.targetContainer.trim().lowercase()) {
            "mkv", "matroska" -> "mkv"
            "webm" -> "webm"
            "mov" -> "mov"
            else -> "mp4"
        }
        var cod = when (req.targetCodec.trim().lowercase()) {
            "hevc", "h265", "h.265" -> "hevc"
            "av1", "av01" -> "av1"
            "vp9" -> "vp9"
            else -> "h264"
        }
        if (cont == "webm" && (cod == "h264" || cod == "hevc")) {
            warnings += "WebM requires VP9 or AV1; switched video codec to VP9."
            cod = "vp9"
        }
        if (cont == "mov" && (cod == "vp9" || cod == "av1")) {
            warnings += "MOV works best with H.264/HEVC; switched video codec to H.264."
            cod = "h264"
        }
        val start = req.trimStartMs.coerceAtLeast(0L).coerceAtMost((req.sourceDurationMs - 500L).coerceAtLeast(0L))
        val end = if (req.trimEndMs <= 0L || req.trimEndMs > req.sourceDurationMs) {
            req.sourceDurationMs
        } else {
            req.trimEndMs.coerceAtLeast(start + 500L).coerceAtMost(req.sourceDurationMs)
        }
        val effectiveMs = if (req.sourceDurationMs > 0L) (end - start).coerceAtLeast(0L) else 0L
        val rawPair = if (req.remuxOnly) {
            snapEven(req.sourceWidth.coerceAtLeast(64)) to snapEven(req.sourceHeight.coerceAtLeast(64))
        } else if (req.sourceWidth <= 0 || req.sourceHeight <= 0) {
            val h = if (req.targetHeight <= 0) 720 else snapEven(req.targetHeight)
            snapEven(kotlin.math.round(h * 16.0 / 9.0).toInt()) to h
        } else if (req.targetHeight <= 0 || req.targetHeight >= req.sourceHeight) {
            snapEven(req.sourceWidth) to snapEven(req.sourceHeight)
        } else {
            val h = snapEven(req.targetHeight)
            val w = snapEven(kotlin.math.round(h.toDouble() * req.sourceWidth / req.sourceHeight).toInt())
            w to h
        }
        val rotNorm = ((req.rotationDeg % 360) + 360) % 360
        val (outW, outH) = if (rotNorm == 90 || rotNorm == 270) rawPair.second to rawPair.first else rawPair
        val estBytes = if (req.remuxOnly) {
            if (req.sourceDurationMs > 0L && effectiveMs < req.sourceDurationMs) {
                kotlin.math.round(req.sourceSizeBytes.toDouble() * effectiveMs / req.sourceDurationMs).toLong()
            } else req.sourceSizeBytes
        } else if (effectiveMs > 0L) {
            val secs = effectiveMs / 1000.0
            val vBps = req.bitrateMbps.coerceIn(0.3f, 25.0f) * 1_000_000.0
            val aBps = if (req.stripAudio) 0.0 else 128_000.0
            kotlin.math.round((secs * (vBps + aBps) / 8.0) * 1.03).toLong()
        } else req.sourceSizeBytes
        val savings = if (req.sourceSizeBytes > 0L && estBytes > 0L) {
            kotlin.math.round(((req.sourceSizeBytes - estBytes).toDouble() / req.sourceSizeBytes) * 100.0)
                .toInt().coerceIn(-100, 95)
        } else 0
        val hasTrim = req.trimStartMs > 0L || (req.trimEndMs > 0L && req.trimEndMs < req.sourceDurationMs)
        val useHw = !req.remuxOnly && cont == "mp4" && (cod == "h264" || cod == "hevc") &&
            req.targetFps == 0 && rotNorm == 0 && !hasTrim
        if (cod == "av1" && !req.remuxOnly) {
            warnings += "AV1 software encoding takes longer on older chips; HEVC/H.264 is faster."
        }
        val base = sanitizeFilename(req.sourceName.substringBeforeLast('.', req.sourceName))
        val suffix = if (req.remuxOnly) "remux" else "${outH}p_$cod"
        return NativeVideoConvertEstimate(
            targetWidth = outW,
            targetHeight = outH,
            effectiveDurationMs = effectiveMs,
            estimatedBytes = estBytes,
            savingsPercent = savings,
            normalizedContainer = cont,
            normalizedCodec = cod,
            useHardwareMedia3 = useHw,
            recommendedFilename = "OneCraft_${base}_$suffix.$cont",
            warnings = warnings
        )
    }

    /**
     * Builds the offline FFmpeg CLI argument plan (`onecraft-media::build_video_convert_plan`).
     */
    fun buildVideoConvertPlan(
        inputPath: String,
        outputPath: String,
        req: NativeVideoConvertRequest
    ): NativeTranscodePlan {
        if (isNativeLoaded) {
            runCatching {
                val json = nativeBuildVideoConvertPlanJson(inputPath, outputPath, serializeVideoConvertRequest(req))
                val obj = org.json.JSONObject(json)
                val arr = obj.optJSONArray("args")
                if (arr != null && arr.length() > 0) {
                    return NativeTranscodePlan(
                        args = List(arr.length()) { arr.optString(it) },
                        outputExtension = obj.optString("output_extension", "mp4"),
                        losslessStreamCopy = obj.optBoolean("lossless_stream_copy", false)
                    )
                }
            }
        }
        val est = estimateVideoConversion(req)
        val args = mutableListOf("-y")
        val hasTrim = req.trimStartMs > 0L ||
            (req.trimEndMs > 0L && req.sourceDurationMs > 0L && req.trimEndMs < req.sourceDurationMs)
        if (hasTrim) {
            args += listOf("-ss", String.format(java.util.Locale.US, "%.3f", req.trimStartMs / 1000.0))
            if (req.trimEndMs > req.trimStartMs) {
                args += listOf("-t", String.format(java.util.Locale.US, "%.3f", (req.trimEndMs - req.trimStartMs) / 1000.0))
            }
        }
        args += listOf("-i", inputPath)
        if (req.remuxOnly) {
            if (req.stripAudio) args += listOf("-c:v", "copy", "-an") else args += listOf("-c", "copy")
            if (est.normalizedContainer == "mp4" || est.normalizedContainer == "mov") {
                args += listOf("-movflags", "+faststart")
            }
            args += outputPath
            return NativeTranscodePlan(args, est.normalizedContainer, true)
        }
        val vfilters = mutableListOf<String>()
        if (req.targetHeight > 0) {
            val h = if (req.targetHeight.coerceAtLeast(64) % 2 == 0) req.targetHeight.coerceAtLeast(64) else req.targetHeight.coerceAtLeast(64) - 1
            vfilters += "scale=-2:$h"
        }
        when (((req.rotationDeg % 360) + 360) % 360) {
            90 -> vfilters += "transpose=1"
            180 -> vfilters += "transpose=1,transpose=1"
            270 -> vfilters += "transpose=2"
        }
        if (vfilters.isNotEmpty()) args += listOf("-vf", vfilters.joinToString(","))
        if (req.targetFps in 15..120) args += listOf("-r", req.targetFps.toString())
        val brKbps = kotlin.math.round(req.bitrateMbps.coerceIn(0.4f, 20.0f) * 1000f).toInt()
        val brArg = "${brKbps}k"
        when (est.normalizedCodec) {
            "hevc" -> args += listOf("-c:v", "libx265", "-preset", "fast", "-b:v", brArg, "-tag:v", "hvc1")
            "av1" -> args += listOf("-c:v", "libsvtav1", "-preset", "8", "-b:v", brArg)
            "vp9" -> args += listOf("-c:v", "libvpx-vp9", "-deadline", "realtime", "-cpu-used", "4", "-b:v", brArg)
            else -> args += listOf("-c:v", "libx264", "-preset", "fast", "-pix_fmt", "yuv420p", "-b:v", brArg)
        }
        if (req.stripAudio) {
            args += "-an"
        } else if (est.normalizedContainer == "webm" || est.normalizedContainer == "mkv") {
            args += listOf("-c:a", "libopus", "-b:a", "128k")
        } else {
            args += listOf("-c:a", "aac", "-b:a", "128k")
        }
        if (est.normalizedContainer == "mp4" || est.normalizedContainer == "mov") {
            args += listOf("-movflags", "+faststart")
        }
        args += outputPath
        return NativeTranscodePlan(args, est.normalizedContainer, false)
    }

    private fun serializeVideoConvertRequest(req: NativeVideoConvertRequest): String =
        """{"source_name":${quoteJson(req.sourceName)},"source_width":${req.sourceWidth},"source_height":${req.sourceHeight},"source_duration_ms":${req.sourceDurationMs},"source_size_bytes":${req.sourceSizeBytes},"target_height":${req.targetHeight},"target_codec":${quoteJson(req.targetCodec)},"target_container":${quoteJson(req.targetContainer)},"bitrate_mbps":${req.bitrateMbps},"target_fps":${req.targetFps},"rotation_deg":${req.rotationDeg},"trim_start_ms":${req.trimStartMs},"trim_end_ms":${req.trimEndMs},"strip_audio":${req.stripAudio},"remux_only":${req.remuxOnly}}"""

    /**
     * Computes a 6-axis Hardware Codec Radar profile (`onecraft-media::compute_codec_radar_summary`)
     * across AV1, HEVC, VP9, H.264, HDR, and Audio from live `MediaCodecInfo` telemetry.
     */
    fun computeCodecRadarSummary(input: NativeCodecRadarInput): NativeCodecRadarSummary {
        if (isNativeLoaded) {
            runCatching {
                val reqJson = """{"av1_hw":${input.av1Hw},"av1_max_height":${input.av1MaxHeight.coerceAtLeast(0)},"hevc_hw":${input.hevcHw},"hevc_max_height":${input.hevcMaxHeight.coerceAtLeast(0)},"vp9_hw":${input.vp9Hw},"vp9_max_height":${input.vp9MaxHeight.coerceAtLeast(0)},"h264_hw":${input.h264Hw},"h264_max_height":${input.h264MaxHeight.coerceAtLeast(0)},"hdr_standards_count":${input.hdrStandardsCount.coerceIn(0, 255)},"ten_bit_decoders_count":${input.tenBitDecodersCount.coerceIn(0, 255)},"audio_codecs_supported":${input.audioCodecsSupported.coerceIn(0, 255)},"max_video_fps":${input.maxVideoFps.coerceAtLeast(0)}}"""
                val obj = org.json.JSONObject(nativeComputeCodecRadarJson(reqJson))
                val axesArr = obj.optJSONArray("axes")
                if (axesArr != null && axesArr.length() == 6) {
                    val axes = List(axesArr.length()) { i ->
                        val a = axesArr.getJSONObject(i)
                        NativeCodecRadarAxis(
                            key = a.optString("key"),
                            label = a.optString("label"),
                            score = a.optInt("score"),
                            detail = a.optString("detail")
                        )
                    }
                    return NativeCodecRadarSummary(
                        overallScore = obj.optInt("overall_score"),
                        tier = obj.optString("tier", "Modern Hardware"),
                        headline = obj.optString("headline"),
                        axes = axes
                    )
                }
            }
        }
        fun scoreVideoAxis(isHw: Boolean, maxH: Int, baseHw: Int, baseSw: Int): Int {
            val resBonus = when {
                maxH >= 4320 -> 16
                maxH >= 2160 -> 12
                maxH >= 1440 -> 8
                maxH >= 1080 -> 4
                else -> 0
            }
            return ((if (isHw) baseHw else baseSw) + resBonus).coerceAtMost(100)
        }
        fun resLabel(maxH: Int): String = when {
            maxH >= 4320 -> "8K"
            maxH >= 2160 -> "4K"
            maxH >= 1440 -> "1440p"
            maxH >= 1080 -> "1080p"
            maxH > 0 -> "SD/HD"
            else -> "SW"
        }
        val av1 = scoreVideoAxis(input.av1Hw, input.av1MaxHeight, 84, 52)
        val hevc = scoreVideoAxis(input.hevcHw, input.hevcMaxHeight, 84, 48)
        val vp9 = scoreVideoAxis(input.vp9Hw, input.vp9MaxHeight, 82, 46)
        val h264 = scoreVideoAxis(input.h264Hw, input.h264MaxHeight, 84, 50)
        val hdr = (20 + input.hdrStandardsCount.coerceIn(0, 4) * 14 + input.tenBitDecodersCount.coerceIn(0, 4) * 6).coerceAtMost(100)
        val audio = (35 + input.audioCodecsSupported.coerceIn(0, 8) * 7 + if (input.maxVideoFps >= 60) 9 else 0).coerceAtMost(100)

        val axes = listOf(
            NativeCodecRadarAxis("av1", "AV1", av1, "${if (input.av1Hw) "HW" else "dav1d"} • ${resLabel(input.av1MaxHeight)}"),
            NativeCodecRadarAxis("hevc", "HEVC", hevc, "${if (input.hevcHw) "HW" else "SW"} • ${resLabel(input.hevcMaxHeight)}"),
            NativeCodecRadarAxis("vp9", "VP9", vp9, "${if (input.vp9Hw) "HW" else "SW"} • ${resLabel(input.vp9MaxHeight)}"),
            NativeCodecRadarAxis("h264", "H.264", h264, "${if (input.h264Hw) "HW" else "SW"} • ${resLabel(input.h264MaxHeight)}"),
            NativeCodecRadarAxis(
                "hdr",
                "HDR",
                hdr,
                if (input.hdrStandardsCount > 0) "${input.hdrStandardsCount} HDR • ${input.tenBitDecodersCount} 10-bit" else "SDR Display"
            ),
            NativeCodecRadarAxis("audio", "Audio", audio, "${input.audioCodecsSupported} codecs")
        )
        val overall = (axes.sumOf { it.score } / axes.size).coerceAtMost(100)
        val tier = when (overall) {
            in 88..100 -> "Flagship Silicon"
            in 72..87 -> "Modern Hardware"
            in 55..71 -> "Balanced Hybrid"
            else -> "Baseline Decode"
        }
        val headline = when {
            input.av1Hw && input.hdrStandardsCount >= 2 ->
                "Full hardware AV1/HEVC decode with multi-standard HDR display pipeline."
            input.hevcHw && input.vp9Hw ->
                "Hardware 4K HEVC & VP9 active; Media3 dav1d accelerates AV1 offline."
            else ->
                "Hybrid hardware + NextLib/FFmpeg software fallback active for full format playback."
        }
        return NativeCodecRadarSummary(overall, tier, headline, axes)
    }

    /**
     * Aggregates Downloaded Media, Cached Documents, and Temporary Files telemetry
     * (`onecraft-storage::compute_storage_analytics`) for the Storage Analytics Dashboard.
     */
    fun computeStorageAnalytics(input: NativeStorageAnalyticsInput): NativeStorageAnalyticsSummary {
        if (isNativeLoaded) {
            runCatching {
                val reqJson = """{"downloaded_video_bytes":${input.downloadedVideoBytes.coerceAtLeast(0L)},"downloaded_video_count":${input.downloadedVideoCount.coerceAtLeast(0)},"downloaded_audio_bytes":${input.downloadedAudioBytes.coerceAtLeast(0L)},"downloaded_audio_count":${input.downloadedAudioCount.coerceAtLeast(0)},"exported_media_bytes":${input.exportedMediaBytes.coerceAtLeast(0L)},"exported_media_count":${input.exportedMediaCount.coerceAtLeast(0)},"cached_documents_bytes":${input.cachedDocumentsBytes.coerceAtLeast(0L)},"cached_documents_count":${input.cachedDocumentsCount.coerceAtLeast(0)},"trashed_documents_bytes":${input.trashedDocumentsBytes.coerceAtLeast(0L)},"trashed_documents_count":${input.trashedDocumentsCount.coerceAtLeast(0)},"artwork_cache_bytes":${input.artworkCacheBytes.coerceAtLeast(0L)},"lyrics_cache_bytes":${input.lyricsCacheBytes.coerceAtLeast(0L)},"temp_files_bytes":${input.tempFilesBytes.coerceAtLeast(0L)},"temp_files_count":${input.tempFilesCount.coerceAtLeast(0)},"device_total_bytes":${input.deviceTotalBytes.coerceAtLeast(0L)},"device_available_bytes":${input.deviceAvailableBytes.coerceAtLeast(0L)}}"""
                val obj = org.json.JSONObject(nativeComputeStorageAnalyticsJson(reqJson))
                fun parseSlices(arr: org.json.JSONArray?): List<NativeStorageAnalyticsSlice> =
                    if (arr == null) emptyList() else List(arr.length()) { i ->
                        val s = arr.getJSONObject(i)
                        NativeStorageAnalyticsSlice(
                            id = s.optString("id"),
                            label = s.optString("label"),
                            bytes = s.optLong("bytes"),
                            fileCount = s.optInt("file_count"),
                            percent = s.optDouble("percent", 0.0).toFloat(),
                            formattedSize = s.optString("formatted_size"),
                            reclaimable = s.optBoolean("reclaimable", false)
                        )
                    }
                val slices = parseSlices(obj.optJSONArray("slices"))
                if (slices.isNotEmpty()) {
                    return NativeStorageAnalyticsSummary(
                        totalAppBytes = obj.optLong("total_app_bytes"),
                        formattedTotal = obj.optString("formatted_total"),
                        downloadedMediaBytes = obj.optLong("downloaded_media_bytes"),
                        cachedDocumentsBytes = obj.optLong("cached_documents_bytes"),
                        temporaryFilesBytes = obj.optLong("temporary_files_bytes"),
                        reclaimableBytes = obj.optLong("reclaimable_bytes"),
                        formattedReclaimable = obj.optString("formatted_reclaimable"),
                        deviceUsedPercent = obj.optDouble("device_used_percent", 0.0).toFloat(),
                        healthLabel = obj.optString("health_label", "Optimal Storage"),
                        slices = slices,
                        subBars = parseSlices(obj.optJSONArray("sub_bars"))
                    )
                }
            }
        }
        fun fmtBytes(bytes: Long): String {
            val b = bytes.coerceAtLeast(0L).toDouble()
            return when {
                b >= 1024.0 * 1024.0 * 1024.0 -> String.format(java.util.Locale.US, "%.2f GB", b / (1024.0 * 1024.0 * 1024.0))
                b >= 1024.0 * 1024.0 -> String.format(java.util.Locale.US, "%.1f MB", b / (1024.0 * 1024.0))
                b >= 1024.0 -> String.format(java.util.Locale.US, "%.0f KB", b / 1024.0)
                else -> "${bytes.coerceAtLeast(0L)} B"
            }
        }
        fun pct(bytes: Long, denom: Long): Float =
            if (denom <= 0L) 0f else ((bytes.toDouble() / denom.toDouble()) * 100.0).coerceIn(0.0, 100.0).toFloat()

        val dlMediaBytes = input.downloadedVideoBytes + input.downloadedAudioBytes + input.exportedMediaBytes
        val dlMediaCount = input.downloadedVideoCount + input.downloadedAudioCount + input.exportedMediaCount
        val cachedDocsTotal = input.cachedDocumentsBytes + input.trashedDocumentsBytes
        val cachedDocsCount = input.cachedDocumentsCount + input.trashedDocumentsCount
        val tempTotal = input.tempFilesBytes + input.artworkCacheBytes + input.lyricsCacheBytes
        val totalApp = dlMediaBytes + cachedDocsTotal + tempTotal
        val reclaimable = tempTotal + input.trashedDocumentsBytes

        val slices = listOf(
            NativeStorageAnalyticsSlice("downloaded_media", "Downloaded Media", dlMediaBytes, dlMediaCount, pct(dlMediaBytes, totalApp), fmtBytes(dlMediaBytes), false),
            NativeStorageAnalyticsSlice("cached_documents", "Cached Documents", cachedDocsTotal, cachedDocsCount, pct(cachedDocsTotal, totalApp), fmtBytes(cachedDocsTotal), input.trashedDocumentsBytes > 0L),
            NativeStorageAnalyticsSlice("temporary_files", "Temporary & Cache", tempTotal, input.tempFilesCount, pct(tempTotal, totalApp), fmtBytes(tempTotal), true)
        )
        val artAndLyrics = input.artworkCacheBytes + input.lyricsCacheBytes
        val maxSub = maxOf(
            input.downloadedVideoBytes,
            input.downloadedAudioBytes,
            input.exportedMediaBytes,
            input.cachedDocumentsBytes,
            artAndLyrics,
            input.tempFilesBytes
        )
        val subBars = listOf(
            NativeStorageAnalyticsSlice("dl_video", "Videos", input.downloadedVideoBytes, input.downloadedVideoCount, pct(input.downloadedVideoBytes, maxSub), fmtBytes(input.downloadedVideoBytes), false),
            NativeStorageAnalyticsSlice("dl_audio", "Audio", input.downloadedAudioBytes, input.downloadedAudioCount, pct(input.downloadedAudioBytes, maxSub), fmtBytes(input.downloadedAudioBytes), false),
            NativeStorageAnalyticsSlice("exported", "Converted", input.exportedMediaBytes, input.exportedMediaCount, pct(input.exportedMediaBytes, maxSub), fmtBytes(input.exportedMediaBytes), false),
            NativeStorageAnalyticsSlice("docs", "Documents", input.cachedDocumentsBytes, input.cachedDocumentsCount, pct(input.cachedDocumentsBytes, maxSub), fmtBytes(input.cachedDocumentsBytes), false),
            NativeStorageAnalyticsSlice("artwork", "Art & Lyrics", artAndLyrics, 0, pct(artAndLyrics, maxSub), fmtBytes(artAndLyrics), true),
            NativeStorageAnalyticsSlice("temp", "Temp Files", input.tempFilesBytes, input.tempFilesCount, pct(input.tempFilesBytes, maxSub), fmtBytes(input.tempFilesBytes), true)
        )
        val devUsedPct = if (input.deviceTotalBytes > 0L) {
            pct((input.deviceTotalBytes - input.deviceAvailableBytes).coerceAtLeast(0L), input.deviceTotalBytes)
        } else 0f
        val health = when {
            reclaimable >= 250L * 1024L * 1024L -> "Cleanup Recommended"
            devUsedPct >= 90f -> "Device Storage Low"
            reclaimable >= 50L * 1024L * 1024L -> "Moderate Cache"
            else -> "Optimal Storage"
        }
        return NativeStorageAnalyticsSummary(
            totalAppBytes = totalApp,
            formattedTotal = fmtBytes(totalApp),
            downloadedMediaBytes = dlMediaBytes,
            cachedDocumentsBytes = cachedDocsTotal,
            temporaryFilesBytes = tempTotal,
            reclaimableBytes = reclaimable,
            formattedReclaimable = fmtBytes(reclaimable),
            deviceUsedPercent = devUsedPct,
            healthLabel = health,
            slices = slices,
            subBars = subBars
        )
    }

    // =========================================================================
    // 6. PDF, Office, Notes & Storage Engines (`onecraft-pdf`, `onecraft-office`, `onecraft-notes`, `onecraft-storage`)
    // =========================================================================

    fun evaluateMathExpression(expression: String, kotlinFallback: () -> Double?): Double? {
        if (isNativeLoaded) {
            runCatching {
                val res = nativeEvaluateMath(expression)
                return if (res.isNaN()) null else res
            }
        }
        return kotlinFallback()
    }

    fun solveMathLines(markdown: String, kotlinFallback: () -> String): String {
        if (isNativeLoaded) {
            runCatching { return nativeSolveMathLines(markdown) }
        }
        return kotlinFallback()
    }

    fun formatBatesNumber(config: BatesStampConfig, pageIndex: Int, kotlinFallback: () -> String): String {
        if (isNativeLoaded) {
            runCatching {
                return nativeFormatBatesNumber(
                    config.prefix,
                    config.suffix,
                    config.startNumber,
                    config.zeroPadDigits,
                    pageIndex
                )
            }
        }
        return kotlinFallback()
    }

    fun parsePageRanges(spec: String, totalPages: Int): List<Int> {
        if (totalPages <= 0) return emptyList()
        if (isNativeLoaded) {
            runCatching { return nativeParsePageRanges(spec, totalPages).toList() }
        }
        val result = sortedSetOf<Int>()
        spec.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { token ->
            if (token.contains("-")) {
                val parts = token.split("-", limit = 2)
                val a = parts[0].trim().toIntOrNull()
                val b = parts.getOrNull(1)?.trim()?.toIntOrNull()
                if (a != null && b != null) {
                    val start = minOf(a, b).coerceIn(1, totalPages)
                    val end = maxOf(a, b).coerceIn(1, totalPages)
                    for (p in start..end) result.add(p - 1)
                }
            } else {
                val p = token.toIntOrNull()
                if (p != null && p in 1..totalPages) result.add(p - 1)
            }
        }
        return result.toList()
    }

    fun inspectPdfHeaderBytes(pdfBytes: ByteArray): NativePdfHeaderInfo {
        if (isNativeLoaded) {
            runCatching {
                val obj = org.json.JSONObject(nativeInspectPdfBytesJson(pdfBytes))
                return NativePdfHeaderInfo(
                    validPdf = obj.optBoolean("valid_pdf", false),
                    version = obj.optString("version", ""),
                    estimatedPages = obj.optInt("estimated_pages", 0),
                    encrypted = obj.optBoolean("encrypted", false),
                    hasEof = obj.optBoolean("has_eof", false),
                    title = obj.optString("title").takeIf { it.isNotBlank() && it != "null" },
                    author = obj.optString("author").takeIf { it.isNotBlank() && it != "null" }
                )
            }
        }
        if (pdfBytes.size < 8 || String(pdfBytes, 0, 5, Charsets.ISO_8859_1) != "%PDF-") {
            return NativePdfHeaderInfo(false, "", 0, false, false)
        }
        val text = String(pdfBytes, Charsets.ISO_8859_1)
        val version = text.substring(5, minOf(12, text.length)).takeWhile { it.isDigit() || it == '.' }.ifEmpty { "1.4" }
        val pageRegex = Regex("""/Type\s*/Page(?!s)""")
        val pages = pageRegex.findAll(text).count()
        return NativePdfHeaderInfo(
            validPdf = true,
            version = version,
            estimatedPages = pages,
            encrypted = text.contains("/Encrypt"),
            hasEof = text.contains("%%EOF")
        )
    }

    fun buildOddEvenInterleaveOrder(
        oddCount: Int,
        evenCount: Int,
        reverseEven: Boolean,
        kotlinFallback: () -> List<Pair<Boolean, Int>>
    ): List<Pair<Boolean, Int>> {
        if (isNativeLoaded) {
            runCatching {
                val flat = nativeBuildOddEvenInterleave(oddCount, evenCount, reverseEven)
                if (flat.size % 2 == 0) {
                    val out = ArrayList<Pair<Boolean, Int>>(flat.size / 2)
                    var i = 0
                    while (i + 1 < flat.size) {
                        out += ((flat[i] != 0) to flat[i + 1])
                        i += 2
                    }
                    return out
                }
            }
        }
        return kotlinFallback()
    }

    fun computeLineDiff(
        linesA: List<String>,
        linesB: List<String>,
        kotlinFallback: () -> List<PdfTextDiffLine>
    ): List<PdfTextDiffLine> {
        if (isNativeLoaded) {
            runCatching {
                val aJson = linesA.joinToString(prefix = "[", postfix = "]") { quoteJson(it) }
                val bJson = linesB.joinToString(prefix = "[", postfix = "]") { quoteJson(it) }
                val resJson = nativeComputeLineDiffJson(aJson, bJson)
                val parsed = parseDiffLinesJson(resJson)
                if (parsed != null) return parsed
            }
        }
        return kotlinFallback()
    }

    fun encodeQrMatrix(text: String, kotlinFallback: () -> QrCodeMatrix): QrCodeMatrix {
        if (isNativeLoaded) {
            runCatching {
                val payload = nativeEncodeQrMatrix(text)
                if (payload.size > 1) {
                    val size = payload[0].toInt() and 0xFF
                    if (size > 0 && payload.size == 1 + size * size) {
                        val mods = BooleanArray(size * size) { idx -> payload[1 + idx].toInt() != 0 }
                        return QrCodeMatrix(size, mods)
                    }
                }
            }
        }
        return kotlinFallback()
    }

    fun buildPptxSlideXml(title: String, bodyLines: List<String>): String {
        if (isNativeLoaded) {
            runCatching {
                val linesJson = bodyLines.joinToString(prefix = "[", postfix = "]") { quoteJson(it) }
                val xml = nativeBuildPptxSlideXml(title, linesJson)
                if (xml.isNotBlank()) return xml
            }
        }
        val titleEsc = escapeXml(title.trim())
        val bodyParas = if (bodyLines.isEmpty()) {
            """<a:p><a:r><a:rPr lang="en-US" sz="2000"/><a:t></a:t></a:r></a:p>"""
        } else {
            bodyLines.joinToString("") { line ->
                """<a:p><a:r><a:rPr lang="en-US" sz="2000"/><a:t>${escapeXml(line)}</a:t></a:r></a:p>"""
            }
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"><p:cSld><p:spTree><p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr><p:grpSpPr/><p:sp><p:nvSpPr><p:cNvPr id="2" name="Title 1"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr><p:spPr><a:xfrm><a:off x="685800" y="457200"/><a:ext cx="10820400" cy="1143000"/></a:xfrm></p:spPr><p:txBody><a:bodyPr/><a:lstStyle/><a:p><a:r><a:rPr lang="en-US" sz="3200" b="1"/><a:t>$titleEsc</a:t></a:r></a:p></p:txBody></p:sp><p:sp><p:nvSpPr><p:cNvPr id="3" name="Content 2"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr><p:spPr><a:xfrm><a:off x="685800" y="1828800"/><a:ext cx="10820400" cy="4572000"/></a:xfrm></p:spPr><p:txBody><a:bodyPr/><a:lstStyle/>$bodyParas</p:txBody></p:sp></p:spTree></p:cSld></p:sld>"""
    }

    fun buildDocxXml(title: String, paragraphs: List<String>): String {
        if (isNativeLoaded) {
            runCatching {
                val pJson = paragraphs.joinToString(prefix = "[", postfix = "]") { quoteJson(it) }
                val xml = nativeBuildDocxXml(title, pJson)
                if (xml.isNotBlank()) return xml
            }
        }
        val sb = StringBuilder()
        if (title.trim().isNotEmpty()) {
            sb.append("""<w:p><w:r><w:rPr><w:b/><w:sz w:val="36"/></w:rPr><w:t>${escapeXml(title.trim())}</w:t></w:r></w:p>""")
        }
        paragraphs.forEach { p ->
            sb.append("""<w:p><w:r><w:t xml:space="preserve">${escapeXml(p)}</w:t></w:r></w:p>""")
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>$sb<w:sectPr/></w:body></w:document>"""
    }

    fun classifyDocumentExtension(extOrName: String): NativeDocumentClassification {
        if (isNativeLoaded) {
            runCatching {
                val obj = org.json.JSONObject(nativeClassifyDocumentExtJson(extOrName))
                return NativeDocumentClassification(
                    category = obj.optString("category", "OTHER"),
                    mimeType = obj.optString("mime_type", "application/octet-stream"),
                    badge = obj.optString("badge", "FILE")
                )
            }
        }
        return when (extOrName.trim().substringAfterLast('.', extOrName.trim()).lowercase()) {
            "pdf" -> NativeDocumentClassification("PDF", "application/pdf", "PDF")
            "doc", "docx", "odt", "rtf" -> NativeDocumentClassification("WORD", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "DOC")
            "xls", "xlsx", "csv", "tsv", "ods" -> NativeDocumentClassification("EXCEL", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "XLS")
            "ppt", "pptx", "odp" -> NativeDocumentClassification("PPT", "application/vnd.openxmlformats-officedocument.presentationml.presentation", "PPT")
            "txt", "md", "markdown", "log", "json", "xml" -> NativeDocumentClassification("TXT", "text/plain", "TXT")
            else -> NativeDocumentClassification("OTHER", "application/octet-stream", "FILE")
        }
    }

    fun deduplicateDocumentKeys(items: List<NativeDocumentDedupKey>): List<String> {
        if (isNativeLoaded) {
            val json = items.joinToString(prefix = "[", postfix = "]") { item ->
                """{"id":${quoteJson(item.id)},"canonical_path":${quoteJson(item.canonicalPath)},"display_name":${quoteJson(item.displayName)},"size_bytes":${item.sizeBytes},"modified_at":${item.modifiedAt}}"""
            }
            runCatching {
                val arr = org.json.JSONArray(nativeDeduplicateDocumentsJson(json))
                return List(arr.length()) { arr.getString(it) }
            }
        }
        val sorted = items.sortedByDescending { it.modifiedAt }
        val seenPaths = HashSet<String>()
        val seenNameSize = HashSet<Pair<String, Long>>()
        val kept = mutableListOf<String>()
        for (item in sorted) {
            val normPath = item.canonicalPath.trim().replace('\\', '/').replace("//", "/").lowercase()
            if (normPath.isNotEmpty() && !seenPaths.add(normPath)) continue
            val key = item.displayName.trim().lowercase() to item.sizeBytes
            if (key.first.isNotEmpty() && item.sizeBytes > 0L && !seenNameSize.add(key)) continue
            kept += item.id
        }
        return kept
    }

    /**
     * Evaluates spreadsheet formulas (`=SUM(A1:A5)`, `=AVERAGE(...)`, `=MIN(...)`, `=MAX(...)`,
     * `=COUNT(...)`, `=IF(A1>10, 1, 0)`) delegating to `libonecraft_core.so` when loaded.
     */
    fun evaluateSpreadsheetFormula(formula: String, numericCells: Map<String, Double>): Double? {
        val expr = formula.trim()
        if (!expr.startsWith("=")) return expr.toDoubleOrNull()
        if (isNativeLoaded) {
            val json = numericCells.entries.joinToString(prefix = "{", postfix = "}") { (k, v) ->
                "${quoteJson(k.uppercase())}:$v"
            }
            runCatching {
                val res = nativeEvalFormula(expr, json)
                if (!res.isNaN()) return res
            }
        }
        return evalFormulaKotlin(expr, numericCells)
    }

    private fun evalFormulaKotlin(formula: String, cells: Map<String, Double>): Double? {
        val body = formula.removePrefix("=").trim()
        val upper = body.uppercase()

        fun stripFunc(name: String): String? {
            val prefix = "$name("
            return if (upper.startsWith(prefix) && body.endsWith(")")) {
                body.substring(prefix.length, body.length - 1)
            } else null
        }

        fun scalar(tok: String): Double? {
            val t = tok.trim()
            return t.toDoubleOrNull() ?: cells[t.uppercase()]
        }

        fun parseRef(ref: String): Pair<Int, Int>? {
            val s = ref.trim().uppercase()
            val idx = s.indexOfFirst { it.isDigit() }
            if (idx <= 0) return null
            var col = 0
            for (ch in s.substring(0, idx)) {
                if (ch !in 'A'..'Z') return null
                col = col * 26 + (ch - 'A' + 1)
            }
            val row = s.substring(idx).toIntOrNull() ?: return null
            return col to row
        }

        fun colName(colNum: Int): String {
            var c = colNum
            val sb = StringBuilder()
            while (c > 0) {
                val rem = (c - 1) % 26
                sb.append(('A'.code + rem).toChar())
                c = (c - 1) / 26
            }
            return sb.reverse().toString()
        }

        fun collectValues(argStr: String): List<Double> {
            val out = mutableListOf<Double>()
            argStr.split(',').forEach { rawTok ->
                val tok = rawTok.trim()
                if (':' in tok) {
                    val (a, b) = tok.split(':', limit = 2)
                    val p1 = parseRef(a)
                    val p2 = parseRef(b)
                    if (p1 != null && p2 != null) {
                        for (c in minOf(p1.first, p2.first)..maxOf(p1.first, p2.first)) {
                            for (r in minOf(p1.second, p2.second)..maxOf(p1.second, p2.second)) {
                                cells["${colName(c)}$r"]?.let { out += it }
                            }
                        }
                    }
                } else {
                    scalar(tok)?.let { out += it }
                }
            }
            return out
        }

        stripFunc("IF")?.let { inner ->
            val parts = inner.split(',').map { it.trim() }
            if (parts.size == 3) {
                val cond = parts[0]
                val ops = listOf(">=", "<=", "!=", "=", ">", "<")
                val matched = ops.firstOrNull { it in cond }
                val truth = if (matched != null) {
                    val (l, r) = cond.split(matched, limit = 2)
                    val lv = scalar(l) ?: 0.0
                    val rv = scalar(r) ?: 0.0
                    when (matched) {
                        ">=" -> lv >= rv
                        "<=" -> lv <= rv
                        "!=" -> abs(lv - rv) > 1e-9
                        "=" -> abs(lv - rv) <= 1e-9
                        ">" -> lv > rv
                        "<" -> lv < rv
                        else -> false
                    }
                } else {
                    (scalar(cond) ?: 0.0) != 0.0
                }
                return scalar(if (truth) parts[1] else parts[2])
            }
        }

        for (fn in listOf("SUM", "AVERAGE", "AVG", "MIN", "MAX", "COUNT")) {
            stripFunc(fn)?.let { inner ->
                val vals = collectValues(inner)
                return when (fn) {
                    "SUM" -> vals.sum()
                    "AVERAGE", "AVG" -> if (vals.isEmpty()) 0.0 else vals.average()
                    "MIN" -> vals.minOrNull()
                    "MAX" -> vals.maxOrNull()
                    "COUNT" -> vals.size.toDouble()
                    else -> null
                }
            }
        }
        return scalar(body)
    }

    // --- Minimal Pure-Kotlin JSON & XML Helpers ---

    private fun escapeXml(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }

    private fun quoteJson(raw: String): String = buildString(raw.length + 2) {
        append('"')
        for (ch in raw) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
        append('"')
    }

    private fun parseRankedHitsJson(json: String): List<NativeRankedHit>? = runCatching {
        val arr = org.json.JSONArray(json)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            NativeRankedHit(obj.getString("id"), obj.getInt("score"))
        }
    }.getOrNull()

    private fun parseLrcLinesJson(json: String): List<NativeLyricLine>? = runCatching {
        val arr = org.json.JSONArray(json)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            NativeLyricLine(obj.getLong("time_ms"), obj.getString("text"))
        }
    }.getOrNull()

    /**
     * Offline extractive summarizer (`onecraft-notes::summarize_text_offline`) powering
     * the YouTube-style `"✦ Summarise the video"` sheet and NoteCraft digests with zero cloud calls.
     */
    fun summarizeTextOffline(text: String, maxBullets: Int = 3): OfflineSummaryResult {
        val limit = maxBullets.coerceIn(1, 6)
        if (isNativeLoaded) {
            runCatching {
                val json = nativeSummarizeTextJson(text, limit)
                val obj = org.json.JSONObject(json)
                val bulletsArr = obj.optJSONArray("bullets")
                val kwArr = obj.optJSONArray("keywords")
                return OfflineSummaryResult(
                    headline = obj.optString("headline"),
                    bullets = List(bulletsArr?.length() ?: 0) { bulletsArr!!.optString(it) },
                    keywords = List(kwArr?.length() ?: 0) { kwArr!!.optString(it) },
                    sentenceCount = obj.optInt("sentence_count")
                )
            }
        }
        val stopWords = setOf(
            "the", "and", "for", "that", "this", "with", "from", "have", "were", "been",
            "are", "was", "will", "your", "about", "into", "their", "there", "what", "when",
            "which", "would", "could", "should", "they", "them", "then", "than", "also", "just",
            "very", "more", "most", "some", "such", "only", "over", "each", "like", "here"
        )
        val sentences = text
            .split(Regex("(?<=[.!?])\\s+|\\n+"))
            .map { it.trim() }
            .filter { it.length >= 10 }
        if (sentences.isEmpty()) {
            return OfflineSummaryResult(
                headline = "No transcript or notes available yet.",
                bullets = emptyList(),
                keywords = emptyList(),
                sentenceCount = 0
            )
        }
        val freq = mutableMapOf<String, Int>()
        val wordRegex = Regex("[A-Za-z0-9]+")
        sentences.forEach { sentence ->
            wordRegex.findAll(sentence.lowercase()).forEach { m ->
                val w = m.value
                if (w.length >= 3 && w !in stopWords) {
                    freq[w] = (freq[w] ?: 0) + 1
                }
            }
        }
        val scored = sentences.mapIndexed { idx, s ->
            val words = wordRegex.findAll(s.lowercase()).map { it.value }.toList()
            if (words.isEmpty()) idx to 0.0
            else {
                val sum = words.sumOf { freq[it] ?: 0 }.toDouble()
                val boost = when (idx) {
                    0 -> 1.25
                    sentences.lastIndex -> 1.10
                    else -> 1.0
                }
                idx to (sum / kotlin.math.sqrt(words.size.toDouble())) * boost
            }
        }.sortedByDescending { it.second }
        val selectedIndices = scored.take(limit).map { it.first }.sorted()
        val bullets = selectedIndices.map { sentences[it] }
        val keywords = freq.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(5)
            .map { it.key }
        return OfflineSummaryResult(
            headline = bullets.firstOrNull() ?: sentences.first(),
            bullets = bullets,
            keywords = keywords,
            sentenceCount = sentences.size
        )
    }

    private fun parseDiffLinesJson(json: String): List<PdfTextDiffLine>? = runCatching {
        val arr = org.json.JSONArray(json)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            val kind = when (obj.getString("kind")) {
                "ADDED" -> DiffLineKind.ADDED
                "REMOVED" -> DiffLineKind.REMOVED
                else -> DiffLineKind.UNCHANGED
            }
            PdfTextDiffLine(kind, obj.getString("text"))
        }
    }.getOrNull()
}
