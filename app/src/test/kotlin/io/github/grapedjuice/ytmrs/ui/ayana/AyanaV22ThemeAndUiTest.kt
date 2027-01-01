package io.github.grapedjuice.ytmrs.ui.ayana

import androidx.compose.ui.graphics.Color
import io.github.grapedjuice.ytmrs.innertube.LyricLine
import io.github.grapedjuice.ytmrs.innertube.Lyrics
import io.github.grapedjuice.ytmrs.innertube.LyricsProvider
import io.github.grapedjuice.ytmrs.innertube.LyricsSync
import io.github.grapedjuice.ytmrs.innertube.Track
import io.github.grapedjuice.ytmrs.ui.Load
import io.github.grapedjuice.ytmrs.ui.Look
import io.github.grapedjuice.ytmrs.ui.LookMode
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.LyricsMotion
import io.github.grapedjuice.ytmrs.ui.LyricsOptions
import io.github.grapedjuice.ytmrs.ui.Palette
import io.github.grapedjuice.ytmrs.ui.PlayerCover
import io.github.grapedjuice.ytmrs.ui.SongLyrics
import io.github.grapedjuice.ytmrs.ui.SongLyricsPrefs
import io.github.grapedjuice.ytmrs.ui.lyrics.LetterPose
import io.github.grapedjuice.ytmrs.ui.lyrics.calmLetterPose
import io.github.grapedjuice.ytmrs.ui.settings.AyanaTransferCodec
import io.github.grapedjuice.ytmrs.ui.specOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class AyanaV22ThemeAndUiTest {

    private val sixThemes = listOf(
        LookStyle.Aozora,
        LookStyle.Shinkai,
        LookStyle.Matcha,
        LookStyle.Yozora,
        LookStyle.Sakura,
        LookStyle.Walkman,
    )

    @Test
    fun sixAyanaThemes_eachHasUniqueStructuralCraftSignature() {
        val coverFrames = sixThemes.map { craftOf(it).coverFrame }.toSet()
        val surfaces = sixThemes.map { craftOf(it).surface }.toSet()
        val visualizers = sixThemes.map { craftOf(it).visualizer }.toSet()
        val seekBars = sixThemes.map { craftOf(it).defaultSeekBar }.toSet()
        val motions = sixThemes.map { craftOf(it).defaultLyricsMotion }.toSet()

        assertEquals(6, coverFrames.size)
        assertEquals(6, surfaces.size)
        assertEquals(6, visualizers.size)
        assertEquals(6, seekBars.size)
        // All 6 themes default to calm, zero-bounce karaoke sweep variants (distinctly curated, never dizzying)
        assertTrue(motions.size >= 4)
        assertTrue(motions.all { it != LyricsMotion.Fade && it != LyricsMotion.SpringDepth })

        assertTrue(LookStyle.Sakura.usesGlass)
        assertTrue(LookStyle.Glass.usesGlass)
        assertFalse(LookStyle.Aozora.usesGlass)
        assertFalse(LookStyle.Walkman.usesGlass)
    }

    @Test
    fun sixAyanaThemes_maintainHighContrastPrimaryTextAcrossAllModes() {
        for (style in sixThemes) {
            for ((mode, sysDark) in listOf(
                LookMode.Dark to true,
                LookMode.Black to true,
                LookMode.Light to false,
            )) {
                val tokens = Palette.tokens(null, specOf(Look(mode = mode, style = style), systemDark = sysDark))
                val ratio = contrastRatio(tokens.text, tokens.bg)
                assertTrue("Expected contrast >= 7.0 for $style/$mode, got $ratio", ratio >= 7.0)
            }
        }
    }

    @Test
    fun seekBarAndLyricsMotionPresets_followThemeOrHonorManualOverride() {
        // Legacy enum ordinals stay backward compatible for existing installs
        assertEquals(0, LyricsMotion.Glide.ordinal)
        assertEquals(1, LyricsMotion.Spring.ordinal)
        assertEquals(2, LyricsMotion.Fade.ordinal)
        assertEquals(LyricsMotion.Auto, LyricsOptions().motion)

        for (style in sixThemes) {
            val craft = craftOf(style)
            assertEquals(craft.defaultSeekBar, resolveSeekBarStyle(SeekBarStyle.Auto, style))
            assertEquals(SeekBarStyle.PitchRuler, resolveSeekBarStyle(SeekBarStyle.PitchRuler, style))

            assertEquals(craft.defaultLyricsMotion, resolveLyricsMotion(LyricsMotion.Auto, style))
            assertEquals(LyricsMotion.TelemetrySnap, resolveLyricsMotion(LyricsMotion.TelemetrySnap, style))
        }
    }

    @Test
    fun themeJsonTransfer_roundTripsSeekBarStyleAndAmbientParticles() {
        val original = Look(
            style = LookStyle.Shinkai,
            mode = LookMode.Dark,
            ambientParticles = false,
            seekBarStyle = SeekBarStyle.PitchRuler,
        )
        val json = AyanaTransferCodec.encodeTheme(original)
        val decoded = AyanaTransferCodec.decodeTheme(json)
        assertNotNull(decoded)
        assertEquals(LookStyle.Shinkai, decoded!!.style)
        assertFalse(decoded.ambientParticles)
        assertEquals(SeekBarStyle.PitchRuler, decoded.seekBarStyle)
    }

    @Test
    fun pomodoroState_transitionsCleanlyAcrossFocusAndBreak() {
        var state = PomodoroState()
        assertEquals("25:00", state.formattedTime)
        assertFalse(state.running)
        // Tick while paused does nothing
        assertEquals(state, state.tick())

        state = state.selectPreset(PomodoroPreset.Sprint)
        assertEquals(15 * 60, state.remainingSec)
        state = state.toggleRunning()
        assertTrue(state.running)
        state = state.tick()
        assertEquals(15 * 60 - 1, state.remainingSec)

        // Reaching 0 completes focus session and moves into break
        state = state.copy(remainingSec = 1).tick()
        assertEquals(PomodoroPhase.Break, state.phase)
        assertEquals(3 * 60, state.remainingSec)
        assertEquals(1, state.completedSessions)

        // Skipping break returns to Focus without incrementing completedSessions
        state = state.skipPhase()
        assertEquals(PomodoroPhase.Focus, state.phase)
        assertEquals(1, state.completedSessions)
        assertFalse(state.running)

        state = state.copy(remainingSec = 42, running = true).reset()
        assertEquals(15 * 60, state.remainingSec)
        assertFalse(state.running)

        // Monotonic elapsed-time sync prevents drift across screen sleep/doze
        val started = PomodoroState(preset = PomodoroPreset.Sprint, remainingSec = 10).toggleRunning(nowElapsedMs = 100_000L)
        assertEquals(110_000L, started.endElapsedMs)
        val after6s = started.syncNow(106_000L)
        assertEquals(4, after6s.remainingSec)
        val afterPhaseEnd = started.syncNow(112_000L)
        assertEquals(PomodoroPhase.Break, afterPhaseEnd.phase)
        assertEquals(1, afterPhaseEnd.completedSessions)
    }

    @Test
    fun lyricsStudyHelpers_computeValidLoopBoundsAndSpeedCycle() {
        assertEquals(0.85f, nextStudySpeed(1.0f), 0.001f)
        assertEquals(0.75f, nextStudySpeed(0.85f), 0.001f)
        assertEquals(1.0f, nextStudySpeed(0.75f), 0.001f)

        val lyrics = Lyrics(
            lines = listOf(
                LyricLine(startMs = 5_000, endMs = 6_200, text = "短い行"),
                LyricLine(startMs = 10_000, endMs = 14_500, text = "死ねない世界になればいいのにね"),
            ),
            sync = LyricsSync.Line,
            provider = LyricsProvider.LrclibSynced,
        )
        val song = SongLyrics(
            track = Track(id = "t1", title = "Replicant", artists = emptyList()),
            load = Load.Ready(io.github.grapedjuice.ytmrs.innertube.LyricsSet(listOf(lyrics))),
            lyrics = lyrics,
            prefs = SongLyricsPrefs(),
            options = LyricsOptions(),
            into = null,
            retry = {},
        )

        // Short 1.2s line gets padded to >= 2.2s so AbRepeat accepts it
        val shortBounds = activeLyricLineBoundsSec(song, positionMs = 5_400L, durationMs = 180_000L)
        assertNotNull(shortBounds)
        assertEquals(5.0, shortBounds!!.first, 0.01)
        assertTrue(shortBounds.second - shortBounds.first >= 2.15)

        // Normal 4.5s line preserves exact end
        val normalBounds = activeLyricLineBoundsSec(song, positionMs = 11_200L, durationMs = 180_000L)
        assertNotNull(normalBounds)
        assertEquals(10.0, normalBounds!!.first, 0.01)
        assertEquals(14.5, normalBounds.second, 0.01)
    }

    @Test
    fun karaokeLyricsPose_liftsGentlyWhileSungAndReturnsToZeroWithoutDizzyBounce() {
        // Active karaoke sweep modes lift gently while sung (<= 0.09 em, <= 1.04x scale) and settle back to 0 once passed
        for (mode in listOf(
            LyricsMotion.FluidSweep,
            LyricsMotion.SoftBloom,
            LyricsMotion.CinemaSpotlight,
            LyricsMotion.TelemetrySnap,
        )) {
            val active = LetterPose()
            calmLetterPose(mode, e = 0.24, delay = 0.0, length = 0.60, long = true, out = active)
            assertTrue("Expected gentle active lift in (0, 0.09] em for $mode, got ${active.lift}", active.lift > 0.02f && active.lift <= 0.09f)
            assertTrue("Expected calm bounded scale <= 1.04f for $mode, got ${active.scale}", active.scale in 1.0f..1.04f)

            val passed = LetterPose()
            calmLetterPose(mode, e = 1.20, delay = 0.0, length = 0.60, long = true, out = passed)
            assertEquals("Expected passed letter to return all the way to 0 lift for $mode", 0f, passed.lift, 0.001f)
            assertEquals("Expected passed letter scale back to 1.0f for $mode", 1f, passed.scale, 0.001f)
        }

        // Fade (animation OFF) stays completely flat
        val fade = LetterPose()
        calmLetterPose(LyricsMotion.Fade, e = 0.24, delay = 0.0, length = 0.60, long = true, out = fade)
        assertEquals(1f, fade.scale, 0.001f)
        assertEquals(0f, fade.lift, 0.001f)

        // Classic SpringDepth applies only a gentle bounded float (scale <= 1.06f)
        val classic = LetterPose()
        calmLetterPose(LyricsMotion.SpringDepth, e = 0.36, delay = 0.0, length = 0.90, long = true, out = classic)
        assertTrue("Expected gentle classic lift > 0", classic.lift > 0f && classic.lift <= 0.06f)
        assertTrue("Expected gentle bounded scale <= 1.06f, got ${classic.scale}", classic.scale in 1.0f..1.06f)
    }

    @Test
    fun playerCoverCircle_roundTripsThroughThemeJson() {
        val original = Look(style = LookStyle.Aozora, playerCover = PlayerCover.Circle)
        val decoded = AyanaTransferCodec.decodeTheme(AyanaTransferCodec.encodeTheme(original))
        assertNotNull(decoded)
        assertEquals(PlayerCover.Circle, decoded!!.playerCover)
    }

    @Test
    fun lyricsEffectiveTarget_followsSettingsPriorityAndNormalizesLocales() {
        // Explicit Settings > Lyrics > Translate into always takes precedence
        val explicit = LyricsOptions(translationLang = "ja")
        assertEquals("ja", explicit.effectiveTarget(preferredLang = "id", systemLang = "in-ID"))

        // When translationLang is unset, Settings > Filters & Language wins over system locale
        val unset = LyricsOptions(translationLang = null)
        assertEquals("id", unset.effectiveTarget(preferredLang = "id", systemLang = "en-US"))
        assertEquals("zh-CN", unset.effectiveTarget(preferredLang = "zh-CN", systemLang = "en-US"))

        // When both are unset, Android device/app locale is normalized cleanly ("in" -> "id", "iw" -> "he")
        assertEquals("id", unset.effectiveTarget(preferredLang = "", systemLang = "in-ID"))
        assertEquals("he", unset.effectiveTarget(preferredLang = "", systemLang = "iw-IL"))
        assertEquals("en", unset.effectiveTarget(preferredLang = "", systemLang = "xx-YY"))
    }

    @Test
    fun activeThreeLayerContext_returnsPrevActiveAndNextLinesWithRomajiAndTranslation() {
        val lyrics = Lyrics(
            lines = listOf(
                LyricLine(startMs = 1_000, endMs = 4_000, text = "一行目", romanization = "ichi gyou me"),
                LyricLine(
                    startMs = 5_000,
                    endMs = 9_000,
                    text = "その奥にある柔らかい光",
                    romanization = "sono oku ni aru yawarakai hikari",
                    translations = mapOf("id" to "Cahaya lembut di dalam"),
                ),
                LyricLine(startMs = 10_000, endMs = 14_000, text = "次の行", romanization = "tsugi no gyou"),
            ),
            sync = LyricsSync.Line,
            provider = LyricsProvider.LrclibSynced,
        )
        val song = SongLyrics(
            track = Track(id = "t2", title = "VOLTAGE", artists = emptyList()),
            load = Load.Ready(io.github.grapedjuice.ytmrs.innertube.LyricsSet(listOf(lyrics))),
            lyrics = lyrics,
            prefs = SongLyricsPrefs(),
            options = LyricsOptions(romanization = true, translation = true, translationLang = "id"),
            into = "id",
            retry = {},
        )

        val ctx = activeThreeLayerContext(song, positionMs = 6_200L)
        assertNotNull(ctx)
        assertEquals(1, ctx!!.lineIndex)
        assertEquals("一行目", ctx.prevOriginal)
        assertEquals("その奥にある柔らかい光", ctx.current.original)
        assertEquals("sono oku ni aru yawarakai hikari", ctx.current.romaji)
        assertEquals("Cahaya lembut di dalam", ctx.current.translation)
        assertEquals("次の行", ctx.nextOriginal)
    }

    private fun contrastRatio(a: Color, b: Color): Double {
        val l1 = luminance(a)
        val l2 = luminance(b)
        val hi = maxOf(l1, l2)
        val lo = minOf(l1, l2)
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun luminance(c: Color): Double {
        fun lin(v: Float): Double = if (v <= 0.03928f) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        return 0.2126 * lin(c.red) + 0.7152 * lin(c.green) + 0.0722 * lin(c.blue)
    }
}
