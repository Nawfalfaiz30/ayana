package io.github.grapedjuice.ytmrs.player

import kotlin.math.PI
import kotlin.math.sin

/**
 * Offline procedural ambient soundscape kinds synthesized in real time inside [SoundChain].
 * Zero external audio assets required (<20 KB code footprint, zero AudioFocus conflicts).
 */
enum class AmbientKind(val key: String) {
    Off("off"),
    Rain("rain"),
    Vinyl("vinyl"),
    Breeze("breeze");

    companion object {
        fun fromKey(key: String?): AmbientKind = entries.firstOrNull { it.key == key } ?: Off
    }
}

/** Lock-free packed settings for [AmbientMixer], written on UI thread and read on playback thread. */
class AmbientParams {
    @Volatile private var bits = 0

    /** [level]: 0 to 40 (percent). */
    fun set(kind: AmbientKind, level: Int) {
        val clamped = level.coerceIn(0, MAX_LEVEL)
        bits = (kind.ordinal and 0xff) or (clamped shl 8)
    }

    internal fun bits(): Int = bits

    companion object {
        const val MAX_LEVEL = 40
        const val DEFAULT_LEVEL = 22

        fun kind(bits: Int): AmbientKind = AmbientKind.entries.getOrElse(bits and 0xff) { AmbientKind.Off }
        fun level(bits: Int): Int = (bits shr 8) and 0xff
    }
}

/**
 * Allocation-free real-time float PCM ambient soundscape synthesizer mixed softly underneath music
 * right before [Limiter]. Uses decorrelated stereo xorshift noise shaped for rain, vinyl crackle,
 * or slow night breeze, gliding smoothly over [RAMP_MS] whenever switched so transitions never pop.
 */
class AmbientMixer(private val params: AmbientParams, rate: Int) {
    private val sampleRate = rate.coerceAtLeast(8000).toFloat()
    private val step = 1f / (sampleRate * RAMP_MS / 1000f).coerceAtLeast(1f)
    private val lfoStep = (2.0 * PI * 0.14 / sampleRate).toFloat()

    // Filter coefficients computed once for the stream's sample rate
    private val rainLp = alphaFor(2100f)
    private val rainBedLp = alphaFor(420f)
    private val rainHp = alphaFor(180f)
    private val dropDecay = 1f - alphaFor(42f)
    private val vinylLp = alphaFor(1350f)
    private val vinylHp = alphaFor(2800f)
    private val breezeLp = alphaFor(200f)
    private val dcBlock = 1f - alphaFor(25f)

    // Decorrelated stereo xorshift32 state
    private var rngL = 0x1A2B3C4D
    private var rngR = 0x5E6F7A8B

    // Rain pink-noise, warm distant rain bed & soft droplet states (L/R)
    private var p0L = 0f; private var p1L = 0f; private var p2L = 0f
    private var p0R = 0f; private var p1R = 0f; private var p2R = 0f
    private var rLpL = 0f; private var rLpR = 0f
    private var rBedL = 0f; private var rBedR = 0f
    private var rHpL = 0f; private var rHpR = 0f
    private var dropEnvL = 0f; private var dropEnvR = 0f

    // Vinyl surface & crackle states
    private var vLpL = 0f; private var vLpR = 0f
    private var vHpL = 0f; private var vHpR = 0f
    private var vLastL = 0f; private var vLastR = 0f

    // Breeze brown-noise & breathing LFO states
    private var bIntL = 0f; private var bIntR = 0f
    private var bDcL = 0f; private var bDcR = 0f
    private var lfoPhase = 0f

    private var bits = 0
    internal var activeKind: AmbientKind = AmbientKind.Off
        private set
    internal var gain = 0f
        private set

    init {
        bits = params.bits()
        activeKind = AmbientParams.kind(bits)
        gain = targetGain()
    }

    val idle: Boolean get() = gain == 0f && activeKind == AmbientKind.Off && params.bits() == bits

    private fun alphaFor(cutoffHz: Float): Float {
        val dt = 1f / sampleRate
        val rc = 1f / (2f * PI.toFloat() * cutoffHz)
        return (dt / (rc + dt)).coerceIn(0.0001f, 0.9999f)
    }

    private fun targetGain(): Float {
        val wantKind = AmbientParams.kind(bits)
        val level = AmbientParams.level(bits)
        if (wantKind == AmbientKind.Off || level <= 0) return 0f
        // If switching directly between two active ambient kinds, glide down to 0 first
        if (activeKind != AmbientKind.Off && activeKind != wantKind) return 0f
        // Max 40% maps to ~0.20 peak scale (-14 dBFS cozy layer beneath music)
        return (level / AmbientParams.MAX_LEVEL.toFloat()) * 0.22f
    }

    /** Adds synthesized ambient ambience into [frame]. Returns true when audio was modified. */
    fun process(frame: FloatArray): Boolean {
        val latest = params.bits()
        if (latest != bits) {
            bits = latest
            if (gain == 0f) activeKind = AmbientParams.kind(bits)
        }
        val target = targetGain()
        if (gain != target) {
            gain = if (gain < target) minOf(gain + step, target) else maxOf(gain - step, target)
            if (gain == 0f) activeKind = AmbientParams.kind(bits)
        }
        if (gain <= 0f || activeKind == AmbientKind.Off) return false

        val l: Float
        val r: Float
        when (activeKind) {
            AmbientKind.Rain -> {
                val nL = nextNoiseL()
                val nR = nextNoiseR()
                // 3-pole pink noise approximation + warm distant low-mid rain bed
                p0L = 0.997f * p0L + nL * 0.029f
                p1L = 0.985f * p1L + nL * 0.032f
                p2L = 0.950f * p2L + nL * 0.048f
                val pinkL = (p0L + p1L + p2L + nL * 0.11f) * 1.40f
                rLpL += rainLp * (pinkL - rLpL)
                rBedL += rainBedLp * (pinkL - rBedL)
                rHpL += rainHp * (rLpL - rHpL)
                val rainL = (rLpL - rHpL) * 0.72f + rBedL * 0.52f

                p0R = 0.997f * p0R + nR * 0.029f
                p1R = 0.985f * p1R + nR * 0.032f
                p2R = 0.950f * p2R + nR * 0.048f
                val pinkR = (p0R + p1R + p2R + nR * 0.11f) * 1.40f
                rLpR += rainLp * (pinkR - rLpR)
                rBedR += rainBedLp * (pinkR - rBedR)
                rHpR += rainHp * (rLpR - rHpR)
                val rainR = (rLpR - rHpR) * 0.72f + rBedR * 0.52f

                // Soft rounded raindrop splashes
                if ((rngL and 0x2FFF) == 0) dropEnvL = 0.34f
                if ((rngR and 0x2FFF) == 0) dropEnvR = 0.34f
                dropEnvL *= dropDecay
                dropEnvR *= dropDecay

                l = rainL + rLpL * dropEnvL * 0.45f
                r = rainR + rLpR * dropEnvR * 0.45f
            }

            AmbientKind.Vinyl -> {
                val nL = nextNoiseL()
                val nR = nextNoiseR()
                // Warm lo-fi surface floor
                vLpL += vinylLp * (nL - vLpL)
                vLpR += vinylLp * (nR - vLpR)
                // Sparse subtle crackle clicks
                val popL = if ((rngL and 0x7FFF) < 3) nL * 2.2f else 0f
                val popR = if ((rngR and 0x7FFF) < 3) nR * 2.2f else 0f
                vHpL = vinylHp * (vHpL + popL - vLastL)
                vLastL = popL
                vHpR = vinylHp * (vHpR + popR - vLastR)
                vLastR = popR

                l = vLpL * 0.45f + vHpL * 0.65f
                r = vLpR * 0.45f + vHpR * 0.65f
            }

            AmbientKind.Breeze -> {
                val nL = nextNoiseL()
                val nR = nextNoiseR()
                bIntL += breezeLp * (nL * 2.4f - bIntL)
                bIntR += breezeLp * (nR * 2.4f - bIntR)
                bDcL = dcBlock * bDcL + (1f - dcBlock) * bIntL
                bDcR = dcBlock * bDcR + (1f - dcBlock) * bIntR
                lfoPhase += lfoStep
                if (lfoPhase > 2f * PI.toFloat()) lfoPhase -= 2f * PI.toFloat()
                val swellL = 0.68f + 0.32f * sin(lfoPhase)
                val swellR = 0.68f + 0.32f * sin(lfoPhase + 1.1f)

                l = (bIntL - bDcL) * swellL * 1.6f
                r = (bIntR - bDcR) * swellR * 1.6f
            }

            AmbientKind.Off -> return false
        }

        frame[0] += l * gain
        if (frame.size > 1) frame[1] += r * gain
        return true
    }

    private fun nextNoiseL(): Float {
        var x = rngL
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        rngL = x
        return (x shr 8) * INV_24
    }

    private fun nextNoiseR(): Float {
        var x = rngR
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        rngR = x
        return (x shr 8) * INV_24
    }

    private companion object {
        const val RAMP_MS = 120f
        const val INV_24 = 1f / 8388608f
    }
}
