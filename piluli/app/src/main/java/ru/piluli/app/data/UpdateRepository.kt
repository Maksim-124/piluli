package ru.piluli.app.data

import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import ru.piluli.app.BuildConfig
import ru.piluli.app.domain.UpdateInfo

class UpdateRepository {

    suspend fun fetchManifest(url: String): Result<UpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            check(url.startsWith("https://") || BuildConfig.DEBUG) {
                "Обновления разрешены только по HTTPS"
            }
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 15_000
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (connection.responseCode !in 200..299) {
                    error(
                        if (connection.responseCode == 404) {
                            "Манифест обновлений не найден (HTTP 404)"
                        } else {
                            "HTTP ${connection.responseCode}"
                        },
                    )
                }
                connection.requireSecure()
                val text = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(text)
                val apkUrl = json.getString("apkUrl")
                check(apkUrl.startsWith("https://") || BuildConfig.DEBUG) {
                    "APK должен скачиваться по HTTPS"
                }
                UpdateInfo(
                    versionCode = json.getInt("versionCode"),
                    versionName = json.getString("versionName"),
                    apkUrl = apkUrl,
                    sha256 = json.getString("sha256").lowercase(),
                    sizeBytes = json.optLong("sizeBytes", 0L),
                    notes = json.optString("notes", ""),
                )
            } finally {
                connection.disconnect()
            }
        }
    }

    suspend fun download(
        info: UpdateInfo,
        target: File,
        onProgress: (Float) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            target.parentFile?.mkdirs()
            val connection = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 60_000
                instanceFollowRedirects = true
                requestMethod = "GET"
            }
            try {
                if (connection.responseCode !in 200..299) {
                    error(
                        if (connection.responseCode == 404) {
                            "Файл обновления не найден (HTTP 404)"
                        } else {
                            "HTTP ${connection.responseCode}"
                        },
                    )
                }
                connection.requireSecure()
                val total = connection.contentLengthLong.takeIf { it > 0 } ?: info.sizeBytes
                var downloaded = 0L
                connection.inputStream.use { input ->
                    target.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (total > 0) {
                                onProgress((downloaded.toFloat() / total).coerceIn(0f, 1f))
                            }
                        }
                        output.flush()
                    }
                }
                val actual = sha256(target)
                check(actual.equals(info.sha256, ignoreCase = true)) {
                    target.delete()
                    "SHA-256 не совпадает"
                }
                onProgress(1f)
                target
            } finally {
                connection.disconnect()
            }
        }
    }

    /**
     * После редиректов проверяем фактический URL: release-сборка не должна
     * скачивать манифест или APK по HTTP.
     */
    private fun HttpURLConnection.requireSecure() {
        check(url.protocol == "https" || BuildConfig.DEBUG) {
            "Обновления разрешены только по HTTPS"
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
