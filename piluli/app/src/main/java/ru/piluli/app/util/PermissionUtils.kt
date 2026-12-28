package ru.piluli.app.util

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

fun openFullScreenIntentSettings(context: Context) {
    if (Build.VERSION.SDK_INT < 34) {
        openAppSettings(context)
        return
    }
    val intent = Intent(
        Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
        "package:${context.packageName}".toUri(),
    )
    context.startSafely(intent, fallback = { openNotificationSettings(context) })
}

fun openAutostartSettings(context: Context) {
    val intents = listOf(
        Intent().setComponent(
            android.content.ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity",
            ),
        ),
        Intent("miui.intent.action.OP_AUTO_START").addCategory(Intent.CATEGORY_DEFAULT),
    )
    for (intent in intents) {
        val resolved = runCatching {
            context.packageManager.resolveActivity(intent, 0) != null
        }.getOrDefault(false)
        if (!resolved) continue
        if (context is Activity) {
            val started = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (started) return
        } else {
            val started = runCatching {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
            if (started) return
        }
    }
    openAppSettings(context)
}

fun openLockScreenNotificationSettings(context: Context) {
    openNotificationSettings(context)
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
