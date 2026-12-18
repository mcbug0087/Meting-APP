package com.mcbug087.metingplayer.domain.model

enum class RepeatMode {
    OFF,
    ONE,
    ALL,
    ;

    fun next(): RepeatMode = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }

    val label: String
        get() = when (this) {
            OFF -> "顺序播放"
            ONE -> "单曲循环"
            ALL -> "列表循环"
        }
}
