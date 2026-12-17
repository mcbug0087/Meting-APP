package com.mcbug087.metingplayer.data.remote

import com.mcbug087.metingplayer.di.NoRedirectClient
import com.mcbug087.metingplayer.domain.model.AppError
import com.mcbug087.metingplayer.domain.model.ConnectionInfo
import com.mcbug087.metingplayer.domain.model.ErrorKind
import com.mcbug087.metingplayer.domain.model.Platform
import com.mcbug087.metingplayer.domain.model.SearchPage
import com.mcbug087.metingplayer.domain.model.Song
import com.mcbug087.metingplayer.domain.model.UserSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 所有 Meting API 调用的唯一入口。只使用单一端点与固定 type，不自造字段。
 */
@Singleton
class MetingApi @Inject constructor(
    private val service: MetingService,
    @NoRedirectClient private val noRedirectClient: OkHttpClient,
    private val configProvider: ApiConfigProvider,
    private val json: Json,
) {
    suspend fun search(
        platform: Platform,
        keyword: String,
        page: Int = 1,
        limit: Int = 30,
        searchType: Int = 1,
    ): ApiResult<SearchPage> = request {
        val settings = settingsOrThrow()
        val url = MetingUrlBuilder.build(
            baseUrl = settings.baseUrl,
            platform = platform,
            type = "search",
            id = keyword,
            page = page,
            limit = limit,
            searchType = searchType,
            br = settings.br,
            cover = settings.cover,
        )
        val body = fetchBody(url)
        SearchPage(songs = parseSongs(body, platform, keyword), page = page)
    }

    suspend fun song(platform: Platform, id: String): ApiResult<Song> = request {
        val settings = settingsOrThrow()
        val url = MetingUrlBuilder.build(
            baseUrl = settings.baseUrl,
            platform = platform,
            type = "song",
            id = id,
            br = settings.br,
            cover = settings.cover,
        )
        val songs = parseSongs(fetchBody(url), platform, id)
        songs.firstOrNull() ?: throw ApiFailureException(
            AppError(ErrorKind.EMPTY_RESPONSE, "未获取到歌曲信息"),
        )
    }

    suspend fun playlist(platform: Platform, id: String): ApiResult<List<Song>> = request {
        val settings = settingsOrThrow()
        val url = MetingUrlBuilder.build(
            baseUrl = settings.baseUrl,
            platform = platform,
            type = "playlist",
            id = id,
            br = settings.br,
            cover = settings.cover,
        )
        parseSongs(fetchBody(url), platform, id)
    }

    suspend fun fetchText(
        platform: Platform,
        type: String,
        id: String,
        br: Int? = null,
        cover: Int? = null,
    ): ApiResult<String> = request {
        val settings = settingsOrThrow()
        val url = MetingUrlBuilder.build(
            baseUrl = settings.baseUrl,
            platform = platform,
            type = type,
            id = id,
            br = br ?: settings.br,
            cover = cover ?: settings.cover,
        )
        val body = fetchBody(url)
        if (body.isBlank()) {
            throw ApiFailureException(AppError(ErrorKind.EMPTY_RESPONSE, "服务端返回空内容"))
        }
        val trimmed = body.trim()
        if (trimmed.startsWith("{") && trimmed.contains("\"error\"")) {
            errorFromJson(trimmed)
        }
        body
    }

    /** 解析 url / pic 的 302 跳转；200 空 body 视为不可播放。 */
    suspend fun resolveRedirect(url: String): ApiResult<String> = request {
        withContext(Dispatchers.IO) {
            val request = Request.Builder().url(url).get().build()
            noRedirectClient.newCall(request).execute().use { response ->
                when (response.code) {
                    in 300..399 -> {
                        val location = response.header("Location")
                        if (location.isNullOrBlank()) {
                            throw ApiFailureException(
                                AppError(ErrorKind.NO_PLAYABLE_SOURCE, "音频地址无效（无跳转目标）"),
                            )
                        }
                        resolveLocation(url, location)
                    }
                    401, 403 -> throw ApiFailureException(
                        AppError(ErrorKind.AUTH_FAILED, "服务端拒绝访问（${response.code}），请检查 AUTH secret"),
                    )
                    200 -> {
                        val length = response.body?.contentLength() ?: -1L
                        if (length == 0L) {
                            throw ApiFailureException(
                                AppError(ErrorKind.NO_PLAYABLE_SOURCE, "该歌曲暂无可用音源（空响应）"),
                            )
                        }
                        url
                    }
                    else -> throw ApiFailureException(NetworkErrorClassifier.fromHttpCode(response.code))
                }
            }
        }
    }

    /** 按指定音质取音频直链。调用方负责降级顺序。 */
    suspend fun resolveAudioUrl(platform: Platform, id: String, br: Int): ApiResult<String> = request {
        val settings = settingsOrThrow()
        val apiUrl = MetingUrlBuilder.build(
            baseUrl = settings.baseUrl,
            platform = platform,
            type = "url",
            id = id,
            br = br,
        )
        val result = resolveRedirect(apiUrl)
        when (result) {
            is ApiResult.Success -> result.data
            is ApiResult.Failure -> throw ApiFailureException(result.error)
        }
    }

    suspend fun testConnection(baseUrl: String, secret: String): ApiResult<ConnectionInfo> = request {
        val normalized = MetingUrlBuilder.normalizeBaseUrl(baseUrl)
            ?: throw ApiFailureException(
                AppError(ErrorKind.INVALID_URL, "地址格式不正确，请填写 http(s):// 开头的完整地址"),
            )
        val url = MetingUrlBuilder.build(normalized, Platform.NETEASE, "search", "test", limit = 1)
        val startedAt = System.currentTimeMillis()
        withContext(Dispatchers.IO) {
            val request = Request.Builder().url(url).get().build()
            noRedirectClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.code == 401 || response.code == 403) {
                    throw ApiFailureException(
                        AppError(ErrorKind.AUTH_FAILED, "服务端拒绝访问（${response.code}），请检查 AUTH secret"),
                    )
                }
                if (!response.isSuccessful) {
                    throw ApiFailureException(NetworkErrorClassifier.fromHttpCode(response.code))
                }
                val trimmed = body.trim()
                if (trimmed.startsWith("{")) errorFromJson(trimmed)
                runCatching { json.decodeFromString<List<MetingSongDto>>(trimmed) }.getOrNull()
                    ?: throw ApiFailureException(
                        AppError(ErrorKind.PARSE_ERROR, "返回内容不是 Meting 接口格式，请确认地址"),
                    )
                ConnectionInfo(
                    elapsedMs = System.currentTimeMillis() - startedAt,
                    sampleUrl = url,
                )
            }
        }
    }

    private fun settingsOrThrow(): UserSettings {
        val settings = configProvider.current()
        if (settings.baseUrl.isBlank()) {
            throw ApiFailureException(AppError(ErrorKind.INVALID_URL, "尚未配置 API 地址，请先到设置页填写"))
        }
        if (settings.secret.isNotBlank() && settings.secret.length < 4) {
            throw ApiFailureException(AppError(ErrorKind.AUTH_FAILED, "AUTH secret 看起来不正确，请检查设置"))
        }
        return settings
    }

    private suspend fun fetchBody(url: String): String = withContext(Dispatchers.IO) {
        service.fetch(url).use { it.string() }
    }

    private fun parseSongs(body: String, platform: Platform, fallbackId: String): List<Song> {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) {
            throw ApiFailureException(AppError(ErrorKind.EMPTY_RESPONSE, "服务端返回空内容"))
        }
        if (trimmed.startsWith("{")) errorFromJson(trimmed)
        val dtos = try {
            json.decodeFromString<List<MetingSongDto>>(trimmed)
        } catch (t: Throwable) {
            throw ApiFailureException(
                AppError(ErrorKind.PARSE_ERROR, "返回内容无法解析，请确认 API 地址指向 Meting 接口", t),
            )
        }
        return dtos.map { it.toSong(platform, fallbackId) }
    }

    private fun errorFromJson(body: String): Nothing {
        val message = runCatching {
            json.parseToJsonElement(body).jsonObject["error"]?.jsonPrimitive?.contentOrNull
        }.getOrNull().orEmpty()
        throw ApiFailureException(NetworkErrorClassifier.fromBusinessError(message))
    }

    private fun MetingSongDto.toSong(platform: Platform, fallbackId: String): Song {
        val urlId = MetingUrlBuilder.queryParam(url, "id") ?: fallbackId
        val picId = MetingUrlBuilder.queryParam(pic, "id") ?: urlId
        val lyricId = MetingUrlBuilder.queryParam(lrc, "id") ?: urlId
        return Song(
            platform = platform,
            urlId = urlId,
            picId = picId,
            lyricId = lyricId,
            name = name.ifBlank { "未知歌曲" },
            artists = parseArtists(artist),
            urlEndpoint = url,
            picEndpoint = pic,
            lyricEndpoint = lrc,
        )
    }

    private fun parseArtists(raw: String): List<String> =
        raw.split("/").map { it.trim() }.filter { it.isNotEmpty() }

    private fun resolveLocation(baseUrl: String, location: String): String =
        runCatching { URI(baseUrl).resolve(location).toString() }.getOrDefault(location)

    private suspend fun <T> request(block: suspend () -> T): ApiResult<T> = try {
        ApiResult.Success(block())
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (throwable: Throwable) {
        ApiResult.Failure(NetworkErrorClassifier.fromThrowable(throwable))
    }
}

@Serializable
internal data class MetingSongDto(
    val name: String = "",
    val artist: String = "",
    val url: String = "",
    val pic: String = "",
    val lrc: String = "",
)
