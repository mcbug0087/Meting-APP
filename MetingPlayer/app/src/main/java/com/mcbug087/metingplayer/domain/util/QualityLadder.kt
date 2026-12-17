package com.mcbug087.metingplayer.domain.util

/**
 * 音质降级：2000 -> 320 -> 192 -> 128。
 * url 不可用（200 空 body / 无 Location）时按此顺序尝试下一档。
 */
object QualityLadder {
    val ORDER = listOf(2000, 320, 192, 128)

    fun normalize(br: Int): Int = if (br in ORDER) br else 320

    /** 从指定音质开始的完整降级序列。 */
    fun fallbacks(br: Int): List<Int> = ORDER.dropWhile { it != normalize(br) }

    /** 若无更低的档位则返回 null。 */
    fun next(br: Int): Int? {
        val normalized = normalize(br)
        val index = ORDER.indexOf(normalized)
        return ORDER.getOrNull(index + 1)
    }

    fun label(br: Int): String = when (br) {
        2000 -> "无损"
        320 -> "320K"
        192 -> "192K"
        128 -> "128K"
        else -> "${br}K"
    }
}
