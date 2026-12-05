package ru.piluli.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.piluli.app.PiluliApplication
import ru.piluli.app.domain.DiagnosticEventType

/**
 * Старый однокурсовый планировщик 1.2.0. Оставлен только для ручного теста
 * уведомления. Обычные старые будильники игнорируются и отменяются, чтобы
 * после обновления не показывать второе уведомление о той же таблетке.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as PiluliApplication
        val isTest = intent.getBooleanExtra(NotificationHelper.EXTRA_IS_TEST, false)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (!isTest) {
                    app.container.notificationHelper.cancelReminder()
                    app.container.reminderScheduler.cancelRepeat()
                    app.container.diagnosticsRepository.log(
                        DiagnosticEventType.OTHER,
                        "Старое напоминание 1.2.0 проигнорировано",
                    )
                    return@launch
                }
                val shown = app.container.notificationHelper.showTest()
                app.container.diagnosticsRepository.log(
                    if (shown) DiagnosticEventType.NOTIFICATION_POSTED
                    else DiagnosticEventType.NOTIFICATION_BLOCKED,
                    "Тестовое уведомление",
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
