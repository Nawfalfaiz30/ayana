package io.github.grapedjuice.ytmrs.ui.ayana

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.ui.LocalSpec
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.LyricsMotion
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.glass.glassPane
import io.github.grapedjuice.ytmrs.ui.uiFont

/** User-selectable seekbar style; [Auto] inherits the active theme's curated signature rail. */
enum class SeekBarStyle(val key: String) {
    Auto("auto"),
    Wave("wave"),
    SonarBars("sonar"),
    SoftPill("pill"),
    GlowRail("glow"),
    Glass("glass"),
    PitchRuler("ruler"),
    Classic("classic");

    companion object {
        fun fromKey(key: String?): SeekBarStyle = entries.firstOrNull { it.key == key } ?: Auto
    }
}

/** Distinct visualizer rendering modes mapped to Ayana's 6 curated themes. */
enum class VisualizerStyle {
    /** Smooth flowing wave ribbon with soft vertical fill (Aozora Blue). */
    WaveRibbon,

    /** Mirrored center-axis oceanic telemetry bars (Shinkai Ocean). */
    MirroredSonar,

    /** Gentle breathing organic Kyoto stone/ink capsules (Matcha Forest). */
    OrganicDots,

    /** Segmented Hi-Fi LED VU meter blocks with peak glow (Yozora Hi-Fi). */
    LedVu,

    /** Soft double-bloom translucent sakura bars (Sakura Glass). */
    SoftBloom,

    /** Crisp narrow digital hardware meter with floating peak-hold caps (Walkman Disc). */
    PeakMeter,
}

/** Distinct album cover framing treatments across Now Playing, Hero, and Desk Stand. */
enum class CoverFrameStyle {
    /** Clean summer editorial poster card with slim corner edition tag (Aozora Blue). */
    EditorialPoster,

    /** Sharp oceanic telemetry frame with precision L-shaped corner brackets (Shinkai Ocean). */
    TelemetryHud,

    /** Calm Kyoto washi gallery mat frame with warm inner hairline (Matcha Forest). */
    WashiGallery,

    /** Signature Japanese vertical Kanji Obi strip on left edge (Yozora Hi-Fi). */
    ObiVertical,

    /** Luminous frosted sakura double-halo glass frame (Sakura Glass). */
    FrostedHalo,

    /** Rotating circular CD disc with metallic rim and center spindle (Walkman Disc). */
    SpinningDisc,
}

/** Distinct surface material rendering per Ayana theme. */
enum class SurfaceCraft {
    EditorialAiry,
    TelemetryFrame,
    WashiPaper,
    HiFiDeck,
    FrostedGlass,
    HardwareShell,
}

/** Distinct transport control feel for Now Playing and Desk Stand. */
enum class TransportCraft {
    Editorial,
    Telemetry,
    Washi,
    HiFi,
    Glass,
    Mechanical,
}

/** Complete non-color structural craft specification for each Ayana theme. */
@Immutable
internal data class AyanaThemeCraft(
    val coverFrame: CoverFrameStyle,
    val surface: SurfaceCraft,
    val defaultSeekBar: SeekBarStyle,
    val visualizer: VisualizerStyle,
    val defaultLyricsMotion: LyricsMotion,
    val transport: TransportCraft,
    val monospaceNumbers: Boolean,
    val cardRadiusDp: Int,
    val chipRadiusDp: Int,
    @StringRes val headerEyebrowRes: Int,
)

/** Returns the curated structural craft identity for [style]. */
internal fun craftOf(style: LookStyle): AyanaThemeCraft = when (style) {
    LookStyle.Aozora -> AyanaThemeCraft(
        coverFrame = CoverFrameStyle.EditorialPoster,
        surface = SurfaceCraft.EditorialAiry,
        defaultSeekBar = SeekBarStyle.Wave,
        visualizer = VisualizerStyle.WaveRibbon,
        defaultLyricsMotion = LyricsMotion.FluidSweep,
        transport = TransportCraft.Editorial,
        monospaceNumbers = false,
        cardRadiusDp = 20,
        chipRadiusDp = 999,
        headerEyebrowRes = R.string.theme_eyebrow_aozora,
    )
    LookStyle.Shinkai -> AyanaThemeCraft(
        coverFrame = CoverFrameStyle.TelemetryHud,
        surface = SurfaceCraft.TelemetryFrame,
        defaultSeekBar = SeekBarStyle.SonarBars,
        visualizer = VisualizerStyle.MirroredSonar,
        defaultLyricsMotion = LyricsMotion.FluidSweep,
        transport = TransportCraft.Telemetry,
        monospaceNumbers = true,
        cardRadiusDp = 12,
        chipRadiusDp = 8,
        headerEyebrowRes = R.string.theme_eyebrow_shinkai,
    )
    LookStyle.Matcha -> AyanaThemeCraft(
        coverFrame = CoverFrameStyle.WashiGallery,
        surface = SurfaceCraft.WashiPaper,
        defaultSeekBar = SeekBarStyle.SoftPill,
        visualizer = VisualizerStyle.OrganicDots,
        defaultLyricsMotion = LyricsMotion.FluidSweep,
        transport = TransportCraft.Washi,
        monospaceNumbers = false,
        cardRadiusDp = 24,
        chipRadiusDp = 999,
        headerEyebrowRes = R.string.theme_eyebrow_matcha,
    )
    LookStyle.Yozora -> AyanaThemeCraft(
        coverFrame = CoverFrameStyle.ObiVertical,
        surface = SurfaceCraft.HiFiDeck,
        defaultSeekBar = SeekBarStyle.GlowRail,
        visualizer = VisualizerStyle.LedVu,
        defaultLyricsMotion = LyricsMotion.CinemaSpotlight,
        transport = TransportCraft.HiFi,
        monospaceNumbers = false,
        cardRadiusDp = 18,
        chipRadiusDp = 999,
        headerEyebrowRes = R.string.theme_eyebrow_yozora,
    )
    LookStyle.Sakura -> AyanaThemeCraft(
        coverFrame = CoverFrameStyle.FrostedHalo,
        surface = SurfaceCraft.FrostedGlass,
        defaultSeekBar = SeekBarStyle.Glass,
        visualizer = VisualizerStyle.SoftBloom,
        defaultLyricsMotion = LyricsMotion.SoftBloom,
        transport = TransportCraft.Glass,
        monospaceNumbers = false,
        cardRadiusDp = 26,
        chipRadiusDp = 999,
        headerEyebrowRes = R.string.theme_eyebrow_sakura,
    )
    LookStyle.Walkman -> AyanaThemeCraft(
        coverFrame = CoverFrameStyle.SpinningDisc,
        surface = SurfaceCraft.HardwareShell,
        defaultSeekBar = SeekBarStyle.PitchRuler,
        visualizer = VisualizerStyle.PeakMeter,
        defaultLyricsMotion = LyricsMotion.TelemetrySnap,
        transport = TransportCraft.Mechanical,
        monospaceNumbers = true,
        cardRadiusDp = 8,
        chipRadiusDp = 5,
        headerEyebrowRes = R.string.theme_eyebrow_walkman,
    )
    LookStyle.Glass -> AyanaThemeCraft(
        coverFrame = CoverFrameStyle.FrostedHalo,
        surface = SurfaceCraft.FrostedGlass,
        defaultSeekBar = SeekBarStyle.Glass,
        visualizer = VisualizerStyle.SoftBloom,
        defaultLyricsMotion = LyricsMotion.SoftBloom,
        transport = TransportCraft.Glass,
        monospaceNumbers = false,
        cardRadiusDp = 24,
        chipRadiusDp = 999,
        headerEyebrowRes = R.string.app_name,
    )
    LookStyle.Material -> AyanaThemeCraft(
        coverFrame = CoverFrameStyle.EditorialPoster,
        surface = SurfaceCraft.EditorialAiry,
        defaultSeekBar = SeekBarStyle.Wave,
        visualizer = VisualizerStyle.WaveRibbon,
        defaultLyricsMotion = LyricsMotion.SpringDepth,
        transport = TransportCraft.Editorial,
        monospaceNumbers = false,
        cardRadiusDp = 20,
        chipRadiusDp = 999,
        headerEyebrowRes = R.string.app_name,
    )
    LookStyle.Aeri -> AyanaThemeCraft(
        coverFrame = CoverFrameStyle.ObiVertical,
        surface = SurfaceCraft.HiFiDeck,
        defaultSeekBar = SeekBarStyle.Classic,
        visualizer = VisualizerStyle.LedVu,
        defaultLyricsMotion = LyricsMotion.SpringDepth,
        transport = TransportCraft.HiFi,
        monospaceNumbers = false,
        cardRadiusDp = 16,
        chipRadiusDp = 999,
        headerEyebrowRes = R.string.app_name,
    )
}

/** Resolves effective [SeekBarStyle] when user chose [SeekBarStyle.Auto]. */
internal fun resolveSeekBarStyle(chosen: SeekBarStyle, style: LookStyle): SeekBarStyle =
    if (chosen == SeekBarStyle.Auto) craftOf(style).defaultSeekBar else chosen

/** Resolves effective [LyricsMotion] when user chose [LyricsMotion.Auto]. */
internal fun resolveLyricsMotion(chosen: LyricsMotion, style: LookStyle): LyricsMotion = when (chosen) {
    LyricsMotion.Auto -> craftOf(style).defaultLyricsMotion
    LyricsMotion.Spring -> LyricsMotion.SpringDepth
    LyricsMotion.Glide -> LyricsMotion.SpringDepth
    else -> chosen
}

/** Theme-appropriate font family for technical counters, clocks, and bitrate telemetry. */
@Composable
@ReadOnlyComposable
internal fun ayanaNumericFont(style: LookStyle = LocalSpec.current.style): FontFamily =
    if (craftOf(style).monospaceNumbers) FontFamily.Monospace else (uiFont ?: FontFamily.Default)

/** Theme-appropriate card corner shape. */
@Composable
@ReadOnlyComposable
internal fun ayanaCardShape(style: LookStyle = LocalSpec.current.style): RoundedCornerShape =
    RoundedCornerShape(craftOf(style).cardRadiusDp.dp)

/** Theme-appropriate chip/pill corner shape. */
@Composable
@ReadOnlyComposable
internal fun ayanaChipShape(style: LookStyle = LocalSpec.current.style): RoundedCornerShape =
    RoundedCornerShape(craftOf(style).chipRadiusDp.dp)

/**
 * Applies the active Ayana theme's tactile surface craft to any card/panel:
 * - Aozora: clean editorial wash with whisper-soft edge
 * - Shinkai: sharp HUD surface with precision corner ticks
 * - Matcha: warm washi surface with subtle organic micro-fiber grain & inner frame
 * - Yozora: midnight Hi-Fi deck with subtle top edge accent luminescence
 * - Sakura: authentic translucent [glassPane] with sakura frost sheen
 * - Walkman: sharp metallic shell with double hardware bezel and amber top trim
 */
@Composable
internal fun Modifier.ayanaSurface(
    shape: Shape = ayanaCardShape(),
    press: InteractionSource? = null,
    accented: Boolean = false,
    elevationStroke: Dp = 1.dp,
): Modifier {
    val style = LocalSpec.current.style
    val craft = craftOf(style)
    val surface = Ytm.surface
    val accent = Ytm.accent
    val line = Ytm.line
    val line2 = Ytm.line2
    val isLight = Ytm.light

    return when (craft.surface) {
        SurfaceCraft.FrostedGlass -> this.glassPane(shape, press) { t ->
            if (accented) lerp(t.surface, t.accent, if (t.light) 0.14f else 0.22f) else t.surface
        }

        SurfaceCraft.EditorialAiry -> {
            val fill = if (accented) {
                Brush.linearGradient(listOf(lerp(surface, accent, if (isLight) 0.10f else 0.18f), surface))
            } else {
                Brush.verticalGradient(listOf(surface, lerp(surface, Ytm.bg, 0.15f)))
            }
            this.clip(shape)
                .background(fill)
                .border(elevationStroke, if (accented) accent.copy(alpha = 0.35f) else line.copy(alpha = 0.55f), shape)
        }

        SurfaceCraft.TelemetryFrame -> {
            val baseColor = if (accented) lerp(surface, accent, if (isLight) 0.08f else 0.16f) else surface
            this.clip(shape)
                .background(baseColor)
                .border(elevationStroke, if (accented) accent.copy(alpha = 0.58f) else line2, shape)
                .drawWithContent {
                    drawContent()
                    val tick = 9.dp.toPx()
                    val sw = 1.5.dp.toPx()
                    val c = accent.copy(alpha = if (accented) 0.85f else 0.45f)
                    // Top-left & bottom-right sonar corner reticles
                    drawLine(c, Offset(0f, tick), Offset(0f, 0f), sw)
                    drawLine(c, Offset(0f, 0f), Offset(tick, 0f), sw)
                    drawLine(c, Offset(size.width - tick, size.height), Offset(size.width, size.height), sw)
                    drawLine(c, Offset(size.width, size.height - tick), Offset(size.width, size.height), sw)
                }
        }

        SurfaceCraft.WashiPaper -> {
            val baseColor = if (accented) lerp(surface, accent, if (isLight) 0.09f else 0.15f) else surface
            this.clip(shape)
                .background(baseColor)
                .border(elevationStroke, if (accented) accent.copy(alpha = 0.45f) else line, shape)
                .drawWithContent {
                    drawContent()
                    // Subtle Kyoto washi fiber flecks & delicate inner mat line
                    val dotColor = (if (isLight) Color(0xFF1A3A28) else Color(0xFFD1FAE5)).copy(alpha = if (isLight) 0.045f else 0.04f)
                    val step = 18.dp.toPx()
                    var y = step * 0.5f
                    var row = 0
                    while (y < size.height) {
                        var x = if (row % 2 == 0) step * 0.4f else step * 0.9f
                        while (x < size.width) {
                            drawCircle(dotColor, 0.9.dp.toPx(), Offset(x, y))
                            x += step
                        }
                        y += step
                        row++
                    }
                    val inset = 4.dp.toPx()
                    if (size.width > inset * 4 && size.height > inset * 4) {
                        drawRoundRect(
                            color = accent.copy(alpha = if (accented) 0.24f else 0.10f),
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - inset * 2, size.height - inset * 2),
                            cornerRadius = CornerRadius(18.dp.toPx()),
                            style = Stroke(0.75.dp.toPx()),
                        )
                    }
                }
        }

        SurfaceCraft.HiFiDeck -> {
            val fill = Brush.verticalGradient(
                listOf(
                    lerp(surface, accent, if (accented) (if (isLight) 0.12f else 0.22f) else (if (isLight) 0.03f else 0.07f)),
                    surface,
                ),
            )
            this.clip(shape)
                .background(fill)
                .border(elevationStroke, if (accented) accent.copy(alpha = 0.55f) else line2, shape)
                .drawWithContent {
                    drawContent()
                    // Soft top Hi-Fi specular sheen
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = if (accented) 0.65f else 0.28f), Color.Transparent)),
                        start = Offset(size.width * 0.12f, 1.dp.toPx()),
                        end = Offset(size.width * 0.88f, 1.dp.toPx()),
                        strokeWidth = 1.25.dp.toPx(),
                    )
                }
        }

        SurfaceCraft.HardwareShell -> {
            val baseColor = if (accented) lerp(surface, accent, if (isLight) 0.10f else 0.16f) else surface
            this.clip(shape)
                .background(baseColor)
                .border(1.25.dp, if (accented) accent else line2, shape)
                .drawWithContent {
                    drawContent()
                    // Hardware chassis top chamfer highlight & metallic accent notch
                    val topLine = if (isLight) Color.White.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.14f)
                    drawLine(topLine, Offset(2.dp.toPx(), 1.5.dp.toPx()), Offset(size.width - 2.dp.toPx(), 1.5.dp.toPx()), 1.dp.toPx())
                    if (accented) {
                        drawRect(accent, Offset(0f, 0f), Size(3.5.dp.toPx(), size.height))
                    }
                }
        }
    }
}

/** Small bridge so `ui` package components can apply [ayanaSurface] cleanly without wildcard imports. */
internal object AyanaCardBridge {
    @Composable
    fun Modifier.framedSurface(shape: Shape, accented: Boolean = false): Modifier =
        this.ayanaSurface(shape = shape, accented = accented)
}
