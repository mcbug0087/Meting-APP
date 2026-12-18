package com.mcbug087.metingplayer.domain.model

import kotlinx.serialization.Serializable

data class SearchTypeOption(val value: Int, val label: String)

@Serializable
enum class Platform(
    val apiValue: String,
    val displayName: String,
    val searchTypeOptions: List<SearchTypeOption>,
) {
    NETEASE(
        apiValue = "netease",
        displayName = "网易云",
        searchTypeOptions = listOf(
            SearchTypeOption(1, "单曲"),
            SearchTypeOption(10, "专辑"),
            SearchTypeOption(1000, "歌单"),
            SearchTypeOption(1002, "用户"),
        ),
    ),
    TENCENT(
        apiValue = "tencent",
        displayName = "QQ音乐",
        searchTypeOptions = listOf(
            SearchTypeOption(1, "单曲"),
            SearchTypeOption(10, "专辑"),
            SearchTypeOption(1000, "歌单"),
        ),
    ),
    KUGOU(
        apiValue = "kugou",
        displayName = "酷狗",
        searchTypeOptions = listOf(
            SearchTypeOption(1, "单曲"),
            SearchTypeOption(2, "专辑"),
        ),
    ),
    KUWO(
        apiValue = "kuwo",
        displayName = "酷我",
        searchTypeOptions = listOf(SearchTypeOption(1, "单曲")),
    ),
    BAIDU(
        apiValue = "baidu",
        displayName = "百度",
        searchTypeOptions = listOf(SearchTypeOption(1, "单曲")),
    ),
    XIAMI(
        apiValue = "xiami",
        displayName = "虾米",
        searchTypeOptions = listOf(SearchTypeOption(1, "单曲")),
    ),
    ;

    val supportsSearchType: Boolean get() = searchTypeOptions.size > 1

    companion object {
        fun fromApiValue(value: String?): Platform? =
            entries.firstOrNull { it.apiValue == value?.trim()?.lowercase() }
    }
}
