package ru.piluli.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.piluli.app.PiluliApplication

class TaskActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as PiluliApplication
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        val reminderId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_REMINDER_ID, -1L)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (taskId <= 0) return@launch
                when (intent.action) {
                    // «Закрыть» только скрывает текущее уведомление. Задача
                    // завершается исключительно вручную в приложении, а
                    // остальные напоминания продолжают работать.
                    NotificationHelper.ACTION_TASK_DISMISS,
                    NotificationHelper.ACTION_TASK_DONE,
                    -> {
                        if (reminderId > 0) {
                            app.container.notificationHelper.cancelNotification(
                                app.container.notificationHelper.taskNotificationId(reminderId),
                            )
                        }
                    }
                    NotificationHelper.ACTION_TASK_SNOOZE -> {
                        if (reminderId <= 0) return@launch
                        app.container.notificationHelper.cancelNotification(
                            app.container.notificationHelper.taskNotificationId(reminderId),
                        )
                        app.container.scheduleEngine.snoozeTask(taskId, reminderId)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
