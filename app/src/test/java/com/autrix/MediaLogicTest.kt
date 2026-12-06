package com.autrix

import com.autrix.media.NowPlaying
import com.autrix.media.formatDuration
import com.autrix.media.pickActive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaLogicTest {
    private fun np(playing: Boolean) = NowPlaying("T", "A", "App", "pkg", playing, 10_000, 60_000, 1_000, 1f, null)

    @Test fun prefersPlayingSession() {
        assertEquals("b", pickActive(listOf("a", "b", "c")) { it == "b" })
        assertEquals("a", pickActive(listOf("a", "b")) { false })
        assertNull(pickActive(emptyList<String>()) { true })
    }

    @Test fun positionExtrapolatesOnlyWhilePlaying() {
        assertEquals(15_000, np(true).positionAt(6_000))
        assertEquals(10_000, np(false).positionAt(6_000))
        assertEquals(60_000, np(true).positionAt(1_000_000))
    }

    @Test fun formatsDurations() {
        assertEquals("0:00", formatDuration(0))
        assertEquals("3:52", formatDuration(232_000))
        assertEquals("1:02:03", formatDuration(3_723_000))
    }
}
