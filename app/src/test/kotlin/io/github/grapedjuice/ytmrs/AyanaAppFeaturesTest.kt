package io.github.grapedjuice.ytmrs

import io.github.grapedjuice.ytmrs.innertube.LyricLine
import io.github.grapedjuice.ytmrs.innertube.Lyrics
import io.github.grapedjuice.ytmrs.innertube.LyricsProvider
import io.github.grapedjuice.ytmrs.innertube.LyricsSet
import io.github.grapedjuice.ytmrs.innertube.LyricsSync
import io.github.grapedjuice.ytmrs.player.EqMath
import io.github.grapedjuice.ytmrs.player.EqPreset
import io.github.grapedjuice.ytmrs.player.local.LocalAudioIds
import io.github.grapedjuice.ytmrs.ui.AccentChoice
import io.github.grapedjuice.ytmrs.ui.DownloadedLyricsStore
import io.github.grapedjuice.ytmrs.ui.Look
import io.github.grapedjuice.ytmrs.ui.LookMode
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.LyricsLrc
import io.github.grapedjuice.ytmrs.ui.settings.AyanaTransferCodec
import io.github.grapedjuice.ytmrs.ui.settings.EqTransferPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AyanaAppFeaturesTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun downloadedLyricsNeverExpireAfterSixtyDaysAndPruneCleanly() {
        var clock = 1_700_000_000L
        val store = DownloadedLyricsStore({ temp.newFolder("dl_lyrics") }, now = { clock })
        val lyrics = Lyrics(listOf(LyricLine(1500, 3200, "Hello Ayana")), LyricsSync.Line, LyricsProvider.LrclibSynced)
        val set = LyricsSet(listOf(lyrics))

        assertTrue(store.put("songA123", set))
        assertTrue(store.put("songB456", set))

        // Advance clock by 60 days (far beyond DiskLyricsCache's 28-day TTL)
        clock += 60L * 24 * 3600
        assertNotNull(store.get("songA123"))
        assertNotNull(store.get("songB456"))

        store.prune(setOf("songA123"))
        assertNotNull(store.get("songA123"))
        assertNull(store.get("songB456"))
    }

    @Test
    fun lrcFormatterWritesStandardTimestamps() {
        val lyrics = Lyrics(
            listOf(
                LyricLine(12_340, 15_000, "First line"),
                LyricLine(65_050, 70_000, "Second line"),
            ),
            LyricsSync.Line,
            LyricsProvider.LrclibSynced,
        )
        val lrc = LyricsLrc.format(lyrics)
        assertTrue(lrc.contains("[00:12.34]First line"))
        assertTrue(lrc.contains("[01:05.05]Second line"))
    }

    @Test
    fun signInCookieHelpersAcceptBothSapisidVariants() {
        assertTrue(hasYouTubeSessionCookie("foo=1; SAPISID=abc123; bar=2"))
        assertTrue(hasYouTubeSessionCookie("__Secure-3PAPISID=xyz987"))
        assertFalse(hasYouTubeSessionCookie("VISITOR_INFO1_LIVE=onlyvisitor"))
        assertTrue(isYouTubeHost("https://music.youtube.com/watch?v=123"))
        assertTrue(isYouTubeHost("https://www.youtube.com/"))
        assertFalse(isYouTubeHost("https://accounts.google.com/ServiceLogin"))
    }

    @Test
    fun localAudioIdEncodingRoundTrips() {
        val id = LocalAudioIds.encode(4291L)
        assertEquals("local:4291", id)
        assertTrue(LocalAudioIds.isLocal(id))
        assertEquals(4291L, LocalAudioIds.decode(id))
        assertFalse(LocalAudioIds.isLocal("dQw4w9WgXcQ"))
        assertNull(LocalAudioIds.decode("local:notanumber"))
    }

    @Test
    fun transferCodecRoundTripsEqThemeAndHex() {
        val eq = EqTransferPayload(
            enabled = true,
            noClip = false,
            gains = List(EqMath.COUNT) { (it - 5).toFloat() },
            night = true,
            mono = true,
            balance = -25,
            presets = listOf(EqPreset("Ayana Warm", List(EqMath.COUNT) { 1.5f })),
        )
        val eqDecoded = AyanaTransferCodec.decodeEq(AyanaTransferCodec.encodeEq(eq))
        assertNotNull(eqDecoded)
        assertEquals(eq.gains, eqDecoded!!.gains)
        assertEquals(-25, eqDecoded.balance)
        assertEquals(1, eqDecoded.presets.size)

        val look = Look(style = LookStyle.Glass, mode = LookMode.Black, accent = AccentChoice.Fixed(0xC084FC), moves = true)
        val lookDecoded = AyanaTransferCodec.decodeTheme(AyanaTransferCodec.encodeTheme(look))
        assertNotNull(lookDecoded)
        assertEquals(LookStyle.Glass, lookDecoded!!.style)
        assertEquals(AccentChoice.Fixed(0xC084FC), lookDecoded.accent)
        assertEquals(0xC084FC, AyanaTransferCodec.parseHexColor("c084fc"))
        assertEquals(0xC084FC, AyanaTransferCodec.parseHexColor("#C084FC"))
        assertNull(AyanaTransferCodec.parseHexColor("nothex"))
    }
}
