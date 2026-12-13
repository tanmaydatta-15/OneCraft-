/*
 * OneCraft — Unified Offline-First Media & Document Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Unified Kotlin JNI facade to the Rust Native Core (`libonecraft_core.so` from `crates/onecraft-core`)
 * with bit-identical pure-Kotlin fallbacks whenever the precompiled native shared library is absent.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.nativecore

import com.tanmaydatta.onecraft.docs.BatesStampConfig
import com.tanmaydatta.onecraft.docs.DiffLineKind
import com.tanmaydatta.onecraft.docs.PdfTextDiffLine
import com.tanmaydatta.onecraft.docs.QrCodeMatrix
import java.security.MessageDigest
import kotlin.math.abs

data class RustCoreModuleInfo(
    val id: String,
    val name: String,
    val runtime: String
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

    // --- Rust JNI Declarations (`crates/onecraft-core/src/lib.rs`) ---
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
    private external fun nativeSolveToneMatrix(normX: Float, normY: Float): FloatArray
    private external fun nativeInterpolateBandMillibels(targetFreqHz: Int, uiBandsDb: FloatArray, minLevelMb: Short, maxLevelMb: Short): Short
    private external fun nativePlanParallelChunks(totalBytes: Long, maxSliceBytes: Long): LongArray
    private external fun nativeResolveOutputContainer(requested: String, presetExt: String, videoCodec: String, audioCodec: String, audioExt: String): String
    private external fun nativeNormalizeBrowserUrl(raw: String): String
    private external fun nativeIsDetectableMediaUrl(url: String): Boolean
    private external fun nativeEvaluateMath(expression: String): Double
    private external fun nativeSolveMathLines(markdown: String): String
    private external fun nativeEvalFormula(formula: String, gridJson: String): Double
    private external fun nativeFormatBatesNumber(prefix: String, suffix: String, startNumber: Int, zeroPadDigits: Int, pageIndex: Int): String
    private external fun nativeBuildOddEvenInterleave(oddCount: Int, evenCount: Int, reverseEven: Boolean): IntArray
    private external fun nativeComputeLineDiffJson(linesAJson: String, linesBJson: String): String
    private external fun nativeEncodeQrMatrix(text: String): ByteArray
    private external fun nativeSummarizeTextJson(text: String, maxBullets: Int): String

    fun coreVersion(): String =
        if (isNativeLoaded) runCatching { nativeCoreVersion() }.getOrDefault("onecraft-core v3.2.0 (Rust Native)")
        else "onecraft-core v3.2.0 (Rust Core • Kotlin Fallback)"

    fun coreModules(): List<RustCoreModuleInfo> {
        val runtime = if (isNativeLoaded) "Rust Native (.so)" else "Kotlin Bridge Fallback"
        return listOf(
            RustCoreModuleInfo("pdf_engine", "PDF Bates, Duplex, Diff & Offline QR", runtime),
            RustCoreModuleInfo("office_engine", "GridCraft Formulas, PPTX Geometry & WYSIWYG", runtime),
            RustCoreModuleInfo("note_engine", "Math Solver & Offline Extractive Summarizer", runtime),
            RustCoreModuleInfo("media_engine", "Magic Bytes, Title Cleaner, Lyrics, DSP & Downloader", runtime)
        )
    }

    // =========================================================================
    // 1. Media Core (Validation, Magic Bytes, Filename Sanitizer, SHA-256, Search)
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

    // =========================================================================
    // 2. Smart Title Cleaner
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
    // 3. Lyrics Engine (LRC Parser & Multi-Script Romanizer)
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
    // 4. DSP 10-Band Tone Matrix & Hardware EQ Interpolator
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
    // 5. Downloader Planner (Range Chunker, Container Router, Browser URL Helper)
    // =========================================================================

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

    fun isDetectableMediaUrl(url: String, kotlinFallback: () -> Boolean): Boolean {
        if (isNativeLoaded) {
            runCatching { return nativeIsDetectableMediaUrl(url) }
        }
        return kotlinFallback()
    }

    // =========================================================================
    // 6. Docs, Math, GridCraft & Stirling PDF Pure Engines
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

    // --- Minimal Pure-Kotlin JSON Helpers (JVM-test & Android safe) ---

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
     * Offline extractive summarizer (`note_engine::summarize_text_offline`) powering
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
