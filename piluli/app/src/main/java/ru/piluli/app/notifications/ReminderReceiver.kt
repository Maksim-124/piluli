package ru.piluli.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.piluli.app.PiluliApplication
import ru.piluli.app.domain.CourseCalendar
import ru.piluli.app.domain.DiagnosticEventType

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as PiluliApplication
        val targetEpochDay = intent.getLongExtra(
            NotificationHelper.EXTRA_TARGET_EPOCH_DAY,
            LocalDate.now().toEpochDay(),
        )
        val repeatIndex = intent.getIntExtra(NotificationHelper.EXTRA_REPEAT_INDEX, 0)
        val isTest = intent.getBooleanExtra(NotificationHelper.EXTRA_IS_TEST, false)

        CoroutineScope(Dispatchers.IO).launch {
            val diagnostics = app.container.diagnosticsRepository
            try {
                diagnostics.log(
                    DiagnosticEventType.ALARM_FIRED,
                    "target=${LocalDate.ofEpochDay(targetEpochDay)} repeat=$repeatIndex test=$isTest",
                )

                if (isTest) {
                    val shown = app.container.notificationHelper.showTest()
                    diagnostics.log(
                        if (shown) DiagnosticEventType.NOTIFICATION_POSTED
                        else DiagnosticEventType.NOTIFICATION_BLOCKED,
                        "Тестовое уведомление",
                    )
                    return@launch
                }

                val settings = app.container.settingsRepository.current()
                if (!settings.onboardingCompleted) {
                    diagnostics.log(
                        DiagnosticEventType.OTHER,
                        "Онбординг не завершён, напоминание пропущено",
                    )
                    return@launch
                }

                val targetDate = LocalDate.ofEpochDay(targetEpochDay)
                if (targetDate < settings.startDate) {
                    diagnostics.log(
                        DiagnosticEventType.OTHER,
                        "Дата $targetDate раньше начала курса, напоминание пропущено",
                    )
                    return@launch
                }

                if (app.container.intakeRepository.isTaken(targetDate)) {
                    diagnostics.log(
                        DiagnosticEventType.OTHER,
                        "День $targetDate уже отмечен, уведомление отменено",
                    )
                    app.container.notificationHelper.cancelReminder()
                    app.container.reminderScheduler.cancelRepeat()
                    app.container.reminderScheduler.scheduleNext()
                    return@launch
                }

                val dayInCourse = CourseCalendar.dayInCourse(targetDate, settings.startDate)
                val shown = app.container.notificationHelper.showReminder(
                    targetEpochDay = targetEpochDay,
                    dayInCourse = dayInCourse,
                    repeatIndex = repeatIndex,
                )
                diagnostics.log(
                    if (shown) DiagnosticEventType.NOTIFICATION_POSTED
                    else DiagnosticEventType.NOTIFICATION_BLOCKED,
                    "target=$targetDate day=$dayInCourse repeat=$repeatIndex",
                )

                if (shown && settings.repeatsEnabled && repeatIndex < ReminderScheduler.MAX_REPEATS) {
                    app.container.reminderScheduler.scheduleSnooze(targetEpochDay, repeatIndex)
                }

                app.container.reminderScheduler.scheduleNext()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
