package ru.piluli.app.util

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.piluli.app.domain.CustomTheme
import ru.piluli.app.domain.ThemeColors
import kotlin.math.roundToInt

class BackgroundBlurTest {

    private fun argb(alpha: Int, red: Int, green: Int, blue: Int): Int =
        (alpha shl 24) or (red shl 16) or (green shl 8) or blue

    private fun alpha(color: Int): Int = (color ushr 24) and 0xFF

    private fun red(color: Int): Int = (color ushr 16) and 0xFF

    @Test
    fun quantizeClampsAndRoundsToSteps() {
        assertEquals(0f, BackgroundBlur.quantize(-1f), 0f)
        assertEquals(0f, BackgroundBlur.quantize(0f), 0f)
        assertEquals(0.05f, BackgroundBlur.quantize(0.04f), 0f)
        assertEquals(0.1f, BackgroundBlur.quantize(0.08f), 0f)
        assertEquals(0.5f, BackgroundBlur.quantize(0.52f), 0f)
        assertEquals(1f, BackgroundBlur.quantize(1f), 0f)
        assertEquals(1f, BackgroundBlur.quantize(2f), 0f)
        assertEquals(0f, BackgroundBlur.quantize(Float.NaN), 0f)
    }

    @Test
    fun radiusForGrowsWithBlurAndValidatesSize() {
        assertEquals(0, BackgroundBlur.radiusFor(1000, 800, 0f))
        assertEquals(0, BackgroundBlur.radiusFor(0, 800, 1f))
        assertEquals(0, BackgroundBlur.radiusFor(1000, -1, 1f))
        val small = BackgroundBlur.radiusFor(1000, 800, 0.25f)
        val large = BackgroundBlur.radiusFor(1000, 800, 0.75f)
        assertTrue(small > 0)
        assertTrue(large > small)
        val max = BackgroundBlur.radiusFor(1000, 800, 1f)
        assertEquals((800 * BackgroundBlur.MAX_RADIUS_FRACTION).roundToInt(), max)
    }

    @Test
    fun blurDoesNotModifySourceArray() {
        val width = 7
        val height = 5
        val source = IntArray(width * height) { index ->
            argb(255, (index * 13) and 0xFF, (index * 29) and 0xFF, (index * 47) and 0xFF)
        }
        val snapshot = source.copyOf()
        val result = BackgroundBlur.blurPixels(source, width, height, 3)
        assertArrayEquals(snapshot, source)
        assertTrue(!snapshot.contentEquals(result))
    }

    @Test
    fun checkActiveStopsBlurring() {
        val pixels = IntArray(100) { argb(255, 120, 80, 40) }
        var checks = 0
        val outcome = runCatching {
            BackgroundBlur.blurPixels(pixels, 10, 10, 2) {
                checks++
                if (checks >= 3) throw IllegalStateException("cancelled")
            }
        }
        assertTrue(outcome.isFailure)
        assertEquals(3, checks)
    }

    @Test
    fun blurWithZeroRadiusReturnsCopy() {
        val source = intArrayOf(
            argb(255, 255, 0, 0),
            argb(255, 0, 255, 0),
            argb(255, 0, 0, 255),
            argb(255, 255, 255, 255),
        )
        val result = BackgroundBlur.blurPixels(source, 2, 2, 0)
        assertArrayEquals(source, result)
        result[0] = argb(255, 0, 0, 0)
        assertEquals(argb(255, 255, 0, 0), source[0])
    }

    @Test
    fun homogeneousImageStaysHomogeneousWithAlpha() {
        val color = argb(200, 40, 120, 200)
        val pixels = IntArray(25) { color }
        val result = BackgroundBlur.blurPixels(pixels, 5, 5, 2)
        result.forEach { assertEquals(color, it) }
    }

    @Test
    fun brightPixelSpreadsAndCenterGetsDimmer() {
        val width = 11
        val height = 11
        val dark = argb(255, 20, 20, 20)
        val bright = argb(255, 255, 255, 255)
        val pixels = IntArray(width * height) { dark }
        val center = (height / 2) * width + width / 2
        pixels[center] = bright

        val result = BackgroundBlur.blurPixels(pixels, width, height, 2)
        val centerOut = result[center]
        assertTrue(red(centerOut) < red(bright))
        assertTrue(red(centerOut) > red(dark))
        val neighbor = result[center + 1]
        assertTrue(red(neighbor) > red(dark))
        assertEquals(255, alpha(centerOut))
        assertEquals(255, alpha(neighbor))
    }

    @Test
    fun preservesPerPixelAlpha() {
        val width = 5
        val height = 5
        val pixels = IntArray(width * height) { index ->
            argb(
                (index % 2) * 255,
                (index * 10) and 0xFF,
                (index * 20) and 0xFF,
                (index * 30) and 0xFF,
            )
        }
        val result = BackgroundBlur.blurPixels(pixels, width, height, 2)
        for (index in pixels.indices) {
            assertEquals(alpha(pixels[index]), alpha(result[index]))
        }
    }

    @Test
    fun emptyAndInvalidInputsDoNotFail() {
        val empty = IntArray(0)
        assertArrayEquals(empty, BackgroundBlur.blurPixels(empty, 0, 0, 3))
        val pixels = intArrayOf(argb(255, 255, 0, 0), argb(255, 0, 0, 255))
        assertArrayEquals(pixels, BackgroundBlur.blurPixels(pixels, 0, 5, 2))
        assertArrayEquals(pixels, BackgroundBlur.blurPixels(pixels, 5, -1, 2))
    }

    @Test
    fun customThemeDefaultsToNoBlur() {
        val colors = ThemeColors(
            background = "#FFFFFF",
            surface = "#FFFFFF",
            primary = "#000000",
            secondary = "#000000",
            tertiary = "#000000",
            text = "#000000",
            outline = "#000000",
        )
        val theme = CustomTheme(
            id = "test",
            name = "Test",
            light = colors,
            dark = colors,
        )
        assertEquals(0f, theme.backgroundBlur, 0f)
    }
}
