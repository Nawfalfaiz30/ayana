package io.github.grapedjuice.ytmrs.ui.ayana

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.innertube.LyricLine
import io.github.grapedjuice.ytmrs.innertube.Lyrics
import io.github.grapedjuice.ytmrs.innertube.LyricsSync
import io.github.grapedjuice.ytmrs.player.KaraokeStrength
import io.github.grapedjuice.ytmrs.player.PlayerState
import io.github.grapedjuice.ytmrs.player.Tempo
import io.github.grapedjuice.ytmrs.player.YtmServices
import io.github.grapedjuice.ytmrs.ui.LyricsOptions
import io.github.grapedjuice.ytmrs.ui.SongLyrics
import io.github.grapedjuice.ytmrs.ui.Ui
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.np.PDim
import io.github.grapedjuice.ytmrs.ui.np.PText
import io.github.grapedjuice.ytmrs.ui.tight
import io.github.grapedjuice.ytmrs.ui.translationOf
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 1-tap toggle bar for 3-Layer JP / AniSong Lyrics & language-study controls:
 * 1. Original (Kanji / Kana) — keeps original script visible alongside Romaji
 * 2. Romaji — phonetic romanization beneath each line
 * 3. Translation — Indonesian (or chosen language) translation layer
 * 4. Loop Current Line — sets A-B loop around the currently sung lyric line
 * 5. Study Speed — quick 1× / 0.85× / 0.75× tempo cycle for shadowing lyrics
 * 6. Karaoke — quick Off -> Strong (88%) -> Max (100%) -> Off toggle
 */
@Composable
internal fun LyricsLayerChips(
    ui: Ui,
    options: LyricsOptions,
    song: SongLyrics? = null,
    state: PlayerState? = null,
    modifier: Modifier = Modifier,
) {
    val originalOn = !(options.romanization && options.romanizedOnly)
    val romajiOn = options.romanization
    val translationOn = options.translation

    val chipShape = ayanaChipShape()
    val services = YtmServices.get(LocalContext.current)
    val soundPrefs = services.soundPrefs
    val playbackPrefs = services.playbackPrefs
    val karaoke by soundPrefs.karaoke.collectAsState()
    val abLoop by services.abRepeat.state.collectAsState()
    val tempoOn by playbackPrefs.tempoOn.collectAsState()
    val speed by playbackPrefs.speed.collectAsState()
    val jam by ui.player.jam.state.collectAsState()

    val trackId = state?.mediaId
    val timedLyrics = song?.lyrics != null && song.lyrics.sync != LyricsSync.None
    val lineLoopOn = trackId != null && abLoop != null && abLoop?.id == trackId && abLoop?.end != null
    val effectiveSpeed = if (tempoOn && !jam.active) speed else 1f
    val studySpeedOn = tempoOn && !jam.active && abs(speed - 1f) > 0.01f

    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LayerChip(
            label = stringResource(R.string.lyrics_layer_original),
            active = originalOn,
            shape = chipShape,
        ) {
            ui.lyrics.setOptions { o ->
                if (o.romanization && o.romanizedOnly) {
                    o.copy(romanizedOnly = false)
                } else if (o.romanization) {
                    o.copy(romanizedOnly = true)
                } else {
                    o.copy(romanization = true, romanizedOnly = false)
                }
            }
        }
        LayerChip(
            label = stringResource(R.string.lyrics_layer_romaji),
            active = romajiOn,
            shape = chipShape,
        ) {
            ui.lyrics.setOptions { o ->
                val next = !o.romanization
                o.copy(romanization = next, romanizedOnly = if (!next) false else o.romanizedOnly)
            }
        }
        LayerChip(
            label = stringResource(R.string.lyrics_layer_translation),
            active = translationOn,
            shape = chipShape,
        ) {
            ui.lyrics.setOptions { o ->
                o.copy(translation = !o.translation)
            }
        }
        if (timedLyrics && trackId != null && !jam.guest) {
            LayerChip(
                label = stringResource(R.string.lyrics_loop_line),
                active = lineLoopOn,
                shape = chipShape,
            ) {
                if (lineLoopOn) {
                    services.abRepeat.stop()
                } else {
                    val bounds = activeLyricLineBoundsSec(song, ui.player.positionMs(), state.durationMs)
                    if (bounds != null) {
                        services.abRepeat.setRange(trackId, bounds.first, bounds.second)
                        ui.player.seekTo((bounds.first * 1000.0).toLong())
                        ui.toast(ui.string(R.string.toast_lyrics_line_loop))
                    }
                }
            }
        }
        if (!jam.active) {
            LayerChip(
                label = Tempo.times(effectiveSpeed),
                active = studySpeedOn,
                shape = chipShape,
            ) {
                val nextSpeed = nextStudySpeed(effectiveSpeed)
                if (abs(nextSpeed - 1f) < 0.01f) {
                    playbackPrefs.setSpeed(1f)
                } else {
                    if (!tempoOn) playbackPrefs.setTempoOn(true)
                    playbackPrefs.setSpeed(nextSpeed)
                }
            }
        }
        val karaokeLabel = if (karaoke == KaraokeStrength.Off) {
            stringResource(R.string.karaoke_short)
        } else {
            "${stringResource(R.string.karaoke_short)} ${(karaoke.attenuation * 100f).roundToInt()}%"
        }
        LayerChip(
            label = karaokeLabel,
            active = karaoke != KaraokeStrength.Off,
            shape = chipShape,
        ) {
            val next = when (karaoke) {
                KaraokeStrength.Off -> KaraokeStrength.Strong
                KaraokeStrength.Soft, KaraokeStrength.Medium, KaraokeStrength.Strong -> KaraokeStrength.Extreme
                KaraokeStrength.Extreme -> KaraokeStrength.Off
            }
            soundPrefs.setKaraoke(next)
        }
    }
}

/** Quick shadowing speed cycle for lyrics language practice: 1.0x -> 0.85x -> 0.75x -> 1.0x. */
internal fun nextStudySpeed(current: Float): Float = when {
    current >= 0.93f -> 0.85f
    current >= 0.80f -> 0.75f
    else -> 1f
}

/** Computes the `(startSec, endSec)` bounds of the currently sung timed lyric line, padded to >= 2.2s for AbRepeat. */
internal fun activeLyricLineBoundsSec(song: SongLyrics?, positionMs: Long, durationMs: Long): Pair<Double, Double>? {
    val lyrics = song?.lyrics ?: return null
    val lines = lyrics.lines.filter { it.startMs >= 0 && !it.instrumental && it.text.isNotBlank() }
    if (lines.isEmpty()) return null
    val shifted = positionMs + song.offsetMs
    val idx = lines.indexOfLast { it.startMs <= shifted }.takeIf { it >= 0 } ?: 0
    val line = lines[idx]
    val startMs = (line.startMs.toLong() - song.offsetMs).coerceAtLeast(0L)
    val rawEndMs = when {
        line.endMs > line.startMs -> line.endMs.toLong() - song.offsetMs
        idx + 1 < lines.size -> lines[idx + 1].startMs.toLong() - song.offsetMs
        durationMs > 0L -> durationMs - 600L
        else -> startMs + 4000L
    }
    val minEndMs = startMs + 2200L
    val maxEndMs = if (durationMs > 0L) (durationMs - 600L).coerceAtLeast(minEndMs) else Long.MAX_VALUE
    val endMs = rawEndMs.coerceAtLeast(minEndMs).coerceAtMost(maxEndMs)
    if (endMs - startMs < 2050L) return null
    return (startMs / 1000.0) to (endMs / 1000.0)
}

@Composable
private fun LayerChip(
    label: String,
    active: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(if (active) Ytm.accentSoft else Ytm.npChip, tween(180), label = "lyrChipBg")
    val fg by animateColorAsState(if (active) (if (Ytm.light) Ytm.accentText else PText) else PDim, tween(180), label = "lyrChipFg")
    val border by animateColorAsState(if (active) Ytm.accent.copy(alpha = 0.65f) else Ytm.line, tween(180), label = "lyrChipBorder")
    Row(
        modifier = Modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(role = Role.Checkbox, onClick = onClick)
            .semantics { selected = active }
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = fg, style = tight(11.5.sp, if (active) FontWeight.Bold else FontWeight.Medium), maxLines = 1)
    }
}

/** Snapshot of the currently active lyric line with all three layers ready for Desk Stand. */
internal data class ActiveThreeLayerLine(
    val original: String,
    val romaji: String?,
    val translation: String?,
)

/** Contextual lyric snapshot with previous and upcoming lines so Desk Stand portrait stays balanced and readable. */
internal data class ActiveThreeLayerContext(
    val lineIndex: Int,
    val prevOriginal: String?,
    val current: ActiveThreeLayerLine,
    val nextOriginal: String?,
)

/** Finds the active lyric line at [positionMs] (with [SongLyrics.offsetMs] applied) for Desk Stand ambient display. */
internal fun activeThreeLayerLine(song: SongLyrics?, positionMs: Long): ActiveThreeLayerLine? =
    activeThreeLayerContext(song, positionMs)?.current

/** Finds the active 3-layer lyric line along with its immediate previous and next sung lines. */
internal fun activeThreeLayerContext(song: SongLyrics?, positionMs: Long): ActiveThreeLayerContext? {
    val lyrics: Lyrics = song?.lyrics ?: return null
    val lines = lyrics.lines
    if (lines.isEmpty()) return null
    val shifted = positionMs + song.offsetMs
    val idx = lines.indexOfLast { it.startMs >= 0 && it.startMs <= shifted && it.text.isNotBlank() }
        .takeIf { it >= 0 }
        ?: lines.indexOfFirst { it.text.isNotBlank() }.takeIf { it >= 0 }
        ?: return null
    val current: LyricLine = lines[idx]
    val opts = song.shown
    val romaji = current.romanization?.takeIf { opts.romanization && it.isNotBlank() && it != current.text }
    val trans = if (opts.translation) translationOf(current, opts.target)?.takeIf { it.isNotBlank() && it != current.text } else null
    val prevOriginal = (idx - 1 downTo 0).asSequence()
        .map { lines[it] }
        .firstOrNull { !it.instrumental && it.text.isNotBlank() }
        ?.text
    val nextOriginal = (idx + 1 until lines.size).asSequence()
        .map { lines[it] }
        .firstOrNull { !it.instrumental && it.text.isNotBlank() }
        ?.text
    return ActiveThreeLayerContext(
        lineIndex = idx,
        prevOriginal = prevOriginal,
        current = ActiveThreeLayerLine(
            original = current.text,
            romaji = romaji,
            translation = trans,
        ),
        nextOriginal = nextOriginal,
    )
}
