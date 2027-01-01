package io.github.grapedjuice.ytmrs.innertube

import kotlinx.serialization.json.JsonElement
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.Inflater
import kotlin.math.abs

/**
 * Direct public KuGou KRC syllable-synced lyrics decoder, matcher, and parser.
 * KRC files encode per-syllable timing (`[lineStart,lineDur]<wordOffset,wordDur,0>text...`)
 * inside a XOR-masked zlib stream starting with the 4-byte ASCII magic `"krc1"`.
 * Pure functions; [LyricsClient] executes the HTTPS requests.
 */
object LyricsKugou {
    const val SONG_SEARCH_URL = "https://mobileservice.kugou.com/api/v3/search/song"
    const val KRC_SEARCH_URL = "https://krcs.kugou.com/search"
    const val KRC_DOWNLOAD_URL = "https://krcs.kugou.com/download"

    private const val MAX_DECODED_BYTES = 4 * 1024 * 1024
    private val KRC_KEY = byteArrayOf(
        64, 71, 97, 119, 94, 50, 116, 71,
        81, 54, 49, 45, 206.toByte(), 210.toByte(), 110, 105,
    )

    private val LINE_RE = Regex("""^\[\s*(\d{1,9})\s*,\s*(\d{1,9})\s*](.*)$""")
    private val WORD_RE = Regex("""<\s*(\d{1,9})\s*,\s*(\d{1,9})\s*,\s*-?\d{1,9}\s*>""")
    private val OFFSET_RE = Regex("""^\[offset:\s*([+-]?\d+)\s*]$""", RegexOption.IGNORE_CASE)
    private val LANG_RE = Regex("""^\[language:([A-Za-z0-9+/=]+)]$""")
    private val NOT_WORD = Regex("""[^\p{L}\p{N}]+""")

    private val VERSION_MARKERS = setOf(
        "live", "remix", "mix", "slowed", "sped", "speed", "nightcore", "daycore",
        "acoustic", "instrumental", "inst", "karaoke", "cover", "demo", "offvocal", "dj",
    )
    private val VERSION_CJK = listOf("伴奏", "翻唱", "现场", "現場", "纯音乐", "純音樂")

    private val EXTRA_CREDIT_LABELS = setOf(
        "instruments", "allinstruments", "soundproducedby", "producedby", "recordedby",
        "mixedby", "masteredby", "arrangedby", "vocaldirection", "recording", "strings",
        "programming", "keyboard", "keyboards", "synthesizer", "synth", "chorus", "op", "sp",
        "监制", "監製", "出品", "发行", "發行", "企划", "企劃", "统筹", "統籌",
        "录音棚", "錄音棚", "混音室", "母带", "母帶", "和声编写", "弦乐", "乐器",
    )

    data class SongHit(
        val hash: String,
        val songName: String,
        val singerName: String,
        val durationMs: Int,
    )

    data class Candidate(
        val id: String,
        val accessKey: String,
        val durationMs: Int,
        val score: Int,
    )

    /** Decodes a Base64 KRC payload (`"krc1"` + XOR + zlib) to UTF-8 text, or null if malformed. */
    fun decodeBase64(base64Content: String): String? {
        val raw = runCatching { Base64.getMimeDecoder().decode(base64Content.trim()) }.getOrNull() ?: return null
        return decodeBytes(raw)
    }

    /** Decodes raw KRC bytes (`"krc1"` + XOR + zlib) to UTF-8 text, bounded to [MAX_DECODED_BYTES]. */
    fun decodeBytes(raw: ByteArray): String? {
        if (raw.size <= 6) return null
        if (raw[0] != 'k'.code.toByte() || raw[1] != 'r'.code.toByte() || raw[2] != 'c'.code.toByte() || raw[3] != '1'.code.toByte()) {
            return null
        }
        val xored = ByteArray(raw.size - 4) { i ->
            (raw[i + 4].toInt() xor KRC_KEY[i and 15].toInt()).toByte()
        }
        val inflater = Inflater()
        return try {
            inflater.setInput(xored)
            val out = ByteArrayOutputStream(minOf(xored.size * 3, 64 * 1024))
            val buf = ByteArray(8192)
            while (!inflater.finished()) {
                val n = inflater.inflate(buf)
                if (n == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                } else {
                    if (out.size() + n > MAX_DECODED_BYTES) return null
                    out.write(buf, 0, n)
                }
            }
            out.toString(Charsets.UTF_8.name())
        } catch (_: Exception) {
            null
        } finally {
            inflater.end()
        }
    }

    private fun hasBadVersion(candText: String, wantedText: String): Boolean {
        val wanted = wantedText.lowercase().split(NOT_WORD).filter { it in VERSION_MARKERS }.toSet()
        val found = candText.lowercase().split(NOT_WORD).filter { it in VERSION_MARKERS }.toSet()
        if ((found - wanted).isNotEmpty()) return true
        for (cjk in VERSION_CJK) {
            if (cjk in candText && cjk !in wantedText) return true
        }
        return false
    }

    /** Picks the closest matching song from `mobileservice.kugou.com/api/v3/search/song` results. */
    fun pickSong(info: List<JsonElement>, title: String, artist: String, durMs: Int): SongHit? {
        if (durMs <= 0) return null
        val variants = LyricsBinimum.titleVariants(title)
        if (variants.isEmpty()) return null
        val wantedArtist = LyricsNetease.norm(artist)
        var best: SongHit? = null
        var bestScore = Int.MAX_VALUE
        for (item in info) {
            val hash = item["hash"].str?.takeIf { it.isNotBlank() } ?: continue
            val songName = item["songname"].str?.trim().orEmpty()
            val singerName = item["singername"].str?.trim().orEmpty()
            val sec = item["duration"].double?.toInt() ?: continue
            val ms = sec * 1000
            val diff = abs(ms - durMs)
            if (diff > 4000 || songName.isEmpty()) continue
            if (hasBadVersion(songName, title)) continue

            val normSong = LyricsNetease.norm(songName)
            val titleMatch = variants.any { v ->
                normSong == v || (v.length >= 2 && (normSong.contains(v) || v.contains(normSong)))
            }
            if (!titleMatch) continue

            val normSinger = LyricsNetease.norm(singerName)
            val artistBonus = if (wantedArtist.isNotEmpty() && (normSinger == wantedArtist || normSinger.contains(wantedArtist) || wantedArtist.contains(normSinger))) 0 else 500
            val rank = diff + artistBonus
            if (rank < bestScore) {
                bestScore = rank
                best = SongHit(hash, songName, singerName, ms)
            }
        }
        return best
    }

    /** Picks the best KRC lyric candidate from `krcs.kugou.com/search` within 4 s of [durMs]. */
    fun pickCandidate(candidates: List<JsonElement>, title: String, durMs: Int): Candidate? {
        if (durMs <= 0) return null
        val valid = ArrayList<Candidate>()
        for (c in candidates) {
            val id = c["id"].str?.takeIf { it.isNotBlank() } ?: continue
            val key = c["accesskey"].str?.takeIf { it.isNotBlank() } ?: continue
            val candDur = c["duration"].double?.toInt() ?: continue
            val song = c["song"].str.orEmpty()
            if (abs(candDur - durMs) > 4000) continue
            if (hasBadVersion(song, title)) continue
            val score = c["score"].double?.toInt() ?: 0
            valid += Candidate(id, key, candDur, score)
        }
        return valid.minWithOrNull(
            compareBy<Candidate>(
                { if (abs(it.durationMs - durMs) <= 1500) 0 else 1 },
                { -it.score },
                { abs(it.durationMs - durMs) },
            ),
        )
    }

    private fun isNotice(text: String): Boolean {
        val t = text.trim()
        if (t.isEmpty() || "纯音乐，请欣赏" in t || "純音樂，請欣賞" in t) return true
        val head = t.substringBefore(':').substringBefore('：')
        return head != t && ("版权" in head || "版權" in head)
    }

    private fun isExtraCredit(text: String): Boolean {
        val t = text.trim()
        val i = t.indexOfFirst { it == ':' || it == '：' }
        if (i <= 0) return false
        val normLabel = t.substring(0, i).lowercase().filter { it.isLetterOrDigit() || it in '\u4e00'..'\u9fff' }
        return normLabel in EXTRA_CREDIT_LABELS
    }

    private fun isTitleIntro(text: String, syllables: List<LyricWord>, title: String, artist: String): Boolean {
        val h = LyricsNetease.norm(text)
        val t = LyricsNetease.norm(LyricsNetease.titleBeforeTranslation(title) ?: title)
        val a = LyricsNetease.norm(artist)
        if (t.isNotEmpty() && h.contains(t) && ((a.isNotEmpty() && h.contains(a)) || '-' in text || '－' in text || h.length < t.length + 14)) {
            return true
        }
        // Fake intro where every syllable has identical duration (e.g. 14 ms or 527 ms credit banner).
        if (syllables.size >= 4) {
            val firstDur = syllables[0].endMs - syllables[0].startMs
            if (syllables.all { abs((it.endMs - it.startMs) - firstDur) <= 2 }) return true
        }
        return false
    }

    private fun parseLanguageMeta(text: String): Pair<List<List<String>>, List<List<String>>> {
        var romanRows: List<List<String>> = emptyList()
        var transRows: List<List<String>> = emptyList()
        for (raw in text.lineSequence()) {
            val m = LANG_RE.find(raw.trim()) ?: continue
            val decoded = runCatching { String(Base64.getMimeDecoder().decode(m.groupValues[1]), Charsets.UTF_8) }.getOrNull() ?: continue
            val json = runCatching { InnerTube.json.parseToJsonElement(decoded) }.getOrNull() ?: continue
            for (entry in json["content"].items) {
                val type = entry["type"].double?.toInt() ?: continue
                val rows = entry["lyricContent"].items.map { row -> row.items.map { it.str.orEmpty() } }
                if (type == 0 && romanRows.isEmpty()) romanRows = rows
                if (type == 1 && transRows.isEmpty()) transRows = rows
            }
            break
        }
        return romanRows to transRows
    }

    /**
     * Parses decoded KRC text into [LyricsProvider.LegatoRich]. Returns null if the file has no
     * genuine syllable timing (fewer than 2 sung timed lines, or uniform fake durations).
     */
    fun parse(text: String, songMs: Int, title: String, artist: String): Lyrics? {
        var offsetMs = 0
        for (raw in text.lineSequence()) {
            val m = OFFSET_RE.find(raw.trim()) ?: continue
            offsetMs = m.groupValues[1].toIntOrNull() ?: 0
            break
        }
        val (romanRows, transRows) = parseLanguageMeta(text)
        val writers = ArrayList<String>()
        val sungLines = ArrayList<LyricLine>()
        var rawLineIndex = 0

        for (raw in text.lineSequence()) {
            val trimmed = raw.trim()
            val m = LINE_RE.find(trimmed) ?: continue
            val rowIdx = rawLineIndex++
            val lineStart = (m.groupValues[1].toIntOrNull() ?: continue) - offsetMs
            val lineDur = m.groupValues[2].toIntOrNull() ?: continue
            val rest = m.groupValues[3]
            val stamps = WORD_RE.findAll(rest).toList()
            if (stamps.isEmpty()) continue

            val words = ArrayList<LyricWord>(stamps.size)
            for (i in stamps.indices) {
                val s = stamps[i]
                val wOffset = s.groupValues[1].toIntOrNull() ?: continue
                val wDur = s.groupValues[2].toIntOrNull() ?: continue
                val nextAt = stamps.getOrNull(i + 1)?.range?.first ?: rest.length
                val piece = rest.substring(s.range.last + 1, nextAt)
                if (piece.isEmpty()) continue
                val absStart = (lineStart + wOffset).coerceAtLeast(0)
                val absEnd = (absStart + wDur).coerceAtLeast(absStart)
                words += LyricWord(absStart, absEnd, piece)
            }
            val lineText = words.joinToString("") { it.text }.trim()
            if (lineText.isEmpty() || isNotice(lineText)) continue
            writers += LyricsParse.writersOn(lineText)
            if (LyricsParse.isCreditLine(lineText) || isExtraCredit(lineText)) continue
            if (sungLines.size < 5 && isTitleIntro(lineText, words, title, artist)) continue

            // Optional native per-syllable Latin romanization from [language:] header.
            val romRow = romanRows.getOrNull(rowIdx).orEmpty()
            var romanText: String? = null
            var romanWords: List<LyricWord> = emptyList()
            if (romRow.size == words.size && romRow.any { it.isNotBlank() }) {
                val joined = romRow.joinToString(" ") { it.trim() }.replace(Regex("\\s+"), " ").trim()
                if (joined.isNotEmpty() && !TranslateParse.nonLatin(joined)) {
                    romanText = joined
                    romanWords = words.indices.mapNotNull { idx ->
                        val rt = romRow[idx].trim()
                        if (rt.isEmpty()) null
                        else LyricWord(words[idx].startMs, words[idx].endMs, if (idx < words.lastIndex) "$rt " else rt)
                    }
                }
            }

            val transText = transRows.getOrNull(rowIdx)?.joinToString("")?.trim()?.takeIf { it.isNotEmpty() }
            val translations = if (transText != null && !transText.equals(lineText, ignoreCase = true)) {
                mapOf("zh-Hans" to transText)
            } else {
                emptyMap()
            }

            val clampedStart = lineStart.coerceAtLeast(0)
            val endMs = maxOf(clampedStart + lineDur, words.maxOf { it.endMs })
            sungLines += LyricLine(
                startMs = clampedStart,
                endMs = endMs,
                text = lineText,
                words = words,
                translations = translations,
                romanization = romanText,
                romanWords = romanWords,
            )
        }

        if (sungLines.size < 2) return null
        val allWordDurs = sungLines.flatMap { l -> l.words.map { it.endMs - it.startMs }.filter { it > 0 } }
        if (allWordDurs.size < 4) return null
        // Reject fake KRCs where every single word has identical duration.
        if (allWordDurs.distinct().size <= 1) return null

        val withBreaks = LyricsParse.withInstrumentals(sungLines, songMs)
        return LyricsClient.make(LyricsProvider.LegatoRich, withBreaks, null, LyricsParse.dedup(writers))
    }
}
