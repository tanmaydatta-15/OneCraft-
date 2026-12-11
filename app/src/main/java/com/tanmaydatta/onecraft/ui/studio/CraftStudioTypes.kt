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
    PDF_TO_IMAGE,
    REDACT_PDF,
    SANITIZE_PDF,
    BATES_STAMP,
    ODD_EVEN_MERGE,
    CROP_SCALE,
    UNLOCK_PDF,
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
        fallbackDir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "OneCraft"),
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOCUMENTS}/OneCraft")
            }
            val uri = context.contentResolver.insert(MediaStore.Files.getContentUri("external"), values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                return@runCatching uri
            }
        }
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "OneCraft").apply { mkdirs() }
        val out = File(dir, displayName)
        out.writeBytes(bytes)
        Uri.fromFile(out)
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(collection, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use(writer)
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                return@runCatching uri
            }
        }
        fallbackDir.mkdirs()
        val outFile = File(fallbackDir, displayName)
        outFile.outputStream().use(writer)
        Uri.fromFile(outFile)
    }
}
