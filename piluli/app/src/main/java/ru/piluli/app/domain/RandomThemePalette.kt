package ru.piluli.app.domain

import kotlin.math.abs
import kotlin.math.pow
import kotlin.random.Random

data class GeneratedThemePalette(
    val light: ThemeColors,
    val dark: ThemeColors,
)

/**
 * Генератор гармоничных случайных палитр для светлой и тёмной версий темы.
 * Чистый Kotlin, результат детерминирован относительно переданного [Random].
 */
object RandomThemePalette {

    private const val MIN_TEXT_CONTRAST = 7.0

    fun generate(random: Random = Random.Default): GeneratedThemePalette {
        val baseHue = random.nextFloat() * 360f
        val secondaryHue = (baseHue + 35f + random.nextFloat() * 25f) % 360f
        val tertiaryHue = (baseHue + 145f + random.nextFloat() * 50f) % 360f

        val lightBackground = hsl(baseHue, 0.16f + random.nextFloat() * 0.10f, 0.96f)
        val lightSurface = hsl(baseHue, 0.10f + random.nextFloat() * 0.08f, 0.985f)
        val lightText = fitTextColor(
            hue = baseHue,
            saturation = 0.22f,
            startLightness = 0.14f,
            direction = -0.02f,
            backgrounds = listOf(lightBackground, lightSurface),
        )
        val light = ThemeColors(
            background = lightBackground,
            surface = lightSurface,
            primary = hsl(baseHue, 0.52f, 0.38f),
            secondary = hsl(secondaryHue, 0.42f, 0.40f),
            tertiary = hsl(tertiaryHue, 0.50f, 0.38f),
            text = lightText,
            outline = hsl(baseHue, 0.18f, 0.58f),
        )

        val darkBackground = hsl(baseHue, 0.22f, 0.08f)
        val darkSurface = hsl(baseHue, 0.18f + random.nextFloat() * 0.08f, 0.13f)
        val darkText = fitTextColor(
            hue = baseHue,
            saturation = 0.15f,
            startLightness = 0.93f,
            direction = 0.02f,
            backgrounds = listOf(darkBackground, darkSurface),
        )
        val dark = ThemeColors(
            background = darkBackground,
            surface = darkSurface,
            primary = hsl(baseHue, 0.55f, 0.72f),
            secondary = hsl(secondaryHue, 0.45f, 0.72f),
            tertiary = hsl(tertiaryHue, 0.55f, 0.72f),
            text = darkText,
            outline = hsl(baseHue, 0.20f, 0.55f),
        )
        return GeneratedThemePalette(light = light, dark = dark)
    }

    private fun fitTextColor(
        hue: Float,
        saturation: Float,
        startLightness: Float,
        direction: Float,
        backgrounds: List<String>,
    ): String {
        var lightness = startLightness
        repeat(60) {
            val candidate = hsl(hue, saturation, lightness.coerceIn(0f, 1f))
            if (backgrounds.all { contrast(candidate, it) >= MIN_TEXT_CONTRAST }) {
                return candidate
            }
            lightness += direction
        }
        return if (direction < 0f) "#000000" else "#FFFFFF"
    }

    private fun hsl(hue: Float, saturation: Float, lightness: Float): String {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val l = lightness.coerceIn(0f, 1f)
        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = l - c / 2f
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((r1 + m) * 255f).toInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).toInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).toInt().coerceIn(0, 255)
        return String.format(java.util.Locale.ROOT, "#%02X%02X%02X", r, g, b)
    }

    private fun contrast(first: String, second: String): Double {
        val l1 = luminance(first)
        val l2 = luminance(second)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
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
