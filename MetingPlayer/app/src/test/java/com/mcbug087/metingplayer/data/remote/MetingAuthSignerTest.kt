package com.mcbug087.metingplayer.data.remote

import org.junit.Assert.assertEquals
import org.junit.Test

class MetingAuthSignerTest {
    @Test
    fun sign_matchesPhpHashHmacSha1() {
        // hmac.new(b"secret", b"neteaseurl123", hashlib.sha1).hexdigest()
        assertEquals(
            "f03b5f0ad2c5142820b2850ab6890b0ed695e0b4",
            MetingAuthSigner.sign("netease", "url", "123", "secret"),
        )
    }

    @Test
    fun sign_isStableForSameInput() {
        assertEquals(
            MetingAuthSigner.sign("tencent", "pic", "001abc", "k"),
            MetingAuthSigner.sign("tencent", "pic", "001abc", "k"),
        )
    }
}
