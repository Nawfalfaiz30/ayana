package io.github.grapedjuice.ytmrs.ui.ayana

import android.os.PowerManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import io.github.grapedjuice.ytmrs.ui.LocalLook
import io.github.grapedjuice.ytmrs.ui.LocalMotion
import io.github.grapedjuice.ytmrs.ui.LocalSpec
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.Ytm
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class ParticleSeed(
    val x: Float,
    val y: Float,
    val size: Float,
    val speed: Float,
    val phase: Float,
)

private val SEEDS: Array<ParticleSeed> = Array(20) { i ->
    // Deterministic Halton-like spread so particles never clump
    val x = ((i * 0.618034f) % 1f)
    val y = ((i * 0.381966f + 0.13f) % 1f)
    val size = 0.55f + ((i * 7) % 10) * 0.08f
    val speed = 0.65f + ((i * 3) % 7) * 0.11f
    val phase = i * 0.72f
    ParticleSeed(x, y, size, speed, phase)
}

/**
 * Battery-safe theme-matched ambient particles layer for Now Playing and Desk Stand.
 * Automatically stops animating when [playing] is false, when `ambientParticles` is off,
 * or when Reduce Motion is enabled.
 */
@Composable
internal fun AyanaParticlesOverlay(
    playing: Boolean,
    modifier: Modifier = Modifier,
) {
    val look = LocalLook.current
    val motion = LocalMotion.current
    val style = LocalSpec.current.style
    val context = LocalContext.current
    val powerSave = remember(context) {
        context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
    }
    if (!look.ambientParticles || !style.isAyana || motion.still || powerSave) return

    // Hold State<Float> without delegating `by` during composition so reading `.value` inside
    // Canvas triggers draw-phase invalidation only (0 recompositions per frame).
    val progressState: State<Float>? = if (playing) {
        val transition = rememberInfiniteTransition(label = "ayanaParticles")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Restart),
            label = "particleTick",
        )
    } else {
        null
    }

    val accent = Ytm.accent
    val secondary = ayanaSecondaryAccent(style, Ytm.light)
    val baseAlpha = if (Ytm.light) 0.24f else 0.30f

    Canvas(modifier.fillMaxSize()) {
        val progress = progressState?.value ?: 0f
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val dp = density
        val twoPi = (2.0 * PI).toFloat()

        when (style) {
            LookStyle.Aozora -> {
                // Soft diagonal rain streaks drifting down-left
                for (s in SEEDS) {
                    val py = ((s.y + progress * s.speed * 2.2f) % 1.15f) - 0.08f
                    val px = ((s.x - progress * s.speed * 0.38f + 2f) % 1f)
                    val len = (18f + s.size * 18f) * dp
                    val x = px * w
                    val y = py * h
                    drawLine(
                        color = accent.copy(alpha = baseAlpha * (0.45f + 0.55f * s.size)),
                        start = Offset(x, y),
                        end = Offset(x - len * 0.24f, y + len),
                        strokeWidth = 1.25f * dp,
                    )
                }
            }

            LookStyle.Shinkai -> {
                // Calm rising bioluminescent ocean bubbles
                for (s in SEEDS) {
                    val py = 1.08f - ((s.y + progress * s.speed) % 1.16f)
                    val wobble = sin(progress * twoPi + s.phase) * 14f * dp
                    val cx = (s.x * w + wobble).coerceIn(0f, w)
                    val cy = py * h
                    val r = (3.5f + s.size * 5.5f) * dp
                    drawCircle(
                        color = accent.copy(alpha = baseAlpha * 0.35f),
                        radius = r,
                        center = Offset(cx, cy),
                    )
                    drawCircle(
                        color = secondary.copy(alpha = baseAlpha * 0.9f),
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(1.1f * dp),
                    )
                }
            }

            LookStyle.Matcha -> {
                // Gentle warm Kyoto firefly glow orbs drifting smoothly
                for (s in SEEDS) {
                    val px = (s.x + sin(progress * twoPi * 0.5f + s.phase) * 0.06f + 1f) % 1f
                    val py = (s.y + cos(progress * twoPi * 0.5f + s.phase) * 0.05f + 1f) % 1f
                    val pulse = 0.45f + 0.55f * sin(progress * twoPi * 2f + s.phase).let { (it + 1f) * 0.5f }
                    val r = (2.2f + s.size * 3.8f) * dp
                    val c = Offset(px * w, py * h)
                    drawCircle(secondary.copy(alpha = baseAlpha * 0.35f * pulse), r * 2.4f, c)
                    drawCircle(accent.copy(alpha = baseAlpha * 1.15f * pulse), r, c)
                }
            }

            LookStyle.Sakura -> {
                // Drifting sakura petals gently spinning downward
                for (s in SEEDS) {
                    val py = ((s.y + progress * s.speed * 0.85f) % 1.14f) - 0.07f
                    val sway = sin(progress * twoPi + s.phase) * 24f * dp
                    val cx = ((s.x * w + sway + w) % w)
                    val cy = py * h
                    val pw = (5.5f + s.size * 4.5f) * dp
                    val ph = pw * 0.56f
                    val angle = (progress * 360f * s.speed + s.phase * 40f) % 360f
                    rotate(angle, pivot = Offset(cx, cy)) {
                        drawOval(
                            color = accent.copy(alpha = baseAlpha * 0.85f),
                            topLeft = Offset(cx - pw / 2f, cy - ph / 2f),
                            size = Size(pw, ph),
                        )
                    }
                }
            }

            LookStyle.Yozora -> {
                // Twinkling twilight starlight points
                for (s in SEEDS) {
                    val twinkle = 0.25f + 0.75f * ((sin(progress * twoPi * 2f + s.phase * 1.7f) + 1f) * 0.5f)
                    val cx = s.x * w
                    val cy = s.y * h * 0.78f
                    val r = (1.4f + s.size * 2.2f) * dp
                    drawCircle(secondary.copy(alpha = baseAlpha * 0.4f * twinkle), r * 2.2f, Offset(cx, cy))
                    drawCircle(Color.White.copy(alpha = baseAlpha * 1.35f * twinkle), r, Offset(cx, cy))
                }
            }

            LookStyle.Walkman -> {
                // Subtle metallic Hi-Fi dust & horizontal scan specks
                for (s in SEEDS) {
                    val px = (s.x + progress * s.speed * 0.35f) % 1f
                    val cy = s.y * h
                    val r = (1.2f + s.size * 1.4f) * dp
                    drawCircle(accent.copy(alpha = baseAlpha * 0.65f), r, Offset(px * w, cy))
                }
            }

            else -> Unit
        }
    }
}
