package io.github.grapedjuice.ytmrs.player.local

import android.content.Context
import android.net.Uri
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight, zero-dependency ReplayGain and EBU R128 loudness tag reader for local audio files
 * (FLAC VorbisComment, Ogg Opus/Vorbis, MP3 ID3v2 TXXX, and M4A/MP4 freeform tags).
 *
 * Returns loudness in dB relative to -14 LUFS (matching YouTube Music's `loudnessDb` convention
 * in `YtmServices.loudness`), or `null` when the file carries no ReplayGain/R128 metadata.
 */
object LocalReplayGain {
    private const val MAX_HEADER_BYTES = 131_072
    private val cache = ConcurrentHashMap<String, Float>()

    /** Reads (and caches) loudness over -14 LUFS for a local audio [uri]. Returns null if absent. */
    fun readLoudnessDb(context: Context, uri: Uri): Float? {
        val key = uri.toString()
        cache[key]?.let { cached -> return if (cached.isNaN()) null else cached }
        val parsed = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                parseLoudnessDb(readBounded(stream, MAX_HEADER_BYTES))
            }
        }.getOrNull()
        cache[key] = parsed ?: Float.NaN
        return parsed
    }

    /** Pure, unit-testable parser from file header bytes -> loudness dB over -14 LUFS. */
    internal fun parseLoudnessDb(bytes: ByteArray): Float? {
        if (bytes.size < 12) return null
        // 1. FLAC stream ("fLaC")
        if (matches(bytes, 0, "fLaC")) {
            parseFlacVorbisComment(bytes)?.let { return it }
        }
        // 2. Ogg Opus / Vorbis ("OggS")
        if (matches(bytes, 0, "OggS")) {
            parseOggVorbisOrOpus(bytes)?.let { return it }
        }
        // 3. MP3 ID3v2 ("ID3")
        if (matches(bytes, 0, "ID3")) {
            parseId3v2(bytes)?.let { return it }
        }
        // 4. MP4 / M4A ("ftyp" at offset 4)
        if (matches(bytes, 4, "ftyp")) {
            parseAsciiReplayGainFallback(bytes)?.let { return it }
        }
        return null
    }

    /** ReplayGain standard reference (-18 LUFS) -> dB over -14 LUFS. */
    internal fun replayGainToOverMinus14(rgGainDb: Float): Float =
        (-4.0f - rgGainDb).coerceIn(-24f, 24f)

    /** Opus R128_TRACK_GAIN (Q7.8 dB to -23 LUFS) -> dB over -14 LUFS. */
    internal fun r128Q78ToOverMinus14(q78: Int): Float =
        (-9.0f - q78 / 256.0f).coerceIn(-24f, 24f)

    private fun parseFlacVorbisComment(bytes: ByteArray): Float? {
        var pos = 4
        while (pos + 4 <= bytes.size) {
            val header = bytes[pos].toInt() and 0xFF
            val isLast = (header and 0x80) != 0
            val blockType = header and 0x7F
            val len = ((bytes[pos + 1].toInt() and 0xFF) shl 16) or
                ((bytes[pos + 2].toInt() and 0xFF) shl 8) or
                (bytes[pos + 3].toInt() and 0xFF)
            pos += 4
            if (len < 0 || pos + len > bytes.size) break
            if (blockType == 4) {
                return parseVorbisCommentsBlock(bytes, pos, pos + len)
            }
            pos += len
            if (isLast) break
        }
        return null
    }

    private fun parseOggVorbisOrOpus(bytes: ByteArray): Float? {
        val opusIdx = indexOfAscii(bytes, "OpusTags")
        if (opusIdx >= 0) {
            return parseVorbisCommentsBlock(bytes, opusIdx + 8, bytes.size)
        }
        val vorbisIdx = indexOfBytes(bytes, byteArrayOf(0x03, 'v'.code.toByte(), 'o'.code.toByte(), 'r'.code.toByte(), 'b'.code.toByte(), 'i'.code.toByte(), 's'.code.toByte()))
        if (vorbisIdx >= 0) {
            return parseVorbisCommentsBlock(bytes, vorbisIdx + 7, bytes.size)
        }
        return null
    }

    private fun parseVorbisCommentsBlock(bytes: ByteArray, start: Int, end: Int): Float? {
        if (start + 8 > end) return null
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var pos = start
        val vendorLen = buf.getInt(pos)
        if (vendorLen < 0 || pos + 4 + vendorLen + 4 > end) return null
        pos += 4 + vendorLen
        val count = buf.getInt(pos).coerceIn(0, 512)
        pos += 4
        var trackGain: Float? = null
        var albumGain: Float? = null
        var r128Track: Int? = null
        var r128Album: Int? = null
        for (i in 0 until count) {
            if (pos + 4 > end) break
            val itemLen = buf.getInt(pos)
            pos += 4
            if (itemLen <= 0 || pos + itemLen > end) break
            val entry = String(bytes, pos, itemLen, Charsets.UTF_8)
            pos += itemLen
            val eq = entry.indexOf('=')
            if (eq <= 0) continue
            val key = entry.substring(0, eq).trim().uppercase(Locale.US)
            val value = entry.substring(eq + 1).trim()
            when (key) {
                "REPLAYGAIN_TRACK_GAIN" -> parseDbNumber(value)?.let { trackGain = it }
                "REPLAYGAIN_ALBUM_GAIN" -> parseDbNumber(value)?.let { albumGain = it }
                "R128_TRACK_GAIN" -> value.toIntOrNull()?.let { r128Track = it }
                "R128_ALBUM_GAIN" -> value.toIntOrNull()?.let { r128Album = it }
            }
        }
        trackGain?.let { return replayGainToOverMinus14(it) }
        r128Track?.let { return r128Q78ToOverMinus14(it) }
        albumGain?.let { return replayGainToOverMinus14(it) }
        r128Album?.let { return r128Q78ToOverMinus14(it) }
        return null
    }

    private fun parseId3v2(bytes: ByteArray): Float? {
        if (bytes.size < 10) return null
        val version = bytes[3].toInt() and 0xFF
        if (version != 3 && version != 4) return null
        val tagSize = syncSafeInt(bytes, 6)
        val end = minOf(bytes.size, 10 + tagSize)
        var pos = 10
        var trackGain: Float? = null
        var albumGain: Float? = null
        while (pos + 10 <= end) {
            if (bytes[pos] == 0.toByte()) break
            val frameId = String(bytes, pos, 4, Charsets.ISO_8859_1)
            val frameSize = if (version == 4) {
                syncSafeInt(bytes, pos + 4)
            } else {
                ((bytes[pos + 4].toInt() and 0xFF) shl 24) or
                    ((bytes[pos + 5].toInt() and 0xFF) shl 16) or
                    ((bytes[pos + 6].toInt() and 0xFF) shl 8) or
                    (bytes[pos + 7].toInt() and 0xFF)
            }
            pos += 10
            if (frameSize <= 1 || pos + frameSize > end) break
            if (frameId == "TXXX") {
                val encoding = bytes[pos].toInt() and 0xFF
                val (desc, value) = decodeId3Txxx(bytes, pos + 1, pos + frameSize, encoding)
                when (desc.trim().uppercase(Locale.US)) {
                    "REPLAYGAIN_TRACK_GAIN" -> parseDbNumber(value)?.let { trackGain = it }
                    "REPLAYGAIN_ALBUM_GAIN" -> parseDbNumber(value)?.let { albumGain = it }
                }
            }
            pos += frameSize
        }
        return (trackGain ?: albumGain)?.let(::replayGainToOverMinus14)
    }

    private fun decodeId3Txxx(bytes: ByteArray, start: Int, end: Int, encoding: Int): Pair<String, String> {
        return when (encoding) {
            1, 2 -> {
                val charset = if (encoding == 1) Charsets.UTF_16 else Charsets.UTF_16BE
                var split = start
                while (split + 1 < end && !(bytes[split] == 0.toByte() && bytes[split + 1] == 0.toByte())) {
                    split += 2
                }
                val desc = String(bytes, start, (split - start).coerceAtLeast(0), charset).trim('\u0000', '\uFEFF')
                val valStart = (split + 2).coerceAtMost(end)
                val value = String(bytes, valStart, (end - valStart).coerceAtLeast(0), charset).trim('\u0000', '\uFEFF')
                desc to value
            }
            else -> {
                val charset = if (encoding == 3) Charsets.UTF_8 else Charsets.ISO_8859_1
                var split = start
                while (split < end && bytes[split] != 0.toByte()) split++
                val desc = String(bytes, start, (split - start).coerceAtLeast(0), charset)
                val valStart = (split + 1).coerceAtMost(end)
                val value = String(bytes, valStart, (end - valStart).coerceAtLeast(0), charset).trim('\u0000')
                desc to value
            }
        }
    }

    /** Handles MP4/M4A freeform atoms storing ASCII `REPLAYGAIN_TRACK_GAIN` followed by `data` atom text. */
    private fun parseAsciiReplayGainFallback(bytes: ByteArray): Float? {
        for (tag in listOf("REPLAYGAIN_TRACK_GAIN", "replaygain_track_gain", "REPLAYGAIN_ALBUM_GAIN", "replaygain_album_gain")) {
            val idx = indexOfAscii(bytes, tag)
            if (idx < 0) continue
            val searchStart = idx + tag.length
            val searchEnd = minOf(bytes.size, searchStart + 96)
            val dataIdx = indexOfAscii(bytes, "data", searchStart, searchEnd)
            if (dataIdx >= 0 && dataIdx + 12 < bytes.size) {
                val valueStart = dataIdx + 12
                val valueEnd = minOf(bytes.size, valueStart + 24)
                val raw = String(bytes, valueStart, valueEnd - valueStart, Charsets.UTF_8)
                parseDbNumber(raw)?.let { return replayGainToOverMinus14(it) }
            }
        }
        return null
    }

    internal fun parseDbNumber(raw: String): Float? {
        val match = DB_REGEX.find(raw.trim()) ?: return null
        return match.groupValues[1].toFloatOrNull()?.takeIf { it.isFinite() && it in -40f..40f }
    }

    private fun syncSafeInt(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0x7F) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
            (bytes[offset + 3].toInt() and 0x7F)

    private fun matches(bytes: ByteArray, offset: Int, ascii: String): Boolean {
        if (offset + ascii.length > bytes.size) return false
        for (i in ascii.indices) {
            if (bytes[offset + i] != ascii[i].code.toByte()) return false
        }
        return true
    }

    private fun indexOfAscii(bytes: ByteArray, needle: String, from: Int = 0, to: Int = bytes.size): Int =
        indexOfBytes(bytes, needle.toByteArray(Charsets.ISO_8859_1), from, to)

    private fun indexOfBytes(bytes: ByteArray, needle: ByteArray, from: Int = 0, to: Int = bytes.size): Int {
        val limit = to - needle.size
        if (needle.isEmpty() || limit < from) return -1
        outer@ for (i in from..limit) {
            for (j in needle.indices) {
                if (bytes[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }

    private fun readBounded(stream: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArray(maxBytes)
        var total = 0
        while (total < maxBytes) {
            val read = stream.read(out, total, maxBytes - total)
            if (read <= 0) break
            total += read
        }
        return if (total == maxBytes) out else out.copyOf(total)
    }

    private val DB_REGEX = Regex("""([+-]?\d+(?:\.\d+)?)""")
}
