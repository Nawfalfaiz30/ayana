package io.github.grapedjuice.ytmrs.ui.ayana

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.player.ListenStats
import io.github.grapedjuice.ytmrs.ui.LocalSpec
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.ShareFiles
import io.github.grapedjuice.ytmrs.ui.SheetButton
import io.github.grapedjuice.ytmrs.ui.SheetTitle
import io.github.grapedjuice.ytmrs.ui.Tokens
import io.github.grapedjuice.ytmrs.ui.Ui
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.sheetBottom
import io.github.grapedjuice.ytmrs.ui.stats.StatsWords
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/** Data bundle rendered onto an editorial Japanese-style Mini-Recap PNG poster. */
internal data class MiniRecapData(
    val periodLabel: String,
    val ownerName: String,
    val totalTime: String,
    val playsCount: String,
    val peakHour: String,
    val topSongs: List<Triple<String, String, String>>,
    val topArtist: String?,
)

/** Builds [MiniRecapData] directly from on-device [ListenStats] (100% local, zero telemetry). */
internal fun miniRecapDataOf(stats: ListenStats, words: StatsWords, periodLabel: String): MiniRecapData {
    val peakIdx = stats.byHour.indices.maxByOrNull { stats.byHour[it] } ?: 22
    val peakStr = if (stats.byHour.getOrElse(peakIdx) { 0L } > 0L) {
        String.format(Locale.US, "%02d:00", peakIdx)
    } else {
        "--:--"
    }
    val topSongs = stats.topSongs.take(3).map { ranked ->
        Triple(
            ranked.item.title,
            ranked.item.artistLine,
            "${ranked.plays}x",
        )
    }
    val topArtist = stats.topArtists.firstOrNull()?.item?.link?.name
    return MiniRecapData(
        periodLabel = periodLabel,
        ownerName = "Nawfal Ulinnuha Faiz",
        totalTime = words.time(stats.heardMs),
        playsCount = words.number(stats.plays),
        peakHour = peakStr,
        topSongs = topSongs,
        topArtist = topArtist,
    )
}

/** High-resolution (1080 x 1350) Japanese editorial PNG card renderer for on-device Mini-Recap. */
internal object MiniRecapRenderer {
    const val WIDTH = 1080
    const val HEIGHT = 1350

    fun render(context: Context, data: MiniRecapData, tokens: Tokens, style: LookStyle): Bitmap {
        val bmp = createBitmap(WIDTH, HEIGHT)
        val c = Canvas(bmp)

        val bgTop = if (tokens.light) tokens.accent.toArgb() else tokens.npTop.toArgb()
        val bgBot = if (tokens.light) 0xFF0A1628.toInt() else tokens.bg.toArgb()
        val accent = tokens.accent.toArgb()
        val surface = if (tokens.light) 0x22FFFFFF else 0x1AFFFFFF
        val textPrimary = 0xFFF4F8FF.toInt()
        val textDim = 0xFFB8CCE6.toInt()

        // Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, HEIGHT.toFloat(), bgTop, bgBot, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        // Subtle outer editorial frame
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 4f
            color = accent
            alpha = 140
        }
        c.drawRoundRect(RectF(42f, 42f, WIDTH - 42f, HEIGHT - 42f), 44f, 44f, borderPaint)

        // Top Obi strip accent bar
        val obiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        c.drawRoundRect(RectF(84f, 88f, 102f, 206f), 9f, 9f, obiPaint)

        // App icon / mark + header title
        val bold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val normal = Typeface.DEFAULT

        val headerLabel = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 26f
            typeface = bold
            letterSpacing = 0.08f
        }
        c.drawText(
            "${context.getString(R.string.mini_recap_header)} · ${data.periodLabel.uppercase(Locale.getDefault())}",
            126f,
            132f,
            headerLabel,
        )

        val ownerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 44f
            typeface = bold
        }
        c.drawText(data.ownerName, 126f, 192f, ownerPaint)

        // Kanji theme stamp pill top-right
        val stampRect = RectF(WIDTH - 220f, 96f, WIDTH - 84f, 186f)
        val stampBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            alpha = 52
        }
        c.drawRoundRect(stampRect, 22f, 22f, stampBg)
        c.drawRoundRect(stampRect, 22f, 22f, borderPaint)
        val stampTxt = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 36f
            typeface = bold
            textAlign = Paint.Align.CENTER
        }
        c.drawText(style.kanjiBadge, stampRect.centerX(), stampRect.centerY() + 13f, stampTxt)

        // 3 Telemetry stat boxes
        val cardTop = 276f
        val cardH = 192f
        val cardGap = 24f
        val cardW = (WIDTH - 168f - cardGap * 2) / 3f
        val boxBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = surface }
        val valPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 48f
            typeface = bold
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 22f
            typeface = bold
            letterSpacing = 0.06f
        }
        val metrics = listOf(
            data.totalTime to context.getString(R.string.mini_recap_hours),
            data.playsCount to context.getString(R.string.mini_recap_plays),
            data.peakHour to context.getString(R.string.mini_recap_peak),
        )
        metrics.forEachIndexed { idx, (value, label) ->
            val left = 84f + idx * (cardW + cardGap)
            val rect = RectF(left, cardTop, left + cardW, cardTop + cardH)
            c.drawRoundRect(rect, 28f, 28f, boxBg)
            val shownVal = TextUtils.ellipsize(value, valPaint, cardW - 44f, TextUtils.TruncateAt.END).toString()
            c.drawText(shownVal, left + 26f, cardTop + 98f, valPaint)
            c.drawText(label, left + 26f, cardTop + 148f, subPaint)
        }

        // Top Tracks section
        val listHeadY = 556f
        c.drawText(context.getString(R.string.mini_recap_top_songs), 84f, listHeadY, subPaint)

        val rowTitle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 36f
            typeface = bold
        }
        val rowSub = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDim
            textSize = 27f
            typeface = normal
        }
        val rankPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 38f
            typeface = bold
        }
        val countPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 32f
            typeface = bold
            textAlign = Paint.Align.RIGHT
        }

        var y = 592f
        data.topSongs.forEachIndexed { index, (songTitle, artist, count) ->
            val r = RectF(84f, y, WIDTH - 84f, y + 146f)
            c.drawRoundRect(r, 26f, 26f, boxBg)
            c.drawText(String.format(Locale.US, "%02d", index + 1), 116f, y + 86f, rankPaint)
            val maxTitleW = WIDTH - 420f
            val ellTitle = TextUtils.ellipsize(songTitle, rowTitle, maxTitleW, TextUtils.TruncateAt.END).toString()
            val ellArtist = TextUtils.ellipsize(artist, rowSub, maxTitleW, TextUtils.TruncateAt.END).toString()
            c.drawText(ellTitle, 200f, y + 66f, rowTitle)
            c.drawText(ellArtist, 200f, y + 110f, rowSub)
            c.drawText(count, WIDTH - 116f, y + 84f, countPaint)
            y += 170f
        }

        // Footer bar with Top Artist + Ayana mark
        val footY = HEIGHT - 116f
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            alpha = 90
            strokeWidth = 2f
        }
        c.drawLine(84f, footY - 56f, WIDTH - 84f, footY - 56f, divPaint)

        val artistLine = data.topArtist?.let { context.getString(R.string.mini_recap_top_artist, it) } ?: context.getString(R.string.app_name)
        val ellFooter = TextUtils.ellipsize(artistLine, rowSub, WIDTH - 360f, TextUtils.TruncateAt.END).toString()
        c.drawText(ellFooter, 84f, footY, rowSub)

        ContextCompat.getDrawable(context, R.drawable.ghost_mono)?.mutate()?.let { icon ->
            icon.setTint(accent)
            icon.setBounds(WIDTH - 230, (footY - 38).toInt(), WIDTH - 186, (footY + 6).toInt())
            icon.draw(c)
        }
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 32f
            typeface = bold
            textAlign = Paint.Align.RIGHT
        }
        c.drawText(context.getString(R.string.app_name), WIDTH - 84f, footY, brandPaint)

        return bmp
    }

    /** Saves [bitmap] into `Pictures/Ayana/` via MediaStore (API 29+) or external Pictures fallback. */
    fun saveToGallery(context: Context, bitmap: Bitmap): Boolean = runCatching {
        val filename = "Ayana-Recap-${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Ayana")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) return false
            } ?: return false
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "Ayana").apply { mkdirs() }
            val outFile = File(dir, filename)
            FileOutputStream(outFile).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
            true
        }
    }.getOrDefault(false)
}

/** Interactive preview & export sheet for Ayana's on-device Mini-Recap PNG card. */
@Composable
internal fun MiniRecapSheet(
    stats: ListenStats,
    words: StatsWords,
    periodLabel: String,
    ui: Ui,
) {
    val context = LocalContext.current
    val tokens = Ytm.theme.to
    val style = LocalSpec.current.style
    val scope = rememberCoroutineScope()
    val data = remember(stats, periodLabel) { miniRecapDataOf(stats, words, periodLabel) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(data, tokens, style) {
        preview = withContext(Dispatchers.Default) {
            MiniRecapRenderer.render(context, data, tokens, style)
        }
    }

    val shareTitle = stringResource(R.string.mini_recap_open)
    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = sheetBottom()),
    ) {
        SheetTitle(shareTitle)
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .aspectRatio(MiniRecapRenderer.WIDTH.toFloat() / MiniRecapRenderer.HEIGHT.toFloat())
                .clip(RoundedCornerShape(20.dp))
                .background(Ytm.surface)
                .border(1.dp, Ytm.line2, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) {
            val bmp = preview
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = shareTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Text(stringResource(R.string.loading), color = Ytm.dim, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.weight(1f)) {
                SheetButton(stringResource(R.string.mini_recap_save), filled = true, enabled = preview != null) {
                    val bmp = preview ?: return@SheetButton
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { MiniRecapRenderer.saveToGallery(context, bmp) }
                        ui.toast(ui.string(if (ok) R.string.toast_mini_recap_saved else R.string.toast_mini_recap_failed))
                    }
                }
            }
            Box(Modifier.weight(1f)) {
                SheetButton(stringResource(R.string.mini_recap_share), filled = false, enabled = preview != null) {
                    val bmp = preview ?: return@SheetButton
                    scope.launch {
                        val file = withContext(Dispatchers.IO) {
                            ShareFiles.make(context, "ayana-recap.png").also { f ->
                                FileOutputStream(f).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
                            }
                        }
                        ShareFiles.send(context, file, "image/png", shareTitle)
                    }
                }
            }
        }
    }
}
