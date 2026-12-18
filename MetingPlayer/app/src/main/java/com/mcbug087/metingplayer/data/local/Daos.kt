package com.mcbug087.metingplayer.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT :limit")
    fun observe(limit: Int = 30): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE keyword = :keyword AND platform = :platform")
    suspend fun delete(keyword: String, platform: String)

    @Query("DELETE FROM search_history")
    suspend fun clear()

    @Query("DELETE FROM search_history WHERE id NOT IN (SELECT id FROM search_history ORDER BY searchedAt DESC LIMIT :keep)")
    suspend fun trim(keep: Int)
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE songKey = :key")
    suspend fun delete(key: String)

    @Query("SELECT COUNT(*) FROM favorites WHERE songKey = :key")
    suspend fun count(key: String): Int

    @Query("SELECT COUNT(*) FROM favorites WHERE songKey = :key")
    fun observeCount(key: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM favorites")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    suspend fun getAll(): List<FavoriteEntity>

    @Query("DELETE FROM favorites")
    suspend fun clear()
}

@Dao
interface PlayHistoryDao {
    @Query("SELECT * FROM play_history ORDER BY playedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 100): Flow<List<PlayHistoryEntity>>

    @Query("SELECT * FROM play_history ORDER BY playedAt DESC")
    suspend fun getAll(): List<PlayHistoryEntity>

    @Query("SELECT * FROM play_history WHERE songKey = :key")
    suspend fun find(key: String): PlayHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PlayHistoryEntity)

    @Query("DELETE FROM play_history WHERE songKey = :key")
    suspend fun delete(key: String)

    @Query("DELETE FROM play_history")
    suspend fun clear()
}

@Dao
interface PlaylistDao {
    @Query(
        "SELECT p.*, (SELECT COUNT(*) FROM playlist_songs s WHERE s.playlistId = p.id) AS songCount " +
            "FROM playlists p ORDER BY p.createdAt DESC",
    )
    fun observeAll(): Flow<List<PlaylistWithCount>>

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    suspend fun getAll(): List<PlaylistEntity>

    @Insert
    suspend fun insert(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM playlist_songs WHERE playlistId = :playlistId ORDER BY orderIndex ASC")
    fun observeSongs(playlistId: Long): Flow<List<PlaylistSongEntity>>

    @Query("SELECT * FROM playlist_songs WHERE playlistId = :playlistId ORDER BY orderIndex ASC")
    suspend fun getSongs(playlistId: Long): List<PlaylistSongEntity>

    @Query("SELECT COALESCE(MAX(orderIndex), 0) FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun maxOrder(playlistId: Long): Int

    @Query("SELECT COUNT(*) FROM playlist_songs WHERE playlistId = :playlistId AND songKey = :songKey")
    suspend fun contains(playlistId: Long, songKey: String): Int

    @Insert
    suspend fun insertSong(song: PlaylistSongEntity)

    @Query("DELETE FROM playlist_songs WHERE id = :entryId")
    suspend fun deleteSong(entryId: Long)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songKey = :songKey")
    suspend fun deleteSongByKey(playlistId: Long, songKey: String)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun clearSongs(playlistId: Long)
}

@Dao
interface DownloadTaskDao {
    @Query("SELECT * FROM download_tasks ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<DownloadTaskEntity>>

    @Query("SELECT * FROM download_tasks WHERE songKey = :key")
    suspend fun find(key: String): DownloadTaskEntity?

    @Query("SELECT * FROM download_tasks ORDER BY updatedAt DESC")
    suspend fun getAll(): List<DownloadTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadTaskEntity)

    @Query(
        "UPDATE download_tasks SET status = :status, progress = :progress, downloadedBytes = :bytes, " +
            "totalBytes = :total, errorMessage = :error, updatedAt = :now WHERE songKey = :key",
    )
    suspend fun updateProgress(
        key: String,
        status: String,
        progress: Int,
        bytes: Long,
        total: Long,
        error: String?,
        now: Long,
    )

    @Query(
        "UPDATE download_tasks SET status = :status, audioPath = :audioPath, coverPath = :coverPath, " +
            "lyricPath = :lyricPath, progress = :progress, errorMessage = :error, album = :album, " +
            "durationMs = :durationMs, updatedAt = :now WHERE songKey = :key",
    )
    suspend fun updateFiles(
        key: String,
        status: String,
        audioPath: String?,
        coverPath: String?,
        lyricPath: String?,
        progress: Int,
        error: String?,
        album: String?,
        durationMs: Long?,
        now: Long,
    )

    @Query("UPDATE download_tasks SET status = :status, errorMessage = :error, updatedAt = :now WHERE songKey = :key")
    suspend fun updateStatus(key: String, status: String, error: String?, now: Long)

    @Query("DELETE FROM download_tasks WHERE songKey = :key")
    suspend fun delete(key: String)

    @Query("DELETE FROM download_tasks")
    suspend fun clearAll()
}
