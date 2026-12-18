package com.mcbug087.metingplayer.data.repository

import com.mcbug087.metingplayer.data.local.FavoriteDao
import com.mcbug087.metingplayer.data.local.PlayHistoryDao
import com.mcbug087.metingplayer.data.local.PlaylistDao
import com.mcbug087.metingplayer.data.local.PlaylistEntity
import com.mcbug087.metingplayer.data.local.PlaylistWithCount
import com.mcbug087.metingplayer.data.local.toFavoriteEntity
import com.mcbug087.metingplayer.data.local.toHistoryEntity
import com.mcbug087.metingplayer.data.local.toPlaylistSongEntity
import com.mcbug087.metingplayer.data.local.toSong
import com.mcbug087.metingplayer.domain.model.LocalPlaylist
import com.mcbug087.metingplayer.domain.model.PlaylistSongEntry
import com.mcbug087.metingplayer.domain.model.Song
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

data class ImportSummary(
    val favorites: Int,
    val playlists: Int,
    val songs: Int,
)

@Singleton
class LibraryRepository @Inject constructor(
    private val favoriteDao: FavoriteDao,
    private val historyDao: PlayHistoryDao,
    private val playlistDao: PlaylistDao,
    private val json: Json,
) {
    val favorites: Flow<List<Song>> = favoriteDao.observeAll().map { list -> list.map { it.toSong() } }

    val history: Flow<List<Song>> = historyDao.observeRecent(100).map { list -> list.map { it.toSong() } }

    val playlists: Flow<List<LocalPlaylist>> = playlistDao.observeAll().map { list ->
        list.map { it.toLocalPlaylist() }
    }

    fun observeIsFavorite(songKey: String): Flow<Boolean> =
        favoriteDao.observeCount(songKey).map { it > 0 }

    suspend fun isFavorite(song: Song): Boolean = favoriteDao.count(song.stableKey) > 0

    suspend fun toggleFavorite(song: Song): Boolean {
        val key = song.stableKey
        return if (favoriteDao.count(key) > 0) {
            favoriteDao.delete(key)
            false
        } else {
            favoriteDao.upsert(song.toFavoriteEntity(System.currentTimeMillis()))
            true
        }
    }

    suspend fun recordPlay(song: Song) {
        val existing = historyDao.find(song.stableKey)
        val count = (existing?.playCount ?: 0) + 1
        historyDao.upsert(song.toHistoryEntity(System.currentTimeMillis(), count))
    }

    suspend fun deleteHistory(song: Song) = historyDao.delete(song.stableKey)

    suspend fun clearHistory() = historyDao.clear()

    fun observePlaylistSongs(playlistId: Long): Flow<List<PlaylistSongEntry>> =
        playlistDao.observeSongs(playlistId).map { list ->
            list.map {
                PlaylistSongEntry(
                    entryId = it.id,
                    playlistId = it.playlistId,
                    song = it.toSong(),
                    orderIndex = it.orderIndex,
                )
            }
        }

    suspend fun getPlaylistSongs(playlistId: Long): List<Song> =
        playlistDao.getSongs(playlistId).map { it.toSong() }

    suspend fun createPlaylist(name: String, coverUrl: String? = null): Long =
        playlistDao.insert(
            PlaylistEntity(
                name = name.trim().ifBlank { "未命名歌单" },
                coverUrl = coverUrl,
                createdAt = System.currentTimeMillis(),
            ),
        )

    suspend fun renamePlaylist(id: Long, name: String) =
        playlistDao.rename(id, name.trim().ifBlank { "未命名歌单" })

    suspend fun deletePlaylist(id: Long) {
        playlistDao.clearSongs(id)
        playlistDao.delete(id)
    }

    /** 返回 false 表示歌已存在。 */
    suspend fun addToPlaylist(playlistId: Long, song: Song): Boolean {
        if (playlistDao.contains(playlistId, song.stableKey) > 0) return false
        val order = playlistDao.maxOrder(playlistId) + 1
        playlistDao.insertSong(song.toPlaylistSongEntity(playlistId, order, System.currentTimeMillis()))
        return true
    }

    /** 返回实际加入的数量（已存在的不重复加入）。 */
    suspend fun addAllToPlaylist(playlistId: Long, songs: List<Song>): Int {
        var added = 0
        var order = playlistDao.maxOrder(playlistId)
        songs.forEach { song ->
            if (playlistDao.contains(playlistId, song.stableKey) == 0) {
                order += 1
                playlistDao.insertSong(
                    song.toPlaylistSongEntity(playlistId, order, System.currentTimeMillis()),
                )
                added += 1
            }
        }
        return added
    }

    suspend fun removeFromPlaylist(entryId: Long) = playlistDao.deleteSong(entryId)

    suspend fun removeFromPlaylist(playlistId: Long, song: Song) =
        playlistDao.deleteSongByKey(playlistId, song.stableKey)

    suspend fun exportJson(): String {
        val favorites = favoriteDao.getAll().map { it.toSong().toSnapshot() }
        val playlists = playlistDao.getAll().map { entity ->
            PlaylistSnapshot(
                name = entity.name,
                coverUrl = entity.coverUrl,
                createdAt = entity.createdAt,
                songs = playlistDao.getSongs(entity.id).map { it.toSong().toSnapshot() },
            )
        }
        return json.encodeToString(
            LibraryBackup.serializer(),
            LibraryBackup(
                exportedAt = System.currentTimeMillis(),
                favorites = favorites,
                playlists = playlists,
            ),
        )
    }

    suspend fun importJson(raw: String): Result<ImportSummary> = runCatching {
        val backup = json.decodeFromString(LibraryBackup.serializer(), raw)
        var favoriteCount = 0
        backup.favorites.forEach { snapshot ->
            favoriteDao.upsert(snapshot.toSong().toFavoriteEntity(System.currentTimeMillis()))
            favoriteCount += 1
        }
        var songCount = 0
        backup.playlists.forEach { playlist ->
            val id = createPlaylist(playlist.name, playlist.coverUrl)
            playlist.songs.forEach { snapshot ->
                if (addToPlaylist(id, snapshot.toSong())) songCount += 1
            }
        }
        ImportSummary(
            favorites = favoriteCount,
            playlists = backup.playlists.size,
            songs = songCount,
        )
    }

    private fun PlaylistWithCount.toLocalPlaylist(): LocalPlaylist = LocalPlaylist(
        id = id,
        name = name,
        coverUrl = coverUrl,
        createdAt = createdAt,
        songCount = songCount,
    )
}

@Serializable
data class SongSnapshot(
    val platform: String,
    val urlId: String,
    val picId: String = "",
    val lyricId: String = "",
    val name: String,
    val artist: String = "",
    val urlEndpoint: String = "",
    val picEndpoint: String = "",
    val lyricEndpoint: String = "",
)

@Serializable
data class PlaylistSnapshot(
    val name: String,
    val coverUrl: String? = null,
    val createdAt: Long = 0,
    val songs: List<SongSnapshot> = emptyList(),
)

@Serializable
data class LibraryBackup(
    val version: Int = 1,
    val exportedAt: Long,
    val favorites: List<SongSnapshot> = emptyList(),
    val playlists: List<PlaylistSnapshot> = emptyList(),
)

private fun Song.toSnapshot(): SongSnapshot = SongSnapshot(
    platform = platform.apiValue,
    urlId = urlId,
    picId = picId,
    lyricId = lyricId,
    name = name,
    artist = artistText,
    urlEndpoint = urlEndpoint,
    picEndpoint = picEndpoint,
    lyricEndpoint = lyricEndpoint,
)

private fun SongSnapshot.toSong(): Song = Song(
    platform = com.mcbug087.metingplayer.domain.model.Platform.fromApiValue(platform)
        ?: com.mcbug087.metingplayer.domain.model.Platform.NETEASE,
    urlId = urlId,
    picId = picId,
    lyricId = lyricId,
    name = name,
    artists = artist.split("/").map { it.trim() }.filter { it.isNotEmpty() },
    urlEndpoint = urlEndpoint,
    picEndpoint = picEndpoint,
    lyricEndpoint = lyricEndpoint,
)
