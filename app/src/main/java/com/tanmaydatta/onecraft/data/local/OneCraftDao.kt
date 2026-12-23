package com.tanmaydatta.onecraft.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface OneCraftDao {

    @Query("SELECT * FROM track_records ORDER BY dateAdded DESC")
    fun observeAllTracks(): Flow<List<TrackRecordEntity>>

    @Query("SELECT * FROM track_records WHERE trackId = :trackId LIMIT 1")
    suspend fun getTrackById(trackId: String): TrackRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrack(track: TrackRecordEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTracksIfAbsent(tracks: List<TrackRecordEntity>)

    @Query("UPDATE track_records SET isLiked = :liked WHERE trackId = :trackId")
    suspend fun setLiked(trackId: String, liked: Boolean)

    @Query("UPDATE track_records SET playCount = playCount + 1, lastPlayedAt = :timestamp WHERE trackId = :trackId")
    suspend fun incrementPlayCount(trackId: String, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE track_records SET playCount = 0, lastPlayedAt = 0")
    suspend fun clearAllWatchHistory()

    @Query("UPDATE track_records SET source = :source, uriString = :uriString WHERE trackId = :trackId")
    suspend fun updateTrackSource(trackId: String, source: String, uriString: String)

    @Query(
        """
        UPDATE track_records SET
            title = :title,
            album = :album,
            artist = :artist,
            albumArtist = :albumArtist,
            composer = :composer,
            genre = :genre,
            lyricist = :lyricist,
            trackNumber = :trackNumber,
            discNumber = :discNumber,
            year = :year,
            comment = :comment,
            embeddedLyrics = :embeddedLyrics,
            artworkUriString = :artworkUriString,
            dateModified = :dateModified
        WHERE trackId = :trackId
        """
    )
    suspend fun updateTrackMetadata(
        trackId: String,
        title: String,
        album: String,
        artist: String,
        albumArtist: String,
        composer: String,
        genre: String,
        lyricist: String,
        trackNumber: String,
        discNumber: String,
        year: String,
        comment: String,
        embeddedLyrics: String,
        artworkUriString: String?,
        dateModified: Long
    )

    @Query("UPDATE track_records SET uriString = :uriString, dateModified = :dateModified WHERE trackId = :trackId")
    suspend fun updateTrackUri(trackId: String, uriString: String, dateModified: Long)

    @Query("UPDATE track_records SET embeddedLyrics = :lyrics WHERE trackId = :trackId")
    suspend fun updateTrackLyrics(trackId: String, lyrics: String)

    @Query("SELECT * FROM artist_artwork")
    fun observeArtistArtworks(): Flow<List<ArtistArtworkEntity>>

    @Query("SELECT * FROM artist_artwork WHERE artistKey = :artistKey LIMIT 1")
    suspend fun getArtistArtwork(artistKey: String): ArtistArtworkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertArtistArtwork(entity: ArtistArtworkEntity)

    @Query("DELETE FROM artist_artwork WHERE artistKey = :artistKey")
    suspend fun deleteArtistArtwork(artistKey: String)

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :newName WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, newName: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("SELECT * FROM playlist_tracks ORDER BY addedAt ASC")
    fun observePlaylistTrackRefs(): Flow<List<PlaylistTrackCrossRef>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTrackToPlaylist(ref: PlaylistTrackCrossRef)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTrackRefs(refs: List<PlaylistTrackCrossRef>)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun deletePlaylistTrackRefs(playlistId: Long)

    @Query("DELETE FROM track_records WHERE trackId = :trackId")
    suspend fun deleteTrackById(trackId: String)

    @Transaction
    suspend fun replacePlaylistTracks(playlistId: Long, refs: List<PlaylistTrackCrossRef>) {
        deletePlaylistTrackRefs(playlistId)
        if (refs.isNotEmpty()) {
            insertPlaylistTrackRefs(refs)
        }
    }

    @Query("SELECT * FROM conversion_jobs ORDER BY createdAt DESC")
    fun observeConversionJobs(): Flow<List<ConversionJobEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversionJob(job: ConversionJobEntity)

    @Query("DELETE FROM conversion_jobs WHERE id = :jobId")
    suspend fun deleteConversionJob(jobId: String)

    @Query("DELETE FROM conversion_jobs WHERE status IN ('COMPLETED', 'FAILED')")
    suspend fun deleteFinishedConversionJobs()

    @Query("DELETE FROM conversion_jobs")
    suspend fun clearConversionJobs()

    @Query("DELETE FROM track_records WHERE source = 'CURATED' OR trackId LIKE 'seed_%'")
    suspend fun deleteSeededTracks()

    @Query("DELETE FROM playlist_tracks WHERE trackId LIKE 'seed_%'")
    suspend fun deleteSeededPlaylistRefs()

    @Query("DELETE FROM playlists WHERE name IN ('Midnight Drive', 'Velvet & Chill', 'Late Night Mix')")
    suspend fun deleteSeededPlaylists()

    @Query("SELECT * FROM smart_metadata_cache")
    fun observeAllSmartMetadata(): Flow<List<SmartMetadataCacheEntity>>

    @Query("SELECT * FROM smart_metadata_cache WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getSmartMetadata(cacheKey: String): SmartMetadataCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSmartMetadata(entry: SmartMetadataCacheEntity)

    @Query("DELETE FROM smart_metadata_cache WHERE cacheKey = :cacheKey")
    suspend fun deleteSmartMetadata(cacheKey: String)

    @Query("UPDATE track_records SET artworkUriString = :artworkUriString, dateModified = :dateModified WHERE trackId = :trackId")
    suspend fun updateTrackArtwork(trackId: String, artworkUriString: String?, dateModified: Long = System.currentTimeMillis())

    // --- Offline Document Craft Hub & Recycle Bin ---

    @Query("SELECT * FROM document_records WHERE isTrashed = 0 ORDER BY modifiedAtMs DESC")
    fun observeActiveDocuments(): Flow<List<DocumentRecordEntity>>

    @Query("SELECT * FROM document_records WHERE isTrashed = 1 ORDER BY trashedAtMs DESC")
    fun observeTrashedDocuments(): Flow<List<DocumentRecordEntity>>

    @Query("SELECT * FROM document_records WHERE uriString = :uriString LIMIT 1")
    suspend fun getDocumentByUri(uriString: String): DocumentRecordEntity?

    @Query("SELECT * FROM document_records")
    suspend fun getAllDocumentsSnapshot(): List<DocumentRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDocument(doc: DocumentRecordEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDocumentsIfAbsent(docs: List<DocumentRecordEntity>)

    @Query("UPDATE document_records SET isFavorite = :favorite WHERE uriString = :uriString")
    suspend fun setDocumentFavorite(uriString: String, favorite: Boolean)

    @Query("UPDATE document_records SET isTrashed = 1, trashedAtMs = :trashedAtMs WHERE uriString = :uriString")
    suspend fun moveDocumentToTrash(uriString: String, trashedAtMs: Long = System.currentTimeMillis())

    @Query("UPDATE document_records SET isTrashed = 0, trashedAtMs = 0 WHERE uriString = :uriString")
    suspend fun restoreDocumentFromTrash(uriString: String)

    @Query("UPDATE document_records SET lastOpenedAtMs = :openedAtMs WHERE uriString = :uriString")
    suspend fun markDocumentOpened(uriString: String, openedAtMs: Long = System.currentTimeMillis())

    @Query("DELETE FROM document_records WHERE uriString = :uriString")
    suspend fun deleteDocumentRecord(uriString: String)

    @Transaction
    suspend fun replaceDocumentRecord(oldUriString: String, updated: DocumentRecordEntity) {
        if (oldUriString != updated.uriString) {
            deleteDocumentRecord(oldUriString)
        }
        upsertDocument(updated)
    }

    @Query("DELETE FROM document_records WHERE isTrashed = 1 AND trashedAtMs > 0 AND trashedAtMs < :cutoffMs")
    suspend fun purgeExpiredTrash(cutoffMs: Long)

    // --- NoteCraft (Offline Microsoft OneNote) ---

    @Query("SELECT * FROM note_notebooks ORDER BY updatedAtMs DESC")
    fun observeNotebooks(): Flow<List<NoteNotebookEntity>>

    @Query("SELECT COUNT(*) FROM note_notebooks")
    suspend fun countNotebooks(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotebook(notebook: NoteNotebookEntity): Long

    @Query("DELETE FROM note_notebooks WHERE id = :notebookId")
    suspend fun deleteNotebook(notebookId: Long)

    @Query("SELECT * FROM note_sections ORDER BY sortOrder ASC, id ASC")
    fun observeAllSections(): Flow<List<NoteSectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSection(section: NoteSectionEntity): Long

    @Query("UPDATE note_sections SET isLocked = :locked, pinHash = :pinHash WHERE id = :sectionId")
    suspend fun updateSectionLock(sectionId: Long, locked: Boolean, pinHash: String)

    @Query("DELETE FROM note_sections WHERE id = :sectionId")
    suspend fun deleteSection(sectionId: Long)

    @Query("SELECT * FROM note_pages ORDER BY updatedAtMs DESC")
    fun observeAllNotePages(): Flow<List<NotePageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotePage(page: NotePageEntity): Long

    @Query("DELETE FROM note_pages WHERE id = :pageId")
    suspend fun deleteNotePage(pageId: Long)

    @Query("SELECT * FROM note_stickies ORDER BY updatedAtMs DESC")
    fun observeStickyNotes(): Flow<List<NoteStickyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStickyNote(sticky: NoteStickyEntity): Long

    @Query("DELETE FROM note_stickies WHERE id = :stickyId")
    suspend fun deleteStickyNote(stickyId: Long)
}
