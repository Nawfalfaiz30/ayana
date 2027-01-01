package io.github.grapedjuice.ytmrs.ui.ayana

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.player.AmbientKind
import io.github.grapedjuice.ytmrs.player.AmbientParams
import io.github.grapedjuice.ytmrs.player.PlayerState
import io.github.grapedjuice.ytmrs.player.SoundPrefs
import io.github.grapedjuice.ytmrs.ui.Icons
import io.github.grapedjuice.ytmrs.ui.LocalMotion
import io.github.grapedjuice.ytmrs.ui.LocalSpec
import io.github.grapedjuice.ytmrs.ui.PlayPauseGlyph
import io.github.grapedjuice.ytmrs.ui.Ui
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.minTouchTarget
import io.github.grapedjuice.ytmrs.ui.np.PDim
import io.github.grapedjuice.ytmrs.ui.np.PText
import io.github.grapedjuice.ytmrs.ui.tight
import java.util.Locale
import kotlin.math.roundToInt

/** Sub-mode inside Ayana's fullscreen Desk & Focus Stand. */
internal enum class StandMode {
    Desk,
    Focus,
}

/** Curated Pomodoro focus/break presets (minutes). */
internal enum class PomodoroPreset(val label: String, val focusMin: Int, val breakMin: Int) {
    Classic("25 / 5", 25, 5),
    Deep("50 / 10", 50, 10),
    Sprint("15 / 3", 15, 3),
}

internal enum class PomodoroPhase {
    Focus,
    Break,
}

/** Pure, unit-testable Pomodoro focus timer state anchored to monotonic [endElapsedMs] when running. */
@Immutable
internal data class PomodoroState(
    val preset: PomodoroPreset = PomodoroPreset.Classic,
    val phase: PomodoroPhase = PomodoroPhase.Focus,
    val remainingSec: Int = PomodoroPreset.Classic.focusMin * 60,
    val running: Boolean = false,
    val completedSessions: Int = 0,
    val endElapsedMs: Long? = null,
) {
    val totalSec: Int
        get() = (if (phase == PomodoroPhase.Focus) preset.focusMin else preset.breakMin) * 60

    val progress: Float
        get() = if (totalSec <= 0) 0f else (1f - remainingSec.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)

    val formattedTime: String
        get() = String.format(Locale.US, "%02d:%02d", remainingSec / 60, remainingSec % 60)

    fun toggleRunning(nowElapsedMs: Long? = null): PomodoroState {
        return if (running) {
            val synced = if (nowElapsedMs != null) syncNow(nowElapsedMs) else this
            synced.copy(running = false, endElapsedMs = null)
        } else {
            val deadline = nowElapsedMs?.let { it + remainingSec * 1000L }
            copy(running = true, endElapsedMs = deadline)
        }
    }

    fun selectPreset(next: PomodoroPreset): PomodoroState = copy(
        preset = next,
        phase = PomodoroPhase.Focus,
        remainingSec = next.focusMin * 60,
        running = false,
        endElapsedMs = null,
    )

    fun reset(): PomodoroState = copy(
        remainingSec = totalSec,
        running = false,
        endElapsedMs = null,
    )

    fun skipPhase(): PomodoroState = when (phase) {
        PomodoroPhase.Focus -> copy(
            phase = PomodoroPhase.Break,
            remainingSec = preset.breakMin * 60,
            running = false,
            completedSessions = completedSessions + 1,
            endElapsedMs = null,
        )
        PomodoroPhase.Break -> copy(
            phase = PomodoroPhase.Focus,
            remainingSec = preset.focusMin * 60,
            running = false,
            endElapsedMs = null,
        )
    }

    /** Synchronizes remaining seconds against monotonic [nowElapsedMs] so screen doze never causes drift. */
    fun syncNow(nowElapsedMs: Long): PomodoroState {
        if (!running) return this
        val deadline = endElapsedMs ?: return copy(endElapsedMs = nowElapsedMs + remainingSec * 1000L)
        val leftMs = deadline - nowElapsedMs
        if (leftMs > 0L) {
            val leftSec = ((leftMs + 999L) / 1000L).toInt().coerceAtMost(totalSec)
            return if (leftSec == remainingSec) this else copy(remainingSec = leftSec)
        }
        // Phase elapsed (even if multiple seconds passed during device sleep): transition cleanly.
        val nextPhase = if (phase == PomodoroPhase.Focus) PomodoroPhase.Break else PomodoroPhase.Focus
        val nextSec = (if (nextPhase == PomodoroPhase.Focus) preset.focusMin else preset.breakMin) * 60
        return copy(
            phase = nextPhase,
            remainingSec = nextSec,
            completedSessions = if (phase == PomodoroPhase.Focus) completedSessions + 1 else completedSessions,
            endElapsedMs = nowElapsedMs + nextSec * 1000L,
        )
    }

    /** Advances the timer by 1 second; auto-transitions between Focus and Break cleanly. */
    fun tick(): PomodoroState {
        if (!running) return this
        if (remainingSec > 1) return copy(remainingSec = remainingSec - 1)
        return when (phase) {
            PomodoroPhase.Focus -> copy(
                phase = PomodoroPhase.Break,
                remainingSec = preset.breakMin * 60,
                completedSessions = completedSessions + 1,
            )
            PomodoroPhase.Break -> copy(
                phase = PomodoroPhase.Focus,
                remainingSec = preset.focusMin * 60,
            )
        }
    }
}

/**
 * Process-wide persistent holder for Focus Mode Pomodoro state so closing Desk/Focus Stand
 * or rotating the device never loses an active countdown or completed session count.
 */
internal object AyanaPomodoroStore {
    private const val PREFS = "ayana_pomodoro"
    private const val KEY_PRESET = "preset"
    private const val KEY_PHASE = "phase"
    private const val KEY_REMAINING = "remaining_sec"
    private const val KEY_COMPLETED = "completed_sessions"
    private const val KEY_RUNNING = "running"
    private const val KEY_END_WALL = "end_wall_ms"

    private val _state = MutableStateFlow(PomodoroState())
    val state: StateFlow<PomodoroState> = _state.asStateFlow()

    @Volatile private var loaded = false

    fun init(context: Context, nowElapsedMs: Long = SystemClock.elapsedRealtime(), nowWallMs: Long = System.currentTimeMillis()) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val preset = PomodoroPreset.entries.getOrElse(prefs.getInt(KEY_PRESET, 0)) { PomodoroPreset.Classic }
            val phase = PomodoroPhase.entries.getOrElse(prefs.getInt(KEY_PHASE, 0)) { PomodoroPhase.Focus }
            val defaultSec = (if (phase == PomodoroPhase.Focus) preset.focusMin else preset.breakMin) * 60
            val savedRem = prefs.getInt(KEY_REMAINING, defaultSec).coerceIn(1, defaultSec)
            val completed = prefs.getInt(KEY_COMPLETED, 0).coerceAtLeast(0)
            val wasRunning = prefs.getBoolean(KEY_RUNNING, false)
            val endWall = prefs.getLong(KEY_END_WALL, 0L)

            val restored = if (wasRunning && endWall > 0L) {
                val leftMs = endWall - nowWallMs
                if (leftMs > 0L) {
                    val leftSec = ((leftMs + 999L) / 1000L).toInt().coerceIn(1, defaultSec)
                    PomodoroState(
                        preset = preset,
                        phase = phase,
                        remainingSec = leftSec,
                        running = true,
                        completedSessions = completed,
                        endElapsedMs = nowElapsedMs + leftMs,
                    )
                } else {
                    // Phase finished while app was closed: advance cleanly and pause ready for the next block.
                    val nextPhase = if (phase == PomodoroPhase.Focus) PomodoroPhase.Break else PomodoroPhase.Focus
                    val nextSec = (if (nextPhase == PomodoroPhase.Focus) preset.focusMin else preset.breakMin) * 60
                    PomodoroState(
                        preset = preset,
                        phase = nextPhase,
                        remainingSec = nextSec,
                        running = false,
                        completedSessions = if (phase == PomodoroPhase.Focus) completed + 1 else completed,
                        endElapsedMs = null,
                    )
                }
            } else {
                PomodoroState(
                    preset = preset,
                    phase = phase,
                    remainingSec = savedRem,
                    running = false,
                    completedSessions = completed,
                    endElapsedMs = null,
                )
            }
            _state.value = restored
            loaded = true
        }
    }

    fun update(context: Context, next: PomodoroState, nowWallMs: Long = System.currentTimeMillis()) {
        loaded = true
        _state.value = next
        val endWall = if (next.running) nowWallMs + next.remainingSec * 1000L else 0L
        try {
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
                putInt(KEY_PRESET, next.preset.ordinal)
                putInt(KEY_PHASE, next.phase.ordinal)
                putInt(KEY_REMAINING, next.remainingSec)
                putInt(KEY_COMPLETED, next.completedSessions)
                putBoolean(KEY_RUNNING, next.running)
                putLong(KEY_END_WALL, endWall)
            }
        } catch (_: Throwable) {
        }
    }

    internal fun resetForTest() {
        loaded = false
        _state.value = PomodoroState()
    }
}

/** Gentle tactile double-pulse + soft chime (respecting silent/vibrate ringer mode) when a Pomodoro phase ends. */
internal fun notifyPomodoroPhaseEnd(context: Context) {
    val app = context.applicationContext
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            app.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            app.getSystemService(Vibrator::class.java)
        }
        if (vibrator?.hasVibrator() == true) {
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 65L, 85L, 105L), intArrayOf(0, 140, 0, 200), -1))
        }
    } catch (_: Throwable) {
    }
    try {
        val am = app.getSystemService(AudioManager::class.java)
        if (am != null && am.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 42)
            tone.startTone(ToneGenerator.TONE_PROP_ACK, 180)
            Handler(Looper.getMainLooper()).postDelayed(
                {
                    try {
                        tone.release()
                    } catch (_: Throwable) {
                    }
                },
                320L,
            )
        }
    } catch (_: Throwable) {
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Hides status & navigation bars while [enabled] is true and restores them on exit. */
@Composable
internal fun ImmersiveSystemBars(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, enabled) {
        val window = view.context.findActivity()?.window
        if (window == null || !enabled) return@DisposableEffect onDispose {}
        val controller = WindowCompat.getInsetsController(window, view)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

/** Localized short label for [AmbientKind]. */
internal fun ambientLabelRes(kind: AmbientKind): Int = when (kind) {
    AmbientKind.Off -> R.string.ambient_off
    AmbientKind.Rain -> R.string.ambient_rain
    AmbientKind.Vinyl -> R.string.ambient_vinyl
    AmbientKind.Breeze -> R.string.ambient_breeze
    AmbientKind.Fireplace -> R.string.ambient_fireplace
    AmbientKind.Cafe -> R.string.ambient_cafe
}

/** Focus / Study workspace rendered inside Desk & Focus Stand (zero-scroll 2-pane studio in landscape, crisp 3x2 grid in portrait). */
@Composable
internal fun FocusStandBody(
    pomodoro: PomodoroState,
    onPomodoro: (PomodoroState) -> Unit,
    soundPrefs: SoundPrefs,
    state: PlayerState,
    ui: Ui,
    hideLyrics: Boolean,
    onToggleHideLyrics: () -> Unit,
    landscape: Boolean,
    lyricsSlot: (@Composable (Modifier) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val style = LocalSpec.current.style
    val craft = craftOf(style)
    val motion = LocalMotion.current
    val numFont = ayanaNumericFont(style)
    val cardShape = RoundedCornerShape(craft.cardRadiusDp.dp)
    val pillShape = RoundedCornerShape(if (craft.cardRadiusDp <= 12) 8.dp else 12.dp)
    val ambientKind by soundPrefs.ambientKind.collectAsState()
    val ambientLevel by soundPrefs.ambientLevel.collectAsState()
    val animatedProgress by animateFloatAsState(
        targetValue = pomodoro.progress.coerceAtLeast(0.01f),
        animationSpec = tween(320),
        label = "pomodoroProgress",
    )
    val phaseText = if (pomodoro.phase == PomodoroPhase.Focus) {
        stringResource(R.string.focus_phase_study)
    } else {
        stringResource(R.string.focus_phase_break)
    }

    // Compact 3x2 grid so all 6 ambient sounds fit cleanly with zero horizontal clipping in both orientations
    val ambientGrid: @Composable (Boolean) -> Unit = { tightMode ->
        val rows = AmbientKind.entries.chunked(3)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (tightMode) 5.dp else 7.dp)) {
            for (row in rows) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (tightMode) 5.dp else 7.dp)) {
                    for (opt in row) {
                        val active = opt == ambientKind
                        val bg by animateColorAsState(if (active) Ytm.accent else Ytm.npChip, tween(180), label = "ambBg")
                        val border by animateColorAsState(if (active) Ytm.accent else Ytm.line, tween(180), label = "ambBorder")
                        val fg by animateColorAsState(if (active) Ytm.onAccent else PText, tween(180), label = "ambFg")
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = if (tightMode) 32.dp else 38.dp)
                                .clip(pillShape)
                                .background(bg)
                                .border(1.dp, border, pillShape)
                                .clickable { soundPrefs.setAmbientKind(opt) }
                                .padding(horizontal = 6.dp, vertical = if (tightMode) 5.dp else 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                stringResource(ambientLabelRes(opt)),
                                color = fg,
                                style = tight(if (tightMode) 11.sp else 12.sp, if (active) FontWeight.ExtraBold else FontWeight.SemiBold),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }

    // Clean segmented 3-preset strip (equal-width rounded rectangles, never giant circles)
    val presetStrip: @Composable (Boolean) -> Unit = { tightMode ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (p in PomodoroPreset.entries) {
                val active = p == pomodoro.preset
                val bg by animateColorAsState(if (active) Ytm.accentSoft else Ytm.npChip, tween(180), label = "presetBg")
                val border by animateColorAsState(if (active) Ytm.accent else Ytm.line, tween(180), label = "presetBorder")
                val fg by animateColorAsState(if (active) Ytm.accentText else PDim, tween(180), label = "presetFg")
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = if (tightMode) 30.dp else 36.dp)
                        .clip(pillShape)
                        .background(bg)
                        .border(1.dp, border, pillShape)
                        .clickable { onPomodoro(pomodoro.selectPreset(p)) }
                        .padding(horizontal = 6.dp, vertical = if (tightMode) 4.dp else 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        p.label,
                        color = fg,
                        style = tight(if (tightMode) 11.sp else 12.sp, FontWeight.Bold).copy(fontFamily = numFont),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }

    val actionButtons: @Composable (Boolean) -> Unit = { tightMode ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .weight(1.25f)
                    .heightIn(min = if (tightMode) 34.dp else 42.dp)
                    .clip(pillShape)
                    .background(Ytm.accent)
                    .clickable { onPomodoro(pomodoro.toggleRunning(SystemClock.elapsedRealtime())) }
                    .padding(horizontal = 10.dp, vertical = if (tightMode) 6.dp else 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(if (pomodoro.running) R.string.pause else R.string.focus_start),
                    color = Ytm.onAccent,
                    style = tight(if (tightMode) 12.sp else 13.sp, FontWeight.ExtraBold),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Box(
                modifier = Modifier
                    .weight(0.9f)
                    .heightIn(min = if (tightMode) 34.dp else 42.dp)
                    .clip(pillShape)
                    .background(Ytm.npChip)
                    .border(1.dp, Ytm.line, pillShape)
                    .clickable { onPomodoro(pomodoro.reset()) }
                    .padding(horizontal = 8.dp, vertical = if (tightMode) 6.dp else 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.focus_reset),
                    color = PText,
                    style = tight(if (tightMode) 11.5.sp else 12.5.sp, FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1.1f)
                    .heightIn(min = if (tightMode) 34.dp else 42.dp)
                    .clip(pillShape)
                    .background(Ytm.npChip)
                    .border(1.dp, Ytm.line, pillShape)
                    .clickable { onPomodoro(pomodoro.skipPhase()) }
                    .padding(horizontal = 8.dp, vertical = if (tightMode) 6.dp else 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.focus_next_phase),
                    color = PDim,
                    style = tight(if (tightMode) 11.5.sp else 12.5.sp, FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    val trackRow: @Composable (Boolean) -> Unit = { tightMode ->
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    state.title ?: stringResource(R.string.nothing_playing),
                    color = PText,
                    style = tight(if (tightMode) 12.5.sp else 13.5.sp, FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (state.isPlaying) {
                        state.artist.orEmpty()
                    } else if (ambientKind != AmbientKind.Off) {
                        stringResource(R.string.focus_ambient_standalone_active)
                    } else {
                        stringResource(R.string.focus_music_paused)
                    },
                    color = PDim,
                    style = tight(if (tightMode) 10.5.sp else 11.5.sp, FontWeight.Normal),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val btnSm = if (tightMode) 30.dp else 36.dp
            val btnLg = if (tightMode) 36.dp else 42.dp
            Box(
                Modifier.size(btnSm).clip(CircleShape).background(Ytm.npChip).clickable { ui.player.previousSong() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.SkipBack, contentDescription = stringResource(R.string.previous), tint = PText, modifier = Modifier.size(if (tightMode) 15.dp else 18.dp))
            }
            Box(
                Modifier.size(btnLg).clip(CircleShape).background(Ytm.accent).clickable { ui.player.togglePlayPause() },
                contentAlignment = Alignment.Center,
            ) {
                PlayPauseGlyph(state.playWhenReady, Ytm.onAccent, if (tightMode) 16.dp else 20.dp, solid = true)
            }
            Box(
                Modifier.size(btnSm).clip(CircleShape).background(Ytm.npChip).clickable { ui.player.next() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.SkipForward, contentDescription = stringResource(R.string.next), tint = PText, modifier = Modifier.size(if (tightMode) 15.dp else 18.dp))
            }
        }
    }

    val lyricsTogglePill: @Composable (Boolean) -> Unit = { tightMode ->
        val pillBg by animateColorAsState(if (hideLyrics) Ytm.accentSoft else Ytm.npChip, tween(180), label = "focusLyrBg")
        val pillBorder by animateColorAsState(if (hideLyrics) Ytm.accent else Ytm.line, tween(180), label = "focusLyrBorder")
        val pillFg by animateColorAsState(if (hideLyrics) Ytm.accentText else PDim, tween(180), label = "focusLyrFg")
        Box(
            Modifier
                .clip(pillShape)
                .background(pillBg)
                .border(1.dp, pillBorder, pillShape)
                .clickable(onClick = onToggleHideLyrics)
                .padding(horizontal = if (tightMode) 9.dp else 12.dp, vertical = if (tightMode) 4.dp else 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(if (hideLyrics) R.string.focus_lyrics_visible else R.string.focus_lyrics_hidden),
                color = pillFg,
                style = tight(if (tightMode) 10.5.sp else 11.5.sp, FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false,
            )
        }
    }

    // Equal-height 2-column Landscape Focus (when lyrics hidden) OR clean Portrait vertical Focus
    val timerCard: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod
                .ayanaSurface(shape = cardShape, accented = pomodoro.running)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AnimatedContent(
                    targetState = phaseText.uppercase(),
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                    label = "focusPhaseFull",
                ) { text ->
                    Text(
                        text,
                        color = Ytm.accentText,
                        style = tight(11.sp, FontWeight.ExtraBold).copy(fontFamily = numFont),
                    )
                }
                Text(
                    stringResource(R.string.focus_sessions_count, pomodoro.completedSessions),
                    color = PDim,
                    style = tight(11.5.sp, FontWeight.SemiBold).copy(fontFamily = numFont),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                pomodoro.formattedTime,
                color = PText,
                style = TextStyle(
                    fontFamily = numFont,
                    fontSize = if (landscape) 48.sp else 58.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                ),
            )
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Ytm.npTrack),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(animatedProgress)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Ytm.accent),
                )
            }
            Spacer(Modifier.height(12.dp))
            presetStrip(false)
            Spacer(Modifier.height(10.dp))
            actionButtons(false)
        }
    }

    val ambientCard: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod
                .ayanaSurface(shape = cardShape)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.ambient_title),
                    color = PText,
                    style = tight(14.sp, FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                )
                AnimatedVisibility(
                    visible = ambientKind != AmbientKind.Off,
                    enter = fadeIn(tween(180)) + expandHorizontally(tween(180)),
                    exit = fadeOut(tween(140)) + shrinkHorizontally(tween(140)),
                ) {
                    Text(
                        "$ambientLevel%",
                        color = Ytm.accentText,
                        style = tight(12.sp, FontWeight.Bold).copy(fontFamily = numFont),
                    )
                }
                lyricsTogglePill(false)
            }
            Spacer(Modifier.height(10.dp))
            ambientGrid(false)
            AnimatedVisibility(
                visible = ambientKind != AmbientKind.Off,
                enter = fadeIn(tween(200)) + expandVertically(tween(220, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(180, easing = FastOutLinearInEasing)),
            ) {
                Column {
                    Spacer(Modifier.height(6.dp))
                    Slider(
                        value = ambientLevel.toFloat(),
                        onValueChange = { soundPrefs.setAmbientLevel(it.roundToInt()) },
                        valueRange = 2f..AmbientParams.MAX_LEVEL.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = Ytm.accent,
                            activeTrackColor = Ytm.accent,
                            inactiveTrackColor = Ytm.line2,
                        ),
                        modifier = Modifier.height(26.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            trackRow(false)
        }
    }

    if (landscape) {
        val showLyricsPane = !hideLyrics && lyricsSlot != null
        AnimatedContent(
            targetState = showLyricsPane,
            modifier = modifier.fillMaxSize(),
            transitionSpec = {
                if (motion.still) {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                } else {
                    val dir = if (targetState) 1 else -1
                    (slideInHorizontally(spring(dampingRatio = 0.88f, stiffness = 400f)) { (it * 0.05f * dir).toInt() } +
                        fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.97f, animationSpec = tween(240)))
                        .togetherWith(
                            slideOutHorizontally(tween(180, easing = FastOutLinearInEasing)) { (-it * 0.04f * dir).toInt() } +
                                fadeOut(tween(170, easing = FastOutLinearInEasing)) +
                                scaleOut(targetScale = 0.97f, animationSpec = tween(170)),
                        )
                }
            },
            label = "landscapeFocusLyricsToggle",
        ) { withLyrics ->
            if (withLyrics && lyricsSlot != null) {
                // Zero-scroll 2-column Landscape Focus Studio:
                // Left (54%): balanced compact Pomodoro (top) + 3x2 Ambient Mixer & Track (bottom)
                // Right (46%): full-height 3-layer synced Lyrics stage right beside controls!
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(0.54f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxWidth()
                                .ayanaSurface(shape = cardShape, accented = pomodoro.running)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(Modifier.weight(0.46f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AnimatedContent(
                                            targetState = phaseText.uppercase(),
                                            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                                            label = "focusPhaseTight",
                                        ) { text ->
                                            Text(
                                                text,
                                                color = Ytm.accentText,
                                                style = tight(10.sp, FontWeight.ExtraBold).copy(fontFamily = numFont),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            "· ${stringResource(R.string.focus_sessions_count, pomodoro.completedSessions)}",
                                            color = PDim,
                                            style = tight(10.sp, FontWeight.SemiBold).copy(fontFamily = numFont),
                                            maxLines = 1,
                                        )
                                    }
                                    Text(
                                        pomodoro.formattedTime,
                                        color = PText,
                                        style = TextStyle(
                                            fontFamily = numFont,
                                            fontSize = 36.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        maxLines = 1,
                                    )
                                }
                                Column(Modifier.weight(0.54f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    presetStrip(true)
                                    actionButtons(true)
                                }
                            }
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Ytm.npTrack),
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth(animatedProgress)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Ytm.accent),
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1.05f)
                                .fillMaxWidth()
                                .ayanaSurface(shape = cardShape)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    stringResource(R.string.ambient_title),
                                    color = PText,
                                    style = tight(12.5.sp, FontWeight.ExtraBold),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                )
                                AnimatedVisibility(
                                    visible = ambientKind != AmbientKind.Off,
                                    enter = fadeIn(tween(180)) + expandHorizontally(tween(180)),
                                    exit = fadeOut(tween(140)) + shrinkHorizontally(tween(140)),
                                ) {
                                    Text(
                                        "$ambientLevel%",
                                        color = Ytm.accentText,
                                        style = tight(11.sp, FontWeight.Bold).copy(fontFamily = numFont),
                                    )
                                }
                                lyricsTogglePill(true)
                            }
                            ambientGrid(true)
                            AnimatedVisibility(
                                visible = ambientKind != AmbientKind.Off,
                                enter = fadeIn(tween(200)) + expandVertically(tween(220, easing = FastOutSlowInEasing)),
                                exit = fadeOut(tween(150)) + shrinkVertically(tween(180, easing = FastOutLinearInEasing)),
                            ) {
                                Slider(
                                    value = ambientLevel.toFloat(),
                                    onValueChange = { soundPrefs.setAmbientLevel(it.roundToInt()) },
                                    valueRange = 2f..AmbientParams.MAX_LEVEL.toFloat(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = Ytm.accent,
                                        activeTrackColor = Ytm.accent,
                                        inactiveTrackColor = Ytm.line2,
                                    ),
                                    modifier = Modifier.height(20.dp),
                                )
                            }
                            trackRow(true)
                        }
                    }

                    Box(Modifier.weight(0.46f).fillMaxHeight()) {
                        lyricsSlot(Modifier.fillMaxSize())
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    timerCard(Modifier.weight(1f).fillMaxHeight())
                    ambientCard(Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            timerCard(Modifier.fillMaxWidth())
            ambientCard(Modifier.fillMaxWidth())
        }
    }
}
