/*
 * OneCraft — Unified Offline-First Media & Creative Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Shared ArtCraft workbench types & zero-permission MediaStore export helpers.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileInputStream
import java.io.OutputStream

enum class CraftStudioTool(
    val title: String,
    val subtitle: String,
    val routeKey: String
) {
    PDF_CRAFT("PdfCraft Studio", "PDF Reader, OCR, Annotator, Signer & Page Manager", "studio_pdf"),
    WORD_CRAFT("WordCraft Docs", "Offline DOCX & Markdown Writer • PDF Export", "studio_word"),
    GRID_CRAFT("GridCraft Sheets", "XLSX & CSV Spreadsheet • Formulas & Charts", "studio_grid"),
    DECK_CRAFT("DeckCraft Slides", "PPTX Viewer, Slide Builder & Presenter Mode", "studio_deck"),
    SCAN_CRAFT("ScanCraft Scanner", "ML Kit Document Scanner, ID Card & OCR", "studio_scan"),
    NOTE_CRAFT("NoteCraft OneNote", "Notebooks, Ink Canvas, Voice Memos & Math Solver", "studio_note")
}

enum class PdfStudioInitialAction {
    NONE,
    EDIT_TEXT,
    ANNOTATE,
    ADD_TEXT,
    ADD_IMAGE,
    FILL_SIGN,
    MANAGE_PAGES,
    MERGE_PDF,
    SPLIT_PDF,
    COMPRESS_PDF,
    DECOMPRESS_PDF,
    PDF_TO_IMAGE,
    EXPORT_OFFICE,
    REDACT_PDF,
    SANITIZE_PDF,
    BATES_STAMP,
    WATERMARK,
    PAGE_NUMBERS,
    ROTATE_PAGES,
    AUTO_ROTATE,
    REMOVE_BLANK_PAGES,
    FLATTEN_PDF,
    REMOVE_IMAGES,
    EXTRACT_IMAGES,
    METADATA_EDITOR,
    BOOKMARKS_EDITOR,
    ODD_EVEN_MERGE,
    CROP_SCALE,
    PROTECT_PDF,
    UNLOCK_PDF,
    VERIFY_SIGNATURE,
    TRUST_STORE,
    SEARCHABLE_OCR,
    COMPARE_PDF,
    STIRLING_TOOLS
}

object OneCraftStorageExporter {

    fun saveBytesToPictures(
        context: Context,
        displayName: String,
        mimeType: String,
        bytes: ByteArray
    ): Result<Uri> = saveToMediaStore(
        context = context,
        collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        relativePath = "${Environment.DIRECTORY_PICTURES}/OneCraft",
        fallbackDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                ?: context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
            "OneCraft"
        ),
        displayName = displayName,
        mimeType = mimeType
    ) { os -> os.write(bytes) }

    fun saveFileToMovies(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String = "video/mp4"
    ): Result<Uri> = saveToMediaStore(
        context = context,
        collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        relativePath = "${Environment.DIRECTORY_MOVIES}/OneCraft",
        fallbackDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "OneCraft"),
        displayName = displayName,
        mimeType = mimeType
    ) { os -> FileInputStream(sourceFile).use { it.copyTo(os) } }

    fun saveFileToMusic(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String
    ): Result<Uri> = saveToMediaStore(
        context = context,
        collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
        relativePath = "${Environment.DIRECTORY_MUSIC}/OneCraft",
        fallbackDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "OneCraft"),
        displayName = displayName,
        mimeType = mimeType
    ) { os -> FileInputStream(sourceFile).use { it.copyTo(os) } }

    fun saveBytesToDocuments(
        context: Context,
        displayName: String,
        mimeType: String,
        bytes: ByteArray
    ): Result<Uri> = runCatching {
        require(bytes.isNotEmpty()) { "Refusing to save empty output file: $displayName" }
        val safeName = displayName.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "OneCraft_Output.pdf" }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/OneCraft")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val inserted = runCatching { resolver.insert(collection, values) }.getOrNull()
                ?: runCatching {
                    values.put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOCUMENTS}/OneCraft")
                    resolver.insert(MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values)
                }.getOrNull()
            if (inserted != null) {
                try {
                    resolver.openOutputStream(inserted)?.use { os ->
                        os.write(bytes)
                        os.flush()
                    } ?: error("ContentResolver returned null OutputStream for $safeName")
                    val done = ContentValues().apply {
                        put(MediaStore.MediaColumns.IS_PENDING, 0)
                    }
                    resolver.update(inserted, done, null, null)
                    return@runCatching inserted
                } catch (t: Throwable) {
                    runCatching { resolver.delete(inserted, null, null) }
                    throw t
                }
            }
        }

        // API 24-28 or MediaStore fallback: write to Downloads/OneCraft or app external Documents/OneCraft
        val candidates = listOfNotNull(
            runCatching {
                val pub = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                File(pub, "OneCraft")
            }.getOrNull(),
            runCatching {
                context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)?.let { File(it, "OneCraft") }
            }.getOrNull(),
            File(context.filesDir, "documents/OneCraft")
        )

        var lastError: Throwable? = null
        for (dir in candidates) {
            val saved = runCatching {
                if (!dir.exists() && !dir.mkdirs()) {
                    error("Cannot create directory ${dir.absolutePath}")
                }
                val outFile = uniqueFile(dir, safeName)
                outFile.outputStream().use { os ->
                    os.write(bytes)
                    os.flush()
                }
                runCatching {
                    android.media.MediaScannerConnection.scanFile(
                        context.applicationContext,
                        arrayOf(outFile.absolutePath),
                        arrayOf(mimeType),
                        null
                    )
                }
                Uri.fromFile(outFile)
            }
            if (saved.isSuccess) return@runCatching saved.getOrThrow()
            lastError = saved.exceptionOrNull()
        }
        throw IllegalStateException("Failed to save $safeName: ${lastError?.message ?: "No writable storage"}", lastError)
    }

    private fun uniqueFile(dir: File, displayName: String): File {
        val candidate = File(dir, displayName)
        if (!candidate.exists()) return candidate
        val dot = displayName.lastIndexOf('.')
        val stem = if (dot > 0) displayName.substring(0, dot) else displayName
        val ext = if (dot > 0) displayName.substring(dot) else ""
        for (idx in 1..999) {
            val next = File(dir, "${stem}_$idx$ext")
            if (!next.exists()) return next
        }
        return File(dir, "${stem}_${System.currentTimeMillis()}$ext")
    }

    private fun saveToMediaStore(
        context: Context,
        collection: Uri,
        relativePath: String,
        fallbackDir: File,
        displayName: String,
        mimeType: String,
        writer: (OutputStream) -> Unit
    ): Result<Uri> = runCatching {
        val safeName = displayName.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "output" }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = runCatching { context.contentResolver.insert(collection, values) }.getOrNull()
            if (uri != null) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use(writer)
                        ?: error("Cannot open output stream for $safeName")
                    val done = ContentValues().apply {
                        put(MediaStore.MediaColumns.IS_PENDING, 0)
                    }
                    context.contentResolver.update(uri, done, null, null)
                    return@runCatching uri
                } catch (t: Throwable) {
                    runCatching { context.contentResolver.delete(uri, null, null) }
                    throw t
                }
            }
        }
        fallbackDir.mkdirs()
        val outFile = uniqueFile(fallbackDir, safeName)
        outFile.outputStream().use(writer)
        runCatching {
            android.media.MediaScannerConnection.scanFile(
                context.applicationContext,
                arrayOf(outFile.absolutePath),
                arrayOf(mimeType),
                null
            )
        }
        Uri.fromFile(outFile)
    }
}
