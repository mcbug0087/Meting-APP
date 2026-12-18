package com.mcbug087.metingplayer.data.download

import android.content.Context
import android.media.MediaMetadataRetriever
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.mcbug087.metingplayer.data.local.DownloadTaskDao
import com.mcbug087.metingplayer.data.local.DownloadTaskEntity
import com.mcbug087.metingplayer.data.remote.ApiResult
import com.mcbug087.metingplayer.data.remote.ApiFailureException
import com.mcbug087.metingplayer.data.remote.MetingApi
import com.mcbug087.metingplayer.data.remote.NetworkErrorClassifier
import com.mcbug087.metingplayer.di.DownloadClient
import com.mcbug087.metingplayer.domain.model.DownloadStatus
import com.mcbug087.metingplayer.domain.model.ErrorKind
import com.mcbug087.metingplayer.domain.model.Platform
import com.mcbug087.metingplayer.domain.model.Song
import com.mcbug087.metingplayer.domain.util.DownloadFileName
import com.mcbug087.metingplayer.domain.util.QualityLadder
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

@HiltWorker
class DownloadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val dao: DownloadTaskDao,
    private val api: MetingApi,
    @DownloadClient private val client: OkHttpClient,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val key = inputData.getString(KEY_SONG) ?: return Result.failure()
        val entity = dao.find(key) ?: return Result.success()
        if (entity.status == DownloadStatus.COMPLETED.name || entity.status == DownloadStatus.CANCELED.name) {
            return Result.success()
        }
        dao.updateStatus(key, DownloadStatus.RUNNING.name, null, System.currentTimeMillis())
        val song = entity.toSong()
        return try {
            downloadAll(entity, song, dir())
            Result.success()
        } catch (cancel: CancellationException) {
            val canceled = withContext(NonCancellable) {
                dao.find(key)?.status == DownloadStatus.CANCELED.name
            }
            if (!canceled) {
                withContext(NonCancellable) {
                    dao.updateStatus(key, DownloadStatus.PAUSED.name, "下载已暂停", System.currentTimeMillis())
                }
            }
            throw cancel
        } catch (throwable: Throwable) {
            val error = NetworkErrorClassifier.fromThrowable(throwable)
            val canceled = dao.find(key)?.status == DownloadStatus.CANCELED.name
            if (canceled) {
                Result.success()
            } else {
                dao.updateStatus(key, DownloadStatus.FAILED.name, error.message, System.currentTimeMillis())
                val retryable = error.kind in setOf(ErrorKind.NETWORK, ErrorKind.OFFLINE, ErrorKind.TIMEOUT)
                if (retryable && runAttemptCount < MAX_RETRY) Result.retry() else Result.failure()
            }
        }
    }

    private suspend fun downloadAll(entity: DownloadTaskEntity, song: Song, dir: File) {
        dir.mkdirs()
        val key = entity.songKey

        val audioUrl = resolveAudioUrl(song, entity.br)
        val audioFile = File(dir, DownloadFileName.audioName(song))
        val audioPart = File(dir, DownloadFileName.partName(audioFile.name))
        downloadResumable(audioUrl, audioPart, key) { written, total ->
            val progress = if (total > 0) (written * 90 / total).toInt().coerceIn(0, 90) else 0
            dao.updateProgress(key, DownloadStatus.RUNNING.name, progress, written, total, null, System.currentTimeMillis())
        }
        if (!audioPart.renameTo(audioFile)) {
            audioPart.copyTo(audioFile, overwrite = true)
            audioPart.delete()
        }

        var coverPath: String? = null
        entity.picUrl?.takeIf { it.isNotBlank() }?.let { picUrl ->
            val target = File(dir, DownloadFileName.coverName(song))
            runCatching {
                downloadSimple(picUrl, target)
                coverPath = target.absolutePath
            }
        }

        var lyricPath: String? = null
        val lyric = api.fetchText(song.platform, "lrc", song.lyricId.ifBlank { song.urlId })
        if (lyric is ApiResult.Success) {
            val target = File(dir, DownloadFileName.lyricName(song))
            runCatching {
                target.writeText(lyric.data, Charsets.UTF_8)
                lyricPath = target.absolutePath
            }
        }

        val (album, duration) = readMetadata(audioFile)
        dao.updateFiles(
            key = key,
            status = DownloadStatus.COMPLETED.name,
            audioPath = audioFile.absolutePath,
            coverPath = coverPath,
            lyricPath = lyricPath,
            progress = 100,
            error = null,
            album = entity.album ?: album,
            durationMs = entity.durationMs ?: duration,
            now = System.currentTimeMillis(),
        )
    }

    private suspend fun resolveAudioUrl(song: Song, startBr: Int): String {
        var lastError: ApiFailureException? = null
        for (br in QualityLadder.fallbacks(startBr)) {
            when (val result = api.resolveAudioUrl(song.platform, song.urlId, br)) {
                is ApiResult.Success -> return result.data
                is ApiResult.Failure -> lastError = ApiFailureException(result.error)
            }
        }
        throw lastError ?: IOException("该歌曲暂无可用音源")
    }

    private suspend fun downloadResumable(
        url: String,
        part: File,
        key: String,
        onProgress: suspend (written: Long, total: Long) -> Unit,
    ) {
        var existing = if (part.exists()) part.length() else 0L
        val builder = Request.Builder().url(url).get()
        if (existing > 0) builder.header("Range", "bytes=$existing-")
        client.newCall(builder.build()).execute().use { response ->
            if (response.code == 416) {
                part.delete()
                throw IOException("断点已失效，请重试")
            }
            if (!response.isSuccessful) {
                throw ApiFailureException(NetworkErrorClassifier.fromHttpCode(response.code))
            }
            val append = response.code == 206
            if (!append) {
                existing = 0L
                part.delete()
            }
            val body = response.body ?: throw IOException("服务端返回空响应")
            val contentLength = body.contentLength()
            val total = if (contentLength > 0) existing + contentLength else 0L
            part.parentFile?.mkdirs()
            FileOutputStream(part, append).use { output ->
                val buffer = ByteArray(64 * 1024)
                var written = existing
                var lastUpdate = 0L
                while (true) {
                    val read = body.source().read(buffer)
                    if (read == -1) break
                    output.write(buffer, 0, read)
                    written += read
                    val now = System.currentTimeMillis()
                    if (now - lastUpdate >= PROGRESS_INTERVAL_MS) {
                        lastUpdate = now
                        onProgress(written, total)
                        if (dao.find(key)?.status == DownloadStatus.CANCELED.name) {
                            throw CancellationException("下载已取消")
                        }
                    }
                }
                output.flush()
            }
        }
    }

    private fun downloadSimple(url: String, target: File) {
        val part = File(target.parentFile, DownloadFileName.partName(target.name))
        client.newCall(Request.Builder().url(url).get().build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw ApiFailureException(NetworkErrorClassifier.fromHttpCode(response.code))
            }
            val body = response.body ?: throw IOException("空响应")
            part.parentFile?.mkdirs()
            part.outputStream().use { output -> body.byteStream().copyTo(output) }
        }
        if (!part.renameTo(target)) {
            part.copyTo(target, overwrite = true)
            part.delete()
        }
    }

    private fun readMetadata(file: File): Pair<String?, Long?> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
            album to duration
        } catch (t: Throwable) {
            null to null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun dir(): File = File(applicationContext.filesDir, DIR_NAME)

    private fun DownloadTaskEntity.toSong(): Song = Song(
        platform = Platform.fromApiValue(platform) ?: Platform.NETEASE,
        urlId = urlId,
        picId = urlId,
        lyricId = urlId,
        name = name,
        artists = artist.split("/").map { it.trim() }.filter { it.isNotEmpty() },
        urlEndpoint = "",
        picEndpoint = picUrl.orEmpty(),
        lyricEndpoint = "",
    )

    companion object {
        const val KEY_SONG = "songKey"
        private const val DIR_NAME = "downloads"
        private const val MAX_RETRY = 2
        private const val PROGRESS_INTERVAL_MS = 300L
    }
}
