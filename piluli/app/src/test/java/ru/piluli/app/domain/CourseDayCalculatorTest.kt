package ru.piluli.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
    fun `past doses are taken by default only before created day`() {
        val today = start.plusDays(2)
        val startedBefore = daily.copy(createdEpochDay = today.toEpochDay())
        val history = CourseHistory()
        assertTrue(CourseDayCalculator.doseTaken(startedBefore, start, 0, history))
        assertTrue(CourseDayCalculator.doseTaken(startedBefore, start.plusDays(1), 1, history))
        assertFalse(CourseDayCalculator.doseTaken(startedBefore, today, 0, history))
    }

    @Test
    fun `unmarked dose after midnight stays missed`() {
        val createdAtStart = daily.copy(
            createdEpochDay = start.toEpochDay(),
            dosesPerDay = 1,
            doseTimes = listOf(LocalTime.of(21, 0)),
        )
        val today = start.plusDays(1)
        val history = CourseHistory()

        assertFalse(CourseDayCalculator.doseTaken(createdAtStart, start, 0, history))
        val state = CourseDayCalculator.dayState(createdAtStart, start, today, history)
        assertEquals(CourseDayStatus.MISSED, state.status)
        assertEquals(0, state.takenDoses)
        assertEquals(listOf(false), state.doseStates)

        val marks = CalendarMarks.forDay(start, listOf(createdAtStart), today = today, history = history)
        assertEquals(1, marks.doses.size)
        assertFalse(marks.doses.single().taken)
    }

    @Test
    fun `unmarked multiple doses after midnight all stay not taken`() {
        val created = daily.copy(createdEpochDay = start.toEpochDay())
        val today = start.plusDays(1)
        val state = CourseDayCalculator.dayState(created, start, today, CourseHistory())
        assertEquals(CourseDayStatus.MISSED, state.status)
        assertEquals(0, state.takenDoses)
        assertEquals(listOf(false, false), state.doseStates)

        val marks = CalendarMarks.forDay(start, listOf(created), today = today, history = CourseHistory())
        assertEquals(listOf(false, false), marks.doses.map { it.taken })
    }

    @Test
    fun `bulk default covers only days before course creation`() {
        val createdToday = start.plusDays(3)
        val course = daily.copy(
            createdEpochDay = createdToday.toEpochDay(),
            dosesPerDay = 1,
            doseTimes = listOf(LocalTime.of(21, 0)),
        )
        val today = start.plusDays(5)
        val history = CourseHistory()

        val beforeCreated = start.plusDays(2)
        assertTrue(CourseDayCalculator.doseTaken(course, beforeCreated, 0, history))
        assertTrue(CourseDayCalculator.dayState(course, beforeCreated, today, history).doseStates.single())

        val createdDay = CourseDayCalculator.dayState(course, createdToday, today, history)
        assertEquals(CourseDayStatus.MISSED, createdDay.status)
        assertEquals(listOf(false), createdDay.doseStates)

        val later = CourseDayCalculator.dayState(course, start.plusDays(4), today, history)
        assertEquals(CourseDayStatus.MISSED, later.status)
        assertEquals(listOf(false), later.doseStates)

        val skipped = CourseHistory(
            skips = listOf(CourseSkip(courseId = 1, epochDay = beforeCreated.toEpochDay(), doseIndex = 0)),
        )
        assertFalse(CourseDayCalculator.doseTaken(course, beforeCreated, 0, skipped))
    }

    @Test
    fun `partial intake after midnight stays partial`() {
        val created = daily.copy(createdEpochDay = start.toEpochDay())
        val today = start.plusDays(1)
        val history = CourseHistory(
            intakes = listOf(
                CourseIntake(
                    courseId = 1,
                    epochDay = start.toEpochDay(),
                    doseIndex = 0,
                    takenAtMillis = 0,
                    retroactive = false,
                ),
            ),
        )
        val state = CourseDayCalculator.dayState(created, start, today, history)
        assertEquals(CourseDayStatus.PARTIAL, state.status)
        assertEquals(1, state.takenDoses)
        assertEquals(2, state.totalDoses)
        assertEquals(listOf(true, false), state.doseStates)

        val marks = CalendarMarks.forDay(start, listOf(created), today = today, history = history)
        assertEquals(listOf(true, false), marks.doses.map { it.taken })
    }

    @Test
    fun `partial intake today stays partial`() {
        val created = daily.copy(createdEpochDay = start.toEpochDay())
        val today = start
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
        val state = CourseDayCalculator.dayState(created, today, today, history)
        assertEquals(CourseDayStatus.TODAY_PARTIAL, state.status)
        assertEquals(1, state.takenDoses)
        assertEquals(listOf(true, false), state.doseStates)

        val marks = CalendarMarks.forDay(today, listOf(created), today = today, history = history)
        assertEquals(listOf(true, false), marks.doses.map { it.taken })
    }

    @Test
    fun `one skipped dose makes day partial`() {
        val today = start.plusDays(2)
        val startedBefore = daily.copy(createdEpochDay = today.toEpochDay())
        val history = CourseHistory(
            skips = listOf(
                CourseSkip(courseId = 1, epochDay = start.toEpochDay(), doseIndex = 1),
            ),
        )
        val state = CourseDayCalculator.dayState(startedBefore, start, today, history)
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
        assertTrue(CourseDayCalculator.doseTaken(daily, today, 0, history))
        assertFalse(CourseDayCalculator.doseTaken(other, today, 0, history))
    }

    @Test
    fun `cycle with three days on and two off skips rest days`() {
        val cycle = daily.copy(
            scheduleType = CourseScheduleType.CYCLE,
            intervalDays = 3,
            restDays = 2,
            durationDays = 10,
            dosesPerDay = 1,
        )
        // 3 дня приёма, 2 отдыха, затем цикл повторяется.
        assertTrue(cycle.isScheduled(start))
        assertTrue(cycle.isScheduled(start.plusDays(1)))
        assertTrue(cycle.isScheduled(start.plusDays(2)))
        assertFalse(cycle.isScheduled(start.plusDays(3)))
        assertFalse(cycle.isScheduled(start.plusDays(4)))
        assertTrue(cycle.isScheduled(start.plusDays(5)))
        assertTrue(cycle.isScheduled(start.plusDays(7)))
        assertFalse(cycle.isScheduled(start.plusDays(8)))
        assertFalse(cycle.isScheduled(start.plusDays(9)))
    }

    @Test
    fun `next scheduled date skips rest days in cycle`() {
        val cycle = daily.copy(
            scheduleType = CourseScheduleType.CYCLE,
            intervalDays = 3,
            restDays = 2,
            durationDays = 10,
            dosesPerDay = 1,
        )
        // Из первого дня отдыха (offset 3) следующий приём — через два дня.
        assertEquals(start.plusDays(5), CourseDayCalculator.nextScheduledDate(cycle, start.plusDays(3)))
        // До начала курса возвращается его первый день.
        assertEquals(start, CourseDayCalculator.nextScheduledDate(cycle, start.minusDays(5)))
        // После окончания курса расписания больше нет.
        assertNull(CourseDayCalculator.nextScheduledDate(cycle, start.plusDays(10)))
    }

    @Test
    fun `stats ignore rest days of a cycle course`() {
        val cycle = daily.copy(
            scheduleType = CourseScheduleType.CYCLE,
            intervalDays = 3,
            restDays = 2,
            durationDays = 10,
            dosesPerDay = 1,
        )
        val today = start.plusDays(20)
        val stats = CourseDayCalculator.stats(
            cycle.copy(createdEpochDay = today.toEpochDay()),
            today,
            CourseHistory(),
        )
        // 10 календарных дней курса, из них 6 дней приёма и 4 дня отдыха.
        assertEquals(6, stats.totalDays!!)
        assertEquals(6, stats.takenDays)
        assertEquals(0, stats.partialDays)
        assertEquals(0, stats.missedDays)
        assertEquals(6, stats.totalDoses!!)
        assertEquals(6, stats.takenDoses)
    }

    @Test
    fun `stats count partial and missed doses excluding rest days`() {
        val cycle = daily.copy(
            scheduleType = CourseScheduleType.CYCLE,
            intervalDays = 2,
            restDays = 1,
            durationDays = 6,
            dosesPerDay = 2,
            doseTimes = listOf(LocalTime.of(9, 0), LocalTime.of(21, 0)),
        )
        // Приём: offset 0,1, отдых 2, приём 3,4, отдых 5.
        val today = start.plusDays(6)
        val history = CourseHistory(
            skips = listOf(
                CourseSkip(courseId = 1, epochDay = start.toEpochDay(), doseIndex = 1),
                CourseSkip(courseId = 1, epochDay = start.plusDays(1).toEpochDay(), doseIndex = 0),
                CourseSkip(courseId = 1, epochDay = start.plusDays(1).toEpochDay(), doseIndex = 1),
            ),
        )
        val stats = CourseDayCalculator.stats(
            cycle.copy(createdEpochDay = today.toEpochDay()),
            today,
            history,
        )
        assertEquals(4, stats.totalDays!!)
        assertEquals(2, stats.takenDays) // offset 3 и 4 приняты целиком
        assertEquals(1, stats.partialDays) // offset 0 — одна доза пропущена
        assertEquals(1, stats.missedDays) // offset 1 — обе дозы пропущены
        assertEquals(8, stats.totalDoses!!)
        assertEquals(5, stats.takenDoses)
    }

    @Test
    fun `fixed course is scheduled only within duration days`() {
        val fiveDays = daily.copy(durationDays = 5, dosesPerDay = 1)

        assertFalse(fiveDays.isScheduled(start.minusDays(1)))
        assertTrue(fiveDays.isScheduled(start))
        assertTrue(fiveDays.isScheduled(start.plusDays(4)))
        assertFalse(fiveDays.isScheduled(start.plusDays(5)))
        assertEquals(start.plusDays(4), fiveDays.endDate)
    }

    @Test
    fun `single day course schedules only the start date`() {
        val oneDay = daily.copy(durationDays = 1, dosesPerDay = 1)

        assertTrue(oneDay.isScheduled(start))
        assertFalse(oneDay.isScheduled(start.plusDays(1)))
        assertEquals(start, oneDay.endDate)
    }

    @Test
    fun `indefinite course stays scheduled beyond nominal duration`() {
        val indefinite = daily.copy(indefinite = true, durationDays = 0)

        assertNull(indefinite.endDate)
        assertTrue(indefinite.isScheduled(start.plusDays(365)))
        assertTrue(indefinite.isWithinCourse(start.plusDays(365)))
    }

    @Test
    fun `mini calendar shows only current and future non archived courses`() {
        val today = start.plusDays(5)
        val active = daily.copy(id = 1, archived = false, finishedEpochDay = null)
        val upcoming = daily.copy(id = 2, archived = false, finishedEpochDay = null)
            .copy(startEpochDay = today.plusDays(1).toEpochDay())
        val archived = active.copy(id = 3, archived = true)
        val finished = active.copy(id = 4, finishedEpochDay = today.minusDays(1).toEpochDay())
        val expired = active.copy(id = 5, durationDays = 2)

        assertTrue(active.isShownInMiniCalendar(today))
        assertTrue(upcoming.isShownInMiniCalendar(today))
        assertFalse(archived.isShownInMiniCalendar(today))
        assertFalse(finished.isShownInMiniCalendar(today))
        assertFalse(expired.isShownInMiniCalendar(today))
    }

    @Test
    fun `reminders are scheduled only for non archived courses with reminders`() {
        assertTrue(daily.shouldScheduleReminders)
        assertFalse(daily.copy(archived = true).shouldScheduleReminders)
        assertFalse(daily.copy(remindersEnabled = false).shouldScheduleReminders)
        assertFalse(daily.copy(archived = true, remindersEnabled = false).shouldScheduleReminders)
    }

    @Test
    fun `finished course is not scheduled after finish date`() {
        val finished = daily.copy(
            durationDays = 30,
            finishedEpochDay = start.plusDays(3).toEpochDay(),
            archived = true,
        )

        assertTrue(finished.isScheduled(start.plusDays(3)))
        assertFalse(finished.isScheduled(start.plusDays(4)))
        assertTrue(finished.isFinished(start.plusDays(4)))
    }
}
