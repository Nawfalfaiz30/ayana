package io.github.grapedjuice.ytmrs.ui.np

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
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
import io.github.grapedjuice.ytmrs.player.AudioPipelineStatus
import io.github.grapedjuice.ytmrs.player.KaraokeStrength
import io.github.grapedjuice.ytmrs.player.Normalization
import io.github.grapedjuice.ytmrs.player.PlayerState
import io.github.grapedjuice.ytmrs.player.Sleep
import io.github.grapedjuice.ytmrs.player.SoundInfo
import io.github.grapedjuice.ytmrs.player.SoundOrigin
import io.github.grapedjuice.ytmrs.player.SoundPrefs
import io.github.grapedjuice.ytmrs.player.YtmServices
import io.github.grapedjuice.ytmrs.ui.RepeatPartSheet
import io.github.grapedjuice.ytmrs.ui.ayana.BookmarkIcon
import io.github.grapedjuice.ytmrs.ui.ayana.DeskStandIcon
import io.github.grapedjuice.ytmrs.ui.ayana.TrackBookmarksSheet
import io.github.grapedjuice.ytmrs.ui.ayana.ambientLabelRes
import io.github.grapedjuice.ytmrs.ui.ayana.ayanaCardShape
import io.github.grapedjuice.ytmrs.ui.ayana.ayanaChipShape
import io.github.grapedjuice.ytmrs.ui.ayana.ayanaNumericFont
import io.github.grapedjuice.ytmrs.ui.ayana.ayanaSurface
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
    val pipeline by AudioPipelineStatus.info.collectAsState()
    val id = state.mediaId
    val sound = now?.takeIf { place == null && it.videoId == id }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = sheetBottom())) {
        SheetTitle(stringResource(R.string.studio_sheet_title))
        if (place == null) {
            StudioQuickDeck(ui, services, state)
            Spacer(Modifier.height(10.dp))
        }
        if (sound != null) {
            sound.codec?.let { SoundRow(SoundIcons.Format, stringResource(R.string.sound_format), it) }
            soundQuality(sound)?.let { SoundRow(SoundIcons.Quality, stringResource(R.string.sound_quality), it) }
            soundOrigin(sound.origin)?.let { SoundRow(Icons.Link, stringResource(R.string.sound_origin), it) }
        }
        if (place == null && pipeline.sampleRate > 0) {
            val pathDesc = listOfNotNull(pipeline.bitLabel, pipeline.khzLabel).joinToString(" · ")
            SoundRow(Icons.Sliders, stringResource(R.string.sound_pipeline), pathDesc)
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
private fun StudioQuickDeck(ui: Ui, services: YtmServices, state: PlayerState) {
    val loop by services.abRepeat.state.collectAsState()
    val jam by ui.player.jam.state.collectAsState()
    val allBookmarks by services.bookmarks.state.collectAsState()
    val trackMarks = state.mediaId?.let { allBookmarks[it].orEmpty() }.orEmpty()
    val cardShape = ayanaCardShape()
    val abActive = loop != null
    val abLabel = when {
        loop == null -> stringResource(R.string.ab_loop_short)
        loop!!.end == null -> stringResource(R.string.ab_loop_start_only, formatTime((loop!!.start * 1000).toLong()))
        else -> "A-B"
    }
    val bmLabel = if (trackMarks.isEmpty()) stringResource(R.string.bookmarks_add) else stringResource(R.string.bookmarks_count, trackMarks.size)

    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StudioQuickTile(
            icon = DeskStandIcon,
            label = stringResource(R.string.desk_focus_short),
            active = ui.deskStand,
            enabled = state.mediaId != null,
            shape = cardShape,
            modifier = Modifier.weight(1f),
        ) {
            ui.closeSheet()
            ui.openDeskStand()
        }
        if (!jam.guest) {
            StudioQuickTile(
                icon = BookmarkIcon,
                label = bmLabel,
                active = trackMarks.isNotEmpty(),
                enabled = state.mediaId != null,
                shape = cardShape,
                modifier = Modifier.weight(1f),
            ) {
                val tid = state.mediaId ?: return@StudioQuickTile
                val pos = ui.player.positionMs()
                ui.closeSheet()
                ui.openSheet { TrackBookmarksSheet(ui, tid, pos, state.durationMs) }
            }
            StudioQuickTile(
                icon = Icons.Repeat,
                label = abLabel,
                active = abActive,
                enabled = state.mediaId != null,
                shape = cardShape,
                modifier = Modifier.weight(1f),
            ) {
                ui.closeSheet()
                ui.openSheet { RepeatPartSheet() }
            }
        }
    }
}

@Composable
private fun StudioQuickTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .ayanaSurface(shape = shape, accented = active)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = null, tint = if (active) Ytm.accentText else Ytm.text, modifier = Modifier.size(19.dp))
        Text(
            label,
            color = if (active) Ytm.accentText else Ytm.text,
            style = tight(11.5.sp, if (active) FontWeight.Bold else FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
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
    val shape = ayanaCardShape()
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .ayanaSurface(shape = shape, accented = active)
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
        Text(statusText, color = if (active) Ytm.accentText else Ytm.dim, style = tight(12.5.sp, FontWeight.SemiBold).copy(fontFamily = ayanaNumericFont()))
    }
}

@Composable
private fun AmbientMixerCard(soundPrefs: SoundPrefs) {
    val kind by soundPrefs.ambientKind.collectAsState()
    val level by soundPrefs.ambientLevel.collectAsState()
    val shape = ayanaCardShape()
    val chipShape = ayanaChipShape()
    val numFont = ayanaNumericFont()
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .ayanaSurface(shape = shape, accented = kind != AmbientKind.Off)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.ambient_title), color = Ytm.text, style = tight(14.5.sp, FontWeight.Bold))
                Text(stringResource(R.string.ambient_subtitle), color = Ytm.dim, fontSize = 11.5.sp, lineHeight = 1.3.em)
            }
            AnimatedVisibility(
                visible = kind != AmbientKind.Off,
                enter = fadeIn(tween(180)) + expandHorizontally(tween(180)),
                exit = fadeOut(tween(140)) + shrinkHorizontally(tween(140)),
            ) {
                Text("$level%", color = Ytm.accentText, style = tight(12.sp, FontWeight.Bold).copy(fontFamily = numFont))
            }
        }
        val rows = listOf(
            listOf(AmbientKind.Off, AmbientKind.Rain, AmbientKind.Vinyl),
            listOf(AmbientKind.Breeze, AmbientKind.Fireplace, AmbientKind.Cafe),
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in rows) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (opt in row) {
                        val active = opt == kind
                        val bg by animateColorAsState(if (active) Ytm.accent else Ytm.surface2, tween(180), label = "soundAmbBg")
                        val border by animateColorAsState(if (active) Ytm.accent else Ytm.line, tween(180), label = "soundAmbBorder")
                        val fg by animateColorAsState(if (active) Ytm.onAccent else Ytm.text, tween(180), label = "soundAmbFg")
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(chipShape)
                                .background(bg)
                                .border(1.dp, border, chipShape)
                                .clickable { soundPrefs.setAmbientKind(opt) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                stringResource(ambientLabelRes(opt)),
                                color = fg,
                                style = tight(11.5.sp, if (active) FontWeight.Bold else FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = kind != AmbientKind.Off,
            enter = fadeIn(tween(200)) + expandVertically(tween(220, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(180, easing = FastOutLinearInEasing)),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.ambient_volume), color = Ytm.dim, fontSize = 11.5.sp)
                    Text("$level% / ${AmbientParams.MAX_LEVEL}%", color = Ytm.accentText, style = tight(11.sp, FontWeight.Bold).copy(fontFamily = numFont))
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
    val shape = ayanaCardShape()
    val chipShape = ayanaChipShape()
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .ayanaSurface(shape = shape, accented = strength != KaraokeStrength.Off)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.karaoke_title), color = Ytm.text, style = tight(14.5.sp, FontWeight.Bold))
            Text(stringResource(R.string.karaoke_detail), color = Ytm.dim, fontSize = 11.5.sp, lineHeight = 1.35.em)
        }
        val topRow = listOf(
            KaraokeStrength.Off to R.string.ambient_off,
            KaraokeStrength.Soft to R.string.karaoke_light,
            KaraokeStrength.Medium to R.string.karaoke_medium,
        )
        val bottomRow = listOf(
            KaraokeStrength.Strong to R.string.karaoke_strong,
            KaraokeStrength.Extreme to R.string.karaoke_extreme,
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in listOf(topRow, bottomRow)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((opt, res) in row) {
                        val active = opt == strength
                        val bg by animateColorAsState(if (active) Ytm.accent else Ytm.surface2, tween(180), label = "karBg")
                        val border by animateColorAsState(if (active) Ytm.accent else Ytm.line, tween(180), label = "karBorder")
                        val fg by animateColorAsState(if (active) Ytm.onAccent else Ytm.text, tween(180), label = "karFg")
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(chipShape)
                                .background(bg)
                                .border(1.dp, border, chipShape)
                                .clickable { soundPrefs.setKaraoke(opt) }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                stringResource(res),
                                color = fg,
                                style = tight(11.sp, if (active) FontWeight.Bold else FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = strength == KaraokeStrength.Extreme,
            enter = fadeIn(tween(200)) + expandVertically(tween(220, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(180, easing = FastOutLinearInEasing)),
        ) {
            Text(
                stringResource(R.string.karaoke_extreme_note),
                color = Ytm.dim,
                fontSize = 11.sp,
                lineHeight = 1.35.em,
            )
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
