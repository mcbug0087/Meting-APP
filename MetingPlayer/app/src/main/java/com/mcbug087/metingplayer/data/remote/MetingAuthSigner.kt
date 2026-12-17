package com.mcbug087.metingplayer.data.remote

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** 与服务端一致：HMAC_SHA1(server + type + id, secret) 小写十六进制。 */
object MetingAuthSigner {
    fun sign(server: String, type: String, id: String, secret: String): String {
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA1"))
        val digest = mac.doFinal((server + type + id).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
