package com.mcbug087.metingplayer.domain.model

data class LocalPlaylist(
    val id: Long,
    val name: String,
    val coverUrl: String?,
    val createdAt: Long,
    val songCount: Int,
)

data class PlaylistSongEntry(
    val entryId: Long,
    val playlistId: Long,
    val song: Song,
    val orderIndex: Int,
)

data class DownloadTaskInfo(
    val songKey: String,
    val platform: Platform,
    val urlId: String,
    val name: String,
    val artist: String,
    val picUrl: String?,
    val audioPath: String?,
    val coverPath: String?,
    val lyricPath: String?,
    val status: DownloadStatus,
    val progress: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val album: String?,
    val durationMs: Long?,
    val errorMessage: String?,
    val updatedAt: Long,
) {
    fun toSong(): Song = Song(
        platform = platform,
        urlId = urlId,
        picId = urlId,
        lyricId = urlId,
        name = name,
        artists = if (artist.isBlank()) emptyList() else artist.split("/"),
        urlEndpoint = "",
        picEndpoint = picUrl.orEmpty(),
        lyricEndpoint = "",
        album = album,
        durationMs = durationMs,
        localPath = audioPath,
    )
}

enum class DownloadStatus {
    QUEUED,
    RUNNING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELED,
}
