package com.example

import com.example.lyrics.LyricsEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class LyricsEngineTest {

    @Test
    fun parseLrc_parsesMultipleTimestampsAndSortsChronologically() {
        val raw = """
            [ti:Midnight Echoes]
            [ar:Nocturne]
            [00:45.50]Chorus line again
            [00:12.34][01:02.100]Opening verse
            [00:05.00]Intro line
        """.trimIndent()

        val parsed = LyricsEngine.parseLrc(raw)
        assertEquals(4, parsed.size)
        assertEquals(5_000L, parsed[0].timestampMs)
        assertEquals("Intro line", parsed[0].text)
        assertEquals(12_340L, parsed[1].timestampMs)
        assertEquals("Opening verse", parsed[1].text)
        assertEquals(45_500L, parsed[2].timestampMs)
        assertEquals("Chorus line again", parsed[2].text)
        assertEquals(62_100L, parsed[3].timestampMs)
        assertEquals("Opening verse", parsed[3].text)
    }

    @Test
    fun findActiveLineIndex_returnsExpectedLine() {
        val lines = LyricsEngine.parseLrc(
            """
            [00:05.00]First
            [00:10.00]Second
            [00:20.00]Third
            """.trimIndent()
        )
        assertEquals(-1, LyricsEngine.findActiveLineIndex(lines, 1_000L))
        assertEquals(0, LyricsEngine.findActiveLineIndex(lines, 6_000L))
        assertEquals(1, LyricsEngine.findActiveLineIndex(lines, 15_000L))
        assertEquals(2, LyricsEngine.findActiveLineIndex(lines, 25_000L))
    }
}
