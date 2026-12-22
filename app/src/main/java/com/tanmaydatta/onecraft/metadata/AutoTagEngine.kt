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

data class AutoTagOutcome(
    val tags: EditableAudioTags,
    val artworkUri: String?,
    val writtenToFile: Boolean,
    val matchedOnline: Boolean,
    val summary: String,
    val needsWritePermission: android.content.IntentSender? = null,
)

object AutoTagEngine {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val junkPatterns = listOf(
        Regex("""^(?i)(spotidown\.app|ytmp3|y2mate|savemp3|snaptube)\s*[-–—_]\s*"""),
        Regex("""\.(?i)(mp3|m4a|flac|opus|ogg|wav|aac|mp4|mkv|webm)$"""),
        Regex("""(?i)\s*[\[(](official\s*(music\s*)?video|official\s*audio|lyric\s*video|lyrics?|visualizer|hd|4k|hq|full\s*song|audio\s*only|mpeg|320\s*kbps)[\])]"""),
        Regex("""(?i)\s*[-–—]\s*topic$"""),
    )

    fun cleanFilenameFallback(rawTitle: String, rawArtist: String): Pair<String, String> {
        var title = rawTitle.trim()
        var artist = rawArtist.trim()
        junkPatterns.forEach { rx -> title = title.replace(rx, " ") }
        title = title.replace('_', ' ').replace(Regex("""\s{2,}"""), " ").trim(' ', '-', '–', '—')

        if (artist.equals("<unknown>", ignoreCase = true) || artist.equals("Unknown Artist", ignoreCase = true)) {
            artist = ""
        }
        junkPatterns.forEach { rx -> artist = artist.replace(rx, " ") }
        artist = artist.replace(Regex("""\s{2,}"""), " ").trim()

        // Split "Artist - Title" when artist is missing
        if (artist.isBlank() && title.contains(" - ")) {
            val left = title.substringBefore(" - ").trim()
            val right = title.substringAfter(" - ").trim()
            if (left.isNotBlank() && right.isNotBlank()) {
                artist = left
                title = right
            }
        }
        return title.ifBlank { rawTitle.trim() } to artist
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

        val (cleanedTitle, cleanedArtist) = cleanFilenameFallback(baseTags.title, baseTags.artist)
        var resolvedTitle = cleanedTitle
        var resolvedArtist = cleanedArtist
        var resolvedAlbum = baseTags.album
        var resolvedGenre = baseTags.genre
        var resolvedYear = baseTags.year
        var resolvedTrackNum = baseTags.trackNumber
        var resolvedLyrics = baseTags.embeddedLyrics
        var tempCoverUri: Uri? = null
        var matchedOnline = false

        // 1. Query open iTunes Search API (no API key needed)
        val query = listOf(cleanedArtist, cleanedTitle).filter { it.isNotBlank() }.joinToString(" ")
        if (query.isNotBlank()) {
            runCatching {
                val encoded = URLEncoder.encode(query, "UTF-8")
                val url = "https://itunes.apple.com/search?term=$encoded&entity=song&limit=1"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "OneCraft/4.1 (Android)")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string().orEmpty()
                        val results = JSONObject(body).optJSONArray("results")
                        if (results != null && results.length() > 0) {
                            val item = results.getJSONObject(0)
                            item.optString("trackName").takeIf { it.isNotBlank() }?.let { resolvedTitle = it }
                            item.optString("artistName").takeIf { it.isNotBlank() }?.let { resolvedArtist = it }
                            item.optString("collectionName").takeIf { it.isNotBlank() }?.let { resolvedAlbum = it }
                            item.optString("primaryGenreName").takeIf { it.isNotBlank() }?.let { resolvedGenre = it }
                            item.optString("releaseDate").take(4).takeIf { it.length == 4 }?.let { resolvedYear = it }
                            val tNum = item.optInt("trackNumber", 0)
                            if (tNum > 0) resolvedTrackNum = tNum.toString()
                            matchedOnline = true

                            val art100 = item.optString("artworkUrl100")
                            if (art100.isNotBlank()) {
                                val art600 = art100.replace("100x100bb", "600x600bb")
                                val artReq = Request.Builder().url(art600).build()
                                httpClient.newCall(artReq).execute().use { artResp ->
                                    val bytes = artResp.body?.bytes()
                                    if (artResp.isSuccessful && bytes != null && bytes.size > 1024) {
                                        val dir = File(context.cacheDir, "autotag_art").apply { mkdirs() }
                                        val file = File(dir, "${track.id.hashCode()}_${System.currentTimeMillis()}.jpg")
                                        FileOutputStream(file).use { it.write(bytes) }
                                        tempCoverUri = Uri.fromFile(file)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Fetch synced/plain lyrics via LRCLIB if missing
        if (resolvedLyrics.isBlank()) {
            runCatching {
                val lyricsRepo = LyricsRepository(context)
                val probeTrack = track.copy(title = resolvedTitle, artist = resolvedArtist, album = resolvedAlbum)
                val fetched = lyricsRepo.fetchFromProvider(probeTrack, LyricsProvider.LRCLIB)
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
            onStatus("Done")
            return@withContext AutoTagOutcome(
                tags = updatedTags,
                artworkUri = tempCoverUri?.toString() ?: track.artworkUriString,
                writtenToFile = false,
                matchedOnline = matchedOnline,
                summary = if (matchedOnline) "Matched online metadata" else "Cleaned title & artist offline",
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
            val parsed = Uri.parse(track.uriString)
            if (parsed.scheme == "file" && !parsed.path.isNullOrBlank()) {
                MediaScannerConnection.scanFile(context, arrayOf(parsed.path), null, null)
            }
        }

        when (saveRes) {
            is TagSaveResult.Success -> {
                onStatus("Done")
                AutoTagOutcome(
                    tags = saveRes.updatedTags,
                    artworkUri = saveRes.updatedArtworkUri ?: track.artworkUriString,
                    writtenToFile = saveRes.writtenToFile,
                    matchedOnline = matchedOnline,
                    summary = when {
                        saveRes.writtenToFile && matchedOnline -> "Embedded tags, art & lyrics"
                        saveRes.writtenToFile -> "Embedded cleaned tags to file"
                        matchedOnline -> "Updated library with online match"
                        else -> "Cleaned title & artist in library"
                    },
                )
            }
            is TagSaveResult.NeedsWritePermission -> {
                onStatus("Done")
                AutoTagOutcome(
                    tags = updatedTags,
                    artworkUri = tempCoverUri?.toString() ?: track.artworkUriString,
                    writtenToFile = false,
                    matchedOnline = matchedOnline,
                    summary = "Permission needed to write into audio file",
                    needsWritePermission = saveRes.intentSender,
                )
            }
            is TagSaveResult.Error -> {
                onStatus("Done")
                AutoTagOutcome(
                    tags = updatedTags,
                    artworkUri = tempCoverUri?.toString() ?: track.artworkUriString,
                    writtenToFile = false,
                    matchedOnline = matchedOnline,
                    summary = saveRes.message,
                )
            }
        }
    }
}
