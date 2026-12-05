package ru.piluli.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.piluli.app.PiluliApplication

/**
 * Действия старого уведомления 1.2.0. Оставлены только для тестового
 * уведомления; обычные старые действия больше не планируют будильники.
 */
class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as PiluliApplication
        val isTest = intent.getBooleanExtra(NotificationHelper.EXTRA_IS_TEST, false)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (!isTest) {
                    app.container.notificationHelper.cancelReminder()
                    app.container.reminderScheduler.cancelRepeat()
                    return@launch
                }
                if (intent.action == NotificationHelper.ACTION_DISMISS) {
                    app.container.notificationHelper.cancelTest()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
