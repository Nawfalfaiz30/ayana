package io.github.grapedjuice.ytmrs.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import io.github.grapedjuice.ytmrs.MainActivity
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.player.AppLog
import io.github.grapedjuice.ytmrs.player.PlayingNow
import io.github.grapedjuice.ytmrs.player.PlayingNowStore
import io.github.grapedjuice.ytmrs.ui.LookMode
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.ayana.kanjiVerticalFor
import io.github.grapedjuice.ytmrs.ui.savedMode
import io.github.grapedjuice.ytmrs.ui.savedStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.grapedjuice.ytmrs.player.R as PlayerR

/**
 * The home screen widgets: the song with its cover, tinted from it, and the buttons to control
 * it. The two kinds are one widget that starts out in two sizes ([WidgetLook]). The launcher
 * keeps both by class name.
 */
abstract class MusicWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = redraw(context)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle?) = redraw(context)

    /** Draws while the broadcast is held open, so the process is not ended half way. */
    private fun redraw(context: Context) {
        val pending = goAsync()
        Widgets.refresh(context).invokeOnCompletion { pending.finish() }
    }
}

/** 4 x 1: cover, title and artist, Play and Next, and how far the song is. */
class StripWidget : MusicWidget()

/** 4 x 2: a larger cover with the title, artist and album, and Like, Previous, Play and Next. */
class CardWidget : MusicWidget()

/** 2 x 2: only the cover, with Play in its corner. */
class CoverWidget : MusicWidget()

/** 4 x 1: only the buttons, Like, Previous, Play and Next. */
class ControlsWidget : MusicWidget()

/** Draws the widgets on the home screen, and follows the song for them while it plays. */
internal object Widgets {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var drawing: Job? = null
    private var following: Job? = null

    /** Whether the launcher's list was last given previews in the wallpaper's colors; null until this process has seen to them. */
    @Volatile private var previewed: Boolean? = null

    /**
     * Draws every widget there is with what plays now. Called on the main thread whenever that
     * changes; with no widget on the home screen it costs little more than one question to the system. The job
     * is done once they are drawn.
     */
    fun refresh(context: Context): Job {
        val app = context.applicationContext
        // Only the last of several changes needs drawing.
        drawing?.cancel()
        following?.cancel()
        val job = scope.launch {
            val widgets = placed(app)
            val extras = placedExtras(app)
            if (widgets.isNotEmpty() || extras.isNotEmpty()) draw(app, widgets, extras)
            preview(app)
        }
        drawing = job
        following = scope.launch {
            job.join()
            follow(app, placed(app))
        }
        return job
    }

    private fun placed(context: Context): List<Pair<Int, Boolean>> {
        val manager = AppWidgetManager.getInstance(context) ?: return emptyList()
        return listOf(StripWidget::class.java to false, CardWidget::class.java to true)
            .flatMap { (kind, card) -> manager.getAppWidgetIds(ComponentName(context, kind)).map { it to card } }
    }

    /** The cover and controls widgets on the home screen, each with whether it is the cover one. */
    private fun placedExtras(context: Context): List<Pair<Int, Boolean>> {
        val manager = AppWidgetManager.getInstance(context) ?: return emptyList()
        return listOf(CoverWidget::class.java to true, ControlsWidget::class.java to false)
            .flatMap { (kind, cover) -> manager.getAppWidgetIds(ComponentName(context, kind)).map { it to cover } }
    }

    /** Draws [widgets] (each with whether it was picked as the card) and [extras]: at once, then again when the cover had to be loaded. */
    private suspend fun draw(context: Context, widgets: List<Pair<Int, Boolean>>, extras: List<Pair<Int, Boolean>>) {
        val store = PlayingNowStore.get(context)
        val now = store.read()
        val url = now?.cover
        val ready = WidgetArts.ready(url)
        // The new song's words show at once; the cover before it stays until its own is there.
        val first = ready ?: WidgetArts.meanwhile(url)
        push(context, widgets, now, first)
        pushExtras(context, extras, now, first)
        if (url == null || ready != null) return
        val art = WidgetArts.load(context, url)
        push(context, widgets, store.now.value ?: now, art)
        pushExtras(context, extras, store.now.value ?: now, art)
    }

    private fun pushExtras(context: Context, extras: List<Pair<Int, Boolean>>, now: PlayingNow?, art: WidgetArt?) {
        if (extras.isEmpty()) return
        val manager = AppWidgetManager.getInstance(context) ?: return
        val style = savedStyle(context)
        val material = material(context)
        for ((id, cover) in extras) manager.updateAppWidget(id, if (now == null) empty(context, material) else extraViews(context, now, art, cover, material, style))
    }

    /** The cover widget (its cover and Play) or the controls widget (its four buttons), in the same colors as the others. */
    private fun extraViews(context: Context, now: PlayingNow, art: WidgetArt?, cover: Boolean, material: Boolean, style: LookStyle): RemoteViews {
        val colors = art?.colors ?: WidgetColors.plain
        val v = RemoteViews(context.packageName, if (cover) R.layout.widget_cover else R.layout.widget_controls)
        val ayanaTheme = if (!material && style.isAyana) ayanaWidgetPalette(context, style) else null
        val wall = material && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val bgTint = ayanaTheme?.bg ?: if (style.usesGlass) colors.calm else colors.back
        val accentTint = ayanaTheme?.accent ?: colors.accent
        val onAccentTint = ayanaTheme?.onAccent ?: colors.onAccent
        val fgTint = ayanaTheme?.text ?: Color.WHITE

        v.setOnClickPendingIntent(android.R.id.background, open(context))
        v.setImageViewResource(R.id.widget_play_icon, if (now.playing) R.drawable.widget_pause else R.drawable.widget_play)
        v.setContentDescription(R.id.widget_play, context.getString(if (now.playing) R.string.pause else R.string.play))
        v.setOnClickPendingIntent(R.id.widget_play, WidgetCommands.press(context, WidgetCommand.Toggle))
        if (wall) {
            v.setColor(R.id.widget_play_back, "setColorFilter", R.color.widget_material_accent)
            v.setColor(R.id.widget_play_icon, "setColorFilter", R.color.widget_material_on_accent)
        } else {
            v.setInt(R.id.widget_play_back, "setColorFilter", accentTint)
            v.setInt(R.id.widget_play_icon, "setColorFilter", onAccentTint)
        }

        if (cover) {
            if (art != null) v.setImageViewBitmap(R.id.widget_cover, art.card) else v.setImageViewResource(R.id.widget_cover, R.drawable.widget_no_cover)
            return v
        }

        if (wall) {
            v.setInt(android.R.id.background, "setBackgroundResource", R.drawable.widget_shape_material)
            v.setViewVisibility(R.id.widget_back, View.GONE)
            for (icon in intArrayOf(R.id.widget_previous_icon, R.id.widget_next_icon)) v.setColor(icon, "setColorFilter", R.color.widget_material_text)
        } else {
            v.setInt(R.id.widget_back, "setColorFilter", bgTint)
            for (icon in intArrayOf(R.id.widget_previous_icon, R.id.widget_next_icon)) v.setInt(icon, "setColorFilter", fgTint)
        }
        v.setInt(R.id.widget_next_icon, "setImageAlpha", if (now.hasNext) 255 else 90)
        v.setContentDescription(R.id.widget_previous, context.getString(R.string.previous))
        v.setOnClickPendingIntent(R.id.widget_previous, WidgetCommands.press(context, WidgetCommand.Previous))
        v.setContentDescription(R.id.widget_next, context.getString(R.string.next))
        v.setOnClickPendingIntent(R.id.widget_next, WidgetCommands.press(context, WidgetCommand.Next))
        v.setImageViewResource(R.id.widget_like_icon, if (now.liked) PlayerR.drawable.ic_ctl_like_on else PlayerR.drawable.ic_ctl_like)
        val likeColor = if (now.liked) accentTint else fgTint
        if (wall) v.setColor(R.id.widget_like_icon, "setColorFilter", if (now.liked) R.color.widget_material_accent else R.color.widget_material_text) else v.setInt(R.id.widget_like_icon, "setColorFilter", likeColor)
        v.setContentDescription(R.id.widget_like, context.getString(if (now.liked) PlayerR.string.ctl_unlike else PlayerR.string.ctl_like))
        v.setOnClickPendingIntent(R.id.widget_like, WidgetCommands.press(context, if (now.liked) WidgetCommand.Unlike else WidgetCommand.Like))
        return v
    }

    private fun push(context: Context, widgets: List<Pair<Int, Boolean>>, now: PlayingNow?, art: WidgetArt?) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val style = savedStyle(context)
        val material = material(context)
        val glass = style.usesGlass
        for ((id, card) in widgets) manager.updateAppWidget(id, if (now == null) empty(context, material) else views(context, now, art, look(context, manager, id, card), material, glass, style))
    }

    /** Whether the widgets have the wallpaper's colors instead of the cover's: in the Material You look, from Android 12 on. */
    private fun material(context: Context): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && savedStyle(context) == LookStyle.Material

    private fun strip(material: Boolean): Int = if (material) R.layout.widget_strip_material else R.layout.widget_strip

    private fun card(material: Boolean): Int = if (material) R.layout.widget_card_material else R.layout.widget_card

    /**
     * The previews in the launcher's list of widgets, on Android 15 and later: in the wallpaper's
     * colors in the Material You look, else as the layouts are. Once per process and look, as the
     * system only takes a few an hour; one it does not take leaves the preview before it.
     */
    private fun preview(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val material = material(context)
        if (previewed == material) return
        previewed = material
        val manager = AppWidgetManager.getInstance(context) ?: return
        for ((kind, large) in listOf(StripWidget::class.java to false, CardWidget::class.java to true)) {
            val name = ComponentName(context, kind)
            try {
                if (material) {
                    val sample = RemoteViews(context.packageName, if (large) card(true) else strip(true))
                    wallpaper(sample, WidgetLook(card = large, like = large, next = true), cover = false, liked = false)
                    manager.setWidgetPreview(name, AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN, sample)
                } else {
                    manager.removeWidgetPreview(name, AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN)
                }
            } catch (e: RuntimeException) {
                // Only a picture in a list: a phone that will not have it keeps the one before.
                AppLog.w("aeri", "no widget preview: ${e.javaClass.simpleName}")
            }
        }
    }

    /** The look for the size the launcher gives the widget in the way the phone is held now. */
    private fun look(context: Context, manager: AppWidgetManager, id: Int, card: Boolean): WidgetLook {
        val options = manager.getAppWidgetOptions(id)
        val wide = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        return WidgetLook.of(
            options.getInt(if (wide) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),
            options.getInt(if (wide) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT),
            card,
            context.resources.configuration.fontScale,
        )
    }

    /** Nothing has played yet: the app's name, and a tap opens it. */
    private fun empty(context: Context, material: Boolean): RemoteViews =
        RemoteViews(context.packageName, if (material) R.layout.widget_empty_material else R.layout.widget_empty).apply {
            setOnClickPendingIntent(android.R.id.background, open(context))
            // Said from here: the launcher would take the layout's words in the phone's language,
            // not the app's own.
            setTextViewText(R.id.widget_title, context.getString(R.string.widget_nothing))
            setTextViewText(R.id.widget_artist, context.getString(R.string.widget_nothing_detail))
            if (material && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) wallpaperBase(this, cover = false)
        }

    /** The parts every widget has in the wallpaper's colors. The launcher looks them up itself, so they follow the wallpaper and the phone's dark theme. */
    @RequiresApi(Build.VERSION_CODES.S)
    private fun wallpaperBase(v: RemoteViews, cover: Boolean) {
        v.setInt(android.R.id.background, "setBackgroundResource", R.drawable.widget_shape_material)
        v.setColor(R.id.widget_title, "setTextColor", R.color.widget_material_text)
        v.setColor(R.id.widget_artist, "setTextColor", R.color.widget_material_text)
        // The note in a cover's place is white by itself; a cover keeps its colors.
        if (cover) v.setInt(R.id.widget_cover, "setColorFilter", Color.TRANSPARENT) else v.setColor(R.id.widget_cover, "setColorFilter", R.color.widget_material_text)
    }

    /** Puts the wallpaper's colors over the cover's on a widget with a song. */
    @RequiresApi(Build.VERSION_CODES.S)
    private fun wallpaper(v: RemoteViews, look: WidgetLook, cover: Boolean, liked: Boolean) {
        wallpaperBase(v, cover)
        v.setViewVisibility(R.id.widget_back, View.GONE)
        v.setViewVisibility(R.id.widget_shade, View.GONE)
        v.setColor(R.id.widget_play_back, "setColorFilter", R.color.widget_material_accent)
        v.setColor(R.id.widget_play_icon, "setColorFilter", R.color.widget_material_on_accent)
        v.setColor(R.id.widget_next_icon, "setColorFilter", R.color.widget_material_text)
        if (look.card) {
            v.setColor(R.id.widget_album, "setTextColor", R.color.widget_material_text)
            v.setColor(R.id.widget_previous_icon, "setColorFilter", R.color.widget_material_text)
            v.setColor(R.id.widget_like_icon, "setColorFilter", if (liked) R.color.widget_material_accent else R.color.widget_material_text)
        } else {
            v.setInt(R.id.widget_track, "setBackgroundResource", R.drawable.widget_track_material)
            v.setColor(R.id.widget_progress, "setColorFilter", R.color.widget_material_accent)
        }
    }

    private fun views(context: Context, now: PlayingNow, art: WidgetArt?, look: WidgetLook, material: Boolean, glass: Boolean, style: LookStyle): RemoteViews {
        val colors = art?.colors ?: WidgetColors.plain
        val v = RemoteViews(context.packageName, if (look.card) card(material) else strip(material))
        val ayanaTheme = if (!material && style.isAyana) ayanaWidgetPalette(context, style) else null
        val bgTint = ayanaTheme?.bg ?: if (glass) colors.calm else colors.back
        val accentTint = ayanaTheme?.accent ?: colors.accent
        val onAccentTint = ayanaTheme?.onAccent ?: colors.onAccent
        val fgTint = ayanaTheme?.text ?: Color.WHITE
        val dimTint = ayanaTheme?.dim ?: Color.argb(204, 255, 255, 255)

        v.setInt(R.id.widget_back, "setColorFilter", bgTint)
        if (ayanaTheme != null) v.setViewVisibility(R.id.widget_shade, View.GONE)
        v.setOnClickPendingIntent(android.R.id.background, open(context))
        if (art != null) v.setImageViewBitmap(R.id.widget_cover, if (look.card) art.card else art.strip) else v.setImageViewResource(R.id.widget_cover, R.drawable.widget_no_cover)
        v.setTextViewText(R.id.widget_title, now.title)
        v.setTextViewText(R.id.widget_artist, now.artist)
        v.setViewVisibility(R.id.widget_artist, if (now.artist.isEmpty()) View.GONE else View.VISIBLE)
        if (ayanaTheme != null) {
            v.setTextColor(R.id.widget_title, fgTint)
            v.setTextColor(R.id.widget_artist, dimTint)
        }

        v.setInt(R.id.widget_play_back, "setColorFilter", accentTint)
        v.setInt(R.id.widget_play_icon, "setColorFilter", onAccentTint)
        v.setImageViewResource(R.id.widget_play_icon, if (now.playing) R.drawable.widget_pause else R.drawable.widget_play)
        // Every button's words are set from here, to be in the app's own language.
        v.setContentDescription(R.id.widget_play, context.getString(if (now.playing) R.string.pause else R.string.play))
        v.setOnClickPendingIntent(R.id.widget_play, WidgetCommands.press(context, WidgetCommand.Toggle))

        v.setViewVisibility(R.id.widget_next, if (look.next) View.VISIBLE else View.GONE)
        if (ayanaTheme != null) v.setInt(R.id.widget_next_icon, "setColorFilter", fgTint)
        v.setInt(R.id.widget_next_icon, "setImageAlpha", if (now.hasNext) 255 else 90)
        v.setContentDescription(R.id.widget_next, context.getString(R.string.next))
        v.setOnClickPendingIntent(R.id.widget_next, WidgetCommands.press(context, WidgetCommand.Next))

        if (look.card) {
            v.setTextViewText(R.id.widget_album, now.album)
            v.setViewVisibility(R.id.widget_album, if (now.album.isEmpty() || !look.album) View.GONE else View.VISIBLE)
            if (ayanaTheme != null) {
                v.setTextColor(R.id.widget_album, dimTint)
                v.setInt(R.id.widget_previous_icon, "setColorFilter", fgTint)
            }
            if (!material) {
                v.setInt(R.id.widget_obi, "setBackgroundColor", accentTint)
                v.setTextColor(R.id.widget_obi_text, onAccentTint)
                val obiChars = if (style.isAyana) kanjiVerticalFor(style) else "再\n生\n中"
                v.setTextViewText(R.id.widget_obi_text, obiChars)
            }
            v.setContentDescription(R.id.widget_previous, context.getString(R.string.previous))
            v.setOnClickPendingIntent(R.id.widget_previous, WidgetCommands.press(context, WidgetCommand.Previous))
            v.setViewVisibility(R.id.widget_like, if (look.like) View.VISIBLE else View.GONE)
            v.setImageViewResource(R.id.widget_like_icon, if (now.liked) PlayerR.drawable.ic_ctl_like_on else PlayerR.drawable.ic_ctl_like)
            v.setInt(R.id.widget_like_icon, "setColorFilter", if (now.liked) accentTint else fgTint)
            v.setContentDescription(R.id.widget_like, context.getString(if (now.liked) PlayerR.string.ctl_unlike else PlayerR.string.ctl_like))
            v.setOnClickPendingIntent(R.id.widget_like, WidgetCommands.press(context, if (now.liked) WidgetCommand.Unlike else WidgetCommand.Like))
        } else {
            if (!material) v.setInt(R.id.widget_obi_trim, "setBackgroundColor", accentTint)
            v.setInt(R.id.widget_progress, "setColorFilter", accentTint)
            v.setInt(R.id.widget_progress, "setImageLevel", level(now))
        }
        if (material && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) wallpaper(v, look, cover = art != null, liked = now.liked)
        return v
    }

    private data class AyanaWidgetPalette(val bg: Int, val accent: Int, val onAccent: Int, val text: Int, val dim: Int)

    private fun ayanaWidgetPalette(context: Context, style: LookStyle): AyanaWidgetPalette {
        val mode = savedMode(context)
        val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val light = mode == LookMode.Light || (mode == LookMode.System && !systemDark)
        return when (style) {
            LookStyle.Aozora -> if (light) {
                AyanaWidgetPalette(bg = 0xFFEFF6FC.toInt(), accent = 0xFF0284C7.toInt(), onAccent = Color.WHITE, text = 0xFF0B1F3A.toInt(), dim = 0xFF456080.toInt())
            } else {
                AyanaWidgetPalette(bg = 0xFF0E1A33.toInt(), accent = 0xFF38BDF8.toInt(), onAccent = 0xFF041224.toInt(), text = 0xFFF2F7FF.toInt(), dim = 0xFF9EB6D9.toInt())
            }
            LookStyle.Shinkai -> if (light) {
                AyanaWidgetPalette(bg = 0xFFEEF8F7.toInt(), accent = 0xFF0D9488.toInt(), onAccent = Color.WHITE, text = 0xFF0B262B.toInt(), dim = 0xFF3F676C.toInt())
            } else {
                AyanaWidgetPalette(bg = 0xFF0A2129.toInt(), accent = 0xFF2DD4BF.toInt(), onAccent = 0xFF041217.toInt(), text = 0xFFEFFAF9.toInt(), dim = 0xFF92BDBB.toInt())
            }
            LookStyle.Matcha -> if (light) {
                AyanaWidgetPalette(bg = 0xFFF2F7F3.toInt(), accent = 0xFF059669.toInt(), onAccent = Color.WHITE, text = 0xFF11261B.toInt(), dim = 0xFF496958.toInt())
            } else {
                AyanaWidgetPalette(bg = 0xFF10231B.toInt(), accent = 0xFF34D399.toInt(), onAccent = 0xFF04160F.toInt(), text = 0xFFF1FAF5.toInt(), dim = 0xFF99BFA9.toInt())
            }
            LookStyle.Yozora -> if (light) {
                AyanaWidgetPalette(bg = 0xFFF6F3EC.toInt(), accent = 0xFF7C3AED.toInt(), onAccent = Color.WHITE, text = 0xFF161B33.toInt(), dim = 0xFF525A78.toInt())
            } else {
                AyanaWidgetPalette(bg = 0xFF11162C.toInt(), accent = 0xFFB983FF.toInt(), onAccent = 0xFF101320.toInt(), text = 0xFFF4F4F9.toInt(), dim = 0xFFB3B9D6.toInt())
            }
            LookStyle.Sakura -> if (light) {
                AyanaWidgetPalette(bg = 0xFFFDF6F9.toInt(), accent = 0xFFDB2777.toInt(), onAccent = Color.WHITE, text = 0xFF2A1426.toInt(), dim = 0xFF6B4C65.toInt())
            } else {
                AyanaWidgetPalette(bg = 0xFF1E122B.toInt(), accent = 0xFFF472B6.toInt(), onAccent = 0xFF1B0C20.toInt(), text = 0xFFFAF4F8.toInt(), dim = 0xFFCBB6CF.toInt())
            }
            else -> if (light) { // Walkman
                AyanaWidgetPalette(bg = 0xFFECEEF2.toInt(), accent = 0xFFD97706.toInt(), onAccent = Color.WHITE, text = 0xFF11141A.toInt(), dim = 0xFF4B5364.toInt())
            } else {
                AyanaWidgetPalette(bg = 0xFF171A21.toInt(), accent = 0xFFF59E0B.toInt(), onAccent = 0xFF101318.toInt(), text = 0xFFF1F3F6.toInt(), dim = 0xFFA7B0C0.toInt())
            }
        }
    }

    /** How far the song is, in the 10000 steps a clipped drawable has. */
    private fun level(now: PlayingNow): Int = (now.progress(SystemClock.elapsedRealtime()) * 10_000).toInt()

    /** Moves the strips' line while the song plays and the screen is on. Runs until the music stops or something else changes ([refresh]). */
    private suspend fun follow(context: Context, widgets: List<Pair<Int, Boolean>>) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val strips = widgets.filter { (id, card) -> !look(context, manager, id, card).card }.map { it.first }.toIntArray()
        val power = context.getSystemService(PowerManager::class.java) ?: return
        val store = PlayingNowStore.get(context)
        if (strips.isEmpty()) return
        // The layout they were drawn with, or the launcher would start over with an empty one.
        val layout = strip(material(context))
        while (true) {
            val now = store.now.value ?: return
            if (!now.moving || now.durationMs <= 0) return
            delay(FOLLOW_MS)
            if (!power.isInteractive) continue
            val line = RemoteViews(context.packageName, layout)
            line.setInt(R.id.widget_progress, "setImageLevel", level(store.now.value ?: return))
            manager.partiallyUpdateAppWidget(strips, line)
        }
    }

    private fun open(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0,
        // As its icon opens it.
        Intent(context, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private const val FOLLOW_MS = 5_000L
}
