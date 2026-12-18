package com.mcbug087.metingplayer.data.repository

import android.content.Context
import com.mcbug087.metingplayer.data.download.DownloadScheduler
import com.mcbug087.metingplayer.data.local.DownloadTaskDao
import com.mcbug087.metingplayer.data.local.DownloadTaskEntity
import com.mcbug087.metingplayer.domain.model.DownloadStatus
import com.mcbug087.metingplayer.domain.model.DownloadTaskInfo
import com.mcbug087.metingplayer.domain.model.Platform
import com.mcbug087.metingplayer.domain.model.Song
import com.mcbug087.metingplayer.domain.util.DownloadFileName
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DownloadRepository @Inject constructor(
    private val dao: DownloadTaskDao,
    private val scheduler: DownloadScheduler,
    private val settingsRepository: SettingsRepository,
    @ApplicationContext private val context: Context,
) {
    val tasks: Flow<List<DownloadTaskInfo>> =
        dao.observeAll().map { list -> list.map { it.toInfo() } }

    val completedSongs: Flow<List<Song>> = dao.observeAll().map { list ->
        list.filter { it.status == DownloadStatus.COMPLETED.name }.map { it.toInfo().toSong() }
    }

    suspend fun enqueue(song: Song) {
        val existing = dao.find(song.stableKey)
        if (existing?.status == DownloadStatus.COMPLETED.name) return
        val now = System.currentTimeMillis()
        dao.upsert(
            DownloadTaskEntity(
                songKey = song.stableKey,
                platform = song.platform.apiValue,
                urlId = song.urlId,
                name = song.name,
                artist = song.artistText,
                picUrl = song.picEndpoint.takeIf { it.isNotBlank() },
                br = settingsRepository.settings.value.br,
                audioPath = existing?.audioPath,
                coverPath = existing?.coverPath,
                lyricPath = existing?.lyricPath,
                status = DownloadStatus.QUEUED.name,
                progress = existing?.progress ?: 0,
                downloadedBytes = existing?.downloadedBytes ?: 0,
                totalBytes = existing?.totalBytes ?: 0,
                album = existing?.album ?: song.album,
                durationMs = existing?.durationMs ?: song.durationMs,
                errorMessage = null,
                updatedAt = now,
            ),
        )
        scheduler.enqueue(song.stableKey)
    }

    suspend fun retry(songKey: String) {
        val entity = dao.find(songKey) ?: return
        if (entity.status == DownloadStatus.COMPLETED.name) return
        dao.updateStatus(songKey, DownloadStatus.QUEUED.name, null, System.currentTimeMillis())
        scheduler.enqueue(songKey)
    }

    suspend fun cancel(songKey: String) {
        val entity = dao.find(songKey) ?: return
        if (entity.status == DownloadStatus.COMPLETED.name) return
        dao.updateStatus(songKey, DownloadStatus.CANCELED.name, "已取消", System.currentTimeMillis())
    }

    suspend fun remove(songKey: String) = withContext(Dispatchers.IO) {
        val entity = dao.find(songKey)
        if (entity != null) {
            deleteTaskFiles(entity)
        }
        dao.delete(songKey)
    }

    fun downloadDir(): File = File(context.filesDir, "downloads")

    suspend fun cacheSizeBytes(): Long = withContext(Dispatchers.IO) {
        val dir = downloadDir()
        if (!dir.exists()) return@withContext 0L
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        scheduler.cancelAll()
        val dir = downloadDir()
        if (dir.exists()) dir.deleteRecursively()
        dao.clearAll()
    }

    suspend fun isDownloaded(songKey: String): Boolean =
        dao.find(songKey)?.status == DownloadStatus.COMPLETED.name

    /** 已下载完成且本地文件存在时返回音频路径，供播放时优先使用本地文件。 */
    suspend fun localAudioPath(songKey: String): String? {
        val entity = dao.find(songKey) ?: return null
        if (entity.status != DownloadStatus.COMPLETED.name) return null
        val path = entity.audioPath ?: return null
        return path.takeIf { File(it).exists() }
    }

    private fun deleteTaskFiles(entity: DownloadTaskEntity) {
        listOfNotNull(entity.audioPath, entity.coverPath, entity.lyricPath).forEach { path ->
            val file = File(path)
            if (file.exists()) file.delete()
            File(file.parentFile, DownloadFileName.partName(file.name)).delete()
        }
    }

    private fun DownloadTaskEntity.toInfo(): DownloadTaskInfo = DownloadTaskInfo(
        songKey = songKey,
        platform = Platform.fromApiValue(platform) ?: Platform.NETEASE,
        urlId = urlId,
        name = name,
        artist = artist,
        picUrl = picUrl,
        audioPath = audioPath,
        coverPath = coverPath,
        lyricPath = lyricPath,
        status = runCatching { DownloadStatus.valueOf(status) }
            .getOrDefault(DownloadStatus.QUEUED),
        progress = progress,
        downloadedBytes = downloadedBytes,
        totalBytes = totalBytes,
        album = album,
        durationMs = durationMs,
        errorMessage = errorMessage,
        updatedAt = updatedAt,
    )
}
