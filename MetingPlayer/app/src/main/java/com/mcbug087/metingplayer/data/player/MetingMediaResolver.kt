package com.mcbug087.metingplayer.data.player

import android.net.Uri
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.ResolvingDataSource
import com.mcbug087.metingplayer.data.remote.ApiResult
import com.mcbug087.metingplayer.data.remote.MetingApi
import com.mcbug087.metingplayer.data.repository.DownloadRepository
import com.mcbug087.metingplayer.data.repository.SettingsRepository
import com.mcbug087.metingplayer.domain.model.Platform
import com.mcbug087.metingplayer.domain.util.QualityLadder
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 播放前把 Meting 的 type=url 链接解析为音频直链：
 * 已下载完成的歌曲优先使用本地文件；否则按 2000 -> 320 -> 192 -> 128 逐级降级。
 */
@Singleton
class MetingMediaResolver @Inject constructor(
    private val api: MetingApi,
    private val settingsRepository: SettingsRepository,
    private val downloadRepository: DownloadRepository,
) : ResolvingDataSource.Resolver {

    override fun resolveDataSpec(dataSpec: DataSpec): DataSpec {
        val uri = dataSpec.uri
        val scheme = uri.scheme ?: return dataSpec
        if (scheme != "http" && scheme != "https") return dataSpec
        if (uri.getQueryParameter("type") != "url") return dataSpec
        val server = uri.getQueryParameter("server") ?: return dataSpec
        val id = uri.getQueryParameter("id") ?: return dataSpec
        val platform = Platform.fromApiValue(server) ?: return dataSpec

        val localPath = runBlocking { downloadRepository.localAudioPath("$server:$id") }
        if (localPath != null) {
            return dataSpec.buildUpon().setUri(Uri.fromFile(File(localPath))).build()
        }

        val startBr = uri.getQueryParameter("br")?.toIntOrNull()
            ?: settingsRepository.settings.value.br

        var lastError: Throwable? = null
        for (br in QualityLadder.fallbacks(startBr)) {
            val resolved = runBlocking { api.resolveAudioUrl(platform, id, br) }
            when (resolved) {
                is ApiResult.Success -> {
                    val directUri = Uri.parse(resolved.data)
                    return dataSpec.buildUpon().setUri(directUri).build()
                }
                is ApiResult.Failure -> lastError = IOException(resolved.error.message)
            }
        }
        throw lastError ?: IOException("该歌曲暂无可用音源")
    }
}
