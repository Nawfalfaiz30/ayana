package io.github.grapedjuice.ytmrs.player

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Zero-allocation-hotpath real-time 24-band audio spectrum tap driven directly by decoded PCM frames
 * inside [SoundAudioProcessor]. Precomputes Hann window tables and per-sampleRate Goertzel coefficients
 * to keep the ExoPlayer audio playback thread free of GC pressure and repeated trigonometry.
 */
object AudioSpectrum {
    const val BAND_COUNT = 24
    private const val MIN_INTERVAL_MS = 32L
    private const val MAX_WINDOW = 256

    private val _bands = MutableStateFlow(FloatArray(BAND_COUNT))
    val bands: StateFlow<FloatArray> = _bands.asStateFlow()

    /** Lock-free live vocal-band envelope (0..1) for audio-reactive anime kinetic lyrics. */
    @Volatile
    var vocalEnergy: Float = 0f
        private set

    /** Lock-free live low-end beat envelope (0..1) for rhythmic lyric accents. */
    @Volatile
    var beatEnergy: Float = 0f
        private set

    private val pulseListeners = AtomicInteger(0)

    /** Keeps live vocal/beat envelopes active while kinetic lyrics are visible and playing. */
    fun acquirePulse() {
        pulseListeners.incrementAndGet()
    }

    /** Releases a kinetic lyrics listener; clears envelopes when no visualizers remain. */
    fun releasePulse() {
        val left = pulseListeners.decrementAndGet().coerceAtLeast(0)
        if (left == 0 && _bands.subscriptionCount.value <= 0) {
            vocalEnergy = 0f
            beatEnergy = 0f
        }
    }

    private val smooth = FloatArray(BAND_COUNT)
    private val sampleBuf = FloatArray(MAX_WINDOW)
    private val rawMags = FloatArray(BAND_COUNT)
    private val workResult = FloatArray(BAND_COUNT)
    // Double-buffered immutable-to-reader publish slots so StateFlow always observes a fresh reference
    // without allocating 90 FloatArrays per second on the audio playback thread.
    private val emitA = FloatArray(BAND_COUNT)
    private val emitB = FloatArray(BAND_COUNT)
    private var useA = true

    private var lastEmitMs = 0L
    private var peakFollow = 0.08f

    // Cached Hann window & Goertzel coefficients (rebuilt only when sampleRate or frame count changes)
    private var cachedHannCount = -1
    private val hannTable = FloatArray(MAX_WINDOW)
    private var cachedRate = -1
    private val goertzelCoeffs = FloatArray(BAND_COUNT)

    /** Log-spaced center frequencies from 55 Hz to 14 kHz for balanced musical spectrum bars. */
    private val centerHz = FloatArray(BAND_COUNT) { i ->
        val t = i.toFloat() / (BAND_COUNT - 1)
        (55.0 * 255.0.pow(t.toDouble())).toFloat()
    }

    /** Precomputed treble tilt compensation per band. */
    private val bandTilt = FloatArray(BAND_COUNT) { b ->
        0.90f + 0.95f * (b.toFloat() / (BAND_COUNT - 1))
    }

    private val invLnScale = 1f / ln(8.5f)

    private fun ensureTables(sampleRate: Int, count: Int) {
        if (cachedHannCount != count) {
            val denom = (count - 1).coerceAtLeast(1)
            val twoPi = 2.0 * Math.PI
            for (i in 0 until count) {
                hannTable[i] = (0.5 * (1.0 - cos(twoPi * i / denom))).toFloat()
            }
            cachedHannCount = count
        }
        if (cachedRate != sampleRate) {
            val effectiveRate = sampleRate.toDouble()
            val nyquist = effectiveRate * 0.46
            val twoPi = 2.0 * Math.PI
            for (b in 0 until BAND_COUNT) {
                val freq = min(centerHz[b].toDouble(), nyquist)
                goertzelCoeffs[b] = (2.0 * cos(twoPi * freq / effectiveRate)).toFloat()
            }
            cachedRate = sampleRate
        }
    }

    /** Called on the playback audio thread with decoded PCM data; leaves [buffer]'s position intact. */
    fun feed(buffer: ByteBuffer, sampleRate: Int, channels: Int, isFloat: Boolean) {
        if (_bands.subscriptionCount.value <= 0 && pulseListeners.get() <= 0) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastEmitMs < MIN_INTERVAL_MS) return
        val computed = computeBandsInto(buffer, sampleRate, channels, isFloat, workResult)
        if (!computed) return
        lastEmitMs = now
        val out = if (useA) emitA else emitB
        useA = !useA
        var beatSum = 0f
        var vocalSum = 0f
        for (i in 0 until BAND_COUNT) {
            val target = workResult[i]
            val prev = smooth[i]
            val alpha = if (target > prev) 0.62f else 0.24f
            val next = (prev + (target - prev) * alpha).coerceIn(0f, 1f)
            smooth[i] = next
            out[i] = next
            if (i in 0..4) beatSum += next
            if (i in 6..15) vocalSum += next
        }
        val targetBeat = (beatSum / 5f).coerceIn(0f, 1f)
        val targetVocal = (vocalSum / 10f).coerceIn(0f, 1f)
        beatEnergy = beatEnergy + (targetBeat - beatEnergy) * if (targetBeat > beatEnergy) 0.58f else 0.22f
        vocalEnergy = vocalEnergy + (targetVocal - vocalEnergy) * if (targetVocal > vocalEnergy) 0.55f else 0.20f
        if (_bands.subscriptionCount.value > 0) {
            _bands.value = out
        }
    }

    /** Pure, unit-testable 24-band Goertzel energy extractor returning a snapshot copy. */
    internal fun computeBands(buffer: ByteBuffer, sampleRate: Int, channels: Int, isFloat: Boolean): FloatArray? {
        val dst = FloatArray(BAND_COUNT)
        return if (computeBandsInto(buffer, sampleRate, channels, isFloat, dst)) dst else null
    }

    private fun computeBandsInto(
        buffer: ByteBuffer,
        sampleRate: Int,
        channels: Int,
        isFloat: Boolean,
        out: FloatArray,
    ): Boolean {
        if (sampleRate <= 0 || channels <= 0) return false
        val bytesPerSample = if (isFloat) 4 else 2
        val frameBytes = bytesPerSample * channels
        val remaining = buffer.remaining()
        val totalFrames = remaining / frameBytes
        if (totalFrames < 16) return false

        val count = min(MAX_WINDOW, totalFrames)
        ensureTables(sampleRate, count)

        val startPos = buffer.position()
        val invChannels = 1f / channels
        for (i in 0 until count) {
            val framePos = startPos + i * frameBytes
            var mono = 0f
            for (ch in 0 until channels) {
                val p = framePos + ch * bytesPerSample
                mono += if (isFloat) {
                    buffer.getFloat(p)
                } else {
                    buffer.getShort(p) * INV_SHORT
                }
            }
            sampleBuf[i] = mono * invChannels * hannTable[i]
        }

        val invNorm = 1f / (count * 0.25f)
        var framePeak = 0f
        for (b in 0 until BAND_COUNT) {
            val coeff = goertzelCoeffs[b]
            var q1 = 0f
            var q2 = 0f
            for (i in 0 until count) {
                val q0 = coeff * q1 - q2 + sampleBuf[i]
                q2 = q1
                q1 = q0
            }
            val power = (q1 * q1 + q2 * q2 - coeff * q1 * q2).coerceAtLeast(0f)
            val mag = sqrt(power) * invNorm * bandTilt[b]
            rawMags[b] = mag
            if (mag > framePeak) framePeak = mag
        }

        peakFollow = if (framePeak > peakFollow) {
            peakFollow + (framePeak - peakFollow) * 0.35f
        } else {
            (peakFollow * 0.985f).coerceAtLeast(0.035f)
        }
        val ref = peakFollow.coerceIn(0.035f, 0.55f)
        val invRef = 1f / ref

        for (b in 0 until BAND_COUNT) {
            val norm = (rawMags[b] * invRef).coerceIn(0f, 1.5f)
            out[b] = (ln(1f + norm * 7.5f) * invLnScale).coerceIn(0f, 1f)
        }
        return true
    }

    /** Clears active bars smoothly when playback resets or stops. */
    fun reset() {
        peakFollow = 0.08f
        vocalEnergy = 0f
        beatEnergy = 0f
        var any = false
        for (i in 0 until BAND_COUNT) {
            if (abs(smooth[i]) > 0.001f) any = true
            smooth[i] = 0f
        }
        if (any || _bands.value.any { it > 0f }) {
            val out = if (useA) emitA else emitB
            useA = !useA
            out.fill(0f)
            _bands.value = out
        }
    }

    private const val INV_SHORT = 1f / 32768f
}
