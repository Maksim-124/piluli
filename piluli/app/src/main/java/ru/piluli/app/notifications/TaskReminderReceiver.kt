package ru.piluli.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.piluli.app.PiluliApplication

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as PiluliApplication
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        val slot = intent.getIntExtra(NotificationHelper.EXTRA_TASK_SLOT, 0)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (taskId > 0) app.container.scheduleEngine.onTaskAlarm(taskId, slot)
            } finally {
                pending.finish()
            }
        }
    }
}
