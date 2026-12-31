package io.github.grapedjuice.ytmrs.player

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Center-panned vocal attenuation strengths for Karaoke Mode inside [SoundChain].
 * Preserves bass (<250 Hz) and airy upper treble (>4 kHz) while gently attenuating center vocals.
 */
enum class KaraokeStrength(val key: String, val attenuation: Float) {
    Off("off", 0f),
    Soft("soft", 0.40f),
    Medium("medium", 0.65f),
    Strong("strong", 0.85f);

    companion object {
        fun fromKey(key: String?): KaraokeStrength = entries.firstOrNull { it.key == key } ?: Off
    }
}

/** Lock-free setting holder for [KaraokeFilter]. */
class KaraokeParams {
    @Volatile var strength: KaraokeStrength = KaraokeStrength.Off
}

/**
 * Allocation-free Mid-Side band-limited vocal reducer for stereo streams.
 * Isolates the vocal core (250 Hz – 4000 Hz) on the Mid channel via cascaded 2nd-order Butterworth
 * high-pass and low-pass biquads, then attenuates only that band on Mid while keeping Side intact.
 */
class KaraokeFilter(private val params: KaraokeParams, rate: Int) {
    private val sampleRate = rate.coerceAtLeast(8000).toDouble()
    private val step = 1f / (sampleRate.toFloat() * RAMP_MS / 1000f).coerceAtLeast(1f)

    // 2nd-order Butterworth HPF @ 250 Hz
    private val hpB0: Double
    private val hpB1: Double
    private val hpB2: Double
    private val hpA1: Double
    private val hpA2: Double

    // 2nd-order Butterworth LPF @ 4000 Hz
    private val lpB0: Double
    private val lpB1: Double
    private val lpB2: Double
    private val lpA1: Double
    private val lpA2: Double

    // Direct Form II Transposed states
    private var hpZ1 = 0.0
    private var hpZ2 = 0.0
    private var lpZ1 = 0.0
    private var lpZ2 = 0.0

    internal var mix = 0f
        private set

    init {
        val q = sqrt(0.5)
        // High-pass @ 250 Hz
        val wHp = 2.0 * PI * 250.0 / sampleRate
        val cosHp = cos(wHp)
        val alphaHp = sin(wHp) / (2.0 * q)
        val a0Hp = 1.0 + alphaHp
        hpB0 = ((1.0 + cosHp) * 0.5) / a0Hp
        hpB1 = -(1.0 + cosHp) / a0Hp
        hpB2 = ((1.0 + cosHp) * 0.5) / a0Hp
        hpA1 = (-2.0 * cosHp) / a0Hp
        hpA2 = (1.0 - alphaHp) / a0Hp

        // Low-pass @ 4000 Hz (clamped safely below Nyquist)
        val lpCut = minOf(4000.0, sampleRate * 0.42)
        val wLp = 2.0 * PI * lpCut / sampleRate
        val cosLp = cos(wLp)
        val alphaLp = sin(wLp) / (2.0 * q)
        val a0Lp = 1.0 + alphaLp
        lpB0 = ((1.0 - cosLp) * 0.5) / a0Lp
        lpB1 = (1.0 - cosLp) / a0Lp
        lpB2 = ((1.0 - cosLp) * 0.5) / a0Lp
        lpA1 = (-2.0 * cosLp) / a0Lp
        lpA2 = (1.0 - alphaLp) / a0Lp

        mix = params.strength.attenuation
    }

    val idle: Boolean get() = mix == 0f && params.strength == KaraokeStrength.Off

    /** Processes stereo front pair in-place. Returns true when audio was modified. */
    fun process(frame: FloatArray): Boolean {
        if (frame.size < 2) return false
        val target = params.strength.attenuation
        if (mix != target) {
            mix = if (mix < target) minOf(mix + step, target) else maxOf(mix - step, target)
        }
        if (mix <= 0f) return false

        val l = frame[0].toDouble()
        val r = frame[1].toDouble()
        val mid = 0.5 * (l + r)
        val side = 0.5 * (l - r)

        // Cascade HPF -> LPF on Mid channel to isolate vocal core
        val hpOut = hpB0 * mid + hpZ1
        hpZ1 = hpB1 * mid - hpA1 * hpOut + hpZ2
        hpZ2 = hpB2 * mid - hpA2 * hpOut

        val vocalMid = lpB0 * hpOut + lpZ1
        lpZ1 = lpB1 * hpOut - lpA1 * vocalMid + lpZ2
        lpZ2 = lpB2 * hpOut - lpA2 * vocalMid

        val midOut = mid - mix.toDouble() * vocalMid
        frame[0] = (midOut + side).toFloat()
        frame[1] = (midOut - side).toFloat()
        return true
    }

    private companion object {
        const val RAMP_MS = 60f
    }
}
