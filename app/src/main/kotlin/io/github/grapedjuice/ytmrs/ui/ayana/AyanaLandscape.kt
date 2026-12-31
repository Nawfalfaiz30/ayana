package io.github.grapedjuice.ytmrs.ui.ayana

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.innertube.LyricsSync
import io.github.grapedjuice.ytmrs.player.AmbientKind
import io.github.grapedjuice.ytmrs.player.KaraokeStrength
import io.github.grapedjuice.ytmrs.player.PlayerState
import io.github.grapedjuice.ytmrs.player.QueueItem
import io.github.grapedjuice.ytmrs.player.QueueView
import io.github.grapedjuice.ytmrs.player.Sleep
import io.github.grapedjuice.ytmrs.player.YtmServices
import io.github.grapedjuice.ytmrs.player.toTrack
import io.github.grapedjuice.ytmrs.ui.Follow
import io.github.grapedjuice.ytmrs.ui.Icons
import io.github.grapedjuice.ytmrs.ui.KeepScreenOn
import io.github.grapedjuice.ytmrs.ui.LocalLook
import io.github.grapedjuice.ytmrs.ui.LocalMotion
import io.github.grapedjuice.ytmrs.ui.LocalSpec
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.LyricsOptions
import io.github.grapedjuice.ytmrs.ui.LyricsPane
import io.github.grapedjuice.ytmrs.ui.LyricsTiming
import io.github.grapedjuice.ytmrs.ui.MeltCover
import io.github.grapedjuice.ytmrs.ui.PlayPauseGlyph
import io.github.grapedjuice.ytmrs.ui.RepeatPartSheet
import io.github.grapedjuice.ytmrs.ui.Sheet
import io.github.grapedjuice.ytmrs.ui.SongLyrics
import io.github.grapedjuice.ytmrs.ui.Tab
import io.github.grapedjuice.ytmrs.ui.Ui
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.blockPointers
import io.github.grapedjuice.ytmrs.ui.icon
import io.github.grapedjuice.ytmrs.ui.lyricsClock
import io.github.grapedjuice.ytmrs.ui.navItems
import io.github.grapedjuice.ytmrs.ui.np.PDim
import io.github.grapedjuice.ytmrs.ui.np.PText
import io.github.grapedjuice.ytmrs.ui.np.SeekBar
import io.github.grapedjuice.ytmrs.ui.np.Transport
import io.github.grapedjuice.ytmrs.ui.np.formatTime
import io.github.grapedjuice.ytmrs.ui.np.openSound
import io.github.grapedjuice.ytmrs.ui.np.qualityWords
import io.github.grapedjuice.ytmrs.ui.np.rememberSongJump
import io.github.grapedjuice.ytmrs.ui.tight
import io.github.grapedjuice.ytmrs.ui.uiFont
import io.github.grapedjuice.ytmrs.ui.windowWidth
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal val NAV_RAIL_WIDTH = 68.dp

internal val DeskStandIcon = icon(
    "desk_stand",
    "M3 5h18a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z",
    "M8 21h8",
    "M12 18v3",
)

internal val SettingsGearIcon = icon(
    "settings_gear",
    "M12 8.5a3.5 3.5 0 1 0 0 7a3.5 3.5 0 1 0 0-7z",
    "M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09a1.65 1.65 0 0 0-1-1.51 1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09a1.65 1.65 0 0 0 1.51-1 1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33h.08a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51h.08a1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82v.08a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z",
)

/** True when the device is held horizontally with enough width for the Navigation Rail & Split-Screen Now Playing. */
@Composable
internal fun rememberIsLandscape(): Boolean {
    val cfg = LocalConfiguration.current
    return cfg.orientation == Configuration.ORIENTATION_LANDSCAPE && windowWidth() >= 560.dp
}

/** Total width occupied by [AyanaNavRail], including any left display cutout inset in landscape. */
@Composable
internal fun navRailTotalWidth(): Dp {
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    val startPad = cutout.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr).coerceAtMost(48.dp)
    return NAV_RAIL_WIDTH + startPad
}

/**
 * 68 dp vertical Left Navigation Rail used in Landscape mode for Home, Search, Library, and Settings,
 * paired with Ayana's D3 character avatar and active theme Kanji badge.
 */
@Composable
internal fun AyanaNavRail(
    selected: Tab,
    onSelectTab: (Tab) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalSpec.current.style
    val totalWidth = navRailTotalWidth()
    val startPad = (totalWidth - NAV_RAIL_WIDTH).coerceAtLeast(0.dp)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().coerceAtLeast(10.dp)
    val shape = if (style == LookStyle.Walkman) RoundedCornerShape(8.dp) else RoundedCornerShape(14.dp)
    val railLine = Ytm.line

    Column(
        modifier = modifier
            .width(totalWidth)
            .fillMaxHeight()
            .blockPointers()
            .background(Ytm.theme.color { it.navBg })
            .drawWithContent {
                drawContent()
                drawLine(
                    color = railLine,
                    start = Offset(size.width - 1.dp.toPx(), 0f),
                    end = Offset(size.width - 1.dp.toPx(), size.height),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .statusBarsPadding()
            .padding(start = startPad, top = 12.dp, bottom = navBottom),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // D3 character avatar at top of rail
        val avatarShape = if (style == LookStyle.Walkman) RoundedCornerShape(8.dp) else CircleShape
        Box(
            Modifier
                .size(36.dp)
                .clip(avatarShape)
                .border(1.5.dp, Ytm.accent.copy(alpha = 0.7f), avatarShape)
                .clickable(onClick = onOpenSettings),
        ) {
            Image(
                painterResource(R.drawable.ghost),
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
        Spacer(Modifier.height(14.dp))
        for (item in navItems) {
            val active = item.tab == selected
            RailButton(
                icon = item.icon,
                label = stringResource(item.label),
                active = active,
                shape = shape,
                onClick = { onSelectTab(item.tab) },
            )
            Spacer(Modifier.height(6.dp))
        }
        RailButton(
            icon = SettingsGearIcon,
            label = stringResource(R.string.nav_settings),
            active = false,
            shape = shape,
            onClick = onOpenSettings,
        )
        Spacer(Modifier.weight(1f))
        // Theme Kanji switcher pill
        Box(
            Modifier
                .clip(shape)
                .background(Ytm.accentSoft)
                .border(1.dp, Ytm.line2, shape)
                .clickable(onClick = onOpenTheme)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(style.kanjiBadge, color = Ytm.accentText, style = tight(12.sp, FontWeight.Bold))
        }
    }
}

@Composable
private fun RailButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .size(width = 54.dp, height = 48.dp)
            .clip(shape)
            .background(if (active) Ytm.accentSoft else Color.Transparent)
            .border(1.dp, if (active) Ytm.accent.copy(alpha = 0.55f) else Color.Transparent, shape)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics {
                contentDescription = label
                selected = active
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (active) Ytm.accentText else Ytm.navFgDim, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            color = if (active) Ytm.accentText else Ytm.navFgDim,
            style = tight(9.5.sp, if (active) FontWeight.Bold else FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

internal val RainAmbienceIcon = icon(
    "rain_ambience",
    "M4 14.9A7 7 0 1 1 15.7 8h1.8a4.5 4.5 0 0 1 2.5 8.2",
    "M8 14v5",
    "M12 16v5",
    "M16 14v5",
)

internal val KaraokeMicIcon = icon(
    "karaoke_mic",
    "M12 2a3 3 0 0 0-3 3v7a3 3 0 0 0 6 0V5a3 3 0 0 0-3-3z",
    "M19 10v2a7 7 0 0 1-14 0v-2",
    "M12 19v3",
)

/**
 * Compact scrollable 1-tap quick action pills surfaced directly inside Now Playing (both Portrait and Landscape):
 * Ambient Soundscapes Mixer, Karaoke Vocal Reduction, Timestamp Bookmarks, A-B Loop, Sleep Timer, and Desk Stand.
 */
@Composable
internal fun NowPlayingQuickStrip(
    ui: Ui,
    empty: Boolean,
    away: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val services = YtmServices.get(context)
    val state by ui.player.state.collectAsState()
    val loop by services.abRepeat.state.collectAsState()
    val sleep by ui.player.sleep.collectAsState()
    val jam by ui.player.jam.state.collectAsState()
    val ambKind by services.soundPrefs.ambientKind.collectAsState()
    val ambLevel by services.soundPrefs.ambientLevel.collectAsState()
    val karaoke by services.soundPrefs.karaoke.collectAsState()
    val allBookmarks by services.bookmarks.state.collectAsState()
    val trackMarks = state.mediaId?.let { allBookmarks[it].orEmpty() }.orEmpty()
    val style = LocalSpec.current.style
    val pillShape = RoundedCornerShape(if (style == LookStyle.Walkman) 6.dp else 999.dp)

    var sleepLeft by remember(sleep) { mutableStateOf(services.sleepTimer.minutesLeft()) }
    LaunchedEffect(sleep) {
        while (sleep is Sleep.After) {
            delay(1000)
            sleepLeft = services.sleepTimer.minutesLeft()
        }
    }

    val ambLabel = when (ambKind) {
        AmbientKind.Off -> stringResource(R.string.ambient_rain)
        AmbientKind.Rain -> stringResource(R.string.ambient_pill_active, stringResource(R.string.ambient_rain), ambLevel)
        AmbientKind.Vinyl -> stringResource(R.string.ambient_pill_active, stringResource(R.string.ambient_vinyl), ambLevel)
        AmbientKind.Breeze -> stringResource(R.string.ambient_pill_active, stringResource(R.string.ambient_breeze), ambLevel)
    }
    val bmLabel = if (trackMarks.isEmpty()) stringResource(R.string.bookmarks_add) else stringResource(R.string.bookmarks_count, trackMarks.size)
    val abActive = loop != null
    val abLabel = when {
        loop == null -> stringResource(R.string.ab_loop_short)
        loop!!.end == null -> stringResource(R.string.ab_loop_start_only, formatTime((loop!!.start * 1000).toLong()))
        else -> stringResource(
            R.string.ab_loop_active,
            formatTime((loop!!.start * 1000).toLong()),
            formatTime((loop!!.end!! * 1000).toLong()),
        )
    }
    val sleepActive = sleep != Sleep.Off
    val sleepLabel = when (sleep) {
        Sleep.Off -> stringResource(R.string.sleep_short)
        Sleep.EndOfSong -> stringResource(R.string.sleep_end_short)
        is Sleep.After -> stringResource(R.string.sleep_min_short, (sleepLeft ?: 0).coerceAtLeast(1))
    }

    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!away) {
            QuickChip(
                icon = RainAmbienceIcon,
                label = ambLabel,
                active = ambKind != AmbientKind.Off,
                enabled = !empty,
                shape = pillShape,
            ) {
                ui.openSound()
            }
            QuickChip(
                icon = KaraokeMicIcon,
                label = stringResource(R.string.karaoke_short),
                active = karaoke != KaraokeStrength.Off,
                enabled = !empty,
                shape = pillShape,
            ) {
                val next = if (karaoke == KaraokeStrength.Off) KaraokeStrength.Medium else KaraokeStrength.Off
                services.soundPrefs.setKaraoke(next)
            }
        }
        if (!away && !jam.guest) {
            QuickChip(
                icon = BookmarkIcon,
                label = bmLabel,
                active = trackMarks.isNotEmpty(),
                enabled = !empty && state.mediaId != null,
                shape = pillShape,
            ) {
                val tid = state.mediaId ?: return@QuickChip
                val pos = ui.player.positionMs()
                ui.openSheet { TrackBookmarksSheet(ui, tid, pos, state.durationMs) }
            }
            QuickChip(
                icon = Icons.Repeat,
                label = abLabel,
                active = abActive,
                enabled = !empty,
                shape = pillShape,
            ) {
                ui.openSheet { RepeatPartSheet() }
            }
        }
        if (!away) {
            QuickChip(
                icon = Icons.Moon,
                label = sleepLabel,
                active = sleepActive,
                enabled = !empty,
                shape = pillShape,
            ) {
                if (jam.active) ui.toast(ui.string(R.string.jam_sleep_off)) else ui.show(Sheet.Sleep)
            }
        }
        QuickChip(
            icon = DeskStandIcon,
            label = stringResource(R.string.desk_stand),
            active = ui.deskStand,
            enabled = !empty,
            shape = pillShape,
        ) {
            ui.openDeskStand()
        }
    }
}

@Composable
private fun QuickChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean,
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
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
        Text(label, color = fg, style = tight(11.5.sp, if (active) FontWeight.Bold else FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Horizontal Split-Screen Now Playing:
 * Left pane (44%): Obi top bar, cover/Walkman CD disc, 24-band live visualizer, A-B SeekBar, Transport, Quick Strip.
 * Right pane (56%): Tab switcher between synced 3-Layer JP Lyrics and interactive Queue.
 */
@Composable
internal fun LandscapeNowPlaying(
    ui: Ui,
    state: PlayerState,
    queue: QueueView,
    song: SongLyrics?,
    awake: Boolean,
    modifier: Modifier = Modifier,
) {
    val empty = state.mediaId == null
    val look = LocalLook.current
    val style = LocalSpec.current.style
    val motion = LocalMotion.current
    val jump = rememberSongJump(ui.player, state)
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().coerceAtLeast(8.dp)
    var rightTab by rememberSaveable { mutableIntStateOf(0) } // 0 = 3-Layer Lyrics, 1 = Queue
    val options = song?.shown ?: LyricsOptions()
    val lyrics = song?.lyrics
    val sync = lyrics?.let { LyricsTiming.shownSync(it, options.wordSync) } ?: LyricsSync.None
    val clock = lyricsClock(state, awake && state.isPlaying && sync != LyricsSync.None, ui.player::positionMs)
    val follow = remember(song?.track?.id, lyrics?.provider) { Follow() }

    Row(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = navInset),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Left pane: Cover + Visualizer + SeekBar + Transport
        Column(
            modifier = Modifier.weight(0.45f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { ui.closeNowPlaying() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.ChevronDown, contentDescription = stringResource(R.string.close_now_playing), tint = PText, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    style.obiLabel,
                    color = if (Ytm.light) Ytm.accentText else PDim,
                    style = tight(11.sp, FontWeight.Bold, letterSpacing = 0.06.em),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                val current = queue.current
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(enabled = current != null) { current?.let { ui.openMenu(it.item.toTrack(), player = true) } },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.MoreH, contentDescription = stringResource(R.string.more_options), tint = PText, modifier = Modifier.size(20.dp))
                }
            }

            // Cover art (or circular spinning CD disc in Walkman theme) + Title/Artist
            Row(
                Modifier.weight(1f).fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                LandscapeCoverArt(
                    artworkUri = state.artworkUri,
                    playing = state.isPlaying && awake && !motion.still,
                    walkman = style == LookStyle.Walkman,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f)
                        .clickable(enabled = !empty) { ui.openDeskStand() },
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        state.title ?: stringResource(R.string.nothing_playing),
                        color = PText,
                        style = tight(17.sp, FontWeight.ExtraBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!state.artist.isNullOrBlank()) {
                        Text(
                            state.artist.orEmpty(),
                            color = PDim,
                            style = tight(13.5.sp, FontWeight.Medium),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (look.visualizer) {
                        Spacer(Modifier.height(6.dp))
                        AyanaSpectrumBar(
                            playing = state.isPlaying && awake,
                            enabled = true,
                            height = 22.dp,
                        )
                    }
                }
            }

            SeekBar(state, ui, visible = awake, compact = false, jump = jump)
            Spacer(Modifier.height(4.dp))
            Transport(state, ui, empty, jump)
            Spacer(Modifier.height(8.dp))
            NowPlayingQuickStrip(ui = ui, empty = empty, away = state.computer != null)
        }

        // Right pane: Tab Switcher (3-Layer Lyrics | Queue)
        val paneShape = RoundedCornerShape(if (style == LookStyle.Walkman) 8.dp else 18.dp)
        Column(
            modifier = Modifier
                .weight(0.55f)
                .fillMaxHeight()
                .clip(paneShape)
                .background(Ytm.surface.copy(alpha = if (Ytm.light) 0.78f else 0.65f))
                .border(1.dp, Ytm.line, paneShape)
                .padding(12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PaneTabButton(
                    label = "歌詞 ${stringResource(R.string.lyrics)}",
                    active = rightTab == 0,
                    modifier = Modifier.weight(1f),
                ) { rightTab = 0 }
                PaneTabButton(
                    label = "${stringResource(R.string.up_next)} (${queue.user.size + queue.rest.size})",
                    active = rightTab == 1,
                    modifier = Modifier.weight(1f),
                ) { rightTab = 1 }
            }
            Spacer(Modifier.height(8.dp))
            if (rightTab == 0) {
                LyricsLayerChips(ui = ui, options = options, modifier = Modifier.padding(bottom = 8.dp))
                LyricsPane(
                    song = song,
                    sync = sync,
                    options = options,
                    clock = clock,
                    playing = state.isPlaying && awake,
                    jumps = state.jumps,
                    sheetOpen = false,
                    follow = follow,
                    seekTo = ui.player::seekTo,
                    margin = 8.dp,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            } else {
                LandscapeQueueList(queue = queue, ui = ui, modifier = Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

@Composable
private fun LandscapeCoverArt(
    artworkUri: String?,
    playing: Boolean,
    walkman: Boolean,
    modifier: Modifier = Modifier,
) {
    val spin = if (walkman && playing) {
        val inf = rememberInfiniteTransition(label = "landDisc")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(18_000, easing = LinearEasing), RepeatMode.Restart),
            label = "landDiscDeg",
        ).value
    } else {
        0f
    }
    val shape = if (walkman) CircleShape else RoundedCornerShape(14.dp)
    val accent = Ytm.accent
    val bg = Ytm.bg
    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = spin }
            .clip(shape)
            .background(Ytm.placeholder)
            .then(
                if (walkman) {
                    Modifier.drawWithContent {
                        drawContent()
                        val r = size.minDimension / 2f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(Color.White.copy(alpha = 0.28f), r - 2.dp.toPx(), c, style = Stroke(2.dp.toPx()))
                        drawCircle(accent.copy(alpha = 0.45f), r * 0.22f, c, style = Stroke(2.dp.toPx()))
                        drawCircle(bg.copy(alpha = 0.94f), r * 0.14f, c)
                    }
                } else {
                    Modifier.border(1.dp, Ytm.line2, shape)
                },
            ),
    ) {
        MeltCover(artworkUri, animate = true, sizePx = 512, small = null, modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun PaneTabButton(label: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val style = LocalSpec.current.style
    val shape = RoundedCornerShape(if (style == LookStyle.Walkman) 6.dp else 12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (active) Ytm.accent else Ytm.npChip)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (active) Ytm.onAccent else PDim,
            style = tight(12.5.sp, if (active) FontWeight.Bold else FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LandscapeQueueList(queue: QueueView, ui: Ui, modifier: Modifier = Modifier) {
    val items = remember(queue) {
        buildList<Pair<QueueItem, Boolean>> {
            queue.current?.let { add(it to true) }
            queue.user.filterNot { it.hidden }.forEach { add(it to false) }
            queue.rest.filterNot { it.hidden }.forEach { add(it to false) }
        }
    }
    if (items.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.nothing_playing), color = PDim, style = tight(13.5.sp, FontWeight.Medium))
        }
        return
    }
    LazyColumn(modifier = modifier, contentPadding = PaddingValues(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items(items, key = { (q, current) -> "${q.index}-${q.id}-$current" }) { (q, isCurrent) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isCurrent) Ytm.accentSoft else Color.Transparent)
                    .clickable { if (!isCurrent) ui.player.skipTo(q.index) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AsyncImage(
                    model = q.artwork,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    placeholder = ColorPainter(Ytm.placeholder),
                    error = ColorPainter(Ytm.placeholder),
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        q.title,
                        color = if (isCurrent) Ytm.accentText else PText,
                        style = tight(13.5.sp, if (isCurrent) FontWeight.Bold else FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        q.artist,
                        color = PDim,
                        style = tight(11.5.sp, FontWeight.Normal),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Full-screen Horizontal Ambient Desk Stand Mode:
 * Live large clock, date + audio codec telemetry, Obi-strip album cover, focused 3-layer synced lyric card,
 * and full-width 24-band real-time spectrum visualizer.
 */
@Composable
internal fun DeskStandOverlay(
    ui: Ui,
    state: PlayerState,
    song: SongLyrics?,
) {
    if (!ui.deskStand) return
    val look = LocalLook.current
    val style = LocalSpec.current.style
    val context = LocalContext.current
    val services = YtmServices.get(context)
    val sounds by services.sound.collectAsState()
    val sound = sounds?.takeIf { state.computer == null && it.videoId == state.mediaId }
    val quality = sound?.let { qualityWords(it) }

    BackHandler { ui.closeDeskStand() }
    KeepScreenOn(look.deskStandKeepOn)

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var posMs by remember { mutableLongStateOf(ui.player.positionMs()) }
    LaunchedEffect(ui.deskStand, state.isPlaying, state.mediaId) {
        while (true) {
            nowMs = System.currentTimeMillis()
            posMs = ui.player.positionMs()
            delay(350)
        }
    }
    val clockFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("EEEE, d MMM", Locale.getDefault()) }
    val clockText = clockFmt.format(Date(nowMs))
    val dateText = dateFmt.format(Date(nowMs))
    val activeLine = remember(song, posMs / 250) { activeThreeLayerLine(song, posMs) }

    val bgBrush = Brush.verticalGradient(listOf(Ytm.theme.color { it.npTop }, Ytm.theme.color { it.npMid }, Ytm.theme.color { it.npLow }))
    val landscape = rememberIsLandscape()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().coerceAtLeast(12.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .blockPointers()
            .background(bgBrush)
            .clickable(interactionSource = null, indication = null) { ui.closeDeskStand() },
    ) {
        AyanaParticlesOverlay(playing = state.isPlaying)
        if (!landscape) {
            // Portrait Vertical Ambient Desk Stand (v2.1.0 adaptive layout)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = navBottom + 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top bar: Obi badge + Close button
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        style.obiLabel,
                        color = Ytm.accentText,
                        style = tight(11.sp, FontWeight.Bold, letterSpacing = 0.08.em),
                        modifier = Modifier
                            .clip(RoundedCornerShape(if (style == LookStyle.Walkman) 6.dp else 999.dp))
                            .background(Ytm.accentSoft)
                            .border(1.dp, Ytm.line2, RoundedCornerShape(if (style == LookStyle.Walkman) 6.dp else 999.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Ytm.npChip)
                            .clickable { ui.closeDeskStand() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Close, contentDescription = stringResource(R.string.desk_stand_hint), tint = PText, modifier = Modifier.size(18.dp))
                    }
                }

                // Giant live ambient clock + date + codec telemetry
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        clockText,
                        color = PText,
                        style = TextStyle(fontFamily = uiFont, fontSize = 54.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum"),
                    )
                    Text(
                        listOfNotNull(dateText, quality).joinToString(" · "),
                        color = PDim,
                        style = tight(12.5.sp, FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Obi-framed album cover
                val obiShape = RoundedCornerShape(if (style == LookStyle.Walkman) 10.dp else 18.dp)
                Row(
                    modifier = Modifier
                        .size(width = 236.dp, height = 204.dp)
                        .clip(obiShape)
                        .border(1.dp, Ytm.line2, obiShape),
                ) {
                    Box(
                        modifier = Modifier
                            .width(30.dp)
                            .fillMaxHeight()
                            .background(Ytm.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            kanjiVerticalFor(style),
                            color = Ytm.onAccent,
                            style = tight(12.sp, FontWeight.ExtraBold),
                            textAlign = TextAlign.Center,
                            lineHeight = 1.25.em,
                        )
                    }
                    Box(Modifier.weight(1f).fillMaxHeight().background(Ytm.placeholder)) {
                        MeltCover(state.artworkUri, animate = true, sizePx = 640, small = null, modifier = Modifier.fillMaxSize())
                    }
                }

                // Track title + artist
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        state.title ?: stringResource(R.string.nothing_playing),
                        color = PText,
                        style = tight(20.sp, FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        state.artist.orEmpty(),
                        color = PDim,
                        style = tight(13.5.sp, FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }

                // Full-width 3-layer active lyric card
                val cardShape = RoundedCornerShape(if (style == LookStyle.Walkman) 8.dp else 16.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(Ytm.surface.copy(alpha = if (Ytm.light) 0.85f else 0.58f))
                        .border(1.dp, Ytm.line2, cardShape)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (activeLine != null) {
                        Text(
                            activeLine.original,
                            color = PText,
                            style = tight(16.sp, FontWeight.ExtraBold),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        activeLine.romaji?.let { rom ->
                            Text(
                                rom,
                                color = Ytm.accentText,
                                style = tight(12.5.sp, FontWeight.SemiBold),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                        activeLine.translation?.let { tr ->
                            Text(
                                tr,
                                color = PDim,
                                style = tight(12.sp, FontWeight.Normal),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        Text(
                            "♪ ${state.title.orEmpty()}",
                            color = PDim,
                            style = tight(13.5.sp, FontWeight.Medium),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Transport controls + spectrum + exit hint
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(42.dp).clip(CircleShape).background(Ytm.npChip).clickable { ui.player.previousSong() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.SkipBack, contentDescription = stringResource(R.string.previous), tint = PText, modifier = Modifier.size(20.dp))
                        }
                        Box(
                            Modifier.size(52.dp).clip(CircleShape).background(Ytm.accent).clickable { ui.player.togglePlayPause() },
                            contentAlignment = Alignment.Center,
                        ) {
                            PlayPauseGlyph(state.playWhenReady, Ytm.onAccent, 24.dp, solid = true)
                        }
                        Box(
                            Modifier.size(42.dp).clip(CircleShape).background(Ytm.npChip).clickable { ui.player.next() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.SkipForward, contentDescription = stringResource(R.string.next), tint = PText, modifier = Modifier.size(20.dp))
                        }
                    }
                    AyanaSpectrumBar(playing = state.isPlaying, enabled = look.visualizer, height = 26.dp)
                    Text(
                        stringResource(R.string.desk_stand_hint),
                        color = PDim.copy(alpha = 0.6f),
                        style = tight(11.sp, FontWeight.Medium),
                    )
                }
            }
            return
        }
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: Big Clock + Date + Codec + Obi badge + Close
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        clockText,
                        color = PText,
                        style = TextStyle(fontFamily = uiFont, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum"),
                    )
                    Column(Modifier.padding(bottom = 4.dp)) {
                        Text(dateText, color = PDim, style = tight(12.5.sp, FontWeight.SemiBold))
                        if (quality != null) {
                            Text(quality, color = Ytm.accentText, style = tight(11.sp, FontWeight.Bold))
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    style.obiLabel,
                    color = Ytm.accentText,
                    style = tight(11.sp, FontWeight.Bold, letterSpacing = 0.08.em),
                    modifier = Modifier
                        .clip(RoundedCornerShape(if (style == LookStyle.Walkman) 6.dp else 999.dp))
                        .background(Ytm.accentSoft)
                        .border(1.dp, Ytm.line2, RoundedCornerShape(if (style == LookStyle.Walkman) 6.dp else 999.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Ytm.npChip)
                        .clickable { ui.closeDeskStand() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Close, contentDescription = stringResource(R.string.desk_stand_hint), tint = PText, modifier = Modifier.size(18.dp))
                }
            }

            // Center 2-column ambient stage
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                // Album cover with left Japanese Obi Strip
                val obiShape = RoundedCornerShape(if (style == LookStyle.Walkman) 8.dp else 16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1.16f)
                        .clip(obiShape)
                        .border(1.dp, Ytm.line2, obiShape),
                ) {
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .fillMaxHeight()
                            .background(Ytm.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "再\n生\n中",
                            color = Ytm.onAccent,
                            style = tight(11.sp, FontWeight.ExtraBold),
                            textAlign = TextAlign.Center,
                            lineHeight = 1.25.em,
                        )
                    }
                    Box(Modifier.weight(1f).fillMaxHeight().background(Ytm.placeholder)) {
                        MeltCover(state.artworkUri, animate = true, sizePx = 640, small = null, modifier = Modifier.fillMaxSize())
                    }
                }

                // Track info + focused 3-layer active lyric card + minimal touch controls
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            state.title ?: stringResource(R.string.nothing_playing),
                            color = PText,
                            style = tight(22.sp, FontWeight.ExtraBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            state.artist.orEmpty(),
                            color = PDim,
                            style = tight(14.5.sp, FontWeight.Medium),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Active 3-layer lyric highlight box
                    val cardShape = RoundedCornerShape(if (style == LookStyle.Walkman) 8.dp else 16.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(Ytm.surface.copy(alpha = if (Ytm.light) 0.8f else 0.55f))
                            .border(1.dp, Ytm.line2, cardShape)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (activeLine != null) {
                            Text(
                                activeLine.original,
                                color = PText,
                                style = tight(17.sp, FontWeight.ExtraBold),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            activeLine.romaji?.let { rom ->
                                Text(
                                    rom,
                                    color = Ytm.accentText,
                                    style = tight(13.sp, FontWeight.SemiBold),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            activeLine.translation?.let { tr ->
                                Text(
                                    tr,
                                    color = PDim,
                                    style = tight(12.5.sp, FontWeight.Normal),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            Text(
                                "♪ ${state.title.orEmpty()}",
                                color = PDim,
                                style = tight(14.sp, FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Minimalist transport strip (taps consume without closing Desk Stand)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(Ytm.npChip).clickable { ui.player.previousSong() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.SkipBack, contentDescription = stringResource(R.string.previous), tint = PText, modifier = Modifier.size(20.dp))
                        }
                        Box(
                            Modifier.size(48.dp).clip(CircleShape).background(Ytm.accent).clickable { ui.player.togglePlayPause() },
                            contentAlignment = Alignment.Center,
                        ) {
                            PlayPauseGlyph(state.playWhenReady, Ytm.onAccent, 22.dp, solid = true)
                        }
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(Ytm.npChip).clickable { ui.player.next() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.SkipForward, contentDescription = stringResource(R.string.next), tint = PText, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${formatTime(posMs)} / ${formatTime(state.durationMs)}",
                            color = PDim,
                            style = TextStyle(fontFamily = uiFont, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                        )
                    }
                }
            }

            // Bottom full-width live spectrum visualizer + subtle exit hint
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AyanaSpectrumBar(
                    playing = state.isPlaying,
                    enabled = look.visualizer,
                    height = 30.dp,
                )
                Text(
                    stringResource(R.string.desk_stand_hint),
                    color = PDim.copy(alpha = 0.6f),
                    style = tight(11.sp, FontWeight.Medium),
                )
            }
        }
    }
}
