package ru.piluli.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.piluli.app.PiluliApplication

class CourseReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as PiluliApplication
        val courseId = intent.getLongExtra(NotificationHelper.EXTRA_COURSE_ID, -1L)
        val doseIndex = intent.getIntExtra(NotificationHelper.EXTRA_DOSE_INDEX, 0)
        val targetEpochDay = intent.getLongExtra(NotificationHelper.EXTRA_TARGET_EPOCH_DAY, 0L)
        val repeatIndex = intent.getIntExtra(NotificationHelper.EXTRA_REPEAT_INDEX, 0)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (courseId > 0) {
                    app.container.scheduleEngine.onCourseAlarm(
                        courseId = courseId,
                        doseIndex = doseIndex,
                        targetEpochDay = targetEpochDay,
                        repeatIndex = repeatIndex,
                        triggerMillis = intent.getLongExtra("triggerMillis", 0),
                    )
                }
            } finally {
                pending.finish()
            }
        }
    }
}
