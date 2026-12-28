package ru.piluli.app.util

import kotlin.math.roundToInt

/**
 * Кроссплатформенное размытие фонового изображения: чистый Kotlin, без
 * Android-зависимостей (тестируется JVM unit-тестами и работает на API < 31).
 */
object BackgroundBlur {

    /** Доля от меньшей стороны изображения, задающая максимальный радиус. */
    const val MAX_RADIUS_FRACTION = 0.12f

    private const val QUANTIZE_STEPS = 20f

    /** Ограничивает размытие 0..1 и квантует шагом 0.05 (20 уровней). */
    fun quantize(blur: Float): Float {
        if (blur.isNaN()) return 0f
        val clamped = blur.coerceIn(0f, 1f)
        return (clamped * QUANTIZE_STEPS).roundToInt() / QUANTIZE_STEPS
    }

    /** Радиус размытия в пикселях; для некорректных размеров — 0. */
    fun radiusFor(width: Int, height: Int, blur: Float): Int {
        if (width <= 0 || height <= 0) return 0
        val step = quantize(blur)
        if (step <= 0f) return 0
        return (step * minOf(width, height) * MAX_RADIUS_FRACTION).roundToInt()
    }

    /**
     * Быстрый разделимый box blur: горизонтальный и вертикальный проход,
     * две итерации для мягкости. O(width * height), края clamp-to-edge,
     * alpha сохраняется. Исходный массив не изменяется.
     *
     * RGB усредняется без premultiply, так как фон — непрозрачный JPEG/фото;
     * alpha переносится из исходного пикселя без изменений.
     *
     * [checkActive] вызывается перед обработкой каждой строки/столбца и может
     * прервать расчёт (например, исключением отмены корутины).
     */
    fun blurPixels(
        pixels: IntArray,
        width: Int,
        height: Int,
        radius: Int,
        checkActive: () -> Unit = {},
    ): IntArray {
        if (radius <= 0 || width <= 0 || height <= 0 || pixels.size < width * height) {
            return pixels.copyOf()
        }
        val count = width * height
        val current = pixels.copyOf(count)
        val buffer = IntArray(count)
        // Два прохода сглаживают ступеньки box blur.
        repeat(2) {
            boxBlurPass(current, buffer, width, height, radius, horizontal = true, checkActive)
            boxBlurPass(buffer, current, width, height, radius, horizontal = false, checkActive)
        }
        return current
    }

    private fun boxBlurPass(
        src: IntArray,
        dst: IntArray,
        width: Int,
        height: Int,
        radius: Int,
        horizontal: Boolean,
        checkActive: () -> Unit,
    ) {
        val lineCount = if (horizontal) height else width
        val lineLength = if (horizontal) width else height
        val stride = if (horizontal) 1 else width
        val window = radius * 2 + 1
        for (line in 0 until lineCount) {
            checkActive()
            val base = if (horizontal) line * width else line
            var sumR = 0
            var sumG = 0
            var sumB = 0
            for (offset in -radius..radius) {
                val pos = offset.coerceIn(0, lineLength - 1)
                val color = src[base + pos * stride]
                sumR += (color ushr 16) and 0xFF
                sumG += (color ushr 8) and 0xFF
                sumB += color and 0xFF
            }
            for (pos in 0 until lineLength) {
                val targetIndex = base + pos * stride
                val alpha = src[targetIndex] ushr 24
                dst[targetIndex] = (alpha shl 24) or
                    ((sumR + window / 2) / window shl 16) or
                    ((sumG + window / 2) / window shl 8) or
                    ((sumB + window / 2) / window)
                val outPos = (pos - radius).coerceIn(0, lineLength - 1)
                val inPos = (pos + radius + 1).coerceIn(0, lineLength - 1)
                val outColor = src[base + outPos * stride]
                val inColor = src[base + inPos * stride]
                sumR += ((inColor ushr 16) and 0xFF) - ((outColor ushr 16) and 0xFF)
                sumG += ((inColor ushr 8) and 0xFF) - ((outColor ushr 8) and 0xFF)
                sumB += (inColor and 0xFF) - (outColor and 0xFF)
            }
        }
    }
}
