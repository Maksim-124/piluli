package ru.piluli.app.notifications

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.runBlocking
import android.app.NotificationManager
import android.app.Notification
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import ru.piluli.app.PiluliApplication
import ru.piluli.app.domain.Course

/** Opt-in real-time probe. Only run on a disposable QA package. */
@RunWith(AndroidJUnit4::class)
class ReminderDeliveryTest {
    @Test
    fun scheduleAndMarkFromNotification() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext.applicationContext as PiluliApplication
        org.junit.Assume.assumeTrue(app.packageName.startsWith("ru.piluli.app.qa"))
        org.junit.Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("realDelivery") == "true")
        check(!app.getSystemService(android.app.KeyguardManager::class.java).isKeyguardLocked) { "Unlock the QA device to test the intake action" }
        val delivery = java.time.LocalDateTime.now().plusMinutes(1).truncatedTo(ChronoUnit.MINUTES)
            .let { if (it.isBefore(java.time.LocalDateTime.now().plusSeconds(10))) it.plusMinutes(1) else it }
        val repo = app.container.courseRepository
        val engine = app.container.scheduleEngine
        val helper = app.container.notificationHelper
        val manager = app.getSystemService(NotificationManager::class.java)
        val day = delivery.toLocalDate().toEpochDay()
        val id = repo.create(Course(
            name = "Test only", startEpochDay = day, durationDays = 1,
            doseTimes = listOf(delivery.toLocalTime()), doseLabel = "Private label",
        ))
        val notificationId = helper.courseNotificationId(id, 0)
        val previousHideDetails = helper.hideDetails
        helper.hideDetails = false
        try {
            engine.rescheduleAll()
            engine.rescheduleAll()
            withTimeout(100_000) {
                while (manager.activeNotifications.none { it.id == notificationId }) delay(300)
            }
            val alarm = manager.activeNotifications.single { it.id == notificationId }.notification
            assertEquals(Notification.VISIBILITY_PUBLIC, alarm.visibility)
            assertFalse(alarm.publicVersion.extras.getCharSequence(Notification.EXTRA_TEXT).toString().contains("Private label"))
            assertTrue(alarm.extras.getCharSequence(Notification.EXTRA_TEXT).toString().contains("Private label"))
            assertEquals(2, alarm.actions.size)
            alarm.actions.first().actionIntent.send()
            alarm.actions.first().actionIntent.send()
            withTimeout(10_000) {
                while (repo.historyFor(id).intakes.isEmpty() || engine.hasPendingRepeat(id)) delay(200)
            }
            assertEquals(day, repo.historyFor(id).intakes.single().epochDay)
            assertFalse(manager.activeNotifications.any { it.id == notificationId })
        } finally {
            helper.hideDetails = previousHideDetails
            engine.cancelCourse(id)
            helper.deleteCourseChannel(id)
            repo.delete(id)
        }
    }

    @Test
    fun scheduleRealSnooze() = runBlocking {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as PiluliApplication
        org.junit.Assume.assumeTrue(app.packageName.startsWith("ru.piluli.app.qa"))
        org.junit.Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("realSnooze") == "true")
        val today = LocalDate.now().toEpochDay()
        val repo = app.container.courseRepository
        val engine = app.container.scheduleEngine
        val id = repo.create(Course(
            name = "Проверка отсрочки", startEpochDay = today, durationDays = 1,
            doseTimes = listOf(LocalTime.MIDNIGHT), repeatsEnabled = false,
        ))
        engine.onCourseSnooze(id, 0, today, 0)
        engine.rescheduleAll()
        println("QA course $id snoozed at " + LocalTime.now())
    }
}
