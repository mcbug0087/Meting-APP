package com.mcbug087.metingplayer.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.mcbug087.metingplayer.domain.model.Platform
import com.mcbug087.metingplayer.domain.model.Song

@Entity(
    tableName = "search_history",
    indices = [Index(value = ["keyword", "platform"], unique = true)],
)
data class SearchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val keyword: String,
    val platform: String,
    val searchedAt: Long,
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val songKey: String,
    val platform: String,
    val urlId: String,
    val picId: String,
    val lyricId: String,
    val name: String,
    val artist: String,
    val urlEndpoint: String,
    val picEndpoint: String,
    val lyricEndpoint: String,
    val addedAt: Long,
)

@Entity(tableName = "play_history")
data class PlayHistoryEntity(
    @PrimaryKey val songKey: String,
    val platform: String,
    val urlId: String,
    val picId: String,
    val lyricId: String,
    val name: String,
    val artist: String,
    val urlEndpoint: String,
    val picEndpoint: String,
    val lyricEndpoint: String,
    val playedAt: Long,
    val playCount: Int,
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val coverUrl: String?,
    val createdAt: Long,
)

@Entity(
    tableName = "playlist_songs",
    indices = [Index("playlistId"), Index(value = ["playlistId", "songKey"], unique = true)],
)
data class PlaylistSongEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val songKey: String,
    val platform: String,
    val urlId: String,
    val picId: String,
    val lyricId: String,
    val name: String,
    val artist: String,
    val urlEndpoint: String,
    val picEndpoint: String,
    val lyricEndpoint: String,
    val orderIndex: Int,
    val addedAt: Long,
)

data class PlaylistWithCount(
    val id: Long,
    val name: String,
    val coverUrl: String?,
    val createdAt: Long,
    val songCount: Int,
)

@Entity(tableName = "download_tasks")
data class DownloadTaskEntity(
    @PrimaryKey val songKey: String,
    val platform: String,
    val urlId: String,
    val name: String,
    val artist: String,
    val picUrl: String?,
    val br: Int,
    val audioPath: String?,
    val coverPath: String?,
    val lyricPath: String?,
    val status: String,
    val progress: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val album: String? = null,
    val durationMs: Long? = null,
    val errorMessage: String?,
    val updatedAt: Long,
)

fun Song.toFavoriteEntity(addedAt: Long): FavoriteEntity = FavoriteEntity(
    songKey = stableKey,
    platform = platform.apiValue,
    urlId = urlId,
    picId = picId,
    lyricId = lyricId,
    name = name,
    artist = artistText,
    urlEndpoint = urlEndpoint,
    picEndpoint = picEndpoint,
    lyricEndpoint = lyricEndpoint,
    addedAt = addedAt,
)

fun Song.toHistoryEntity(playedAt: Long, playCount: Int): PlayHistoryEntity = PlayHistoryEntity(
    songKey = stableKey,
    platform = platform.apiValue,
    urlId = urlId,
    picId = picId,
    lyricId = lyricId,
    name = name,
    artist = artistText,
    urlEndpoint = urlEndpoint,
    picEndpoint = picEndpoint,
    lyricEndpoint = lyricEndpoint,
    playedAt = playedAt,
    playCount = playCount,
)

fun Song.toPlaylistSongEntity(playlistId: Long, orderIndex: Int, addedAt: Long): PlaylistSongEntity =
    PlaylistSongEntity(
        playlistId = playlistId,
        songKey = stableKey,
        platform = platform.apiValue,
        urlId = urlId,
        picId = picId,
        lyricId = lyricId,
        name = name,
        artist = artistText,
        urlEndpoint = urlEndpoint,
        picEndpoint = picEndpoint,
        lyricEndpoint = lyricEndpoint,
        orderIndex = orderIndex,
        addedAt = addedAt,
    )

private fun songOf(
    platform: String,
    urlId: String,
    picId: String,
    lyricId: String,
    name: String,
    artist: String,
    urlEndpoint: String,
    picEndpoint: String,
    lyricEndpoint: String,
): Song = Song(
    platform = Platform.fromApiValue(platform) ?: Platform.NETEASE,
    urlId = urlId,
    picId = picId,
    lyricId = lyricId,
    name = name,
    artists = artist.split("/").map { it.trim() }.filter { it.isNotEmpty() },
    urlEndpoint = urlEndpoint,
    picEndpoint = picEndpoint,
    lyricEndpoint = lyricEndpoint,
)

fun FavoriteEntity.toSong(): Song = songOf(
    platform, urlId, picId, lyricId, name, artist, urlEndpoint, picEndpoint, lyricEndpoint,
)

fun PlayHistoryEntity.toSong(): Song = songOf(
    platform, urlId, picId, lyricId, name, artist, urlEndpoint, picEndpoint, lyricEndpoint,
)

fun PlaylistSongEntity.toSong(): Song = songOf(
    platform, urlId, picId, lyricId, name, artist, urlEndpoint, picEndpoint, lyricEndpoint,
)
