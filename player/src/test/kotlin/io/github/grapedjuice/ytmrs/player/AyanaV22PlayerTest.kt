package io.github.grapedjuice.ytmrs.player

import io.github.grapedjuice.ytmrs.innertube.Link
import io.github.grapedjuice.ytmrs.innertube.Thumb
import io.github.grapedjuice.ytmrs.innertube.Track
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class AyanaV22PlayerTest {

    @Test
    fun karaokeFilter_extreme100SuppressesCenterVocalsIncludingHighHarmonics() {
        val rate = 48_000

        fun measureRms(strength: KaraokeStrength, freqHz: Double, sideOnly: Boolean): Double {
            val params = KaraokeParams().apply { this.strength = strength }
            val filter = KaraokeFilter(params, rate)
            val frame = FloatArray(2)
            var sumSq = 0.0
            val settle = 2500
            val measure = 4000
            for (i in 0 until settle + measure) {
                val s = (0.5 * sin(2.0 * PI * freqHz * i / rate)).toFloat()
                frame[0] = s
                frame[1] = if (sideOnly) -s else s
                filter.process(frame)
                if (i >= settle) sumSq += frame[0] * frame[0]
            }
            return sqrt(sumSq / measure)
        }

        // At 1 kHz center vocal, Extreme (100%) cuts significantly deeper than Strong (88%)
        val off1k = measureRms(KaraokeStrength.Off, 1000.0, sideOnly = false)
        val strong1k = measureRms(KaraokeStrength.Strong, 1000.0, sideOnly = false)
        val extreme1k = measureRms(KaraokeStrength.Extreme, 1000.0, sideOnly = false)
        assertTrue("Extreme must cut deeper than Strong at 1 kHz (strong=$strong1k, extreme=$extreme1k)", extreme1k < strong1k * 0.45)
        assertTrue("Extreme must reduce 1 kHz center vocal by >90% (ratio=${extreme1k / off1k})", extreme1k < off1k * 0.10)

        // At 5.5 kHz sibilant/harmonic center, Extreme widens cut band up to 7.5 kHz
        val off5k = measureRms(KaraokeStrength.Off, 5500.0, sideOnly = false)
        val extreme5k = measureRms(KaraokeStrength.Extreme, 5500.0, sideOnly = false)
        assertTrue("Extreme must attenuate 5.5 kHz vocal harmonics (ratio=${extreme5k / off5k})", extreme5k < off5k * 0.35)

        // Deep 60 Hz sub-bass still stays intact
        val offBass = measureRms(KaraokeStrength.Off, 60.0, sideOnly = false)
        val extremeBass = measureRms(KaraokeStrength.Extreme, 60.0, sideOnly = false)
        assertTrue("Extreme must keep 60 Hz bass intact (ratio=${extremeBass / offBass})", extremeBass > offBass * 0.80)

        // Stereo Side accompaniment stays strong (with gentle +12% lift)
        val offSide = measureRms(KaraokeStrength.Off, 1000.0, sideOnly = true)
        val extremeSide = measureRms(KaraokeStrength.Extreme, 1000.0, sideOnly = true)
        assertTrue("Extreme should preserve and gently lift stereo side", extremeSide >= offSide)
    }

    @Test
    fun ambientMixer_fireplaceAndCafeProduceBoundedDecorrelatedStereo() {
        for (kind in listOf(AmbientKind.Fireplace, AmbientKind.Cafe)) {
            val params = AmbientParams().apply { set(kind, 32) }
            val mixer = AmbientMixer(params, 48_000)
            assertFalse(mixer.idle)
            var sumSqL = 0.0
            var sumSqR = 0.0
            var diffSq = 0.0
            var peak = 0f
            val frame = FloatArray(2)
            repeat(8000) {
                frame[0] = 0f
                frame[1] = 0f
                assertTrue(mixer.process(frame))
                assertTrue(frame[0].isFinite() && frame[1].isFinite())
                peak = maxOf(peak, abs(frame[0]), abs(frame[1]))
                sumSqL += frame[0] * frame[0]
                sumSqR += frame[1] * frame[1]
                val d = frame[0] - frame[1]
                diffSq += d * d
            }
            val rmsL = sqrt(sumSqL / 8000.0)
            val rmsR = sqrt(sumSqR / 8000.0)
            assertTrue("Expected audible stereo energy for $kind", rmsL > 0.0005 && rmsR > 0.0005)
            assertTrue("Expected decorrelated stereo for $kind", diffSq > 0.0001)
            assertTrue("Expected bounded peak for $kind, got $peak", peak < 0.85f)
        }
    }

    @Test
    fun audioSpectrum_handlesFloatAndSampleRateSwitchCleanly() {
        AudioSpectrum.reset()
        for (rate in listOf(44_100, 48_000, 96_000)) {
            val frames = 256
            val buf = ByteBuffer.allocate(frames * 2 * 4).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until frames) {
                val s = (0.18 * sin(2.0 * PI * 440.0 * i / rate) + 0.12 * sin(2.0 * PI * 3200.0 * i / rate)).toFloat()
                buf.putFloat(s)
                buf.putFloat(s)
            }
            buf.flip()
            val bands = AudioSpectrum.computeBands(buf, rate, 2, isFloat = true)!!
            assertEquals(AudioSpectrum.BAND_COUNT, bands.size)
            assertTrue("All bands finite and bounded at $rate Hz", bands.all { it.isFinite() && it in 0f..1f })
            assertTrue("Expected visible peak at $rate Hz", bands.max() > 0.50f)
        }
    }

    @Test
    fun audioPipelineStatus_formatsHonestTelemetryLabels() {
        val f48 = AudioPipelineInfo(sampleRate = 48_000, isFloat = true, channels = 2)
        assertEquals("32-bit Float PCM", f48.bitLabel)
        assertEquals("48 kHz", f48.khzLabel)
        val p44 = AudioPipelineInfo(sampleRate = 44_100, isFloat = false, channels = 2)
        assertEquals("32-bit Float DSP · 16-bit PCM", p44.bitLabel)
        assertEquals("44.1 kHz", p44.khzLabel)
    }

    @Test
    fun recapDetailsMath_computesHeatmapPeakHoursNeverSkippedAndSources() {
        val day1 = LocalDate.of(2026, 12, 24).toEpochDay()
        val day2 = LocalDate.of(2026, 12, 25).toEpochDay()
        val today = LocalDate.of(2027, 1, 1).toEpochDay()

        val t1 = Track(
            id = "s1",
            title = "ただ君に晴れ",
            artists = listOf(Link("Yorushika", "art1")),
            album = Link("second person", "alb1"),
            duration = 200,
            thumbs = listOf(Thumb("https://example.com/1.jpg", 400, 400)),
        )
        val t2 = Track(
            id = "s2",
            title = "Plagiarism",
            artists = listOf(Link("Yorushika", "art1")),
            album = Link("Plagiarism", "alb2"),
            duration = 240,
            thumbs = listOf(Thumb("https://example.com/2.jpg", 400, 400)),
        )

        fun playAt(track: Track, epochDay: Long, hour: Int, heardMs: Long, ended: PlayEnd, ctx: String = PlayFrom.PLAYLIST): Play =
            Play(
                song = track,
                startedMs = epochDay * StatsMath.DAY_MS + hour * StatsMath.HOUR_MS,
                utcOffsetMin = 0,
                heardMs = heardMs,
                lengthMs = (track.duration ?: 200) * 1000L,
                ended = ended,
                context = PlayContext(ctx),
            )

        val plays = listOf(
            // Dec 24 at 22:00 & 23:00 (2 finished plays of t1)
            playAt(t1, day1, 22, 200_000L, PlayEnd.Done),
            playAt(t1, day1, 23, 200_000L, PlayEnd.Done),
            // Dec 25 at 00:00 (1 finished play of t2 + 1 quick skip of t2)
            playAt(t2, day2, 0, 240_000L, PlayEnd.Done),
            playAt(t2, day2, 0, 10_000L, PlayEnd.Changed),
        )

        val stats = StatsMath.of(plays, StatsPeriod.Month, today)!!
        val details = RecapDetailsMath.of(plays, StatsPeriod.Month, today, stats)

        assertEquals(2, details.activeDays)
        assertEquals(30, details.totalPeriodDays)
        assertEquals(2, details.periodLongestStreak)
        // t2 was skipped once so only t1 qualifies as Never Skipped
        assertEquals(listOf("s1"), details.neverSkipped.map { it.item.id })
        // 3 of 4 plays finished (75%), 1 of 4 skipped (25%)
        assertEquals(75, details.playedToEndPercent)
        assertEquals(25, details.skippedPercent)
        assertEquals(PlayFrom.PLAYLIST, details.topSourceKind)
        assertEquals(100, details.topSourcePercent)
        // Peak 3-hour circular window wraps midnight: 22:00 -> 01:00
        val peak = details.peakWindow
        assertNotNull(peak)
        assertEquals(22, peak!!.startHour)
        assertEquals(1, peak.endHour)
        // Heatmap is 7x24 with non-zero activity on Dec 24 (Thursday = 3) at 22h
        assertEquals(7, details.heatmapMs.size)
        assertEquals(24, details.heatmapMs[0].size)
        assertEquals(200_000L, details.heatmapMs[StatsMath.weekday(day1)][22])
        // Biggest day is Dec 24 (400s > Dec 25 250s)
        assertEquals(day1, details.biggestDay?.from)
        assertEquals("second person", details.biggestDay?.topLabel)
    }

    @Test
    fun trackBookmarkStore_preservesCorruptFileAsBackupWithoutSilentLoss() = runBlocking {
        val dir = Files.createTempDirectory("ayana-bm-test").toFile()
        try {
            val file = File(dir, "track_bookmarks.json")
            file.writeText("{corrupt_json!!!")
            val store = TrackBookmarkStore { file }
            store.awaitLoaded()
            val bak = File(dir, "track_bookmarks.json.bak")
            assertTrue("Corrupt file must be backed up as .bak", bak.exists())
            assertEquals("{corrupt_json!!!", bak.readText())
            // Subsequent add still works cleanly on fresh state
            store.add("t1", 30_000L, "Reff")
            assertEquals(1, store.forTrack("t1").size)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun standaloneAmbientPlayer_handlesRapidStartStopWithoutLeakingRunningState() {
        val params = AmbientParams().apply { set(AmbientKind.Off, 0) }
        val player = StandaloneAmbientPlayer(params, context = null)
        assertFalse(player.isRunning())
        repeat(5) {
            player.start()
            player.stop()
        }
        assertFalse(player.isRunning())
    }
}
