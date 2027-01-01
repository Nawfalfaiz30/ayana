package io.github.grapedjuice.ytmrs.player

import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * What the music goes through in the app, as the settings want it: written by the UI, read by
 * the sound chain of every player there is.
 */
class SoundParams(val eq: EqParams = EqParams()) {
    val reverb = ReverbParams()
    val stereo = StereoParams()
    val night = NightParams()
    val karaoke = KaraokeParams()
    val ambient = AmbientParams()

    /** What a song is turned up by for normalization (a factor, 1 or more), by its id. Asked on the playback thread at each song's start, and again after [levelsChanged]. */
    @Volatile var raise: (String) -> Float = { 1f }
    private val levels = AtomicInteger()

    /** [raise] answers differently now: another normalization, or a song's loudness became known. */
    fun levelsChanged() {
        levels.incrementAndGet()
    }

    internal fun levels(): Int = levels.get()
}

/** Samples in a buffer, 16-bit or float in the buffer's own byte order; 1 is full scale. A 16-bit sample comes back out as it was. */
internal object Pcm {
    fun get(from: ByteBuffer, float: Boolean): Float = if (float) from.getFloat() else from.getShort() / 32768f

    fun put(to: ByteBuffer, sample: Float, float: Boolean, dither: Float = 0f) {
        if (float) {
            to.putFloat(sample)
        } else {
            val scaled = sample * 32768f + dither
            to.putShort(scaled.roundToInt().coerceIn(-32768, 32767).toShort())
        }
    }
}

/**
 * One player's sound: the equalizer, the reverb, the two sides ([Stereo]), how far the song is
 * turned up, [Night] and the [Limiter], in the desktop's order, a frame at a time and in float
 * in between, so nothing clips on the way. With every effect off the music is copied through as it
 * is, bit for bit. All of it is made here, once per stream: nothing is allocated while it plays.
 */
class SoundChain(params: SoundParams, rate: Int, private val channels: Int, private val float: Boolean) {
    private val eq = Eq(params.eq, rate, channels)
    private val karaoke = KaraokeFilter(params.karaoke, rate)
    private val reverb = Reverb(params.reverb, rate)
    private val stereo = Stereo(params.stereo, rate)
    private val night = Night(params.night, rate, channels)
    private val ambient = AmbientMixer(params.ambient, rate)
    private val limiter = Limiter(rate, channels)
    private val frame = FloatArray(channels)
    private val frameSize = channels * (if (float) 4 else 2)
    // Per-channel HP-TPDF dither state for clean 16-bit fallback quantization without L/R cross-correlation.
    private var ditherRng = 0x6D2B79F5
    private val lastDither = FloatArray(channels.coerceAtLeast(1))

    /** What the song is turned up by, and what it is gliding to. */
    private var level = 1f
    private var levelTo = 1f
    private val levelStep = 1f / (rate * LEVEL_MS / 1000f).coerceAtLeast(1f)

    /** Every effect is off and done. */
    val idle: Boolean get() = level == 1f && levelTo == 1f && eq.idle && (channels < 2 || karaoke.idle) && reverb.idle && (channels < 2 || stereo.idle) && night.idle && ambient.idle && limiter.idle

    /** Turns the song up by [factor]: at once for the first one ([now]), else over a moment. */
    fun turnUp(factor: Float, now: Boolean) {
        levelTo = factor
        if (now) level = factor
    }

    /** The most bytes [process] writes for [size] of them, and [drain] for none. */
    fun room(size: Int): Int = size + limiter.lookahead * frameSize

    /** The whole frames of [input] through the effects into [output], the last couple of milliseconds held back for later. */
    fun process(input: ByteBuffer, output: ByteBuffer) {
        if (idle && input.remaining() / frameSize > limiter.lookahead) return limiter.pass(input, output, float)
        while (input.remaining() >= frameSize) {
            for (c in 0 until channels) frame[c] = Pcm.get(input, float)
            if (limiter.process(frame, effects())) put(output)
        }
    }

    /** What is still held back, once the music has ended. */
    fun drain(output: ByteBuffer) {
        while (limiter.drain(frame)) put(output)
    }

    /** The music jumped somewhere else: what is held back is not heard. The effects ring on. */
    fun jump() {
        limiter.drop()
        karaoke.reset()
        lastDither.fill(0f)
    }

    /** The frame through each effect that is on. True when it may be past full scale now. */
    private fun effects(): Boolean {
        var loud = false
        if (!eq.idle) {
            for (c in 0 until channels) frame[c] = eq.process(frame[c], c)
            loud = eq.active
        }
        // A broken sample would stay in the effects for good.
        for (c in 0 until channels) if (!frame[c].isFinite()) frame[c] = 0f
        if (channels > 1 && !karaoke.idle && karaoke.process(frame)) loud = true
        if (!reverb.idle && reverb.process(frame)) loud = true
        if (channels > 1 && !stereo.idle) {
            stereo.process(frame)
            if (stereo.boosts) loud = true
        }
        if (level != levelTo) level = if (level < levelTo) min(level + levelStep, levelTo) else max(level - levelStep, levelTo)
        if (level != 1f) {
            for (c in 0 until channels) frame[c] *= level
            loud = true
        }
        if (!night.idle) {
            night.process(frame)
            // Its gain takes a moment to come down, and less bass can mean higher peaks.
            loud = true
        }
        if (!ambient.idle && ambient.process(frame)) loud = true
        return loud
    }

    private fun put(output: ByteBuffer) {
        if (float) {
            for (c in 0 until channels) Pcm.put(output, frame[c], true)
            return
        }
        for (c in 0 until channels) {
            val s = frame[c]
            // Digital silence and idle passthrough stay bit-clean (zero noise floor on silence).
            val dither = if (idle || kotlin.math.abs(s) < 1e-6f) 0f else nextTpdf(c)
            Pcm.put(output, s, false, dither)
        }
    }

    /** Per-channel high-pass Triangular PDF dither in [-1, 1] LSB keeping L/R quantization noise decorrelated. */
    private fun nextTpdf(channel: Int): Float {
        var x = ditherRng
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        ditherRng = x
        val r = (x ushr 8) * (1f / 16777216f) - 0.5f
        val tri = r - lastDither[channel]
        lastDither[channel] = r
        return tri
    }

    private companion object {
        /** How long it takes to turn a song up twice as loud. */
        const val LEVEL_MS = 50f
    }
}
