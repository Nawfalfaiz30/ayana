package io.github.grapedjuice.ytmrs.player.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class LocalReplayGainTest {

    @Test
    fun parsesFlacVorbisCommentReplayGainToOverMinus14Lufs() {
        val vc = ByteArrayOutputStream().apply {
            val vendor = "reference libFLAC".toByteArray(Charsets.UTF_8)
            val comments = listOf("TITLE=Test", "REPLAYGAIN_TRACK_GAIN=-10.00 dB", "REPLAYGAIN_ALBUM_GAIN=-8.50 dB")
            fun writeLeInt(v: Int) = write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array())
            writeLeInt(vendor.size)
            write(vendor)
            writeLeInt(comments.size)
            for (c in comments) {
                val b = c.toByteArray(Charsets.UTF_8)
                writeLeInt(b.size)
                write(b)
            }
        }.toByteArray()

        val flac = ByteArrayOutputStream().apply {
            write("fLaC".toByteArray(Charsets.ISO_8859_1))
            // Last metadata block (0x80) | VORBIS_COMMENT (4)
            write(0x84)
            write((vc.size ushr 16) and 0xFF)
            write((vc.size ushr 8) and 0xFF)
            write(vc.size and 0xFF)
            write(vc)
        }.toByteArray()

        // -10 dB ReplayGain (-18 LUFS ref) => -8 LUFS track => +6.0 dB over -14 LUFS
        assertEquals(6.0f, LocalReplayGain.parseLoudnessDb(flac)!!, 0.01f)
    }

    @Test
    fun parsesOggOpusR128TrackGain() {
        val opus = ByteArrayOutputStream().apply {
            write("OggS".toByteArray(Charsets.ISO_8859_1))
            write(ByteArray(24))
            write("OpusTags".toByteArray(Charsets.ISO_8859_1))
            fun writeLeInt(v: Int) = write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array())
            val vendor = "libopus".toByteArray(Charsets.UTF_8)
            writeLeInt(vendor.size)
            write(vendor)
            val comment = "R128_TRACK_GAIN=-3072".toByteArray(Charsets.UTF_8) // -12.0 dB to -23 LUFS => -11 LUFS => +3.0 dB over -14
            writeLeInt(1)
            writeLeInt(comment.size)
            write(comment)
        }.toByteArray()

        assertEquals(3.0f, LocalReplayGain.parseLoudnessDb(opus)!!, 0.01f)
    }

    @Test
    fun parsesMp3Id3v2TxxxReplayGain() {
        val payload = ByteArrayOutputStream().apply {
            write(3) // UTF-8
            write("REPLAYGAIN_TRACK_GAIN".toByteArray(Charsets.UTF_8))
            write(0)
            write("-7.25 dB".toByteArray(Charsets.UTF_8))
        }.toByteArray()

        val tagSize = 10 + payload.size
        val mp3 = ByteArrayOutputStream().apply {
            write("ID3".toByteArray(Charsets.ISO_8859_1))
            write(3); write(0); write(0) // ID3v2.3
            write((tagSize ushr 21) and 0x7F)
            write((tagSize ushr 14) and 0x7F)
            write((tagSize ushr 7) and 0x7F)
            write(tagSize and 0x7F)
            write("TXXX".toByteArray(Charsets.ISO_8859_1))
            write(ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(payload.size).array())
            write(0); write(0)
            write(payload)
        }.toByteArray()

        // -7.25 dB RG => -4 - (-7.25) = +3.25 dB over -14 LUFS
        assertEquals(3.25f, LocalReplayGain.parseLoudnessDb(mp3)!!, 0.01f)
    }

    @Test
    fun returnsNullWhenNoReplayGainPresent() {
        assertNull(LocalReplayGain.parseLoudnessDb(ByteArray(64)))
        assertNull(LocalReplayGain.parseLoudnessDb("random bytes".toByteArray()))
    }
}
