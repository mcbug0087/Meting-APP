package com.mcbug087.metingplayer.data.remote

import com.mcbug087.metingplayer.domain.model.Platform
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * 单一端点 URL 构造：GET {baseUrl}?server=&type=&id=...
 * 子链接（url/pic/lrc）只在请求带 br/cover 时透传，否则服务端使用默认值。
 */
object MetingUrlBuilder {
    fun normalizeBaseUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val withScheme = if (!trimmed.contains("://")) "http://$trimmed" else trimmed
        val uri = runCatching { URI(withScheme) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        if (uri.host.isNullOrBlank()) return null
        return withScheme.trimEnd('?', '&')
    }

    fun build(
        baseUrl: String,
        platform: Platform,
        type: String,
        id: String,
        page: Int? = null,
        limit: Int? = null,
        searchType: Int? = null,
        br: Int? = null,
        cover: Int? = null,
    ): String {
        val normalized = normalizeBaseUrl(baseUrl) ?: baseUrl.trim()
        val separator = if (normalized.contains('?')) '&' else '?'
        val builder = StringBuilder(normalized).append(separator)
        val params = buildList {
            add("server" to platform.apiValue)
            add("type" to type)
            add("id" to id)
            page?.let { add("page" to it.toString()) }
            limit?.let { add("limit" to it.toString()) }
            searchType?.let { add("search_type" to it.toString()) }
            br?.let { add("br" to it.toString()) }
            cover?.let { add("cover" to it.toString()) }
        }
        builder.append(params.joinToString("&") { (key, value) ->
            "$key=${URLEncoder.encode(value, StandardCharsets.UTF_8)}"
        })
        return builder.toString()
    }

    fun appendAuth(url: String, auth: String): String {
        val separator = if (url.contains('?')) '&' else '?'
        return "$url${separator}auth=${URLEncoder.encode(auth, StandardCharsets.UTF_8)}"
    }

    /** 从完整链接中读取查询参数，纯字符串实现，便于单元测试。 */
    fun queryParam(url: String, key: String): String? {
        val query = url.substringAfter('?', "").substringBefore('#')
        if (query.isEmpty()) return null
        return query.split('&')
            .mapNotNull { part ->
                val name = part.substringBefore('=', "")
                if (name != key) null else part.substringAfter('=', "")
            }
            .firstOrNull()
            ?.let { decode(it) }
    }

    private fun decode(value: String): String = runCatching {
        java.net.URLDecoder.decode(value, StandardCharsets.UTF_8)
    }.getOrDefault(value)
}
