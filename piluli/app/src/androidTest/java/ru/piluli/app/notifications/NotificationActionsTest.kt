package ru.piluli.app.notifications

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import ru.piluli.app.PiluliApplication
import ru.piluli.app.domain.Course
import ru.piluli.app.domain.CourseScheduleType
import ru.piluli.app.domain.Task
import ru.piluli.app.domain.TaskReminder

/**
 * Проверяет обработку action-кнопок уведомлений на реальном контейнере
 * приложения. Уведомления не показываются, поэтому разрешение на них не нужно.
 */
@RunWith(AndroidJUnit4::class)
class NotificationActionsTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val app = context.applicationContext as PiluliApplication

    @Test
    fun taskDismissBroadcastDoesNotCompleteTask() = runBlocking {
        val today = LocalDate.now()
        val task = Task(
            title = "Dismiss test",
            dateEpochDay = today.toEpochDay(),
            timeMinutes = 9 * 60,
            reminders = listOf(
                TaskReminder(
                    dateEpochDay = today.toEpochDay(),
                    timeMinutes = 9 * 60,
                ),
            ),
        )
        val taskId = app.container.taskRepository.create(task)
        try {
            val saved = app.container.taskRepository.get(taskId)
            assertNotNull("Задача должна сохраниться", saved)
            val reminderId = saved!!.reminders.firstOrNull()?.id
            assertNotNull("Напоминание должно сохраниться", reminderId)

            val intent = Intent(context, TaskActionReceiver::class.java).apply {
                action = NotificationHelper.ACTION_TASK_DISMISS
                putExtra(NotificationHelper.EXTRA_TASK_ID, taskId)
                putExtra(NotificationHelper.EXTRA_TASK_REMINDER_ID, reminderId!!)
            }
            context.sendBroadcast(intent)

            // Receiver работает асинхронно (goAsync + IO), даём ему завершиться.
            delay(1_500)

            val reloaded = app.container.taskRepository.get(taskId)
            assertNotNull("Задача должна остаться в базе", reloaded)
            assertFalse("«Закрыть» не должно завершать задачу", reloaded!!.completed)
            assertFalse("«Закрыть» не должно архивировать задачу", reloaded.archived)
        } finally {
            app.container.taskRepository.delete(taskId)
        }
    }

    @Test
    fun courseTakenBroadcastRecordsExplicitIntake() = runBlocking {
        val today = LocalDate.now()
        val course = Course(
            name = "Taken test",
            startEpochDay = today.toEpochDay(),
            durationDays = 5,
            scheduleType = CourseScheduleType.DAILY,
            dosesPerDay = 1,
            doseTimes = listOf(LocalTime.of(9, 0)),
        )
        val courseId = app.container.courseRepository.create(course)
        try {
            val intent = Intent(context, CourseActionReceiver::class.java).apply {
                action = NotificationHelper.ACTION_COURSE_TAKEN
                putExtra(NotificationHelper.EXTRA_COURSE_ID, courseId)
                putExtra(NotificationHelper.EXTRA_DOSE_INDEX, 0)
                putExtra(NotificationHelper.EXTRA_TARGET_EPOCH_DAY, today.toEpochDay())
            }
            context.sendBroadcast(intent)

            withTimeout(15_000) {
                while (true) {
                    val history = app.container.courseRepository.historyFor(courseId)
                    val intake = history.intakes.firstOrNull {
                        it.epochDay == today.toEpochDay() && it.doseIndex == 0
                    }
                    if (intake != null) {
                        // Доза за сегодня отмечается как явная, не retroactive.
                        assertFalse(intake.retroactive)
                        assertTrue(intake.takenAtMillis > 0)
                        return@withTimeout
                    }
                    delay(200)
                }
            }
        } finally {
            app.container.scheduleEngine.cancelCourse(courseId)
            app.container.notificationHelper.deleteCourseChannel(courseId)
            app.container.courseRepository.delete(courseId)
        }
    }
}
