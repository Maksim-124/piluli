package ru.piluli.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseDayCalculatorTest {

    private val start = LocalDate.of(2026, 1, 5) // Monday
    private val daily = Course(
        id = 1,
        name = "Test",
        startEpochDay = start.toEpochDay(),
        durationDays = 10,
        dosesPerDay = 2,
        doseTimes = listOf(LocalTime.of(9, 0), LocalTime.of(21, 0)),
    )

    @Test
    fun `weekday course only schedules selected weekdays`() {
        val course = daily.copy(
            scheduleType = CourseScheduleType.WEEKDAYS,
            weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
        )
        assertTrue(course.isScheduled(start))
        assertFalse(course.isScheduled(start.plusDays(1)))
        assertTrue(course.isScheduled(start.plusDays(2)))
    }

    @Test
    fun `every n days uses interval`() {
        val course = daily.copy(
            scheduleType = CourseScheduleType.EVERY_N_DAYS,
            intervalDays = 2,
        )
        assertTrue(course.isScheduled(start))
        assertFalse(course.isScheduled(start.plusDays(1)))
        assertTrue(course.isScheduled(start.plusDays(2)))
    }

    @Test
    fun `cycle schedules on days and rests after`() {
        val course = daily.copy(
            scheduleType = CourseScheduleType.CYCLE,
            intervalDays = 2,
            restDays = 1,
        )
        assertTrue(course.isScheduled(start))
        assertTrue(course.isScheduled(start.plusDays(1)))
        assertFalse(course.isScheduled(start.plusDays(2)))
        assertTrue(course.isScheduled(start.plusDays(3)))
    }

    @Test
    fun `past doses are taken by default`() {
        val today = start.plusDays(2)
        val history = CourseHistory()
        assertTrue(CourseDayCalculator.doseTaken(daily, start, 0, today, history))
        assertTrue(CourseDayCalculator.doseTaken(daily, start.plusDays(1), 1, today, history))
        assertFalse(CourseDayCalculator.doseTaken(daily, today, 0, today, history))
    }

    @Test
    fun `one skipped dose makes day partial`() {
        val today = start.plusDays(2)
        val history = CourseHistory(
            skips = listOf(
                CourseSkip(courseId = 1, epochDay = start.toEpochDay(), doseIndex = 1),
            ),
        )
        val state = CourseDayCalculator.dayState(daily, start, today, history)
        assertEquals(CourseDayStatus.PARTIAL, state.status)
        assertEquals(1, state.takenDoses)
        assertEquals(2, state.totalDoses)
    }

    @Test
    fun `long course keeps all days for the full grid`() {
        val long = daily.copy(durationDays = 90)
        val days = CourseDayCalculator.visibleDays(long, start)
        assertEquals(90, days.size)
        assertEquals(start, days.first())
        assertEquals(start.plusDays(89), days.last())
    }

    @Test
    fun `indefinite course shows current 28 day block`() {
        val indefinite = daily.copy(indefinite = true, durationDays = 0)
        val today = start.plusDays(35)
        val days = CourseDayCalculator.visibleDays(indefinite, today)
        assertEquals(28, days.size)
        assertEquals(start.plusDays(28), days.first())
    }

    @Test
    fun `task reminders are independent of task time`() {
        val task = Task(title = "Test", dateEpochDay = start.toEpochDay())
        assertFalse(task.hasReminders())
        assertTrue(
            task.copy(
                reminders = listOf(
                    TaskReminder(
                        dateEpochDay = start.toEpochDay(),
                        timeMinutes = 540,
                    ),
                ),
            ).hasReminders(),
        )
    }

    @Test
    fun `task reminder exposes date and time`() {
        val reminder = TaskReminder(
            dateEpochDay = start.toEpochDay(),
            timeMinutes = 8 * 60 + 5,
        )
        assertEquals(start, reminder.date)
        assertEquals(LocalTime.of(8, 5), reminder.time)
        assertEquals(start.atTime(8, 5), reminder.dateTime)
    }

    @Test
    fun `history is scoped by course`() {
        val other = daily.copy(id = 2, name = "Other")
        val today = start.plusDays(2)
        val history = CourseHistory(
            intakes = listOf(
                CourseIntake(
                    courseId = 1,
                    epochDay = today.toEpochDay(),
                    doseIndex = 0,
                    takenAtMillis = 0,
                    retroactive = false,
                ),
            ),
        )
        assertTrue(CourseDayCalculator.doseTaken(daily, today, 0, today, history))
        assertFalse(CourseDayCalculator.doseTaken(other, today, 0, today, history))
    }
}
