package ru.piluli.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.piluli.app.PiluliApplication

class ReminderActionReceiver : BroadcastReceiver() {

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
            try {
                when (intent.action) {
                    NotificationHelper.ACTION_MARK_TAKEN -> markTaken(app, targetEpochDay)
                    NotificationHelper.ACTION_SNOOZE -> {
                        app.container.notificationHelper.cancelReminder()
                        app.container.reminderScheduler.scheduleSnooze(
                            targetEpochDay = targetEpochDay,
                            currentRepeatIndex = repeatIndex,
                        )
                    }
                    NotificationHelper.ACTION_DISMISS -> {
                        if (isTest) {
                            app.container.notificationHelper.cancelTest()
                        } else {
                            app.container.notificationHelper.cancelReminder()
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun markTaken(app: PiluliApplication, targetEpochDay: Long) {
        val today = LocalDate.now()
        val target = LocalDate.ofEpochDay(targetEpochDay)
        if (target <= today) {
            app.container.intakeRepository.markTaken(date = target)
        }
        app.container.notificationHelper.cancelReminder()
        app.container.reminderScheduler.cancelRepeat()
        app.container.reminderScheduler.scheduleNext()
    }
}
