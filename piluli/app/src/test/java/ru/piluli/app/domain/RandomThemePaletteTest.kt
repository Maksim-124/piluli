package ru.piluli.app.domain

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RandomThemePaletteTest {

    private val hex = Regex("^#[0-9A-F]{6}$")

    @Test
    fun allColorsUseHexFormat() {
        val palette = RandomThemePalette.generate(Random(7))
        for (theme in listOf(palette.light, palette.dark)) {
            listOf(
                theme.background, theme.surface, theme.primary,
                theme.secondary, theme.tertiary, theme.text, theme.outline,
            ).forEach { color ->
                assertTrue("Bad color $color", hex.matches(color))
            }
        }
    }

    @Test
    fun textHasHighContrastOnBackgroundAndSurface() {
        for (seed in 0..30) {
            val palette = RandomThemePalette.generate(Random(seed))
            for (theme in listOf(palette.light, palette.dark)) {
                assertTrue(contrast(theme.text, theme.background) >= 7.0)
                assertTrue(contrast(theme.text, theme.surface) >= 7.0)
            }
        }
    }

    @Test
    fun accentsAreDistinctInBothVersions() {
        val palette = RandomThemePalette.generate(Random(42))
        for (theme in listOf(palette.light, palette.dark)) {
            assertNotEquals(theme.primary, theme.secondary)
            assertNotEquals(theme.primary, theme.tertiary)
            assertNotEquals(theme.secondary, theme.tertiary)
            assertNotEquals(theme.background, theme.surface)
        }
    }

    @Test
    fun sameSeedProducesSamePalette() {
        assertEquals(
            RandomThemePalette.generate(Random(123)),
            RandomThemePalette.generate(Random(123)),
        )
    }

    @Test
    fun differentSeedsProduceDifferentPalettes() {
        assertNotEquals(
            RandomThemePalette.generate(Random(1)),
            RandomThemePalette.generate(Random(2)),
        )
    }

    private fun contrast(first: String, second: String): Double {
        val l1 = luminance(first)
        val l2 = luminance(second)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun luminance(hex: String): Double {
        val value = hex.removePrefix("#").toInt(16)
        val r = channel((value shr 16) and 0xFF)
        val g = channel((value shr 8) and 0xFF)
        val b = channel(value and 0xFF)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun channel(value: Int): Double {
        val srgb = value / 255.0
        return if (srgb <= 0.03928) srgb / 12.92 else ((srgb + 0.055) / 1.055).pow(2.4)
    }
}
