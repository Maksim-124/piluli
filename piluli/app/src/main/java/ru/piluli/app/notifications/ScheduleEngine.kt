package ru.piluli.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first
import ru.piluli.app.MainActivity
import ru.piluli.app.data.CourseRepository
import ru.piluli.app.data.DiagnosticLogger
import ru.piluli.app.data.TaskRepository
import ru.piluli.app.domain.Course
import ru.piluli.app.domain.CourseDayCalculator
import ru.piluli.app.domain.CourseSchedule
import ru.piluli.app.domain.Task
import ru.piluli.app.domain.DiagnosticEventType
import ru.piluli.app.domain.TaskReminder

/**
 * Планировщик курсов и задач. Для каждого курса/дозы и каждой задачи
 * используется отдельный alarm-clock, поэтому уведомления не конфликтуют.
 */
class ScheduleEngine(
    context: Context,
    private val courseRepository: CourseRepository,
    private val taskRepository: TaskRepository,
    private val notificationHelper: NotificationHelper,
    private val diagnosticLogger: DiagnosticLogger,
) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    suspend fun rescheduleAll() {
        val now = ZonedDateTime.now()
        val today = now.toLocalDate()
        courseRepository.allCoursesForScheduling().forEach { course ->
            if (course.shouldScheduleReminders) {
                notificationHelper.createCourseChannel(course)
                // Снимаем все старые alarm-clock, чтобы после обновления или
                // перепланирования не осталось «хвостов» с прошлых запусков.
                cancelCourseAlarms(course.id)
                for (doseIndex in 0 until course.dosesPerDay.coerceIn(1, 4)) {
                    scheduleNextCourseDose(course, doseIndex, today, now, repeatIndex = 0)
                }
            } else {
                cancelCourse(course.id)
            }
        }
        taskRepository.activeTasksForScheduling().forEach { task ->
            cancelLegacyTaskAlarms(task.id)
            scheduleTask(task, now)
        }
    }

    suspend fun cancelCourse(courseId: Long) {
        for (doseIndex in 0 until 4) {
            cancelDoseReminders(courseId, doseIndex)
        }
    }

    private fun cancelCourseAlarms(courseId: Long) {
        for (doseIndex in 0 until 4) {
            cancelDoseAlarms(courseId, doseIndex)
        }
    }

    private fun cancelDoseAlarms(courseId: Long, doseIndex: Int) {
        for (repeatIndex in 0 until 4) {
            cancel(
                courseRequest(courseId, doseIndex, repeatIndex),
                CourseReminderReceiver::class.java,
            )
        }
    }

    private fun cancelDoseReminders(courseId: Long, doseIndex: Int) {
        cancelDoseAlarms(courseId, doseIndex)
        notificationHelper.cancelNotification(
            notificationHelper.courseNotificationId(courseId, doseIndex),
        )
    }

    /**
     * Отметка дозы из приложения. В отличие от уведомления, здесь нужно
     * самостоятельно снять все уже запланированные повторы на эту дозу.
     */
    suspend fun markDoseFromApp(course: Course, date: LocalDate, doseIndex: Int) {
        courseRepository.markDose(course, date, doseIndex)
        // Для прошлой даты не трогаем сегодняшнее ожидающее уведомление.
        if (date == LocalDate.now()) {
            cancelDoseReminders(course.id, doseIndex)
        }
        diagnosticLogger.log(
            DiagnosticEventType.TAKEN,
            "Отметка из приложения: ${course.name}, ${date}, доза ${doseIndex + 1}",
        )
        scheduleNextCourseDose(
            course = course,
            doseIndex = doseIndex,
            fromDate = date.plusDays(1),
            now = ZonedDateTime.now(),
            repeatIndex = 0,
        )
    }

    fun cancelTask(task: Task) {
        task.reminders.forEach { reminder ->
            cancel(taskRequest(reminder.id), TaskReminderReceiver::class.java)
            notificationHelper.cancelNotification(
                notificationHelper.taskNotificationId(reminder.id),
            )
        }
        cancelLegacyTaskAlarms(task.id)
    }

    suspend fun onCourseAlarm(
        courseId: Long,
        doseIndex: Int,
        targetEpochDay: Long,
        repeatIndex: Int,
    ) {
        val course = courseRepository.get(courseId) ?: return
        if (!course.shouldScheduleReminders) {
            cancelCourse(courseId)
            return
        }
        if (doseIndex !in 0 until course.dosesPerDay.coerceIn(1, 4)) return
        val date = LocalDate.ofEpochDay(targetEpochDay)
        if (!course.isScheduled(date)) return
        val history = courseRepository.historyFor(courseId)
        if (CourseDayCalculator.doseTaken(course, date, doseIndex, history)) {
            // Защита от «хвоста»: даже если повтор уже был поставлен до
            // отметки, он не должен показывать уведомление ещё раз.
            cancelDoseReminders(courseId, doseIndex)
            diagnosticLogger.log(
                DiagnosticEventType.OTHER,
                "Повтор подавлен: ${course.name}, доза ${doseIndex + 1} уже принята",
            )
            scheduleNextCourseDose(
                course = course,
                doseIndex = doseIndex,
                fromDate = date.plusDays(1),
                now = ZonedDateTime.now(),
                repeatIndex = 0,
            )
            return
        }
        val shown = notificationHelper.showCourseReminder(
            course = course,
            doseIndex = doseIndex,
            targetEpochDay = targetEpochDay,
            repeatIndex = repeatIndex,
        )

        val now = ZonedDateTime.now()
        if (shown && course.repeatsEnabled && repeatIndex < 3) {
            val repeatAt = now.plusMinutes(15)
            scheduleCourseAlarm(
                course = course,
                doseIndex = doseIndex,
                targetEpochDay = targetEpochDay,
                triggerAt = repeatAt,
                repeatIndex = repeatIndex + 1,
            )
        } else {
            scheduleNextCourseDose(
                course = course,
                doseIndex = doseIndex,
                fromDate = date.plusDays(1),
                now = now,
                repeatIndex = 0,
            )
        }
    }

    suspend fun onTaskAlarm(taskId: Long, reminderId: Long) {
        val task = taskRepository.get(taskId) ?: return
        if (task.completed || task.archived) return
        val reminder = task.reminders.firstOrNull { it.id == reminderId } ?: return
        notificationHelper.showTaskReminder(task, reminder)
    }

    suspend fun snoozeTask(taskId: Long, reminderId: Long) {
        val task = taskRepository.get(taskId) ?: return
        if (task.completed || task.archived) return
        val reminder = task.reminders.firstOrNull { it.id == reminderId } ?: return
        scheduleTaskAlarm(
            task = task,
            reminder = reminder,
            triggerAt = ZonedDateTime.now().plusMinutes(15),
        )
    }

    suspend fun onCourseTaken(courseId: Long, doseIndex: Int, targetEpochDay: Long) {
        val course = courseRepository.get(courseId) ?: return
        val date = LocalDate.ofEpochDay(targetEpochDay)
        courseRepository.markDose(course, date, doseIndex)
        cancelDoseReminders(courseId, doseIndex)
        diagnosticLogger.log(
            DiagnosticEventType.TAKEN,
            "Отметка из уведомления: ${course.name}, ${date}, доза ${doseIndex + 1}",
        )
        scheduleNextCourseDose(
            course = course,
            doseIndex = doseIndex,
            fromDate = date.plusDays(1),
            now = ZonedDateTime.now(),
            repeatIndex = 0,
        )
    }

    suspend fun onCourseSnooze(courseId: Long, doseIndex: Int, targetEpochDay: Long, repeatIndex: Int) {
        val course = courseRepository.get(courseId) ?: return
        if (!course.shouldScheduleReminders) {
            cancelCourse(courseId)
            return
        }
        val date = LocalDate.ofEpochDay(targetEpochDay)
        val history = courseRepository.historyFor(courseId)
        if (CourseDayCalculator.doseTaken(course, date, doseIndex, history)) {
            cancelDoseReminders(courseId, doseIndex)
            return
        }
        notificationHelper.cancelNotification(notificationHelper.courseNotificationId(courseId, doseIndex))
        scheduleCourseAlarm(
            course = course,
            doseIndex = doseIndex,
            targetEpochDay = targetEpochDay,
            triggerAt = ZonedDateTime.now().plusMinutes(15),
            repeatIndex = repeatIndex + 1,
        )
    }

    private suspend fun scheduleNextCourseDose(
        course: Course,
        doseIndex: Int,
        fromDate: LocalDate,
        now: ZonedDateTime,
        repeatIndex: Int,
    ) {
        if (!course.shouldScheduleReminders) return
        if (course.isFinished(now.toLocalDate())) return
        val times = course.normalizedDoseTimes()
        val time = times.getOrNull(doseIndex) ?: return
        val history = courseRepository.historyFor(course.id)
        var candidate = CourseDayCalculator.nextScheduledDate(course, fromDate) ?: return
        var guard = 0
        while (guard < 3700) {
            val trigger = CourseSchedule.triggerAt(candidate, time, now.zone)
            if (trigger.isAfter(now) && !CourseDayCalculator.doseTaken(
                    course = course,
                    date = candidate,
                    doseIndex = doseIndex,
                    history = history,
                )
            ) {
                scheduleCourseAlarm(
                    course = course,
                    doseIndex = doseIndex,
                    targetEpochDay = candidate.toEpochDay(),
                    triggerAt = trigger,
                    repeatIndex = repeatIndex,
                )
                return
            }
            candidate = CourseDayCalculator.nextScheduledDate(course, candidate.plusDays(1)) ?: return
            guard++
        }
    }

    private fun scheduleCourseAlarm(
        course: Course,
        doseIndex: Int,
        targetEpochDay: Long,
        triggerAt: ZonedDateTime,
        repeatIndex: Int,
    ) {
        val intent = Intent(appContext, CourseReminderReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_COURSE_ID, course.id)
            putExtra(NotificationHelper.EXTRA_DOSE_INDEX, doseIndex)
            putExtra(NotificationHelper.EXTRA_TARGET_EPOCH_DAY, targetEpochDay)
            putExtra(NotificationHelper.EXTRA_REPEAT_INDEX, repeatIndex)
        }
        scheduleAlarm(
            requestCode = courseRequest(course.id, doseIndex, repeatIndex),
            triggerAtMillis = triggerAt.toInstant().toEpochMilli(),
            intent = intent,
        )
    }

    private fun scheduleTask(task: Task, now: ZonedDateTime) {
        if (task.completed || task.archived) return
        task.reminders.forEach { reminder ->
            val trigger = reminder.dateTime.atZone(now.zone)
            if (trigger.isAfter(now)) {
                scheduleTaskAlarm(task, reminder, trigger)
            }
        }
    }

    private fun scheduleTaskAlarm(
        task: Task,
        reminder: TaskReminder,
        triggerAt: ZonedDateTime,
    ) {
        val intent = Intent(appContext, TaskReminderReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_TASK_ID, task.id)
            putExtra(NotificationHelper.EXTRA_TASK_REMINDER_ID, reminder.id)
        }
        scheduleAlarm(
            requestCode = taskRequest(reminder.id),
            triggerAtMillis = triggerAt.toInstant().toEpochMilli(),
            intent = intent,
        )
    }

    private fun scheduleAlarm(requestCode: Int, triggerAtMillis: Long, intent: Intent) {
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val showIntent = PendingIntent.getActivity(
            appContext,
            900_000,
            Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        try {
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                pendingIntent,
            )
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
        }
    }

    private fun cancel(requestCode: Int, receiver: Class<*>) {
        val intent = Intent(appContext, receiver)
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun courseRequest(courseId: Long, doseIndex: Int, repeatIndex: Int): Int =
        100_000 + courseId.toInt() * 100 + doseIndex * 10 + repeatIndex

    private fun taskRequest(reminderId: Long): Int =
        300_000 + (reminderId % 100_000L).toInt()

    private fun cancelLegacyTaskAlarms(taskId: Long) {
        for (slot in 0 until 3) {
            val requestCode = 200_000 + taskId.toInt() * 10 + slot
            cancel(requestCode, TaskReminderReceiver::class.java)
            notificationHelper.cancelNotification(200_000 + taskId.toInt() * 10 + slot)
        }
    }
}
