package io.github.grapedjuice.ytmrs.ui.ayana

import io.github.grapedjuice.ytmrs.ui.Look
import io.github.grapedjuice.ytmrs.ui.LookMode
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.Palette
import io.github.grapedjuice.ytmrs.ui.specOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AyanaV21ThemeAndUiTest {

    @Test
    fun coolSpectrumThemes_registeredAndProduceDistinctTokensAcrossAllModes() {
        assertEquals(listOf(LookStyle.Aozora, LookStyle.Shinkai, LookStyle.Matcha), LookStyle.coolThemes)
        assertEquals(6, LookStyle.entries.count { it.isAyana })

        val accents = mutableSetOf<Int>()
        for (style in LookStyle.coolThemes) {
            assertTrue(style.isAyana)
            assertEquals(style, LookStyle.of(style.id))
            assertTrue(style.kanjiBadge.isNotBlank())
            assertTrue(kanjiVerticalFor(style).contains("\n"))

            val dark = Palette.tokens(null, specOf(Look(mode = LookMode.Dark, style = style), systemDark = true))
            val black = Palette.tokens(null, specOf(Look(mode = LookMode.Black, style = style), systemDark = true))
            val light = Palette.tokens(null, specOf(Look(mode = LookMode.Light, style = style), systemDark = false))

            assertTrue(!dark.light && !black.light && light.light)
            assertNotEquals(dark.bg, light.bg)
            assertEquals(0xFF000000.toInt(), black.bg.value.shr(32).toInt())
            accents.add(dark.accent.hashCode())
        }
        // All 3 cool themes have distinct signature accents
        assertEquals(3, accents.size)
    }

    @Test
    fun ambientParticlesPreference_defaultsEnabled() {
        val look = Look()
        assertTrue(look.ambientParticles)
    }
}
