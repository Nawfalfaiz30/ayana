package io.github.grapedjuice.ytmrs.ui.np

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import io.github.grapedjuice.ytmrs.ui.LocalLook
import io.github.grapedjuice.ytmrs.ui.ayana.SeekBarStyle
import io.github.grapedjuice.ytmrs.ui.ayana.ayanaNumericFont
import io.github.grapedjuice.ytmrs.ui.ayana.ayanaSecondaryAccent
import io.github.grapedjuice.ytmrs.ui.ayana.resolveSeekBarStyle
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.player.PlayerState
import io.github.grapedjuice.ytmrs.player.SoundInfo
import io.github.grapedjuice.ytmrs.player.SoundOrigin
import io.github.grapedjuice.ytmrs.player.YtmServices
import io.github.grapedjuice.ytmrs.ui.material.rememberSquiggle
import io.github.grapedjuice.ytmrs.ui.material.seekSquiggle
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import io.github.grapedjuice.ytmrs.ui.ColorEase
import io.github.grapedjuice.ytmrs.ui.LocalMotion
import io.github.grapedjuice.ytmrs.ui.LocalSpec
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.SeekLook
import io.github.grapedjuice.ytmrs.ui.Sheet
import io.github.grapedjuice.ytmrs.ui.Ui
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.glass.GlassSeekBar
import io.github.grapedjuice.ytmrs.ui.glass.GlassSeekKnob
import io.github.grapedjuice.ytmrs.ui.glass.KnobOnTrack
import io.github.grapedjuice.ytmrs.ui.glass.holdsKnob
import io.github.grapedjuice.ytmrs.ui.glass.isGlass
import io.github.grapedjuice.ytmrs.ui.glass.playerGlass
import io.github.grapedjuice.ytmrs.ui.glass.rememberKnobMotion
import io.github.grapedjuice.ytmrs.ui.leftToRight
import io.github.grapedjuice.ytmrs.ui.minTouchTarget
import io.github.grapedjuice.ytmrs.ui.playsElsewhere
import io.github.grapedjuice.ytmrs.ui.uiFont

fun formatTime(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return if (s >= 3600) String.format(Locale.US, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) else String.format(Locale.US, "%d:%02d", s / 60, s % 60)
}

/**
 * The seek bar: the played part is a flat bar, then a round knob and the unplayed track, with the
 * part of it that has loaded a little stronger. Dragging anywhere on it seeks, with a time bubble
 * over the knob, which stays where it was let go until the player is there ([SeekHold]). Under it
 * the elapsed time, what the sound is ("Opus 124 kbps", a tap says more: [openSound]) and the
 * length; a tap on that one shows what is left in its place. While playing and shown it redraws
 * only when the knob has moved a pixel; paused, only as more of the song loads.
 *
 * It is drawn 32 tall but takes touches (and is announced as a slider) over 48. On a song
 * change it keeps the old song's place and times until the title's step of the ladder
 * (200 ms in, [SongSwap]), so the new song's time never shows under the old title; the times
 * then fade over to the new song's. While Next or Previous is held it shows how far that has gone ([jump]).
 */
@Composable
internal fun SeekBar(state: PlayerState, ui: Ui, visible: Boolean, compact: Boolean = false, jump: SongJump? = null) {
    val motion = LocalMotion.current
    val player = ui.player
    val liveDuration = state.durationMs
    // The knob moves while play is wanted (play or pause as the person asked, not a moment of buffering).
    val playing = state.playWhenReady && visible
    var touching by remember { mutableStateOf(false) }
    var seekFrac by remember { mutableFloatStateOf(0f) }
    var frame by remember { mutableLongStateOf(0L) }

    // Which song the bar and times show, and that song's last place and length.
    val swap = remember { SongSwap(state.mediaId) }
    val held = swap.held(state.mediaId)
    val duration = if (held) swap.heldDurationMs else liveDuration.also { swap.heldDurationMs = it }
    val hold = jump?.bar ?: remember { SeekHold() }
    fun position(): Long = if (held) swap.heldPositionMs else hold.shown(player.positionMs()).also { swap.heldPositionMs = it }
    // The elapsed time, as it is shown.
    var pos by remember { mutableLongStateOf(position()) }
    fun seekTo(ms: Long) {
        // A guest who may not control the jam is told so, and nothing moves.
        if (player.takesSeeks) hold.letGo(ms, state.mediaId, SystemClock.elapsedRealtime())
        player.seekTo(ms)
        pos = hold.shown(player.positionMs())
    }
    LaunchedEffect(hold.count, state.mediaId) {
        while (hold.waits(player.positionMs(), state.mediaId, SystemClock.elapsedRealtime())) delay(50)
    }
    val timesAlpha = remember { Animatable(1f) }
    LaunchedEffect(state.mediaId) {
        if (!swap.held(state.mediaId)) {
            timesAlpha.snapTo(1f)
            return@LaunchedEffect
        }
        // The title's step: it starts to change 200 ms in (see [FadeSwapText]).
        delay(motion.fade(SongSwap.STEP_MS).toLong())
        timesAlpha.animateTo(0f, motion.fadeTween(180))
        swap.shownId = state.mediaId
        timesAlpha.animateTo(1f, motion.fadeTween(320))
    }

    var barPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(playing, visible, state.mediaId, state.jumps, held, duration, barPx) {
        frame = player.positionMs()
        // A redraw only when the knob has moved a pixel (the times tick on their own). Nothing when paused.
        val step = if (duration > 0 && barPx > 0) (duration / barPx).coerceIn(16L, 1000L) else 1000L
        while (playing) {
            kotlinx.coroutines.delay(step)
            frame = player.positionMs()
        }
    }
    // What the sound is, for the phone's own player only: a computer or a speaker doesn't say.
    val services = YtmServices.get(LocalContext.current)
    val abLoop by services.abRepeat.state.collectAsState()
    val abStartFrac: Float? = abLoop?.takeIf { duration > 0 && state.computer == null }?.let { (it.start * 1000.0 / duration).toFloat().coerceIn(0f, 1f) }
    val abEndFrac: Float? = abLoop?.end?.takeIf { duration > 0 && state.computer == null }?.let { (it * 1000.0 / duration).toFloat().coerceIn(0f, 1f) }
    val allBookmarks by services.bookmarks.state.collectAsState()
    val bookmarkFracs: List<Float> = remember(allBookmarks, state.mediaId, duration, state.computer) {
        if (duration <= 0 || state.computer != null || state.mediaId == null) emptyList()
        else allBookmarks[state.mediaId].orEmpty().map { (it.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f) }
    }
    val sounds by services.sound.collectAsState()
    val sound = sounds?.takeIf { state.computer == null && it.videoId == state.mediaId }
    // What stands between the times (Now Playing only) and opens what is known of the sound: without words of its own, just "Sound".
    val away = !compact && state.mediaId != null && playsElsewhere(ui) != null
    val quality = if (compact || (sound == null && !away)) null else sound?.let { qualityWords(it) } ?: stringResource(R.string.set_sound)
    // How much has loaded, looked at once a second until all of it has, or it is paused and no more comes. Read only as the bar is drawn.
    val loaded = remember { mutableLongStateOf(0L) }
    val onPhone = sound?.origin == SoundOrigin.Downloaded
    LaunchedEffect(visible, playing, state.buffering, state.mediaId, state.jumps, held, duration, onPhone) {
        var same = 0
        while (visible && !held && duration > 0) {
            val to = if (onPhone) duration else player.bufferedMs()
            same = if (to == loaded.longValue) same + 1 else 0
            loaded.longValue = to
            if (to >= duration || (!playing && same >= 6)) break
            delay(1000)
        }
    }
    // The elapsed time goes on once a second, while it can be seen.
    LaunchedEffect(state.isPlaying, state.mediaId, state.jumps, held, touching, visible, hold.on, hold.count) {
        pos = position()
        while (visible && state.isPlaying && !touching) {
            delay(1000 - pos % 1000)
            pos = position()
        }
    }
    val touchScale by animateFloatAsState(if (touching) 1.4f else 1f, motion.moveTween(180), label = "seekTouch")
    val style = LocalSpec.current.style
    val effectiveSeek = resolveSeekBarStyle(LocalLook.current.seekBarStyle, style)
    val glass = effectiveSeek == SeekBarStyle.Glass
    val look = when (effectiveSeek) {
        SeekBarStyle.Glass -> GlassSeekBar
        SeekBarStyle.SoftPill -> SeekLook(height = 7.5f, radius = 4f)
        SeekBarStyle.GlowRail -> SeekLook(height = 4.5f, radius = 2.5f)
        else -> SeekLook()
    }
    val knob = if (glass) rememberKnobMotion() else null
    val accent = Ytm.accent
    val secondaryAccent = ayanaSecondaryAccent(style, Ytm.light)
    val trackSeed = (state.mediaId ?: "ayana").hashCode()

    fun fraction(): Float = when {
        touching -> seekFrac
        duration > 0 -> (position().toFloat() / duration).coerceIn(0f, 1f)
        else -> 0f
    }

    val ready = { if (duration > 0 && !held) (loaded.longValue.toFloat() / duration).coerceIn(0f, 1f) else 0f }

    val label = stringResource(R.string.seek_bar)
    val shownPos = if (touching) (seekFrac * liveDuration).toLong() else pos
    val stateText = stringResource(R.string.seek_state, formatTime(shownPos), formatTime(duration))
    val canSeek = liveDuration > 0 && state.mediaId != null
    // The song runs the way the language does, as the times under it do.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Not under a sheet, and not while the Lyrics screen has hidden its controls.
    val seen by remember(ui, compact) { derivedStateOf { ui.sheet == Sheet.None && (!compact || ui.lyricsBars.value > 0f) } }
    val waveMotion = if (effectiveSeek == SeekBarStyle.Wave || style == LookStyle.Material) {
        rememberSquiggle(waving = playing && !touching && (compact || !ui.lyricsOpen), runs = state.isPlaying && seen)
    } else null
    val bar = if (style == LookStyle.Material && LocalLook.current.seekBarStyle == SeekBarStyle.Auto && waveMotion != null) {
        Modifier.seekSquiggle(
            waveMotion, fraction = ::fraction, loaded = ready, frame = { frame }, touch = { touchScale },
            played = accent, track = Ytm.npTrack, more = Ytm.npText.copy(alpha = 0.24f),
        )
    } else {
        Modifier.drawWithSeek(
            fraction = ::fraction,
            loaded = ready,
            frame = { frame },
            touch = { touchScale },
            accent = accent,
            secondary = secondaryAccent,
            knob = PText,
            track = Ytm.npTrack,
            more = Ytm.npText.copy(alpha = 0.24f),
            look = look,
            dot = !glass && effectiveSeek != SeekBarStyle.SoftPill,
            seekStyle = effectiveSeek,
            trackSeed = trackSeed,
            playing = playing && !touching && !motion.still,
            abStart = abStartFrac,
            abEnd = abEndFrac,
            bookmarks = bookmarkFracs,
        )
    }
    Column {
        Box(
            Modifier.fillMaxWidth().height(32.dp)
                // Touches and the slider's box: 48 tall, centered on the drawn 32.
                .minTouchTarget()
                .onSizeChanged { barPx = it.width }
                .semantics {
                    contentDescription = label
                    stateDescription = stateText
                    progressBarRangeInfo = ProgressBarRangeInfo(if (duration > 0) (shownPos.toFloat() / duration).coerceIn(0f, 1f) else 0f, 0f..1f)
                    if (canSeek) {
                        setProgress { f ->
                            seekTo((f.coerceIn(0f, 1f) * liveDuration).toLong())
                            true
                        }
                    } else {
                        disabled()
                    }
                }
                .pointerInput(liveDuration, state.mediaId, rtl) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        if (liveDuration <= 0) return@awaitEachGesture
                        down.consume()
                        try {
                            seekFrac = SeekWay.share(down.position.x, size.width.toFloat(), rtl)
                            touching = true
                            while (true) {
                                val e = awaitPointerEvent()
                                val c = e.changes.firstOrNull { it.id == down.id } ?: break
                                c.consume()
                                if (!c.pressed) break
                                seekFrac = SeekWay.share(c.position.x, size.width.toFloat(), rtl)
                            }
                            seekTo((seekFrac * liveDuration).toLong())
                        } finally {
                            // Another song under the finger ends this without a seek.
                            touching = false
                        }
                    }
                }
                .then(if (knob != null) Modifier.holdsKnob(knob, canSeek) else bar),
        ) {
            if (knob != null) {
                // Its own knob, of glass under a finger, where the drawn one would be.
                KnobOnTrack(knob, GlassSeekKnob, { Color.White }, bar) { room ->
                    frame
                    Offset(SeekWay.knob(fraction(), room.width, seekKnobRadius(look, touchScale) * density, rtl), room.height / 2f)
                }
            }
            if (touching) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val x = (seekFrac * maxWidth.value - 22f).coerceIn(-6f, maxWidth.value - 40f)
                    // 34 over the drawn bar's top, which is 8 below this (48 tall) box's.
                    Text(
                        formatTime((seekFrac * liveDuration).toLong()),
                        color = if (glass) PText else Ytm.onNpText, fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.offset(x = x.dp, y = (-26).dp)
                            .then(if (glass) Modifier.playerGlass(Ytm.corners.thumb(9)) else Modifier.clip(Ytm.corners.thumb(9)).background(PText))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
        }
        if (!compact || visible) {
            // Waiting for the network: a short line between the times, in the dim color (Now Playing only).
            val waiting by ui.player.waitingForNetwork.collectAsState()
            val timeLeft by services.playingPrefs.timeLeft.collectAsState()
            SeekTimes(
                shownPos, duration, timeLeft, onFlip = { services.playingPrefs.setTimeLeft(!timeLeft) },
                quality = quality, onQuality = ui::openSound,
                waiting = !compact && waiting && state.mediaId != null && state.computer == null,
                jump = jump,
                modifier = Modifier.graphicsLayer { alpha = timesAlpha.value },
            )
        }
    }
}

/** The baseline of the elapsed time: the bottom of what is seen of the seek bar. */
internal val TimesBaseline = HorizontalAlignmentLine(::maxOf)

/** Where things are on the seek bar, which starts at its left or, in a language that runs from the right ([rtl]), at its right. */
internal object SeekWay {
    /** How far into the song the place [x] is on a bar [width] wide, 0 to 1. */
    fun share(x: Float, width: Float, rtl: Boolean): Float {
        if (width <= 0f) return 0f
        val s = (x / width).coerceIn(0f, 1f)
        return if (rtl) 1f - s else s
    }

    /** Where the middle of the knob is, [radius] large, for a place [share] of the way into the song. All of it stays on the bar, at both ends too. */
    fun knob(share: Float, width: Float, radius: Float, rtl: Boolean): Float {
        val x = (share * width).coerceIn(minOf(radius, width / 2f), maxOf(width - radius, width / 2f))
        return if (rtl) width - x else x
    }
}

/**
 * Which song the seek bar and its times show: [shownId] follows the playing song one ladder
 * step late, holding the old song's last place and length until then.
 */
internal class SongSwap(initialId: String?) {
    var shownId by mutableStateOf(initialId)
    /** The last place and length read for [shownId]; shown while the next song is held back. */
    var heldPositionMs = 0L
    var heldDurationMs = 0L

    /** Whether [currentId] is not shown yet (the old song's place and times still are). */
    fun held(currentId: String?): Boolean = currentId != shownId

    companion object {
        /** The title's step of the track-change ladder, in ms. */
        const val STEP_MS = 200
    }
}

/**
 * Where the bar was let go. It stays there until the player is near that place, which takes a moment
 * on a speaker, a computer or a jam's host; and no longer than [WAIT_MS] when the player doesn't go
 * there, nor over to another song.
 */
internal class SeekHold {
    private var at by mutableLongStateOf(NONE)
    private var song: String? = null
    private var since = 0L

    /** Counts the places let go at. */
    var count by mutableIntStateOf(0)
        private set

    /** The bar is held at the place let go. */
    val on: Boolean get() = at != NONE

    /** Let go at [positionMs] of the song [songId], at the time [now]. */
    fun letGo(positionMs: Long, songId: String?, now: Long) {
        song = songId
        since = now
        at = positionMs.coerceAtLeast(0)
        count++
    }

    /** The place to show for a player at [positionMs]. */
    fun shown(positionMs: Long): Long = if (on) at else positionMs

    /** Whether it still holds, with the player at [positionMs] of [songId]; done for good once it doesn't. */
    fun waits(positionMs: Long, songId: String?, now: Long): Boolean {
        if (!on) return false
        if (songId == song && now - since < WAIT_MS && abs(positionMs - at) > NEAR_MS) return true
        at = NONE
        return false
    }

    companion object {
        private const val NONE = -1L
        const val NEAR_MS = 1_500L
        const val WAIT_MS = 4_000L
    }
}

/** The seek bar on the Lyrics screen: the same bar and times. */
@Composable
fun CompactSeek(state: PlayerState, ui: Ui) {
    SeekBar(state, ui, visible = ui.lyricsOpen, compact = true)
}

/** What the sound is, in a word or two: "Opus 124 kbps", "FLAC 24-bit". Null when its file doesn't say. */
@Composable
internal fun qualityWords(sound: SoundInfo): String? {
    val much = sound.bitDepth?.let { stringResource(R.string.sound_bits, it) }
        ?: sound.kbps?.let { stringResource(R.string.sound_kbps, it) }
        ?: sound.khz?.let { stringResource(R.string.sound_khz, it) }
    return listOfNotNull(sound.codec, much).joinToString(" ").ifEmpty { null }
}

/** The time at the bar's right: the song's length, or with [left] what is left of it, "-1:04". Nothing while the length isn't known. */
internal fun endTime(elapsedMs: Long, durationMs: Long, left: Boolean): String = when {
    durationMs <= 0 -> ""
    // Whole seconds of both, so that it goes down as the elapsed time goes up.
    left -> leftToRight("-" + formatTime((durationMs / 1000 - elapsedMs / 1000).coerceAtLeast(0) * 1000))
    else -> formatTime(durationMs)
}

/**
 * Elapsed on the left, the song's length on the right or what is [left] of it (a tap flips them), and
 * the [quality] of the sound between them, to tap for more (16 tall, more with large text). While
 * the player [waiting]s for the network, a short line says so in the quality's place; they fade over
 * in 200 ms, and nothing around them moves. While a [jump] goes through the song, how far it has
 * gone is there.
 */
@Composable
private fun SeekTimes(elapsedMs: Long, durationMs: Long, left: Boolean, onFlip: () -> Unit, quality: String?, onQuality: () -> Unit, waiting: Boolean, jump: SongJump?, modifier: Modifier = Modifier) {
    val motion = LocalMotion.current
    val numFont = ayanaNumericFont(LocalSpec.current.style)
    val style = TextStyle(fontFamily = numFont, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
    val notice by animateFloatAsState(if (waiting) 1f else 0f, motion.fadeTween(200, ColorEase), label = "waitingNetwork")
    val said by animateFloatAsState(if (quality != null) 1f else 0f, motion.fadeTween(200, ColorEase), label = "quality")
    val going = jump?.on == true
    val badge by animateFloatAsState(if (going) 1f else 0f, motion.fadeTween(if (going) 120 else 200, EaseOut), label = "jump")
    Row(modifier.fillMaxWidth().heightIn(min = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        // Both times have the same room, so what is between them stays in the middle.
        Text(
            formatTime(elapsedMs), color = PDim, style = style,
            modifier = Modifier.layout { measurable, constraints ->
                val p = measurable.measure(constraints)
                layout(p.width, p.height, mapOf(TimesBaseline to p[LastBaseline])) { p.place(0, 0) }
            }.widthIn(min = 48.dp),
        )
        Box(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            if (quality != null && notice < 1f) {
                Text(
                    quality, color = pText(0.62f), style = style.copy(fontSize = 11.5.sp), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.tapLine(stringResource(R.string.sound_details), onQuality).widthIn(min = 48.dp).graphicsLayer { alpha = said * (1f - notice) * (1f - badge) },
                )
            }
            if (notice > 0f) {
                Text(
                    stringResource(R.string.waiting_for_network), color = PDim, style = style.copy(fontFeatureSettings = null),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer { alpha = notice * (1f - badge) }.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            if (jump != null && badge > 0f) JumpBadge(jump.secs, Modifier.graphicsLayer { alpha = badge })
        }
        val flip = if (durationMs > 0) Modifier.tapLine(stringResource(if (left) R.string.show_length else R.string.show_time_left), onFlip) else Modifier
        Text(endTime(elapsedMs, durationMs, left), color = PDim, style = style, textAlign = TextAlign.End, maxLines = 1, modifier = flip.widthIn(min = 48.dp))
    }
}

/** How far a held Next or Previous has gone, "+20 s": 26 tall on the middle of the times, whose row stays as tall as it was. */
@Composable
private fun JumpBadge(secs: Int, modifier: Modifier) {
    val way = if (secs < 0) R.string.jump_back else R.string.jump_ahead
    Text(
        leftToRight(stringResource(way, abs(secs))), color = if (isGlass()) PText else Ytm.accentText, maxLines = 1,
        style = TextStyle(fontFamily = uiFont, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
        modifier = Modifier.layout { measurable, _ ->
            val p = measurable.measure(Constraints())
            layout(p.width, 0) { p.place(0, -p.height / 2) }
        }.then(modifier)
            .then(if (isGlass()) Modifier.playerGlass(Ytm.corners.button(13)) else Modifier.clip(Ytm.corners.button(13)).background(Ytm.accentSoft))
            .padding(horizontal = 11.dp, vertical = 5.dp).clearAndSetSemantics {},
    )
}

/**
 * Makes a line under the seek bar one to tap. It is drawn where it was, at its size, and takes
 * touches a little above it and down to the buttons below: all the room there is between them.
 */
private fun Modifier.tapLine(label: String, onClick: () -> Unit): Modifier = layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    val above = 4.dp.roundToPx()
    layout(p.width, (p.height - above - 10.dp.roundToPx()).coerceAtLeast(0)) { p.place(0, -above) }
}
    .clickable(interactionSource = null, indication = null, onClickLabel = label, role = Role.Button, onClick = onClick)
    .padding(top = 4.dp, bottom = 10.dp)

/** The knob's radius in dp, with the bar [touch] times as thick as at rest: it is a dot 8 wider than the bar is tall and grows by 8 under a finger. */
private fun seekKnobRadius(look: SeekLook, touch: Float): Float =
    (look.height + 8f + ((touch - 1f) / 0.4f * 8f).coerceAtLeast(0f)) / 2f

private fun Modifier.drawWithSeek(
    fraction: () -> Float,
    /** How much of the song has loaded, 0 to 1. */
    loaded: () -> Float,
    /** Read so the bar is drawn again when it changes: the position it was last drawn for. */
    frame: () -> Long,
    touch: () -> Float,
    accent: Color,
    secondary: Color,
    knob: Color,
    track: Color,
    /** Over the [track], where the song has loaded. */
    more: Color,
    look: SeekLook,
    /** Whether the knob is drawn here, too. */
    dot: Boolean = true,
    /** Active Ayana seekbar visual craft. */
    seekStyle: SeekBarStyle = SeekBarStyle.Classic,
    /** Deterministic track seed for waveform contours. */
    trackSeed: Int = 0,
    /** Whether active wave motion should oscillate smoothly. */
    playing: Boolean = false,
    /** Optional A-B loop segment markers (0f..1f). */
    abStart: Float? = null,
    abEnd: Float? = null,
    /** Saved per-track timestamp bookmark positions (0f..1f). */
    bookmarks: List<Float> = emptyList(),
): Modifier = drawBehind {
        val msNow = frame()
        val f = fraction()
        val dp = density
        val cy = size.height / 2f
        val w = size.width
        val s = touch()
        val r = seekKnobRadius(look, s) * dp
        val rtl = layoutDirection == LayoutDirection.Rtl
        val x = SeekWay.knob(f, w, r, rtl)
        val barH = look.height * dp * s
        val barTop = cy - barH / 2
        val round = CornerRadius(look.radius * dp * s)

        when (seekStyle) {
            SeekBarStyle.Wave -> {
                // Aozora Blue: crisp flowing sinusoidal wave on played section, clean slim line on unplayed
                clipRect(if (rtl) 0f else x, 0f, if (rtl) x else w, size.height) {
                    drawRoundRect(track, Offset(0f, cy - 1.75f * dp), Size(w, 3.5f * dp), CornerRadius(2f * dp))
                    val to = loaded() * w
                    if (to > (if (rtl) w - x else x)) {
                        drawRoundRect(more, Offset(if (rtl) w - to else 0f, cy - 1.75f * dp), Size(to, 3.5f * dp), CornerRadius(2f * dp))
                    }
                }
                val startX = if (rtl) x else 0f
                val endX = if (rtl) w else x
                if (endX > startX + 1f) {
                    val path = Path()
                    val amp = if (playing) 3.2f * dp else 1.2f * dp
                    val phase = if (playing) (msNow % 1800L) / 1800f * (2f * PI.toFloat()) else 0f
                    val wavelength = 22f * dp
                    val step = 3f * dp
                    var px = startX
                    var first = true
                    while (px <= endX) {
                        val edgeFade = ((px - startX) / (10f * dp)).coerceIn(0f, 1f) * ((endX - px) / (10f * dp)).coerceIn(0f, 1f)
                        val py = cy + sin((px / wavelength) * 2f * PI.toFloat() - phase) * amp * edgeFade
                        if (first) { path.moveTo(px, py); first = false } else path.lineTo(px, py)
                        px += step
                    }
                    path.lineTo(endX, cy)
                    drawPath(
                        path = path,
                        brush = Brush.horizontalGradient(listOf(accent, secondary)),
                        style = Stroke(width = (3.2f * dp * (0.85f + 0.15f * s)), cap = StrokeCap.Round),
                    )
                }
            }

            SeekBarStyle.SonarBars -> {
                // Shinkai Ocean: 44 deterministic micro waveform bars filling cleanly across progress
                val bars = 44
                val gap = 2.2f * dp
                val bw = ((w - gap * (bars - 1)) / bars).coerceAtLeast(1.8f * dp)
                val stride = (w - bw) / (bars - 1).coerceAtLeast(1)
                val maxH = (16f * dp * (0.9f + 0.15f * s)).coerceAtMost(size.height - 4f * dp)
                val loadFrac = loaded()
                for (i in 0 until bars) {
                    val bf = i.toFloat() / (bars - 1).coerceAtLeast(1)
                    val bx = if (rtl) w - bw - i * stride else i * stride
                    val hSeed = ((trackSeed xor (i * 0x45d9f3b)) * 0x27d4eb2d).ushr(24) / 255f
                    val env = 0.35f + 0.65f * sin(bf * PI.toFloat())
                    val bh = (3.5f * dp + (maxH - 3.5f * dp) * (0.25f + 0.75f * hSeed) * env).coerceIn(3f * dp, maxH)
                    val playedBar = bf <= f
                    val c = when {
                        playedBar -> if (i % 3 == 0) secondary else accent
                        bf <= loadFrac -> more
                        else -> track
                    }
                    drawRoundRect(
                        color = c,
                        topLeft = Offset(bx, cy - bh / 2f),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(bw / 2f),
                    )
                }
                // Precision sonar playhead cursor line
                val cursorH = (maxH + 4f * dp).coerceAtMost(size.height)
                drawRoundRect(
                    color = knob,
                    topLeft = Offset(x - 1.3f * dp, cy - cursorH / 2f),
                    size = Size(2.6f * dp, cursorH),
                    cornerRadius = CornerRadius(1.3f * dp),
                )
            }

            SeekBarStyle.SoftPill -> {
                // Matcha Forest: tactile organic pill track without protruding round dot
                val pillH = (7.5f * dp * (0.92f + 0.28f * (s - 1f))).coerceIn(6f * dp, 12f * dp)
                val pillTop = cy - pillH / 2f
                val pillR = CornerRadius(pillH / 2f)
                drawRoundRect(track, Offset(0f, pillTop), Size(w, pillH), pillR)
                val to = loaded() * w
                if (to > 0f) {
                    drawRoundRect(more, Offset(if (rtl) w - to else 0f, pillTop), Size(to, pillH), pillR)
                }
                val playedW = (f * w).coerceIn(0f, w)
                if (playedW > 0f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(accent, secondary)),
                        topLeft = Offset(if (rtl) w - playedW else 0f, pillTop),
                        size = Size(playedW, pillH),
                        cornerRadius = pillR,
                    )
                }
            }

            SeekBarStyle.GlowRail -> {
                // Yozora Hi-Fi: slim luminous rail with dual-accent gradient and glowing head halo
                clipRect(if (rtl) 0f else x, 0f, if (rtl) x else w, size.height) {
                    drawRoundRect(track, Offset(0f, barTop), Size(w, barH), round)
                    val to = loaded() * w
                    if (to > (if (rtl) w - x else x)) drawRoundRect(more, Offset(if (rtl) w - to else 0f, barTop), Size(to, barH), round)
                }
                if (if (rtl) x < w else x > 0f) {
                    clipRect(if (rtl) x else 0f, 0f, if (rtl) w else x, size.height) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(listOf(accent, secondary)),
                            topLeft = Offset(0f, barTop),
                            size = Size(w, barH),
                            cornerRadius = round,
                        )
                    }
                    // Soft luminous bloom at the playhead
                    drawCircle(accent.copy(alpha = 0.28f), r * 1.9f, Offset(x, cy))
                }
            }

            SeekBarStyle.PitchRuler -> {
                // Walkman Disc: precision hardware pitch-ruler with calibrated minor/major tick marks & square needle
                val railH = 3f * dp
                drawRect(track, Offset(0f, cy - railH / 2f), Size(w, railH))
                val playedW = (f * w).coerceIn(0f, w)
                if (playedW > 0f) {
                    drawRect(accent, Offset(if (rtl) w - playedW else 0f, cy - railH / 2f), Size(playedW, railH))
                }
                val ticks = 40
                for (i in 0..ticks) {
                    val tf = i.toFloat() / ticks
                    val tx = if (rtl) w * (1f - tf) else w * tf
                    val major = i % 5 == 0
                    val th = if (major) 10f * dp else 5f * dp
                    val c = if (tf <= f) accent else track.copy(alpha = 0.75f)
                    drawLine(c, Offset(tx, cy - th / 2f), Offset(tx, cy + th / 2f), if (major) 1.4f * dp else 0.9f * dp)
                }
                // Crisp metallic rectangular playhead indicator
                val needleW = (5.5f * dp * s).coerceAtMost(9f * dp)
                val needleH = (16f * dp * (0.9f + 0.15f * s)).coerceAtMost(size.height - 2f * dp)
                drawRoundRect(
                    color = knob,
                    topLeft = Offset(x - needleW / 2f, cy - needleH / 2f),
                    size = Size(needleW, needleH),
                    cornerRadius = CornerRadius(2f * dp),
                )
                drawRect(
                    color = accent,
                    topLeft = Offset(x - 1f * dp, cy - needleH / 2f + 2f * dp),
                    size = Size(2f * dp, (needleH - 4f * dp).coerceAtLeast(2f * dp)),
                )
            }

            else -> {
                // Classic & Glass rail
                clipRect(if (rtl) 0f else x, 0f, if (rtl) x else w, size.height) {
                    drawRoundRect(track, Offset(0f, barTop), Size(w, barH), round)
                    val to = loaded() * w
                    if (to > (if (rtl) w - x else x)) drawRoundRect(more, Offset(if (rtl) w - to else 0f, barTop), Size(to, barH), round)
                }
                if (if (rtl) x < w else x > 0f) {
                    clipRect(if (rtl) x else 0f, 0f, if (rtl) w else x, size.height) {
                        drawRoundRect(accent, Offset(0f, barTop), Size(w, barH), round)
                    }
                }
            }
        }

        // Saved track bookmark pins directly along the seek rail
        if (bookmarks.isNotEmpty()) {
            val pinW = 2.2f * dp
            val pinH = barH + 6f * dp
            val pinTop = cy - pinH / 2f
            val pinColor = Color(0xFF5EEAD4)
            for (bf in bookmarks) {
                val bx = if (rtl) w * (1f - bf) else w * bf
                drawRoundRect(pinColor.copy(alpha = 0.85f), Offset(bx - pinW / 2f, pinTop), Size(pinW, pinH), CornerRadius(pinW / 2f))
            }
        }
        // A-B Loop highlight segment & crisp tick markers directly on the track.
        if (abStart != null) {
            val sx = if (rtl) w * (1f - abStart) else w * abStart
            val tickW = 2.5f * dp
            val tickH = barH + 8f * dp
            val tickTop = cy - tickH / 2f
            val markerColor = Color(0xFFF59E0B)
            if (abEnd != null) {
                val ex = if (rtl) w * (1f - abEnd) else w * abEnd
                val left = minOf(sx, ex)
                val segW = abs(ex - sx).coerceAtLeast(2f * dp)
                drawRoundRect(markerColor.copy(alpha = 0.45f), Offset(left, barTop), Size(segW, barH), round)
                drawRoundRect(markerColor, Offset(ex - tickW / 2f, tickTop), Size(tickW, tickH), CornerRadius(tickW / 2f))
            }
            drawRoundRect(markerColor, Offset(sx - tickW / 2f, tickTop), Size(tickW, tickH), CornerRadius(tickW / 2f))
        }
        if (!dot || seekStyle == SeekBarStyle.SonarBars || seekStyle == SeekBarStyle.PitchRuler) return@drawBehind
        // Its shadow (0 2 8 at .35) keeps its edge on a pale bar.
        drawIntoCanvas { canvas ->
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = knob.toArgb()
                setShadowLayer(8f * dp / 2f, 0f, 2f * dp, android.graphics.Color.argb(89, 0, 0, 0))
            }
            canvas.nativeCanvas.drawCircle(x, cy, r, paint)
        }
}
