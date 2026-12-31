package io.github.grapedjuice.ytmrs.ui.ayana

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.grapedjuice.ytmrs.player.AudioSpectrum
import io.github.grapedjuice.ytmrs.ui.LocalMotion
import io.github.grapedjuice.ytmrs.ui.LocalSpec
import io.github.grapedjuice.ytmrs.ui.Ytm

private val IdleBands = FloatArray(AudioSpectrum.BAND_COUNT) { 0.08f }

/**
 * Minimalist 24-band real-time audio spectrum bar powered by [AudioSpectrum].
 * Subscribes to PCM bands only while [playing] and [enabled] are both true.
 */
@Composable
internal fun AyanaSpectrumBar(
    playing: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 22.dp,
    accent: Color = Ytm.accent,
) {
    if (!enabled) return
    val motion = LocalMotion.current
    val style = LocalSpec.current.style
    val light = Ytm.light
    val secondary = ayanaSecondaryAccent(style, light)
    val track = Ytm.npTrack
    val liveBands: FloatArray = if (playing && !motion.still) {
        val state by AudioSpectrum.bands.collectAsState()
        state
    } else {
        IdleBands
    }

    Canvas(modifier.fillMaxWidth().height(height)) {
        val count = AudioSpectrum.BAND_COUNT
        val gap = 3.dp.toPx()
        val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())
        val totalW = barW * count + gap * (count - 1)
        val startX = (size.width - totalW) / 2f
        val minBarH = 2.5.dp.toPx()
        val radius = CornerRadius(barW / 2f)
        val brush = Brush.horizontalGradient(listOf(accent, secondary, accent))

        for (i in 0 until count) {
            val raw = liveBands.getOrElse(i) { 0f }
            val energy = if (playing && !motion.still) raw.coerceIn(0.08f, 1f) else 0.09f
            val h = (minBarH + (size.height - minBarH) * energy).coerceIn(minBarH, size.height)
            val x = startX + i * (barW + gap)
            val y = size.height - h
            drawRoundRect(
                color = track.copy(alpha = 0.25f),
                topLeft = Offset(x, size.height - minBarH),
                size = Size(barW, minBarH),
                cornerRadius = radius,
            )
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, y),
                size = Size(barW, h),
                cornerRadius = radius,
                alpha = if (playing) 0.92f else 0.42f,
            )
        }
    }
}
