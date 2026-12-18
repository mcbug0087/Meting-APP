package com.mcbug087.metingplayer.domain.util

import com.mcbug087.metingplayer.domain.model.Platform
import com.mcbug087.metingplayer.domain.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistIdExtractorTest {
    @Test
    fun neteaseLink() {
        val parsed = PlaylistIdExtractor.extract("https://music.163.com/#/playlist?id=24381616")
        assertEquals("24381616", parsed?.id)
        assertEquals(Platform.NETEASE, parsed?.platform)
    }

    @Test
    fun neteasePathLink() {
        val parsed = PlaylistIdExtractor.extract("https://music.163.com/playlist/123456789")
        assertEquals("123456789", parsed?.id)
        assertEquals(Platform.NETEASE, parsed?.platform)
    }

    @Test
    fun tencentLink() {
        val parsed = PlaylistIdExtractor.extract("https://y.qq.com/n/ryqq/playlist/7788990011")
        assertEquals("7788990011", parsed?.id)
        assertEquals(Platform.TENCENT, parsed?.platform)
    }

    @Test
    fun kugouLink() {
        val parsed = PlaylistIdExtractor.extract("https://www.kugou.com/yy/special/single/5263576.html")
        assertEquals("5263576", parsed?.id)
        assertEquals(Platform.KUGOU, parsed?.platform)
    }

    @Test
    fun kuwoLink() {
        val parsed = PlaylistIdExtractor.extract("https://www.kuwo.cn/playlist_detail/1234567")
        assertEquals("1234567", parsed?.id)
        assertEquals(Platform.KUWO, parsed?.platform)
    }

    @Test
    fun baiduLink() {
        val parsed = PlaylistIdExtractor.extract("https://music.taihe.com/songlist/5665445")
        assertEquals("5665445", parsed?.id)
        assertEquals(Platform.BAIDU, parsed?.platform)
    }

    @Test
    fun xiamiLink() {
        val parsed = PlaylistIdExtractor.extract("https://www.xiami.com/collect/1000123")
        assertEquals("1000123", parsed?.id)
        assertEquals(Platform.XIAMI, parsed?.platform)
    }

    @Test
    fun bareNumericId() {
        val parsed = PlaylistIdExtractor.extract(" 24381616 ")
        assertEquals("24381616", parsed?.id)
        assertNull(parsed?.platform)
    }

    @Test
    fun invalidInput() {
        assertNull(PlaylistIdExtractor.extract("not a playlist"))
        assertNull(PlaylistIdExtractor.extract(""))
        assertNull(PlaylistIdExtractor.extract(null))
    }
}

class DownloadFileNameTest {
    private fun song(name: String) = Song(
        platform = Platform.NETEASE,
        urlId = "123",
        picId = "123",
        lyricId = "123",
        name = name,
        artists = listOf("歌手"),
        urlEndpoint = "",
        picEndpoint = "",
        lyricEndpoint = "",
    )

    @Test
    fun sanitize_removesIllegalCharacters() {
        assertEquals("a_b_c", DownloadFileName.sanitize("a/b:c"))
        assertEquals("unknown", DownloadFileName.sanitize("   "))
    }

    @Test
    fun audioName_containsPlatformAndId() {
        val name = DownloadFileName.audioName(song("歌 名"))
        assertTrue(name.startsWith("netease_123_"))
        assertTrue(name.endsWith(".audio"))
        assertTrue(!name.contains(" "))
    }

    @Test
    fun partName_appendsSuffix() {
        assertEquals("a.audio.part", DownloadFileName.partName("a.audio"))
    }
}
