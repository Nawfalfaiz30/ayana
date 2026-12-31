package io.github.grapedjuice.ytmrs.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class AyanaV22PlayerTest {

    @Test
    fun karaokeFilter_extreme100SuppressesCenterVocalsIncludingHighHarmonics() {
        val rate = 48_000

        fun measureRms(strength: KaraokeStrength, freqHz: Double, sideOnly: Boolean): Double {
            val params = KaraokeParams().apply { this.strength = strength }
            val filter = KaraokeFilter(params, rate)
            val frame = FloatArray(2)
            var sumSq = 0.0
            val settle = 2500
            val measure = 4000
            for (i in 0 until settle + measure) {
                val s = (0.5 * sin(2.0 * PI * freqHz * i / rate)).toFloat()
                frame[0] = s
                frame[1] = if (sideOnly) -s else s
                filter.process(frame)
                if (i >= settle) sumSq += frame[0] * frame[0]
            }
            return sqrt(sumSq / measure)
        }

        // At 1 kHz center vocal, Extreme (100%) cuts significantly deeper than Strong (88%)
        val off1k = measureRms(KaraokeStrength.Off, 1000.0, sideOnly = false)
        val strong1k = measureRms(KaraokeStrength.Strong, 1000.0, sideOnly = false)
        val extreme1k = measureRms(KaraokeStrength.Extreme, 1000.0, sideOnly = false)
        assertTrue("Extreme must cut deeper than Strong at 1 kHz (strong=$strong1k, extreme=$extreme1k)", extreme1k < strong1k * 0.45)
        assertTrue("Extreme must reduce 1 kHz center vocal by >90% (ratio=${extreme1k / off1k})", extreme1k < off1k * 0.10)

        // At 5.5 kHz sibilant/harmonic center, Extreme widens cut band up to 7.5 kHz
        val off5k = measureRms(KaraokeStrength.Off, 5500.0, sideOnly = false)
        val extreme5k = measureRms(KaraokeStrength.Extreme, 5500.0, sideOnly = false)
        assertTrue("Extreme must attenuate 5.5 kHz vocal harmonics (ratio=${extreme5k / off5k})", extreme5k < off5k * 0.35)

        // Deep 60 Hz sub-bass still stays intact
        val offBass = measureRms(KaraokeStrength.Off, 60.0, sideOnly = false)
        val extremeBass = measureRms(KaraokeStrength.Extreme, 60.0, sideOnly = false)
        assertTrue("Extreme must keep 60 Hz bass intact (ratio=${extremeBass / offBass})", extremeBass > offBass * 0.80)

        // Stereo Side accompaniment stays strong (with gentle +12% lift)
        val offSide = measureRms(KaraokeStrength.Off, 1000.0, sideOnly = true)
        val extremeSide = measureRms(KaraokeStrength.Extreme, 1000.0, sideOnly = true)
        assertTrue("Extreme should preserve and gently lift stereo side", extremeSide >= offSide)
    }

    @Test
    fun ambientMixer_fireplaceAndCafeProduceBoundedDecorrelatedStereo() {
        for (kind in listOf(AmbientKind.Fireplace, AmbientKind.Cafe)) {
            val params = AmbientParams().apply { set(kind, 32) }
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
                assertTrue(frame[0].isFinite() && frame[1].isFinite())
                peak = maxOf(peak, abs(frame[0]), abs(frame[1]))
                sumSqL += frame[0] * frame[0]
                sumSqR += frame[1] * frame[1]
                val d = frame[0] - frame[1]
                diffSq += d * d
            }
            val rmsL = sqrt(sumSqL / 8000.0)
            val rmsR = sqrt(sumSqR / 8000.0)
            assertTrue("Expected audible stereo energy for $kind", rmsL > 0.0005 && rmsR > 0.0005)
            assertTrue("Expected decorrelated stereo for $kind", diffSq > 0.0001)
            assertTrue("Expected bounded peak for $kind, got $peak", peak < 0.85f)
        }
    }

    @Test
    fun audioSpectrum_handlesFloatAndSampleRateSwitchCleanly() {
        AudioSpectrum.reset()
        for (rate in listOf(44_100, 48_000, 96_000)) {
            val frames = 256
            val buf = ByteBuffer.allocate(frames * 2 * 4).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until frames) {
                val s = (0.18 * sin(2.0 * PI * 440.0 * i / rate) + 0.12 * sin(2.0 * PI * 3200.0 * i / rate)).toFloat()
                buf.putFloat(s)
                buf.putFloat(s)
            }
            buf.flip()
            val bands = AudioSpectrum.computeBands(buf, rate, 2, isFloat = true)!!
            assertEquals(AudioSpectrum.BAND_COUNT, bands.size)
            assertTrue("All bands finite and bounded at $rate Hz", bands.all { it.isFinite() && it in 0f..1f })
            assertTrue("Expected visible peak at $rate Hz", bands.max() > 0.50f)
        }
    }

    @Test
    fun audioPipelineStatus_formatsTelemetryLabels() {
        val f48 = AudioPipelineInfo(sampleRate = 48_000, isFloat = true, channels = 2)
        assertEquals("32-bit Float", f48.bitLabel)
        assertEquals("48 kHz", f48.khzLabel)
        val p44 = AudioPipelineInfo(sampleRate = 44_100, isFloat = false, channels = 2)
        assertEquals("16-bit PCM", p44.bitLabel)
        assertEquals("44.1 kHz", p44.khzLabel)
    }
}
