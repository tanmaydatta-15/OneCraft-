package com.tanmaydatta.onecraft.metadata

import android.app.RecoverableSecurityException
import android.content.ContentValues
import android.content.Context
import android.content.IntentSender
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.tanmaydatta.onecraft.converter.FfmpegKitEngine
import com.tanmaydatta.onecraft.data.model.LyricLine
import com.tanmaydatta.onecraft.data.model.MediaTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.id3.ID3v23Tag
import org.jaudiotagger.tag.images.ArtworkFactory
import org.jaudiotagger.tag.reference.PictureTypes
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class EditableAudioTags(
    val title: String = "",
    val album: String = "",
    val artist: String = "",
    val albumArtist: String = "",
    val composer: String = "",
    val genre: String = "",
    val lyricist: String = "",
    val trackNumber: String = "",
    val discNumber: String = "",
    val year: String = "",
    val comment: String = "",
    val embeddedLyrics: String = ""
)

data class SongDetailedMetadata(
    val fileName: String,
    val storageLocation: String,
    val tags: EditableAudioTags,
    val durationMs: Long,
    val bitrateKbps: Int?,
    val sampleRateHz: Int?,
    val bitsPerSample: Int?,
    val formatLabel: String,
    val encodingLabel: String,
    val channelsLabel: String,
    val sizeBytes: Long,
    val dateAddedMs: Long,
    val dateModifiedMs: Long,
    val dateLastPlayedMs: Long,
    val playCount: Int
)

sealed class TagSaveResult {
    data class Success(
        val updatedTags: EditableAudioTags,
        val updatedArtworkUri: String?,
        val writtenToFile: Boolean,
        val renamedFilePath: String? = null
    ) : TagSaveResult()

    data class NeedsWritePermission(val intentSender: IntentSender) : TagSaveResult()
    data class Error(val message: String) : TagSaveResult()
}

object AudioMetadataEngine {

    private val LRC_TIMESTAMP_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]""")
    private val LRC_META_TAG_REGEX = Regex("""^\[[a-zA-Z]{2,8}:.*]$""")
    private val INVALID_FILENAME_CHARS = Regex("""[/\\:*?"<>|]""")
    private val JAUDIOTAGGER_EXTENSIONS = setOf("mp3", "m4a", "mp4", "flac", "ogg", "wav")

    /**
     * Parses synced LRC (including multi-timestamp lines `[00:12.34][01:02.50]text` and metadata tag stripping)
     * or plain multiline text into sorted [LyricLine] entries.
     */
    fun parseLyricsText(raw: String, durationMs: Long): List<LyricLine> {
        val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return emptyList()

        val lrcLines = mutableListOf<LyricLine>()
        var offsetMs = 0L
        val plainLines = mutableListOf<String>()

        for (line in lines) {
            if (line.startsWith("[offset:", ignoreCase = true) && line.endsWith("]")) {
                offsetMs = line.substringAfter(':').substringBefore(']').trim().toLongOrNull() ?: 0L
                continue
            }
            if (LRC_META_TAG_REGEX.matches(line)) {
                continue
            }
            val matches = LRC_TIMESTAMP_REGEX.findAll(line).toList()
            if (matches.isNotEmpty()) {
                val text = line.replace(LRC_TIMESTAMP_REGEX, "").trim()
                if (text.isEmpty()) continue
                for (match in matches) {
                    val min = match.groupValues[1].toLongOrNull() ?: 0L
                    val sec = match.groupValues[2].toLongOrNull() ?: 0L
                    val fracRaw = match.groupValues[3]
                    val ms = when (fracRaw.length) {
                        1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                        2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                        3 -> fracRaw.toLongOrNull() ?: 0L
                        else -> 0L
                    }
                    val totalMs = ((min * 60L + sec) * 1000L + ms + offsetMs).coerceAtLeast(0L)
                    lrcLines += LyricLine(totalMs, text)
                }
            } else {
                plainLines += line
            }
        }
        if (lrcLines.isNotEmpty()) {
            return lrcLines.sortedBy { it.timeMs }
        }
        if (plainLines.isEmpty()) return emptyList()

        val totalDur = durationMs.coerceAtLeast(plainLines.size * 3000L)
        val step = (totalDur / plainLines.size.coerceAtLeast(1)).coerceAtLeast(1500L)
        return plainLines.mapIndexed { idx, text ->
            LyricLine(idx * step, text)
        }
    }

    /**
     * Binary-style active lyric lookup for 150ms exoPlayer position polling.
     * Returns -1 if playback hasn't reached the first line or list is empty.
     */
    fun findActiveLyricIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var result = -1
        for (i in lines.indices) {
            if (lines[i].timeMs <= positionMs) result = i else break
        }
        return result
    }

    /** Strips filesystem-forbidden characters (`/ \ : * ? " < > |`) and collapses whitespace. */
    fun sanitizeFileNameSegment(raw: String): String {
        return raw.replace(INVALID_FILENAME_CHARS, " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trimEnd('.')
            .trim()
    }

    /** Builds `<Artist> - <Title>.<ext>` (or `<Title>.<ext>` if artist is blank). */
    fun buildTargetFileName(artist: String, title: String, extension: String): String {
        val cleanExt = extension.trimStart('.').lowercase().ifBlank { "mp3" }
        val cleanTitle = sanitizeFileNameSegment(title).ifBlank { "Track" }
        val cleanArtist = sanitizeFileNameSegment(artist)
        val base = if (cleanArtist.isNotBlank()) "$cleanArtist - $cleanTitle" else cleanTitle
        return "$base.$cleanExt"
    }

    /** Returns a non-colliding File in [directory], appending ` (1)`, ` (2)`, etc. when needed. */
    fun resolveNonCollidingFile(directory: File, desiredBaseName: String, extension: String, currentFile: File? = null): File {
        val cleanExt = extension.trimStart('.').lowercase().ifBlank { "mp3" }
        val cleanBase = sanitizeFileNameSegment(desiredBaseName).ifBlank { "Track" }
        var candidate = File(directory, "$cleanBase.$cleanExt")
        if (currentFile != null && candidate.absolutePath.equals(currentFile.absolutePath, ignoreCase = true)) {
            return candidate
        }
        var suffix = 1
        while (candidate.exists()) {
            candidate = File(directory, "$cleanBase ($suffix).$cleanExt")
            if (currentFile != null && candidate.absolutePath.equals(currentFile.absolutePath, ignoreCase = true)) {
                return candidate
            }
            suffix++
        }
        return candidate
    }

    /**
     * Renames a local audio file to `<Artist> - <Title>.<ext>`, along with its matching `.lrc` sidecar
     * if present, and notifies Android MediaScanner.
     */
    fun renameTrackFile(context: Context, currentFile: File, artist: String, title: String): File? {
        if (!currentFile.exists() || !currentFile.canWrite()) return null
        val parent = currentFile.parentFile ?: return null
        val ext = currentFile.extension.ifBlank { "mp3" }
        val cleanTitle = sanitizeFileNameSegment(title).ifBlank { return null }
        val cleanArtist = sanitizeFileNameSegment(artist)
        val desiredBase = if (cleanArtist.isNotBlank()) "$cleanArtist - $cleanTitle" else cleanTitle
        val targetFile = resolveNonCollidingFile(parent, desiredBase, ext, currentFile)
        if (targetFile.absolutePath == currentFile.absolutePath) return currentFile

        val oldLrc = File(parent, "${currentFile.nameWithoutExtension}.lrc")
        val renamed = currentFile.renameTo(targetFile)
        if (!renamed) return null

        val scanned = mutableListOf(targetFile.absolutePath, currentFile.absolutePath)
        if (oldLrc.exists()) {
            val newLrc = File(parent, "${targetFile.nameWithoutExtension}.lrc")
            if (oldLrc.renameTo(newLrc)) {
                scanned += newLrc.absolutePath
                scanned += oldLrc.absolutePath
            }
        }
        runCatching {
            MediaScannerConnection.scanFile(context, scanned.toTypedArray(), null, null)
        }
        return targetFile
    }

    /** Resizes & compresses cover art to JPEG <= 1000x1000 at quality 90 for safe ID3/MP4 embedding. */
    fun compressCoverArtJpeg(rawBytes: ByteArray): ByteArray? {
        if (rawBytes.isEmpty()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val maxDim = 1000
            var sample = 1
            while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
                sample *= 2
            }
            val decoded = BitmapFactory.decodeByteArray(
                rawBytes, 0, rawBytes.size,
                BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: return null

            val scaled = if (decoded.width > maxDim || decoded.height > maxDim) {
                val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height)
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).toInt().coerceAtLeast(1),
                    (decoded.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else decoded

            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 90, out)
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
            out.toByteArray().takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    /**
     * Writes real ID3v2.3 (`.mp3`) or MP4 atoms (`.m4a`/`.mp4`) + front cover artwork (`PictureTypes.DEFAULT_ID = 3`)
     * + `USLT`/`©lyr` lyrics directly using **Jaudiotagger**.
     */
    fun writeTagsWithJaudiotagger(
        audioFile: File,
        tags: EditableAudioTags,
        coverJpegBytes: ByteArray?,
        removeArtwork: Boolean
    ): Result<Unit> = runCatching {
        val ext = audioFile.extension.lowercase()
        val parsed = AudioFileIO.read(audioFile)
        val tag = if (ext == "mp3") {
            val existing = parsed.tag
            if (existing is ID3v23Tag) existing else ID3v23Tag().also { parsed.tag = it }
        } else {
            parsed.tagOrCreateAndSetDefault
        }

        fun setOrDelete(key: FieldKey, value: String) {
            val clean = value.trim()
            runCatching {
                if (clean.isNotEmpty()) tag.setField(key, clean) else tag.deleteField(key)
            }
        }

        setOrDelete(FieldKey.TITLE, tags.title)
        setOrDelete(FieldKey.ARTIST, tags.artist)
        setOrDelete(FieldKey.ALBUM, tags.album)
        setOrDelete(FieldKey.ALBUM_ARTIST, tags.albumArtist)
        setOrDelete(FieldKey.COMPOSER, tags.composer)
        setOrDelete(FieldKey.GENRE, tags.genre)
        setOrDelete(FieldKey.LYRICIST, tags.lyricist)
        setOrDelete(FieldKey.TRACK, tags.trackNumber)
        setOrDelete(FieldKey.DISC_NO, tags.discNumber)
        setOrDelete(FieldKey.YEAR, tags.year)
        setOrDelete(FieldKey.COMMENT, tags.comment)
        setOrDelete(FieldKey.LYRICS, tags.embeddedLyrics)

        if (removeArtwork) {
            runCatching { tag.deleteArtworkField() }
        } else if (coverJpegBytes != null && coverJpegBytes.isNotEmpty()) {
            val artwork = ArtworkFactory.getNew().apply {
                binaryData = coverJpegBytes
                mimeType = "image/jpeg"
                pictureType = PictureTypes.DEFAULT_ID
                description = "Front Cover"
            }
            runCatching { tag.deleteArtworkField() }
            tag.setField(artwork)
        }

        parsed.commit()
    }

    internal fun buildTagWriteArgs(
        inputPath: String,
        outputPath: String,
        tags: EditableAudioTags,
        coverImagePath: String?,
        removeArtwork: Boolean,
        targetExtension: String
    ): List<String> {
        val ext = targetExtension.lowercase()
        val supportsAttachedPic = ext in setOf("mp3", "m4a", "mp4", "flac", "mkv")
        val args = mutableListOf("-y", "-i", inputPath)
        val attachCover = !removeArtwork && !coverImagePath.isNullOrBlank() && supportsAttachedPic
        if (attachCover) {
            args += listOf("-i", coverImagePath!!)
            args += listOf("-map", "0:a:0", "-map", "1:v:0", "-c:a", "copy", "-c:v", "mjpeg", "-disposition:v:0", "attached_pic")
        } else if (removeArtwork) {
            args += listOf("-map", "0:a:0", "-vn", "-c:a", "copy")
        } else {
            args += listOf("-map", "0", "-c", "copy")
        }
        if (ext == "mp3") args += listOf("-id3v2_version", "3")
        fun addMeta(key: String, value: String) {
            args += listOf("-metadata", "$key=${value.trim()}")
        }
        addMeta("title", tags.title)
        addMeta("album", tags.album)
        addMeta("artist", tags.artist)
        addMeta("album_artist", tags.albumArtist)
        addMeta("composer", tags.composer)
        addMeta("genre", tags.genre)
        addMeta("lyricist", tags.lyricist)
        addMeta("track", tags.trackNumber)
        addMeta("disc", tags.discNumber)
        addMeta("date", tags.year)
        addMeta("comment", tags.comment)
        addMeta("lyrics", tags.embeddedLyrics)
        args += outputPath
        return args
    }

    suspend fun inspectTrack(context: Context, track: MediaTrack): SongDetailedMetadata = withContext(Dispatchers.IO) {
        val uri = runCatching { Uri.parse(track.uriString) }.getOrNull()
        var fileName = "${track.title}.${guessExtension(track)}"
        var storageLocation = track.folderPath.ifBlank { "Internal Storage" }
        var sizeBytes = track.sizeBytes
        var dateModifiedMs = track.dateModified
        var localProbeFile: File? = null
        var tempCopyForProbe: File? = null

        if (uri != null) {
            when (uri.scheme) {
                "file" -> {
                    val f = File(uri.path.orEmpty())
                    if (f.exists()) {
                        fileName = f.name
                        storageLocation = f.parent ?: storageLocation
                        sizeBytes = f.length()
                        if (dateModifiedMs <= 0L) dateModifiedMs = f.lastModified()
                        localProbeFile = f
                    }
                }
                "content" -> {
                    runCatching {
                        val cols = arrayOf(
                            OpenableColumns.DISPLAY_NAME,
                            OpenableColumns.SIZE,
                            MediaStore.MediaColumns.DATE_MODIFIED,
                            MediaStore.MediaColumns.RELATIVE_PATH
                        )
                        context.contentResolver.query(uri, cols, null, null, null)?.use { c ->
                            if (c.moveToFirst()) {
                                val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                if (nameIdx >= 0) c.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { fileName = it }
                                val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                                if (sizeIdx >= 0 && c.getLong(sizeIdx) > 0L) sizeBytes = c.getLong(sizeIdx)
                                val modIdx = c.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                                if (modIdx >= 0 && c.getLong(modIdx) > 0L && dateModifiedMs <= 0L) {
                                    dateModifiedMs = c.getLong(modIdx) * 1000L
                                }
                                val relIdx = c.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                                if (relIdx >= 0) {
                                    c.getString(relIdx)?.takeIf { it.isNotBlank() }?.let {
                                        storageLocation = "/storage/emulated/0/${it.trimEnd('/')}"
                                    }
                                }
                            }
                        }
                    }
                    if (sizeBytes in 1L..(80L * 1024L * 1024L)) {
                        runCatching {
                            val ext = fileName.substringAfterLast('.', guessExtension(track))
                            val tmpDir = File(context.cacheDir, "tag_probe").apply { mkdirs() }
                            val tmp = File(tmpDir, "probe_${track.id.hashCode()}.$ext")
                            context.contentResolver.openInputStream(uri)?.use { input ->
                                FileOutputStream(tmp).use { out -> input.copyTo(out) }
                            }
                            if (tmp.exists() && tmp.length() > 0L) {
                                localProbeFile = tmp
                                tempCopyForProbe = tmp
                            }
                        }
                    }
                }
            }
        }

        var durationMs = track.durationMs
        var bitrateKbps: Int? = null
        var sampleRateHz: Int? = null
        var bitsPerSample: Int? = null
        var formatLabel = fileName.substringAfterLast('.', guessExtension(track)).uppercase()
        var encodingLabel = track.mimeType.substringAfter('/').uppercase()
        var channelsLabel = "Stereo (2 ch)"
        val tagMap = mutableMapOf<String, String>()

        localProbeFile?.let { file ->
            if (file.extension.lowercase() in JAUDIOTAGGER_EXTENSIONS) {
                runCatching {
                    val af = AudioFileIO.read(file)
                    val t = af.tag
                    if (t != null) {
                        fun put(k: String, fk: FieldKey) {
                            val v = runCatching { t.getFirst(fk) }.getOrNull()?.trim().orEmpty()
                            if (v.isNotEmpty()) tagMap[k] = v
                        }
                        put("title", FieldKey.TITLE)
                        put("album", FieldKey.ALBUM)
                        put("artist", FieldKey.ARTIST)
                        put("album_artist", FieldKey.ALBUM_ARTIST)
                        put("composer", FieldKey.COMPOSER)
                        put("genre", FieldKey.GENRE)
                        put("lyricist", FieldKey.LYRICIST)
                        put("track", FieldKey.TRACK)
                        put("disc", FieldKey.DISC_NO)
                        put("date", FieldKey.YEAR)
                        put("comment", FieldKey.COMMENT)
                        put("lyrics", FieldKey.LYRICS)
                    }
                }
            }
            runCatching {
                val probed = FfmpegKitEngine.probeMedia(file)
                if (probed.durationMs > 0L) durationMs = probed.durationMs
                if (probed.bitrateBps > 0L) bitrateKbps = (probed.bitrateBps / 1000L).toInt()
                probed.containerFormat?.takeIf { it.isNotBlank() }?.let { formatLabel = it.uppercase() }
                probed.audioCodecBadge?.takeIf { it.isNotBlank() }?.let { encodingLabel = it }
                if (probed.sampleRateHz > 0) sampleRateHz = probed.sampleRateHz
                if (probed.channelCount > 0) {
                    channelsLabel = when (probed.channelCount) {
                        1 -> "Mono (1 ch)"
                        2 -> "Stereo (2 ch)"
                        6 -> "5.1 Surround (6 ch)"
                        else -> "${probed.channelCount} channels"
                    }
                }
            }
        }
        tempCopyForProbe?.delete()

        if (uri != null && (bitrateKbps == null || sampleRateHz == null || tagMap.isEmpty())) {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, uri)
                if (durationMs <= 0L) mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { durationMs = it }
                if (bitrateKbps == null) mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull()?.let { if (it > 0L) bitrateKbps = (it / 1000L).toInt() }
                if (sampleRateHz == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull()?.let { sampleRateHz = it }
                if (bitsPerSample == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITS_PER_SAMPLE)?.toIntOrNull()?.let { bitsPerSample = it }
                fun fallbackTag(key: String, mmrKey: Int) {
                    if (!tagMap.containsKey(key)) mmr.extractMetadata(mmrKey)?.trim()?.takeIf { it.isNotEmpty() }?.let { tagMap[key] = it }
                }
                fallbackTag("title", MediaMetadataRetriever.METADATA_KEY_TITLE)
                fallbackTag("album", MediaMetadataRetriever.METADATA_KEY_ALBUM)
                fallbackTag("artist", MediaMetadataRetriever.METADATA_KEY_ARTIST)
                fallbackTag("album_artist", MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
                fallbackTag("composer", MediaMetadataRetriever.METADATA_KEY_COMPOSER)
                fallbackTag("genre", MediaMetadataRetriever.METADATA_KEY_GENRE)
                fallbackTag("lyricist", MediaMetadataRetriever.METADATA_KEY_WRITER)
                fallbackTag("track", MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                fallbackTag("disc", MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER)
                fallbackTag("date", MediaMetadataRetriever.METADATA_KEY_YEAR)
            } catch (_: Throwable) {
            } finally {
                runCatching { mmr.release() }
            }
        }

        if (bitrateKbps == null && sizeBytes > 0L && durationMs > 1000L) {
            bitrateKbps = ((sizeBytes * 8L) / durationMs).toInt().coerceAtLeast(32)
        }

        val mergedTags = EditableAudioTags(
            title = track.title.ifBlank { tagMap["title"].orEmpty() },
            album = track.album.ifBlank { tagMap["album"].orEmpty() },
            artist = track.artist.ifBlank { tagMap["artist"].orEmpty() },
            albumArtist = track.albumArtist.ifBlank { tagMap["album_artist"].orEmpty() },
            composer = track.composer.ifBlank { tagMap["composer"].orEmpty() },
            genre = track.genre.ifBlank { tagMap["genre"].orEmpty() },
            lyricist = track.lyricist.ifBlank { tagMap["lyricist"].orEmpty() },
            trackNumber = track.trackNumber.ifBlank { tagMap["track"].orEmpty() },
            discNumber = track.discNumber.ifBlank { tagMap["disc"].orEmpty() },
            year = track.year.ifBlank { tagMap["date"].orEmpty().take(4) },
            comment = track.comment.ifBlank { tagMap["comment"].orEmpty() },
            embeddedLyrics = track.embeddedLyrics.ifBlank {
                tagMap["lyrics"] ?: track.lyrics.joinToString("\n") { it.text }
            }
        )

        SongDetailedMetadata(
            fileName = fileName,
            storageLocation = storageLocation,
            tags = mergedTags,
            durationMs = durationMs,
            bitrateKbps = bitrateKbps,
            sampleRateHz = sampleRateHz,
            bitsPerSample = bitsPerSample,
            formatLabel = formatLabel,
            encodingLabel = encodingLabel,
            channelsLabel = channelsLabel,
            sizeBytes = sizeBytes,
            dateAddedMs = track.dateAdded,
            dateModifiedMs = if (dateModifiedMs > 0L) dateModifiedMs else track.dateAdded,
            dateLastPlayedMs = track.lastPlayedAt,
            playCount = track.playCount
        )
    }

    suspend fun saveTags(
        context: Context,
        track: MediaTrack,
        tags: EditableAudioTags,
        newArtworkUri: Uri?,
        removeArtwork: Boolean
    ): TagSaveResult = withContext(Dispatchers.IO) {
        val trackUri = runCatching { Uri.parse(track.uriString) }.getOrNull()
        val ext = guessExtension(track)
        val workDir = File(context.cacheDir, "autotag").apply { mkdirs() }
        val srcFile = File(workDir, "src_${System.currentTimeMillis()}.$ext")
        val outFile = File(workDir, "out_${System.currentTimeMillis()}.$ext")
        var coverTempFile: File? = null
        var coverJpegBytes: ByteArray? = null

        val artworkDir = File(context.filesDir, "track_artwork").apply { mkdirs() }
        val safeTrackKey = track.id.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val persistedArtFile = File(artworkDir, "$safeTrackKey.jpg")
        var resolvedArtworkUri: String? = track.artworkUriString

        try {
            if (removeArtwork) {
                if (persistedArtFile.exists()) persistedArtFile.delete()
                resolvedArtworkUri = null
            } else if (newArtworkUri != null) {
                val rawBytes = context.contentResolver.openInputStream(newArtworkUri)?.use { it.readBytes() }
                coverJpegBytes = rawBytes?.let { compressCoverArtJpeg(it) } ?: rawBytes
                if (coverJpegBytes != null && coverJpegBytes.isNotEmpty()) {
                    coverTempFile = File(workDir, "cover_${System.currentTimeMillis()}.jpg")
                    coverTempFile.writeBytes(coverJpegBytes)
                    persistedArtFile.writeBytes(coverJpegBytes)
                    resolvedArtworkUri = Uri.fromFile(persistedArtFile).toString()
                }
            }

            val copied = when (trackUri?.scheme) {
                "file" -> {
                    val f = File(trackUri.path.orEmpty())
                    if (f.exists() && f.canRead()) { f.copyTo(srcFile, overwrite = true); true } else false
                }
                "content" -> runCatching {
                    context.contentResolver.openInputStream(trackUri)?.use { input ->
                        FileOutputStream(srcFile).use { out -> input.copyTo(out) }
                    }
                    srcFile.exists() && srcFile.length() > 0L
                }.getOrDefault(false)
                else -> false
            }

            if (!copied) {
                return@withContext TagSaveResult.Error("Audio file could not be read for tagging.")
            }

            val fileToWrite: File
            if (ext in JAUDIOTAGGER_EXTENSIONS) {
                val tagRes = writeTagsWithJaudiotagger(srcFile, tags, coverJpegBytes, removeArtwork)
                if (tagRes.isFailure) {
                    return@withContext TagSaveResult.Error(
                        tagRes.exceptionOrNull()?.message ?: "Jaudiotagger failed to write .$ext metadata."
                    )
                }
                fileToWrite = srcFile
            } else {
                val args = buildTagWriteArgs(
                    inputPath = srcFile.absolutePath,
                    outputPath = outFile.absolutePath,
                    tags = tags,
                    coverImagePath = coverTempFile?.absolutePath,
                    removeArtwork = removeArtwork,
                    targetExtension = ext
                )
                FfmpegKitEngine.attachContext(context)
                val execResult = FfmpegKitEngine.executeRawArgs("tag_${track.id.hashCode()}", args, outFile)
                if (execResult.isFailure || !outFile.exists() || outFile.length() == 0L) {
                    return@withContext TagSaveResult.Error(
                        execResult.exceptionOrNull()?.message ?: "Could not write tags to .$ext file."
                    )
                }
                fileToWrite = outFile
            }

            var renamedPath: String? = null
            when (trackUri?.scheme) {
                "file" -> {
                    val target = File(trackUri.path.orEmpty())
                    fileToWrite.copyTo(target, overwrite = true)
                    // Write sidecar .lrc if lyrics are present
                    if (tags.embeddedLyrics.isNotBlank() && target.parentFile?.canWrite() == true) {
                        runCatching {
                            File(target.parentFile, "${target.nameWithoutExtension}.lrc").writeText(tags.embeddedLyrics)
                        }
                    }
                    val renamed = renameTrackFile(context, target, tags.artist, tags.title)
                    renamedPath = renamed?.absolutePath ?: target.absolutePath
                }
                "content" -> {
                    try {
                        context.contentResolver.openOutputStream(trackUri, "wt")?.use { out ->
                            fileToWrite.inputStream().use { input -> input.copyTo(out) }
                        } ?: return@withContext TagSaveResult.Error("Storage denied write stream for this track.")

                        val cleanTitle = sanitizeFileNameSegment(tags.title)
                        val cleanArtist = sanitizeFileNameSegment(tags.artist)
                        val desiredDisplayName = if (cleanTitle.isNotBlank()) {
                            val base = if (cleanArtist.isNotBlank()) "$cleanArtist - $cleanTitle" else cleanTitle
                            "$base.$ext"
                        } else null

                        runCatching {
                            val cv = ContentValues().apply {
                                put(MediaStore.Audio.Media.TITLE, tags.title.trim())
                                if (tags.artist.isNotBlank()) put(MediaStore.Audio.Media.ARTIST, tags.artist.trim())
                                if (tags.album.isNotBlank()) put(MediaStore.Audio.Media.ALBUM, tags.album.trim())
                                if (desiredDisplayName != null) {
                                    put(MediaStore.MediaColumns.DISPLAY_NAME, desiredDisplayName)
                                }
                                put(MediaStore.MediaColumns.DATE_MODIFIED, System.currentTimeMillis() / 1000L)
                            }
                            context.contentResolver.update(trackUri, cv, null, null)
                        }

                        // Query resolved file path for MediaScanner & sidecar .lrc
                        runCatching {
                            context.contentResolver.query(
                                trackUri,
                                arrayOf(MediaStore.MediaColumns.DATA),
                                null,
                                null,
                                null
                            )?.use { cursor ->
                                if (cursor.moveToFirst()) {
                                    val dataPath = cursor.getString(0)
                                    if (!dataPath.isNullOrBlank()) {
                                        renamedPath = dataPath
                                        val f = File(dataPath)
                                        if (tags.embeddedLyrics.isNotBlank() && f.parentFile?.canWrite() == true) {
                                            runCatching {
                                                File(f.parentFile, "${f.nameWithoutExtension}.lrc").writeText(tags.embeddedLyrics)
                                            }
                                        }
                                        MediaScannerConnection.scanFile(context, arrayOf(dataPath), null, null)
                                    }
                                }
                            }
                        }
                    } catch (sec: SecurityException) {
                        val intentSender = when {
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> runCatching {
                                MediaStore.createWriteRequest(context.contentResolver, listOf(trackUri)).intentSender
                            }.getOrNull()
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && sec is RecoverableSecurityException ->
                                sec.userAction.actionIntent.intentSender
                            else -> null
                        }
                        if (intentSender != null) {
                            return@withContext TagSaveResult.NeedsWritePermission(intentSender)
                        }
                        return@withContext TagSaveResult.Error("Write permission required to modify this audio file.")
                    }
                }
                else -> return@withContext TagSaveResult.Error("Unsupported URI scheme for tagging.")
            }

            TagSaveResult.Success(
                updatedTags = tags,
                updatedArtworkUri = resolvedArtworkUri,
                writtenToFile = true,
                renamedFilePath = renamedPath
            )
        } catch (t: Throwable) {
            TagSaveResult.Error(t.message ?: "Failed to save audio tags")
        } finally {
            runCatching { srcFile.delete() }
            runCatching { outFile.delete() }
            runCatching { coverTempFile?.delete() }
        }
    }

    private fun guessExtension(track: MediaTrack): String {
        val cleanUri = track.uriString.substringBefore('?').lowercase()
        val fromUri = cleanUri.substringAfterLast('.', "")
        if (fromUri in setOf("mp3", "m4a", "flac", "opus", "ogg", "wav", "aac", "mkv", "mp4", "webm")) {
            return fromUri
        }
        val mime = track.mimeType.lowercase()
        return when {
            mime.contains("mpeg") -> "mp3"
            mime.contains("flac") -> "flac"
            mime.contains("opus") -> "opus"
            mime.contains("ogg") -> "ogg"
            mime.contains("wav") -> "wav"
            mime.contains("matroska") -> "mkv"
            mime.contains("mp4") && track.mediaType.name == "AUDIO" -> "m4a"
            mime.contains("mp4") -> "mp4"
            else -> "mp3"
        }
    }
}
