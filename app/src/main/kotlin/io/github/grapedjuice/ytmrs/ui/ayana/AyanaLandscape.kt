package io.github.grapedjuice.ytmrs.ui.ayana

import android.content.res.Configuration
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import io.github.grapedjuice.ytmrs.ui.PlayerCover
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.DisposableEffect
import io.github.grapedjuice.ytmrs.player.AudioPipelineStatus
import io.github.grapedjuice.ytmrs.player.StandaloneAmbientPlayer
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
    onOpenRecap: () -> Unit,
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
            icon = Icons.Stats,
            label = stringResource(R.string.recap_nav_label),
            active = false,
            shape = shape,
            onClick = onOpenRecap,
        )
        Spacer(Modifier.height(6.dp))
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
 * Compact unified Studio & Desk launcher for Landscape Now Playing (replaces the crowded 4-pill strip).
 */
@Composable
internal fun LandscapeStudioButton(
    ui: Ui,
    empty: Boolean,
    away: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val services = YtmServices.get(context)
    val ambKind by services.soundPrefs.ambientKind.collectAsState()
    val karaoke by services.soundPrefs.karaoke.collectAsState()
    val loop by services.abRepeat.state.collectAsState()
    val sleep by ui.player.sleep.collectAsState()
    val activeCount = if (empty || away) {
        0
    } else {
        (if (ambKind != AmbientKind.Off) 1 else 0) +
            (if (karaoke != KaraokeStrength.Off) 1 else 0) +
            (if (loop != null) 1 else 0) +
            (if (sleep != io.github.grapedjuice.ytmrs.player.Sleep.Off) 1 else 0)
    }
    val shape = ayanaChipShape()
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QuickChip(
            icon = Icons.Sliders,
            label = if (activeCount > 0) "${stringResource(R.string.studio_short)} ($activeCount)" else stringResource(R.string.studio_sheet_title),
            active = activeCount > 0,
            enabled = !empty,
            shape = shape,
            modifier = Modifier.weight(1f),
        ) {
            ui.openSound()
        }
        QuickChip(
            icon = DeskStandIcon,
            label = stringResource(R.string.desk_stand_short),
            active = ui.deskStand,
            enabled = !empty,
            shape = shape,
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
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg = if (active) Ytm.accentSoft else Ytm.npChip
    val fg = if (active) (if (Ytm.light) Ytm.accentText else PText) else PDim
    val border = if (active) Ytm.accent.copy(alpha = 0.65f) else Ytm.line
    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(13.5.dp))
        Text(label, color = fg, style = tight(11.sp, if (active) FontWeight.Bold else FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                    walkman = look.playerCover == PlayerCover.Circle || (style == LookStyle.Walkman && look.playerCover == PlayerCover.Square),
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
            Spacer(Modifier.height(6.dp))
            LandscapeStudioButton(ui = ui, empty = empty, away = state.computer != null)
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
    modifier: Modifier = Modifier,
) {
    val look = LocalLook.current
    val motion = LocalMotion.current
    val visible = ui.deskStand

    BackHandler(enabled = visible) { ui.closeDeskStand() }
    KeepScreenOn(visible && look.deskStandKeepOn)
    ImmersiveSystemBars(enabled = visible)

    AnimatedVisibility(
        visible = visible,
        modifier = modifier.fillMaxSize(),
        enter = if (motion.still) {
            fadeIn(tween(180))
        } else {
            fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)) +
                slideInVertically(initialOffsetY = { (it * 0.05f).toInt() }, animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f))
        },
        exit = if (motion.still) {
            fadeOut(tween(160))
        } else {
            fadeOut(tween(200, easing = FastOutLinearInEasing)) +
                scaleOut(targetScale = 0.95f, animationSpec = tween(200, easing = FastOutLinearInEasing)) +
                slideOutVertically(targetOffsetY = { (it * 0.04f).toInt() }, animationSpec = tween(200, easing = FastOutLinearInEasing))
        },
    ) {
        DeskStandOverlayBody(ui = ui, state = state, song = song)
    }
}

@Composable
private fun DeskStandOverlayBody(
    ui: Ui,
    state: PlayerState,
    song: SongLyrics?,
) {
    val look = LocalLook.current
    val style = LocalSpec.current.style
    val craft = craftOf(style)
    val motion = LocalMotion.current
    val context = LocalContext.current
    val services = YtmServices.get(context)
    val sounds by services.sound.collectAsState()
    val pipeline by AudioPipelineStatus.info.collectAsState()
    val sound = sounds?.takeIf { state.computer == null && it.videoId == state.mediaId }
    val dspShort = stringResource(R.string.desk_audio_dsp_short)
    val fullQuality = remember(sound, pipeline) {
        val base = sound?.let { s ->
            val much = s.bitDepth?.let { "$it-bit" } ?: s.kbps?.let { "$it kbps" } ?: s.khz?.let { "$it kHz" }
            listOfNotNull(s.codec, much).joinToString(" ").ifEmpty { null }
        }
        val bits = if (pipeline.sampleRate > 0) pipeline.bitLabel else null
        listOfNotNull(base, bits).joinToString(" · ").ifEmpty { null }
    }
    val compactQuality = remember(sound, pipeline, dspShort) {
        val base = sound?.let { s ->
            val much = s.bitDepth?.let { "$it-bit" } ?: s.kbps?.let { "$it kbps" } ?: s.khz?.let { "$it kHz" }
            listOfNotNull(s.codec, much).joinToString(" ").ifEmpty { null }
        }
        val dsp = if (pipeline.sampleRate > 0) dspShort else null
        listOfNotNull(base, dsp).joinToString(" · ").ifEmpty { null }
    }

    LaunchedEffect(context) { AyanaPomodoroStore.init(context) }
    var standMode by rememberSaveable { mutableStateOf(StandMode.Desk) }
    val pomodoro by AyanaPomodoroStore.state.collectAsState()
    val setPomodoro: (PomodoroState) -> Unit = { next -> AyanaPomodoroStore.update(context, next) }
    var focusHideLyrics by rememberSaveable { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var controlTouchCount by remember { mutableIntStateOf(0) }

    // Subtle OLED pixel-shift (±3 dp every 60s) to protect AMOLED screens during long Desk/Focus sessions
    var oledStep by remember { mutableIntStateOf(0) }
    LaunchedEffect(ui.deskStand, motion.still) {
        if (!ui.deskStand || motion.still) {
            oledStep = 0
            return@LaunchedEffect
        }
        while (true) {
            delay(60_000L)
            oledStep = (oledStep + 1) % OLED_SHIFT_DP.size
        }
    }
    val targetOled = if (motion.still) 0f to 0f else OLED_SHIFT_DP[oledStep]
    val oledX by animateDpAsState(targetOled.first.dp, tween(1800, easing = FastOutSlowInEasing), label = "oledShiftX")
    val oledY by animateDpAsState(targetOled.second.dp, tween(1800, easing = FastOutSlowInEasing), label = "oledShiftY")

    // Tick Pomodoro against monotonic SystemClock.elapsedRealtime() so doze never causes drift,
    // persisting across overlay close and notifying cleanly on phase transition.
    LaunchedEffect(pomodoro.running) {
        var cur = AyanaPomodoroStore.state.value
        if (cur.running && cur.endElapsedMs == null) {
            cur = cur.syncNow(SystemClock.elapsedRealtime())
            AyanaPomodoroStore.update(context, cur)
        }
        while (AyanaPomodoroStore.state.value.running) {
            delay(500)
            val prev = AyanaPomodoroStore.state.value
            val next = prev.syncNow(SystemClock.elapsedRealtime())
            if (next != prev) {
                AyanaPomodoroStore.update(context, next)
                if (next.phase != prev.phase) {
                    notifyPomodoroPhaseEnd(context)
                    ui.toast(
                        ui.string(
                            if (next.phase == PomodoroPhase.Break) R.string.focus_alert_break else R.string.focus_alert_study,
                        ),
                    )
                }
            }
        }
    }

    // Auto-hide desk transport controls after 4.5s of inactivity for clean distraction-free reading
    LaunchedEffect(standMode, controlTouchCount, state.isPlaying) {
        if (standMode == StandMode.Desk && state.isPlaying) {
            showControls = true
            delay(4500)
            showControls = false
        } else {
            showControls = true
        }
    }

    // Standalone procedural ambient engine when in Focus Mode with music paused & ambient selected.
    // Stops cleanly on ON_STOP so minimizing the app never leaves background audio running silently.
    val ambientKind by services.soundPrefs.ambientKind.collectAsState()
    val standaloneAmbient = remember(services.soundPrefs, context) {
        StandaloneAmbientPlayer(services.soundPrefs.params.ambient, context)
    }
    var appForeground by remember { mutableStateOf(true) }
    LifecycleStartEffect(standaloneAmbient) {
        appForeground = true
        onStopOrDispose {
            appForeground = false
            standaloneAmbient.stop()
        }
    }
    val needStandalone = ui.deskStand && appForeground && standMode == StandMode.Focus && !state.isPlaying && ambientKind != AmbientKind.Off
    LaunchedEffect(needStandalone) {
        standaloneAmbient.setActive(needStandalone)
    }
    DisposableEffect(standaloneAmbient) {
        onDispose { standaloneAmbient.stop() }
    }

    val bgBrush = Brush.verticalGradient(listOf(Ytm.theme.color { it.npTop }, Ytm.theme.color { it.npMid }, Ytm.theme.color { it.npLow }))
    val landscape = rememberIsLandscape()
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    val sidePad = if (landscape) maxOf(cutout.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr), cutout.calculateRightPadding(androidx.compose.ui.unit.LayoutDirection.Ltr), 20.dp) else 20.dp
    val chipShape = ayanaChipShape(style)
    val cardShape = RoundedCornerShape(craft.cardRadiusDp.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .blockPointers()
            .background(bgBrush)
            .clickable(interactionSource = null, indication = null) {
                if (standMode == StandMode.Desk) {
                    showControls = !showControls
                    controlTouchCount++
                }
            },
    ) {
        AyanaParticlesOverlay(playing = state.isPlaying || (standMode == StandMode.Focus && pomodoro.running))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = oledX.toPx()
                    translationY = oledY.toPx()
                }
                .statusBarsPadding()
                .padding(start = sidePad, end = sidePad, top = 12.dp, bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().coerceAtLeast(14.dp)),
            verticalArrangement = Arrangement.spacedBy(if (landscape) 12.dp else 12.dp),
        ) {
            // Top bar: Live clock (landscape) + smooth animated Desk / Focus mode switcher + Close button
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (landscape) {
                    DeskLiveClock(quality = fullQuality, compact = true, style = style)
                } else {
                    Text(
                        style.kanjiBadge,
                        color = Ytm.accentText,
                        style = tight(12.sp, FontWeight.ExtraBold),
                        modifier = Modifier
                            .clip(chipShape)
                            .background(Ytm.accentSoft)
                            .border(1.dp, Ytm.line2, chipShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }

                Spacer(Modifier.weight(1f))

                // Mode switcher pill: Desk vs Focus/Study with smooth color transition
                Row(
                    Modifier
                        .clip(chipShape)
                        .background(Ytm.npChip)
                        .border(1.dp, Ytm.line2, chipShape)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    val modes = listOf(
                        StandMode.Desk to R.string.desk_tab_ambient,
                        StandMode.Focus to R.string.desk_tab_focus,
                    )
                    for ((m, res) in modes) {
                        val active = standMode == m
                        val tabBg by animateColorAsState(if (active) Ytm.accent else Color.Transparent, tween(200), label = "standTabBg")
                        val tabFg by animateColorAsState(if (active) Ytm.onAccent else PDim, tween(200), label = "standTabFg")
                        Box(
                            Modifier
                                .clip(chipShape)
                                .background(tabBg)
                                .clickable { standMode = m }
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                        ) {
                            Text(
                                stringResource(res),
                                color = tabFg,
                                style = tight(11.5.sp, if (active) FontWeight.ExtraBold else FontWeight.SemiBold),
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Explicit close button (no accidental tap-anywhere dismiss)
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Ytm.npChip)
                        .border(1.dp, Ytm.line, CircleShape)
                        .clickable { ui.closeDeskStand() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Close, contentDescription = stringResource(R.string.close), tint = PText, modifier = Modifier.size(18.dp))
                }
            }

            // Smooth directional transition between Desk Mode and Focus Mode
            AnimatedContent(
                targetState = standMode,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    if (motion.still) {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                    } else {
                        val toFocus = targetState == StandMode.Focus
                        val dir = if (toFocus) 1 else -1
                        (slideInHorizontally(spring(dampingRatio = 0.88f, stiffness = 400f)) { (it * 0.08f * dir).toInt() } +
                            fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.97f, animationSpec = tween(240, easing = FastOutSlowInEasing)))
                            .togetherWith(
                                slideOutHorizontally(tween(190, easing = FastOutLinearInEasing)) { (-it * 0.06f * dir).toInt() } +
                                    fadeOut(tween(170, easing = FastOutLinearInEasing)) +
                                    scaleOut(targetScale = 0.97f, animationSpec = tween(170)),
                            )
                    }
                },
                label = "deskStandModeSwitch",
            ) { mode ->
                if (mode == StandMode.Focus) {
                    // Focus / Study Workspace: zero-scroll balanced 2-column studio in landscape; smooth animated stack in portrait
                    if (landscape) {
                        FocusStandBody(
                            pomodoro = pomodoro,
                            onPomodoro = setPomodoro,
                            soundPrefs = services.soundPrefs,
                            state = state,
                            ui = ui,
                            hideLyrics = focusHideLyrics,
                            onToggleHideLyrics = { focusHideLyrics = !focusHideLyrics },
                            landscape = true,
                            lyricsSlot = { mod ->
                                DeskLyricCard(
                                    ui = ui,
                                    state = state,
                                    song = song,
                                    compact = false,
                                    showContext = true,
                                    cardShape = cardShape,
                                    modifier = mod,
                                )
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                DeskLiveClock(quality = compactQuality, compact = true, style = style)
                                FocusStandBody(
                                    pomodoro = pomodoro,
                                    onPomodoro = setPomodoro,
                                    soundPrefs = services.soundPrefs,
                                    state = state,
                                    ui = ui,
                                    hideLyrics = focusHideLyrics,
                                    onToggleHideLyrics = { focusHideLyrics = !focusHideLyrics },
                                    landscape = false,
                                )
                                AnimatedVisibility(
                                    visible = !focusHideLyrics,
                                    enter = if (motion.still) {
                                        fadeIn(tween(180))
                                    } else {
                                        fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                            expandVertically(expandFrom = Alignment.Top, animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f)) +
                                            scaleIn(initialScale = 0.96f, animationSpec = tween(240))
                                    },
                                    exit = if (motion.still) {
                                        fadeOut(tween(150))
                                    } else {
                                        fadeOut(tween(170, easing = FastOutLinearInEasing)) +
                                            shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = tween(210, easing = FastOutSlowInEasing)) +
                                            scaleOut(targetScale = 0.96f, animationSpec = tween(170))
                                    },
                                ) {
                                    DeskLyricCard(
                                        ui = ui,
                                        state = state,
                                        song = song,
                                        compact = true,
                                        showContext = false,
                                        cardShape = cardShape,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                } else if (!landscape) {
                    // Portrait Desk Stand (v2.5.0 balanced centerpiece layout — prominent artwork + contextual 3-line lyric stage, zero empty void)
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DeskLiveClock(quality = compactQuality, compact = false, style = style)

                        BoxWithConstraints(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        ) {
                            val coverSize = (maxHeight * 0.30f).coerceIn(112.dp, 158.dp)
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                // Centerpiece Artwork + Track Info + Live Progress Hairline
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .ayanaSurface(shape = cardShape)
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    DeskThemeCover(
                                        artworkUri = state.artworkUri,
                                        playing = state.isPlaying,
                                        style = style,
                                        size = coverSize,
                                    )
                                    AnimatedContent(
                                        targetState = state.mediaId to (state.title to state.artist),
                                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                                        label = "deskTrackMeta",
                                    ) { (_, meta) ->
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                meta.first ?: stringResource(R.string.nothing_playing),
                                                color = PText,
                                                style = tight(18.5.sp, FontWeight.ExtraBold),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center,
                                            )
                                            if (!meta.second.isNullOrBlank()) {
                                                Text(
                                                    meta.second.orEmpty(),
                                                    color = PDim,
                                                    style = tight(13.sp, FontWeight.Medium),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center,
                                                )
                                            }
                                        }
                                    }
                                    DeskProgressHairline(ui = ui, state = state)
                                }

                                // Contextual 3-line lyric stage filling the remaining balanced space
                                DeskLyricCard(
                                    ui = ui,
                                    state = state,
                                    song = song,
                                    compact = false,
                                    showContext = true,
                                    cardShape = cardShape,
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                )
                            }
                        }

                        // Bottom spectrum + smooth auto-hiding transport controls
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            AnimatedVisibility(
                                visible = showControls,
                                enter = fadeIn(tween(220)) + expandVertically(expandFrom = Alignment.Bottom, animationSpec = tween(220, easing = FastOutSlowInEasing)),
                                exit = fadeOut(tween(180)) + shrinkVertically(shrinkTowards = Alignment.Bottom, animationSpec = tween(180, easing = FastOutLinearInEasing)),
                            ) {
                                DeskTransportStrip(
                                    ui = ui,
                                    state = state,
                                    style = style,
                                    onInteract = { controlTouchCount++ },
                                )
                            }
                            AyanaSpectrumBar(playing = state.isPlaying, enabled = look.visualizer, height = 24.dp)
                        }
                    }
                } else {
                    // Landscape Desk Stand (overlap-free weighted stage)
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                        ) {
                            // Left: crisp square cover matching theme craft (never stretched)
                            Box(
                                modifier = Modifier.fillMaxHeight().aspectRatio(1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                DeskThemeCover(artworkUri = state.artworkUri, playing = state.isPlaying, style = style, size = null, modifier = Modifier.fillMaxSize())
                            }

                            // Right: title/artist -> weighted lyric stage -> transport strip
                            Column(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                AnimatedContent(
                                    targetState = state.mediaId to (state.title to state.artist),
                                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                                    label = "deskLandTrackMeta",
                                ) { (_, meta) ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            meta.first ?: stringResource(R.string.nothing_playing),
                                            color = PText,
                                            style = tight(20.sp, FontWeight.ExtraBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            meta.second.orEmpty(),
                                            color = PDim,
                                            style = tight(13.5.sp, FontWeight.Medium),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                DeskLyricCard(
                                    ui = ui,
                                    state = state,
                                    song = song,
                                    compact = false,
                                    showContext = false,
                                    cardShape = cardShape,
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                )

                                DeskTransportStrip(
                                    ui = ui,
                                    state = state,
                                    style = style,
                                    onInteract = { controlTouchCount++ },
                                )
                            }
                        }

                        // Slim full-width visualizer cleanly separated from controls
                        AyanaSpectrumBar(playing = state.isPlaying, enabled = look.visualizer, height = 22.dp)
                    }
                }
            }
        }
    }
}

/** Slim live progress hairline inside Portrait Desk Mode's track card so playback progress is always readable at a glance. */
@Composable
private fun DeskProgressHairline(ui: Ui, state: PlayerState) {
    var posMs by remember(state.mediaId) { mutableLongStateOf(ui.player.positionMs()) }
    LaunchedEffect(state.isPlaying, state.mediaId, state.durationMs) {
        while (true) {
            posMs = ui.player.positionMs()
            if (!state.isPlaying) break
            delay(450)
        }
    }
    val rawFraction = if (state.durationMs > 0L) (posMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val fraction by animateFloatAsState(rawFraction, tween(350), label = "deskProgBar")
    Box(
        Modifier
            .fillMaxWidth()
            .height(3.5.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(Ytm.npTrack),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceAtLeast(0.01f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(999.dp))
                .background(Ytm.accent),
        )
    }
}

/** Isolated 1-second clock composable so ticking never recomposes album cover or particles. */
@Composable
private fun DeskLiveClock(quality: String?, compact: Boolean, style: LookStyle) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L - (nowMs % 1000L) + 16L)
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    val clockFmt = remember(locale) { SimpleDateFormat("HH:mm", locale) }
    val dateFmt = remember(locale) { SimpleDateFormat("EEEE, d MMM", locale) }
    val numFont = ayanaNumericFont(style)
    val chipShape = ayanaChipShape(style)

    if (compact) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                clockFmt.format(Date(nowMs)),
                color = PText,
                style = TextStyle(fontFamily = numFont, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum"),
            )
            Column(Modifier.padding(bottom = 3.dp)) {
                Text(dateFmt.format(Date(nowMs)), color = PDim, style = tight(12.sp, FontWeight.SemiBold), maxLines = 1)
                if (quality != null) {
                    Text(quality, color = Ytm.accentText, style = tight(10.5.sp, FontWeight.Bold).copy(fontFamily = numFont), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                clockFmt.format(Date(nowMs)),
                color = PText,
                style = TextStyle(fontFamily = numFont, fontSize = 46.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum"),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    dateFmt.format(Date(nowMs)),
                    color = PDim,
                    style = tight(12.5.sp, FontWeight.SemiBold),
                    maxLines = 1,
                )
                if (quality != null) {
                    Text(
                        quality,
                        color = Ytm.accentText,
                        style = tight(10.5.sp, FontWeight.Bold).copy(fontFamily = numFont),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(chipShape)
                            .background(Ytm.accentSoft)
                            .border(1.dp, Ytm.line2, chipShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

/** Isolated lyric card polling playback position locally with contextual prev/next lines and smooth glide transitions. */
@Composable
private fun DeskLyricCard(
    ui: Ui,
    state: PlayerState,
    song: SongLyrics?,
    compact: Boolean,
    showContext: Boolean,
    cardShape: RoundedCornerShape,
    modifier: Modifier = Modifier,
) {
    val motion = LocalMotion.current
    var posMs by remember(state.mediaId) { mutableLongStateOf(ui.player.positionMs()) }
    LaunchedEffect(state.isPlaying, state.mediaId, song) {
        while (true) {
            posMs = ui.player.positionMs()
            if (!state.isPlaying) break
            delay(250)
        }
    }
    val ctx = remember(song, posMs / 250) { activeThreeLayerContext(song, posMs) }

    Box(
        modifier = modifier
            .ayanaSurface(shape = cardShape)
            .padding(horizontal = 18.dp, vertical = if (compact) 12.dp else 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = ctx,
            contentKey = { it?.lineIndex ?: -1 },
            transitionSpec = {
                if (motion.still) {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                } else {
                    (slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(240)))
                        .togetherWith(slideOutVertically(tween(170, easing = FastOutLinearInEasing)) { -it / 6 } + fadeOut(tween(160)))
                }
            },
            label = "deskLyricLine",
        ) { snap ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (snap != null) {
                    if (showContext && !snap.prevOriginal.isNullOrBlank()) {
                        Text(
                            snap.prevOriginal,
                            color = PDim.copy(alpha = 0.42f),
                            style = tight(12.5.sp, FontWeight.Medium),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Text(
                        snap.current.original,
                        color = PText,
                        style = tight(if (compact) 16.sp else if (showContext) 19.5.sp else 22.sp, FontWeight.ExtraBold),
                        lineHeight = 1.26.em,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    snap.current.romaji?.let { rom ->
                        Text(
                            rom,
                            color = Ytm.accentText,
                            style = tight(if (compact) 12.5.sp else 14.sp, FontWeight.SemiBold),
                            lineHeight = 1.26.em,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                    snap.current.translation?.let { tr ->
                        Text(
                            tr,
                            color = PDim,
                            style = tight(if (compact) 12.sp else 13.5.sp, FontWeight.Medium),
                            lineHeight = 1.3.em,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (showContext && !snap.nextOriginal.isNullOrBlank()) {
                        Text(
                            snap.nextOriginal,
                            color = PDim.copy(alpha = 0.42f),
                            style = tight(12.5.sp, FontWeight.Medium),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    Text(
                        "♪ ${state.title ?: stringResource(R.string.nothing_playing)}",
                        color = PDim,
                        style = tight(if (compact) 13.5.sp else 15.5.sp, FontWeight.Medium),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** Isolated transport strip + live time indicator for Desk Stand. */
@Composable
private fun DeskTransportStrip(
    ui: Ui,
    state: PlayerState,
    style: LookStyle,
    onInteract: () -> Unit,
) {
    var posMs by remember(state.mediaId) { mutableLongStateOf(ui.player.positionMs()) }
    LaunchedEffect(state.isPlaying, state.mediaId) {
        while (true) {
            posMs = ui.player.positionMs()
            if (!state.isPlaying) break
            delay(500)
        }
    }
    val numFont = ayanaNumericFont(style)
    val btnShape = if (style == LookStyle.Walkman) RoundedCornerShape(10.dp) else if (style == LookStyle.Shinkai) RoundedCornerShape(14.dp) else CircleShape

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(btnShape).background(Ytm.npChip).clickable { onInteract(); ui.player.previousSong() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.SkipBack, contentDescription = stringResource(R.string.previous), tint = PText, modifier = Modifier.size(20.dp))
        }
        Box(
            Modifier.size(48.dp).clip(btnShape).background(Ytm.accent).clickable { onInteract(); ui.player.togglePlayPause() },
            contentAlignment = Alignment.Center,
        ) {
            PlayPauseGlyph(state.playWhenReady, Ytm.onAccent, 22.dp, solid = true)
        }
        Box(
            Modifier.size(40.dp).clip(btnShape).background(Ytm.npChip).clickable { onInteract(); ui.player.next() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.SkipForward, contentDescription = stringResource(R.string.next), tint = PText, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.weight(1f))
        Text(
            "${formatTime(posMs)} / ${formatTime(state.durationMs)}",
            color = PDim,
            style = TextStyle(fontFamily = numFont, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
        )
    }
}

/** Theme-matched album cover for Desk Stand (spinning CD for Walkman, Obi for Yozora, clean frame for others). */
@Composable
private fun DeskThemeCover(
    artworkUri: String?,
    playing: Boolean,
    style: LookStyle,
    size: Dp?,
    modifier: Modifier = Modifier,
) {
    val look = LocalLook.current
    val frame = if (look.playerCover == PlayerCover.Circle) CoverFrameStyle.SpinningDisc else craftOf(style).coverFrame
    val walkman = frame == CoverFrameStyle.SpinningDisc
    val shape = when (frame) {
        CoverFrameStyle.SpinningDisc -> CircleShape
        CoverFrameStyle.TelemetryHud -> RoundedCornerShape(10.dp)
        CoverFrameStyle.WashiGallery -> RoundedCornerShape(20.dp)
        else -> RoundedCornerShape(16.dp)
    }
    val spinState = if (walkman && playing && !LocalMotion.current.still) {
        val inf = rememberInfiniteTransition(label = "deskCdSpin")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(18_000, easing = LinearEasing), RepeatMode.Restart),
            label = "deskCdDeg",
        )
    } else null

    val sizedMod = if (size != null) modifier.size(size) else modifier
    Box(
        modifier = sizedMod
            .graphicsLayer { rotationZ = spinState?.value ?: 0f }
            .clip(shape)
            .border(1.5.dp, if (frame == CoverFrameStyle.FrostedHalo || frame == CoverFrameStyle.TelemetryHud) Ytm.accent.copy(alpha = 0.55f) else Ytm.line2, shape)
            .background(Ytm.placeholder),
        contentAlignment = Alignment.Center,
    ) {
        MeltCover(artworkUri, animate = true, sizePx = 640, small = null, modifier = Modifier.fillMaxSize())
        if (walkman) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(Ytm.bg.copy(alpha = 0.92f)).border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape))
        } else if (frame == CoverFrameStyle.ObiVertical) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(if (size != null && size < 100.dp) 16.dp else 24.dp)
                    .background(Ytm.accent),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    kanjiVerticalFor(style),
                    color = Ytm.onAccent,
                    style = tight(if (size != null && size < 100.dp) 8.5.sp else 11.sp, FontWeight.ExtraBold),
                    textAlign = TextAlign.Center,
                    lineHeight = 1.2.em,
                )
            }
        }
    }
}

/** 8-point subtle ±3 dp pixel-shift ring cycled every 60s in Desk & Focus Mode for AMOLED burn-in safety. */
private val OLED_SHIFT_DP = listOf(
    0f to 0f,
    2f to 0f,
    3f to 2f,
    1f to 3f,
    -2f to 2f,
    -3f to 0f,
    -2f to -2f,
    1f to -3f,
)
