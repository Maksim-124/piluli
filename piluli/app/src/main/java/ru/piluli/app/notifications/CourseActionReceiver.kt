package ru.piluli.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.piluli.app.PiluliApplication

class CourseActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as PiluliApplication
        val courseId = intent.getLongExtra(NotificationHelper.EXTRA_COURSE_ID, -1L)
        val doseIndex = intent.getIntExtra(NotificationHelper.EXTRA_DOSE_INDEX, 0)
        val targetEpochDay = intent.getLongExtra(NotificationHelper.EXTRA_TARGET_EPOCH_DAY, 0L)
        val repeatIndex = intent.getIntExtra(NotificationHelper.EXTRA_REPEAT_INDEX, 0)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (courseId <= 0) return@launch
                if (intent.hasExtra("slotTime")) {
                    val course = app.container.courseRepository.get(courseId) ?: return@launch
                    val day = java.time.LocalDate.ofEpochDay(targetEpochDay)
                    val time = course.forDate(day).doseTimes.getOrNull(doseIndex)
                    if (time?.toSecondOfDay() != intent.getIntExtra("slotTime", -1)) return@launch
                }
                when (intent.action) {
                    NotificationHelper.ACTION_COURSE_TAKEN ->
                        app.container.scheduleEngine.onCourseTaken(courseId, doseIndex, targetEpochDay)
                    NotificationHelper.ACTION_COURSE_SNOOZE ->
                        app.container.scheduleEngine.onCourseSnooze(
                            courseId,
                            doseIndex,
                            targetEpochDay,
                            repeatIndex,
                        )
                }
            } finally {
                pending.finish()
            }
        }
    }
}
