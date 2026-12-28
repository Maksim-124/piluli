package ru.piluli.app.util

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.net.toUri

fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        "package:${context.packageName}".toUri(),
    )
    context.startSafely(intent)
}

fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }
    context.startSafely(intent, fallback = { openAppSettings(context) })
}

fun openNotificationChannelSettings(context: Context, channelId: String) {
    val intent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
    }
    context.startSafely(intent, fallback = { openNotificationSettings(context) })
}

fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT < 31) {
        openAppSettings(context)
        return
    }
    val intent = Intent(
        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
        "package:${context.packageName}".toUri(),
    )
    context.startSafely(intent, fallback = { openAppSettings(context) })
}

// Приложение — трекер лекарств: запрос исключения из оптимизации батареи нужен,
// чтобы системные будильники напоминаний срабатывали вовремя.
@SuppressLint("BatteryLife")
fun requestIgnoreBatteryOptimizations(context: Context) {
    val directIntent = Intent(
        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        "package:${context.packageName}".toUri(),
    )
    val started = context.startSafely(directIntent)
    if (!started) openBatteryOptimizationSettings(context)
}

fun openBatteryOptimizationSettings(context: Context) {
    context.startSafely(
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
        fallback = { openAppSettings(context) },
    )
}

private fun Context.startSafely(intent: Intent, fallback: (() -> Unit)? = null): Boolean {
    if (this !is Activity) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        startActivity(intent)
        true
    }.getOrElse {
        fallback?.invoke()
        false
    }
}
