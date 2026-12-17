package com.mcbug087.metingplayer.domain.util

data class LrcLine(
    val timeMs: Long,
    val text: String,
    val translation: String?,
)

data class LrcDocument(
    val lines: List<LrcLine>,
    val hasTimedLyrics: Boolean,
) {
    fun lineIndexAt(positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var low = 0
        var high = lines.size - 1
        var result = -1
        while (low <= high) {
            val mid = (low + high) / 2
            if (lines[mid].timeMs <= positionMs) {
                result = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return result
    }

    companion object {
        val EMPTY = LrcDocument(emptyList(), false)
    }
}

/**
 * 解析 LRC。服务端会把中文翻译用 "(翻译)" 追加在原文行尾，
 * 这里拆分为 translation，UI 可单独展示或合并展示。
 */
object LrcParser {
    private val timeTag = Regex("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?]")
    private val offsetTag = Regex("\\[offset:\\s*(-?\\d+)]", RegexOption.IGNORE_CASE)
    private val translationSuffix = Regex("^(.*?)\\s*[(（]([^()（）]+)[)）]\\s*$")
    private val cjk = Regex("[\\u4e00-\\u9fa5]")

    fun parse(raw: String?, mergeTranslation: Boolean = true): LrcDocument {
        if (raw.isNullOrBlank()) return LrcDocument.EMPTY
        val offsetMs = offsetTag.find(raw)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val parsed = mutableListOf<LrcLine>()
        raw.lineSequence().forEach { line ->
            val tags = timeTag.findAll(line).toList()
            if (tags.isEmpty()) return@forEach
            val text = line.substring(tags.last().range.last + 1).trim()
            val (main, translation) = if (mergeTranslation) splitTranslation(text) else text to null
            tags.forEach { tag ->
                val minutes = tag.groupValues[1].toLongOrNull() ?: return@forEach
                val seconds = tag.groupValues[2].toLongOrNull() ?: return@forEach
                val fractionRaw = tag.groupValues[3]
                val fraction = when (fractionRaw.length) {
                    0 -> 0L
                    1 -> fractionRaw.toLongOrNull()?.times(100) ?: 0L
                    2 -> fractionRaw.toLongOrNull()?.times(10) ?: 0L
                    else -> fractionRaw.take(3).toLongOrNull() ?: 0L
                }
                val time = minutes * 60_000 + seconds * 1_000 + fraction + offsetMs
                parsed += LrcLine(timeMs = time, text = main, translation = translation)
            }
        }
        if (parsed.isEmpty()) return LrcDocument.EMPTY
        val sorted = parsed.sortedBy { it.timeMs }
        return LrcDocument(lines = sorted, hasTimedLyrics = true)
    }

    private fun splitTranslation(text: String): Pair<String, String?> {
        val match = translationSuffix.find(text) ?: return text to null
        val content = match.groupValues[2].trim()
        if (content.isEmpty() || !cjk.containsMatchIn(content)) return text to null
        return match.groupValues[1].trim() to content
    }
}
