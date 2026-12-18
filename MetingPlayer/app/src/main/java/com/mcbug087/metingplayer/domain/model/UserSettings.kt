package com.mcbug087.metingplayer.domain.model

data class UserSettings(
    val baseUrl: String = "",
    val platform: Platform = Platform.NETEASE,
    val br: Int = DEFAULT_BR,
    val cover: Int = DEFAULT_COVER,
    val secret: String = "",
    val darkMode: Boolean = false,
    val playbackSpeed: Float = 1f,
    val showTranslation: Boolean = true,
) {
    val isConfigured: Boolean get() = baseUrl.isNotBlank()

    val isCleartext: Boolean get() = baseUrl.lowercase().startsWith("http://")

    companion object {
        const val DEFAULT_BR = 320
        const val DEFAULT_COVER = 300
        val BR_OPTIONS = listOf(2000, 320, 192, 128)
        val COVER_OPTIONS = listOf(1200, 500, 300)
    }
}
