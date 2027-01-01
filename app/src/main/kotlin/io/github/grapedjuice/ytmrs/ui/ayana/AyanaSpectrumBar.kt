package io.github.grapedjuice.ytmrs.ui.ayana

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.grapedjuice.ytmrs.player.AudioSpectrum
import io.github.grapedjuice.ytmrs.ui.LocalMotion
import io.github.grapedjuice.ytmrs.ui.LocalSpec
import io.github.grapedjuice.ytmrs.ui.Ytm

private val IdleBands = FloatArray(AudioSpectrum.BAND_COUNT) { 0.08f }

/**
 * Theme-crafted 24-band real-time audio spectrum bar powered by [AudioSpectrum].
 * Renders 6 genuinely distinct visualizers matching Ayana's 6 Japanese themes while clamping bar
 * widths on wide landscape screens so bars never bloat into oversized pills.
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
    val visStyle = craftOf(style).visualizer
    val light = Ytm.light
    val secondary = ayanaSecondaryAccent(style, light)
    val track = Ytm.npTrack
    // Hold State<FloatArray> without reading `.value` during composition so ~30fps updates
    // invalidate the Canvas draw phase directly (0 recompositions per frame).
    val bandsState: State<FloatArray>? = if (playing && !motion.still) {
        AudioSpectrum.bands.collectAsState()
    } else {
        null
    }
    // Peak-hold memory, reusable Path buffers, and cached Brushes (zero allocations per Canvas draw frame)
    val peakHold = remember { FloatArray(AudioSpectrum.BAND_COUNT) { 0.08f } }
    val linePath = remember { Path() }
    val fillPath = remember { Path() }
    val activeAlpha = if (playing) 0.94f else 0.42f
    val horizontalBrush = remember(accent, secondary) {
        Brush.horizontalGradient(listOf(accent, secondary, accent))
    }
    val waveFillBrush = remember(accent, activeAlpha) {
        Brush.verticalGradient(listOf(accent.copy(alpha = 0.34f * activeAlpha), Color.Transparent))
    }
    val softBloomBrush = remember(secondary, accent) {
        Brush.verticalGradient(listOf(secondary, accent))
    }

    Canvas(modifier.fillMaxWidth().height(height)) {
        val liveBands = bandsState?.value ?: IdleBands
        val count = AudioSpectrum.BAND_COUNT
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        when (visStyle) {
            VisualizerStyle.WaveRibbon -> {
                // Aozora Blue: flowing continuous summer wave ribbon + soft vertical gradient fill
                val stepX = w / (count - 1).coerceAtLeast(1)
                linePath.reset()
                fillPath.reset()
                val baseY = h - 2.dp.toPx()
                fillPath.moveTo(0f, baseY)
                for (i in 0 until count) {
                    val e = if (playing && !motion.still) liveBands.getOrElse(i) { 0f }.coerceIn(0.06f, 1f) else 0.12f
                    val x = i * stepX
                    val y = (baseY - e * (h - 4.dp.toPx())).coerceIn(2.dp.toPx(), baseY)
                    if (i == 0) {
                        linePath.moveTo(x, y)
                        fillPath.lineTo(x, y)
                    } else {
                        val prevE = if (playing && !motion.still) liveBands.getOrElse(i - 1) { 0f }.coerceIn(0.06f, 1f) else 0.12f
                        val prevX = (i - 1) * stepX
                        val prevY = (baseY - prevE * (h - 4.dp.toPx())).coerceIn(2.dp.toPx(), baseY)
                        val midX = (prevX + x) * 0.5f
                        linePath.cubicTo(midX, prevY, midX, y, x, y)
                        fillPath.cubicTo(midX, prevY, midX, y, x, y)
                    }
                }
                fillPath.lineTo(w, baseY)
                fillPath.close()
                drawPath(
                    path = fillPath,
                    brush = waveFillBrush,
                )
                drawPath(
                    path = linePath,
                    brush = horizontalBrush,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
                    alpha = activeAlpha,
                )
            }

            VisualizerStyle.MirroredSonar -> {
                // Shinkai Ocean: symmetric telemetry sonar bars radiating up & down from center axis
                val gap = 3.dp.toPx()
                val rawBarW = (w - gap * (count - 1)) / count
                val barW = rawBarW.coerceIn(2.dp.toPx(), 5.5.dp.toPx())
                val stride = (w - barW) / (count - 1).coerceAtLeast(1)
                val midY = h / 2f
                drawLine(track.copy(alpha = 0.32f), Offset(0f, midY), Offset(w, midY), 1.dp.toPx())
                for (i in 0 until count) {
                    val e = if (playing && !motion.still) liveBands.getOrElse(i) { 0f }.coerceIn(0.08f, 1f) else 0.10f
                    val halfH = (2.dp.toPx() + (midY - 2.dp.toPx()) * e).coerceAtLeast(2.dp.toPx())
                    val x = i * stride
                    drawRoundRect(
                        brush = horizontalBrush,
                        topLeft = Offset(x, midY - halfH),
                        size = Size(barW, halfH * 2f),
                        cornerRadius = CornerRadius(1.5.dp.toPx()),
                        alpha = activeAlpha,
                    )
                }
            }

            VisualizerStyle.OrganicDots -> {
                // Matcha Forest: calm floating organic Kyoto ink/pebble capsules with gentle motion
                val maxW = 7.dp.toPx()
                val gap = 4.dp.toPx()
                val dotW = ((w - gap * (count - 1)) / count).coerceIn(3.dp.toPx(), maxW)
                val stride = (w - dotW) / (count - 1).coerceAtLeast(1)
                for (i in 0 until count) {
                    val e = if (playing && !motion.still) liveBands.getOrElse(i) { 0f }.coerceIn(0.08f, 1f) else 0.10f
                    val x = i * stride
                    val dotH = (dotW + (h - dotW) * e * 0.72f).coerceIn(dotW, h)
                    val top = h - dotH
                    drawRoundRect(
                        color = track.copy(alpha = 0.20f),
                        topLeft = Offset(x, h - dotW),
                        size = Size(dotW, dotW),
                        cornerRadius = CornerRadius(dotW / 2f),
                    )
                    drawRoundRect(
                        brush = horizontalBrush,
                        topLeft = Offset(x, top),
                        size = Size(dotW, dotH),
                        cornerRadius = CornerRadius(dotW / 2f),
                        alpha = activeAlpha * 0.88f,
                    )
                }
            }

            VisualizerStyle.LedVu -> {
                // Yozora Hi-Fi: segmented multi-block LED VU meter
                val maxBarW = 7.5.dp.toPx()
                val gap = 3.dp.toPx()
                val barW = ((w - gap * (count - 1)) / count).coerceIn(2.5.dp.toPx(), maxBarW)
                val stride = (w - barW) / (count - 1).coerceAtLeast(1)
                val segments = 5
                val segGap = 1.6.dp.toPx()
                val segH = ((h - segGap * (segments - 1)) / segments).coerceAtLeast(2.dp.toPx())
                for (i in 0 until count) {
                    val e = if (playing && !motion.still) liveBands.getOrElse(i) { 0f }.coerceIn(0.05f, 1f) else 0.08f
                    val litCount = (e * segments).toInt().coerceIn(if (playing) 1 else 0, segments)
                    val x = i * stride
                    for (s in 0 until segments) {
                        val y = h - (s + 1) * segH - s * segGap
                        val lit = s < litCount
                        val c = when {
                            !lit -> track.copy(alpha = 0.22f)
                            s == segments - 1 -> secondary
                            else -> accent
                        }
                        drawRoundRect(
                            color = c,
                            topLeft = Offset(x, y),
                            size = Size(barW, segH),
                            cornerRadius = CornerRadius(1.2.dp.toPx()),
                            alpha = if (lit) activeAlpha else 1f,
                        )
                    }
                }
            }

            VisualizerStyle.SoftBloom -> {
                // Sakura Glass: translucent glowing double-halo bars
                val maxBarW = 6.5.dp.toPx()
                val gap = 3.5.dp.toPx()
                val barW = ((w - gap * (count - 1)) / count).coerceIn(2.5.dp.toPx(), maxBarW)
                val stride = (w - barW) / (count - 1).coerceAtLeast(1)
                for (i in 0 until count) {
                    val e = if (playing && !motion.still) liveBands.getOrElse(i) { 0f }.coerceIn(0.08f, 1f) else 0.12f
                    val barH = (3.dp.toPx() + (h - 3.dp.toPx()) * e).coerceIn(3.dp.toPx(), h)
                    val x = i * stride
                    val y = h - barH
                    // Soft translucent outer bloom
                    drawRoundRect(
                        color = accent.copy(alpha = 0.22f * activeAlpha),
                        topLeft = Offset(x - 1.5.dp.toPx(), (y - 1.5.dp.toPx()).coerceAtLeast(0f)),
                        size = Size(barW + 3.dp.toPx(), (barH + 1.5.dp.toPx()).coerceAtMost(h)),
                        cornerRadius = CornerRadius((barW + 3.dp.toPx()) / 2f),
                    )
                    drawRoundRect(
                        brush = softBloomBrush,
                        topLeft = Offset(x, y),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f),
                        alpha = activeAlpha,
                    )
                }
            }

            VisualizerStyle.PeakMeter -> {
                // Walkman Disc: sharp narrow digital LCD meter bars with floating amber peak-hold caps
                val maxBarW = 6.dp.toPx()
                val gap = 2.5.dp.toPx()
                val barW = ((w - gap * (count - 1)) / count).coerceIn(2.dp.toPx(), maxBarW)
                val stride = (w - barW) / (count - 1).coerceAtLeast(1)
                val capH = 2.2.dp.toPx()
                for (i in 0 until count) {
                    val e = if (playing && !motion.still) liveBands.getOrElse(i) { 0f }.coerceIn(0.06f, 1f) else 0.08f
                    val prevPeak = peakHold[i]
                    val nextPeak = if (e >= prevPeak) e else (prevPeak - 0.025f).coerceAtLeast(e)
                    peakHold[i] = nextPeak
                    val x = i * stride
                    val barH = (2.dp.toPx() + (h - capH - 3.dp.toPx()) * e).coerceAtLeast(2.dp.toPx())
                    val peakY = (h - capH - (h - capH) * nextPeak).coerceIn(0f, h - capH)
                    drawRect(
                        color = track.copy(alpha = 0.25f),
                        topLeft = Offset(x, h - 2.dp.toPx()),
                        size = Size(barW, 2.dp.toPx()),
                    )
                    drawRect(
                        color = accent,
                        topLeft = Offset(x, h - barH),
                        size = Size(barW, barH),
                        alpha = activeAlpha * 0.85f,
                    )
                    drawRect(
                        color = secondary,
                        topLeft = Offset(x, peakY),
                        size = Size(barW, capH),
                        alpha = activeAlpha,
                    )
                }
            }
        }
    }
}
