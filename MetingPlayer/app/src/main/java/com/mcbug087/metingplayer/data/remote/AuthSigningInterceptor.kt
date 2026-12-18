package com.mcbug087.metingplayer.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/**
 * AUTH 开启时，仅 url/pic/lrc 需要附加 auth。这里按 URL 中的 server/type/id 计算签名，
 * 已存在 auth 参数时不重复追加。
 */
class AuthSigningInterceptor(private val configProvider: ApiConfigProvider) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val secret = configProvider.current().secret
        val url = request.url
        if (secret.isBlank() || url.queryParameter("auth") != null) {
            return chain.proceed(request)
        }
        val type = url.queryParameter("type") ?: return chain.proceed(request)
        if (type !in SIGNED_TYPES) return chain.proceed(request)
        val server = url.queryParameter("server") ?: return chain.proceed(request)
        val id = url.queryParameter("id") ?: return chain.proceed(request)
        val auth = MetingAuthSigner.sign(server, type, id, secret)
        val newUrl = url.newBuilder().addQueryParameter("auth", auth).build()
        return chain.proceed(request.newBuilder().url(newUrl).build())
    }

    private companion object {
        val SIGNED_TYPES = setOf("url", "pic", "lrc")
    }
}
