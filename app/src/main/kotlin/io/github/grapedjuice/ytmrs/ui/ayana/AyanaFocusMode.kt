package io.github.grapedjuice.ytmrs.ui.ayana

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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

/** Focus / Study workspace rendered inside Desk & Focus Stand (adaptive for both portrait and landscape). */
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
    modifier: Modifier = Modifier,
) {
    val style = LocalSpec.current.style
    val craft = craftOf(style)
    val numFont = ayanaNumericFont(style)
    val cardShape = RoundedCornerShape(craft.cardRadiusDp.dp)
    val chipShape = ayanaChipShape(style)
    val ambientKind by soundPrefs.ambientKind.collectAsState()
    val ambientLevel by soundPrefs.ambientLevel.collectAsState()

    val timerPanel: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod
                .ayanaSurface(shape = cardShape, accented = pomodoro.running)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val phaseText = if (pomodoro.phase == PomodoroPhase.Focus) {
                    stringResource(R.string.focus_phase_study)
                } else {
                    stringResource(R.string.focus_phase_break)
                }
                Text(
                    phaseText.uppercase(),
                    color = Ytm.accentText,
                    style = tight(11.sp, FontWeight.ExtraBold).copy(fontFamily = numFont),
                )
                Text(
                    stringResource(R.string.focus_sessions_count, pomodoro.completedSessions),
                    color = PDim,
                    style = tight(11.5.sp, FontWeight.SemiBold).copy(fontFamily = numFont),
                )
            }

            // Crisp large Pomodoro countdown
            Text(
                pomodoro.formattedTime,
                color = PText,
                style = TextStyle(
                    fontFamily = numFont,
                    fontSize = if (landscape) 54.sp else 64.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                ),
            )

            // Progress rail
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Ytm.npTrack),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(pomodoro.progress.coerceAtLeast(0.01f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Ytm.accent),
                )
            }

            // Preset switcher + primary actions
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                for (p in PomodoroPreset.entries) {
                    val active = p == pomodoro.preset
                    Box(
                        Modifier
                            .minTouchTarget()
                            .clip(chipShape)
                            .background(if (active) Ytm.accentSoft else Ytm.npChip)
                            .border(1.dp, if (active) Ytm.accent else Ytm.line, chipShape)
                            .clickable { onPomodoro(pomodoro.selectPreset(p)) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            p.label,
                            color = if (active) Ytm.accentText else PDim,
                            style = tight(12.sp, FontWeight.Bold).copy(fontFamily = numFont),
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .minTouchTarget()
                        .clip(chipShape)
                        .background(Ytm.accent)
                        .clickable { onPomodoro(pomodoro.toggleRunning(SystemClock.elapsedRealtime())) }
                        .padding(horizontal = 22.dp, vertical = 10.dp),
                ) {
                    Text(
                        stringResource(if (pomodoro.running) R.string.pause else R.string.focus_start),
                        color = Ytm.onAccent,
                        style = tight(13.5.sp, FontWeight.ExtraBold),
                    )
                }
                Box(
                    Modifier
                        .clip(chipShape)
                        .background(Ytm.npChip)
                        .border(1.dp, Ytm.line, chipShape)
                        .clickable { onPomodoro(pomodoro.reset()) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(stringResource(R.string.focus_reset), color = PText, style = tight(13.sp, FontWeight.SemiBold))
                }
                Box(
                    Modifier
                        .clip(chipShape)
                        .background(Ytm.npChip)
                        .border(1.dp, Ytm.line, chipShape)
                        .clickable { onPomodoro(pomodoro.skipPhase()) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(stringResource(R.string.focus_next_phase), color = PDim, style = tight(13.sp, FontWeight.SemiBold))
                }
            }
        }
    }

    val ambientAndMusicPanel: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod
                .ayanaSurface(shape = cardShape)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.ambient_title),
                    color = PText,
                    style = tight(14.sp, FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                )
                if (ambientKind != AmbientKind.Off) {
                    Text(
                        "$ambientLevel%",
                        color = Ytm.accentText,
                        style = tight(12.sp, FontWeight.Bold).copy(fontFamily = numFont),
                    )
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (opt in AmbientKind.entries) {
                    val active = opt == ambientKind
                    Box(
                        Modifier
                            .minTouchTarget()
                            .clip(chipShape)
                            .background(if (active) Ytm.accent else Ytm.npChip)
                            .border(1.dp, if (active) Ytm.accent else Ytm.line, chipShape)
                            .clickable { soundPrefs.setAmbientKind(opt) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            stringResource(ambientLabelRes(opt)),
                            color = if (active) Ytm.onAccent else PText,
                            style = tight(12.sp, if (active) FontWeight.Bold else FontWeight.Medium),
                            maxLines = 1,
                        )
                    }
                }
            }

            if (ambientKind != AmbientKind.Off) {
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

            // Minimal distraction-free music strip + hide lyrics toggle
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        state.title ?: stringResource(R.string.nothing_playing),
                        color = PText,
                        style = tight(13.5.sp, FontWeight.Bold),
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
                        style = tight(11.5.sp, FontWeight.Normal),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Ytm.npChip)
                        .clickable { ui.player.previousSong() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.SkipBack, contentDescription = stringResource(R.string.previous), tint = PText, modifier = Modifier.size(18.dp))
                }
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Ytm.accent)
                        .clickable { ui.player.togglePlayPause() },
                    contentAlignment = Alignment.Center,
                ) {
                    PlayPauseGlyph(state.playWhenReady, Ytm.onAccent, 20.dp, solid = true)
                }
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Ytm.npChip)
                        .clickable { ui.player.next() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.SkipForward, contentDescription = stringResource(R.string.next), tint = PText, modifier = Modifier.size(18.dp))
                }
            }

            // Distraction-free lyric visibility toggle (clear action label matching what tapping will do)
            Row(
                Modifier
                    .clip(chipShape)
                    .background(if (hideLyrics) Ytm.accentSoft else Ytm.npChip)
                    .border(1.dp, if (hideLyrics) Ytm.accent else Ytm.line, chipShape)
                    .clickable(onClick = onToggleHideLyrics)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    stringResource(if (hideLyrics) R.string.focus_lyrics_visible else R.string.focus_lyrics_hidden),
                    color = if (hideLyrics) Ytm.accentText else PDim,
                    style = tight(11.5.sp, FontWeight.SemiBold),
                )
            }
        }
    }

    if (landscape) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            timerPanel(Modifier.weight(1f))
            ambientAndMusicPanel(Modifier.weight(1f))
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            timerPanel(Modifier.fillMaxWidth())
            ambientAndMusicPanel(Modifier.fillMaxWidth())
        }
    }
}
