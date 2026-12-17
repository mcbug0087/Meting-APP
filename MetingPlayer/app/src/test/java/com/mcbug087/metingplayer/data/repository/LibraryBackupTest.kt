package com.mcbug087.metingplayer.data.repository

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryBackupTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun backup_roundTrip() {
        val backup = LibraryBackup(
            exportedAt = 1_700_000_000_000,
            favorites = listOf(
                SongSnapshot(
                    platform = "netease",
                    urlId = "123",
                    picId = "123",
                    lyricId = "123",
                    name = "测试歌曲",
                    artist = "歌手A/歌手B",
                    urlEndpoint = "https://a.com/?type=url&id=123",
                    picEndpoint = "https://a.com/?type=pic&id=123",
                    lyricEndpoint = "https://a.com/?type=lrc&id=123",
                ),
            ),
            playlists = listOf(
                PlaylistSnapshot(
                    name = "我的歌单",
                    createdAt = 1_700_000_000_000,
                    songs = listOf(
                        SongSnapshot(platform = "tencent", urlId = "001abc", name = "QQ歌曲"),
                    ),
                ),
            ),
        )

        val encoded = json.encodeToString(LibraryBackup.serializer(), backup)
        val decoded = json.decodeFromString(LibraryBackup.serializer(), encoded)

        assertEquals(backup, decoded)
        assertEquals("歌手A/歌手B", decoded.favorites.first().artist)
        assertEquals(1, decoded.playlists.size)
        assertTrue(encoded.contains("version"))
    }

    @Test
    fun backup_toleratesMissingOptionalFields() {
        val decoded = json.decodeFromString(
            LibraryBackup.serializer(),
            """{"exportedAt":1,"favorites":[{"platform":"netease","urlId":"1","name":"歌"}]}""",
        )
        assertEquals(1, decoded.favorites.size)
        assertEquals("", decoded.favorites.first().artist)
        assertTrue(decoded.playlists.isEmpty())
    }
}
