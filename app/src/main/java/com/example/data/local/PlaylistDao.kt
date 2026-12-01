package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    @Transaction
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylistsWithEntries(): Flow<List<PlaylistWithEntries>>

    @Transaction
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    suspend fun getAllPlaylistsWithEntriesOnce(): List<PlaylistWithEntries>

    @Query("SELECT * FROM playlists WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByNameIgnoreCase(name: String): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, description = :description WHERE id = :playlistId")
    suspend fun updatePlaylistDetails(playlistId: Long, name: String, description: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylistById(playlistId: Long)

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun getMaxPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlaylistTrack(entry: PlaylistTrackEntity): Long

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND entryId = :entryId")
    suspend fun deleteTrackFromPlaylist(playlistId: Long, entryId: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND entryId IN (:entryIds)")
    suspend fun deleteTracksFromPlaylist(playlistId: Long, entryIds: List<Long>)

    @Query("DELETE FROM playlist_tracks WHERE trackId IN (:trackIds)")
    suspend fun deleteTracksFromAllPlaylists(trackIds: List<String>)

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getEntriesOrdered(playlistId: Long): List<PlaylistTrackEntity>

    @Query("UPDATE playlist_tracks SET position = :position WHERE entryId = :entryId")
    suspend fun updateTrackPosition(entryId: Long, position: Int)

    @Transaction
    suspend fun reorderTrack(playlistId: Long, fromIndex: Int, toIndex: Int) {
        val list = getEntriesOrdered(playlistId).toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
        val moved = list.removeAt(fromIndex)
        list.add(toIndex, moved)
        list.forEachIndexed { idx, item ->
            if (item.position != idx) {
                updateTrackPosition(item.entryId, idx)
            }
        }
    }
}

@Dao
interface ImportedTrackDao {
    @Query("SELECT * FROM imported_tracks ORDER BY addedAt DESC")
    fun observeImportedTracks(): Flow<List<ImportedTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTracks(tracks: List<ImportedTrackEntity>)

    @Query("DELETE FROM imported_tracks WHERE uri = :uri")
    suspend fun deleteByUri(uri: String)

    @Query("DELETE FROM imported_tracks WHERE uri IN (:uris)")
    suspend fun deleteByUris(uris: List<String>)

    @Query("DELETE FROM imported_tracks WHERE folderName = :folderName")
    suspend fun deleteByFolderName(folderName: String)
}

@Dao
interface TrackStatsDao {
    @Query("SELECT * FROM track_stats")
    fun observeAllStats(): Flow<List<TrackStatsEntity>>

    @Query("SELECT * FROM track_stats")
    suspend fun getAllStatsOnce(): List<TrackStatsEntity>

    @Query("SELECT * FROM track_stats WHERE trackId = :trackId LIMIT 1")
    suspend fun getStatsForTrack(trackId: String): TrackStatsEntity?

    @Query("SELECT * FROM play_history ORDER BY playedAt DESC, id DESC")
    fun observePlayHistory(): Flow<List<PlayHistoryEntity>>

    @Query("SELECT * FROM play_history ORDER BY playedAt DESC, id DESC")
    suspend fun getPlayHistoryOnce(): List<PlayHistoryEntity>

    @Insert
    suspend fun insertPlayHistory(entry: PlayHistoryEntity)

    @Query("DELETE FROM play_history")
    suspend fun deleteAllPlayHistory()

    @Query("UPDATE track_stats SET playCount = 0, lastPlayedAt = 0")
    suspend fun clearPlayCounts()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stats: TrackStatsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(stats: List<TrackStatsEntity>)

    @Transaction
    suspend fun setFavorite(trackId: String, isFavorite: Boolean): Boolean {
        val existing = getStatsForTrack(trackId)
        upsert(
            TrackStatsEntity(
                trackId = trackId,
                isFavorite = isFavorite,
                playCount = existing?.playCount ?: 0,
                lastPlayedAt = existing?.lastPlayedAt ?: 0L
            )
        )
        return isFavorite
    }

    @Transaction
    suspend fun toggleFavorite(trackId: String): Boolean {
        val existing = getStatsForTrack(trackId)
        val nextFav = !(existing?.isFavorite ?: false)
        upsert(
            TrackStatsEntity(
                trackId = trackId,
                isFavorite = nextFav,
                playCount = existing?.playCount ?: 0,
                lastPlayedAt = existing?.lastPlayedAt ?: 0L
            )
        )
        return nextFav
    }

    @Transaction
    suspend fun recordPlay(trackId: String, timestampMs: Long = System.currentTimeMillis()) {
        val existing = getStatsForTrack(trackId)
        upsert(
            TrackStatsEntity(
                trackId = trackId,
                isFavorite = existing?.isFavorite ?: false,
                playCount = (existing?.playCount ?: 0) + 1,
                lastPlayedAt = timestampMs
            )
        )
        insertPlayHistory(PlayHistoryEntity(trackId = trackId, playedAt = timestampMs))
    }

    @Transaction
    suspend fun clearPlayHistory() {
        deleteAllPlayHistory()
        clearPlayCounts()
    }

    @Query("DELETE FROM track_stats WHERE trackId IN (:trackIds)")
    suspend fun deleteStatsForTracks(trackIds: List<String>)

    @Query("DELETE FROM play_history WHERE trackId IN (:trackIds)")
    suspend fun deleteHistoryForTracks(trackIds: List<String>)
}

@Dao
interface TrackTagOverrideDao {
    @Query("SELECT * FROM track_tag_overrides")
    fun observeAllOverrides(): Flow<List<TrackTagOverrideEntity>>

    @Query("SELECT * FROM track_tag_overrides")
    suspend fun getAllOverridesOnce(): List<TrackTagOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(override: TrackTagOverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(overrides: List<TrackTagOverrideEntity>)

    @Query("DELETE FROM track_tag_overrides WHERE trackId IN (:trackIds)")
    suspend fun deleteOverridesForTracks(trackIds: List<String>)
}

@Dao
interface ExcludedFolderDao {
    @Query("SELECT * FROM excluded_folders ORDER BY folderName ASC")
    fun observeExcludedFolders(): Flow<List<ExcludedFolderEntity>>

    @Query("SELECT * FROM excluded_folders ORDER BY folderName ASC")
    suspend fun getAllExcludedOnce(): List<ExcludedFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun excludeFolder(entity: ExcludedFolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun excludeFolders(entities: List<ExcludedFolderEntity>)

    @Query("DELETE FROM excluded_folders WHERE folderName = :folderName")
    suspend fun includeFolder(folderName: String)
}

@Dao
interface TrackLyricsDao {
    @Query("SELECT * FROM track_lyrics")
    suspend fun getAllLyricsOnce(): List<TrackLyricsEntity>

    @Query("SELECT * FROM track_lyrics WHERE trackId = :trackId LIMIT 1")
    suspend fun getLyricsForTrack(trackId: String): TrackLyricsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TrackLyricsEntity)

    @Query("UPDATE track_lyrics SET offsetMs = :offsetMs, updatedAt = :updatedAt WHERE trackId = :trackId")
    suspend fun updateOffset(
        trackId: String,
        offsetMs: Long,
        updatedAt: Long = System.currentTimeMillis()
    ): Int

    @Query("DELETE FROM track_lyrics WHERE trackId = :trackId")
    suspend fun deleteForTrack(trackId: String)

    @Query("DELETE FROM track_lyrics WHERE trackId IN (:trackIds)")
    suspend fun deleteLyricsForTracks(trackIds: List<String>)
}

@Dao
interface TrackLyricsTranslationDao {
    @Query("SELECT * FROM track_lyrics_translations WHERE trackId = :trackId LIMIT 1")
    suspend fun getTranslationForTrack(trackId: String): TrackLyricsTranslationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TrackLyricsTranslationEntity)

    @Query("DELETE FROM track_lyrics_translations WHERE trackId = :trackId")
    suspend fun deleteForTrack(trackId: String)

    @Query("DELETE FROM track_lyrics_translations WHERE trackId IN (:trackIds)")
    suspend fun deleteTranslationsForTracks(trackIds: List<String>)
}
