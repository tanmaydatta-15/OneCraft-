/*
 * OneCraft — Embedded Media Cover Art Coil Fetcher
 * Copyright (C) 2025-2026 Tanmay Datta
 * Reads embedded MP4/MKV/M4A/Opus/MP3 cover art via MediaMetadataRetriever BEFORE VideoFrameDecoder
 * so downloaded media displays embedded artwork cleanly without loose .jpg files in Gallery.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.components

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import coil.ImageLoader
import coil.decode.DataSource
import coil.decode.ImageSource
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.fetch.SourceResult
import coil.request.Options
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.Buffer
import java.io.File

class EmbeddedMediaCoverFetcher(
    private val context: Context,
    private val targetUri: Uri,
    private val options: Options
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        val scheme = targetUri.scheme?.lowercase().orEmpty()
        if (scheme == "http" || scheme == "https" || scheme == "android.resource") return null

        val rawPathOrMime = targetUri.toString().lowercase()
        val isMediaExt = MEDIA_EXTENSIONS.any { ext -> rawPathOrMime.endsWith(".$ext") } ||
            scheme == "content"
        if (!isMediaExt) return null

        val pictureBytes: ByteArray? = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                if (scheme == "file") {
                    val file = File(targetUri.path.orEmpty())
                    if (!file.exists()) return@withContext null
                    retriever.setDataSource(file.absolutePath)
                } else {
                    retriever.setDataSource(context, targetUri)
                }
                retriever.embeddedPicture
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }

        if (pictureBytes == null || pictureBytes.isEmpty()) return null

        val buffer = Buffer().write(pictureBytes)
        return SourceResult(
            source = ImageSource(source = buffer, context = options.context),
            mimeType = "image/jpeg",
            dataSource = DataSource.DISK
        )
    }

    class Factory : Fetcher.Factory<Any> {
        override fun create(data: Any, options: Options, imageLoader: ImageLoader): Fetcher? {
            val uri: Uri? = when (data) {
                is Uri -> data
                is File -> Uri.fromFile(data)
                is String -> {
                    val trimmed = data.trim()
                    when {
                        trimmed.startsWith("content://") || trimmed.startsWith("file://") -> Uri.parse(trimmed)
                        trimmed.startsWith("/") -> Uri.fromFile(File(trimmed))
                        else -> null
                    }
                }
                else -> null
            }
            if (uri == null) return null
            val scheme = uri.scheme?.lowercase().orEmpty()
            if (scheme != "file" && scheme != "content") return null
            return EmbeddedMediaCoverFetcher(options.context, uri, options)
        }
    }

    companion object {
        private val MEDIA_EXTENSIONS = setOf(
            "mp4", "mkv", "webm", "mov", "m4v", "avi", "m4a", "mp3", "opus", "ogg", "flac", "aac"
        )
    }
}
