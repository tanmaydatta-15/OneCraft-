package com.tanmaydatta.onecraft.diagnostics

import android.content.Context
import android.net.Uri
import android.os.StatFs
import com.tanmaydatta.onecraft.data.local.DocumentRecordEntity
import com.tanmaydatta.onecraft.data.model.MediaSource
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.data.model.MediaType
import com.tanmaydatta.onecraft.nativecore.NativeStorageAnalyticsInput
import com.tanmaydatta.onecraft.nativecore.NativeStorageAnalyticsSummary
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import java.io.File
import java.util.Locale

enum class StorageItemCategory(val id: String, val label: String) {
    DOWNLOADED_MEDIA("downloaded_media", "Downloaded Media"),
    CACHED_DOCUMENTS("cached_documents", "Cached Documents"),
    TEMPORARY_FILES("temporary_files", "Temporary & Cache")
}

data class StorageTopFileItem(
    val id: String,
    val name: String,
    val subtitle: String,
    val sizeBytes: Long,
    val formattedSize: String,
    val category: StorageItemCategory
)

data class StorageAnalyticsReport(
    val summary: NativeStorageAnalyticsSummary,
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
    val deviceAvailableBytes: Long,
    val topItems: List<StorageTopFileItem>,
    val scannedAtEpochMs: Long
)

/**
 * Pure on-device storage telemetry scanner for OneCraft.
 * Measures real downloaded/converted media, active/trashed/cached documents,
 * artwork & lyrics caches, temporary studio/yt-dlp files, and StatFs disk capacity
 * with zero extra Android permissions, then delegates aggregation to the Rust
 * `onecraft-storage` engine via [OneCraftCoreBridge.computeStorageAnalytics].
 */
object StorageAnalyticsScanner {

    fun scan(
        context: Context,
        tracks: List<MediaTrack>,
        activeDocuments: List<DocumentRecordEntity>,
        trashedDocuments: List<DocumentRecordEntity>,
        lyricsCacheBytes: Long
    ): StorageAnalyticsReport {
        val topCandidates = mutableListOf<StorageTopFileItem>()
        val seenMediaUris = HashSet<String>()

        var dlVideoBytes = 0L
        var dlVideoCount = 0
        var dlAudioBytes = 0L
        var dlAudioCount = 0
        var exportedBytes = 0L
        var exportedCount = 0

        tracks.forEach { track ->
            val key = track.uriString.ifBlank { track.id }
            if (!seenMediaUris.add(key)) return@forEach

            val isDownloaded = track.source == MediaSource.DOWNLOADED || track.source == MediaSource.CACHED
            val isExported = track.source == MediaSource.EXPORTED
            if (!isDownloaded && !isExported) return@forEach

            val resolvedSize = resolveTrackSizeBytes(track)
            when {
                isExported -> {
                    exportedBytes += resolvedSize
                    exportedCount++
                    if (resolvedSize > 0L) {
                        topCandidates += StorageTopFileItem(
                            id = "media_${track.id}",
                            name = track.title.ifBlank { "Converted media" },
                            subtitle = "Converted • ${track.artist.ifBlank { track.mimeType }}",
                            sizeBytes = resolvedSize,
                            formattedSize = formatBytes(resolvedSize),
                            category = StorageItemCategory.DOWNLOADED_MEDIA
                        )
                    }
                }
                track.mediaType == MediaType.VIDEO -> {
                    dlVideoBytes += resolvedSize
                    dlVideoCount++
                    if (resolvedSize > 0L) {
                        topCandidates += StorageTopFileItem(
                            id = "media_${track.id}",
                            name = track.title.ifBlank { "Downloaded video" },
                            subtitle = "Video • ${track.artist.ifBlank { "Downloaded" }}",
                            sizeBytes = resolvedSize,
                            formattedSize = formatBytes(resolvedSize),
                            category = StorageItemCategory.DOWNLOADED_MEDIA
                        )
                    }
                }
                else -> {
                    dlAudioBytes += resolvedSize
                    dlAudioCount++
                    if (resolvedSize > 0L) {
                        topCandidates += StorageTopFileItem(
                            id = "media_${track.id}",
                            name = track.title.ifBlank { "Downloaded audio" },
                            subtitle = "Audio • ${track.artist.ifBlank { "Downloaded" }}",
                            sizeBytes = resolvedSize,
                            formattedSize = formatBytes(resolvedSize),
                            category = StorageItemCategory.DOWNLOADED_MEDIA
                        )
                    }
                }
            }
        }

        // Also inspect app-private download / export folders for any untracked files
        val trackedPaths = tracks.mapNotNull { extractLocalPath(it.uriString) }.toSet()
        listOf(
            File(context.filesDir, "downloads") to false,
            File(context.filesDir, "exports") to true,
            File(context.filesDir, "converted") to true
        ).forEach { (dir, isExportDir) ->
            if (!dir.exists() || !dir.isDirectory) return@forEach
            dir.walkTopDown().filter { it.isFile }.forEach { file ->
                if (file.absolutePath in trackedPaths) return@forEach
                val size = file.length().coerceAtLeast(0L)
                if (isExportDir) {
                    exportedBytes += size
                    exportedCount++
                } else if (isVideoFileName(file.name)) {
                    dlVideoBytes += size
                    dlVideoCount++
                } else {
                    dlAudioBytes += size
                    dlAudioCount++
                }
                if (size > 0L) {
                    topCandidates += StorageTopFileItem(
                        id = "file_${file.absolutePath}",
                        name = file.name,
                        subtitle = if (isExportDir) "Converted file" else "Downloaded media",
                        sizeBytes = size,
                        formattedSize = formatBytes(size),
                        category = StorageItemCategory.DOWNLOADED_MEDIA
                    )
                }
            }
        }

        // Active & cached documents
        val seenDocUris = HashSet<String>()
        var cachedDocsBytes = 0L
        var cachedDocsCount = 0
        activeDocuments.forEach { doc ->
            if (!seenDocUris.add(doc.uriString)) return@forEach
            val size = doc.sizeBytes.coerceAtLeast(0L)
            cachedDocsBytes += size
            cachedDocsCount++
            if (size > 0L) {
                topCandidates += StorageTopFileItem(
                    id = "doc_${doc.uriString}",
                    name = doc.displayName.ifBlank { "Document" },
                    subtitle = "${doc.category} • ${doc.extension.uppercase(Locale.US).ifBlank { "DOC" }}",
                    sizeBytes = size,
                    formattedSize = formatBytes(size),
                    category = StorageItemCategory.CACHED_DOCUMENTS
                )
            }
        }

        // App-private document caches (PDF page caches, thumbnails, OCR scans)
        val docCacheDirs = listOf(
            File(context.cacheDir, "pdf_thumbs"),
            File(context.cacheDir, "pdf_pages"),
            File(context.cacheDir, "ocr"),
            File(context.cacheDir, "scans"),
            File(context.filesDir, "documents"),
            File(context.filesDir, "docs")
        )
        docCacheDirs.forEach { dir ->
            val stats = scanDirectory(dir)
            cachedDocsBytes += stats.bytes
            cachedDocsCount += stats.fileCount
            stats.largestFiles.forEach { f ->
                topCandidates += StorageTopFileItem(
                    id = "doccache_${f.absolutePath}",
                    name = f.name,
                    subtitle = "Document cache • ${dir.name}",
                    sizeBytes = f.length().coerceAtLeast(0L),
                    formattedSize = formatBytes(f.length().coerceAtLeast(0L)),
                    category = StorageItemCategory.CACHED_DOCUMENTS
                )
            }
        }

        // Trashed documents (reclaimable)
        var trashedDocsBytes = 0L
        var trashedDocsCount = 0
        trashedDocuments.forEach { doc ->
            if (!seenDocUris.add(doc.uriString)) return@forEach
            val size = doc.sizeBytes.coerceAtLeast(0L)
            trashedDocsBytes += size
            trashedDocsCount++
            if (size > 0L) {
                topCandidates += StorageTopFileItem(
                    id = "trash_${doc.uriString}",
                    name = doc.displayName.ifBlank { "Trashed document" },
                    subtitle = "In Trash • ${doc.category}",
                    sizeBytes = size,
                    formattedSize = formatBytes(size),
                    category = StorageItemCategory.CACHED_DOCUMENTS
                )
            }
        }

        // Artwork cache
        val imageCacheStats = scanDirectory(File(context.cacheDir, "image_cache"))
        val artistArtworkStats = scanDirectory(File(context.filesDir, "artist_artwork"))
        val artworkCacheBytes = imageCacheStats.bytes + artistArtworkStats.bytes

        // Temporary files (updates, yt-dlp, shared, externalCacheDir, loose root cache files)
        var tempFilesBytes = 0L
        var tempFilesCount = 0

        val namedTempDirs = listOf(
            File(context.cacheDir, "updates"),
            File(context.cacheDir, "ytdlp"),
            File(context.cacheDir, "shared"),
            File(context.cacheDir, "http_cache"),
            File(context.cacheDir, "exoplayer")
        )
        val excludedRootNames = setOf(
            "image_cache", "pdf_thumbs", "pdf_pages", "ocr", "scans",
            "updates", "ytdlp", "shared", "http_cache", "exoplayer"
        )

        namedTempDirs.forEach { dir ->
            val stats = scanDirectory(dir)
            tempFilesBytes += stats.bytes
            tempFilesCount += stats.fileCount
            stats.largestFiles.forEach { f ->
                topCandidates += StorageTopFileItem(
                    id = "temp_${f.absolutePath}",
                    name = f.name,
                    subtitle = "Temporary • ${dir.name}",
                    sizeBytes = f.length().coerceAtLeast(0L),
                    formattedSize = formatBytes(f.length().coerceAtLeast(0L)),
                    category = StorageItemCategory.TEMPORARY_FILES
                )
            }
        }

        // Loose files and miscellaneous folders inside cacheDir
        context.cacheDir.listFiles()?.forEach { child ->
            if (child.name in excludedRootNames) return@forEach
            if (child.isFile) {
                val len = child.length().coerceAtLeast(0L)
                tempFilesBytes += len
                tempFilesCount++
                if (len > 0L) {
                    topCandidates += StorageTopFileItem(
                        id = "temp_${child.absolutePath}",
                        name = child.name,
                        subtitle = "App cache",
                        sizeBytes = len,
                        formattedSize = formatBytes(len),
                        category = StorageItemCategory.TEMPORARY_FILES
                    )
                }
            } else if (child.isDirectory) {
                val stats = scanDirectory(child)
                tempFilesBytes += stats.bytes
                tempFilesCount += stats.fileCount
                stats.largestFiles.forEach { f ->
                    topCandidates += StorageTopFileItem(
                        id = "temp_${f.absolutePath}",
                        name = f.name,
                        subtitle = "Cache • ${child.name}",
                        sizeBytes = f.length().coerceAtLeast(0L),
                        formattedSize = formatBytes(f.length().coerceAtLeast(0L)),
                        category = StorageItemCategory.TEMPORARY_FILES
                    )
                }
            }
        }

        context.externalCacheDir?.let { extCache ->
            val stats = scanDirectory(extCache)
            tempFilesBytes += stats.bytes
            tempFilesCount += stats.fileCount
            stats.largestFiles.forEach { f ->
                topCandidates += StorageTopFileItem(
                    id = "exttemp_${f.absolutePath}",
                    name = f.name,
                    subtitle = "External cache",
                    sizeBytes = f.length().coerceAtLeast(0L),
                    formattedSize = formatBytes(f.length().coerceAtLeast(0L)),
                    category = StorageItemCategory.TEMPORARY_FILES
                )
            }
        }

        if (artworkCacheBytes > 0L) {
            topCandidates += StorageTopFileItem(
                id = "cache_artwork_bundle",
                name = "Cover & Artist Artwork Cache",
                subtitle = "Cached thumbnails & album covers",
                sizeBytes = artworkCacheBytes,
                formattedSize = formatBytes(artworkCacheBytes),
                category = StorageItemCategory.TEMPORARY_FILES
            )
        }
        val safeLyricsBytes = lyricsCacheBytes.coerceAtLeast(0L)
        if (safeLyricsBytes > 0L) {
            topCandidates += StorageTopFileItem(
                id = "cache_lyrics_bundle",
                name = "Synced Lyrics Cache",
                subtitle = "Offline LRC & plain lyrics store",
                sizeBytes = safeLyricsBytes,
                formattedSize = formatBytes(safeLyricsBytes),
                category = StorageItemCategory.TEMPORARY_FILES
            )
        }

        // Device disk stats via StatFs
        val (deviceTotalBytes, deviceAvailableBytes) = runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.totalBytes.coerceAtLeast(0L) to stat.availableBytes.coerceAtLeast(0L)
        }.getOrDefault(0L to 0L)

        val input = NativeStorageAnalyticsInput(
            downloadedVideoBytes = dlVideoBytes,
            downloadedVideoCount = dlVideoCount,
            downloadedAudioBytes = dlAudioBytes,
            downloadedAudioCount = dlAudioCount,
            exportedMediaBytes = exportedBytes,
            exportedMediaCount = exportedCount,
            cachedDocumentsBytes = cachedDocsBytes,
            cachedDocumentsCount = cachedDocsCount,
            trashedDocumentsBytes = trashedDocsBytes,
            trashedDocumentsCount = trashedDocsCount,
            artworkCacheBytes = artworkCacheBytes,
            lyricsCacheBytes = safeLyricsBytes,
            tempFilesBytes = tempFilesBytes,
            tempFilesCount = tempFilesCount + imageCacheStats.fileCount + artistArtworkStats.fileCount,
            deviceTotalBytes = deviceTotalBytes,
            deviceAvailableBytes = deviceAvailableBytes
        )

        val summary = OneCraftCoreBridge.computeStorageAnalytics(input)
        val topItems = topCandidates
            .filter { it.sizeBytes > 0L }
            .sortedByDescending { it.sizeBytes }
            .take(15)

        return StorageAnalyticsReport(
            summary = summary,
            downloadedVideoBytes = dlVideoBytes,
            downloadedVideoCount = dlVideoCount,
            downloadedAudioBytes = dlAudioBytes,
            downloadedAudioCount = dlAudioCount,
            exportedMediaBytes = exportedBytes,
            exportedMediaCount = exportedCount,
            cachedDocumentsBytes = cachedDocsBytes,
            cachedDocumentsCount = cachedDocsCount,
            trashedDocumentsBytes = trashedDocsBytes,
            trashedDocumentsCount = trashedDocsCount,
            artworkCacheBytes = artworkCacheBytes,
            lyricsCacheBytes = safeLyricsBytes,
            tempFilesBytes = tempFilesBytes,
            tempFilesCount = tempFilesCount,
            deviceTotalBytes = deviceTotalBytes,
            deviceAvailableBytes = deviceAvailableBytes,
            topItems = topItems,
            scannedAtEpochMs = System.currentTimeMillis()
        )
    }

    private data class DirScanStats(
        val bytes: Long,
        val fileCount: Int,
        val largestFiles: List<File>
    )

    private fun scanDirectory(dir: File): DirScanStats {
        if (!dir.exists() || !dir.isDirectory) return DirScanStats(0L, 0, emptyList())
        var bytes = 0L
        var count = 0
        val topFiles = mutableListOf<File>()
        runCatching {
            dir.walkTopDown().filter { it.isFile }.forEach { file ->
                val len = file.length().coerceAtLeast(0L)
                bytes += len
                count++
                if (len > 0L) {
                    topFiles += file
                }
            }
        }
        return DirScanStats(
            bytes = bytes,
            fileCount = count,
            largestFiles = topFiles.sortedByDescending { it.length() }.take(4)
        )
    }

    private fun resolveTrackSizeBytes(track: MediaTrack): Long {
        if (track.sizeBytes > 0L) return track.sizeBytes
        val localPath = extractLocalPath(track.uriString) ?: return 0L
        val file = File(localPath)
        return if (file.exists() && file.isFile) file.length().coerceAtLeast(0L) else 0L
    }

    private fun extractLocalPath(uriString: String): String? {
        if (uriString.isBlank()) return null
        return when {
            uriString.startsWith("file://") -> runCatching { Uri.parse(uriString).path }.getOrNull()
            uriString.startsWith("/") -> uriString
            else -> null
        }
    }

    private fun isVideoFileName(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        return ext in setOf("mp4", "mkv", "webm", "mov", "avi", "m4v", "ts")
    }

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024.0)
            safe < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
            else -> String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
        }
    }
}
