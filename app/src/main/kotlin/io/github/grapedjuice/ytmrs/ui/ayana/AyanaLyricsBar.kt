package io.github.grapedjuice.ytmrs.ui.ayana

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
import androidx.compose.ui.platform.LocalConfiguration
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
import io.github.grapedjuice.ytmrs.player.KaraokeStrength
import io.github.grapedjuice.ytmrs.player.YtmServices
import io.github.grapedjuice.ytmrs.ui.LocalSpec
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.LyricsOptions
import io.github.grapedjuice.ytmrs.ui.SongLyrics
import io.github.grapedjuice.ytmrs.ui.Ui
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.np.PDim
import io.github.grapedjuice.ytmrs.ui.np.PText
import io.github.grapedjuice.ytmrs.ui.tight
import io.github.grapedjuice.ytmrs.ui.translationOf

/**
 * 1-tap toggle bar for 3-Layer JP / AniSong Lyrics:
 * 1. Original (Kanji / Kana) — keeps original script visible alongside Romaji
 * 2. Romaji — phonetic romanization beneath each line
 * 3. Translation — Indonesian (or chosen language) translation layer
 */
@Composable
internal fun LyricsLayerChips(
    ui: Ui,
    options: LyricsOptions,
    modifier: Modifier = Modifier,
) {
    val localeLang = LocalConfiguration.current.locales[0].language
    val defaultLang = if (localeLang == "in" || localeLang == "id") "id" else LyricsOptions.DEFAULT_TARGET
    val originalOn = !(options.romanization && options.romanizedOnly)
    val romajiOn = options.romanization
    val translationOn = options.translation
    val transCode = (options.translationLang ?: defaultLang).uppercase()

    val style = LocalSpec.current.style
    val radius = if (style == LookStyle.Walkman) 6.dp else 999.dp
    val soundPrefs = YtmServices.get(LocalContext.current).soundPrefs
    val karaoke by soundPrefs.karaoke.collectAsState()

    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LayerChip(
            label = "漢字 ${stringResource(R.string.lyrics_layer_original)}",
            active = originalOn,
            shape = RoundedCornerShape(radius),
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
            shape = RoundedCornerShape(radius),
        ) {
            ui.lyrics.setOptions { o ->
                val next = !o.romanization
                o.copy(romanization = next, romanizedOnly = if (!next) false else o.romanizedOnly)
            }
        }
        LayerChip(
            label = "${stringResource(R.string.lyrics_layer_translation)} $transCode",
            active = translationOn,
            shape = RoundedCornerShape(radius),
        ) {
            ui.lyrics.setOptions { o ->
                val next = !o.translation
                val lang = o.translationLang ?: if (next) defaultLang else null
                o.copy(translation = next, translationLang = lang)
            }
        }
        LayerChip(
            label = stringResource(R.string.karaoke_short),
            active = karaoke != KaraokeStrength.Off,
            shape = RoundedCornerShape(radius),
        ) {
            soundPrefs.setKaraoke(if (karaoke == KaraokeStrength.Off) KaraokeStrength.Medium else KaraokeStrength.Off)
        }
    }
}

@Composable
private fun LayerChip(
    label: String,
    active: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    val bg = if (active) Ytm.accentSoft else Ytm.npChip
    val fg = if (active) (if (Ytm.light) Ytm.accentText else PText) else PDim
    val border = if (active) Ytm.accent.copy(alpha = 0.65f) else Ytm.line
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

/** Finds the active lyric line at [positionMs] (with [SongLyrics.offsetMs] applied) for Desk Stand ambient display. */
internal fun activeThreeLayerLine(song: SongLyrics?, positionMs: Long): ActiveThreeLayerLine? {
    val lyrics: Lyrics = song?.lyrics ?: return null
    val lines = lyrics.lines
    if (lines.isEmpty()) return null
    val shifted = positionMs + song.offsetMs
    val current: LyricLine = lines.lastOrNull { it.startMs >= 0 && it.startMs <= shifted }
        ?: lines.firstOrNull { it.text.isNotBlank() }
        ?: return null
    val opts = song.shown
    val romaji = current.romanization?.takeIf { opts.romanization && it.isNotBlank() && it != current.text }
    val trans = if (opts.translation) translationOf(current, opts.target)?.takeIf { it.isNotBlank() && it != current.text } else null
    return ActiveThreeLayerLine(
        original = current.text,
        romaji = romaji,
        translation = trans,
    )
}
