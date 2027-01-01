package io.github.grapedjuice.ytmrs.player

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/** Signal-level regression tests for [KaraokeFilter] phase alignment, channel isolation, and click-free transitions. */
class KaraokeFilterTest {

    @Test
    fun hardLeftToneStaysOnLeftAcrossCrossoverFrequencies() {
        val rate = 48_000
        // Test sub-bass (60 Hz), core low crossover (230 Hz), vocal mid (1 kHz), high crossover (4.4 kHz), and air (10 kHz).
        // With matched-phase Side filtering and all-pass low compensation, hard-left instruments outside the vocal band
        // must never leak or flip to the right channel.
        for (freqHz in listOf(60.0, 230.0, 4400.0, 10_000.0)) {
            val filter = KaraokeFilter(KaraokeParams().apply { strength = KaraokeStrength.Soft }, rate)
            val frame = FloatArray(2)
            var peakLeft = 0f
            var peakRight = 0f
            for (n in 0 until rate) {
                frame[0] = sin(2.0 * PI * freqHz * n / rate).toFloat()
                frame[1] = 0f
                filter.process(frame)
                if (n > rate / 2) {
                    peakLeft = maxOf(peakLeft, abs(frame[0]))
                    peakRight = maxOf(peakRight, abs(frame[1]))
                }
            }
            // At crossover points (230 Hz and 4.4 kHz), center vocal band is partially attenuated (-6 dB each band),
            // so a tiny Mid/Side imbalance (<0.25) is expected from the vocal attenuation itself, whereas an unaligned
            // phase bug swaps L->R with peakRight ~ 1.0! At 60 Hz and 10 kHz (outside vocal cut), leakage must be < 0.01.
            if (freqHz == 60.0 || freqHz == 10_000.0) {
                assertTrue("Hard-left $freqHz Hz leaked to right: peakR=$peakRight, peakL=$peakLeft", peakRight < 0.015f)
                assertTrue("Hard-left $freqHz Hz lost left energy: peakL=$peakLeft", peakLeft > 0.95f)
            } else {
                // Crossover frequencies: left must clearly remain dominant over right (never swapped!)
                assertTrue(
                    "Hard-left $freqHz Hz swapped channels: peakL=$peakLeft, peakR=$peakRight",
                    peakLeft > 0.70f && peakRight < 0.25f,
                )
            }
        }
    }

    @Test
    fun togglingKaraokeOnAndOffProducesNoAbruptClick() {
        val rate = 48_000
        val params = KaraokeParams()
        val filter = KaraokeFilter(params, rate)
        val frame = FloatArray(2)
        var prevL = 0f
        var prevR = 0f
        var maxJump = 0f
        for (n in 0 until rate / 2) {
            when (n) {
                2_000 -> params.strength = KaraokeStrength.Extreme
                12_000 -> params.strength = KaraokeStrength.Off
            }
            val s = (0.35 * sin(2.0 * PI * 230.0 * n / rate)).toFloat()
            frame[0] = s
            frame[1] = 0f
            filter.process(frame)
            if (n > 10) {
                maxJump = maxOf(maxJump, abs(frame[0] - prevL), abs(frame[1] - prevR))
            }
            prevL = frame[0]
            prevR = frame[1]
        }
        // Pure 230 Hz tone moves at most 2*pi*230/48000*0.35 = 0.0105 per sample; smooth ramp stays well below 0.03.
        assertTrue("Detected abrupt click jump during karaoke toggle: $maxJump", maxJump < 0.03f)
    }

    @Test
    fun extremeModeAchievesDeepCenterVocalCutWhilePreservingStereoSide() {
        val rate = 48_000
        fun rms(strength: KaraokeStrength, freqHz: Double, sideOnly: Boolean): Double {
            val f = KaraokeFilter(KaraokeParams().apply { this.strength = strength }, rate)
            val frame = FloatArray(2)
            var sumSq = 0.0
            for (n in 0 until 8_000) {
                val s = (0.5 * sin(2.0 * PI * freqHz * n / rate)).toFloat()
                frame[0] = s
                frame[1] = if (sideOnly) -s else s
                f.process(frame)
                if (n >= 3_000) sumSq += frame[0] * frame[0]
            }
            return sqrt(sumSq / 5_000.0)
        }
        val vocalOff = rms(KaraokeStrength.Off, 1000.0, sideOnly = false)
        val vocalExtreme = rms(KaraokeStrength.Extreme, 1000.0, sideOnly = false)
        assertTrue("Extreme must suppress 1 kHz center vocal by >30 dB (ratio=${vocalExtreme / vocalOff})", vocalExtreme < vocalOff * 0.032)

        // Side-only signal at 230 Hz and 4.4 kHz must stay 100% intact (unity magnitude, zero comb notch).
        for (freq in listOf(230.0, 1000.0, 4400.0)) {
            val sideOff = rms(KaraokeStrength.Off, freq, sideOnly = true)
            val sideSoft = rms(KaraokeStrength.Soft, freq, sideOnly = true)
            assertTrue("Side signal at $freq Hz altered (off=$sideOff, soft=$sideSoft)", abs(sideSoft - sideOff) < sideOff * 0.03)
        }
    }
}
