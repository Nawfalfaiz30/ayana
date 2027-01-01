package io.github.grapedjuice.ytmrs.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

/** Verification tests for 1024-pt FFT [AudioSpectrum] bass separation and immutability. */
class AudioSpectrumTest {

    @Test
    fun fftSeparatesSubBassFromMidBassCleanly() {
        val rate = 48_000
        val frames = 1024

        fun bandsForTone(freqHz: Double): FloatArray {
            AudioSpectrum.reset()
            val buf = ByteBuffer.allocate(frames * 2 * 4).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until frames) {
                val s = (0.35 * sin(2.0 * PI * freqHz * i / rate)).toFloat()
                buf.putFloat(s)
                buf.putFloat(s)
            }
            buf.flip()
            return AudioSpectrum.computeBands(buf, rate, 2, isFloat = true)!!
        }

        val subBass = bandsForTone(60.0)
        val midBass = bandsForTone(260.0)
        val subPeakIdx = subBass.indices.maxBy { subBass[it] }
        val midPeakIdx = midBass.indices.maxBy { midBass[it] }

        assertEquals(AudioSpectrum.BAND_COUNT, subBass.size)
        assertTrue("Expected 60 Hz peak in lowest bands (0..2), got $subPeakIdx", subPeakIdx in 0..2)
        assertTrue("Expected 260 Hz peak clearly higher than 60 Hz (sub=$subPeakIdx, mid=$midPeakIdx)", midPeakIdx >= subPeakIdx + 3)
        // Band where 260 Hz peaks should be noticeably quieter on the pure 60 Hz tone
        assertTrue(
            "Expected clean separation between 60 Hz and 260 Hz (60Hz@mid=${subBass[midPeakIdx]}, 60Hz@sub=${subBass[subPeakIdx]})",
            subBass[midPeakIdx] < subBass[subPeakIdx] * 0.45f,
        )
    }

    @Test
    fun computeBandsReturnsFreshIndependentSnapshots() {
        AudioSpectrum.reset()
        val buf = ByteBuffer.allocate(1024 * 8).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until 1024) {
            val s = (0.25 * sin(2.0 * PI * 1000.0 * i / 48_000)).toFloat()
            buf.putFloat(s)
            buf.putFloat(s)
        }
        buf.flip()
        val a = AudioSpectrum.computeBands(buf, 48_000, 2, isFloat = true)
        val b = AudioSpectrum.computeBands(buf, 48_000, 2, isFloat = true)
        assertNotNull(a)
        assertNotNull(b)
        assertTrue("Each snapshot must be a distinct array instance", a !== b)
    }
}
