package ru.piluli.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.annotation.RequiresApi
import androidx.core.graphics.scale
import androidx.exifinterface.media.ExifInterface
import ru.piluli.app.util.BackgroundBlur
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Копирует выбранное пользователем изображение во внутреннее хранилище,
 * уменьшает его и сохраняет как JPEG. Так фон не зависит от временного
 * разрешения на URI и не занимает десятки мегабайт в памяти.
 */
object ThemeBackgroundStore {

    private const val DIRECTORY = "theme_backgrounds"
    private const val MAX_DIMENSION = 1920
    private const val JPEG_QUALITY = 88

    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun file(context: Context, name: String?): File? {
        if (name.isNullOrBlank() || name.contains('/') || name.contains("..")) return null
        val file = File(File(context.filesDir, DIRECTORY), name)
        return file.takeIf { it.isFile }
    }

    fun delete(context: Context, name: String?) {
        val target = file(context, name) ?: return
        val prefix = "${target.absolutePath}:"
        cache.snapshot().keys
            .filter { it.startsWith(prefix) }
            .forEach { cache.remove(it) }
        target.delete()
    }

    suspend fun import(context: Context, themeId: String, uri: Uri): String =
        withContext(Dispatchers.IO) {
            val bitmap = decodeUri(context, uri, MAX_DIMENSION)
                ?: throw IOException("Не удалось открыть изображение")
            val directory = File(context.filesDir, DIRECTORY).apply { mkdirs() }
            val safeId = themeId.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val name = "${safeId}_${System.currentTimeMillis()}.jpg"
            val file = File(directory, name)
            try {
                FileOutputStream(file).use { output ->
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) {
                        throw IOException("Не удалось сохранить изображение")
                    }
                }
            } catch (error: Throwable) {
                file.delete()
                throw error
            } finally {
                bitmap.recycle()
            }
            name
        }

    fun loadBitmap(context: Context, name: String?, maxDimension: Int = MAX_DIMENSION): Bitmap? {
        val file = file(context, name) ?: return null
        val key = "${file.absolutePath}:$maxDimension"
        val cached = cache.get(key)
        if (cached != null && !cached.isRecycled) return cached
        val bitmap = runCatching { decodeFile(file, maxDimension) }.getOrNull() ?: return null
        cache.put(key, bitmap)
        return bitmap
    }

    fun loadBitmap(context: Context, uri: Uri, maxDimension: Int = MAX_DIMENSION): Bitmap? =
        runCatching { decodeUri(context, uri, maxDimension) }.getOrNull()

    /**
     * Размывает копию изображения. Исходный bitmap не изменяется и не
     * перерабатывается: он может лежать в кэше.
     */
    fun blurBitmap(
        source: Bitmap,
        blur: Float,
        checkActive: () -> Unit = {},
    ): Bitmap {
        val width = source.width
        val height = source.height
        val pixels = IntArray(width * height)
        source.getPixels(pixels, 0, width, 0, 0, width, height)
        val radius = BackgroundBlur.radiusFor(width, height, blur)
        val blurred = BackgroundBlur.blurPixels(pixels, width, height, radius, checkActive)
        checkActive()
        return Bitmap.createBitmap(blurred, width, height, Bitmap.Config.ARGB_8888)
    }

    /** Загружает фон с учётом размытия; результат кэшируется по шагу размытия. */
    fun loadBlurredBitmap(
        context: Context,
        name: String?,
        blur: Float,
        maxDimension: Int = MAX_DIMENSION,
    ): Bitmap? {
        val step = BackgroundBlur.quantize(blur)
        if (step <= 0f) return loadBitmap(context, name, maxDimension)
        val file = file(context, name) ?: return null
        val sourceMax = minOf(maxDimension, 1440)
        val key = "${file.absolutePath}:$sourceMax:blur:$step"
        val cached = cache.get(key)
        if (cached != null && !cached.isRecycled) return cached
        val source = loadBitmap(context, name, sourceMax) ?: return null
        val blurred = blurBitmap(source, step)
        cache.put(key, blurred)
        return blurred
    }

    private fun decodeUri(context: Context, uri: Uri, maxDimension: Int): Bitmap? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            decodeWithImageDecoder(context, uri, maxDimension)
        } else {
            decodeLegacy(context, uri, maxDimension)
        }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeWithImageDecoder(
        context: Context,
        uri: Uri,
        maxDimension: Int,
    ): Bitmap? {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val width = info.size.width
            val height = info.size.height
            val largest = max(width, height)
            if (largest > maxDimension) {
                val scale = maxDimension.toFloat() / largest
                decoder.setTargetSize(
                    (width * scale).roundToInt().coerceAtLeast(1),
                    (height * scale).roundToInt().coerceAtLeast(1),
                )
            }
        }
    }

    private fun decodeLegacy(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
        }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        val rotated = rotateFromExif(context, uri, decoded)
        return scaleDown(rotated, maxDimension)
    }

    private fun rotateFromExif(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }
        if (matrix.isIdentity) return bitmap
        val rotated = Bitmap.createBitmap(
            bitmap,
            0,
            0,
            bitmap.width,
            bitmap.height,
            matrix,
            true,
        )
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    private fun decodeFile(file: File, maxDimension: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
        return scaleDown(decoded, maxDimension)
    }

    private fun sampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var sample = 1
        val largest = max(width, height)
        while (largest / (sample * 2) >= maxDimension) {
            sample *= 2
        }
        return sample
    }

    private fun scaleDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDimension) return bitmap
        val scale = maxDimension.toFloat() / largest
        val scaled = bitmap.scale(
            (bitmap.width * scale).roundToInt().coerceAtLeast(1),
            (bitmap.height * scale).roundToInt().coerceAtLeast(1),
        )
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }
}
