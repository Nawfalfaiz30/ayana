package io.github.grapedjuice.ytmrs.ui.ayana

import androidx.compose.ui.graphics.Color
import io.github.grapedjuice.ytmrs.innertube.LyricLine
import io.github.grapedjuice.ytmrs.innertube.Lyrics
import io.github.grapedjuice.ytmrs.innertube.LyricsProvider
import io.github.grapedjuice.ytmrs.innertube.LyricsSet
import io.github.grapedjuice.ytmrs.innertube.LyricsSync
import io.github.grapedjuice.ytmrs.innertube.Track
import io.github.grapedjuice.ytmrs.ui.AccentChoice
import io.github.grapedjuice.ytmrs.ui.CoverColors
import io.github.grapedjuice.ytmrs.ui.Load
import io.github.grapedjuice.ytmrs.ui.Look
import io.github.grapedjuice.ytmrs.ui.LookMode
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.LyricsOptions
import io.github.grapedjuice.ytmrs.ui.Palette
import io.github.grapedjuice.ytmrs.ui.SongLyrics
import io.github.grapedjuice.ytmrs.ui.SongLyricsPrefs
import io.github.grapedjuice.ytmrs.ui.Tone
import io.github.grapedjuice.ytmrs.ui.settings.AyanaTransferCodec
import io.github.grapedjuice.ytmrs.ui.specOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AyanaV2ThemeAndUiTest {
    @Test
    fun allThreeAyanaThemesProduceDistinctDarkAndLightTokens() {
        val cover = CoverColors(Color(0xFF1F3B82), Color(0xFF60A5FA))
        for (style in LookStyle.ayanaThemes) {
            val darkSpec = specOf(Look(mode = LookMode.Dark, style = style), systemDark = true)
            val lightSpec = specOf(Look(mode = LookMode.Light, style = style), systemDark = true)
            val blackSpec = specOf(Look(mode = LookMode.Black, style = style), systemDark = true)

            assertEquals(Tone.Dark, darkSpec.tone)
            assertEquals(Tone.Light, lightSpec.tone)
            assertEquals(Tone.Black, blackSpec.tone)

            val darkTok = Palette.tokens(cover, darkSpec)
            val lightTok = Palette.tokens(cover, lightSpec)
            val blackTok = Palette.tokens(cover, blackSpec)

            assertFalse(darkTok.light)
            assertTrue(lightTok.light)
            assertEquals(Color.Black, blackTok.bg)
            assertNotEquals(darkTok.bg, lightTok.bg)
            assertTrue("Readable primary text in dark mode for $style", Palette.contrast(darkTok.text, darkTok.bg) >= 7.0)
            assertTrue("Readable primary text in light mode for $style", Palette.contrast(lightTok.text, lightTok.bg) >= 7.0)
        }
    }

    @Test
    fun themeJsonRoundTripPreservesAyanaV2Flags() {
        val original = Look(
            mode = LookMode.Light,
            style = LookStyle.Walkman,
            accent = AccentChoice.Fixed(0xF59E0B),
            visualizer = false,
            sakuraCharacter = true,
            deskStandKeepOn = false,
        )
        val encoded = AyanaTransferCodec.encodeTheme(original)
        val decoded = AyanaTransferCodec.decodeTheme(encoded)
        assertNotNull(decoded)
        assertEquals(LookStyle.Walkman, decoded!!.style)
        assertEquals(LookMode.Light, decoded.mode)
        assertEquals(AccentChoice.Fixed(0xF59E0B), decoded.accent)
        assertEquals(false, decoded.visualizer)
        assertEquals(true, decoded.sakuraCharacter)
        assertEquals(false, decoded.deskStandKeepOn)
    }

    @Test
    fun activeThreeLayerLineReturnsOriginalRomajiAndIndonesianTranslation() {
        val lines = listOf(
            LyricLine(
                startMs = 1000,
                endMs = 4800,
                text = "夜空に響くメロディ",
                romanization = "Yozora ni hibiku merodi",
                translations = mapOf("id" to "Melodi yang bergema di langit malam"),
            ),
            LyricLine(
                startMs = 5000,
                endMs = 9000,
                text = "君の声が聞こえる",
                romanization = "Kimi no koe ga kikoeru",
                translations = mapOf("id" to "Suaramu terdengar"),
            ),
        )
        val lyrics = Lyrics(lines = lines, sync = LyricsSync.Line, provider = LyricsProvider.UnisonRich, language = "ja")
        val opts = LyricsOptions(romanization = true, translation = true, translationLang = "id")
        val song = SongLyrics(
            track = Track("t1", "Yozora"),
            load = Load.Ready(LyricsSet(listOf(lyrics))),
            lyrics = lyrics,
            prefs = SongLyricsPrefs(),
            options = opts,
            into = "id",
            retry = {},
        )

        val first = activeThreeLayerLine(song, positionMs = 2500L)
        assertNotNull(first)
        assertEquals("夜空に響くメロディ", first!!.original)
        assertEquals("Yozora ni hibiku merodi", first.romaji)
        assertEquals("Melodi yang bergema di langit malam", first.translation)

        val second = activeThreeLayerLine(song, positionMs = 6000L)
        assertEquals("君の声が聞こえる", second!!.original)
        assertEquals("Suaramu terdengar", second.translation)
    }
}
