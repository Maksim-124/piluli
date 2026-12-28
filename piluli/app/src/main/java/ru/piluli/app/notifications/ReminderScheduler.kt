package ru.piluli.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import ru.piluli.app.MainActivity
import ru.piluli.app.data.DiagnosticLogger
import ru.piluli.app.domain.DiagnosticEventType

/**
 * Старый однокурсовый планировщик 1.2.0. Новые напоминания планирует
 * [ScheduleEngine] для каждого курса отдельно. Здесь остались только тестовое
 * уведомление и отмена «хвостов» старого планировщика после обновления.
 */
class ReminderScheduler(
    context: Context,
    private val diagnosticLogger: DiagnosticLogger,
) {

    companion object {
        private const val REQUEST_DAILY = 2001
        private const val REQUEST_CATCH_UP = 2002
        private const val REQUEST_REPEAT = 2003
        private const val REQUEST_TEST = 2004
        private const val REQUEST_SHOW_ALARM = 2005
    }

    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    fun scheduleTest(delayMillis: Long = 8_000L) {
        scheduleAlarm(
            triggerAtMillis = System.currentTimeMillis() + delayMillis,
            targetEpochDay = LocalDate.now().toEpochDay(),
            repeatIndex = 0,
            requestCode = REQUEST_TEST,
            isTest = true,
        )
    }

    fun cancelDaily() = cancel(REQUEST_DAILY)

    fun cancelCatchUp() = cancel(REQUEST_CATCH_UP)

    fun cancelRepeat() = cancel(REQUEST_REPEAT)

    fun cancelTest() = cancel(REQUEST_TEST)

    fun cancelAll() {
        cancelDaily()
        cancelCatchUp()
        cancelRepeat()
        cancelTest()
    }

    private fun scheduleAlarm(
        triggerAtMillis: Long,
        targetEpochDay: Long,
        repeatIndex: Int,
        requestCode: Int,
        isTest: Boolean,
    ) {
        val intent = Intent(appContext, ReminderReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_TARGET_EPOCH_DAY, targetEpochDay)
            putExtra(NotificationHelper.EXTRA_REPEAT_INDEX, repeatIndex)
            putExtra(NotificationHelper.EXTRA_IS_TEST, isTest)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val exactAllowed = Build.VERSION.SDK_INT < 31 || alarmManager.canScheduleExactAlarms()
        diagnosticLogger.log(
            if (isTest) DiagnosticEventType.TEST_SCHEDULED else DiagnosticEventType.ALARM_SCHEDULED,
            buildString {
                append("id=")
                append(requestCode)
                append(" target=")
                append(LocalDate.ofEpochDay(targetEpochDay))
                append(" repeat=")
                append(repeatIndex)
                append(" at=")
                append(
                    Instant.ofEpochMilli(triggerAtMillis)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDateTime(),
                )
                append(" exact=")
                append(exactAllowed)
                append(" mode=")
                append(if (exactAllowed) "alarm-clock" else "inexact")
            },
        )

        try {
            if (!exactAllowed) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            } else {
                /*
                 * setAlarmClock — самый сильный точный будильник Android.
                 * В отличие от setExactAndAllowWhileIdle, MagicOS/Honor не
                 * откладывает его до разблокировки телефона, а показывает
                 * ближайший будильник в системном статусе.
                 */
                val showIntent = PendingIntent.getActivity(
                    appContext,
                    REQUEST_SHOW_ALARM,
                    Intent(appContext, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    pendingIntent,
                )
            }
        } catch (_: SecurityException) {
            diagnosticLogger.log(
                DiagnosticEventType.NOTIFICATION_BLOCKED,
                "Нет разрешения на точный будильник, использую неточный fallback",
            )
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
        }
    }

    private fun cancel(requestCode: Int) {
        val intent = Intent(appContext, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }
}
