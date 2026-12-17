package com.mcbug087.metingplayer.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {
    @Test
    fun parse_supportsMultipleTimestampsPerLine() {
        val document = LrcParser.parse("[00:01.00][00:05.00]副歌")
        assertEquals(2, document.lines.size)
        assertEquals(1_000L, document.lines[0].timeMs)
        assertEquals(5_000L, document.lines[1].timeMs)
        assertEquals("副歌", document.lines[0].text)
    }

    @Test
    fun parse_extractsChineseTranslation() {
        val document = LrcParser.parse("[00:10.50]I love you (我爱你)")
        assertEquals("I love you", document.lines[0].text)
        assertEquals("我爱你", document.lines[0].translation)
    }

    @Test
    fun parse_keepsNonChineseParenthesesInText() {
        val document = LrcParser.parse("[00:10.50]Song (Remix)")
        assertEquals("Song (Remix)", document.lines[0].text)
        assertNull(document.lines[0].translation)
    }

    @Test
    fun parse_appliesOffsetTag() {
        val document = LrcParser.parse("[offset:500]\n[00:01.00]hello")
        assertEquals(1_500L, document.lines[0].timeMs)
    }

    @Test
    fun parse_sortsByTime() {
        val document = LrcParser.parse("[00:03.00]third\n[00:01.00]first")
        assertEquals("first", document.lines[0].text)
        assertEquals("third", document.lines[1].text)
    }

    @Test
    fun parse_plainTextIsEmpty() {
        val document = LrcParser.parse("这不是歌词")
        assertFalse(document.hasTimedLyrics)
        assertTrue(document.lines.isEmpty())
    }

    @Test
    fun lineIndexAt_findsLastLineBeforePosition() {
        val document = LrcParser.parse("[00:01.00]a\n[00:05.00]b\n[00:09.00]c")
        assertEquals(-1, document.lineIndexAt(500))
        assertEquals(0, document.lineIndexAt(1_000))
        assertEquals(1, document.lineIndexAt(6_000))
        assertEquals(2, document.lineIndexAt(100_000))
    }

    @Test
    fun parse_pureMusicPlaceholderIsTimedLyric() {
        val document = LrcParser.parse("[00:00.00]这似乎是一首纯音乐呢，请尽情欣赏它吧！")
        assertTrue(document.hasTimedLyrics)
        assertEquals(1, document.lines.size)
    }
}
