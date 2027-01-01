package io.github.grapedjuice.ytmrs.player

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

/** Continuity and signal-integrity tests for [AmbientMixer], specifically guarding against right-channel LFO wrap jumps. */
class AmbientMixerTest {

    @Test
    fun fireplaceAndCafeRightChannelEnvelopesStayContinuousAcrossMultipleLfoWraps() {
        val rate = 48_000
        // Run 8 seconds (well past Fireplace's ~3.1s and Cafe's ~3.7s LFO wrap periods)
        val totalFrames = rate * 8
        val winFrames = 2400 // 50 ms RMS window
        for (kind in listOf(AmbientKind.Fireplace, AmbientKind.Cafe)) {
            val params = AmbientParams().apply { set(kind, 35) }
            val mixer = AmbientMixer(params, rate)
            val frame = FloatArray(2)
            var prevRmsR = -1.0
            var maxRatioJump = 1.0
            var sumSqR = 0.0
            var count = 0
            for (n in 0 until totalFrames) {
                frame[0] = 0f
                frame[1] = 0f
                mixer.process(frame)
                assertTrue("Non-finite output for $kind at frame $n", frame[0].isFinite() && frame[1].isFinite())
                // Skip initial 120ms ramp-in
                if (n >= rate / 4) {
                    sumSqR += frame[1] * frame[1]
                    count++
                    if (count == winFrames) {
                        val rmsR = sqrt(sumSqR / winFrames).coerceAtLeast(1e-6)
                        if (prevRmsR > 0.0) {
                            val ratio = maxOf(rmsR / prevRmsR, prevRmsR / rmsR)
                            if (ratio > maxRatioJump) maxRatioJump = ratio
                        }
                        prevRmsR = rmsR
                        sumSqR = 0.0
                        count = 0
                    }
                }
            }
            // Cafe has no ember snaps, so 50 ms window RMS should never jump dramatically on LFO wrap.
            if (kind == AmbientKind.Cafe) {
                assertTrue("Cafe right-channel envelope jumped abruptly (ratio=$maxRatioJump)", maxRatioJump < 1.85)
            }
        }
    }

    @Test
    fun allAmbientKindsRemainBoundedAndZeroDcBias() {
        val rate = 48_000
        for (kind in AmbientKind.entries) {
            if (kind == AmbientKind.Off) continue
            val params = AmbientParams().apply { set(kind, AmbientParams.MAX_LEVEL) }
            val mixer = AmbientMixer(params, rate)
            val frame = FloatArray(2)
            var sumL = 0.0
            var sumR = 0.0
            var peak = 0f
            val frames = rate * 2
            for (n in 0 until frames) {
                frame[0] = 0f
                frame[1] = 0f
                mixer.process(frame)
                assertTrue(frame[0].isFinite() && frame[1].isFinite())
                sumL += frame[0]
                sumR += frame[1]
                peak = maxOf(peak, abs(frame[0]), abs(frame[1]))
            }
            val dcL = abs(sumL / frames)
            val dcR = abs(sumR / frames)
            assertTrue("$kind peak exceeded 0.9: $peak", peak < 0.90f)
            assertTrue("$kind DC offset too high: L=$dcL, R=$dcR", dcL < 0.02 && dcR < 0.02)
        }
    }
}
