package io.github.grapedjuice.ytmrs.ui.ayana

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import io.github.grapedjuice.ytmrs.ui.BackdropKind
import io.github.grapedjuice.ytmrs.ui.Corners
import io.github.grapedjuice.ytmrs.ui.CoverColors
import io.github.grapedjuice.ytmrs.ui.CoverLook
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.Palette
import io.github.grapedjuice.ytmrs.ui.ThemeSpec
import io.github.grapedjuice.ytmrs.ui.Tokens
import io.github.grapedjuice.ytmrs.ui.Tone

/** Curated Japanese badges and micro-labels per theme style. */
internal val LookStyle.kanjiBadge: String
    get() = when (this) {
        LookStyle.Aozora -> "青空"
        LookStyle.Shinkai -> "深海"
        LookStyle.Matcha -> "抹茶"
        LookStyle.Yozora -> "夜空"
        LookStyle.Sakura -> "桜"
        LookStyle.Walkman -> "歩"
        LookStyle.Aeri -> "黒"
        LookStyle.Material -> "M3"
        LookStyle.Glass -> "硝"
    }

/** Stacked vertical kanji string for Obi-Strip Hero cards and Now Playing frames. */
internal fun kanjiVerticalFor(style: LookStyle): String = when (style) {
    LookStyle.Aozora -> "青\n空"
    LookStyle.Shinkai -> "深\n海"
    LookStyle.Matcha -> "抹\n茶"
    LookStyle.Yozora -> "夜\n空"
    LookStyle.Sakura -> "桜\n音"
    LookStyle.Walkman -> "歩\n音"
    else -> "再\n生"
}

internal val LookStyle.obiLabel: String
    get() = when (this) {
        LookStyle.Aozora -> "再生中 · 青空 BLUE"
        LookStyle.Shinkai -> "再生中 · 深海 OCEAN"
        LookStyle.Matcha -> "再生中 · 抹茶 FOREST"
        LookStyle.Yozora -> "再生中 · 夜空 HI-FI"
        LookStyle.Sakura -> "再生中 · 桜ガラス"
        LookStyle.Walkman -> "DISC · 歩 WALKMAN"
        LookStyle.Aeri -> "再生中"
        LookStyle.Material -> "再生中"
        LookStyle.Glass -> "再生中"
    }

/** Secondary glow/highlight accent used for spectrum visualizer and obi trim. */
internal fun ayanaSecondaryAccent(style: LookStyle, light: Boolean): Color = when (style) {
    LookStyle.Aozora -> if (light) Color(0xFF2563EB) else Color(0xFF60A5FA)
    LookStyle.Shinkai -> if (light) Color(0xFF0891B2) else Color(0xFF22D3EE)
    LookStyle.Matcha -> if (light) Color(0xFF10B981) else Color(0xFFA7F3D0)
    LookStyle.Yozora -> if (light) Color(0xFF0D9488) else Color(0xFF5EEAD4)
    LookStyle.Sakura -> if (light) Color(0xFF9333EA) else Color(0xFFC084FC)
    LookStyle.Walkman -> if (light) Color(0xFF0284C7) else Color(0xFF38BDF8)
    else -> if (light) Color(0xFF6366F1) else Color(0xFFA78BFA)
}

/** Curated signature primary accent for each of the 6 Ayana themes. */
internal fun ayanaSignatureAccent(style: LookStyle, tone: Tone): Color = when (style) {
    LookStyle.Aozora -> if (tone == Tone.Light) Color(0xFF0284C7) else Color(0xFF38BDF8)
    LookStyle.Shinkai -> if (tone == Tone.Light) Color(0xFF0D9488) else Color(0xFF2DD4BF)
    LookStyle.Matcha -> if (tone == Tone.Light) Color(0xFF059669) else Color(0xFF34D399)
    LookStyle.Yozora -> if (tone == Tone.Light) Color(0xFF7C3AED) else Color(0xFFB983FF)
    LookStyle.Sakura -> if (tone == Tone.Light) Color(0xFFDB2777) else Color(0xFFF472B6)
    LookStyle.Walkman -> if (tone == Tone.Light) Color(0xFFD97706) else Color(0xFFF59E0B)
    else -> Palette.fallbackAccent
}

/** Base [ThemeSpec] for Ayana's 6 curated Japanese looks. */
internal fun ayanaSpec(style: LookStyle, tone: Tone): ThemeSpec {
    val corners = when (style) {
        LookStyle.Aozora -> Corners(card = 0.90f, cover = 0.92f, thumb = 0.80f, panel = 0.92f, sheet = 0.95f, bar = 0.95f, button = 0.95f)
        LookStyle.Shinkai -> Corners(card = 0.48f, cover = 0.50f, thumb = 0.46f, panel = 0.52f, sheet = 0.64f, bar = 0.52f, button = 0.50f)
        LookStyle.Matcha -> Corners(card = 1.00f, cover = 0.98f, thumb = 0.90f, panel = 1.00f, sheet = 1.05f, bar = 1.00f, button = 1.00f)
        LookStyle.Yozora -> Corners(card = 0.76f, cover = 0.84f, thumb = 0.72f, panel = 0.82f, sheet = 0.88f, bar = 0.84f, button = 0.84f)
        LookStyle.Sakura -> Corners(card = 1.08f, cover = 1.05f, thumb = 0.92f, panel = 1.12f, sheet = 1.20f, bar = 1.20f, button = 1.10f)
        LookStyle.Walkman -> Corners(card = 0.28f, cover = 0.26f, thumb = 0.28f, panel = 0.30f, sheet = 0.42f, bar = 0.32f, button = 0.30f)
        else -> Corners()
    }
    val usesCoverBackdrop = style == LookStyle.Sakura
    return ThemeSpec(
        style = style,
        tone = tone,
        accent = ayanaSignatureAccent(style, tone),
        corners = corners,
        pages = if (usesCoverBackdrop) BackdropKind.Cover else BackdropKind.Fade,
        player = if (usesCoverBackdrop) BackdropKind.Cover else BackdropKind.Fade,
        pagesCover = CoverLook(warp = if (usesCoverBackdrop) 0.5f else 0.4f, zoom = 1.18f, saturation = if (usesCoverBackdrop) 1.35f else 1.25f, level = if (usesCoverBackdrop) 0.52f else 0.45f),
        playerCover = CoverLook(warp = if (usesCoverBackdrop) 0.7f else 0.6f, zoom = 1.20f, saturation = 1.35f, level = 0.44f),
    )
}

private data class AyanaSurfacePalette(
    val bg: Color,
    val bgTop: Color,
    val surface: Color,
    val surface2: Color,
    val menu: Color,
    val search: Color,
    val text: Color,
    val dim: Color,
    val faint: Color,
    val navBg: Color,
    val miniBg: Color,
    val line: Color,
    val line2: Color,
    val npTop: Color,
    val npMid: Color,
    val npLow: Color,
    val defaultAccent: Color,
    val error: Color,
    val light: Boolean,
)

private fun paletteFor(style: LookStyle, tone: Tone): AyanaSurfacePalette = when (style) {
    LookStyle.Aozora -> when (tone) {
        Tone.Light -> AyanaSurfacePalette(
            bg = Color(0xFFEFF6FC),
            bgTop = Color(0xFFDCEEFF),
            surface = Color(0xFFFFFFFF),
            surface2 = Color(0xFFE2EFFA),
            menu = Color(0xFFF7FBFF),
            search = Color(0xFFFFFFFF),
            text = Color(0xFF0B1F3A),
            dim = Color(0xFF456080),
            faint = Color(0xFF728CA8),
            navBg = Color(0xFFFAFDFF),
            miniBg = Color(0xFFFFFFFF),
            line = Color(0xFF0284C7).copy(alpha = 0.12f),
            line2 = Color(0xFF0284C7).copy(alpha = 0.22f),
            npTop = Color(0xFFD6EAFC),
            npMid = Color(0xFFE5F1FC),
            npLow = Color(0xFFEFF6FC),
            defaultAccent = Color(0xFF0284C7),
            error = Color(0xFFDC2626),
            light = true,
        )
        Tone.Black -> AyanaSurfacePalette(
            bg = Color(0xFF000000),
            bgTop = Color(0xFF000000),
            surface = Color(0xFF081326),
            surface2 = Color(0xFF102242),
            menu = Color(0xFF091529),
            search = Color(0xFF0D1D38),
            text = Color(0xFFF2F7FF),
            dim = Color(0xFF9EB6D9),
            faint = Color(0xFF6B84A8),
            navBg = Color(0xFF071122),
            miniBg = Color(0xFF0C1B36),
            line = Color(0xFF38BDF8).copy(alpha = 0.15f),
            line2 = Color(0xFF38BDF8).copy(alpha = 0.26f),
            npTop = Color(0xFF0B1F42),
            npMid = Color(0xFF061024),
            npLow = Color(0xFF000000),
            defaultAccent = Color(0xFF38BDF8),
            error = Color(0xFFF87171),
            light = false,
        )
        Tone.Dark -> AyanaSurfacePalette(
            bg = Color(0xFF060D1C),
            bgTop = Color(0xFF0D1E3D),
            surface = Color(0xFF0E1A33),
            surface2 = Color(0xFF16284C),
            menu = Color(0xFF101E3A),
            search = Color(0xFF132344),
            text = Color(0xFFF2F7FF),
            dim = Color(0xFF9EB6D9),
            faint = Color(0xFF6B84A8),
            navBg = Color(0xFF0A152B),
            miniBg = Color(0xFF11203E),
            line = Color(0xFF38BDF8).copy(alpha = 0.14f),
            line2 = Color(0xFF38BDF8).copy(alpha = 0.25f),
            npTop = Color(0xFF10254A),
            npMid = Color(0xFF09152C),
            npLow = Color(0xFF060D1C),
            defaultAccent = Color(0xFF38BDF8),
            error = Color(0xFFF87171),
            light = false,
        )
    }

    LookStyle.Shinkai -> when (tone) {
        Tone.Light -> AyanaSurfacePalette(
            bg = Color(0xFFEEF8F7),
            bgTop = Color(0xFFD8F1EE),
            surface = Color(0xFFFFFFFF),
            surface2 = Color(0xFFE0F0EE),
            menu = Color(0xFFF6FCFB),
            search = Color(0xFFFFFFFF),
            text = Color(0xFF0B262B),
            dim = Color(0xFF3F676C),
            faint = Color(0xFF6B9095),
            navBg = Color(0xFFF9FDFC),
            miniBg = Color(0xFFFFFFFF),
            line = Color(0xFF0D9488).copy(alpha = 0.13f),
            line2 = Color(0xFF0D9488).copy(alpha = 0.24f),
            npTop = Color(0xFFD2EFEA),
            npMid = Color(0xFFE3F4F2),
            npLow = Color(0xFFEEF8F7),
            defaultAccent = Color(0xFF0D9488),
            error = Color(0xFFDC2626),
            light = true,
        )
        Tone.Black -> AyanaSurfacePalette(
            bg = Color(0xFF000000),
            bgTop = Color(0xFF000000),
            surface = Color(0xFF06181E),
            surface2 = Color(0xFF0D2832),
            menu = Color(0xFF071B22),
            search = Color(0xFF0B222B),
            text = Color(0xFFEFFAF9),
            dim = Color(0xFF92BDBB),
            faint = Color(0xFF608B8A),
            navBg = Color(0xFF05151A),
            miniBg = Color(0xFF092028),
            line = Color(0xFF2DD4BF).copy(alpha = 0.16f),
            line2 = Color(0xFF2DD4BF).copy(alpha = 0.28f),
            npTop = Color(0xFF082732),
            npMid = Color(0xFF04141A),
            npLow = Color(0xFF000000),
            defaultAccent = Color(0xFF2DD4BF),
            error = Color(0xFFF87171),
            light = false,
        )
        Tone.Dark -> AyanaSurfacePalette(
            bg = Color(0xFF041217),
            bgTop = Color(0xFF082530),
            surface = Color(0xFF0A2129),
            surface2 = Color(0xFF12323D),
            menu = Color(0xFF0C2630),
            search = Color(0xFF0F2B36),
            text = Color(0xFFEFFAF9),
            dim = Color(0xFF92BDBB),
            faint = Color(0xFF608B8A),
            navBg = Color(0xFF071B22),
            miniBg = Color(0xFF0D2832),
            line = Color(0xFF2DD4BF).copy(alpha = 0.15f),
            line2 = Color(0xFF2DD4BF).copy(alpha = 0.26f),
            npTop = Color(0xFF0B303E),
            npMid = Color(0xFF061B22),
            npLow = Color(0xFF041217),
            defaultAccent = Color(0xFF2DD4BF),
            error = Color(0xFFF87171),
            light = false,
        )
    }

    LookStyle.Matcha -> when (tone) {
        Tone.Light -> AyanaSurfacePalette(
            bg = Color(0xFFF2F7F3),
            bgTop = Color(0xFFE0EFE4),
            surface = Color(0xFFFFFFFF),
            surface2 = Color(0xFFE5EFE7),
            menu = Color(0xFFF8FBF8),
            search = Color(0xFFFFFFFF),
            text = Color(0xFF11261B),
            dim = Color(0xFF496958),
            faint = Color(0xFF749182),
            navBg = Color(0xFFFAFDFB),
            miniBg = Color(0xFFFFFFFF),
            line = Color(0xFF059669).copy(alpha = 0.12f),
            line2 = Color(0xFF059669).copy(alpha = 0.22f),
            npTop = Color(0xFFDCEEE1),
            npMid = Color(0xFFE9F3EC),
            npLow = Color(0xFFF2F7F3),
            defaultAccent = Color(0xFF059669),
            error = Color(0xFFDC2626),
            light = true,
        )
        Tone.Black -> AyanaSurfacePalette(
            bg = Color(0xFF000000),
            bgTop = Color(0xFF000000),
            surface = Color(0xFF0A1A13),
            surface2 = Color(0xFF132C21),
            menu = Color(0xFF0C1E16),
            search = Color(0xFF10261C),
            text = Color(0xFFF1FAF5),
            dim = Color(0xFF99BFA9),
            faint = Color(0xFF698F79),
            navBg = Color(0xFF091711),
            miniBg = Color(0xFF0F241A),
            line = Color(0xFF34D399).copy(alpha = 0.15f),
            line2 = Color(0xFF34D399).copy(alpha = 0.26f),
            npTop = Color(0xFF0F2A1E),
            npMid = Color(0xFF081610),
            npLow = Color(0xFF000000),
            defaultAccent = Color(0xFF34D399),
            error = Color(0xFFF87171),
            light = false,
        )
        Tone.Dark -> AyanaSurfacePalette(
            bg = Color(0xFF07130E),
            bgTop = Color(0xFF0E261C),
            surface = Color(0xFF10231B),
            surface2 = Color(0xFF183328),
            menu = Color(0xFF12281F),
            search = Color(0xFF152D23),
            text = Color(0xFFF1FAF5),
            dim = Color(0xFF99BFA9),
            faint = Color(0xFF698F79),
            navBg = Color(0xFF0B1C15),
            miniBg = Color(0xFF132920),
            line = Color(0xFF34D399).copy(alpha = 0.14f),
            line2 = Color(0xFF34D399).copy(alpha = 0.25f),
            npTop = Color(0xFF123023),
            npMid = Color(0xFF0B1D15),
            npLow = Color(0xFF07130E),
            defaultAccent = Color(0xFF34D399),
            error = Color(0xFFF87171),
            light = false,
        )
    }

    LookStyle.Yozora -> when (tone) {
        Tone.Light -> AyanaSurfacePalette(
            bg = Color(0xFFF6F3EC),
            bgTop = Color(0xFFEDE6F5),
            surface = Color(0xFFFFFFFF),
            surface2 = Color(0xFFECE7DC),
            menu = Color(0xFFFAF8F3),
            search = Color(0xFFFFFFFF),
            text = Color(0xFF161B33),
            dim = Color(0xFF525A78),
            faint = Color(0xFF7B83A1),
            navBg = Color(0xFFFCFBF8),
            miniBg = Color(0xFFFFFFFF),
            line = Color(0xFF161B33).copy(alpha = 0.09f),
            line2 = Color(0xFF161B33).copy(alpha = 0.16f),
            npTop = Color(0xFFE9E0F7),
            npMid = Color(0xFFF2ECE2),
            npLow = Color(0xFFF6F3EC),
            defaultAccent = Color(0xFF7C3AED),
            error = Color(0xFFDC2626),
            light = true,
        )
        Tone.Black -> AyanaSurfacePalette(
            bg = Color(0xFF000000),
            bgTop = Color(0xFF000000),
            surface = Color(0xFF0C1022),
            surface2 = Color(0xFF151B36),
            menu = Color(0xFF0D1124),
            search = Color(0xFF12172E),
            text = Color(0xFFF4F4F9),
            dim = Color(0xFFB3B9D6),
            faint = Color(0xFF7D85A8),
            navBg = Color(0xFF0B0F20),
            miniBg = Color(0xFF111730),
            line = Color(0xFFB983FF).copy(alpha = 0.14f),
            line2 = Color(0xFFB983FF).copy(alpha = 0.24f),
            npTop = Color(0xFF151B3B),
            npMid = Color(0xFF090C1C),
            npLow = Color(0xFF000000),
            defaultAccent = Color(0xFFB983FF),
            error = Color(0xFFF87171),
            light = false,
        )
        Tone.Dark -> AyanaSurfacePalette(
            bg = Color(0xFF080B18),
            bgTop = Color(0xFF121836),
            surface = Color(0xFF11162C),
            surface2 = Color(0xFF1B2344),
            menu = Color(0xFF131934),
            search = Color(0xFF161D3A),
            text = Color(0xFFF4F4F9),
            dim = Color(0xFFB3B9D6),
            faint = Color(0xFF7D85A8),
            navBg = Color(0xFF10152B),
            miniBg = Color(0xFF161D3A),
            line = Color(0xFFB983FF).copy(alpha = 0.13f),
            line2 = Color(0xFFB983FF).copy(alpha = 0.22f),
            npTop = Color(0xFF1B2147),
            npMid = Color(0xFF0E1228),
            npLow = Color(0xFF080B18),
            defaultAccent = Color(0xFFB983FF),
            error = Color(0xFFF87171),
            light = false,
        )
    }

    LookStyle.Sakura -> when (tone) {
        Tone.Light -> AyanaSurfacePalette(
            bg = Color(0xFFFDF6F9),
            bgTop = Color(0xFFFCE5F0),
            surface = Color(0xFFFFFFFF),
            surface2 = Color(0xFFF6E4EE),
            menu = Color(0xFFFFFAFC),
            search = Color(0xFFFFFFFF),
            text = Color(0xFF2A1426),
            dim = Color(0xFF6B4C65),
            faint = Color(0xFF987792),
            navBg = Color(0xFFFFFBFE),
            miniBg = Color(0xFFFFFFFF),
            line = Color(0xFFDB2777).copy(alpha = 0.12f),
            line2 = Color(0xFFDB2777).copy(alpha = 0.22f),
            npTop = Color(0xFFFBDCEB),
            npMid = Color(0xFFFCECF4),
            npLow = Color(0xFFFDF6F9),
            defaultAccent = Color(0xFFDB2777),
            error = Color(0xFFE11D48),
            light = true,
        )
        Tone.Black -> AyanaSurfacePalette(
            bg = Color(0xFF000000),
            bgTop = Color(0xFF000000),
            surface = Color(0xFF160C20),
            surface2 = Color(0xFF231433),
            menu = Color(0xFF180D24),
            search = Color(0xFF1E112C),
            text = Color(0xFFFAF4F8),
            dim = Color(0xFFCBB6CF),
            faint = Color(0xFF927B99),
            navBg = Color(0xFF150B1F),
            miniBg = Color(0xFF1F122E),
            line = Color(0xFFF472B6).copy(alpha = 0.16f),
            line2 = Color(0xFFF472B6).copy(alpha = 0.28f),
            npTop = Color(0xFF2B123A),
            npMid = Color(0xFF14091E),
            npLow = Color(0xFF000000),
            defaultAccent = Color(0xFFF472B6),
            error = Color(0xFFFB7185),
            light = false,
        )
        Tone.Dark -> AyanaSurfacePalette(
            bg = Color(0xFF120A1A),
            bgTop = Color(0xFF271336),
            surface = Color(0xFF1E122B),
            surface2 = Color(0xFF2B1B3E),
            menu = Color(0xFF211430),
            search = Color(0xFF261737),
            text = Color(0xFFFAF4F8),
            dim = Color(0xFFCBB6CF),
            faint = Color(0xFF927B99),
            navBg = Color(0xFF1D112A),
            miniBg = Color(0xFF271838),
            line = Color(0xFFF472B6).copy(alpha = 0.16f),
            line2 = Color(0xFFF472B6).copy(alpha = 0.26f),
            npTop = Color(0xFF331645),
            npMid = Color(0xFF1C0F29),
            npLow = Color(0xFF120A1A),
            defaultAccent = Color(0xFFF472B6),
            error = Color(0xFFFB7185),
            light = false,
        )
    }

    else -> when (tone) { // LookStyle.Walkman
        Tone.Light -> AyanaSurfacePalette(
            bg = Color(0xFFECEEF2),
            bgTop = Color(0xFFE0E4EC),
            surface = Color(0xFFF9FAFB),
            surface2 = Color(0xFFDFE3EB),
            menu = Color(0xFFF5F6F8),
            search = Color(0xFFFFFFFF),
            text = Color(0xFF11141A),
            dim = Color(0xFF4B5364),
            faint = Color(0xFF767F91),
            navBg = Color(0xFFF7F8FA),
            miniBg = Color(0xFFFFFFFF),
            line = Color(0xFF11141A).copy(alpha = 0.11f),
            line2 = Color(0xFF11141A).copy(alpha = 0.20f),
            npTop = Color(0xFFDFE4EE),
            npMid = Color(0xFFE7EAEF),
            npLow = Color(0xFFECEEF2),
            defaultAccent = Color(0xFFD97706),
            error = Color(0xFFDC2626),
            light = true,
        )
        Tone.Black -> AyanaSurfacePalette(
            bg = Color(0xFF000000),
            bgTop = Color(0xFF000000),
            surface = Color(0xFF12151B),
            surface2 = Color(0xFF1C2029),
            menu = Color(0xFF141820),
            search = Color(0xFF191D26),
            text = Color(0xFFF1F3F6),
            dim = Color(0xFFA7B0C0),
            faint = Color(0xFF737C8E),
            navBg = Color(0xFF101318),
            miniBg = Color(0xFF171B23),
            line = Color(0xFFFFFFFF).copy(alpha = 0.10f),
            line2 = Color(0xFFF59E0B).copy(alpha = 0.24f),
            npTop = Color(0xFF1E232E),
            npMid = Color(0xFF0F1218),
            npLow = Color(0xFF000000),
            defaultAccent = Color(0xFFF59E0B),
            error = Color(0xFFF87171),
            light = false,
        )
        Tone.Dark -> AyanaSurfacePalette(
            bg = Color(0xFF0E1014),
            bgTop = Color(0xFF191E28),
            surface = Color(0xFF171A21),
            surface2 = Color(0xFF222733),
            menu = Color(0xFF191D26),
            search = Color(0xFF1E222D),
            text = Color(0xFFF1F3F6),
            dim = Color(0xFFA7B0C0),
            faint = Color(0xFF737C8E),
            navBg = Color(0xFF141820),
            miniBg = Color(0xFF1C212C),
            line = Color(0xFFFFFFFF).copy(alpha = 0.10f),
            line2 = Color(0xFFF59E0B).copy(alpha = 0.22f),
            npTop = Color(0xFF222836),
            npMid = Color(0xFF14171F),
            npLow = Color(0xFF0E1014),
            defaultAccent = Color(0xFFF59E0B),
            error = Color(0xFFF87171),
            light = false,
        )
    }
}

/** Builds full [Tokens] for Ayana's 3 curated Japanese themes across Dark, Black and Light modes. */
internal fun ayanaTokens(cover: CoverColors?, spec: ThemeSpec): Tokens {
    val p = paletteFor(spec.style, spec.tone)
    val rawAccent = spec.accent ?: cover?.accent ?: p.defaultAccent
    val accent = Palette.readable(rawAccent, listOf(p.surface, p.bg), 4.2, p.light)
    val onAccent = Palette.onColor(accent)
    val accentText = Palette.readable(accent, listOf(p.bg, p.surface, p.menu), 4.5, p.light)

    // Gently blend cover hue into top wash when using album cover accent, without breaking theme identity.
    val coverSeed = cover?.seed?.takeIf { spec.accent == null }
    val bgTop = when {
        spec.tone == Tone.Black -> p.bg
        spec.pages == BackdropKind.Plain -> p.bg
        spec.pages == BackdropKind.Accent -> accent.copy(alpha = if (p.light) 0.14f else 0.18f).compositeOver(p.bg)
        coverSeed != null -> lerp(p.bgTop, coverSeed, if (p.light) 0.12f else 0.22f)
        else -> p.bgTop
    }
    val npTop = when {
        spec.player == BackdropKind.Plain || spec.player == BackdropKind.Cover -> p.bg
        coverSeed != null -> lerp(p.npTop, coverSeed, if (p.light) 0.16f else 0.28f)
        else -> lerp(p.npTop, accent, if (p.light) 0.08f else 0.14f)
    }
    val npLow = if (spec.player == BackdropKind.Accent) npTop else p.npLow
    val npMid = lerp(npTop, npLow, 0.52f)
    val second = ayanaSecondaryAccent(spec.style, p.light)
    val lightsOn = spec.pages == BackdropKind.Lights && spec.tone != Tone.Black
    val playerLights = spec.player == BackdropKind.Lights
    val npText = if (p.light) p.text else Color(0xFFF6F7FB)

    return Tokens(
        bg = p.bg,
        bgTop = bgTop,
        surface = p.surface,
        surface2 = p.surface2,
        menu = p.menu,
        search = p.search,
        text = p.text,
        dim = p.dim,
        faint = p.faint,
        accent = accent,
        accentText = accentText,
        onAccent = onAccent,
        accentSoft = accent.copy(alpha = if (p.light) 0.14f else 0.20f),
        navBg = p.navBg,
        navSel = accent,
        navSelFg = onAccent,
        navFgDim = p.dim,
        miniBg = if (p.light) lerp(p.miniBg, accent, 0.04f) else lerp(p.miniBg, accent, 0.07f),
        line = p.line,
        line2 = p.line2,
        ov2 = if (p.light) Color.Black.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.13f),
        fade = p.bg.copy(alpha = 0.97f),
        chipBg = p.surface,
        chipSelBg = accent,
        chipSelFg = onAccent,
        placeholder = p.surface2.compositeOver(p.bg),
        npTop = npTop,
        npMid = npMid,
        npLow = npLow,
        npLight1 = accent.copy(alpha = if (playerLights) 0.42f else 0f),
        npLight2 = second.copy(alpha = if (playerLights) 0.34f else 0f),
        npLight3 = (cover?.seed ?: accent).copy(alpha = if (playerLights) 0.30f else 0f),
        tint1 = accent.copy(alpha = if (lightsOn) 0.26f else 0f),
        tint2 = second.copy(alpha = if (lightsOn) 0.20f else 0f),
        tint3 = (cover?.seed ?: accent).copy(alpha = if (lightsOn) 0.18f else 0f),
        npEdge = if (playerLights && !p.light) Color.Black.copy(alpha = 0.36f) else Color.Transparent,
        npShade1 = if (spec.player == BackdropKind.Cover && !p.light) Palette.coverShade(0f) else Color.Transparent,
        npShade2 = if (spec.player == BackdropKind.Cover && !p.light) Palette.coverShade(0.4f) else Color.Transparent,
        npShade3 = if (spec.player == BackdropKind.Cover && !p.light) Palette.coverShade(1f) else Color.Transparent,
        npText = npText,
        npDim = npText.copy(alpha = if (p.light) 0.72f else 0.78f),
        npTrack = npText.copy(alpha = if (p.light) 0.16f else 0.22f),
        npChip = npText.copy(alpha = if (p.light) 0.09f else 0.13f),
        onNpText = if (p.light) Color.White else p.bg,
        lit = npText,
        litGlow = if (p.light) Color.Transparent else accent.copy(alpha = 0.42f),
        press = if (p.light) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.08f),
        error = p.error,
        toastBg = if (p.light) Color(0xFF1A1F36) else p.menu,
        toastText = Color(0xFFF4F4F9),
        accentOnDark = if (p.light) Palette.readable(rawAccent, listOf(Color(0xFF1A1F36)), 4.8, light = false) else accent,
        shadow = if (p.light) 0.42f else 1f,
        light = p.light,
    )
}
