package com.mcbug087.metingplayer.data.player

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.mcbug087.metingplayer.domain.model.Song
import kotlinx.serialization.json.Json
import java.io.File

object SongCodec {
    const val EXTRA_SONG = "com.mcbug087.metingplayer.extra.SONG"
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(song: Song): String = json.encodeToString(Song.serializer(), song)

    fun decode(raw: String?): Song? {
        if (raw.isNullOrBlank()) return null
        return runCatching { json.decodeFromString(Song.serializer(), raw) }.getOrNull()
    }

    fun queueToJson(songs: List<Song>): String = json.encodeToString(
        kotlinx.serialization.builtins.ListSerializer(Song.serializer()),
        songs,
    )

    fun queueFromJson(raw: String?): List<Song> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(Song.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    fun fromMediaItem(item: MediaItem?): Song? =
        item?.mediaMetadata?.extras?.getString(EXTRA_SONG)?.let(::decode)

    fun toMediaItem(song: Song): MediaItem {
        val extras = Bundle().apply { putString(EXTRA_SONG, encode(song)) }
        val metadata = MediaMetadata.Builder()
            .setTitle(song.name)
            .setArtist(song.artistText)
            .setAlbumTitle(song.album)
            .apply {
                song.picEndpoint.takeIf { it.isNotBlank() }?.let { setArtworkUri(Uri.parse(it)) }
            }
            .setExtras(extras)
            .build()
        return MediaItem.Builder()
            .setMediaId(song.stableKey)
            .setUri(playbackUri(song))
            .setMediaMetadata(metadata)
            .build()
    }

    fun playbackUri(song: Song): String {
        val local = song.localPath
        if (!local.isNullOrBlank()) {
            val file = File(local)
            if (file.exists()) return Uri.fromFile(file).toString()
        }
        return song.urlEndpoint
    }
}
