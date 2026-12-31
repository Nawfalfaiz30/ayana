package io.github.grapedjuice.ytmrs.ui.np

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.player.AmbientKind
import io.github.grapedjuice.ytmrs.player.AmbientParams
import io.github.grapedjuice.ytmrs.player.KaraokeStrength
import io.github.grapedjuice.ytmrs.player.Normalization
import io.github.grapedjuice.ytmrs.player.Sleep
import io.github.grapedjuice.ytmrs.player.SoundInfo
import io.github.grapedjuice.ytmrs.player.SoundOrigin
import io.github.grapedjuice.ytmrs.player.SoundPrefs
import io.github.grapedjuice.ytmrs.player.YtmServices
import io.github.grapedjuice.ytmrs.ui.Icons
import io.github.grapedjuice.ytmrs.ui.PlaceIcons
import io.github.grapedjuice.ytmrs.ui.PlaceNote
import io.github.grapedjuice.ytmrs.ui.Sheet
import io.github.grapedjuice.ytmrs.ui.SheetTitle
import io.github.grapedjuice.ytmrs.ui.Ui
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.icon
import io.github.grapedjuice.ytmrs.ui.playsElsewhere
import io.github.grapedjuice.ytmrs.ui.rememberOutputName
import io.github.grapedjuice.ytmrs.ui.sheetBottom
import io.github.grapedjuice.ytmrs.ui.tight
import java.text.NumberFormat
import kotlin.math.abs
import kotlin.math.roundToInt

internal object SoundIcons {
    val Format = icon("sound_format", "M9 18V5l12-2v13", "M3 18a3 3 0 1 0 6 0a3 3 0 1 0 -6 0", "M15 16a3 3 0 1 0 6 0a3 3 0 1 0 -6 0")
    val Quality = icon("sound_quality", "M2 20h.01", "M7 20v-4", "M12 20v-8", "M17 20V8", "M22 4v16")
}

/** Opens the sheet about the sound of the song that plays. */
internal fun Ui.openSound() {
    val ui = this
    openSheet { SoundSheet(ui) }
}

/**
 * The sound of the song that plays: its format and quality, where it comes from, how loud it is and
 * where it plays. What isn't known has no row; at a speaker or a computer that is all but the place.
 */
@Composable
private fun SoundSheet(ui: Ui) {
    val services = YtmServices.get(LocalContext.current)
    val state by ui.player.state.collectAsState()
    val now by services.sound.collectAsState()
    val norm by services.playbackPrefs.normalization.collectAsState()
    val place = playsElsewhere(ui)
    val output = rememberOutputName()
    val id = state.mediaId
    val sound = now?.takeIf { place == null && it.videoId == id }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = sheetBottom())) {
        SheetTitle(stringResource(R.string.set_sound))
        if (sound != null) {
            sound.codec?.let { SoundRow(SoundIcons.Format, stringResource(R.string.sound_format), it) }
            soundQuality(sound)?.let { SoundRow(SoundIcons.Quality, stringResource(R.string.sound_quality), it) }
            soundOrigin(sound.origin)?.let { SoundRow(Icons.Link, stringResource(R.string.sound_origin), it) }
        }
        if (place == null && id != null) {
            SoundRow(PlaceIcons.Volume, stringResource(R.string.sound_loudness), loudnessWords(norm, services.loudness[id]))
        }
        SoundRow(PlaceIcons.Phone, stringResource(R.string.sound_place), place ?: output ?: stringResource(R.string.this_phone))
        if (place != null) {
            PlaceNote(stringResource(R.string.sound_elsewhere))
        } else {
            Spacer(Modifier.height(10.dp))
            AmbientMixerCard(services.soundPrefs)
            Spacer(Modifier.height(10.dp))
            KaraokeControlCard(services.soundPrefs)
            Spacer(Modifier.height(10.dp))
            SleepTimerShortcutCard(ui, services)
        }
    }
}

@Composable
private fun SleepTimerShortcutCard(ui: Ui, services: YtmServices) {
    val sleep by ui.player.sleep.collectAsState()
    val jam by ui.player.jam.state.collectAsState()
    val active = sleep != Sleep.Off
    val statusText = when (sleep) {
        Sleep.Off -> stringResource(R.string.ambient_off)
        Sleep.EndOfSong -> stringResource(R.string.sleep_end_short)
        is Sleep.After -> stringResource(R.string.sleep_min_short, (services.sleepTimer.minutesLeft() ?: 1).coerceAtLeast(1))
    }
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(if (active) Ytm.accentSoft else Ytm.surface)
            .border(1.dp, if (active) Ytm.accent.copy(alpha = 0.6f) else Ytm.line2, shape)
            .clickable {
                if (jam.active) {
                    ui.toast(ui.string(R.string.jam_sleep_off))
                } else {
                    ui.closeSheet()
                    ui.show(Sheet.Sleep)
                }
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Moon, contentDescription = null, tint = if (active) Ytm.accentText else Ytm.dim, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(stringResource(R.string.sleep_timer), color = Ytm.text, style = tight(14.sp, FontWeight.Bold), modifier = Modifier.weight(1f))
        Text(statusText, color = if (active) Ytm.accentText else Ytm.dim, style = tight(12.5.sp, FontWeight.SemiBold))
    }
}

@Composable
private fun AmbientMixerCard(soundPrefs: SoundPrefs) {
    val kind by soundPrefs.ambientKind.collectAsState()
    val level by soundPrefs.ambientLevel.collectAsState()
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(Ytm.surface)
            .border(1.dp, Ytm.line2, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.ambient_title), color = Ytm.text, style = tight(14.5.sp, FontWeight.Bold))
                Text(stringResource(R.string.ambient_subtitle), color = Ytm.dim, fontSize = 11.5.sp, lineHeight = 1.3.em)
            }
            if (kind != AmbientKind.Off) {
                Text("$level%", color = Ytm.accentText, style = tight(12.sp, FontWeight.Bold))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val options = listOf(
                AmbientKind.Off to R.string.ambient_off,
                AmbientKind.Rain to R.string.ambient_rain,
                AmbientKind.Vinyl to R.string.ambient_vinyl,
                AmbientKind.Breeze to R.string.ambient_breeze,
            )
            for ((opt, res) in options) {
                val active = opt == kind
                val pillShape = RoundedCornerShape(11.dp)
                Box(
                    Modifier
                        .weight(1f)
                        .clip(pillShape)
                        .background(if (active) Ytm.accent else Ytm.surface2)
                        .border(1.dp, if (active) Ytm.accent else Ytm.line, pillShape)
                        .clickable { soundPrefs.setAmbientKind(opt) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(res),
                        color = if (active) Ytm.onAccent else Ytm.text,
                        style = tight(11.5.sp, if (active) FontWeight.Bold else FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (kind != AmbientKind.Off) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.ambient_volume), color = Ytm.dim, fontSize = 11.5.sp)
                    Text("$level% / ${AmbientParams.MAX_LEVEL}%", color = Ytm.accentText, style = tight(11.sp, FontWeight.Bold))
                }
                Slider(
                    value = level.toFloat(),
                    onValueChange = { soundPrefs.setAmbientLevel(it.roundToInt()) },
                    valueRange = 2f..AmbientParams.MAX_LEVEL.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = Ytm.accent,
                        activeTrackColor = Ytm.accent,
                        inactiveTrackColor = Ytm.line2,
                    ),
                )
            }
        }
    }
}

@Composable
private fun KaraokeControlCard(soundPrefs: SoundPrefs) {
    val strength by soundPrefs.karaoke.collectAsState()
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(Ytm.surface)
            .border(1.dp, Ytm.line2, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.karaoke_title), color = Ytm.text, style = tight(14.5.sp, FontWeight.Bold))
            Text(stringResource(R.string.karaoke_detail), color = Ytm.dim, fontSize = 11.5.sp, lineHeight = 1.35.em)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val options = listOf(
                KaraokeStrength.Off to R.string.ambient_off,
                KaraokeStrength.Soft to R.string.karaoke_light,
                KaraokeStrength.Medium to R.string.karaoke_medium,
                KaraokeStrength.Strong to R.string.karaoke_strong,
            )
            for ((opt, res) in options) {
                val active = opt == strength
                val pillShape = RoundedCornerShape(11.dp)
                Box(
                    Modifier
                        .weight(1f)
                        .clip(pillShape)
                        .background(if (active) Ytm.accent else Ytm.surface2)
                        .border(1.dp, if (active) Ytm.accent else Ytm.line, pillShape)
                        .clickable { soundPrefs.setKaraoke(opt) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(res),
                        color = if (active) Ytm.onAccent else Ytm.text,
                        style = tight(10.5.sp, if (active) FontWeight.Bold else FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** "124 kbps", or for one that keeps every sample "24-bit · 96 kHz". Null when the file doesn't say. */
@Composable
private fun soundQuality(sound: SoundInfo): String? {
    val kbps = sound.kbps?.let { stringResource(R.string.sound_kbps, it) }
    if (kbps != null) return kbps
    return listOfNotNull(
        sound.bitDepth?.let { stringResource(R.string.sound_bits, it) },
        sound.khz?.let { stringResource(R.string.sound_khz, it) },
    ).joinToString(" · ").ifEmpty { null }
}

/** Where it comes from. Null for a source that gave itself no name. */
@Composable
private fun soundOrigin(origin: SoundOrigin): String? = when (origin) {
    is SoundOrigin.YouTube -> stringResource(if (origin.premium) R.string.sound_premium else R.string.sound_stream)
    SoundOrigin.Downloaded -> stringResource(R.string.sound_downloaded)
    is SoundOrigin.Source -> origin.name.ifBlank { null }
}

/** How far normalization turns a song up or down that is [loudness] dB over -14 LUFS, to a tenth of a dB. */
@Composable
private fun loudnessWords(norm: Normalization, loudness: Float?): String {
    if (norm == Normalization.Off) return stringResource(R.string.loudness_off)
    val tenths = (norm.db(loudness) * 10f).roundToInt()
    val db = NumberFormat.getNumberInstance().format(abs(tenths) / 10.0)
    return when {
        tenths > 0 -> stringResource(R.string.turned_up, db)
        tenths < 0 -> stringResource(R.string.turned_down, db)
        loudness == null -> stringResource(R.string.loudness_unknown)
        else -> stringResource(R.string.loudness_level)
    }
}

/** What a row is about, and at its end what it is. A screen reader reads them as one. */
@Composable
private fun SoundRow(icon: ImageVector, label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 50.dp).semantics(mergeDescendants = true) {}.padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Ytm.dim, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, color = Ytm.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.width(16.dp))
        Text(value, color = Ytm.dim, fontSize = 14.sp, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
    }
}
