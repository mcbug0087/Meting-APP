package com.mcbug087.metingplayer.domain.util

import kotlin.math.abs

object PlaybackSpeed {
    val PRESETS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
    const val MIN = 0.5f
    const val MAX = 2f

    fun normalize(speed: Float): Float {
        if (speed.isNaN()) return 1f
        return speed.coerceIn(MIN, MAX)
    }

    fun label(speed: Float): String {
        val normalized = normalize(speed)
        val rounded = (normalized * 100).toInt()
        val text = if (rounded % 100 == 0) {
            (rounded / 100).toString() + ".0"
        } else if (rounded % 10 == 0) {
            (rounded / 100).toString() + "." + (rounded % 100 / 10)
        } else {
            String.format(java.util.Locale.US, "%.2f", normalized)
        }
        return "${text}x"
    }

    fun nearestPreset(speed: Float): Float {
        val normalized = normalize(speed)
        return PRESETS.minByOrNull { abs(it - normalized) } ?: 1f
    }

    fun next(speed: Float): Float {
        val current = nearestPreset(speed)
        val index = PRESETS.indexOf(current)
        return PRESETS[(index + 1) % PRESETS.size]
    }
}
