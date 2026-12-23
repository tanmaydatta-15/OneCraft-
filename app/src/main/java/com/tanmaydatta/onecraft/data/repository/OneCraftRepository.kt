package com.tanmaydatta.onecraft.data.repository

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.data.local.ConversionJobEntity
import com.tanmaydatta.onecraft.data.local.OneCraftDao
import com.tanmaydatta.onecraft.data.local.PlaylistEntity
import com.tanmaydatta.onecraft.data.local.PlaylistTrackCrossRef
import com.tanmaydatta.onecraft.data.local.TrackRecordEntity
import com.tanmaydatta.onecraft.data.model.ConversionJobUi
import com.tanmaydatta.onecraft.data.model.ConversionType
import com.tanmaydatta.onecraft.data.model.JobStatus
import com.tanmaydatta.onecraft.data.model.MediaSource
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.data.model.MediaType
import com.tanmaydatta.onecraft.data.model.PlaylistUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class OneCraftRepository(
    private val context: Context,
    private val dao: OneCraftDao
) {
    val allTracks: Flow<List<MediaTrack>> = dao.observeAllTracks().map { entities ->
        entities.map { it.toDomain() }
    }.flowOn(Dispatchers.Default)

    val playlists: Flow<List<PlaylistUi>> = combine(
        dao.observePlaylists(),
        dao.observePlaylistTrackRefs(),
        allTracks
    ) { playlistEntities, refs, tracks ->
        val trackMap = tracks.associateBy { it.id }
        val groupedRefs = refs.groupBy { it.playlistId }
        playlistEntities.map { entity ->
            val playlistTracks = groupedRefs[entity.id].orEmpty().mapNotNull { trackMap[it.trackId] }
            PlaylistUi(
                id = entity.id,
                name = entity.name,
                tracks = playlistTracks,
                coverResId = sanitizeDrawableId(
                    entity.coverResId,
                    fallback = playlistTracks.firstOrNull()?.artworkResId ?: R.drawable.bg_cover_aurora
                ),
                createdAt = entity.createdAt
            )
        }
    }.flowOn(Dispatchers.Default)

    val conversionJobs: Flow<List<ConversionJobUi>> = dao.observeConversionJobs().map { entities ->
        entities.map { entity ->
            ConversionJobUi(
                id = entity.id,
                title = entity.title,
                type = runCatching { ConversionType.valueOf(entity.type) }.getOrDefault(ConversionType.PHOTO_COMPRESS),
                detailLabel = entity.detailLabel,
                progress = entity.progress,
                status = runCatching { JobStatus.valueOf(entity.status) }.getOrDefault(JobStatus.COMPLETED),
                inputUriString = entity.inputUriString,
                outputUriString = entity.outputUriString,
                sizeBeforeBytes = entity.sizeBeforeBytes,
                sizeAfterBytes = entity.sizeAfterBytes,
                errorMessage = entity.errorMessage,
                createdAt = entity.createdAt
            )
        }
    }.flowOn(Dispatchers.Default)

    suspend fun initializeSeedData() = withContext(Dispatchers.IO) {
        runCatching {
            val legacyDir = java.io.File(context.filesDir, "onecraft_media")
            if (legacyDir.exists()) legacyDir.deleteRecursively()
        }
        dao.deleteSeededPlaylistRefs()
        dao.deleteSeededTracks()
        dao.deleteSeededPlaylists()
    }

    suspend fun scanDeviceMediaStore(
        excludedFolders: Set<String> = emptySet(),
        whitelistMode: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val discovered = mutableListOf<TrackRecordEntity>()
        val normalizedFolders = excludedFolders.map { it.trim().trimEnd('/').lowercase() }.toSet()

        fun isFolderExcluded(folder: String): Boolean {
            if (normalizedFolders.isEmpty()) return false
            val norm = folder.trim().trimEnd('/').lowercase()
            val leaf = norm.substringAfterLast('/')
            val matches = norm in normalizedFolders || leaf in normalizedFolders
            return if (whitelistMode) !matches else matches
        }

        fun isBlockedScriptOrJunk(displayName: String, mimeType: String?): Boolean {
            val ext = displayName.substringAfterLast('.', "").lowercase()
            if (ext in BLOCKED_NON_MEDIA_EXTENSIONS) return true
            val mime = mimeType?.lowercase().orEmpty()
            if (mime.startsWith("text/") ||
                mime.contains("javascript") ||
                mime.contains("ecmascript") ||
                mime.contains("json") ||
                mime.contains("html") ||
                mime.contains("xml") ||
                mime.contains("android.package-archive")
            ) return true
            return false
        }

        // Scan Audio
        runCatching {
            val audioProjection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.DISPLAY_NAME,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.DATE_ADDED,
                MediaStore.Audio.Media.DATE_MODIFIED,
                MediaStore.Audio.Media.MIME_TYPE,
                MediaStore.Audio.Media.SIZE,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.RELATIVE_PATH
            )
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                audioProjection,
                null,
                null,
                "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val modCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val pathCol = cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)

                var count = 0
                while (cursor.moveToNext() && count < 200) {
                    val mediaId = cursor.getLong(idCol)
                    val displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                    val duration = cursor.getLong(durCol)
                    val sizeBytes = cursor.getLong(sizeCol)
                    val mime = cursor.getString(mimeCol) ?: "audio/mpeg"
                    if (isBlockedScriptOrJunk(displayName, mime)) continue
                    if (duration < MIN_MEDIA_DURATION_MS) continue
                    if (sizeBytes in 1 until MIN_MEDIA_SIZE_BYTES) continue
                    val relPath = if (pathCol >= 0) cursor.getString(pathCol).orEmpty().trimEnd('/') else ""
                    val resolvedFolder = relPath.ifBlank { "Music" }
                    if (isFolderExcluded(resolvedFolder)) continue

                    val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaId)
                    val albumId = cursor.getLong(albumIdCol)
                    val artUri = ContentUris.withAppendedId(
                        android.net.Uri.parse("content://media/external/audio/albumart"),
                        albumId
                    ).toString()
                    val source = when {
                        relPath.contains("OneCraft", ignoreCase = true) -> {
                            if (relPath.contains("Download", ignoreCase = true)) "DOWNLOADED" else "EXPORTED"
                        }
                        relPath.contains("Download", ignoreCase = true) -> "DOWNLOADED"
                        else -> "LOCAL"
                    }
                    val dateAddedMs = cursor.getLong(dateCol) * 1000L
                    val dateModMs = if (modCol >= 0) cursor.getLong(modCol) * 1000L else dateAddedMs
                    val rawAudioTitle = cursor.getString(titleCol).orEmpty()
                    val rawAudioArtist = cursor.getString(artistCol).orEmpty()
                    val rawAudioAlbum = cursor.getString(albumCol).orEmpty()
                    val embeddedAudio = if (
                        rawAudioArtist.isBlank() ||
                        rawAudioArtist.equals("<unknown>", ignoreCase = true) ||
                        com.tanmaydatta.onecraft.metadata.TextEncodingSanitizer.looksLikeRawFilenameOrId(rawAudioTitle)
                    ) {
                        readEmbeddedTagsSafe(contentUri)
                    } else null
                    val finalAudioTitle = com.tanmaydatta.onecraft.metadata.TextEncodingSanitizer.cleanMediaTitle(
                        raw = embeddedAudio?.first?.takeIf { it.isNotBlank() } ?: rawAudioTitle,
                        fallback = displayName.substringBeforeLast('.').ifBlank { "Audio Track $mediaId" }
                    )
                    val finalAudioArtist = com.tanmaydatta.onecraft.metadata.TextEncodingSanitizer.fixMojibake(
                        embeddedAudio?.second?.takeIf { it.isNotBlank() }
                            ?: rawAudioArtist.takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
                            ?: ""
                    ).ifBlank { "Unknown Artist" }
                    val finalAudioAlbum = com.tanmaydatta.onecraft.metadata.TextEncodingSanitizer.fixMojibake(
                        embeddedAudio?.third?.takeIf { it.isNotBlank() }
                            ?: rawAudioAlbum.takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
                            ?: ""
                    ).ifBlank { "Device Audio" }

                    discovered += TrackRecordEntity(
                        trackId = "local_audio_$mediaId",
                        title = finalAudioTitle,
                        artist = finalAudioArtist,
                        album = finalAudioAlbum,
                        durationMs = duration,
                        uriString = contentUri.toString(),
                        artworkResId = R.drawable.bg_cover_aurora,
                        artworkUriString = artUri,
                        mediaType = "AUDIO",
                        source = source,
                        moodTag = "Feel good",
                        playCount = 0,
                        isLiked = false,
                        dateAdded = dateAddedMs,
                        dateModified = dateModMs,
                        mimeType = mime,
                        sizeBytes = sizeBytes,
                        folderPath = resolvedFolder
                    )
                    count++
                }
            }
        }

        // Scan Video
        runCatching {
            val videoProjection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.TITLE,
                MediaStore.Video.Media.ARTIST,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.DATE_ADDED,
                MediaStore.Video.Media.MIME_TYPE,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.RELATIVE_PATH
            )
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                videoProjection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val artistCol = cursor.getColumnIndex(MediaStore.Video.Media.ARTIST)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val pathCol = cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)

                var count = 0
                while (cursor.moveToNext() && count < 120) {
                    val mediaId = cursor.getLong(idCol)
                    val displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                    val duration = cursor.getLong(durCol)
                    val sizeBytes = cursor.getLong(sizeCol)
                    val mime = cursor.getString(mimeCol) ?: "video/mp4"
                    if (isBlockedScriptOrJunk(displayName, mime)) continue
                    if (duration in 1 until MIN_MEDIA_DURATION_MS) continue
                    if (sizeBytes in 1 until MIN_MEDIA_SIZE_BYTES) continue
                    val relPath = if (pathCol >= 0) cursor.getString(pathCol).orEmpty().trimEnd('/') else ""
                    val resolvedFolder = relPath.ifBlank { "Movies" }
                    if (isFolderExcluded(resolvedFolder)) continue

                    val contentUri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, mediaId)
                    val source = when {
                        relPath.contains("OneCraft", ignoreCase = true) -> "EXPORTED"
                        relPath.contains("Download", ignoreCase = true) -> "DOWNLOADED"
                        else -> "LOCAL"
                    }
                    val rawVideoTitle = cursor.getString(titleCol).orEmpty()
                    val rawVideoArtist = if (artistCol >= 0) cursor.getString(artistCol).orEmpty() else ""
                    val embeddedVideo = if (
                        com.tanmaydatta.onecraft.metadata.TextEncodingSanitizer.looksLikeRawFilenameOrId(rawVideoTitle) ||
                        rawVideoArtist.isBlank() ||
                        rawVideoArtist.equals("<unknown>", ignoreCase = true)
                    ) {
                        readEmbeddedTagsSafe(contentUri)
                    } else null
                    val finalVideoTitle = com.tanmaydatta.onecraft.metadata.TextEncodingSanitizer.cleanMediaTitle(
                        raw = embeddedVideo?.first?.takeIf { it.isNotBlank() } ?: rawVideoTitle,
                        fallback = displayName.substringBeforeLast('.').ifBlank { "Video Clip $mediaId" }
                    )
                    val finalVideoArtist = com.tanmaydatta.onecraft.metadata.TextEncodingSanitizer.fixMojibake(
                        embeddedVideo?.second?.takeIf { it.isNotBlank() }
                            ?: rawVideoArtist.takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
                            ?: ""
                    ).ifBlank { "Local Video" }

                    discovered += TrackRecordEntity(
                        trackId = "local_video_$mediaId",
                        title = finalVideoTitle,
                        artist = finalVideoArtist,
                        album = "Video Library",
                        durationMs = duration.coerceAtLeast(MIN_MEDIA_DURATION_MS),
                        uriString = contentUri.toString(),
                        artworkResId = R.drawable.bg_cover_horizon,
                        artworkUriString = contentUri.toString(),
                        mediaType = "VIDEO",
                        source = source,
                        moodTag = "Energy",
                        playCount = 0,
                        isLiked = false,
                        dateAdded = cursor.getLong(dateCol) * 1000L,
                        mimeType = mime,
                        sizeBytes = sizeBytes,
                        folderPath = resolvedFolder
                    )
                    count++
                }
            }
        }

        // Also scan Files table for MKV / Opus / FLAC / WebM exports in OneCraft folders that MediaStore Audio/Video may omit
        runCatching {
            val filesUri = MediaStore.Files.getContentUri("external")
            val fileProjection = arrayOf(
                MediaStore.Files.FileColumns._ID,
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.MIME_TYPE,
                MediaStore.Files.FileColumns.SIZE,
                MediaStore.Files.FileColumns.DATE_ADDED,
                MediaStore.Files.FileColumns.RELATIVE_PATH
            )
            context.contentResolver.query(
                filesUri,
                fileProjection,
                "${MediaStore.Files.FileColumns.RELATIVE_PATH} LIKE ?",
                arrayOf("%OneCraft%"),
                "${MediaStore.Files.FileColumns.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE)
                val sizeCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)
                val dateCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATE_ADDED)
                val pathCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.RELATIVE_PATH)

                while (cursor.moveToNext()) {
                    val fileId = cursor.getLong(idCol)
                    val displayName = cursor.getString(nameCol).orEmpty()
                    val ext = displayName.substringAfterLast('.', "").lowercase()
                    if (ext !in setOf("mp4", "mkv", "webm", "mp3", "opus", "iamf", "m4a", "flac", "wav", "ogg")) continue
                    val rawMime = if (mimeCol >= 0) cursor.getString(mimeCol) else null
                    if (isBlockedScriptOrJunk(displayName, rawMime)) continue
                    val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                    if (sizeBytes in 1 until MIN_MEDIA_SIZE_BYTES) continue
                    val relPath = if (pathCol >= 0) cursor.getString(pathCol).orEmpty().trimEnd('/') else ""
                    val resolvedFolder = relPath.ifBlank { "OneCraft" }
                    if (isFolderExcluded(resolvedFolder)) continue

                    val isVideo = ext in setOf("mp4", "mkv", "webm")
                    val contentUri = ContentUris.withAppendedId(filesUri, fileId)
                    val mime = rawMime ?: when (ext) {
                        "mkv" -> "video/x-matroska"
                        "webm" -> "video/webm"
                        "iamf" -> "audio/iamf"
                        "opus" -> "audio/opus"
                        "flac" -> "audio/flac"
                        "mp3" -> "audio/mpeg"
                        "m4a" -> "audio/mp4"
                        "wav" -> "audio/wav"
                        "ogg" -> "audio/ogg"
                        else -> "video/mp4"
                    }
                    discovered += TrackRecordEntity(
                        trackId = "onecraft_file_$fileId",
                        title = displayName.substringBeforeLast('.').ifBlank { displayName },
                        artist = if (isVideo) "OneCraft Video" else "OneCraft Audio",
                        album = if (relPath.contains("Download", ignoreCase = true)) "Downloads" else "OneCraft Exported",
                        durationMs = 0L,
                        uriString = contentUri.toString(),
                        artworkResId = if (isVideo) R.drawable.bg_cover_horizon else R.drawable.bg_cover_velvet,
                        artworkUriString = if (isVideo) contentUri.toString() else null,
                        mediaType = if (isVideo) "VIDEO" else "AUDIO",
                        source = if (relPath.contains("Download", ignoreCase = true)) "DOWNLOADED" else "EXPORTED",
                        moodTag = "Feel good",
                        playCount = 0,
                        isLiked = false,
                        dateAdded = (if (dateCol >= 0) cursor.getLong(dateCol) else 0L) * 1000L,
                        mimeType = mime,
                        sizeBytes = sizeBytes,
                        folderPath = resolvedFolder
                    )
                }
            }
        }

        if (discovered.isNotEmpty()) {
            dao.insertTracksIfAbsent(discovered)
        }
    }

    suspend fun toggleLike(trackId: String) {
        val existing = dao.getTrackById(trackId) ?: return
        dao.setLiked(trackId, !existing.isLiked)
    }

    suspend fun recordPlay(trackId: String) {
        dao.incrementPlayCount(trackId)
    }

    suspend fun markDownloaded(
        trackId: String,
        title: String,
        artist: String,
        uriString: String,
        mediaType: MediaType,
        mimeType: String,
        sizeBytes: Long = 0L,
        artworkUriString: String? = null,
        durationMs: Long = 0L
    ) {
        val resolvedArt = artworkUriString?.takeIf { it.isNotBlank() }
            ?: if (mediaType == MediaType.VIDEO) uriString else null
        val existing = dao.getTrackById(trackId)
        if (existing != null) {
            dao.upsertTrack(
                existing.copy(
                    title = title,
                    artist = artist,
                    uriString = uriString,
                    source = MediaSource.DOWNLOADED.name,
                    artworkUriString = resolvedArt ?: existing.artworkUriString,
                    durationMs = if (durationMs > 0L) durationMs else existing.durationMs,
                    sizeBytes = if (sizeBytes > 0L) sizeBytes else existing.sizeBytes,
                    mimeType = mimeType
                )
            )
        } else {
            dao.upsertTrack(
                TrackRecordEntity(
                    trackId = trackId,
                    title = title,
                    artist = artist,
                    album = "Downloads",
                    durationMs = durationMs.coerceAtLeast(0L),
                    uriString = uriString,
                    artworkResId = null,
                    artworkUriString = resolvedArt,
                    mediaType = mediaType.name,
                    source = MediaSource.DOWNLOADED.name,
                    moodTag = "Feel good",
                    playCount = 0,
                    isLiked = false,
                    dateAdded = System.currentTimeMillis(),
                    mimeType = mimeType,
                    sizeBytes = sizeBytes
                )
            )
        }
    }

    suspend fun deleteTrack(track: MediaTrack): Boolean {
        return runCatching {
            val uri = runCatching { Uri.parse(track.uriString) }.getOrNull()
            if (uri != null) {
                when (uri.scheme) {
                    "file" -> java.io.File(uri.path.orEmpty()).takeIf { it.exists() }?.delete()
                    "content" -> runCatching { context.contentResolver.delete(uri, null, null) }
                }
            }
            dao.deleteTrackById(track.id)
            true
        }.getOrDefault(false)
    }

    suspend fun registerExportedMedia(
        trackId: String,
        title: String,
        artist: String,
        uriString: String,
        mediaType: MediaType,
        mimeType: String,
        sizeBytes: Long,
        artworkUriString: String? = null
    ) {
        dao.upsertTrack(
            TrackRecordEntity(
                trackId = trackId,
                title = title,
                artist = artist,
                album = "OneCraft Exported",
                durationMs = 0L,
                uriString = uriString,
                artworkResId = if (mediaType == MediaType.VIDEO) R.drawable.bg_cover_aurora else R.drawable.bg_cover_velvet,
                artworkUriString = artworkUriString ?: if (mediaType == MediaType.VIDEO) uriString else null,
                mediaType = mediaType.name,
                source = MediaSource.EXPORTED.name,
                moodTag = "Feel good",
                playCount = 0,
                isLiked = false,
                dateAdded = System.currentTimeMillis(),
                mimeType = mimeType,
                sizeBytes = sizeBytes
            )
        )
    }

    suspend fun createPlaylist(name: String, initialTrackId: String? = null): Long {
        return createPlaylistWithTracks(name, listOfNotNull(initialTrackId))
    }

    suspend fun createPlaylistWithTracks(name: String, orderedTrackIds: List<String>): Long =
        withContext(Dispatchers.IO) {
            val id = dao.insertPlaylist(
                PlaylistEntity(
                    name = name.trim().ifEmpty { "New Playlist" },
                    coverResId = R.drawable.bg_cover_aurora
                )
            )
            val baseTime = System.currentTimeMillis()
            val refs = orderedTrackIds.distinct().mapIndexed { index, trackId ->
                PlaylistTrackCrossRef(
                    playlistId = id,
                    trackId = trackId,
                    addedAt = baseTime + index.toLong()
                )
            }
            if (refs.isNotEmpty()) {
                dao.insertPlaylistTrackRefs(refs)
            }
            id
        }

    suspend fun updatePlaylist(
        playlistId: Long,
        newName: String,
        orderedTrackIds: List<String>
    ) = withContext(Dispatchers.IO) {
        dao.renamePlaylist(playlistId, newName.trim().ifEmpty { "Untitled Playlist" })
        val baseTime = System.currentTimeMillis()
        val refs = orderedTrackIds.distinct().mapIndexed { index, trackId ->
            PlaylistTrackCrossRef(
                playlistId = playlistId,
                trackId = trackId,
                addedAt = baseTime + index.toLong()
            )
        }
        dao.replacePlaylistTracks(playlistId, refs)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: String) {
        dao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId, trackId))
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        dao.deletePlaylistTrackRefs(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun upsertConversionJob(job: ConversionJobUi) {
        dao.upsertConversionJob(
            ConversionJobEntity(
                id = job.id,
                title = job.title,
                type = job.type.name,
                detailLabel = job.detailLabel,
                progress = job.progress,
                status = job.status.name,
                inputUriString = job.inputUriString,
                outputUriString = job.outputUriString,
                sizeBeforeBytes = job.sizeBeforeBytes,
                sizeAfterBytes = job.sizeAfterBytes,
                errorMessage = job.errorMessage,
                createdAt = job.createdAt
            )
        )
    }

    suspend fun deleteConversionJob(jobId: String) {
        dao.deleteConversionJob(jobId)
    }

    suspend fun clearFinishedConversionJobs() {
        dao.deleteFinishedConversionJobs()
    }

    suspend fun clearConversionHistory() {
        dao.clearConversionJobs()
    }

    suspend fun updateTrackMetadata(
        trackId: String,
        tags: com.tanmaydatta.onecraft.metadata.EditableAudioTags,
        artworkUriString: String?,
        updatedUriString: String? = null,
    ): MediaTrack? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.updateTrackMetadata(
            trackId = trackId,
            title = tags.title.trim().ifBlank { "Untitled" },
            album = tags.album.trim(),
            artist = tags.artist.trim().ifBlank { "Unknown Artist" },
            albumArtist = tags.albumArtist.trim(),
            composer = tags.composer.trim(),
            genre = tags.genre.trim(),
            lyricist = tags.lyricist.trim(),
            trackNumber = tags.trackNumber.trim(),
            discNumber = tags.discNumber.trim(),
            year = tags.year.trim(),
            comment = tags.comment.trim(),
            embeddedLyrics = tags.embeddedLyrics,
            artworkUriString = artworkUriString,
            dateModified = now
        )
        if (!updatedUriString.isNullOrBlank()) {
            dao.updateTrackUri(trackId, updatedUriString, now)
        }
        dao.getTrackById(trackId)?.toDomain()
    }

    suspend fun cacheTrackLyrics(trackId: String, rawLyrics: String) = withContext(Dispatchers.IO) {
        if (rawLyrics.isNotBlank()) {
            dao.updateTrackLyrics(trackId, rawLyrics)
        }
    }

    private fun TrackRecordEntity.toDomain(): MediaTrack {
        val cleanArtist = artist.takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
            ?: if (mediaType == "VIDEO") "Local Video" else "Local Audio"
        val cleanAlbum = album.takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
            ?: if (mediaType == "VIDEO") "Video Library" else "Audio Library"
        val defaultCover = if (mediaType == "VIDEO") {
            R.drawable.bg_cover_horizon
        } else {
            R.drawable.bg_cover_midnight
        }
        val safeArtRes = sanitizeDrawableId(
            resId = artworkResId,
            fallback = defaultCover
        )
        val parsedLyrics = if (embeddedLyrics.isNotBlank()) {
            com.tanmaydatta.onecraft.metadata.AudioMetadataEngine.parseLyricsText(embeddedLyrics, durationMs)
        } else {
            emptyList()
        }
        return MediaTrack(
            id = trackId,
            title = com.tanmaydatta.onecraft.metadata.TextEncodingSanitizer.cleanMediaTitle(title, title),
            artist = com.tanmaydatta.onecraft.metadata.TextEncodingSanitizer.fixMojibake(cleanArtist),
            album = com.tanmaydatta.onecraft.metadata.TextEncodingSanitizer.fixMojibake(cleanAlbum),
            durationMs = durationMs,
            uriString = uriString,
            artworkResId = safeArtRes,
            artworkUriString = artworkUriString,
            mediaType = runCatching { MediaType.valueOf(mediaType) }.getOrDefault(MediaType.AUDIO),
            source = runCatching { MediaSource.valueOf(source) }.getOrDefault(MediaSource.CURATED),
            moodTag = moodTag,
            playCount = playCount,
            isLiked = isLiked,
            dateAdded = dateAdded,
            lastPlayedAt = lastPlayedAt,
            dateModified = dateModified,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            lyrics = parsedLyrics,
            albumArtist = albumArtist,
            composer = composer,
            genre = genre,
            lyricist = lyricist,
            trackNumber = trackNumber,
            discNumber = discNumber,
            year = year,
            comment = comment,
            embeddedLyrics = embeddedLyrics,
            folderPath = folderPath
        )
    }

    private fun readEmbeddedTagsSafe(uri: android.net.Uri): Triple<String?, String?, String?>? {
        val retriever = android.media.MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val title = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
            val artist = (
                retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?: retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
                    ?: retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_AUTHOR)
                )?.takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
            val album = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
            Triple(title, artist, album)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    companion object {
        private const val MIN_MEDIA_SIZE_BYTES = 100L * 1024L
        private const val MIN_MEDIA_DURATION_MS = 2000L

        private val BLOCKED_NON_MEDIA_EXTENSIONS: Set<String> = setOf(
            "js", "ts", "mjs", "cjs", "json", "html", "htm", "css",
            "xml", "txt", "md", "apk", "zip", "rar", "7z", "log",
            "py", "sh", "kt", "java", "c", "cpp", "h", "gradle",
            "properties", "yml", "yaml", "svg", "pdf", "db", "sqlite"
        )

        private val validCoverDrawables: Set<Int> = setOf(
            R.drawable.bg_cover_midnight,
            R.drawable.bg_cover_velvet,
            R.drawable.bg_cover_aurora,
            R.drawable.bg_cover_horizon
        )

        fun sanitizeDrawableId(resId: Int?, fallback: Int): Int {
            return if (resId != null && resId in validCoverDrawables) resId else fallback
        }
    }
}
