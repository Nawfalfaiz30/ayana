package io.github.grapedjuice.ytmrs.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class AyanaV21PlayerTest {

    @Test
    fun ambientMixer_offIsIdleAndPassthrough() {
        val params = AmbientParams()
        val mixer = AmbientMixer(params, 48_000)
        assertTrue(mixer.idle)
        val frame = floatArrayOf(0.25f, -0.5f)
        assertFalse(mixer.process(frame))
        assertEquals(0.25f, frame[0], 1e-6f)
        assertEquals(-0.5f, frame[1], 1e-6f)
    }

    @Test
    fun ambientMixer_rainVinylBreezeGenerateBoundedFiniteStereoAudio() {
        for (kind in listOf(AmbientKind.Rain, AmbientKind.Vinyl, AmbientKind.Breeze)) {
            val params = AmbientParams().apply { set(kind, 30) }
            val mixer = AmbientMixer(params, 48_000)
            assertFalse(mixer.idle)
            var sumSqL = 0.0
            var sumSqR = 0.0
            var diffSq = 0.0
            var peak = 0f
            val frame = FloatArray(2)
            repeat(8000) {
                frame[0] = 0f
                frame[1] = 0f
                assertTrue(mixer.process(frame))
                assertTrue(frame[0].isFinite())
                assertTrue(frame[1].isFinite())
                peak = maxOf(peak, abs(frame[0]), abs(frame[1]))
                sumSqL += frame[0] * frame[0]
                sumSqR += frame[1] * frame[1]
                val d = frame[0] - frame[1]
                diffSq += d * d
            }
            val rmsL = sqrt(sumSqL / 8000.0)
            val rmsR = sqrt(sumSqR / 8000.0)
            assertTrue("Expected audible energy for $kind", rmsL > 0.0005 && rmsR > 0.0005)
            assertTrue("Expected stereo decorrelation for $kind", diffSq > 0.0001)
            assertTrue("Expected cozy bounded peak for $kind, got $peak", peak < 0.85f)
        }
    }

    @Test
    fun karaokeFilter_attenuatesCenterVocalWhileKeepingBassAndSide() {
        val rate = 48_000

        fun measureRms(strength: KaraokeStrength, freqHz: Double, sideOnly: Boolean): Double {
            val params = KaraokeParams().apply { this.strength = strength }
            val filter = KaraokeFilter(params, rate)
            val frame = FloatArray(2)
            var sumSq = 0.0
            val settle = 2000
            val measure = 4000
            for (i in 0 until settle + measure) {
                val s = (0.5 * sin(2.0 * PI * freqHz * i / rate)).toFloat()
                frame[0] = s
                frame[1] = if (sideOnly) -s else s
                filter.process(frame)
                if (i >= settle) {
                    sumSq += frame[0] * frame[0]
                }
            }
            return sqrt(sumSq / measure)
        }

        // 1 kHz center vocal is strongly reduced by Strong karaoke
        val vocalOff = measureRms(KaraokeStrength.Off, 1000.0, sideOnly = false)
        val vocalMed = measureRms(KaraokeStrength.Medium, 1000.0, sideOnly = false)
        val vocalStrong = measureRms(KaraokeStrength.Strong, 1000.0, sideOnly = false)
        assertTrue("Expected Medium < Off at 1kHz center", vocalMed < vocalOff * 0.5)
        assertTrue("Expected Strong < Medium at 1kHz center", vocalStrong < vocalMed * 0.6)

        // Stereo Side signal at 1 kHz stays 100% untouched!
        val sideOff = measureRms(KaraokeStrength.Off, 1000.0, sideOnly = true)
        val sideStrong = measureRms(KaraokeStrength.Strong, 1000.0, sideOnly = true)
        assertEquals(sideOff, sideStrong, 0.01)

        // Deep 60 Hz kick/bass in center stays >80% intact!
        val bassOff = measureRms(KaraokeStrength.Off, 60.0, sideOnly = false)
        val bassStrong = measureRms(KaraokeStrength.Strong, 60.0, sideOnly = false)
        assertTrue("Expected 60 Hz bass preserved, ratio=${bassStrong / bassOff}", bassStrong > bassOff * 0.80)
    }

    @Test
    fun trackBookmarkStore_addSortRemoveAndCodecRoundTrip() {
        val temp = File.createTempFile("ayana_bookmarks_test", ".json").apply { deleteOnExit(); delete() }
        val store = TrackBookmarkStore { temp }
        val b2 = store.add("vid1", 125_000L, "Bridge")
        val b1 = store.add("vid1", 48_000L, "Reff 1")
        val b3 = store.add("vid1", 180_000L, "   ") // auto-labeled

        val list = store.forTrack("vid1")
        assertEquals(3, list.size)
        assertEquals(listOf("Reff 1", "Bridge", "Mark 3"), list.map { it.label })
        assertEquals(listOf(48_000L, 125_000L, 180_000L), list.map { it.positionMs })

        val encoded = TrackBookmarkStore.encode(mapOf("vid1" to list))
        val decoded = TrackBookmarkStore.decode(encoded)
        assertEquals(list, decoded["vid1"])

        store.remove("vid1", b2.id)
        assertEquals(listOf(b1.id, b3.id), store.forTrack("vid1").map { it.id })
        store.clearTrack("vid1")
        assertTrue(store.forTrack("vid1").isEmpty())
    }

    @Test
    fun backupParts_includePersonalTagsAndTrackBookmarks() {
        assertTrue("track_bookmarks.json must be backed up", BackupParts.known(BackupParts.BOOKMARKS))
        assertTrue("ayana_personal_tags prefs must be backed up", BackupParts.settings("ayana_personal_tags"))
    }

    @Test
    fun audioSpectrum_livelyResponseOnBroadbandLowLevelMusic() {
        AudioSpectrum.reset()
        val rate = 48_000
        val frames = 512
        val buf = java.nio.ByteBuffer.allocate(frames * 2 * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            // Realistic quiet broadband multi-tone (120 Hz bass + 880 Hz vocal + 5 kHz hi-hat @ ~0.08 amplitude)
            val s = (
                0.05 * sin(2.0 * PI * 120.0 * i / rate) +
                0.05 * sin(2.0 * PI * 880.0 * i / rate) +
                0.04 * sin(2.0 * PI * 5000.0 * i / rate)
            ).toFloat()
            val pcm = (s * 32767f).toInt().toShort()
            buf.putShort(pcm)
            buf.putShort(pcm)
        }
        buf.flip()
        val bands = AudioSpectrum.computeBands(buf, rate, 2, isFloat = false)!!
        assertEquals(AudioSpectrum.BAND_COUNT, bands.size)
        val peak = bands.max()
        assertTrue("Expected lively peak > 0.55 on realistic music, got $peak", peak > 0.55f)
    }
}
