package io.github.grapedjuice.ytmrs.ui

import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Canvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.util.lerp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.AbsoluteAlignment
import io.github.grapedjuice.ytmrs.ui.ayana.CoverFrameStyle
import io.github.grapedjuice.ytmrs.ui.ayana.craftOf
import io.github.grapedjuice.ytmrs.ui.ayana.kanjiBadge
import io.github.grapedjuice.ytmrs.ui.np.FullCover
import kotlin.math.max
import kotlin.math.min
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import io.github.grapedjuice.ytmrs.player.PlayerController
import io.github.grapedjuice.ytmrs.player.PlayerState
import io.github.grapedjuice.ytmrs.player.QueueItem
import io.github.grapedjuice.ytmrs.player.QueueView
import io.github.grapedjuice.ytmrs.ui.np.PlayerGeometry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/** The longest the stage waits for a new full-screen cover's colors, ms. */
private const val FACE_WAIT = 700L

/** How long a moving cover's frame is held for the next one to come up, and how long the same one's coming up counts for nothing, ms. */
private const val HOLD_FOR = 3_000L
private const val HOLD_LEAST = 1_000L

/**
 * The sideways swipe of the big cover: a finger on the cover's place in Now Playing moves it
 * ([coverSwipe]), and the covers go by it ([CoverStage]). [first] is the cover it starts with.
 */
@Stable
internal class CoverSwipe(private val player: PlayerController, private val scope: CoroutineScope, first: String?) {
    /** How far the card in the middle has gone, in px. */
    val x = Animatable(0f)

    /** What the cover shows. It follows the song 90 ms after it changes (the ladder's first step), and melts over to it with [animateChange]. */
    var displayUrl by mutableStateOf(first)
    var animateChange by mutableStateOf(false)
    private var dir by mutableIntStateOf(0)

    /** The song that comes in from the edge; null when there is none on that side. */
    var peek by mutableStateOf<QueueItem?>(null)
        private set

    /** The full-screen cover while it is in use: it follows the finger one to one and has its own picture of the swipe. */
    var full by mutableStateOf<FullCover?>(null)

    /** The finger's height on the screen, px; not a number while no finger has been on a full-screen cover. */
    var finger by mutableFloatStateOf(Float.NaN)

    /** The side the finger has gone to: -1 to the left, for the next song, 1 to the right. */
    val side: Int get() = dir

    /** A landed swipe is on its way: the next one waits for it. */
    var busy by mutableStateOf(false)
        private set

    /** A full-screen cover's swipe landed without the pictures for its own one: the cover melts over there. */
    var bare by mutableStateOf(false)
        private set

    /** A press of Next or Previous is being shown as a swipe ([press]). */
    var pressing by mutableStateOf(false)
        private set

    private var played: Job? = null

    /**
     * The card in the middle keeps its key; on a landed swipe the incoming card takes the
     * middle's key, so it stays as it is (already loaded) and nothing flashes.
     */
    var mainKey by mutableIntStateOf(0)
        private set

    /** The finger has gone [raw] px since it touched, on a screen [w] wide. */
    fun drag(raw: Float, w: Float, queue: QueueView, motion: Motion) {
        // A finger takes over from a press.
        if (pressing) {
            played?.cancel()
            settle()
        }
        val sg = sign(raw).toInt()
        if (sg != 0 && sg != dir) {
            dir = sg
            peek = if (sg < 0) queue.next else queue.previous
        }
        val a = abs(raw)
        val pouring = full?.on == true
        val shown = when {
            peek == null -> raw * 0.3f
            pouring -> raw.coerceIn(-w, w)
            a <= w / 2 -> raw
            else -> sg * (w / 2 + (a - w / 2) * 0.55f)
        }
        scope.launch { if (pouring) x.snapTo(shown) else x.animateTo(shown, motion.spring(1800f, 0.85f, 0.5f)) }
    }

    /** The finger let go at [speed] px a second; past [flick] that is enough by itself. True when the swipe lands and the song changes. */
    fun release(speed: Float, flick: Float, w: Float, motion: Motion): Boolean {
        val at = x.targetValue
        val sg = sign(at)
        val target = peek
        val flicked = abs(speed) > flick && sign(speed) == sg
        if (target == null || sg == 0f || !(abs(at) > 0.209f * w || flicked)) {
            home(speed, motion)
            return false
        }
        busy = true
        val cover = full
        val pouring = cover?.on == true
        // Without both pictures there is nothing to pour: the cover melts over once it has landed. Settled here, once.
        bare = pouring && cover.canPour(displayUrl, target.artwork) != true
        scope.launch {
            if (pouring) {
                // Never past the end.
                x.updateBounds(-w, w)
                x.animateTo(sg * w, motion.spring(240f, 0.8f, 0.5f), speed)
                x.updateBounds(null, null)
            } else {
                x.animateTo(sg * w, motion.spring(240f, 0.66f, 0.5f), speed)
            }
            arrive(target)
            x.snapTo(0f)
            peek = null
            dir = 0
            bare = false
            busy = false
            if (sg < 0) player.next() else player.previousSong()
        }
        return true
    }

    /** [target] has landed. */
    private fun arrive(target: QueueItem) {
        // The incoming card is in the middle now: make it the main one.
        if (!bare) mainKey += 1
        animateChange = bare
        displayUrl = target.artwork
        if (!bare) full?.land(target.artwork)
    }

    /**
     * Next ([sg] -1) or Previous (1) was pressed with a full-screen cover: [target]'s cover comes in by itself, over
     * 500 ms, on a screen [w] wide. The song changes at once, elsewhere; only the picture takes its time. A press
     * while one is running lands that one and goes on from there.
     */
    fun press(target: QueueItem, sg: Int, w: Float, motion: Motion) {
        if (pressing) {
            played?.cancel()
            settle()
        }
        if (busy || peek != null || target.artwork == displayUrl || full?.canPour(displayUrl, target.artwork) != true) return
        pressing = true
        dir = sg
        peek = target
        finger = Float.NaN
        played = scope.launch {
            x.snapTo(0f)
            x.animateTo(sg * w, motion.moveTween(500, Easing { it * it * (3f - 2f * it) }))
            settle()
        }
    }

    /** Lands a press where it is. */
    private fun settle() {
        val target = peek ?: return
        arrive(target)
        peek = null
        dir = 0
        pressing = false
        scope.launch(start = CoroutineStart.UNDISPATCHED) { x.snapTo(0f) }
    }

    /** Back to the middle. */
    fun home(speed: Float, motion: Motion) {
        val damping = if (full?.on == true) 1f else 0.6f
        scope.launch {
            x.animateTo(0f, motion.spring(380f, damping, 0.5f), speed)
            if (!busy) {
                peek = null
                dir = 0
            }
        }
    }
}

/**
 * Takes the sideways swipe of the cover, on the place it has in Now Playing rather than on the cover
 * itself: that one is scaled, turned and moved, and would measure the finger by its own size.
 */
@Composable
internal fun Modifier.coverSwipe(ui: Ui, queue: QueueView, geo: PlayerGeometry, swipe: CoverSwipe): Modifier {
    // Read by the swipe without restarting it when the queue changes mid-drag.
    val queueNow by rememberUpdatedState(queue)
    val motion by rememberUpdatedState(LocalMotion.current)
    val haptics = LocalHapticFeedback.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val doubleTapSec by io.github.grapedjuice.ytmrs.player.YtmServices.get(context).playbackPrefs.doubleTapSeekSec.collectAsState()
    val seekSecNow by rememberUpdatedState(doubleTapSec)
    // A full-screen cover's swipe bulges where the finger is.
    var top by remember { mutableFloatStateOf(0f) }
    val followed = if (swipe.full == null) {
        this
    } else {
        onGloballyPositioned { top = it.positionInRoot().y }.pointerInput(swipe) {
            awaitPointerEventScope {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull() ?: continue
                    if (change.pressed) swipe.finger = top + change.position.y
                }
            }
        }
    }
    return followed.pointerInput(ui, geo, swipe) {
        var lastTapAt = 0L
        var lastTapSide = 0
        axisDrags(
            // Double-tap left (35%) or right (35%) of cover seeks backward/forward when enabled.
            onTapAt = { pos ->
                val sec = seekSecNow
                if (sec <= 0 || ui.np.value <= 0.97f || ui.lyr.value >= 0.05f || swipe.busy || size.width <= 0) return@axisDrags
                val rel = pos.x / size.width.toFloat()
                val side = when {
                    rel < 0.35f -> -1
                    rel > 0.65f -> 1
                    else -> 0
                }
                val now = android.os.SystemClock.elapsedRealtime()
                if (side != 0 && side == lastTapSide && now - lastTapAt <= 340L) {
                    val dur = ui.player.state.value.durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE
                    val target = (ui.player.positionMs() + side * sec * 1000L).coerceIn(0L, dur)
                    ui.player.seekTo(target)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    ui.toast(if (side > 0) "+${sec}s" else "-${sec}s")
                    lastTapAt = 0L
                    lastTapSide = 0
                } else {
                    lastTapAt = now
                    lastTapSide = side
                }
            },
            // Up and down is the whole player's.
            accept = { it == Axis.X && ui.np.value > 0.97f && !swipe.busy && ui.lyr.value < 0.05f },
            onDrag = { _, d -> swipe.drag(d.x, geo.screen.width.toFloat().coerceAtLeast(1f), queueNow, motion) },
            onEnd = { _, v ->
                if (swipe.release(v.x, 450.dp.toPx(), geo.screen.width.toFloat().coerceAtLeast(1f), motion)) {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                }
            },
            onCancel = { swipe.home(0f, motion) },
        )
    }
}

/**
 * The big cover, drawn above Now Playing so it can fly between the mini player's cover and its
 * place in Now Playing as [Ui.np] goes from 0 to 1, inside the shape the two are ([PlayerGeometry]).
 *
 * Open, it is the track-change stage: swiping it sideways ([swipe]) carries it along a shallow arc
 * (it dips 28·t², tilts 7°·t and shrinks by 6%·|t|, t in screen widths) while the next or
 * previous cover comes in from the edge on the same arc. Past 21% of the width or a
 * 450 dp/s flick it lands on a 240 / 0.66 spring and the song changes; otherwise it springs
 * home on 380 / 0.6. Any other song change melts the cover in place ([MeltCover]) 90 ms in.
 *
 * Paused, it rests at 88% of its size, over 500 ms; not with Reduce motion.
 *
 * While Now Playing is closed ([awake] false) it keeps the song's cover loaded and does nothing else.
 *
 * [clip] is the song's cover as a moving one, or null: it plays over the still cover while that is its
 * own and Now Playing is up ([CoverClip]).
 *
 * With a full-screen cover ([full]) the picture is a square that covers the art area, cut to the flying rect,
 * and it dissolves at its foot as it opens. It doesn't shrink while paused then, and a swipe is drawn over it
 * ([FullCoverLiquid]) instead of carrying it along the arc.
 */
@Composable
internal fun CoverStage(
    ui: Ui, state: PlayerState, queue: QueueView, geo: PlayerGeometry, swipe: CoverSwipe, awake: Boolean, clip: ShownClip? = null,
    full: FullCover? = null,
) {
    val motion = LocalMotion.current
    val density = LocalDensity.current
    val big = geo.bigCover
    if (big.width <= 0f) return

    // While a press is being shown the cover it goes from stays up.
    val fullNow by rememberUpdatedState(full)
    LaunchedEffect(state.artworkUri, swipe.pressing) {
        val url = state.artworkUri
        if (swipe.pressing || url == swipe.displayUrl) return@LaunchedEffect
        val open = ui.np.value > 0.97f
        if (open) delay(motion.fade(90).toLong())
        // A full-screen cover waits to know the new one's size, so a small one is never up full screen. The next song
        // change ends the wait.
        val cover = fullNow
        if (cover != null && url != null) withTimeoutOrNull(FACE_WAIT) { snapshotFlow { cover.ready[url] != null }.first { it } }
        swipe.animateChange = open
        swipe.displayUrl = url
    }

    // On the Lyrics screen the cover sits as a 44 thumbnail in the header, 6 past its first button, which is 40 wide.
    val lyr = ui.lyr
    val statusTopPx = with(density) { WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx() }
    val thumbStart = lyricsBarSide() + 40.dp + 6.dp
    val rtl = rightToLeft()
    val thumb = with(density) {
        val x = if (rtl) geo.screen.width - (thumbStart + 44.dp).toPx() else thumbStart.toPx()
        Rect(Offset(x, statusTopPx + 8.dp.toPx()), Size(44.dp.toPx(), 44.dp.toPx()))
    }

    // The previous and next covers, loaded at this size into the memory cache as the song
    // changes, so the card a swipe brings in has its art from its first frame.
    val context = LocalContext.current
    val stagePx = (full?.side ?: big.width).roundToInt()
    val fill = full != null
    val around = listOfNotNull(queue.previous?.artwork, queue.next?.artwork)
    val hidden = LocalHideCovers.current
    LaunchedEffect(around, stagePx, fill, hidden, awake) {
        if (hidden || !awake) return@LaunchedEffect
        val loader = SingletonImageLoader.get(context)
        for (url in around) {
            loader.enqueue(coverRequest(context, url, stagePx, fill).build())
        }
    }

    // The app has the moving cover's colors until that is gone or Now Playing is closed. The app being left for a
    // moment is neither, so they don't change back and forth for it. They go a little later than the cover: the app's
    // colors follow a new song 360 ms in, and would go back to the last still cover's until then.
    val coloring = clip?.takeIf { awake && !hidden }
    LaunchedEffect(coloring) {
        delay(motion.fade(500).toLong())
        ClipColors.frame?.clip?.let { if (it != coloring) ClipColors.drop(it) }
        fullNow?.let { cover -> if (cover.followed?.clip != coloring) cover.followed = null }
    }
    DisposableEffect(Unit) {
        onDispose {
            ClipColors.frame?.let { ClipColors.drop(it.clip) }
            fullNow?.followed = null
            fullNow?.holding = null
        }
    }
    // A held frame is for one cover on the open player, and goes with anything else.
    LaunchedEffect(awake, hidden, swipe.displayUrl) {
        fullNow?.let { cover -> if (!awake || hidden || cover.holding?.url != swipe.displayUrl) cover.holding = null }
    }
    val owner = LocalLifecycleOwner.current
    val moving by rememberUpdatedState(awake && !hidden)
    DisposableEffect(owner, swipe) {
        val observer = LifecycleEventObserver { _, event ->
            // Its frame is taken while there still is one.
            if (event == Lifecycle.Event.ON_STOP && moving) fullNow?.leave(swipe.displayUrl)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    // Read only as it is drawn.
    val rest = animateFloatAsState(if (state.playWhenReady || motion.still) 0f else 1f, motion.moveTween(500), label = "coverRest")

    Box(
        if (full == null) {
            Modifier
                .offset { IntOffset(big.left.roundToInt(), big.top.roundToInt()) }
                .size(with(density) { big.width.toDp() })
                .graphicsLayer {
                    alpha = ui.npFade.value
                    transformOrigin = TransformOrigin(0f, 0f)
                    val l = lyr.value.coerceIn(0f, 1f)
                    val at = geo.cover(l, thumb)
                    val s = at.width.coerceAtLeast(10f)
                    // Smaller while paused, around its middle: all of it here, none of it at the mini player or on the Lyrics screen.
                    val k = 1f - 0.12f * rest.value * ui.np.value * (1f - l)
                    val inset = s * (1f - k) / 2f
                    translationX = at.left - big.left + inset
                    translationY = at.top - big.top + inset
                    scaleX = s * k / big.width
                    scaleY = s * k / big.width
                }
        } else {
            // It is under Now Playing's parts here, and fades with them. The square may be wider than the screen.
            Modifier
                .wrapContentSize(AbsoluteAlignment.TopLeft, unbounded = true)
                .size(with(density) { full.side.toDp() })
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0f)
                    val l = lyr.value.coerceIn(0f, 1f)
                    val at = geo.cover(l, thumb)
                    // Smaller while paused only where the square cover stands in.
                    val k = 1f - 0.12f * rest.value * ui.np.value * (1f - l) * (1f - full.amount.value)
                    val scale = max(at.width, at.height).coerceAtLeast(10f) * k / full.side
                    translationX = at.center.x - full.side * scale / 2f
                    translationY = at.center.y - full.side * scale / 2f
                    scaleX = scale
                    scaleY = scale
                }
        },
    ) {
        val coverPx = stagePx
        val dpPx = density.density
        val w = geo.screen.width.toFloat().coerceAtLeast(1f)
        // The neighbor, one screen width away on the same arc (only while swiping), then the
        // card in the middle. Both come from one loop, so a key moves with its card: on a landed
        // swipe the neighbor's composition (and its loaded image) becomes the middle card's.
        val sx = swipe.x
        val n = swipe.peek
        val cards = buildList {
            if (n != null) add(Triple(swipe.mainKey + 1, n.artwork, true))
            add(Triple(swipe.mainKey, swipe.displayUrl, false))
        }
        for ((k, url, neighbor) in cards) {
            key(k) {
                ArcCard(
                    offset = if (neighbor) ({ sx.value - sign(sx.value) * w }) else ({ if (swipe.pressing) 0f else sx.value }), w = w, dpPx = dpPx, ui = ui, geo = geo,
                    thumb = thumb, big = big, full = full, neighbor = neighbor, playing = state.isPlaying && awake && !motion.still,
                ) {
                    MeltCover(
                        url, animate = !neighbor && swipe.animateChange, sizePx = coverPx, small = geo.smallCover,
                        modifier = Modifier.fillMaxSize(), fill = fill,
                    )
                    if (!neighbor && full != null) HeldFrame(ui, full, url)
                    if (!neighbor && awake) StageClip(ui, clip, url, state.isPlaying, full, swipe)
                }
            }
        }
    }
}

/**
 * The moving cover on the card in the middle, there only while the app is on the screen: leaving the composition is what
 * gives its decoder back. It holds still where the cover can't be seen, on the Lyrics screen with its controls gone.
 */
@Composable
private fun StageClip(ui: Ui, clip: ShownClip?, url: String?, playing: Boolean, full: FullCover?, swipe: CoverSwipe) {
    val stage by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    if (!stage.isAtLeast(Lifecycle.State.STARTED)) return
    val seen by remember(ui) { derivedStateOf { ui.lyr.value < 1f - UNSEEN || ui.lyricsBars.value > UNSEEN } }
    // Under the picture of a swipe it holds still.
    val swiped by remember(swipe, full) { derivedStateOf { full?.on == true && swipe.x.value != 0f } }
    val room = if (full == null) null else ({ shownRoom(ui, full) })
    if (full != null) LetGoOfHeld(full)
    CoverClip(clip, url, playing && seen && !swiped, Modifier.fillMaxSize(), room, full) {
        // The full-screen background takes new frames only while it is there to be seen.
        full != null && full.on && ui.np.value > 0.97f && ui.lyr.value < 0.05f
    }
}

/** How much of a full-screen cover's square shows: all of it in the mini player and on the Lyrics screen, the art area with Now Playing open. */
private fun shownRoom(ui: Ui, full: FullCover): Size {
    val t = full.amount.value * ui.np.value * (1f - ui.lyr.value).coerceIn(0f, 1f)
    return Size(lerp(full.side, full.art.width, t), lerp(full.side, full.art.height, t))
}

/** The frame held for the cover at [url], cut as the moving cover is, over the still one. */
@Composable
private fun HeldFrame(ui: Ui, full: FullCover, url: String?) {
    Canvas(Modifier.fillMaxSize()) {
        val held = full.holding?.takeIf { it.url == url } ?: return@Canvas
        val shows = shownRoom(ui, full)
        val ratio = held.picture.width.toFloat() / held.picture.height
        val wide = max(shows.width, shows.height * ratio)
        val high = wide / ratio
        clipRect {
            drawImage(
                held.picture.asImageBitmap(),
                dstOffset = IntOffset(((size.width - wide) / 2f).roundToInt(), ((size.height - high) / 2f).roundToInt()),
                dstSize = IntSize(wide.roundToInt(), high.roundToInt()),
                alpha = held.alpha.value,
            )
        }
    }
}

/**
 * Gives up a held frame once a moving cover is up over it, or after [HOLD_FOR] with none, when picture and background
 * go over to the still cover's together.
 */
@Composable
private fun LetGoOfHeld(full: FullCover) {
    val held = full.holding ?: return
    val motion = LocalMotion.current
    LaunchedEffect(held) {
        fun up() = full.faded?.takeIf { it.artwork == held.url }
        // The one it was taken from may be made once more before the next song's is known.
        val over = withTimeoutOrNull(HOLD_LEAST) { snapshotFlow { up() }.first { it != null && it != held.clip } }
            ?: withTimeoutOrNull(HOLD_FOR - HOLD_LEAST) { snapshotFlow { up() }.first { it != null } }
        if (over == null) {
            held.going = true
            held.alpha.animateTo(0f, motion.fadeTween(450))
        }
        if (full.holding === held) full.holding = null
    }
}

/**
 * One cover on the arc, [offset] px from the middle. Its corners go from the mini player's
 * 12 to 24 as it opens; its shadow comes in at the end of the way, as one
 * that changes in every frame of it costs a lot.
 */
@Composable
private fun ArcCard(
    offset: () -> Float,
    w: Float,
    dpPx: Float,
    ui: Ui,
    geo: PlayerGeometry,
    thumb: Rect,
    big: Rect,
    full: FullCover?,
    neighbor: Boolean,
    playing: Boolean = false,
    content: @Composable () -> Unit,
) {
    val p = ui.np
    val corners = Ytm.corners
    val look = LocalLook.current
    val style = LocalSpec.current.style
    val walkmanDisc = look.playerCover == PlayerCover.Circle && full == null
    val small = 12f * corners.thumb
    val open = 24f * corners.cover
    val onLyrics = 10f * corners.thumb
    val spinDeg = if (walkmanDisc && playing && !neighbor) {
        val inf = rememberInfiniteTransition(label = "walkmanDisc")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(18_000, easing = LinearEasing), RepeatMode.Restart),
            label = "discAngle",
        ).value
    } else {
        0f
    }
    val discAccent = Ytm.accent
    val discOnAccent = Ytm.onAccent
    val discBg = Ytm.bg
    val kanjiCols = remember(style) { io.github.grapedjuice.ytmrs.ui.ayana.kanjiVerticalFor(style).split('\n') }
    Box(
        Modifier.fillMaxSize().graphicsLayer {
            // A full-screen cover doesn't travel: the swipe's own picture is drawn over it.
            val still = full?.on == true
            val ox = if (still) 0f else offset()
            val t = arcT(ox, w)
            translationX = ox
            translationY = dip(ox, w, dpPx)
            val v = p.value.coerceIn(0f, 1f)
            val l = ui.lyr.value.coerceIn(0f, 1f)
            val discFactor = if (walkmanDisc) v * (1f - l) else 0f
            rotationZ = 7f * t + spinDeg * discFactor
            val s = 1f - 0.06f * abs(t)
            scaleX = s
            scaleY = s
            // The small cover on the Lyrics screen goes and comes with the controls it sits among.
            alpha = 1f - l * v * (1f - ui.lyricsBars.value)
            if (full == null) {
                val scale = geo.cover(l, thumb).width / big.width
                val baseRadius = lerp(small, lerp(open, onLyrics, l), v) * dpPx / scale.coerceAtLeast(0.05f)
                val radius = if (walkmanDisc) lerp(baseRadius, size.minDimension / 2f, discFactor) else baseRadius
                shape = RoundedCornerShape(radius)
                shadowElevation = 28f * dpPx * ((v - 0.9f) / 0.1f).coerceAtLeast(0f)
            } else {
                if (still && (neighbor || full.pouring)) alpha = 0f
                val at = geo.cover(l, thumb)
                val scale = (max(at.width, at.height) / full.side).coerceAtLeast(0.01f)
                val amount = full.amount.value
                val radius = lerp(small, lerp(open * (1f - amount * v), onLyrics, l), v) * dpPx / scale
                shape = Window(at.width / scale, at.height / scale, radius)
                shadowElevation = 28f * dpPx * ((v - 0.9f) / 0.1f).coerceAtLeast(0f) * (1f - amount * (1f - l))
            }
            clip = true
            ambientShadowColor = Color.Black
            spotShadowColor = Color.Black
        }.then(
            if (walkmanDisc) {
                Modifier.drawWithContent {
                    drawContent()
                    val f = p.value.coerceIn(0f, 1f) * (1f - ui.lyr.value.coerceIn(0f, 1f))
                    if (f > 0.45f) {
                        val a = ((f - 0.45f) / 0.55f).coerceIn(0f, 1f)
                        val r = size.minDimension / 2f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        // Subtle Hi-Fi CD metallic bevel and center spindle.
                        drawCircle(Color.White.copy(alpha = 0.28f * a), r - 2.dp.toPx(), c, style = Stroke(2.dp.toPx()))
                        drawCircle(discAccent.copy(alpha = 0.45f * a), r * 0.22f, c, style = Stroke(2.5.dp.toPx()))
                        drawCircle(discBg.copy(alpha = 0.94f * a), r * 0.14f, c)
                        drawCircle(Color.White.copy(alpha = 0.35f * a), r * 0.14f, c, style = Stroke(1.5.dp.toPx()))
                    }
                }
            } else if (style.isAyana && full == null) {
                Modifier.drawWithContent {
                    drawContent()
                    val f = p.value.coerceIn(0f, 1f) * (1f - ui.lyr.value.coerceIn(0f, 1f))
                    if (f > 0.45f) {
                        val a = ((f - 0.45f) / 0.55f).coerceIn(0f, 1f)
                        when (craftOf(style).coverFrame) {
                            CoverFrameStyle.FrostedHalo -> {
                                // Sakura Glass: luminous double frosted halo frame
                                val r = CornerRadius(24.dp.toPx() * corners.cover)
                                drawRoundRect(
                                    color = discAccent.copy(alpha = 0.24f * a),
                                    cornerRadius = r,
                                    style = Stroke(6.dp.toPx()),
                                )
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.58f * a),
                                    topLeft = Offset(1.5.dp.toPx(), 1.5.dp.toPx()),
                                    size = Size(size.width - 3.dp.toPx(), size.height - 3.dp.toPx()),
                                    cornerRadius = r,
                                    style = Stroke(1.5.dp.toPx()),
                                )
                            }

                            CoverFrameStyle.EditorialPoster -> {
                                // Aozora Blue: crisp summer editorial poster border + slim bottom-right badge
                                val r = CornerRadius(24.dp.toPx() * corners.cover)
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.40f * a),
                                    topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                                    size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                                    cornerRadius = r,
                                    style = Stroke(1.5.dp.toPx()),
                                )
                                val tagW = 68.dp.toPx()
                                val tagH = 22.dp.toPx()
                                val tagL = size.width - tagW - 10.dp.toPx()
                                val tagT = size.height - tagH - 10.dp.toPx()
                                drawRoundRect(
                                    color = discAccent.copy(alpha = 0.90f * a),
                                    topLeft = Offset(tagL, tagT),
                                    size = Size(tagW, tagH),
                                    cornerRadius = CornerRadius(999f),
                                )
                                drawIntoCanvas { canvas ->
                                    val tp = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                        color = discOnAccent.copy(alpha = 0.96f * a).toArgb()
                                        textAlign = android.graphics.Paint.Align.CENTER
                                        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                                        textSize = 9.5.dp.toPx()
                                    }
                                    canvas.nativeCanvas.drawText("${style.kanjiBadge} · BLUE", tagL + tagW / 2f, tagT + tagH * 0.68f, tp)
                                }
                            }

                            CoverFrameStyle.TelemetryHud -> {
                                // Shinkai Ocean: oceanic sonar HUD corner brackets & precision hairline ticks
                                val pad = 8.dp.toPx()
                                val arm = 18.dp.toPx()
                                val sw = 2.dp.toPx()
                                val c = discAccent.copy(alpha = 0.88f * a)
                                // Top-left
                                drawLine(c, Offset(pad, pad + arm), Offset(pad, pad), sw)
                                drawLine(c, Offset(pad, pad), Offset(pad + arm, pad), sw)
                                // Top-right
                                drawLine(c, Offset(size.width - pad - arm, pad), Offset(size.width - pad, pad), sw)
                                drawLine(c, Offset(size.width - pad, pad), Offset(size.width - pad, pad + arm), sw)
                                // Bottom-left
                                drawLine(c, Offset(pad, size.height - pad - arm), Offset(pad, size.height - pad), sw)
                                drawLine(c, Offset(pad, size.height - pad), Offset(pad + arm, size.height - pad), sw)
                                // Bottom-right
                                drawLine(c, Offset(size.width - pad - arm, size.height - pad), Offset(size.width - pad, size.height - pad), sw)
                                drawLine(c, Offset(size.width - pad, size.height - pad - arm), Offset(size.width - pad, size.height - pad), sw)
                                // Subtle bottom telemetry bar
                                val barW = size.width * 0.36f
                                drawLine(c.copy(alpha = 0.55f * a), Offset((size.width - barW) / 2f, size.height - pad), Offset((size.width + barW) / 2f, size.height - pad), 1.dp.toPx())
                            }

                            CoverFrameStyle.WashiGallery -> {
                                // Matcha Forest: calm Kyoto gallery mat double hairline frame
                                val rOuter = CornerRadius(24.dp.toPx() * corners.cover)
                                val inset = 7.dp.toPx()
                                drawRoundRect(
                                    color = discAccent.copy(alpha = 0.35f * a),
                                    cornerRadius = rOuter,
                                    style = Stroke(2.dp.toPx()),
                                )
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.45f * a),
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                                    cornerRadius = CornerRadius((24.dp.toPx() * corners.cover - inset).coerceAtLeast(4f)),
                                    style = Stroke(1.dp.toPx()),
                                )
                            }

                            else -> {
                                // Yozora Hi-Fi: Authentic Japanese CD Obi strip with crisp vertical Kanji & paper shadow
                                val obiW = 26.dp.toPx()
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            discAccent.copy(alpha = 0.96f * a),
                                            androidx.compose.ui.graphics.lerp(discAccent, discBg, 0.24f).copy(alpha = 0.96f * a),
                                        ),
                                    ),
                                    topLeft = Offset.Zero,
                                    size = Size(obiW, size.height),
                                )
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        listOf(Color.Black.copy(alpha = 0.34f * a), Color.Transparent),
                                        startX = obiW,
                                        endX = obiW + 6.dp.toPx(),
                                    ),
                                    topLeft = Offset(obiW, 0f),
                                    size = Size(6.dp.toPx(), size.height),
                                )
                                drawLine(
                                    color = Color.White.copy(alpha = 0.30f * a),
                                    start = Offset(obiW - 0.5.dp.toPx(), 0f),
                                    end = Offset(obiW - 0.5.dp.toPx(), size.height),
                                    strokeWidth = 1.dp.toPx(),
                                )
                                val cx = obiW / 2f
                                drawCircle(
                                    color = discOnAccent.copy(alpha = 0.85f * a),
                                    radius = 2.6.dp.toPx(),
                                    center = Offset(cx, size.height * 0.50f),
                                )
                                drawIntoCanvas { canvas ->
                                    val ink = discOnAccent.copy(alpha = 0.95f * a).toArgb()
                                    val tp = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                        color = ink
                                        textAlign = android.graphics.Paint.Align.CENTER
                                        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                                        textSize = 11.5.dp.toPx()
                                    }
                                    val topChars = listOf("再", "生", "中")
                                    val topStart = size.height * 0.16f
                                    val topStep = 16.dp.toPx()
                                    topChars.forEachIndexed { i, ch ->
                                        canvas.nativeCanvas.drawText(ch, cx, topStart + i * topStep, tp)
                                    }
                                    tp.textSize = 13.dp.toPx()
                                    val botStart = size.height * 0.64f
                                    val botStep = 18.dp.toPx()
                                    kanjiCols.forEachIndexed { i, ch ->
                                        canvas.nativeCanvas.drawText(ch, cx, botStart + i * botStep, tp)
                                    }
                                    tp.textSize = 7.5.dp.toPx()
                                    tp.alpha = (180 * a).toInt().coerceIn(0, 255)
                                    canvas.nativeCanvas.drawText("HI-FI", cx, size.height - 14.dp.toPx(), tp)
                                }
                            }
                        }
                    }
                }
            } else {
                Modifier
            },
        ).then(if (full != null) Modifier.dissolving(full, ui, geo, thumb, offset) else Modifier),
    ) {
        content()
    }
}

/** A rounded window [width] by [height] in the middle of the square: the part of the picture that shows. */
private class Window(private val width: Float, private val height: Float, private val radius: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val left = (size.width - width) / 2f
        val top = (size.height - height) / 2f
        val round = min(radius, min(width, height) / 2f).coerceAtLeast(0f)
        return Outline.Rounded(RoundRect(left, top, left + width, top + height, CornerRadius(round)))
    }
}

/**
 * The shades and the dissolve at the foot, on the part of the picture that shows, as far as the
 * full-screen cover is open. At the queue's end the picture gives way to the finger inside its window, as far as
 * it has width to spare.
 */
private fun Modifier.dissolving(full: FullCover, ui: Ui, geo: PlayerGeometry, thumb: Rect, offset: () -> Float): Modifier {
    fun amount() = full.amount.value * ui.np.value * (1f - ui.lyr.value).coerceIn(0f, 1f)
    // On its own layer, so that only what is drawn here is taken away, a moving cover too.
    return graphicsLayer { compositingStrategy = if (amount() > 0f) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
        .drawWithContent {
            val at = geo.cover(ui.lyr.value.coerceIn(0f, 1f), thumb)
            val scale = (max(at.width, at.height) / full.side).coerceAtLeast(0.01f)
            val width = at.width / scale
            val height = at.height / scale
            val spare = ((size.width - width) / 2f).coerceAtLeast(0f)
            val nudge = if (full.on && !full.pouring) (offset() / scale).coerceIn(-spare, spare) else 0f
            translate(left = nudge) { this@drawWithContent.drawContent() }
            val amount = amount()
            if (amount <= 0f) return@drawWithContent
            translate(top = (size.height - height) / 2f) {
                drawCoverEnds(height, full.shade, TOP_SHADE_HEIGHT.toPx() / scale, amount, full.foot)
            }
        }
}

/** Where a card [x] from the center sits on the swipe arc: -1.4 .. 1.4 screen widths. */
internal fun arcT(x: Float, w: Float): Float = (x / w).coerceIn(-1.4f, 1.4f)

internal fun dip(x: Float, w: Float, dpPx: Float): Float { val t = arcT(x, w); return 28f * dpPx * t * t }
