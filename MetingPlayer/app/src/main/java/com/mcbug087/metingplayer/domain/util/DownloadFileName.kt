package com.mcbug087.metingplayer.domain.util

import com.mcbug087.metingplayer.domain.model.Song

/**
 * 下载文件名规则。断点续传时先生成 .part 文件，校验完成后再改名。
 */
object DownloadFileName {
    private val illegal = Regex("[\\\\/:*?\"<>|\\s]+")

    fun sanitize(input: String, maxLength: Int = 48): String {
        val cleaned = input.replace(illegal, "_").trim('_', '.')
        val limited = if (cleaned.length > maxLength) cleaned.take(maxLength) else cleaned
        return limited.ifBlank { "unknown" }
    }

    fun audioName(song: Song): String =
        "${song.platform.apiValue}_${sanitize(song.urlId, 32)}_${sanitize(song.name)}.audio"

    fun coverName(song: Song): String =
        "${song.platform.apiValue}_${sanitize(song.urlId, 32)}_cover.img"

    fun lyricName(song: Song): String =
        "${song.platform.apiValue}_${sanitize(song.urlId, 32)}_${sanitize(song.name)}.lrc"

    fun partName(fileName: String): String = "$fileName.part"
}
