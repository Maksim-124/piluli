package ru.piluli.app.util

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import java.io.File

/**
 * Запускает системный установщик для скачанного APK.
 *
 * Тихая установка sideload-приложения невозможна: Android покажет экран
 * обновления и попросит подтверждение. Если разрешение «Установка неизвестных
 * приложений» ещё не выдано, сначала нужно открыть настройки.
 */
fun installApk(context: Context, apk: File): Boolean {
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        apk,
    )
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

fun openInstallPermissionSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        "package:${context.packageName}".toUri(),
    )
    context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

fun Context.canInstallUnknownApps(): Boolean =
    packageManager.canRequestPackageInstalls()
