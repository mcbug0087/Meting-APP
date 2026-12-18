package com.mcbug087.metingplayer.domain.util

import com.mcbug087.metingplayer.data.remote.MetingUrlBuilder
import com.mcbug087.metingplayer.domain.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MetingUrlBuilderTest {
    @Test
    fun normalize_addsHttpScheme() {
        assertEquals("http://example.com/api.php", MetingUrlBuilder.normalizeBaseUrl("example.com/api.php"))
    }

    @Test
    fun normalize_trimsTrailingSeparator() {
        assertEquals("https://a.com/api.php", MetingUrlBuilder.normalizeBaseUrl("https://a.com/api.php?&"))
    }

    @Test
    fun normalize_rejectsUnsupportedScheme() {
        assertNull(MetingUrlBuilder.normalizeBaseUrl("ftp://example.com/api.php"))
        assertNull(MetingUrlBuilder.normalizeBaseUrl("   "))
    }

    @Test
    fun build_containsRequiredParamsInOrder() {
        val url = MetingUrlBuilder.build(
            baseUrl = "https://a.com/api.php",
            platform = Platform.NETEASE,
            type = "search",
            id = "周杰伦",
            page = 1,
            limit = 30,
            searchType = 1,
        )
        assertTrue(url.startsWith("https://a.com/api.php?server=netease&type=search&id="))
        assertTrue(url.contains("&page=1&limit=30&search_type=1"))
        assertTrue(url.contains("id=%E5%91%A8%E6%9D%B0%E4%BC%A6"))
    }

    @Test
    fun build_keepsExistingQueryString() {
        val url = MetingUrlBuilder.build(
            baseUrl = "https://a.com/api.php?token=abc",
            platform = Platform.TENCENT,
            type = "song",
            id = "001abc",
        )
        assertTrue(url.contains("?token=abc&server=tencent&type=song&id=001abc"))
    }

    @Test
    fun build_brAndCoverOnlyWhenProvided() {
        val without = MetingUrlBuilder.build("https://a.com/", Platform.NETEASE, "song", "1")
        assertTrue(!without.contains("br="))
        assertTrue(!without.contains("cover="))

        val with = MetingUrlBuilder.build(
            "https://a.com/",
            Platform.NETEASE,
            "song",
            "1",
            br = 320,
            cover = 300,
        )
        assertTrue(with.contains("br=320"))
        assertTrue(with.contains("cover=300"))
    }

    @Test
    fun queryParam_decodesValue() {
        assertEquals(
            "周杰伦",
            MetingUrlBuilder.queryParam("https://a.com/api.php?type=song&id=%E5%91%A8%E6%9D%B0%E4%BC%A6", "id"),
        )
        assertNull(MetingUrlBuilder.queryParam("https://a.com/api.php?type=song", "id"))
    }

    @Test
    fun appendAuth_addsParameter() {
        val signed = MetingUrlBuilder.appendAuth("https://a.com/?type=url&id=1", "abc123")
        assertTrue(signed.endsWith("&auth=abc123"))
    }
}
