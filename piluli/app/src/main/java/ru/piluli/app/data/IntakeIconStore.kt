package ru.piluli.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Внутреннее хранилище своего изображения для иконки приёма.
 * Файлы сохраняются в PNG, чтобы сохранить прозрачность.
 */
object IntakeIconStore {

    private const val DIRECTORY = "intake_icons"
    private const val MAX_SIZE = 512

    private val cache = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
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

    suspend fun import(context: Context, uri: Uri): String =
        withContext(Dispatchers.IO) {
            val bitmap = ThemeBackgroundStore.loadBitmap(context, uri, MAX_SIZE)
                ?: throw IOException("Не удалось открыть изображение")
            val directory = File(context.filesDir, DIRECTORY).apply { mkdirs() }
            val name = "icon_${System.currentTimeMillis()}.png"
            val file = File(directory, name)
            try {
                FileOutputStream(file).use { output ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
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

    fun loadBitmap(context: Context, name: String?, maxSize: Int = MAX_SIZE): Bitmap? {
        val file = file(context, name) ?: return null
        val key = "${file.absolutePath}:$maxSize"
        val cached = cache.get(key)
        if (cached != null && !cached.isRecycled) return cached
        val bitmap = runCatching { decodeFile(file, maxSize) }.getOrNull() ?: return null
        cache.put(key, bitmap)
        return bitmap
    }

    private fun decodeFile(file: File, maxSize: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val largest = maxOf(bounds.outWidth, bounds.outHeight)
        while (largest / (sample * 2) >= maxSize) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(file.absolutePath, options)
    }
}
