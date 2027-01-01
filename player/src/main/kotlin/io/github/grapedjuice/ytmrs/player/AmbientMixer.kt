package io.github.grapedjuice.ytmrs.player

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.sin

/**
 * Offline procedural ambient soundscape kinds synthesized in real time inside [SoundChain]
 * or standalone during Focus/Study mode when music is paused.
 * Zero external audio assets required (<25 KB code footprint, zero AudioFocus conflicts).
 */
enum class AmbientKind(val key: String) {
    Off("off"),
    Rain("rain"),
    Vinyl("vinyl"),
    Breeze("breeze"),
    Fireplace("fireplace"),
    Cafe("cafe");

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
 * night breeze, warm fireplace crackle, or distant cafe murmur, gliding smoothly over [RAMP_MS].
 */
class AmbientMixer(private val params: AmbientParams, rate: Int) {
    private val sampleRate = rate.coerceAtLeast(8000).toFloat()
    private val step = 1f / (sampleRate * RAMP_MS / 1000f).coerceAtLeast(1f)
    private val lfoStep = (2.0 * PI * 0.14 / sampleRate).toFloat()
    private val cafeLfoStep = (2.0 * PI * 0.27 / sampleRate).toFloat()

    // Filter coefficients computed once for the stream's sample rate
    private val rainLp = alphaFor(2100f)
    private val rainBedLp = alphaFor(420f)
    private val rainHp = alphaFor(180f)
    private val dropDecay = 1f - alphaFor(42f)
    private val vinylLp = alphaFor(1350f)
    private val vinylHp = alphaFor(2800f)
    private val breezeLp = alphaFor(200f)
    private val fireBedLp = alphaFor(150f)
    private val fireMidLp = alphaFor(680f)
    private val fireCrackDecay = 1f - alphaFor(65f)
    private val cafeLowLp = alphaFor(920f)
    private val cafeHp = alphaFor(210f)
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
    private var lfoPhaseR = 0f

    // Fireplace warm rumble + wood ember crackle states
    private var fBedL = 0f; private var fBedR = 0f
    private var fMidL = 0f; private var fMidR = 0f
    private var fCrackL = 0f; private var fCrackR = 0f

    // Cafe distant warm room murmur states
    private var cLpL = 0f; private var cLpR = 0f
    private var cHpL = 0f; private var cHpR = 0f
    private var cafePhase = 0f
    private var cafePhaseR = 0f
    private val twoPi = (2.0 * PI).toFloat()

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
        // Max 40% maps to ~0.22 peak scale (-13 dBFS cozy layer beneath music)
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
                vLpL += vinylLp * (nL - vLpL)
                vLpR += vinylLp * (nR - vLpR)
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

            AmbientKind.Fireplace -> {
                val nL = nextNoiseL()
                val nR = nextNoiseR()
                // Deep hearth rumble + flickering mid warmth + soft ember snaps
                fBedL += fireBedLp * (nL * 2.6f - fBedL)
                fBedR += fireBedLp * (nR * 2.6f - fBedR)
                fMidL += fireMidLp * (nL - fMidL)
                fMidR += fireMidLp * (nR - fMidR)
                lfoPhase += lfoStep * 2.3f
                if (lfoPhase >= twoPi) lfoPhase -= twoPi
                lfoPhaseR += lfoStep * 2.3f * 1.37f
                if (lfoPhaseR >= twoPi) lfoPhaseR -= twoPi
                val flickerL = 0.72f + 0.28f * sin(lfoPhase)
                val flickerR = 0.72f + 0.28f * sin(lfoPhaseR + 0.8f)

                if ((rngL and 0x3FFF) == 0) fCrackL = 0.68f
                if ((rngR and 0x3FFF) == 0) fCrackR = 0.68f
                fCrackL *= fireCrackDecay
                fCrackR *= fireCrackDecay

                val snapL = (nL - fMidL) * fCrackL * 0.85f
                val snapR = (nR - fMidR) * fCrackR * 0.85f
                l = fBedL * flickerL * 1.35f + fMidL * 0.22f + snapL
                r = fBedR * flickerR * 1.35f + fMidR * 0.22f + snapR
            }

            AmbientKind.Cafe -> {
                val nL = nextNoiseL()
                val nR = nextNoiseR()
                // Soft pink-weighted warm room ambience modulated slowly like distant conversation murmur
                p0L = 0.996f * p0L + nL * 0.032f
                p1L = 0.980f * p1L + nL * 0.038f
                val pinkL = (p0L + p1L + nL * 0.08f) * 1.3f
                cLpL += cafeLowLp * (pinkL - cLpL)
                cHpL += cafeHp * (cLpL - cHpL)

                p0R = 0.996f * p0R + nR * 0.032f
                p1R = 0.980f * p1R + nR * 0.038f
                val pinkR = (p0R + p1R + nR * 0.08f) * 1.3f
                cLpR += cafeLowLp * (pinkR - cLpR)
                cHpR += cafeHp * (cLpR - cHpR)

                cafePhase += cafeLfoStep
                if (cafePhase >= twoPi) cafePhase -= twoPi
                cafePhaseR += cafeLfoStep * 1.61f
                if (cafePhaseR >= twoPi) cafePhaseR -= twoPi
                val murmurL = 0.78f + 0.22f * sin(cafePhase)
                val murmurR = 0.78f + 0.22f * sin(cafePhaseR + 1.4f)

                l = (cLpL - cHpL) * murmurL * 0.85f + cLpL * 0.30f
                r = (cLpR - cHpR) * murmurR * 0.85f + cLpR * 0.30f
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

/**
 * Lightweight standalone PCM ambient runner for Focus / Study Mode when music is paused.
 * Synthesizes via [AmbientMixer] on a dedicated background thread using Android's native
 * float [AudioTrack]. Each session owns an isolated stop token to avoid stop/start races
 * and requests transient-safe AudioFocus when a [context] is supplied.
 */
class StandaloneAmbientPlayer(
    private val params: AmbientParams,
    private val context: Context? = null,
) {
    private class Session {
        val alive = AtomicBoolean(true)
        @Volatile var pausedByFocus = false
        @Volatile var thread: Thread? = null
    }

    private val lock = Any()
    private var activeSession: Session? = null

    fun isRunning(): Boolean = synchronized(lock) { activeSession?.alive?.get() == true }

    fun setActive(active: Boolean) {
        if (active) start() else stop()
    }

    fun start() {
        val session: Session
        synchronized(lock) {
            if (activeSession?.alive?.get() == true) return
            session = Session()
            activeSession = session
        }

        val audioManager = runCatching { context?.applicationContext?.getSystemService(AudioManager::class.java) }.getOrNull()
        val audioAttrs = runCatching {
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        }.getOrNull()
        val focusRequest = if (audioManager != null && audioAttrs != null) {
            runCatching {
                val listener = AudioManager.OnAudioFocusChangeListener { change ->
                    when (change) {
                        AudioManager.AUDIOFOCUS_LOSS -> stopSession(session)
                        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
                        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> session.pausedByFocus = true
                        AudioManager.AUDIOFOCUS_GAIN -> session.pausedByFocus = false
                    }
                }
                AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(audioAttrs)
                    .setOnAudioFocusChangeListener(listener)
                    .build()
            }.getOrNull()
        } else {
            null
        }

        val t = Thread({
            var hasFocus = false
            if (audioManager != null && focusRequest != null) {
                val res = runCatching { audioManager.requestAudioFocus(focusRequest) }.getOrDefault(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
                if (res != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                    clearSession(session)
                    return@Thread
                }
                hasFocus = true
            }
            val rate = 48_000
            val channels = 2
            val minBuf = runCatching {
                AudioTrack.getMinBufferSize(
                    rate,
                    AudioFormat.CHANNEL_OUT_STEREO,
                    AudioFormat.ENCODING_PCM_FLOAT,
                )
            }.getOrDefault(4096).coerceAtLeast(4096)
            val track = if (audioAttrs != null) {
                runCatching {
                    AudioTrack.Builder()
                        .setAudioAttributes(audioAttrs)
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                                .setSampleRate(rate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                                .build(),
                        )
                        .setBufferSizeInBytes(minBuf * 2)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build()
                }.getOrNull()
            } else null
            if (track == null || track.state != AudioTrack.STATE_INITIALIZED) {
                track?.release()
                if (hasFocus && audioManager != null && focusRequest != null) {
                    try { audioManager.abandonAudioFocusRequest(focusRequest) } catch (_: Throwable) {}
                }
                clearSession(session)
                return@Thread
            }
            val mixer = AmbientMixer(params, rate)
            val blockFrames = 512
            val pcm = FloatArray(blockFrames * channels)
            val frame = FloatArray(channels)
            try {
                track.play()
                while (session.alive.get()) {
                    if (session.pausedByFocus) {
                        Thread.sleep(60)
                        continue
                    }
                    var any = false
                    for (i in 0 until blockFrames) {
                        frame[0] = 0f
                        frame[1] = 0f
                        if (mixer.process(frame)) any = true
                        pcm[i * 2] = (frame[0] * 1.45f).coerceIn(-0.95f, 0.95f)
                        pcm[i * 2 + 1] = (frame[1] * 1.45f).coerceIn(-0.95f, 0.95f)
                    }
                    if (!any) {
                        Thread.sleep(40)
                    } else {
                        track.write(pcm, 0, pcm.size, AudioTrack.WRITE_BLOCKING)
                    }
                }
            } catch (_: InterruptedException) {
            } finally {
                try {
                    track.pause()
                    track.flush()
                    track.release()
                } catch (_: IllegalStateException) {
                }
                if (hasFocus && audioManager != null && focusRequest != null) {
                    try { audioManager.abandonAudioFocusRequest(focusRequest) } catch (_: Throwable) {}
                }
                clearSession(session)
            }
        }, "AyanaFocusAmbient").apply { isDaemon = true }

        synchronized(lock) {
            if (activeSession === session && session.alive.get()) {
                session.thread = t
                t.start()
            }
        }
    }

    fun stop() {
        val current = synchronized(lock) {
            val s = activeSession
            activeSession = null
            s
        }
        current?.let {
            it.alive.set(false)
            it.thread?.interrupt()
        }
    }

    private fun stopSession(session: Session) {
        synchronized(lock) {
            if (activeSession === session) activeSession = null
        }
        session.alive.set(false)
        session.thread?.interrupt()
    }

    private fun clearSession(session: Session) {
        session.alive.set(false)
        synchronized(lock) {
            if (activeSession === session) activeSession = null
        }
    }
}
