package io.github.grapedjuice.ytmrs.player

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Center-panned vocal attenuation strengths for Karaoke Mode inside [SoundChain].
 * Uses a phase-coherent 3-band Linkwitz-Riley 4th-order (LR4) crossover on the Mid channel:
 * `mid -> low (< fLo) + vocal (fLo..fHi) + air (> fHi)`, scaling only the vocal band by `(1 - mix)`.
 * Because the bands are split rather than subtracted against an unshifted signal, 100% ([Extreme])
 * achieves deep >35 dB center vocal suppression without phase-cancellation comb artifacts.
 */
enum class KaraokeStrength(val key: String, val attenuation: Float) {
    Off("off", 0f),
    Soft("soft", 0.45f),
    Medium("medium", 0.72f),
    Strong("strong", 0.88f),
    Extreme("extreme", 1.0f);

    val wideBand: Boolean get() = this == Extreme

    companion object {
        fun fromKey(key: String?): KaraokeStrength = entries.firstOrNull { it.key == key } ?: Off
    }
}

/** Lock-free setting holder for [KaraokeFilter]. */
class KaraokeParams {
    @Volatile var strength: KaraokeStrength = KaraokeStrength.Off
}

private class BiquadCoefs(
    val b0: Double,
    val b1: Double,
    val b2: Double,
    val a1: Double,
    val a2: Double,
) {
    companion object {
        private val BUTTERWORTH_Q = sqrt(0.5)

        fun highPass2(cutHz: Double, rate: Double): BiquadCoefs {
            val w = 2.0 * PI * cutHz.coerceIn(20.0, rate * 0.42) / rate
            val c = cos(w)
            val a = sin(w) / (2.0 * BUTTERWORTH_Q)
            val a0 = 1.0 + a
            return BiquadCoefs(
                b0 = ((1.0 + c) * 0.5) / a0,
                b1 = -(1.0 + c) / a0,
                b2 = ((1.0 + c) * 0.5) / a0,
                a1 = (-2.0 * c) / a0,
                a2 = (1.0 - a) / a0,
            )
        }

        fun lowPass2(cutHz: Double, rate: Double): BiquadCoefs {
            val w = 2.0 * PI * cutHz.coerceIn(20.0, rate * 0.44) / rate
            val c = cos(w)
            val a = sin(w) / (2.0 * BUTTERWORTH_Q)
            val a0 = 1.0 + a
            return BiquadCoefs(
                b0 = ((1.0 - c) * 0.5) / a0,
                b1 = (1.0 - c) / a0,
                b2 = ((1.0 - c) * 0.5) / a0,
                a1 = (-2.0 * c) / a0,
                a2 = (1.0 - a) / a0,
            )
        }

        /**
         * 2nd-order Butterworth all-pass matching the exact phase response of LR4 LP+HP at [cutHz],
         * keeping multi-band recombination phase-coherent across the full spectrum.
         */
        fun allPass2(cutHz: Double, rate: Double): BiquadCoefs {
            val w = 2.0 * PI * cutHz.coerceIn(20.0, rate * 0.44) / rate
            val c = cos(w)
            val a = sin(w) / (2.0 * BUTTERWORTH_Q)
            val a0 = 1.0 + a
            return BiquadCoefs(
                b0 = (1.0 - a) / a0,
                b1 = (-2.0 * c) / a0,
                b2 = 1.0,
                a1 = (-2.0 * c) / a0,
                a2 = (1.0 - a) / a0,
            )
        }
    }
}

/** Single 2nd-order Direct Form II Transposed biquad section. */
private class Biquad2(private val c: BiquadCoefs) {
    private var z1 = 0.0
    private var z2 = 0.0

    fun process(x: Double): Double {
        val y = c.b0 * x + z1
        z1 = c.b1 * x - c.a1 * y + z2
        z2 = c.b2 * x - c.a2 * y
        return y
    }

    fun reset() {
        z1 = 0.0
        z2 = 0.0
    }
}

/** Cascaded 2nd-order Butterworth pair forming a 24 dB/oct Linkwitz-Riley 4th-order section. */
private class Lr4Filter(private val c: BiquadCoefs) {
    private var z1a = 0.0; private var z2a = 0.0
    private var z1b = 0.0; private var z2b = 0.0

    fun process(x: Double): Double {
        val y1 = c.b0 * x + z1a
        z1a = c.b1 * x - c.a1 * y1 + z2a
        z2a = c.b2 * x - c.a2 * y1

        val y2 = c.b0 * y1 + z1b
        z1b = c.b1 * y1 - c.a1 * y2 + z2b
        z2b = c.b2 * y1 - c.a2 * y2
        return y2
    }

    fun reset() {
        z1a = 0.0; z2a = 0.0
        z1b = 0.0; z2b = 0.0
    }
}

/** Phase-coherent 3-band LR4 splitter: low (<fLo, all-pass aligned at fHi), vocal (fLo..fHi), air (>fHi). */
private class ThreeBandMidSplit(fLo: Double, fHi: Double, rate: Double) {
    private val loLp = Lr4Filter(BiquadCoefs.lowPass2(fLo, rate))
    private val loHp = Lr4Filter(BiquadCoefs.highPass2(fLo, rate))
    private val hiAp = Biquad2(BiquadCoefs.allPass2(fHi, rate))
    private val hiLp = Lr4Filter(BiquadCoefs.lowPass2(fHi, rate))
    private val hiHp = Lr4Filter(BiquadCoefs.highPass2(fHi, rate))

    /** Splits [signal] and recombines with vocal band scaled by `1 - attenuation` with matched phase. */
    fun process(signal: Double, attenuation: Double): Double {
        val low = hiAp.process(loLp.process(signal))
        val upper = loHp.process(signal)
        val vocal = hiLp.process(upper)
        val air = hiHp.process(upper)
        return low + air + vocal * (1.0 - attenuation)
    }

    fun reset() {
        loLp.reset()
        loHp.reset()
        hiAp.reset()
        hiLp.reset()
        hiHp.reset()
    }
}

/**
 * Allocation-free LR4 3-band Mid-Side vocal reducer for stereo streams.
 * Standard modes split at 230 Hz and 4400 Hz to keep bass and bright percussion untouched.
 * [KaraokeStrength.Extreme] crossfades smoothly into a wider 160 Hz - 7500 Hz 100% vocal cut with
 * gentle Side compensation (+12%) so stereo accompaniment stays lively and full.
 */
class KaraokeFilter(private val params: KaraokeParams, rate: Int) {
    private val sampleRate = rate.coerceAtLeast(8000).toDouble()
    private val step = 1f / (sampleRate.toFloat() * RAMP_MS / 1000f).coerceAtLeast(1f)

    private val coreMid = ThreeBandMidSplit(230.0, 4400.0, sampleRate)
    private val wideMid = ThreeBandMidSplit(160.0, 7500.0, sampleRate)
    // Matched-phase Side splitters (attenuation = 0.0) prevent stereo channel swap around 230 Hz and 4.4 kHz.
    private val coreSide = ThreeBandMidSplit(230.0, 4400.0, sampleRate)
    private val wideSide = ThreeBandMidSplit(160.0, 7500.0, sampleRate)

    internal var mix = 0f
        private set
    internal var wideMix = 0f
        private set

    init {
        val s = params.strength
        mix = s.attenuation
        wideMix = if (s.wideBand) 1f else 0f
    }

    val idle: Boolean get() = mix == 0f && wideMix == 0f && params.strength == KaraokeStrength.Off

    /** Clears filter history on seek or bypass transitions. */
    fun reset() {
        coreMid.reset()
        wideMid.reset()
        coreSide.reset()
        wideSide.reset()
    }

    /** Processes stereo front pair in-place. Returns true when audio was modified. */
    fun process(frame: FloatArray): Boolean {
        if (frame.size < 2) return false
        val wanted = params.strength
        val targetMix = wanted.attenuation
        val targetWide = if (wanted.wideBand) 1f else 0f
        if (mix != targetMix) {
            mix = if (mix < targetMix) minOf(mix + step, targetMix) else maxOf(mix - step, targetMix)
        }
        if (wideMix != targetWide) {
            wideMix = if (wideMix < targetWide) minOf(wideMix + step, targetWide) else maxOf(wideMix - step, targetWide)
        }
        if (mix <= 0f) return false

        val l = frame[0].toDouble()
        val r = frame[1].toDouble()
        val mid = 0.5 * (l + r)
        val side = 0.5 * (l - r)

        val att = mix.toDouble()
        val wm = wideMix.toDouble()
        val coreM = coreMid.process(mid, att)
        val wideM = wideMid.process(mid, att)
        val midOut = coreM + wm * (wideM - coreM)

        val coreS = coreSide.process(side, 0.0)
        val wideS = wideSide.process(side, 0.0)
        val sideAligned = coreS + wm * (wideS - coreS)

        // Gentle Side lift (+12% max in Extreme) keeps stereo guitars/keys/synths rich when Mid vocal band is fully muted.
        val sideGain = 1.0 + 0.12 * wm * att
        val sideOut = sideAligned * sideGain

        // Smooth dry/wet crossfade below Soft attenuation avoids phase-jump clicks when toggling Karaoke on/off.
        val wet = (mix / KaraokeStrength.Soft.attenuation).coerceIn(0f, 1f).toDouble()
        val outL = midOut + sideOut
        val outR = midOut - sideOut
        frame[0] = (l + wet * (outL - l)).toFloat()
        frame[1] = (r + wet * (outR - r)).toFloat()
        return true
    }

    private companion object {
        const val RAMP_MS = 60f
    }
}
