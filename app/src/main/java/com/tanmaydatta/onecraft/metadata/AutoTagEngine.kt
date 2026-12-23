/*
 * OneCraft — Offline-First 1-Click Auto-Tag Engine
 * Cleans track title/artist (including "Artist - Title" filename fallback),
 * optionally enriches tags/cover/lyrics from open public endpoints (iTunes Search & LRCLIB),
 * embeds ID3/MP4/Vorbis tags + USLT/©lyr lyrics losslessly via AudioMetadataEngine (FFmpeg -c:a copy),
 * triggers MediaScannerConnection, and reports live status updates.
 */
package com.tanmaydatta.onecraft.metadata

import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import com.tanmaydatta.onecraft.data.model.MediaTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

data class CleanedSearchTerms(
    val cleanTitle: String,
    val cleanArtist: String,
    val primaryArtist: String,
    val query: String,
)

data class AutoTagOutcome(
    val tags: EditableAudioTags,
    val artworkUri: String?,
    val writtenToFile: Boolean,
    val matchedOnline: Boolean,
    val summary: String,
    val needsWritePermission: android.content.IntentSender? = null,
    val renamedFilePath: String? = null,
)

object AutoTagEngine {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val prefixJunkPatterns = listOf(
        Regex("""^(?i)(spotidown\.app|ytmp3|y2mate|savemp3|snaptube)\s*[-–—_]\s*"""),
    )

    private val suffixNoisePatterns = listOf(
        Regex("""\.(?i)(mp3|m4a|flac|opus|ogg|wav|aac|mp4|mkv|webm)$"""),
        Regex("""(?i)\s*[\[(]\s*from\s+["'“”]?[^)\]]*["'“”]?\s*[\])]"""),
        Regex("""(?i)\s*[\[(]\s*(official\s*(music\s*)?video|official\s*audio|lyric\s*video|lyrics?|visualizer|hd|4k|hq|full\s*song|audio\s*only|mpeg|320\s*kbps|remix|reverb|slowed|sped\s*up|karaoke|instrumental|version|edit|ost|soundtrack|motion\s*picture|theme|radio\s*edit|bonus\s*track)\b[^)\]]*[\])]"""),
        Regex("""(?i)\s*[-–—]\s*topic$"""),
    )

    private val trailingBracketNoise = Regex("""\s*[\[(][^)\]]{1,60}[\])]\s*$""")

    fun cleanSearchTerms(rawTitle: String, rawArtist: String): CleanedSearchTerms {
        var title = rawTitle.trim()
        var artist = rawArtist.trim()

        prefixJunkPatterns.forEach { rx -> title = title.replace(rx, "") }
        suffixNoisePatterns.forEach { rx -> title = title.replace(rx, " ") }
        title = title.replace('_', ' ')
            .replace(Regex("""\s*,\s*"""), ", ")
            .replace(Regex("""\s{2,}"""), " ")
            .trim(' ', '-', '–', '—')

        if (artist.equals("<unknown>", ignoreCase = true) ||
            artist.equals("unknown", ignoreCase = true) ||
            artist.equals("Unknown Artist", ignoreCase = true) ||
            artist.startsWith("OneCraft", ignoreCase = true)
        ) {
            artist = ""
        }
        prefixJunkPatterns.forEach { rx -> artist = artist.replace(rx, "") }
        suffixNoisePatterns.forEach { rx -> artist = artist.replace(rx, " ") }
        artist = artist.replace('_', ' ')
            .replace(Regex("""\s*,\s*"""), ", ")
            .replace(Regex("""\s{2,}"""), " ")
            .trim(' ', '-', '–', '—')

        // Split "Artist - Title" when artist is missing
        if (artist.isBlank()) {
            val sep = listOf(" - ", " – ", " — ").firstOrNull { title.contains(it) }
            if (sep != null) {
                val left = title.substringBefore(sep).trim()
                val right = title.substringAfter(sep).trim()
                if (left.isNotBlank() && right.isNotBlank()) {
                    artist = left
                    title = right
                }
            }
        }

        // Strip remaining trailing noise parentheticals/brackets from title (e.g. "(From ...)", "(Remix)")
        var prevTitle: String
        do {
            prevTitle = title
            val stripped = title.replace(trailingBracketNoise, "").trim(' ', '-', '–', '—')
            if (stripped.isNotBlank()) title = stripped
        } while (title != prevTitle)

        title = title.replace(Regex("""\s*,\s*"""), ", ")
            .replace(Regex("""\s{2,}"""), " ")
            .trim(' ', '-', '–', '—')
            .ifBlank { rawTitle.trim() }

        artist = artist.replace(Regex("""\s*,\s*"""), ", ")
            .replace(Regex("""\s{2,}"""), " ")
            .trim(' ', '-', '–', '—')

        val primaryArtist = artist
            .split(Regex("""\s*(?:,|&|\bfeat\.?|\bft\.?|\bfeaturing|\bx\b)\s*""", RegexOption.IGNORE_CASE))
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            .orEmpty()

        val query = listOf(title, primaryArtist).filter { it.isNotBlank() }.joinToString(" ")
        return CleanedSearchTerms(
            cleanTitle = title,
            cleanArtist = artist,
            primaryArtist = primaryArtist,
            query = query,
        )
    }

    fun cleanFilenameFallback(rawTitle: String, rawArtist: String): Pair<String, String> {
        val terms = cleanSearchTerms(rawTitle, rawArtist)
        return terms.cleanTitle to terms.cleanArtist
    }

    private fun scoreItunesCandidate(item: JSONObject, terms: CleanedSearchTerms, durationMs: Long): Int {
        val tName = item.optString("trackName").lowercase(Locale.US)
        val aName = item.optString("artistName").lowercase(Locale.US)
        val wantTitle = terms.cleanTitle.lowercase(Locale.US)
        val wantArtist = terms.primaryArtist.lowercase(Locale.US)
        var score = 0
        if (wantTitle.isNotBlank()) {
            when {
                tName == wantTitle -> score += 100
                tName.contains(wantTitle) || wantTitle.contains(tName) -> score += 60
            }
        }
        if (wantArtist.isNotBlank()) {
            when {
                aName == wantArtist -> score += 80
                aName.contains(wantArtist) || wantArtist.contains(aName) -> score += 50
            }
        }
        val itemDur = item.optLong("trackTimeMillis", 0L)
        if (durationMs > 10_000L && itemDur > 10_000L) {
            val diffSec = kotlin.math.abs(durationMs - itemDur) / 1000L
            score += (30 - diffSec.toInt()).coerceAtLeast(-20)
        }
        return score
    }

    private fun queryItunes(query: String, country: String?): org.json.JSONArray? {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val countryParam = if (!country.isNullOrBlank()) "&country=$country" else ""
        val url = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=5$countryParam"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "OneCraft/3.x (https://github.com/tanmaydatta-15/OneCraft-)")
            .build()
        return httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("iTunes API HTTP ${resp.code}")
            }
            val body = resp.body?.string().orEmpty()
            JSONObject(body).optJSONArray("results")
        }
    }

    suspend fun autoTagAndEmbed(
        context: Context,
        track: MediaTrack,
        saveToFile: Boolean = true,
        onStatus: (String) -> Unit = {},
    ): AutoTagOutcome = withContext(Dispatchers.IO) {
        onStatus("Searching…")

        val inspected = runCatching { AudioMetadataEngine.inspectTrack(context, track) }.getOrNull()
        val baseTags = inspected?.tags ?: EditableAudioTags(
            title = track.title,
            artist = track.artist,
            album = track.album,
            albumArtist = track.albumArtist,
            composer = track.composer,
            genre = track.genre,
            lyricist = track.lyricist,
            trackNumber = track.trackNumber,
            discNumber = track.discNumber,
            year = track.year,
            comment = track.comment,
            embeddedLyrics = track.embeddedLyrics,
        )

        val terms = cleanSearchTerms(baseTags.title, baseTags.artist)
        var resolvedTitle = terms.cleanTitle
        var resolvedArtist = terms.cleanArtist
        var resolvedAlbum = baseTags.album
        var resolvedGenre = baseTags.genre
        var resolvedYear = baseTags.year
        var resolvedTrackNum = baseTags.trackNumber
        var resolvedLyrics = baseTags.embeddedLyrics
        var tempCoverUri: Uri? = null
        var matchedOnline = false
        var searchError: String? = null

        // 1. Query open iTunes Search API (India storefront first, retry globally if empty)
        if (terms.query.isNotBlank()) {
            try {
                var results = queryItunes(terms.query, "IN")
                if (results == null || results.length() == 0) {
                    results = queryItunes(terms.query, null)
                }
                if ((results == null || results.length() == 0) && terms.cleanTitle != terms.query) {
                    results = queryItunes(terms.cleanTitle, "IN")
                    if (results == null || results.length() == 0) {
                        results = queryItunes(terms.cleanTitle, null)
                    }
                }
                if (results != null && results.length() > 0) {
                    var bestItem = results.getJSONObject(0)
                    var bestScore = scoreItunesCandidate(bestItem, terms, track.durationMs)
                    for (i in 1 until results.length()) {
                        val cand = results.optJSONObject(i) ?: continue
                        val sc = scoreItunesCandidate(cand, terms, track.durationMs)
                        if (sc > bestScore) {
                            bestScore = sc
                            bestItem = cand
                        }
                    }
                    bestItem.optString("trackName").takeIf { it.isNotBlank() }?.let { resolvedTitle = it }
                    bestItem.optString("artistName").takeIf { it.isNotBlank() }?.let { resolvedArtist = it }
                    bestItem.optString("collectionName").takeIf { it.isNotBlank() }?.let { resolvedAlbum = it }
                    bestItem.optString("primaryGenreName").takeIf { it.isNotBlank() }?.let { resolvedGenre = it }
                    bestItem.optString("releaseDate").take(4).takeIf { it.length == 4 }?.let { resolvedYear = it }
                    val tNum = bestItem.optInt("trackNumber", 0)
                    if (tNum > 0) resolvedTrackNum = tNum.toString()
                    matchedOnline = true

                    val art100 = bestItem.optString("artworkUrl100")
                    if (art100.isNotBlank()) {
                        val artCandidates = listOf(
                            art100.replace("100x100bb", "1000x1000bb"),
                            art100.replace("100x100bb", "600x600bb"),
                        ).distinct()
                        for (artUrl in artCandidates) {
                            val ok = runCatching {
                                val artReq = Request.Builder()
                                    .url(artUrl)
                                    .header("User-Agent", "OneCraft/3.x (https://github.com/tanmaydatta-15/OneCraft-)")
                                    .build()
                                httpClient.newCall(artReq).execute().use { artResp ->
                                    val bytes = artResp.body?.bytes()
                                    if (artResp.isSuccessful && bytes != null && bytes.size > 1024) {
                                        val dir = File(context.cacheDir, "autotag_art").apply { mkdirs() }
                                        val file = File(dir, "${track.id.hashCode()}_${System.currentTimeMillis()}.jpg")
                                        FileOutputStream(file).use { it.write(bytes) }
                                        tempCoverUri = Uri.fromFile(file)
                                        true
                                    } else false
                                }
                            }.getOrDefault(false)
                            if (ok) break
                        }
                    }
                }
            } catch (t: Throwable) {
                searchError = t.message ?: t.javaClass.simpleName
                com.tanmaydatta.onecraft.OneCraftApplication.appendErrorLog(
                    context,
                    "AutoTagEngine.iTunes",
                    "Search failed for '${terms.query}': $searchError",
                    t
                )
            }
        }

        if (!matchedOnline) {
            val msg = if (!searchError.isNullOrBlank()) "Search failed: $searchError" else "No match found"
            onStatus(msg)
            return@withContext AutoTagOutcome(
                tags = baseTags.copy(title = resolvedTitle, artist = resolvedArtist),
                artworkUri = track.artworkUriString,
                writtenToFile = false,
                matchedOnline = false,
                summary = if (!searchError.isNullOrBlank()) {
                    "iTunes lookup failed: $searchError"
                } else {
                    "No match found for \"${terms.query}\""
                },
            )
        }

        // 2. Fetch synced/plain lyrics via LRCLIB if missing
        if (resolvedLyrics.isBlank()) {
            runCatching {
                val lyricsRepo = LyricsRepository(context)
                val probeTrack = track.copy(title = resolvedTitle, artist = resolvedArtist, album = resolvedAlbum)
                val fetched = lyricsRepo.fetchFromProvider(probeTrack, LyricsProvider.LRCLIB, bypassCache = true)
                if (fetched != null && fetched.hasLyrics) {
                    resolvedLyrics = if (fetched.isSynced && fetched.lines.isNotEmpty()) {
                        fetched.lines.joinToString("\n") { line ->
                            val totalSec = (line.timeMs / 1000L).coerceAtLeast(0L)
                            val min = totalSec / 60L
                            val sec = totalSec % 60L
                            val cs = ((line.timeMs % 1000L) / 10L).coerceIn(0L, 99L)
                            String.format(Locale.US, "[%02d:%02d.%02d]%s", min, sec, cs, line.text)
                        }
                    } else {
                        fetched.plainText
                    }
                }
            }
        }

        val updatedTags = baseTags.copy(
            title = resolvedTitle,
            artist = resolvedArtist,
            album = resolvedAlbum,
            genre = resolvedGenre,
            year = resolvedYear,
            trackNumber = resolvedTrackNum,
            embeddedLyrics = resolvedLyrics,
        )

        if (!saveToFile) {
            onStatus("Matched")
            return@withContext AutoTagOutcome(
                tags = updatedTags,
                artworkUri = tempCoverUri?.toString() ?: track.artworkUriString,
                writtenToFile = false,
                matchedOnline = true,
                summary = "Matched \"$resolvedTitle\" by $resolvedArtist",
            )
        }

        onStatus("Writing tags…")
        val saveRes = try {
            AudioMetadataEngine.saveTags(
                context = context,
                track = track,
                tags = updatedTags,
                newArtworkUri = tempCoverUri,
                removeArtwork = false,
            )
        } catch (t: Throwable) {
            TagSaveResult.Error(t.message ?: "Failed to embed tags")
        }

        // Trigger MediaScanner for file:// URIs so Android picks up the updated tags immediately
        runCatching {
            val scanPath = (saveRes as? TagSaveResult.Success)?.renamedFilePath
                ?: Uri.parse(track.uriString).takeIf { it.scheme == "file" }?.path
            if (!scanPath.isNullOrBlank()) {
                MediaScannerConnection.scanFile(context, arrayOf(scanPath), null, null)
            }
        }

        when (saveRes) {
            is TagSaveResult.Success -> {
                if (saveRes.writtenToFile) {
                    onStatus("Done")
                } else {
                    onStatus("Not written to file")
                }
                AutoTagOutcome(
                    tags = saveRes.updatedTags,
                    artworkUri = saveRes.updatedArtworkUri ?: track.artworkUriString,
                    writtenToFile = saveRes.writtenToFile,
                    matchedOnline = true,
                    summary = if (saveRes.writtenToFile) {
                        "Embedded tags, art & lyrics for \"$resolvedTitle\""
                    } else {
                        "Match found, but audio file was not updated"
                    },
                    renamedFilePath = saveRes.renamedFilePath,
                )
            }
            is TagSaveResult.NeedsWritePermission -> {
                onStatus("Write permission needed")
                AutoTagOutcome(
                    tags = updatedTags,
                    artworkUri = tempCoverUri?.toString() ?: track.artworkUriString,
                    writtenToFile = false,
                    matchedOnline = true,
                    summary = "Permission needed to write into audio file",
                    needsWritePermission = saveRes.intentSender,
                )
            }
            is TagSaveResult.Error -> {
                com.tanmaydatta.onecraft.OneCraftApplication.appendErrorLog(
                    context,
                    "AutoTagEngine.saveTags",
                    "Failed writing tags for ${track.uriString}: ${saveRes.message}"
                )
                onStatus("Failed: ${saveRes.message}")
                AutoTagOutcome(
                    tags = updatedTags,
                    artworkUri = tempCoverUri?.toString() ?: track.artworkUriString,
                    writtenToFile = false,
                    matchedOnline = true,
                    summary = saveRes.message,
                )
            }
        }
    }
}
