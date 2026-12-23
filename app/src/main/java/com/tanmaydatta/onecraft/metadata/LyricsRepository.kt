package com.tanmaydatta.onecraft.metadata

import android.content.Context
import android.text.Html
import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.local.LyricsPriorityPref
import com.tanmaydatta.onecraft.data.model.LyricLine
import com.tanmaydatta.onecraft.data.model.MediaTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class LyricsProvider(val label: String) {
    LRCLIB("LrcLib"),
    GENIUS("Genius"),
    EMBEDDED("Embedded")
}

@Immutable
data class LyricsFetchResult(
    val provider: LyricsProvider,
    val isSynced: Boolean,
    val lines: List<LyricLine>,
    val plainText: String,
    val attribution: String = ""
) {
    val hasLyrics: Boolean
        get() = lines.isNotEmpty() || plainText.isNotBlank()
}

@Immutable
data class LyricsUiState(
    val trackId: String? = null,
    val activeProvider: LyricsProvider = LyricsProvider.LRCLIB,
    val isLoading: Boolean = false,
    val results: Map<LyricsProvider, LyricsFetchResult> = emptyMap(),
    val syncOffsetMs: Long = 0L,
    val customQueryTitle: String = "",
    val customQueryArtist: String = "",
    val errorMessage: String? = null
) {
    val activeResult: LyricsFetchResult?
        get() = results[activeProvider]
}

/**
 * Multi-source lyrics engine supporting LrcLib (synced time-coded LRC + plain),
 * Genius (web lyrics search + HTML extraction), and Embedded audio tags (ID3/Vorbis).
 */
class LyricsRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val cache = ConcurrentHashMap<String, LyricsFetchResult>()

    fun clearCache(): Int {
        val count = cache.size
        cache.clear()
        return count
    }

    fun estimatedCacheSizeBytes(): Long {
        var total = 0L
        for (entry in cache.values) {
            total += entry.plainText.toByteArray().size.toLong()
            total += entry.lines.sumOf { it.text.toByteArray().size.toLong() + 16L }
        }
        return total
    }

    fun cachedEntryCount(): Int = cache.size

    fun orderedProviders(priority: LyricsPriorityPref): List<LyricsProvider> = when (priority) {
        LyricsPriorityPref.SYNCED_FIRST -> listOf(
            LyricsProvider.LRCLIB,
            LyricsProvider.GENIUS,
            LyricsProvider.EMBEDDED
        )
        LyricsPriorityPref.EMBEDDED_FIRST -> listOf(
            LyricsProvider.EMBEDDED,
            LyricsProvider.LRCLIB,
            LyricsProvider.GENIUS
        )
        LyricsPriorityPref.AUTO_MATCH -> listOf(
            LyricsProvider.GENIUS,
            LyricsProvider.LRCLIB,
            LyricsProvider.EMBEDDED
        )
    }

    suspend fun fetchFromProvider(
        track: MediaTrack,
        provider: LyricsProvider,
        titleOverride: String? = null,
        artistOverride: String? = null,
        bypassCache: Boolean = false
    ): LyricsFetchResult? = withContext(Dispatchers.IO) {
        val cleanTitle = cleanQueryTerm(titleOverride?.takeIf { it.isNotBlank() } ?: track.title)
        val rawArtist = artistOverride?.takeIf { it.isNotBlank() } ?: track.artist
        val cleanArtist = cleanArtistTerm(rawArtist)
        val cacheKey = "${track.id}|${provider.name}|$cleanTitle|$cleanArtist"

        if (!bypassCache) {
            cache[cacheKey]?.let { return@withContext it }
        }

        val fetched = when (provider) {
            LyricsProvider.EMBEDDED -> fetchEmbeddedLyrics(track)
            LyricsProvider.LRCLIB -> fetchFromLrcLib(cleanTitle, cleanArtist, track.durationMs)
            LyricsProvider.GENIUS -> fetchFromGenius(cleanTitle, cleanArtist)
        }

        if (fetched != null && fetched.hasLyrics) {
            cache[cacheKey] = fetched
        }
        fetched
    }

    private suspend fun fetchEmbeddedLyrics(track: MediaTrack): LyricsFetchResult? {
        if (track.lyrics.isNotEmpty()) {
            val synced = track.lyrics.any { it.timeMs > 0L }
            val plain = track.lyrics.joinToString("\n") { it.text }
            return LyricsFetchResult(
                provider = LyricsProvider.EMBEDDED,
                isSynced = synced,
                lines = track.lyrics,
                plainText = plain,
                attribution = "Embedded audio metadata"
            )
        }
        val inlineEmbedded = track.embeddedLyrics.trim()
        val rawEmbedded = if (inlineEmbedded.isNotBlank()) {
            inlineEmbedded
        } else {
            val inspected = runCatching { AudioMetadataEngine.inspectTrack(context, track) }.getOrNull()
            inspected?.tags?.embeddedLyrics?.trim().orEmpty()
        }
        if (rawEmbedded.isBlank()) return null

        val parsed = AudioMetadataEngine.parseLyricsText(rawEmbedded, track.durationMs)
        val isSynced = rawEmbedded.contains(Regex("""\[\d{1,2}:\d{2}"""))
        val plain = if (parsed.isNotEmpty()) parsed.joinToString("\n") { it.text } else rawEmbedded
        return LyricsFetchResult(
            provider = LyricsProvider.EMBEDDED,
            isSynced = isSynced,
            lines = parsed,
            plainText = plain,
            attribution = "Embedded ID3 / Vorbis tags"
        )
    }

    private fun fetchFromLrcLib(
        title: String,
        artist: String,
        durationMs: Long
    ): LyricsFetchResult? {
        if (title.isBlank()) return null
        val encTitle = encodeUrl(title)
        val encArtist = encodeUrl(artist)

        // 1. Direct exact get endpoint when artist is known
        if (artist.isNotBlank()) {
            val durSec = (durationMs / 1000L).takeIf { it > 10L }
            val getUrl = buildString {
                append("https://lrclib.net/api/get?track_name=").append(encTitle)
                append("&artist_name=").append(encArtist)
                if (durSec != null) append("&duration=").append(durSec)
            }
            parseLrcLibObject(executeGet(getUrl), durationMs)?.let { return it }
        }

        // 2. Fallback to LrcLib fuzzy search endpoint
        val query = encodeUrl(if (artist.isNotBlank()) "$title $artist" else title)
        val searchBody = executeGet("https://lrclib.net/api/search?q=$query") ?: return null
        val arr = runCatching { JSONArray(searchBody) }.getOrNull() ?: return null
        var bestPlain: LyricsFetchResult? = null
        for (i in 0 until arr.length().coerceAtMost(8)) {
            val obj = arr.optJSONObject(i) ?: continue
            val candidate = parseLrcLibJson(obj, durationMs) ?: continue
            if (candidate.isSynced) return candidate
            if (bestPlain == null) bestPlain = candidate
        }
        return bestPlain
    }

    private fun parseLrcLibObject(body: String?, durationMs: Long): LyricsFetchResult? {
        if (body.isNullOrBlank()) return null
        val obj = runCatching { JSONObject(body) }.getOrNull() ?: return null
        return parseLrcLibJson(obj, durationMs)
    }

    private fun parseLrcLibJson(obj: JSONObject, durationMs: Long): LyricsFetchResult? {
        val syncedRaw = obj.optString("syncedLyrics", "").trim()
        val plainRaw = obj.optString("plainLyrics", "").trim()
        val trackName = obj.optString("trackName", "").trim()
        val artistName = obj.optString("artistName", "").trim()
        val attribution = buildString {
            append("LrcLib")
            if (trackName.isNotBlank()) {
                append(" • ").append(trackName)
                if (artistName.isNotBlank()) append(" — ").append(artistName)
            }
        }

        if (syncedRaw.isNotBlank() && !syncedRaw.equals("null", ignoreCase = true)) {
            val lines = AudioMetadataEngine.parseLyricsText(syncedRaw, durationMs)
            if (lines.isNotEmpty()) {
                return LyricsFetchResult(
                    provider = LyricsProvider.LRCLIB,
                    isSynced = true,
                    lines = lines,
                    plainText = plainRaw.ifBlank { lines.joinToString("\n") { it.text } },
                    attribution = attribution
                )
            }
        }
        if (plainRaw.isNotBlank() && !plainRaw.equals("null", ignoreCase = true)) {
            val lines = plainRaw.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .mapIndexed { idx, line -> LyricLine(idx * 3500L, line) }
            return LyricsFetchResult(
                provider = LyricsProvider.LRCLIB,
                isSynced = false,
                lines = lines,
                plainText = plainRaw,
                attribution = attribution
            )
        }
        return null
    }

    private fun fetchFromGenius(title: String, artist: String): LyricsFetchResult? {
        if (title.isBlank()) return null
        val q = encodeUrl(if (artist.isNotBlank()) "$title $artist" else title)
        val searchBody = executeGet("https://genius.com/api/search/song?q=$q") ?: return null
        val root = runCatching { JSONObject(searchBody) }.getOrNull() ?: return null
        val sections = root.optJSONObject("response")?.optJSONArray("sections") ?: return null

        var songUrl: String? = null
        var fullTitle = ""
        outer@ for (i in 0 until sections.length()) {
            val hits = sections.optJSONObject(i)?.optJSONArray("hits") ?: continue
            for (j in 0 until hits.length()) {
                val hit = hits.optJSONObject(j) ?: continue
                val res = hit.optJSONObject("result") ?: continue
                val url = res.optString("url", "")
                if (url.startsWith("https://genius.com/") && !url.contains("/albums/")) {
                    songUrl = url
                    fullTitle = res.optString("full_title", res.optString("title", ""))
                    break@outer
                }
            }
        }

        val targetUrl = songUrl ?: return null
        val html = executeGet(targetUrl) ?: return null
        val extracted = extractGeniusLyricsFromHtml(html)
        if (extracted.isBlank()) return null

        val lines = extracted.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapIndexed { idx, line -> LyricLine(idx * 3500L, line) }

        return LyricsFetchResult(
            provider = LyricsProvider.GENIUS,
            isSynced = false,
            lines = lines,
            plainText = extracted,
            attribution = if (fullTitle.isNotBlank()) "Genius • $fullTitle" else "Genius Lyrics"
        )
    }

    private fun extractGeniusLyricsFromHtml(html: String): String {
        val marker = "data-lyrics-container=\"true\""
        val sb = StringBuilder()
        var searchFrom = 0
        while (true) {
            val attrIdx = html.indexOf(marker, searchFrom)
            if (attrIdx < 0) break
            val openEnd = html.indexOf('>', attrIdx)
            if (openEnd < 0) break

            // Walk balanced <div> ... </div> tags so nested spans/links are preserved cleanly
            var depth = 1
            var cursor = openEnd + 1
            while (cursor < html.length && depth > 0) {
                val nextOpen = html.indexOf("<div", cursor, ignoreCase = true)
                val nextClose = html.indexOf("</div>", cursor, ignoreCase = true)
                if (nextClose < 0) break
                if (nextOpen in 0 until nextClose) {
                    depth++
                    cursor = nextOpen + 4
                } else {
                    depth--
                    if (depth == 0) {
                        val inner = html.substring(openEnd + 1, nextClose)
                        val normalized = inner
                            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
                            .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n")
                            .replace(Regex("<[^>]+>"), "")
                        val decoded = Html.fromHtml(normalized, Html.FROM_HTML_MODE_LEGACY).toString()
                        if (decoded.isNotBlank()) {
                            if (sb.isNotEmpty()) sb.append("\n")
                            sb.append(decoded.trim())
                        }
                        searchFrom = nextClose + 6
                        break
                    } else {
                        cursor = nextClose + 6
                    }
                }
            }
            if (depth != 0) break
        }

        return sb.toString()
            .lines()
            .map { it.trim() }
            .filterIndexed { idx, line ->
                line.isNotEmpty() || (idx > 0 && idx < sb.length - 1)
            }
            .joinToString("\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private fun executeGet(url: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header(
                    "User-Agent",
                    "OneCraft/3.0 (https://github.com/tanmaydatta-15/OneCraft-)"
                )
                .header("Accept", "application/json, text/html;q=0.9, */*;q=0.8")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        }.getOrNull()
    }

    private fun cleanQueryTerm(raw: String): String {
        return raw
            .replace(Regex("\\([^)]*(official|video|audio|lyric|hq|hd|remaster|4k)[^)]*\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\[[^]]*(official|video|audio|lyric|hq|hd|remaster|4k)[^]]*]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\.(mp3|m4a|flac|opus|wav|mp4|mkv|webm)$", RegexOption.IGNORE_CASE), "")
            .replace("_", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun cleanArtistTerm(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() ||
            trimmed.equals("<unknown>", ignoreCase = true) ||
            trimmed.equals("unknown", ignoreCase = true) ||
            trimmed.startsWith("OneCraft", ignoreCase = true)
        ) {
            return ""
        }
        return trimmed
            .replace(Regex("\\s*(feat\\.|ft\\.|featuring).*$", RegexOption.IGNORE_CASE), "")
            .replace(" - Topic", "", ignoreCase = true)
            .trim()
    }

    private fun encodeUrl(value: String): String =
        runCatching { URLEncoder.encode(value, "UTF-8") }.getOrDefault(value)
}
