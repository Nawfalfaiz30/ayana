package io.github.grapedjuice.ytmrs.ui

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.edit
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.ui.ayana.SeekBarStyle
import io.github.grapedjuice.ytmrs.ui.ayana.ayanaSpec
import io.github.grapedjuice.ytmrs.ui.glass.glassSpec
import io.github.grapedjuice.ytmrs.ui.material.materialSpec
import io.github.grapedjuice.ytmrs.widget.Widgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Dark or light pages: as the phone is set, or one of them always. */
enum class LookMode { System, Light, Dark, Black }

/** How round everything is, times what the look says. */
enum class Rounding(val times: Float) { Square(0f), Small(0.5f), Standard(1f), Round(1.35f) }

/** How big text is, times the phone's own font size. */
enum class TextSize(val times: Float) { Small(0.9f), Standard(1f), Large(1.15f) }

/** What is behind the pages and Now Playing: the look's own ([kind] is null), or one picked in its place. */
enum class LookBackground(val kind: BackdropKind?) {
    Theme(null), Fade(BackdropKind.Fade), Cover(BackdropKind.Cover), Plain(BackdropKind.Plain), Drifting(BackdropKind.Lights);

    companion object {
        /** The one saved as [name]. "Lights" was the design's own background until the fade was, so who picked that has the fade now. */
        fun saved(name: String?): LookBackground = if (name == "Lights") Fade else entries.firstOrNull { it.name == name } ?: Theme
    }
}

/** How the cover is on Now Playing: a square, a spinning circular disc, or over the whole screen. */
enum class PlayerCover { Square, Full, Circle }

/** Where the accent comes from, when it isn't the look's own. */
sealed interface AccentChoice {
    data object Cover : AccentChoice
    data class Fixed(val rgb: Int) : AccentChoice
}

/** Everything Settings › Theme and Appearance set. As it is here, the app looks as designed. */
data class Look(
    /** Not for [LookStyle.Aeri], which is always black. */
    val mode: LookMode = LookMode.Dark,
    val style: LookStyle = LookStyle.Yozora,
    /** Null is the look's own: the wallpaper's for Material You, signature palette for Ayana looks, cover's for Aeri/Glass. */
    val accent: AccentChoice? = null,
    val rounding: Rounding = Rounding.Standard,
    val text: TextSize = TextSize.Standard,
    val background: LookBackground = LookBackground.Theme,
    /** "Theme motion": the blurred cover flows while music plays. Off until it is picked. */
    val moves: Boolean = false,
    val dimBright: Boolean = false,
    val hideCovers: Boolean = false,
    /** Off until it is picked: finding a cover's clip sends the song's title, artist and album to Apple Music. */
    val animatedCovers: Boolean = false,
    /** Clips are only looked for and loaded on Wi-Fi. */
    val clipsOnWifi: Boolean = true,
    val playerCover: PlayerCover = PlayerCover.Square,
    /** Minimalist 24-band real-time audio spectrum visualizer in Now Playing and Desk Stand. */
    val visualizer: Boolean = true,
    /** Optional subtle Ayana character emblem accent in Sakura Glass headers. */
    val sakuraCharacter: Boolean = false,
    /** Keep the screen awake while horizontal Desk Stand ambient mode is open. */
    val deskStandKeepOn: Boolean = true,
    /** Subtle theme-matched ambient particles behind Now Playing and Desk Stand (auto-pauses when paused). */
    val ambientParticles: Boolean = true,
    /** Seekbar visual style in Now Playing; [SeekBarStyle.Auto] follows the active theme's curated rail. */
    val seekBarStyle: SeekBarStyle = SeekBarStyle.Auto,
)

/** The accents to pick from when it is one color everywhere. */
val FixedAccents = listOf(0xFF3048, 0xFFB347, 0x3FD49A, 0x4FA8FF, 0x9B6BFF, 0xFF5C8A)

/** The saved [Look], and the changes to it. */
class LookPrefs(context: Context) {
    private val app = context.applicationContext
    private val disk = Dispatchers.IO.limitedParallelism(1)
    private val scope = CoroutineScope(SupervisorJob() + disk)
    private val prefs by lazy { app.getSharedPreferences("look", Context.MODE_PRIVATE) }

    // A cache and no setting: a file of its own, which stays out of backups.
    private val last by lazy { app.getSharedPreferences("last_cover", Context.MODE_PRIVATE) }

    /** The cover that played last and its colors, read with the look: for the frames before the player answers. */
    @Volatile
    internal var lastCover: LastCover? = null
        private set

    private val _look = MutableStateFlow<Look?>(null)

    /** How the app looks, or null until it is read: a few ms, in which nothing is drawn. */
    val look: StateFlow<Look?> = _look.asStateFlow()

    init {
        scope.launch {
            // Whatever is saved, or a restored backup put there, the app opens.
            lastCover = LastCover.decode(try { last.getString(LAST, null) } catch (_: ClassCastException) { null })?.also { coverColors.pin(it) }
            val look = try { read() } catch (_: ClassCastException) { Look() }
            // So that a full-screen cover has its colors in the first frame.
            if (look.playerCover == PlayerCover.Full) CoverEdgeCache.restore(app)
            publish(look)
        }
    }

    private fun read(): Look {
        // Saved before the app had its three looks (or in a backup from then): Aeri as it is, without the accent and background picked for a theme.
        val style = prefs.getString(STYLE, null)
        return Look(
            mode = pick(MODE, LookMode.entries) ?: LookMode.Dark,
            style = LookStyle.of(style),
            accent = when (val a = prefs.getString(ACCENT, null).takeIf { style != null }) {
                null -> null
                COVER -> AccentChoice.Cover
                else -> rgbOf(a)?.let { AccentChoice.Fixed(it) }
            },
            rounding = pick(ROUNDING, Rounding.entries) ?: Rounding.Standard,
            text = pick(TEXT, TextSize.entries) ?: TextSize.Standard,
            background = LookBackground.saved(prefs.getString(BACKGROUND, null).takeIf { style != null }),
            moves = prefs.getBoolean(MOVES, false),
            dimBright = prefs.getBoolean(DIM_BRIGHT, false),
            hideCovers = prefs.getBoolean(HIDE_COVERS, false),
            animatedCovers = prefs.getBoolean(ANIMATED_COVERS, false),
            clipsOnWifi = prefs.getBoolean(CLIPS_ON_WIFI, true),
            playerCover = pick(PLAYER_COVER, PlayerCover.entries)
                ?: if (LookStyle.of(style) == LookStyle.Walkman) PlayerCover.Circle else PlayerCover.Square,
            visualizer = prefs.getBoolean(VISUALIZER, true),
            sakuraCharacter = prefs.getBoolean(SAKURA_CHARACTER, false),
            deskStandKeepOn = prefs.getBoolean(DESK_KEEP_ON, true),
            ambientParticles = prefs.getBoolean(AMBIENT_PARTICLES, true),
            seekBarStyle = SeekBarStyle.fromKey(prefs.getString(SEEK_BAR_STYLE, null)),
        )
    }

    /** Keeps the playing cover's colors for the next start. */
    internal fun keepCover(cover: LastCover) {
        if (cover == lastCover) return
        lastCover = cover
        coverColors.pin(cover)
        scope.launch { last.edit { putString(LAST, cover.encode()) } }
    }

    fun setMode(mode: LookMode) = change { it.copy(mode = mode) }

    /** Puts [style] to use with its own accent and background; Walkman defaults to spinning circular disc cover. */
    fun use(style: LookStyle) = change { cur ->
        val nextCover = when {
            style == LookStyle.Walkman -> PlayerCover.Circle
            cur.style == LookStyle.Walkman && cur.playerCover == PlayerCover.Circle -> PlayerCover.Square
            else -> cur.playerCover
        }
        cur.copy(style = style, accent = null, background = LookBackground.Theme, playerCover = nextCover)
    }

    fun setAccent(accent: AccentChoice?) = change { it.copy(accent = accent) }

    fun setRounding(rounding: Rounding) = change { it.copy(rounding = rounding) }

    fun setText(size: TextSize) = change { it.copy(text = size) }

    fun setBackground(background: LookBackground) = change { it.copy(background = background) }

    fun setMoves(on: Boolean) = change { it.copy(moves = on) }

    fun setDimBright(on: Boolean) = change { it.copy(dimBright = on) }

    fun setHideCovers(on: Boolean) = change { it.copy(hideCovers = on) }

    fun setAnimatedCovers(on: Boolean) = change { it.copy(animatedCovers = on) }

    fun setClipsOnWifi(on: Boolean) = change { it.copy(clipsOnWifi = on) }

    fun setPlayerCover(cover: PlayerCover) = change { it.copy(playerCover = cover) }

    fun setVisualizer(on: Boolean) = change { it.copy(visualizer = on) }

    fun setSakuraCharacter(on: Boolean) = change { it.copy(sakuraCharacter = on) }

    fun setDeskStandKeepOn(on: Boolean) = change { it.copy(deskStandKeepOn = on) }

    fun setAmbientParticles(on: Boolean) = change { it.copy(ambientParticles = on) }

    fun setSeekBarStyle(style: SeekBarStyle) = change { it.copy(seekBarStyle = style) }

    fun applyLook(next: Look) = change { next }

    private fun change(to: (Look) -> Look) {
        val before = _look.value ?: return
        val next = to(before)
        publish(next)
        scope.launch {
            save(next)
            // The home screen widgets have the wallpaper's colors in Material You.
            if (next.style != before.style) withContext(Dispatchers.Main) { Widgets.refresh(app) }
        }
    }

    private fun publish(look: Look) {
        uiFont = fontOf(look.style)
        _look.value = look
    }

    private fun save(look: Look) = prefs.edit {
        putString(MODE, look.mode.name)
        putString(STYLE, look.style.id)
        when (val a = look.accent) {
            null -> remove(ACCENT)
            AccentChoice.Cover -> putString(ACCENT, COVER)
            is AccentChoice.Fixed -> putString(ACCENT, hex(a.rgb))
        }
        putString(ROUNDING, look.rounding.name)
        putString(TEXT, look.text.name)
        putString(BACKGROUND, look.background.name)
        putBoolean(MOVES, look.moves)
        putBoolean(DIM_BRIGHT, look.dimBright)
        putBoolean(HIDE_COVERS, look.hideCovers)
        putBoolean(ANIMATED_COVERS, look.animatedCovers)
        putBoolean(CLIPS_ON_WIFI, look.clipsOnWifi)
        putString(PLAYER_COVER, look.playerCover.name)
        putBoolean(VISUALIZER, look.visualizer)
        putBoolean(SAKURA_CHARACTER, look.sakuraCharacter)
        putBoolean(DESK_KEEP_ON, look.deskStandKeepOn)
        putBoolean(AMBIENT_PARTICLES, look.ambientParticles)
        putString(SEEK_BAR_STYLE, look.seekBarStyle.key)
    }

    private fun <E : Enum<E>> pick(key: String, all: List<E>): E? = prefs.getString(key, null)?.let { name -> all.firstOrNull { it.name == name } }

    private companion object {
        const val LAST = "cover"
        const val MODE = "mode"
        const val STYLE = "style"
        const val ACCENT = "accent"
        const val COVER = "cover"
        const val ROUNDING = "rounding"
        const val TEXT = "text"
        const val BACKGROUND = "background"
        const val MOVES = "theme_motion"
        const val DIM_BRIGHT = "dim_bright"
        const val HIDE_COVERS = "hide_covers"
        const val ANIMATED_COVERS = "animated_covers"
        const val CLIPS_ON_WIFI = "animated_covers_wifi"
        const val PLAYER_COVER = "player_cover"
        const val VISUALIZER = "ayana_visualizer"
        const val SAKURA_CHARACTER = "ayana_sakura_character"
        const val DESK_KEEP_ON = "ayana_desk_keep_on"
        const val AMBIENT_PARTICLES = "ayana_ambient_particles"
        const val SEEK_BAR_STYLE = "ayana_seekbar_style"
    }
}

/** The look that is picked, for what is drawn outside the app. Reads the disk the first time. */
internal fun savedStyle(context: Context): LookStyle = LookStyle.of(
    try { context.applicationContext.getSharedPreferences("look", Context.MODE_PRIVATE).getString("style", null) } catch (_: ClassCastException) { null },
)

/** The light/dark mode that is picked, for widgets and external surfaces. */
internal fun savedMode(context: Context): LookMode {
    val raw = try { context.applicationContext.getSharedPreferences("look", Context.MODE_PRIVATE).getString("mode", null) } catch (_: ClassCastException) { null }
    return LookMode.entries.firstOrNull { it.name == raw } ?: LookMode.Dark
}

/** "#rrggbb". */
internal fun hex(rgb: Int): String = "#%06x".format(java.util.Locale.ROOT, rgb and 0xFFFFFF)

/** "#rrggbb" as 0xRRGGBB; null for anything else. */
internal fun rgbOf(hex: String): Int? =
    if (hex.length == 7 && hex[0] == '#' && hex.drop(1).all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) hex.drop(1).toInt(16) else null

internal fun opaque(rgb: Int): Color = Color(rgb or (0xFF shl 24))

/** What the app draws with for [look], on a phone that is dark by itself or not ([systemDark]). */
internal fun specOf(look: Look, systemDark: Boolean): ThemeSpec {
    // Aeri is always black, whatever was picked for the other two.
    val tone = if (look.style == LookStyle.Aeri) Tone.Black else when (look.mode) {
        LookMode.System -> if (systemDark) Tone.Dark else Tone.Light
        LookMode.Light -> Tone.Light
        LookMode.Dark -> Tone.Dark
        LookMode.Black -> Tone.Black
    }
    val own = when (look.style) {
        LookStyle.Aozora, LookStyle.Shinkai, LookStyle.Matcha, LookStyle.Yozora, LookStyle.Sakura, LookStyle.Walkman -> ayanaSpec(look.style, tone)
        LookStyle.Aeri -> aeriSpec
        LookStyle.Material -> materialSpec(look, tone)
        LookStyle.Glass -> glassSpec(look, tone)
    }
    return own.copy(
        style = look.style,
        tone = tone,
        accent = when (val a = look.accent) {
            null -> own.accent
            AccentChoice.Cover -> null
            is AccentChoice.Fixed -> opaque(a.rgb)
        },
        corners = own.corners * look.rounding.times,
        pages = look.background.kind ?: own.pages,
        player = look.background.kind ?: own.player,
        moves = look.moves,
        dimBright = look.dimBright,
    )
}

/** The Aeri look: pure black pages, the accent from the playing cover, and only Now Playing with a little of it behind. */
private val aeriSpec = ThemeSpec(
    style = LookStyle.Aeri,
    tone = Tone.Black,
    accent = null,
    // A card's corners are 12 dp, a small cover's 7.5, a box's and a sheet's 21, a bar's 18.
    corners = Corners(card = 0.6f, cover = 1f, thumb = 0.625f, panel = 0.875f, sheet = 0.75f, bar = 0.75f, button = 1f),
    pages = BackdropKind.Accent,
    player = BackdropKind.Accent,
    // For when the blurred cover is picked: dark behind Now Playing. The black pages never show it.
    pagesCover = CoverLook(warp = 0f, level = 0.5f),
    playerCover = CoverLook(level = 0.25f),
)

private val GoogleSansFlex by lazy {
    FontFamily(
        Font(R.font.google_sans_flex_regular, FontWeight.Normal), Font(R.font.google_sans_flex_medium, FontWeight.Medium),
        Font(R.font.google_sans_flex_semibold, FontWeight.SemiBold), Font(R.font.google_sans_flex_bold, FontWeight.Bold),
    )
}

/** The type of a look: Google Sans Flex for Ayana themes and Material You, system default for classic/glass. */
private fun fontOf(style: LookStyle): FontFamily? = if (style == LookStyle.Material || style.isAyana) GoogleSansFlex else null
