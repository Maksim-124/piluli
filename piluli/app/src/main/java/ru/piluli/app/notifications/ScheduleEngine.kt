package ru.piluli.app.notifications

import androidx.core.content.edit
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

    // A receiver can start the process while startup is rebuilding the same alarms.
    private val lock = Mutex()
    private val repeats = appContext.getSharedPreferences("dose_repeats", Context.MODE_PRIVATE)

    private suspend fun serialized(block: suspend () -> Unit) = withContext(Dispatchers.IO) {
        lock.withLock { block() }
    }

    private fun key(id: Long, index: Int) = "$id:$index"

    private fun pending(id: Long, index: Int): PendingRepeat? =
        PendingRepeat.parse(repeats.getString(key(id, index), null))

    fun hasPendingRepeat(courseId: Long): Boolean =
        (0 until 4).any { pending(courseId, it) != null }

    private fun remember(id: Long, index: Int, repeat: PendingRepeat?) {
        repeats.edit(commit = true) { putString(key(id, index), repeat?.encode()) }
    }

    suspend fun rescheduleAll() = serialized {
        val now = ZonedDateTime.now()
        val courses = courseRepository.allCoursesForScheduling()
        val history = courseRepository.history.first()
        for (course in courses) {
            if (!course.shouldScheduleReminders) {
                cancelAllFor(course.id)
                continue
            }
            notificationHelper.createCourseChannel(course)
            cancelCourseAlarms(course.id)
            for (index in 0 until 4) {
                val repeat = pending(course.id, index)
                if (repeat != null) {
                    if (repeat.valid(course, index, history, now)) {
                        scheduleCourseAlarm(course, index, repeat.day,
                            Instant.ofEpochMilli(repeat.at).atZone(now.zone), repeat.number)
                    } else {
                        cancelDoseReminders(course.id, index)
                    }
                }
                scheduleNextCourseDose(course, index, now.toLocalDate(), now, history = history)
            }
        }
        taskRepository.activeTasksForScheduling().forEach { task ->
            cancelLegacyTaskAlarms(task.id)
            scheduleTask(task, now)
        }
    }

    suspend fun cancelCourse(courseId: Long) = serialized { cancelAllFor(courseId) }

    private fun cancelAllFor(courseId: Long) {
        for (doseIndex in 0 until 4) cancelDoseReminders(courseId, doseIndex)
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
        if (pending(courseId, doseIndex) != null) remember(courseId, doseIndex, null)
        notificationHelper.cancelNotification(
            notificationHelper.courseNotificationId(courseId, doseIndex),
        )
    }

    suspend fun markDoseFromApp(course: Course, date: LocalDate, doseIndex: Int) = serialized {
        val latest = courseRepository.get(course.id) ?: return@serialized
        mark(latest, date, doseIndex)
    }

    private suspend fun mark(course: Course, date: LocalDate, doseIndex: Int) {
        val now = ZonedDateTime.now()
        if (!course.isScheduled(date) || date > now.toLocalDate() ||
            doseIndex !in course.forDate(date).doseTimes.indices) return
        courseRepository.markDose(course, date, doseIndex)
        if (date == now.toLocalDate() || pending(course.id, doseIndex)?.day == date.toEpochDay()) {
            cancelDoseReminders(course.id, doseIndex)
            scheduleNextCourseDose(course, doseIndex, now.toLocalDate(), now, courseRepository.historyFor(course.id))
        }
        diagnosticLogger.log(DiagnosticEventType.TAKEN, "Приём отмечен")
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
        triggerMillis: Long = 0,
    ) = serialized {
        val course = courseRepository.get(courseId) ?: return@serialized
        val now = ZonedDateTime.now()
        val date = LocalDate.ofEpochDay(targetEpochDay)
        if (date > now.toLocalDate() || date < now.toLocalDate().minusDays(1)) return@serialized
        if (!course.shouldScheduleReminders || !course.isScheduled(date) ||
            doseIndex !in course.forDate(date).doseTimes.indices) return@serialized
        val history = courseRepository.historyFor(courseId)
        if (CourseDayCalculator.doseTaken(course, date, doseIndex, history)) return@serialized
        if (repeatIndex > 0) {
            val repeat = pending(courseId, doseIndex) ?: return@serialized
            if (repeat.at != triggerMillis || repeat.day != targetEpochDay ||
                !repeat.valid(course, doseIndex, history, now)) return@serialized
            remember(courseId, doseIndex, null)
        } else {
            val expected = CourseSchedule.triggerAt(date, course.forDate(date).doseTimes[doseIndex], now.zone)
            if (triggerMillis != 0L && expected.toInstant().toEpochMilli() != triggerMillis) return@serialized
            if (date != now.toLocalDate()) return@serialized
            // A new scheduled dose supersedes any previous day's repeat in this slot.
            cancelDoseReminders(courseId, doseIndex)
        }
        diagnosticLogger.log(DiagnosticEventType.ALARM_FIRED, "Сработал сигнал курса")
        val shown = notificationHelper.showCourseReminder(
            course.forDate(date), doseIndex, targetEpochDay, repeatIndex,
        )
        diagnosticLogger.log(
            if (shown) DiagnosticEventType.NOTIFICATION_POSTED else DiagnosticEventType.NOTIFICATION_BLOCKED,
            if (shown) "Уведомление передано Android" else "Проверьте доступ и канал курса",
        )
        if (shown && course.repeatsEnabled && repeatIndex < 3) {
            postpone(course, doseIndex, targetEpochDay, repeatIndex, manual = false)
        }
        scheduleNextCourseDose(course, doseIndex, date.plusDays(1), now, history)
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

    suspend fun onCourseTaken(courseId: Long, doseIndex: Int, targetEpochDay: Long) = serialized {
        val course = courseRepository.get(courseId) ?: return@serialized
        val date = LocalDate.ofEpochDay(targetEpochDay)
        if (!course.shouldScheduleReminders || date < LocalDate.now().minusDays(1)) return@serialized
        mark(course, date, doseIndex)
    }

    suspend fun onCourseSnooze(courseId: Long, doseIndex: Int, targetEpochDay: Long, repeatIndex: Int) = serialized {
        val now = ZonedDateTime.now()
        val course = courseRepository.get(courseId) ?: return@serialized
        val date = LocalDate.ofEpochDay(targetEpochDay)
        if (date > now.toLocalDate() || date < now.toLocalDate().minusDays(1)) return@serialized
        if (!course.shouldScheduleReminders || !course.isScheduled(date) ||
            doseIndex !in course.forDate(date).doseTimes.indices ||
            CourseDayCalculator.doseTaken(course, date, doseIndex, courseRepository.historyFor(courseId))
        ) return@serialized
        postpone(course, doseIndex, targetEpochDay, repeatIndex, manual = true)
        notificationHelper.cancelNotification(notificationHelper.courseNotificationId(courseId, doseIndex))
        diagnosticLogger.log(DiagnosticEventType.SNOOZE, "Напоминание отложено на 15 минут")
    }

    private fun postpone(course: Course, index: Int, day: Long, previous: Int, manual: Boolean) {
        val at = ZonedDateTime.now().plusMinutes(15)
        val time = course.forDate(LocalDate.ofEpochDay(day)).doseTimes[index]
        val repeat = PendingRepeat(day, at.toInstant().toEpochMilli(), (previous + 1).coerceIn(1, 3), time, manual)
        remember(course.id, index, repeat)
        scheduleCourseAlarm(course, index, day, at, repeat.number)
    }

    private fun scheduleNextCourseDose(
        course: Course,
        doseIndex: Int,
        fromDate: LocalDate,
        now: ZonedDateTime,
        history: ru.piluli.app.domain.CourseHistory,
    ) {
        if (!course.shouldScheduleReminders || course.isFinished(now.toLocalDate())) return
        var cursor = maxOf(fromDate, now.toLocalDate(), course.startDate)
        // Only today can still use a previous schedule. Tomorrow uses the updated one.
        if (doseIndex >= course.dosesPerDay && doseIndex >= course.forDate(cursor).dosesPerDay) return
        while (course.isWithinCourse(cursor)) {
            if (doseIndex >= course.dosesPerDay && cursor > now.toLocalDate()) return
            val date = CourseDayCalculator.nextScheduledDate(course, cursor) ?: return
            val time = course.forDate(date).normalizedDoseTimes().getOrNull(doseIndex)
            if (time != null && !CourseDayCalculator.doseTaken(course, date, doseIndex, history)) {
                val trigger = CourseSchedule.triggerAt(date, time, now.zone)
                if (trigger.isAfter(now)) {
                    scheduleCourseAlarm(course, doseIndex, date.toEpochDay(), trigger, 0)
                    return
                }
            }
            cursor = date.plusDays(1)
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
            putExtra("triggerMillis", triggerAt.toInstant().toEpochMilli())
        }
        scheduleAlarm(
            requestCode = courseRequest(course.id, doseIndex, if (repeatIndex > 0) 1 else 0),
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
            diagnosticLogger.log(DiagnosticEventType.OTHER, "Нет доступа к точному времени, возможна задержка")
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
