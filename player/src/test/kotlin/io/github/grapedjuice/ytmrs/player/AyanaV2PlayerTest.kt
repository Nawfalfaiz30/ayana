package io.github.grapedjuice.ytmrs.player

import io.github.grapedjuice.ytmrs.innertube.Link
import io.github.grapedjuice.ytmrs.innertube.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sin

class AyanaV2PlayerTest {
    @Test
    fun personalTagStorePersistsToggleAndCustomTags() {
        var backing: String? = null
        val store = PersonalTagStore(readRaw = { backing }, writeRaw = { backing = it })

        assertTrue(store.state.value.tags.containsAll(PersonalTagStore.DEFAULT_TAGS))
        assertTrue(store.createTag("J-Rock"))
        assertFalse(store.createTag("j-rock")) // case-insensitive duplicate rejected

        val track = Track(
            id = "vid-01",
            title = "Yoru ni Kakeru",
            artists = listOf(Link("YOASOBI", null)),
            album = Link("THE BOOK", null),
            duration = 261,
        )
        assertTrue(store.toggleTag(track, "Anime OP/ED"))
        assertTrue(store.toggleTag(track, "J-Rock"))
        assertEquals(setOf("Anime OP/ED", "J-Rock"), store.tagsFor("vid-01"))
        assertEquals(1, store.tracksFor("Anime OP/ED").size)

        // Reload from persisted JSON
        val reloaded = PersonalTagStore(readRaw = { backing }, writeRaw = { backing = it })
        assertTrue("J-Rock" in reloaded.state.value.tags)
        assertEquals(setOf("Anime OP/ED", "J-Rock"), reloaded.tagsFor("vid-01"))
        assertEquals("Yoru ni Kakeru", reloaded.tracksFor("J-Rock").single().title)
        assertEquals(261, reloaded.tracksFor("J-Rock").single().duration)

        // Toggle off removes association cleanly
        assertFalse(reloaded.toggleTag(track, "J-Rock"))
        assertTrue(reloaded.tracksFor("J-Rock").isEmpty())
    }

    @Test
    fun audioSpectrumComputes24BandsWithoutMutatingBufferPosition() {
        val sampleRate = 48_000
        val frames = 1024
        val buf = ByteBuffer.allocate(frames * 2 * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            // 440 Hz sine wave in stereo 16-bit PCM
            val sample = (sin(2.0 * Math.PI * 440.0 * i / sampleRate) * 24_000).toInt().toShort()
            buf.putShort(sample)
            buf.putShort(sample)
        }
        buf.flip()
        val beforePos = buf.position()
        val bands = AudioSpectrum.computeBands(buf, sampleRate, channels = 2, isFloat = false)
        assertNotNull(bands)
        assertEquals(AudioSpectrum.BAND_COUNT, bands!!.size)
        assertEquals(beforePos, buf.position())
        assertTrue("Expected audible energy in mid bands", bands.max() > 0.25f)
        assertTrue("All bands normalized 0..1", bands.all { it in 0f..1f })
    }

    @Test
    fun audioSpectrumReturnsNearZeroForSilence() {
        val buf = ByteBuffer.allocate(512 * 4).order(ByteOrder.LITTLE_ENDIAN)
        val bands = AudioSpectrum.computeBands(buf, sampleRate = 44_100, channels = 2, isFloat = false)
        assertNotNull(bands)
        assertTrue(bands!!.all { it < 0.01f })
    }
}
