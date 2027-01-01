package io.github.grapedjuice.ytmrs.innertube

import kotlinx.serialization.json.JsonElement
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import kotlin.math.abs

/**
 * Direct public lookup for Binimum / lrc.red TTML lyrics (Apple Music-style syllable-synced TTML
 * with optional native syllable-timed transliterations and translations). Pure functions; [LyricsClient]
 * performs the HTTP requests.
 */
object LyricsBinimum {
    const val API = "https://lyrics-api.binimum.org/lyrics"
    const val MAX_TTML_BYTES = 4 * 1024 * 1024L

    private val ALLOWED_HOSTS = setOf("lrc.red", "lyrics-api.binimum.org", "binimum.org")
    private val VERSION_MARKERS = setOf(
        "live", "remix", "mix", "slowed", "sped", "speed", "nightcore", "daycore",
        "acoustic", "instrumental", "inst", "karaoke", "cover", "demo", "offvocal",
    )
    private val DASHES = listOf(" - ", " – ", " — ", " － ")
    private val NOT_WORD = Regex("""[^\p{L}\p{N}]+""")

    data class Candidate(
        val lyricsUrl: String,
        val timingType: String?,
        val durationSec: Int?,
        val trackName: String,
        val artistName: String,
    )

    internal fun isAllowedUrl(url: String): Boolean {
        val parsed = url.toHttpUrlOrNull() ?: return false
        return parsed.scheme == "https" && parsed.host.lowercase() in ALLOWED_HOSTS
    }

    private fun latin(s: String): Boolean {
        var i = 0
        while (i < s.length) {
            val c = s.codePointAt(i)
            if (Character.isLetter(c) && !(c < 0x80 || c in 0xC0..0x24F || c in 0x1E00..0x1EFF)) return false
            i += Character.charCount(c)
        }
        return true
    }

    /** Extracts a secondary title after a dash or inside trailing parentheses (e.g. "Replicant" in "レプリカント - Replicant"). */
    internal fun titleVariants(title: String): List<String> {
        val out = LinkedHashSet<String>()
        val trimmed = title.trim()
        LyricsNetease.norm(trimmed).takeIf { it.isNotEmpty() }?.let { out += it }
        LyricsNetease.titleBeforeTranslation(trimmed)?.let { LyricsNetease.norm(it) }?.takeIf { it.isNotEmpty() }?.let { out += it }
        for (dash in DASHES) {
            val at = trimmed.lastIndexOf(dash)
            if (at > 0) {
                val after = trimmed.substring(at + dash.length).trim()
                LyricsNetease.norm(after).takeIf { it.length >= 2 }?.let { out += it }
            }
        }
        val open = trimmed.indexOfLast { it == '(' || it == '（' }
        val close = trimmed.lastIndexOfAny(charArrayOf(')', '）'))
        if (open >= 0 && close > open) {
            val inside = trimmed.substring(open + 1, close).trim()
            val words = inside.lowercase().split(NOT_WORD).filter { it.isNotEmpty() }
            if (words.isNotEmpty() && words.none { it in VERSION_MARKERS }) {
                LyricsNetease.norm(inside).takeIf { it.length >= 2 }?.let { out += it }
            }
        }
        return out.toList()
    }

    private fun versionMarkersOf(text: String): Set<String> =
        text.lowercase().split(NOT_WORD).filter { it in VERSION_MARKERS }.toSet()

    private class Scored(
        val cand: Candidate,
        val directTitle: Boolean,
        val directArtist: Boolean,
        val wordSynced: Boolean,
        val durDiff: Int,
    )

    /**
     * Picks the single best matching TTML candidate from [results] for ([title], [artist], [durationSec]).
     * Rejects wrong durations (> 4 s), version mismatches (live/remix/karaoke/instrumental), and untrusted URLs.
     */
    fun pick(results: List<JsonElement>, title: String, artist: String, durationSec: Int?): Candidate? {
        val wantedTitles = titleVariants(title)
        val wantedArtist = LyricsNetease.norm(artist)
        if (wantedTitles.isEmpty()) return null
        val wantedMarkers = versionMarkersOf(title)
        val titleIsLatin = latin(title)
        val artistIsLatin = latin(artist)

        val direct = ArrayList<Scored>()
        val crossScript = ArrayList<Scored>()

        for (item in results) {
            val url = item["lyricsUrl"].str?.trim()?.takeIf { isAllowedUrl(it) } ?: continue
            val trackName = item["track_name"].str?.trim().orEmpty()
            val artistName = item["artist_name"].str?.trim().orEmpty()
            if (trackName.isEmpty()) continue

            val candMarkers = versionMarkersOf(trackName)
            if (candMarkers != wantedMarkers && (candMarkers - wantedMarkers).isNotEmpty()) continue

            val candDur = item["duration"].double?.toInt()
            val durDiff = if (durationSec != null && durationSec > 0 && candDur != null && candDur > 0) {
                abs(candDur - durationSec)
            } else if (durationSec != null && durationSec > 0) {
                continue
            } else {
                0
            }
            if (durDiff > 4) continue

            val normTrack = LyricsNetease.norm(trackName)
            val normArtist = LyricsNetease.norm(artistName)
            val artistMatch = wantedArtist.isEmpty() ||
                normArtist == wantedArtist ||
                (wantedArtist.length >= 2 && (normArtist.contains(wantedArtist) || wantedArtist.contains(normArtist)))
            val crossScriptArtist = wantedArtist.isNotEmpty() && artistName.isNotEmpty() && latin(artistName) != artistIsLatin
            if (!artistMatch && !(crossScriptArtist && durDiff <= 2)) continue

            val titleMatch = wantedTitles.any { w ->
                normTrack == w ||
                    (w.length >= 3 && normTrack.length >= 3 && (normTrack.contains(w) || w.contains(normTrack)))
            }
            val timingType = item["timing_type"].str?.lowercase()
            val wordSynced = timingType == "word" || timingType == "syllable"
            val cand = Candidate(url, timingType, candDur, trackName, artistName)

            if (titleMatch) {
                direct += Scored(cand, directTitle = true, directArtist = artistMatch, wordSynced = wordSynced, durDiff = durDiff)
            } else if (artistMatch && !titleIsLatin && latin(trackName) && durationSec != null && durationSec > 0 && durDiff <= 1) {
                // Non-Latin song (e.g. "愛の花") indexed in Romanized form ("ai no hana") under the exact same artist & length.
                crossScript += Scored(cand, directTitle = false, directArtist = true, wordSynced = wordSynced, durDiff = durDiff)
            }
        }

        val order = compareBy<Scored>({ !it.directArtist }, { !it.wordSynced }, { it.durDiff })
        direct.minWithOrNull(order)?.let { return it.cand }

        // Only accept cross-script duration fallback when there is a single unambiguous track within 1 s.
        if (crossScript.size == 1) return crossScript[0].cand
        val exact = crossScript.filter { it.durDiff == 0 }
        if (exact.size == 1) return exact[0].cand
        return null
    }

    /** Parses a Binimum TTML document into [LyricsProvider.BiniRich] or [LyricsProvider.BiniSynced]. */
    fun parse(ttml: String, timingType: String?, durMs: Int): Lyrics? {
        val parsed = LyricsParse.ttml(ttml, durMs)
        if (parsed.lines.isEmpty()) return null
        val isWord = when (timingType?.lowercase()) {
            "line" -> false
            "word", "syllable" -> parsed.wordSynced
            else -> parsed.wordSynced
        }
        val provider = if (isWord) LyricsProvider.BiniRich else LyricsProvider.BiniSynced
        return LyricsClient.make(provider, parsed.lines, parsed.language, parsed.songwriters)
    }
}
