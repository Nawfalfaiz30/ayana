package io.github.grapedjuice.ytmrs.ui

import io.github.grapedjuice.ytmrs.ui.lyrics.LyricAlpha
import kotlin.math.abs

/** Where lyrics sit in the width. Saved by place, so new ones go at the end. */
enum class LyricsAlign { Left, Center, Right }

/** How lyrics animate from line to line. Saved by ordinal, so legacy entries stay at indices 0..2. */
enum class LyricsMotion {
    /** Legacy saved value (ordinal 0): mapped to [SpringDepth]. */
    Glide,

    /** Legacy saved value (ordinal 1): mapped to [SpringDepth]. */
    Spring,

    /** Words light up and fade calmly without vertical float or bounce. */
    Fade,

    /** Automatically follows the active theme's curated motion profile (default). */
    Auto,

    /** Staggered elastic spring with lifted words, subtle glow, and depth-of-field blur on far lines. */
    SpringDepth,

    /** Silky progressive color sweep across words with calm synchronized glide. */
    FluidSweep,

    /** High-contrast active spotlight with calm vertical transition and strongly dimmed inactive lines. */
    CinemaSpotlight,

    /** Crisp fast precision scroll with active accent rail bar and minimal overshoot. */
    TelemetrySnap,

    /** Ethereal lifted float with luminous bloom glow. */
    SoftBloom,
}

/** The numbers behind the look of the Lyrics screen. Pure. */
object LyricsLook {
    /** Font weights to choose from: medium, bold and heavy (the usual one). */
    val WEIGHTS = listOf(500, 700, 800)

    /** The room between lines, times the usual. */
    val SPACINGS = listOf(0.6f, 1f, 1.6f)

    /** The movements offered in Settings & Lyrics Look sheet (Auto first, then calm karaoke presets + Off). */
    val MOTIONS = listOf(
        LyricsMotion.Auto,
        LyricsMotion.FluidSweep,
        LyricsMotion.SoftBloom,
        LyricsMotion.CinemaSpotlight,
        LyricsMotion.TelemetrySnap,
        LyricsMotion.SpringDepth,
        LyricsMotion.Fade,
    )

    /** The one of [MOTIONS] that a saved [motion] stands for. */
    fun offered(motion: LyricsMotion): LyricsMotion = when (motion) {
        LyricsMotion.Glide, LyricsMotion.Spring -> LyricsMotion.SpringDepth
        in MOTIONS -> motion
        else -> LyricsMotion.Auto
    }

    /** How bright a line that is not sung is. */
    const val UNSUNG = LyricAlpha.UNSUNG

    /** The same while the person reads elsewhere and far lines are dimmed: all of them can be read. */
    const val READING = 0.6f

    /** How bright lines 1, 2, 3... away from the sung one are, against [UNSUNG]. */
    private val FAR = floatArrayOf(1f, 0.81f, 0.65f, 0.54f, 0.51f)

    /** How bright line [i] is when it is not sung while line [current] is (-1 before the first); [far] dims the ones further away. */
    fun rest(i: Int, current: Int, far: Boolean, reading: Boolean): Float = when {
        !far -> UNSUNG
        reading -> READING
        else -> UNSUNG * FAR[(abs(i - current) - 1).coerceIn(0, FAR.lastIndex)]
    }

    /** How long the controls stay after the last touch. */
    const val HIDE_MS = 8_000L
}
