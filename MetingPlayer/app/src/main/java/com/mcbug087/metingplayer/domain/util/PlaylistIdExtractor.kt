package com.mcbug087.metingplayer.domain.util

import com.mcbug087.metingplayer.domain.model.Platform

data class ParsedPlaylistRef(
    val id: String,
    val platform: Platform?,
)

/**
 * 从歌单链接或纯 ID 中提取歌单 ID。
 * 支持网易云 / QQ音乐 / 酷狗 / 酷我 / 百度 / 虾米，以及裸数字 ID。
 */
object PlaylistIdExtractor {
    private val rules: List<Pair<Regex, Platform>> = listOf(
        Regex("music\\.163\\.com/(?:#/)?(?:playlist|my/m)Detail[?&]id=(\\d+)", RegexOption.IGNORE_CASE) to Platform.NETEASE,
        Regex("music\\.163\\.com/(?:#/)?playlist/(\\d+)", RegexOption.IGNORE_CASE) to Platform.NETEASE,
        Regex("y\\.qq\\.com/n/ryqq/playlist/(\\d+)", RegexOption.IGNORE_CASE) to Platform.TENCENT,
        Regex("y\\.qq\\.com.*[?&]id=(\\d+)", RegexOption.IGNORE_CASE) to Platform.TENCENT,
        Regex("i\\.y\\.qq\\.com.*[?&]id=(\\d+)", RegexOption.IGNORE_CASE) to Platform.TENCENT,
        Regex("kugou\\.com.*special/single/(\\d+)\\.html", RegexOption.IGNORE_CASE) to Platform.KUGOU,
        Regex("kugou\\.com.*specialid=(\\d+)", RegexOption.IGNORE_CASE) to Platform.KUGOU,
        Regex("kuwo\\.cn/playlist_detail/(\\d+)", RegexOption.IGNORE_CASE) to Platform.KUWO,
        Regex("kuwo\\.cn.*[?&]id=(\\d+)", RegexOption.IGNORE_CASE) to Platform.KUWO,
        Regex("music\\.taihe\\.com/songlist/(\\d+)", RegexOption.IGNORE_CASE) to Platform.BAIDU,
        Regex("xiami\\.com.*collect/(\\d+)", RegexOption.IGNORE_CASE) to Platform.XIAMI,
    )

    fun extract(input: String?): ParsedPlaylistRef? {
        val text = input?.trim().orEmpty()
        if (text.isEmpty()) return null
        if (text.all { it.isDigit() } && text.length >= 3) {
            return ParsedPlaylistRef(text, null)
        }
        for ((regex, platform) in rules) {
            val match = regex.find(text)
            if (match != null) {
                return ParsedPlaylistRef(match.groupValues[1], platform)
            }
        }
        val genericId = Regex("[?&#]id=(\\d+)").find(text)
        if (genericId != null) {
            return ParsedPlaylistRef(genericId.groupValues[1], null)
        }
        return null
    }
}
