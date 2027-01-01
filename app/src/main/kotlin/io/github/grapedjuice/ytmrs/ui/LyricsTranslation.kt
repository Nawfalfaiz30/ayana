package io.github.grapedjuice.ytmrs.ui

import io.github.grapedjuice.ytmrs.innertube.LyricLine
import io.github.grapedjuice.ytmrs.innertube.LyricWord
import io.github.grapedjuice.ytmrs.innertube.Lyrics
import io.github.grapedjuice.ytmrs.innertube.TranslateParse

/** Which lyric lines need a machine translation or romanization, and putting them in. Pure, so it is tested. */
object LyricsTranslation {
    /**
     * The language to translate lyrics in [language] into: [target], or [fallback] when they are
     * already in that one; null when they are in one of the languages to [leave] alone (base
     * codes). Lyrics whose source does not say their language are translated into [target].
     */
    fun into(language: String?, target: String, fallback: String?, leave: Set<String>): String? {
        val from = language?.let { TranslateParse.base(it) }?.takeIf { it.isNotEmpty() } ?: return target
        return when {
            from in leave -> null
            fallback != null && from == TranslateParse.base(target) && TranslateParse.base(fallback) != from -> fallback
            else -> target
        }
    }

    /** The indices of the sung lines not in Latin letters and without a romanization. */
    fun unromanized(lyrics: Lyrics): List<Int> =
        lyrics.lines.indices.filter { i ->
            val l = lyrics.lines[i]
            !l.instrumental && l.romanization.isNullOrBlank() && TranslateParse.nonLatin(l.text)
        }

    /**
     * [lyrics] with the romanization in place of each line that has one; the others stay, and so does
     * one that says the same, with its own times. Words
     * keep the source's own timing for them, or share the line's by their length.
     */
    fun romanized(lyrics: Lyrics): Lyrics = lyrics.copy(
        lines = lyrics.lines.map { l ->
            val text = l.romanization?.trim()
            when {
                l.instrumental || text.isNullOrEmpty() || text.equals(l.text.trim(), ignoreCase = true) -> l
                else -> l.copy(
                    text = text,
                    words = l.romanWords.ifEmpty { if (l.words.isEmpty()) emptyList() else spread(text, l.startMs, l.endMs) },
                    romanization = null,
                    romanWords = emptyList(),
                )
            }
        },
    )

    /** [text]'s words, sharing the time from [startMs] to [endMs] by their length. Spaces take none: they go with the word before them. */
    fun spread(text: String, startMs: Int, endMs: Int): List<LyricWord> {
        val words = Regex("\\S+\\s*").findAll(text.trimStart()).map { it.value }.toList()
        val total = words.sumOf { it.trim().length }.coerceAtLeast(1)
        val len = (endMs - startMs).coerceAtLeast(0).toLong()
        var done = 0
        return words.map { w ->
            val from = startMs + (len * done / total).toInt()
            done += w.trim().length
            LyricWord(from, startMs + (len * done / total).toInt(), w)
        }
    }

    /**
     * Mora-aware character weight for synthetic timing: Kanji typically spans ~2 morae,
     * prolonged vowel marks (`ー`) add ~1.2 morae, regular Kana/Hangul 1.0, small Kana 0.5,
     * Latin/digits 0.55, and punctuation 0.
     */
    private fun moraWeight(text: String): Double {
        var total = 0.0
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            total += when {
                cp in 0x3400..0x4DBF || cp in 0x4E00..0x9FFF || cp in 0xF900..0xFAFF || cp in 0x20000..0x3134F -> 2.0
                cp == 0x30FC -> 1.2
                cp in SMALL_KANA -> 0.5
                cp in 0x3041..0x30FF || cp in 0x31F0..0x31FF || cp in 0xFF66..0xFF9F || cp in 0xAC00..0xD7AF -> 1.0
                Character.isLetterOrDigit(cp) -> 0.55
                else -> 0.0
            }
            i += Character.charCount(cp)
        }
        return total
    }

    private val SMALL_KANA = setOf(
        0x3041, 0x3043, 0x3045, 0x3047, 0x3049, 0x3063, 0x3083, 0x3085, 0x3087, 0x308E,
        0x30A1, 0x30A3, 0x30A5, 0x30A7, 0x30A9, 0x30C3, 0x30E3, 0x30E5, 0x30E7, 0x30EE,
    )

    /**
     * Weighted proportional spread for line-synced lyrics that have no per-word server timestamps,
     * so Kanji/elongated syllables receive realistic singing time instead of uniform UTF-16 slices.
     */
    fun weightedSpread(text: String, startMs: Int, endMs: Int): List<LyricWord> {
        val words = Regex("\\S+\\s*").findAll(text.trimStart()).map { it.value }.toList()
        if (words.isEmpty()) return emptyList()
        val weights = DoubleArray(words.size) { i -> moraWeight(words[i]).coerceAtLeast(0.25) }
        val total = weights.sum().coerceAtLeast(0.25)
        val len = (endMs - startMs).coerceAtLeast(0).toDouble()
        var done = 0.0
        return words.mapIndexed { i, w ->
            val from = startMs + (len * done / total).toInt()
            done += weights[i]
            val to = (startMs + (len * done / total).toInt()).coerceAtLeast(from)
            LyricWord(from, to, w)
        }
    }

    /**
     * Non-linearly time-warps [romanText] onto the real per-syllable/per-word timestamps of [mainWords].
     * When word counts match directly (1-to-1 or space-grouped), timestamps transfer verbatim; otherwise
     * a monotone piecewise-linear mora curve preserves fast beginnings and long held ending syllables.
     */
    fun warp(romanText: String, mainWords: List<LyricWord>, fallbackStartMs: Int, fallbackEndMs: Int): List<LyricWord> {
        val romanWords = Regex("\\S+\\s*").findAll(romanText.trimStart()).map { it.value }.toList()
        if (romanWords.isEmpty()) return emptyList()
        val sung = mainWords.filter { !it.background && it.text.isNotBlank() && it.endMs >= it.startMs }
        if (sung.size <= 1) {
            val s = sung.firstOrNull()?.startMs ?: fallbackStartMs
            val e = sung.firstOrNull()?.endMs?.takeIf { it > s } ?: fallbackEndMs
            return if (e > s) spread(romanText, s, e) else emptyList()
        }

        // 1. Exact 1-to-1 piece count match (e.g. ["愛", "の", "花"] -> ["ai ", "no ", "hana"]).
        if (sung.size == romanWords.size) {
            return romanWords.mapIndexed { i, w -> LyricWord(sung[i].startMs, sung[i].endMs, w) }
        }

        // 2. Exact match on whitespace-delimited main word groups.
        val groups = ArrayList<Pair<Int, Int>>()
        var gStart = -1
        var gEnd = -1
        for (piece in mainWords) {
            if (piece.background) continue
            if (piece.text.isBlank()) {
                if (gStart >= 0) {
                    groups += gStart to gEnd
                    gStart = -1
                }
                continue
            }
            if (gStart < 0) gStart = piece.startMs
            gEnd = maxOf(gEnd, piece.endMs)
            if (piece.text.last().isWhitespace()) {
                groups += gStart to gEnd
                gStart = -1
            }
        }
        if (gStart >= 0) groups += gStart to gEnd
        if (groups.size == romanWords.size) {
            return romanWords.mapIndexed { i, w -> LyricWord(groups[i].first, groups[i].second, w) }
        }

        // 3. General piecewise-linear mora curve mapping Romaji progress onto mainWords' real timeline.
        val mainCum = DoubleArray(sung.size + 1)
        for (i in sung.indices) {
            mainCum[i + 1] = mainCum[i] + moraWeight(sung[i].text).coerceAtLeast(0.25)
        }
        val totalMain = mainCum.last().coerceAtLeast(0.25)

        fun timeAt(fraction: Double): Int {
            val target = fraction.coerceIn(0.0, 1.0) * totalMain
            var lo = 0
            var hi = sung.lastIndex
            while (lo < hi) {
                val mid = (lo + hi) ushr 1
                if (mainCum[mid + 1] < target) lo = mid + 1 else hi = mid
            }
            val span = (mainCum[lo + 1] - mainCum[lo]).coerceAtLeast(1e-6)
            val local = ((target - mainCum[lo]) / span).coerceIn(0.0, 1.0)
            val w = sung[lo]
            return w.startMs + ((w.endMs - w.startMs) * local).toInt()
        }

        val romanWeights = DoubleArray(romanWords.size) { i ->
            romanWords[i].count { Character.isLetterOrDigit(it) }.coerceAtLeast(1).toDouble()
        }
        val totalRoman = romanWeights.sum().coerceAtLeast(1.0)
        var done = 0.0
        var prevEnd = sung.first().startMs
        return romanWords.mapIndexed { i, w ->
            val rawStart = timeAt(done / totalRoman)
            done += romanWeights[i]
            val rawEnd = timeAt(done / totalRoman)
            val from = maxOf(rawStart, prevEnd)
            val to = maxOf(rawEnd, from)
            prevEnd = to
            LyricWord(from, to, w)
        }
    }

    /** The translation the line ships in [target], or in its base language ("pt" for "pt-PT"); null when it has none. */
    fun shipped(line: LyricLine, target: String): String? {
        val exact = line.translations[target]?.takeIf { it.isNotBlank() }
        if (exact != null) return exact
        return line.translations.entries.firstOrNull { TranslateParse.sameLanguage(it.key, target) && it.value.isNotBlank() }?.value
    }

    /** The indices of the sung lines with no shipped translation into [target]: what is asked for. */
    fun missing(lyrics: Lyrics, target: String): List<Int> =
        lyrics.lines.indices.filter { i ->
            val l = lyrics.lines[i]
            !l.instrumental && l.text.isNotBlank() && l.text.trim() != "\u266a" && shipped(l, target) == null
        }

    /**
     * [lyrics] with each line's translation into [target] (null: none) stored under it, the
     * shipped one or else [machine]'s, and [roman]'s romanization for a line without one. Both by line index.
     */
    fun apply(lyrics: Lyrics, target: String?, machine: Map<Int, String?>, roman: Map<Int, String?> = emptyMap()): Lyrics =
        lyrics.copy(
            lines = lyrics.lines.mapIndexed { i, l ->
                val t = target?.let { shipped(l, it) ?: machine[i]?.takeIf { m -> m.isNotBlank() } }
                val r = if (l.romanization.isNullOrBlank()) roman[i]?.takeIf { it.isNotBlank() } else null
                if (t == null && r == null) {
                    l
                } else {
                    l.copy(translations = if (t == null) l.translations else l.translations + (target to t), romanization = r ?: l.romanization)
                }
            },
        )
}

/** What a line shows, as it is copied and shared: its text, and nothing for a pause. */
internal fun shownText(line: LyricLine): String = if (line.instrumental) "" else LyricsTiming.lineText(line).trim()

/** The line's translation in [lang]. */
fun translationOf(line: LyricLine, lang: String?): String? =
    (lang?.let { line.translations[it] } ?: line.translations.values.firstOrNull())?.takeIf { it.isNotBlank() }
