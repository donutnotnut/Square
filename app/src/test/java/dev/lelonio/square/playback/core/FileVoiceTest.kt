package dev.lelonio.square.playback.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FileVoiceTest {
    private val sent = mutableListOf<String>()
    private val said = mutableListOf<Turns.Event>()
    private var clock = 1_000L

    private val voice = FileVoice(
        post = { it() },
        heard = { said += it },
        changed = {},
        engine = object : FileVoice.Engine {
            override fun load(uri: String, play: Boolean, positionMs: Long, contextUri: String) {
                sent += "load $uri $play $positionMs $contextUri"
            }
            override fun play() { sent += "play" }
            override fun pause() { sent += "pause" }
            override fun stop() { sent += "stop" }
            override fun seek(positionMs: Long) { sent += "seek $positionMs" }
        },
        now = { clock },
        line = { it.run() },
    )

    @Test fun itsPlaceRunsOnlyWhileItPlays() {
        voice.load("a", true, 0, "list")
        clock += 500
        assertEquals(0, voice.position())
        voice.onEngine("playing", "a", 0)
        clock += 2_000
        assertEquals(2_000, voice.position())
        voice.onEngine("paused", "a", 2_100)
        clock += 9_000
        assertEquals(2_100, voice.position())
    }

    @Test fun aWordAboutAnotherSongIsNotHeard() {
        voice.load("a", true, 0, null)
        voice.load("b", true, 0, null)
        voice.onEngine("end_of_track", "a", 0)
        assertTrue(said.isEmpty())
        voice.onEngine("end_of_track", "b", 0)
        assertEquals(listOf<Turns.Event>(Turns.Event.FileEnded("b")), said)
    }

    /** Its end is said a crossfade early: its output shut then, there was no crossfade. */
    @Test fun itIsHeardToItsEndAfterSayingItIsOver() {
        voice.load("a", true, 0, null)
        voice.onEngine("playing", "a", 0)
        voice.onEngine("end_of_track", "a", 0)
        assertFalse(voice.playing)
        assertTrue(voice.sounding)
        voice.leave()
        assertTrue(voice.sounding)
        voice.stop()
        assertFalse(voice.sounding)
    }

    @Test fun pausedItIsNotHeard() {
        voice.load("a", true, 0, null)
        voice.onEngine("playing", "a", 0)
        voice.onEngine("paused", "a", 10)
        assertFalse(voice.sounding)
    }

    /** The network gone and back in the middle of a song: another was loaded in its place. */
    @Test fun aRebuiltEngineGoesOnWithTheSongFromWhereItWas() {
        voice.load("a", true, 0, "list")
        voice.onEngine("playing", "a", 0)
        clock += 30_000
        voice.onEngine("stopped", "a", 0)
        assertFalse(voice.playing)
        clock += 4_000
        voice.rebuilt()
        assertEquals("load a true 30000 list", sent.last())
    }

    @Test fun aRebuiltEngineLeavesAPausedSongPaused() {
        voice.load("a", true, 0, null)
        voice.onEngine("playing", "a", 0)
        voice.pause()
        voice.onEngine("paused", "a", 5_000)
        voice.rebuilt()
        assertEquals("load a false 5000 ", sent.last())
    }

    @Test fun withNoSongARebuiltEngineIsOwedNothing() {
        voice.load("a", true, 0, null)
        voice.stop()
        sent.clear()
        voice.rebuilt()
        assertNull(voice.uri)
        assertTrue(sent.isEmpty())
    }

    /** librespot's song made this voice's as it plays: no load, and its words heard. */
    @Test fun anAdoptedSongIsNotLoaded() {
        voice.adopt("a", 40_000, "list")
        assertTrue(sent.isEmpty())
        clock += 1_000
        assertEquals(41_000, voice.position())
        voice.onEngine("end_of_track", "a", 0)
        assertEquals(listOf<Turns.Event>(Turns.Event.FileEnded("a")), said)
    }

    /** A file crossfading into another file stays sounding until the next file plays or fails. */
    @Test fun crossfadingIntoAnotherFileStaysSounding() {
        voice.load("a", true, 0, null)
        voice.onEngine("playing", "a", 0)
        voice.onEngine("end_of_track", "a", 0)
        assertTrue(voice.sounding)
        voice.load("b", true, 0, null)
        assertTrue(voice.sounding)
        voice.onEngine("position", "b", 0)
        assertTrue(voice.sounding)
        voice.onEngine("playing", "b", 0)
        assertTrue(voice.sounding)
        voice.onEngine("paused", "b", 500)
        assertFalse(voice.sounding)
    }

    /** Decoded positions from librespot run ahead of the speaker by AudioTrack's buffer latency. */
    @Test fun positionSubtractsBufferedLatency() {
        var latency = 500L
        var flushed = 0
        val buffered = FileVoice(
            post = { it() },
            heard = {},
            changed = {},
            latencyMs = { latency },
            onSeek = { flushed++ },
            engine = object : FileVoice.Engine {
                override fun load(uri: String, play: Boolean, positionMs: Long, contextUri: String) {}
                override fun play() {}
                override fun pause() {}
                override fun stop() {}
                override fun seek(positionMs: Long) {}
            },
            now = { clock },
            line = { it.run() },
        )
        buffered.load("a", true, 0, null)
        buffered.onEngine("playing", "a", 0)
        // Still travelling through the 500 ms buffer: audible position stays at 0 until 500 ms elapse.
        clock += 250
        assertEquals(0L, buffered.position())
        clock += 500
        assertEquals(250L, buffered.position())
        // Next decoded tick at 1500 ms with 500 ms buffered lands cleanly at 1000 ms.
        buffered.onEngine("position", "a", 1_500)
        assertEquals(1_000L, buffered.position())
        // Pausing holds the audible place instead of jumping forward by the buffer length.
        buffered.onEngine("paused", "a", 2_000)
        assertEquals(1_500L, buffered.position())
        // Seeking flushes pre-seek buffered audio.
        buffered.seek(30_000)
        assertEquals(2, flushed)
        assertEquals(30_000L, buffered.position())
    }
}
