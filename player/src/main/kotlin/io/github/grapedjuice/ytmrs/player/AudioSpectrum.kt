package io.github.grapedjuice.ytmrs.player

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Allocation-light, real-time 24-band audio spectrum tap driven directly by decoded PCM frames
 * inside [SoundAudioProcessor]. Requires zero Android audio permissions and becomes a near-zero
 * cost no-op when no UI composable is collecting [bands].
 */
object AudioSpectrum {
    const val BAND_COUNT = 24
    private const val MIN_INTERVAL_MS = 32L

    private val _bands = MutableStateFlow(FloatArray(BAND_COUNT))
    val bands: StateFlow<FloatArray> = _bands.asStateFlow()

    private val smooth = FloatArray(BAND_COUNT)
    private val sampleBuf = FloatArray(256)
    private var lastEmitMs = 0L

    /** Log-spaced center frequencies from 55 Hz to 14 kHz for balanced musical spectrum bars. */
    private val centerHz = FloatArray(BAND_COUNT) { i ->
        val t = i.toFloat() / (BAND_COUNT - 1)
        (55.0 * Math.pow(255.0, t.toDouble())).toFloat()
    }

    /** Called on the playback audio thread with decoded PCM data; leaves [buffer]'s position intact. */
    fun feed(buffer: ByteBuffer, sampleRate: Int, channels: Int, isFloat: Boolean) {
        if (_bands.subscriptionCount.value <= 0) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastEmitMs < MIN_INTERVAL_MS) return
        val computed = computeBands(buffer, sampleRate, channels, isFloat) ?: return
        lastEmitMs = now
        val out = FloatArray(BAND_COUNT)
        for (i in 0 until BAND_COUNT) {
            val target = computed[i]
            val prev = smooth[i]
            val alpha = if (target > prev) 0.55f else 0.22f
            val next = (prev + (target - prev) * alpha).coerceIn(0f, 1f)
            smooth[i] = next
            out[i] = next
        }
        _bands.value = out
    }

    /** Pure, unit-testable 24-band Goertzel energy extractor on a read-only slice of [buffer]. */
    internal fun computeBands(buffer: ByteBuffer, sampleRate: Int, channels: Int, isFloat: Boolean): FloatArray? {
        if (sampleRate <= 0 || channels <= 0) return null
        val bytesPerSample = if (isFloat) 4 else 2
        val frameBytes = bytesPerSample * channels
        val remaining = buffer.remaining()
        val totalFrames = remaining / frameBytes
        if (totalFrames < 16) return null

        val count = min(sampleBuf.size, totalFrames)
        val stride = (totalFrames / count).coerceAtLeast(1)
        val startPos = buffer.position()

        // Downmix to mono normalized [-1f..1f] with a Hann window.
        val nMinus1 = (count - 1).coerceAtLeast(1)
        for (i in 0 until count) {
            val framePos = startPos + (i * stride) * frameBytes
            var mono = 0f
            for (ch in 0 until channels) {
                val p = framePos + ch * bytesPerSample
                mono += if (isFloat) {
                    buffer.getFloat(p)
                } else {
                    buffer.getShort(p) / 32768f
                }
            }
            mono /= channels
            val w = 0.5f * (1f - cos(2.0 * Math.PI * i / nMinus1).toFloat())
            sampleBuf[i] = mono * w
        }

        val effectiveRate = sampleRate.toFloat() / stride.toFloat()
        val nyquist = effectiveRate * 0.48f
        val result = FloatArray(BAND_COUNT)
        for (b in 0 until BAND_COUNT) {
            val freq = centerHz[b].coerceAtMost(nyquist)
            val omega = (2.0 * Math.PI * freq / effectiveRate)
            val coeff = (2.0 * cos(omega)).toFloat()
            var q1 = 0f
            var q2 = 0f
            for (i in 0 until count) {
                val q0 = coeff * q1 - q2 + sampleBuf[i]
                q2 = q1
                q1 = q0
            }
            val power = (q1 * q1 + q2 * q2 - coeff * q1 * q2).coerceAtLeast(0f)
            val mag = sqrt(power) / (count * 0.35f)
            // Log compression for smooth visual response across quiet and loud passages.
            val dbNorm = (ln(1f + mag * 14f) / ln(15f)).coerceIn(0f, 1f)
            // Slight treble lift so high-frequency cymbals remain lively.
            val tilt = 0.85f + 0.30f * (b.toFloat() / (BAND_COUNT - 1))
            result[b] = (dbNorm * tilt).coerceIn(0f, 1f)
        }
        return result
    }

    /** Clears active bars smoothly when playback resets or stops. */
    fun reset() {
        var any = false
        for (i in 0 until BAND_COUNT) {
            if (abs(smooth[i]) > 0.001f) any = true
            smooth[i] = 0f
        }
        if (any || _bands.value.any { it > 0f }) {
            _bands.value = FloatArray(BAND_COUNT)
        }
    }
}
