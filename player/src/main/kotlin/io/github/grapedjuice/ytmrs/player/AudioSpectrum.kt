package io.github.grapedjuice.ytmrs.player

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Real-time 24-band audio spectrum tap driven by post-DSP PCM frames inside [SoundAudioProcessor].
 * Uses a contiguous 1024-sample ring buffer + in-place radix-2 FFT (~46.9 Hz/bin at 48 kHz) so
 * sub-bass and mid-bass separate cleanly, protected by a non-blocking [AtomicBoolean] try-lock
 * for safe dual-player crossfade operation and publishing immutable snapshots to Compose UI.
 */
object AudioSpectrum {
    const val BAND_COUNT = 24
    private const val MIN_INTERVAL_MS = 32L
    internal const val FFT_SIZE = 1024
    private const val HALF_FFT = FFT_SIZE / 2
    private const val LOG2_FFT = 10

    private val _bands = MutableStateFlow(FloatArray(BAND_COUNT))
    val bands: StateFlow<FloatArray> = _bands.asStateFlow()

    /** Lock-free live vocal-band envelope (0..1) for audio-reactive lyrics. */
    @Volatile
    var vocalEnergy: Float = 0f
        private set

    /** Lock-free live low-end beat envelope (0..1) for rhythmic accents. */
    @Volatile
    var beatEnergy: Float = 0f
        private set

    private val pulseListeners = AtomicInteger(0)
    private val busy = AtomicBoolean(false)

    /** Keeps live vocal/beat envelopes active while reactive lyrics are visible and playing. */
    fun acquirePulse() {
        pulseListeners.incrementAndGet()
    }

    /** Releases a listener; clears envelopes when no visualizers remain. */
    fun releasePulse() {
        val left = pulseListeners.decrementAndGet().coerceAtLeast(0)
        if (left == 0 && _bands.subscriptionCount.value <= 0) {
            vocalEnergy = 0f
            beatEnergy = 0f
        }
    }

    // Ring buffer & FFT scratch arrays (accessed only while [busy] is held)
    private val ring = FloatArray(FFT_SIZE)
    private var ringPos = 0
    private var ringFilled = 0
    private var ringRate = -1

    private val fftRe = FloatArray(FFT_SIZE)
    private val fftIm = FloatArray(FFT_SIZE)
    private val binMag = FloatArray(HALF_FFT)
    private val rawMags = FloatArray(BAND_COUNT)
    private val workResult = FloatArray(BAND_COUNT)
    private val smooth = FloatArray(BAND_COUNT)

    private var lastEmitMs = 0L
    private var peakFollow = 0.08f

    // Precomputed FFT tables (zero trigonometry in audio callback)
    private val bitRev = IntArray(FFT_SIZE) { i ->
        var x = i
        var r = 0
        for (bit in 0 until LOG2_FFT) {
            r = (r shl 1) or (x and 1)
            x = x ushr 1
        }
        r
    }

    private val cosTable = FloatArray(HALF_FFT) { k -> cos(2.0 * PI * k / FFT_SIZE).toFloat() }
    private val sinTable = FloatArray(HALF_FFT) { k -> (-sin(2.0 * PI * k / FFT_SIZE)).toFloat() }
    private val hannFull = FloatArray(FFT_SIZE) { i ->
        (0.5 * (1.0 - cos(2.0 * PI * i / (FFT_SIZE - 1)))).toFloat()
    }

    /** Log-spaced center frequencies from 55 Hz to 14 kHz for balanced musical spectrum bars. */
    private val centerHz = FloatArray(BAND_COUNT) { i ->
        val t = i.toFloat() / (BAND_COUNT - 1)
        (55.0 * 255.0.pow(t.toDouble())).toFloat()
    }

    /** Log-spaced band edge frequencies (BAND_COUNT + 1 edges). */
    private val edgeHz = FloatArray(BAND_COUNT + 1) { i ->
        val t = i.toFloat() / BAND_COUNT
        (46.0 * (15_500.0 / 46.0).pow(t.toDouble())).toFloat()
    }

    /** Precomputed treble tilt compensation per band. */
    private val bandTilt = FloatArray(BAND_COUNT) { b ->
        0.90f + 0.95f * (b.toFloat() / (BAND_COUNT - 1))
    }

    private val invLnScale = 1f / ln(8.5f)

    /** Called on the playback audio thread with post-DSP PCM data; leaves [buffer]'s position intact. */
    fun feed(buffer: ByteBuffer, sampleRate: Int, channels: Int, isFloat: Boolean) {
        if (_bands.subscriptionCount.value <= 0 && pulseListeners.get() <= 0) return
        if (sampleRate <= 0 || channels <= 0) return
        // Non-blocking try-lock: if a second crossfading player is feeding right now, skip rather than block audio.
        if (!busy.compareAndSet(false, true)) return
        try {
            if (ringRate != sampleRate) {
                ring.fill(0f)
                ringPos = 0
                ringFilled = 0
                ringRate = sampleRate
            }
            pushRing(buffer, channels, isFloat)
            val now = SystemClock.elapsedRealtime()
            if (now - lastEmitMs < MIN_INTERVAL_MS || ringFilled < 256) return
            lastEmitMs = now

            val count = min(ringFilled, FFT_SIZE)
            copyRingWindowed(count)
            extractBandsFromFft(sampleRate, count, workResult)

            var beatSum = 0f
            var vocalSum = 0f
            for (i in 0 until BAND_COUNT) {
                val target = workResult[i]
                val prev = smooth[i]
                val alpha = if (target > prev) 0.62f else 0.24f
                val next = (prev + (target - prev) * alpha).coerceIn(0f, 1f)
                smooth[i] = next
                if (i in 0..4) beatSum += next
                if (i in 6..15) vocalSum += next
            }
            val targetBeat = (beatSum / 5f).coerceIn(0f, 1f)
            val targetVocal = (vocalSum / 10f).coerceIn(0f, 1f)
            beatEnergy = beatEnergy + (targetBeat - beatEnergy) * if (targetBeat > beatEnergy) 0.58f else 0.22f
            vocalEnergy = vocalEnergy + (targetVocal - vocalEnergy) * if (targetVocal > vocalEnergy) 0.55f else 0.20f
            if (_bands.subscriptionCount.value > 0) {
                // Immutable snapshot per ~32 ms emit (~3.5 KB/s) so UI never reads a buffer being mutated.
                _bands.value = smooth.copyOf()
            }
        } finally {
            busy.set(false)
        }
    }

    /** Pure, unit-testable 24-band 1024-pt FFT extractor returning an immutable snapshot copy. */
    internal fun computeBands(buffer: ByteBuffer, sampleRate: Int, channels: Int, isFloat: Boolean): FloatArray? {
        if (sampleRate <= 0 || channels <= 0) return null
        val bytesPerSample = if (isFloat) 4 else 2
        val frameBytes = bytesPerSample * channels
        val totalFrames = buffer.remaining() / frameBytes
        if (totalFrames < 16) return null

        val count = min(FFT_SIZE, totalFrames)
        val startPos = buffer.position()
        val invChannels = 1f / channels
        val denom = (count - 1).coerceAtLeast(1)
        val twoPi = 2.0 * PI

        if (!busy.compareAndSet(false, true)) return null
        try {
            for (i in 0 until count) {
                val framePos = startPos + i * frameBytes
                var mono = 0f
                for (ch in 0 until channels) {
                    val p = framePos + ch * bytesPerSample
                    mono += if (isFloat) buffer.getFloat(p) else buffer.getShort(p) * INV_SHORT
                }
                val w = if (count == FFT_SIZE) hannFull[i] else (0.5 * (1.0 - cos(twoPi * i / denom))).toFloat()
                fftRe[i] = mono * invChannels * w
                fftIm[i] = 0f
            }
            for (i in count until FFT_SIZE) {
                fftRe[i] = 0f
                fftIm[i] = 0f
            }
            val dst = FloatArray(BAND_COUNT)
            extractBandsFromFft(sampleRate, count, dst)
            return dst
        } finally {
            busy.set(false)
        }
    }

    private fun pushRing(buffer: ByteBuffer, channels: Int, isFloat: Boolean) {
        val bytesPerSample = if (isFloat) 4 else 2
        val frameBytes = bytesPerSample * channels
        val totalFrames = buffer.remaining() / frameBytes
        if (totalFrames <= 0) return
        val startPos = buffer.position()
        val skip = (totalFrames - FFT_SIZE).coerceAtLeast(0)
        val invChannels = 1f / channels
        var pos = ringPos
        for (i in skip until totalFrames) {
            val framePos = startPos + i * frameBytes
            var mono = 0f
            for (ch in 0 until channels) {
                val p = framePos + ch * bytesPerSample
                mono += if (isFloat) buffer.getFloat(p) else buffer.getShort(p) * INV_SHORT
            }
            ring[pos] = mono * invChannels
            pos = (pos + 1) and (FFT_SIZE - 1)
        }
        ringPos = pos
        ringFilled = min(FFT_SIZE, ringFilled + (totalFrames - skip))
    }

    private fun copyRingWindowed(count: Int) {
        val oldest = (ringPos - count + FFT_SIZE) and (FFT_SIZE - 1)
        if (count == FFT_SIZE) {
            for (i in 0 until FFT_SIZE) {
                fftRe[i] = ring[(oldest + i) and (FFT_SIZE - 1)] * hannFull[i]
                fftIm[i] = 0f
            }
        } else {
            val denom = (count - 1).coerceAtLeast(1)
            val twoPi = 2.0 * PI
            for (i in 0 until count) {
                val w = (0.5 * (1.0 - cos(twoPi * i / denom))).toFloat()
                fftRe[i] = ring[(oldest + i) and (FFT_SIZE - 1)] * w
                fftIm[i] = 0f
            }
            for (i in count until FFT_SIZE) {
                fftRe[i] = 0f
                fftIm[i] = 0f
            }
        }
    }

    private fun runFftInPlace() {
        for (i in 0 until FFT_SIZE) {
            val j = bitRev[i]
            if (i < j) {
                val tr = fftRe[i]; fftRe[i] = fftRe[j]; fftRe[j] = tr
                val ti = fftIm[i]; fftIm[i] = fftIm[j]; fftIm[j] = ti
            }
        }
        var len = 2
        while (len <= FFT_SIZE) {
            val half = len shr 1
            val step = FFT_SIZE / len
            var i = 0
            while (i < FFT_SIZE) {
                var tw = 0
                for (j in 0 until half) {
                    val wr = cosTable[tw]
                    val wi = sinTable[tw]
                    val k = i + j
                    val m = k + half
                    val tr = wr * fftRe[m] - wi * fftIm[m]
                    val ti = wr * fftIm[m] + wi * fftRe[m]
                    fftRe[m] = fftRe[k] - tr
                    fftIm[m] = fftIm[k] - ti
                    fftRe[k] += tr
                    fftIm[k] += ti
                    tw += step
                }
                i += len
            }
            len = len shl 1
        }
    }

    private fun extractBandsFromFft(sampleRate: Int, sampleCount: Int, out: FloatArray) {
        runFftInPlace()
        val invNorm = 1f / (sampleCount * 0.25f)
        for (k in 0 until HALF_FFT) {
            val re = fftRe[k]
            val im = fftIm[k]
            binMag[k] = sqrt(re * re + im * im) * invNorm
        }

        val binHz = sampleRate.toFloat() / FFT_SIZE
        val maxBin = HALF_FFT - 1
        var framePeak = 0f
        for (b in 0 until BAND_COUNT) {
            val loBin = (edgeHz[b] / binHz).toInt().coerceIn(1, maxBin)
            val hiBin = (edgeHz[b + 1] / binHz).toInt().coerceIn(loBin, maxBin)
            val mag = if (loBin == hiBin) {
                val exact = (centerHz[b] / binHz).coerceIn(1f, maxBin.toFloat())
                val i0 = exact.toInt().coerceIn(1, maxBin)
                val i1 = (i0 + 1).coerceAtMost(maxBin)
                val frac = exact - i0
                (binMag[i0] * (1f - frac) + binMag[i1] * frac) * bandTilt[b]
            } else {
                var sumSq = 0f
                var peak = 0f
                for (k in loBin..hiBin) {
                    val v = binMag[k]
                    sumSq += v * v
                    if (v > peak) peak = v
                }
                val rms = sqrt(sumSq / (hiBin - loBin + 1))
                // Blend RMS and local peak so single tones and dense music both read cleanly.
                (rms * 0.45f + peak * 0.55f) * bandTilt[b]
            }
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
    }

    /** Clears active bars smoothly when playback resets or stops. */
    fun reset() {
        while (!busy.compareAndSet(false, true)) {
            Thread.yield()
        }
        try {
            ring.fill(0f)
            ringPos = 0
            ringFilled = 0
            peakFollow = 0.08f
            vocalEnergy = 0f
            beatEnergy = 0f
            var any = false
            for (i in 0 until BAND_COUNT) {
                if (abs(smooth[i]) > 0.001f) any = true
                smooth[i] = 0f
            }
            if (any || _bands.value.any { it > 0f }) {
                _bands.value = FloatArray(BAND_COUNT)
            }
        } finally {
            busy.set(false)
        }
    }

    private const val INV_SHORT = 1f / 32768f
}
