package com.mcbug087.metingplayer.domain.util

import com.mcbug087.metingplayer.domain.model.RepeatMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QualityLadderTest {
    @Test
    fun fallbacks_startFromLossless() {
        assertEquals(listOf(2000, 320, 192, 128), QualityLadder.fallbacks(2000))
    }

    @Test
    fun fallbacks_startFrom320() {
        assertEquals(listOf(320, 192, 128), QualityLadder.fallbacks(320))
    }

    @Test
    fun unsupportedBrFallsBackTo320() {
        assertEquals(320, QualityLadder.normalize(999))
        assertEquals(listOf(320, 192, 128), QualityLadder.fallbacks(999))
    }

    @Test
    fun next_returnsLowerQualityOrNull() {
        assertEquals(192, QualityLadder.next(320))
        assertNull(QualityLadder.next(128))
    }

    @Test
    fun labels() {
        assertEquals("无损", QualityLadder.label(2000))
        assertEquals("320K", QualityLadder.label(320))
    }
}

class PlaybackSpeedTest {
    @Test
    fun normalize_clampsToRange() {
        assertEquals(0.5f, PlaybackSpeed.normalize(0.1f))
        assertEquals(2f, PlaybackSpeed.normalize(3f))
        assertEquals(1f, PlaybackSpeed.normalize(Float.NaN))
    }

    @Test
    fun labels() {
        assertEquals("1.0x", PlaybackSpeed.label(1f))
        assertEquals("1.5x", PlaybackSpeed.label(1.5f))
        assertEquals("1.25x", PlaybackSpeed.label(1.25f))
        assertEquals("0.75x", PlaybackSpeed.label(0.75f))
    }

    @Test
    fun nearestPreset_picksClosest() {
        assertEquals(1.5f, PlaybackSpeed.nearestPreset(1.4f))
        assertEquals(0.5f, PlaybackSpeed.nearestPreset(0.6f))
    }

    @Test
    fun next_cyclesPresets() {
        assertEquals(0.75f, PlaybackSpeed.next(0.5f))
        assertEquals(0.5f, PlaybackSpeed.next(2f))
    }

    @Test
    fun repeatMode_cycles() {
        assertEquals(RepeatMode.ALL, RepeatMode.OFF.next())
        assertEquals(RepeatMode.ONE, RepeatMode.ALL.next())
        assertEquals(RepeatMode.OFF, RepeatMode.ONE.next())
    }
}
