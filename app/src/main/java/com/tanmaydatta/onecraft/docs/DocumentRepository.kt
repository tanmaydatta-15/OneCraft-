/*
 * OneCraft — Offline Document Repository, MediaStore/App-Folder Scanner & NoteCraft Store
 * Copyright (C) 2025-2026 Tanmay Datta
 * Strictly 100% offline/local-first with canonical-path & (displayName, sizeBytes) deduplication.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.docs

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.tanmaydatta.onecraft.data.local.DocumentRecordEntity
import com.tanmaydatta.onecraft.data.local.NoteNotebookEntity
import com.tanmaydatta.onecraft.data.local.NotePageEntity
import com.tanmaydatta.onecraft.data.local.NoteSectionEntity
import com.tanmaydatta.onecraft.data.local.NoteStickyEntity
import com.tanmaydatta.onecraft.data.local.OneCraftDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

enum class DocCategory(val key: String, val label: String) {
    ALL("ALL", "All Files"),
    PDF("PDF", "PDF"),
    WORD("WORD", "Word"),
    EXCEL("EXCEL", "Excel"),
    PPT("PPT", "PPT"),
    TXT("TXT", "TXT"),
    DIRECTORIES("DIRECTORIES", "Directories"),
    FAVORITES("FAVORITES", "Favorites"),
    RECYCLE_BIN("RECYCLE_BIN", "Recycle Bin");

    companion object {
        fun fromKey(key: String): DocCategory = entries.firstOrNull { it.key == key } ?: ALL
    }
}

class DocumentRepository(
    private val context: Context,
    private val dao: OneCraftDao
) {
    private val safPrefs by lazy {
        context.getSharedPreferences(PREFS_SAF_NAME, Context.MODE_PRIVATE)
    }

    val activeDocuments: Flow<List<DocumentRecordEntity>> = dao.observeActiveDocuments()
        .map { deduplicateDocuments(it) }

    val trashedDocuments: Flow<List<DocumentRecordEntity>> = dao.observeTrashedDocuments()
        .map { deduplicateDocuments(it) }

    val notebooks: Flow<List<NoteNotebookEntity>> = dao.observeNotebooks()
    val sections: Flow<List<NoteSectionEntity>> = dao.observeAllSections()
    val notePages: Flow<List<NotePageEntity>> = dao.observeAllNotePages()
    val stickyNotes: Flow<List<NoteStickyEntity>> = dao.observeStickyNotes()

    fun addSafTreeUri(treeUri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val current = safPrefs.getStringSet(KEY_SAF_TREES, emptySet())?.toMutableSet() ?: mutableSetOf()
        current.add(treeUri.toString())
        safPrefs.edit().putStringSet(KEY_SAF_TREES, current).apply()
    }

    fun getSafTreeUris(): List<Uri> {
        val raw = safPrefs.getStringSet(KEY_SAF_TREES, emptySet()).orEmpty()
        return raw.mapNotNull { runCatching { Uri.parse(it) }.getOrNull() }
    }

    suspend fun scanLocalDocuments(): Int = withContext(Dispatchers.IO) {
        val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24L * 60L * 60L * 1000L
        runCatching { dao.purgeExpiredTrash(thirtyDaysAgo) }

        val existing = runCatching { dao.getAllDocumentsSnapshot() }.getOrDefault(emptyList())
        val existingByUri = existing.associateBy { it.uriString }
        val discovered = mutableListOf<Pair<String?, DocumentRecordEntity>>()

        // 1. Scan OneCraft app Documents directories + public external storage folders (Download, Documents, OneCraft, etc.)
        val publicRoot = runCatching { Environment.getExternalStorageDirectory() }.getOrNull()
        val candidateDirs = buildList {
            context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)?.let {
                add(File(it, "OneCraft"))
                add(it)
            }
            add(File(context.filesDir, "documents"))
            if (publicRoot != null && publicRoot.exists() && publicRoot.canRead()) {
                add(File(publicRoot, Environment.DIRECTORY_DOWNLOADS))
                add(File(publicRoot, "Downloads"))
                add(File(publicRoot, Environment.DIRECTORY_DOCUMENTS))
                add(File(publicRoot, "OneCraft"))
                add(File(publicRoot, "WhatsApp/Media/WhatsApp Documents"))
                add(File(publicRoot, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Documents"))
                add(File(publicRoot, "Telegram/Telegram Documents"))
            }
        }.distinctBy { runCatching { it.canonicalPath }.getOrDefault(it.absolutePath) }

        var fsCount = 0
        candidateDirs.forEach { dir ->
            if (dir.exists() && dir.canRead() && fsCount < MAX_SCAN_RESULTS) {
                runCatching {
                    dir.walkTopDown()
                        .maxDepth(5)
                        .onEnter { sub -> !sub.name.startsWith(".") && sub.name != "Android" || sub == dir }
                        .filter { it.isFile && it.canRead() && isSupportedExtension(it.extension) }
                        .forEach { file ->
                            if (fsCount >= MAX_SCAN_RESULTS) return@forEach
                            val canonical = runCatching { file.canonicalPath }.getOrNull() ?: file.absolutePath
                            val uriStr = Uri.fromFile(file).toString()
                            val ext = file.extension.lowercase(Locale.US)
                            val prev = existingByUri[uriStr]
                            discovered += canonical to DocumentRecordEntity(
                                uriString = uriStr,
                                displayName = file.name,
                                extension = ext,
                                category = categoryForExtension(ext),
                                mimeType = mimeForExtension(ext),
                                sizeBytes = file.length(),
                                modifiedAtMs = file.lastModified().takeIf { it > 0L } ?: System.currentTimeMillis(),
                                parentFolder = file.parentFile?.name ?: "OneCraft",
                                isFavorite = prev?.isFavorite ?: false,
                                isTrashed = prev?.isTrashed ?: false,
                                trashedAtMs = prev?.trashedAtMs ?: 0L,
                                lastOpenedAtMs = prev?.lastOpenedAtMs ?: 0L
                            )
                            fsCount++
                        }
                }
            }
        }

        // 2. Scan MediaStore.Files with SQL extension / MIME filter so unrelated media doesn't crowd out PDFs
        val filesCollection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Files.getContentUri("external")
        }
        queryMediaStoreCollection(
            collection = filesCollection,
            existingByUri = existingByUri,
            out = discovered
        )

        // 3. On Android 10+, explicitly query MediaStore.Downloads as well
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            queryMediaStoreCollection(
                collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL),
                existingByUri = existingByUri,
                out = discovered
            )
        }

        // 4. Scan user-picked SAF folders (OpenDocumentTree)
        getSafTreeUris().forEach { treeUri ->
            scanSafTreeUri(
                treeUri = treeUri,
                existingByUri = existingByUri,
                out = discovered
            )
        }

        // Merge with existing records that weren't re-scanned (e.g. direct SAF URIs) and deduplicate strictly
        val mergedWithPaths = mutableListOf<Pair<String?, DocumentRecordEntity>>()
        mergedWithPaths += discovered
        val discoveredUris = discovered.map { it.second.uriString }.toSet()
        existing.filter { it.uriString !in discoveredUris }.forEach { old ->
            val pathFromUri = if (old.uriString.startsWith("file://")) {
                Uri.parse(old.uriString).path?.let { runCatching { File(it).canonicalPath }.getOrNull() }
            } else null
            mergedWithPaths += pathFromUri to old
        }

        val deduped = deduplicateWithCanonicalPaths(mergedWithPaths)
        val keepUris = deduped.map { it.uriString }.toSet()

        // Remove stale duplicates from Room and upsert deduplicated set
        existing.filter { it.uriString !in keepUris }.forEach { duplicate ->
            runCatching { dao.deleteDocumentRecord(duplicate.uriString) }
        }
        deduped.forEach { record ->
            dao.upsertDocument(record)
        }
        deduped.size
    }

    private fun queryMediaStoreCollection(
        collection: Uri,
        existingByUri: Map<String, DocumentRecordEntity>,
        out: MutableList<Pair<String?, DocumentRecordEntity>>,
    ) {
        val projectionList = mutableListOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.DATA,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projectionList += MediaStore.MediaColumns.RELATIVE_PATH
        }
        val selectionParts = mutableListOf("${MediaStore.MediaColumns.MIME_TYPE} = ?")
        val selectionArgsList = mutableListOf("application/pdf")
        SUPPORTED_EXTENSIONS.forEach { ext ->
            selectionParts += "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
            selectionArgsList += "%.$ext"
        }
        val selection = selectionParts.joinToString(" OR ", prefix = "(", postfix = ")")
        val selectionArgs = selectionArgsList.toTypedArray()

        runCatching {
            context.contentResolver.query(
                collection,
                projectionList.toTypedArray(),
                selection,
                selectionArgs,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                val sizeCol = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                val modCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                val dataCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                val relCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                } else -1

                var matchCount = 0
                while (cursor.moveToNext() && matchCount < MAX_SCAN_RESULTS) {
                    val id = if (idCol >= 0) cursor.getLong(idCol) else continue
                    val rawPath = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                    val relPath = if (relCol >= 0) cursor.getString(relCol).orEmpty() else ""
                    val name = (if (nameCol >= 0) cursor.getString(nameCol) else null)
                        ?.takeIf { it.isNotBlank() }
                        ?: File(rawPath).name
                    val mime = (if (mimeCol >= 0) cursor.getString(mimeCol) else null).orEmpty()
                    val extFromName = name.substringAfterLast('.', "").lowercase(Locale.US)
                    val ext = if (extFromName.isNotBlank()) extFromName else if (mime.equals("application/pdf", true)) "pdf" else ""
                    if (!isSupportedExtension(ext)) continue

                    val canonical = rawPath.takeIf { it.isNotBlank() }?.let { path ->
                        runCatching { File(path).canonicalPath }.getOrDefault(path)
                    }
                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                    val modifiedSec = if (modCol >= 0) cursor.getLong(modCol) else 0L
                    val modifiedMs = if (modifiedSec > 0L) modifiedSec * 1000L else System.currentTimeMillis()
                    val resolvedMime = mime.takeIf { it.isNotBlank() } ?: mimeForExtension(ext)
                    val parentFolder = rawPath.takeIf { it.isNotBlank() }?.let { File(it).parentFile?.name }
                        ?: relPath.trimEnd('/').substringAfterLast('/').takeIf { it.isNotBlank() }
                        ?: "Documents"
                    val uriStr = Uri.withAppendedPath(collection, id.toString()).toString()
                    val prev = existingByUri[uriStr]

                    out += canonical to DocumentRecordEntity(
                        uriString = uriStr,
                        displayName = if (name.contains('.')) name else "$name.$ext",
                        extension = ext,
                        category = categoryForExtension(ext),
                        mimeType = resolvedMime,
                        sizeBytes = size,
                        modifiedAtMs = modifiedMs,
                        parentFolder = parentFolder,
                        isFavorite = prev?.isFavorite ?: false,
                        isTrashed = prev?.isTrashed ?: false,
                        trashedAtMs = prev?.trashedAtMs ?: 0L,
                        lastOpenedAtMs = prev?.lastOpenedAtMs ?: 0L
                    )
                    matchCount++
                }
            }
        }
        // Fallback: some Android 13-17 OEM MediaStore builds return 0 rows for DISPLAY_NAME LIKE queries
        if (out.none { it.second.extension == "pdf" }) {
            runCatching {
                context.contentResolver.query(
                    collection,
                    projectionList.toTypedArray(),
                    "${MediaStore.MediaColumns.MIME_TYPE} = ?",
                    arrayOf("application/pdf"),
                    "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
                    val nameCol = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                    val sizeCol = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                    val modCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                    val dataCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                    val relCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH) else -1
                    var fbCount = 0
                    while (cursor.moveToNext() && fbCount < MAX_SCAN_RESULTS) {
                        val id = if (idCol >= 0) cursor.getLong(idCol) else continue
                        val rawPath = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                        val relPath = if (relCol >= 0) cursor.getString(relCol).orEmpty() else ""
                        val name = (if (nameCol >= 0) cursor.getString(nameCol) else null)?.takeIf { it.isNotBlank() }
                            ?: File(rawPath).name.takeIf { it.isNotBlank() }
                            ?: "document_$id.pdf"
                        val canonical = rawPath.takeIf { it.isNotBlank() }?.let { runCatching { File(it).canonicalPath }.getOrDefault(it) }
                        val uriStr = Uri.withAppendedPath(collection, id.toString()).toString()
                        val prev = existingByUri[uriStr]
                        out += canonical to DocumentRecordEntity(
                            uriString = uriStr,
                            displayName = if (name.endsWith(".pdf", true)) name else "$name.pdf",
                            extension = "pdf",
                            category = DocCategory.PDF.key,
                            mimeType = "application/pdf",
                            sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L,
                            modifiedAtMs = (if (modCol >= 0) cursor.getLong(modCol) else 0L).let { if (it > 0L) it * 1000L else System.currentTimeMillis() },
                            parentFolder = rawPath.takeIf { it.isNotBlank() }?.let { File(it).parentFile?.name }
                                ?: relPath.trimEnd('/').substringAfterLast('/').takeIf { it.isNotBlank() } ?: "Documents",
                            isFavorite = prev?.isFavorite ?: false,
                            isTrashed = prev?.isTrashed ?: false,
                            trashedAtMs = prev?.trashedAtMs ?: 0L,
                            lastOpenedAtMs = prev?.lastOpenedAtMs ?: 0L
                        )
                        fbCount++
                    }
                }
            }
        }
    }

    private fun scanSafTreeUri(
        treeUri: Uri,
        existingByUri: Map<String, DocumentRecordEntity>,
        out: MutableList<Pair<String?, DocumentRecordEntity>>,
    ) {
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return
        val rootFolderName = rootDocId.substringAfterLast(':', rootDocId)
            .substringAfterLast('/')
            .ifBlank { "Folder" }

        fun walkDocumentTree(parentDocId: String, folderName: String, depth: Int) {
            if (depth > 4 || out.size >= MAX_SCAN_RESULTS) return
            val childrenUri = runCatching {
                DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            }.getOrNull() ?: return

            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            )
            runCatching {
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val modCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                    while (cursor.moveToNext() && out.size < MAX_SCAN_RESULTS) {
                        val docId = if (idCol >= 0) cursor.getString(idCol) else null
                        if (docId.isNullOrBlank()) continue
                        val name = (if (nameCol >= 0) cursor.getString(nameCol) else null).orEmpty()
                        val mime = (if (mimeCol >= 0) cursor.getString(mimeCol) else null).orEmpty()

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (!name.startsWith(".")) {
                                walkDocumentTree(docId, name.ifBlank { folderName }, depth + 1)
                            }
                            continue
                        }

                        val extFromName = name.substringAfterLast('.', "").lowercase(Locale.US)
                        val ext = if (extFromName.isNotBlank()) extFromName else if (mime.equals("application/pdf", true)) "pdf" else ""
                        if (!isSupportedExtension(ext)) continue

                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        val uriStr = docUri.toString()
                        val prev = existingByUri[uriStr]
                        val size = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                        val mod = if (modCol >= 0) cursor.getLong(modCol).takeIf { it > 0L } else null

                        out += null to DocumentRecordEntity(
                            uriString = uriStr,
                            displayName = name.ifBlank { "document.$ext" },
                            extension = ext,
                            category = categoryForExtension(ext),
                            mimeType = mime.ifBlank { mimeForExtension(ext) },
                            sizeBytes = size,
                            modifiedAtMs = mod ?: System.currentTimeMillis(),
                            parentFolder = folderName,
                            isFavorite = prev?.isFavorite ?: false,
                            isTrashed = prev?.isTrashed ?: false,
                            trashedAtMs = prev?.trashedAtMs ?: 0L,
                            lastOpenedAtMs = prev?.lastOpenedAtMs ?: 0L
                        )
                    }
                }
            }
        }

        walkDocumentTree(rootDocId, rootFolderName, 0)
    }

    suspend fun registerSavedDocument(uri: Uri, displayName: String) = withContext(Dispatchers.IO) {
        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
        val existingList = runCatching { dao.getAllDocumentsSnapshot() }.getOrDefault(emptyList())
        val sizeBytes = resolveUriSize(uri)
        val canonical = resolveCanonicalPath(uri)

        // Remove any prior duplicate record pointing to the same canonical path or same (displayName, sizeBytes)
        val normalizedName = displayName.trim().lowercase(Locale.US)
        existingList.filter { rec ->
            rec.uriString != uri.toString() && (
                (canonical != null && resolveCanonicalPath(Uri.parse(rec.uriString)) == canonical) ||
                    (rec.displayName.trim().lowercase(Locale.US) == normalizedName &&
                        (sizeBytes <= 0L || rec.sizeBytes <= 0L || rec.sizeBytes == sizeBytes))
                )
        }.forEach { dup ->
            runCatching { dao.deleteDocumentRecord(dup.uriString) }
        }

        val prev = existingList.firstOrNull { it.uriString == uri.toString() }
        val record = DocumentRecordEntity(
            uriString = uri.toString(),
            displayName = displayName,
            extension = ext,
            category = categoryForExtension(ext),
            mimeType = mimeForExtension(ext),
            sizeBytes = sizeBytes.takeIf { it > 0L } ?: prev?.sizeBytes ?: 0L,
            modifiedAtMs = System.currentTimeMillis(),
            parentFolder = canonical?.let { File(it).parentFile?.name } ?: prev?.parentFolder ?: "OneCraft",
            isFavorite = prev?.isFavorite ?: false,
            isTrashed = false,
            trashedAtMs = 0L,
            lastOpenedAtMs = System.currentTimeMillis()
        )
        dao.upsertDocument(record)
    }

    suspend fun toggleFavorite(uriString: String, currentlyFavorite: Boolean) {
        dao.setDocumentFavorite(uriString, !currentlyFavorite)
    }

    suspend fun moveToRecycleBin(uriStrings: List<String>) {
        val now = System.currentTimeMillis()
        uriStrings.forEach { dao.moveDocumentToTrash(it, now) }
    }

    suspend fun restoreFromRecycleBin(uriStrings: List<String>) {
        uriStrings.forEach { dao.restoreDocumentFromTrash(it) }
    }

    suspend fun deletePermanently(uriStrings: List<String>) = withContext(Dispatchers.IO) {
        uriStrings.forEach { uriStr ->
            dao.deleteDocumentRecord(uriStr)
            runCatching {
                val uri = Uri.parse(uriStr)
                if (uri.scheme == "file") {
                    uri.path?.let { File(it).delete() }
                } else {
                    context.contentResolver.delete(uri, null, null)
                }
            }
        }
    }

    suspend fun markOpened(uriString: String) {
        dao.markDocumentOpened(uriString, System.currentTimeMillis())
    }

    suspend fun renameDocument(doc: DocumentRecordEntity, rawNewName: String): Result<DocumentRecordEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val cleaned = rawNewName.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
            require(cleaned.isNotEmpty()) { "Filename cannot be empty" }
            val ext = doc.extension.lowercase(Locale.US)
            val finalName = if (ext.isNotBlank() && !cleaned.lowercase(Locale.US).endsWith(".$ext")) {
                "$cleaned.$ext"
            } else {
                cleaned
            }
            val uri = Uri.parse(doc.uriString)
            var finalUriString = doc.uriString
            if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                val srcFile = File(uri.path!!)
                val dstFile = File(srcFile.parentFile, finalName)
                if (srcFile.exists() && srcFile.absolutePath != dstFile.absolutePath) {
                    if (dstFile.exists()) error("A file named $finalName already exists")
                    if (!srcFile.renameTo(dstFile)) error("Unable to rename file on storage")
                    finalUriString = Uri.fromFile(dstFile).toString()
                }
            } else if (uri.scheme == "content") {
                runCatching {
                    val values = android.content.ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, finalName)
                    }
                    context.contentResolver.update(uri, values, null, null)
                }
            }
            val updated = doc.copy(
                uriString = finalUriString,
                displayName = finalName,
                modifiedAtMs = System.currentTimeMillis()
            )
            dao.replaceDocumentRecord(doc.uriString, updated)
            updated
        }
    }

    suspend fun ensureDefaultNoteWorkspace() {
        if (dao.countNotebooks() > 0) return
        val nbId = dao.insertNotebook(
            NoteNotebookEntity(title = "Personal Notebook", colorHex = 0xFF7C3AED)
        )
        val sec1 = dao.insertSection(
            NoteSectionEntity(notebookId = nbId, title = "Quick Notes", colorHex = 0xFF2563EB, sortOrder = 0)
        )
        val sec2 = dao.insertSection(
            NoteSectionEntity(notebookId = nbId, title = "Study & Math", colorHex = 0xFF10B981, sortOrder = 1)
        )
        dao.upsertNotePage(
            NotePageEntity(
                sectionId = sec1,
                title = "Welcome to NoteCraft",
                contentMarkdown = "Your offline OneNote workspace.\nWrite rich pages, draw ink sketches, record voice memos, add tags, lock private sections, and solve math like (12 * 4) + sqrt(144) =",
                tagsCsv = "IMPORTANT,TODO"
            )
        )
        dao.upsertNotePage(
            NotePageEntity(
                sectionId = sec2,
                title = "Math Scratchpad",
                contentMarkdown = "25 * 14 =\nsqrt(256) + 18 =",
                tagsCsv = "DEFINITION"
            )
        )
        dao.upsertStickyNote(
            NoteStickyEntity(
                title = "Quick Sticky",
                body = "100% offline sticky notes sync cleanly inside your local OneCraft vault.",
                colorHex = 0xFFFFF3C4
            )
        )
    }

    suspend fun createNotebook(title: String, colorHex: Long) {
        val nbId = dao.insertNotebook(NoteNotebookEntity(title = title.trim().ifBlank { "Notebook" }, colorHex = colorHex))
        dao.insertSection(NoteSectionEntity(notebookId = nbId, title = "General", colorHex = colorHex))
    }

    suspend fun createSection(notebookId: Long, title: String, colorHex: Long) {
        dao.insertSection(
            NoteSectionEntity(notebookId = notebookId, title = title.trim().ifBlank { "Section" }, colorHex = colorHex)
        )
    }

    suspend fun setSectionLock(sectionId: Long, locked: Boolean, pinHash: String) {
        dao.updateSectionLock(sectionId, locked, pinHash)
    }

    suspend fun saveNotePage(page: NotePageEntity) {
        dao.upsertNotePage(page.copy(updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun deleteNotePage(pageId: Long) {
        dao.deleteNotePage(pageId)
    }

    suspend fun saveStickyNote(sticky: NoteStickyEntity) {
        dao.upsertStickyNote(sticky.copy(updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun deleteStickyNote(stickyId: Long) {
        dao.deleteStickyNote(stickyId)
    }

    private fun resolveUriSize(uri: Uri): Long = runCatching {
        if (uri.scheme == "file") {
            return@runCatching uri.path?.let { File(it).length() } ?: 0L
        }
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.SIZE)
            if (idx >= 0 && c.moveToFirst()) c.getLong(idx) else 0L
        } ?: 0L
    }.getOrDefault(0L)

    private fun resolveCanonicalPath(uri: Uri): String? = runCatching {
        if (uri.scheme == "file") {
            return@runCatching uri.path?.let { File(it).canonicalPath }
        }
        if (uri.scheme == "content") {
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.Files.FileColumns.DATA),
                null,
                null,
                null
            )?.use { c ->
                val idx = c.getColumnIndex(MediaStore.Files.FileColumns.DATA)
                if (idx >= 0 && c.moveToFirst()) {
                    val path = c.getString(idx)
                    if (!path.isNullOrBlank()) return@runCatching File(path).canonicalPath
                }
            }
        }
        null
    }.getOrNull()

    companion object {
        private const val MAX_SCAN_RESULTS = 4000
        private const val PREFS_SAF_NAME = "onecraft_saf_prefs"
        private const val KEY_SAF_TREES = "pdf_tree_uris"
        private val SUPPORTED_EXTENSIONS = setOf(
            "pdf", "docx", "doc", "rtf", "xlsx", "xls", "csv", "tsv", "pptx", "ppt", "txt", "md", "lrc"
        )

        fun hasAllFilesAccess(): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()

        fun isSupportedExtension(ext: String): Boolean =
            ext.lowercase(Locale.US) in SUPPORTED_EXTENSIONS

        fun categoryForExtension(ext: String): String = when (ext.lowercase(Locale.US)) {
            "pdf" -> DocCategory.PDF.key
            "docx", "doc", "rtf" -> DocCategory.WORD.key
            "xlsx", "xls", "csv", "tsv" -> DocCategory.EXCEL.key
            "pptx", "ppt" -> DocCategory.PPT.key
            "txt", "md", "lrc" -> DocCategory.TXT.key
            else -> "OTHER"
        }

        fun mimeForExtension(ext: String): String = when (ext.lowercase(Locale.US)) {
            "pdf" -> "application/pdf"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "doc" -> "application/msword"
            "rtf" -> "application/rtf"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "xls" -> "application/vnd.ms-excel"
            "csv" -> "text/csv"
            "tsv" -> "text/tab-separated-values"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "ppt" -> "application/vnd.ms-powerpoint"
            "md" -> "text/markdown"
            else -> "text/plain"
        }

        /**
         * Pure Kotlin deduplicator: preserves the highest-priority / richest record per file by:
         * 1. Canonical path (for `file://` URIs)
         * 2. Normalized `(displayName.lowercase(), sizeBytes)` fallback for MediaStore / SAF duplicates.
         */
        fun deduplicateDocuments(items: List<DocumentRecordEntity>): List<DocumentRecordEntity> {
            val pairs = items.map { doc ->
                val canonical = if (doc.uriString.startsWith("file://")) {
                    doc.uriString.removePrefix("file://").let { raw ->
                        runCatching { File(raw).canonicalPath }.getOrDefault(raw)
                    }
                } else null
                canonical to doc
            }
            return deduplicateWithCanonicalPaths(pairs)
        }

        fun deduplicateWithCanonicalPaths(
            items: List<DocumentRecordEntity>,
            canonicalResolver: (String) -> String?
        ): List<DocumentRecordEntity> = deduplicateWithCanonicalPaths(items.map { canonicalResolver(it.uriString) to it })

        fun deduplicateWithCanonicalPaths(
            items: List<Pair<String?, DocumentRecordEntity>>
        ): List<DocumentRecordEntity> {
            val chosen = mutableListOf<Pair<String?, DocumentRecordEntity>>()
            val seenUris = HashSet<String>()
            val seenPaths = HashSet<String>()
            val seenNameSize = HashMap<String, Int>()

            // Prefer records with content:// URI or user-favorited/opened metadata first, or newest modified
            val sorted = items.sortedWith(
                compareByDescending<Pair<String?, DocumentRecordEntity>> { it.second.isFavorite }
                    .thenByDescending { it.second.lastOpenedAtMs }
                    .thenByDescending { it.second.modifiedAtMs }
                    .thenByDescending { it.second.sizeBytes }
            )

            for ((canonicalPath, doc) in sorted) {
                val uri = doc.uriString
                if (!seenUris.add(uri)) continue

                val normPath = canonicalPath?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotBlank() }
                if (normPath != null && !seenPaths.add(normPath)) continue

                val nameKey = "${doc.displayName.trim().lowercase(Locale.US)}|${doc.sizeBytes}"
                if (doc.sizeBytes > 0L) {
                    if (seenNameSize.containsKey(nameKey)) continue
                    seenNameSize[nameKey] = chosen.size
                } else {
                    val zeroKey = "${doc.displayName.trim().lowercase(Locale.US)}|0"
                    val anySizedMatch = chosen.any {
                        it.second.displayName.trim().lowercase(Locale.US) == doc.displayName.trim().lowercase(Locale.US)
                    }
                    if (anySizedMatch) continue
                    seenNameSize[zeroKey] = chosen.size
                }
                chosen += canonicalPath to doc
            }
            return chosen.map { it.second }.sortedByDescending { it.modifiedAtMs }
        }
    }
}
