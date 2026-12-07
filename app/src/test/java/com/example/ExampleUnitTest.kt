package com.example

import com.example.domain.ClipVerdict
import com.example.domain.LyricsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun lyricsEngine_parsesLrc_detectsProfanity_andSuggestsCleanCuts() {
        val raw = """
            [00:05.00] Walking through the city lights tonight
            [00:12.00] Everything feels classic and bright
            [00:25.00] What the fuck is going on right here
            [00:35.00] Sunrise brings a peaceful morning sky
            [00:48.00] Melody drifting soft and high
            [01:02.00] Dancing underneath the open stars
        """.trimIndent()

        val lines = LyricsEngine.parseLyrics(raw)
        assertEquals(6, lines.size)
        assertFalse(lines[1].flagged) // Ensure "classic" does not false-positive
        assertTrue(lines[2].flagged)

        val badVerdict = LyricsEngine.evaluateWindow(lines, 10.0, 30.0, 90.0)
        assertTrue(badVerdict is ClipVerdict.Flagged)

        val cleanVerdict = LyricsEngine.evaluateWindow(lines, 34.0, 64.0, 90.0)
        assertTrue(cleanVerdict is ClipVerdict.Clean)

        val suggestions = LyricsEngine.suggestCleanCuts(lines, 90.0, 20.0)
        assertTrue(suggestions.isNotEmpty())
        assertTrue(suggestions.all { sug ->
            LyricsEngine.evaluateWindow(lines, sug.startSec, sug.endSec, 90.0) is ClipVerdict.Clean
        })
    }
}
