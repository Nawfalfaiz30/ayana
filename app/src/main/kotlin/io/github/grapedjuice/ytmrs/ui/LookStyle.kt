package io.github.grapedjuice.ytmrs.ui

import androidx.annotation.StringRes
import io.github.grapedjuice.ytmrs.R

/**
 * The looks the app has, picked in Settings › Theme. What is drawn asks for the one in use
 * with `LocalSpec.current.style`; [id] is what is saved.
 */
enum class LookStyle(val id: String, @param:StringRes val title: Int, @param:StringRes val detail: Int) {
    /** Dominant sky & cobalt blue (Light: Aozora Mist), crisp summer-sky Japanese palette. */
    Aozora("aozora", R.string.look_aozora, R.string.look_aozora_detail),

    /** Deep abyssal ocean teal & cyan (Light: Shinkai Pearl), sharper oceanic telemetry look. */
    Shinkai("shinkai", R.string.look_shinkai, R.string.look_shinkai_detail),

    /** Calm Kyoto emerald & matcha green (Light: Matcha Washi), ultra eye-friendly night palette. */
    Matcha("matcha", R.string.look_matcha, R.string.look_matcha_detail),

    /** Midnight indigo & soft amethyst (Light: Washi Daylight), Ayana's twilight signature look. */
    Yozora("yozora", R.string.look_yozora, R.string.look_yozora_detail),

    /** Translucent sakura-plum frosted surfaces with optional character accent. */
    Sakura("sakura", R.string.look_sakura, R.string.look_sakura_detail),

    /** Sharp Japanese Hi-Fi metallic edges, amber LED highlights, and spinning CD disc cover. */
    Walkman("walkman", R.string.look_walkman, R.string.look_walkman_detail),

    /** Classic pure-black Aeri look with the playing cover's colors. */
    Aeri("aeri", R.string.look_aeri, R.string.look_aeri_detail),

    /** Material 3 in the wallpaper's colors. */
    Material("material", R.string.look_material, R.string.look_material_detail),

    /** Clear glass bars, sheets and buttons over the cover's colors. */
    Glass("glass", R.string.look_glass, R.string.look_glass_detail);

    /** True for Ayana's six curated Japanese themes. */
    val isAyana: Boolean get() = this == Aozora || this == Shinkai || this == Matcha || this == Yozora || this == Sakura || this == Walkman

    /** True for looks that use the translucent frosted glass backdrop pipeline (Liquid Glass and Sakura Glass). */
    val usesGlass: Boolean get() = this == Glass || this == Sakura

    companion object {
        /** Ayana's three cool-spectrum Japanese themes shown in row 1 of Theme Settings. */
        val coolThemes: List<LookStyle> = listOf(Aozora, Shinkai, Matcha)

        /** Ayana's three twilight/Hi-Fi Japanese themes shown in row 2 of Theme Settings. */
        val ayanaThemes: List<LookStyle> = listOf(Yozora, Sakura, Walkman)

        /** Classic and platform looks shown in row 3 of Theme Settings. */
        val classicThemes: List<LookStyle> = listOf(Aeri, Material, Glass)

        /** The one saved as [id]; [Yozora] for any other. */
        fun of(id: String?): LookStyle = entries.firstOrNull { it.id == id } ?: Yozora
    }
}
