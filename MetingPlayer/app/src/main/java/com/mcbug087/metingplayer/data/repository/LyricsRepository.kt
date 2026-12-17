package com.mcbug087.metingplayer.data.repository

import com.mcbug087.metingplayer.data.remote.ApiResult
import com.mcbug087.metingplayer.data.remote.MetingApi
import com.mcbug087.metingplayer.domain.model.Song
import com.mcbug087.metingplayer.domain.util.LrcDocument
import com.mcbug087.metingplayer.domain.util.LrcParser
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LyricsRepository @Inject constructor(
    private val api: MetingApi,
) {
    private val cache = ConcurrentHashMap<String, LrcDocument>()

    suspend fun load(song: Song): ApiResult<LrcDocument> {
        cache[song.stableKey]?.let { return ApiResult.Success(it) }
        val id = song.lyricId.ifBlank { song.urlId }
        return when (val result = api.fetchText(song.platform, "lrc", id)) {
            is ApiResult.Success -> {
                val document = LrcParser.parse(result.data)
                cache[song.stableKey] = document
                ApiResult.Success(document)
            }
            is ApiResult.Failure -> result
        }
    }
}
