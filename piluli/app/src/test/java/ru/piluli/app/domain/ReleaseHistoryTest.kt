package ru.piluli.app.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test
import ru.piluli.app.data.local.toDomain
import ru.piluli.app.data.local.toEntity
import ru.piluli.app.notifications.PendingRepeat

class ReleaseHistoryTest {
    private val today = LocalDate.of(2026, 12, 25)
    private val first = today.minusDays(4)
    private val course = Course(
        id = 1, name = "QA", startEpochDay = first.toEpochDay(), createdEpochDay = today.toEpochDay(),
        durationDays = 5, previousTaken = false, scheduleType = CourseScheduleType.WEEKDAYS,
        weekdays = setOf(first.dayOfWeek, first.plusDays(2).dayOfWeek, today.dayOfWeek),
        dosesPerDay = 2, doseTimes = listOf(LocalTime.of(9, 0), LocalTime.of(18, 0)),
    )

    @Test fun unknownPastIsNeitherMissedNorTaken() {
        val history = CourseHistory()
        val state = CourseDayCalculator.dayState(course, first, today, history)
        assertEquals(CourseDayStatus.UNKNOWN, state.status)
        val stats = CourseDayCalculator.stats(course, today, history)
        assertEquals(0, stats.missedDays)
        assertEquals(0, stats.takenDoses)
        assertEquals(2, stats.totalDoses)
        val confirmed = course.copy(previousTaken = true)
        val full = CourseDayCalculator.stats(confirmed, today, history)
        assertEquals(4, full.takenDoses)
        assertEquals(6, full.totalDoses)
        assertFalse(CourseDayCalculator.doseTaken(confirmed, today, 0, history))
        assertFalse(CourseDayCalculator.doseTaken(confirmed, first.plusDays(1), 0, history))
    }

    @Test fun recordedHistorySurvivesScheduleChangesAndRoundTrip() {
        val previous = course.copy(doseLabel = "тест | 1\nраз")
        val changed = course.copy(
            scheduleType = CourseScheduleType.DAILY, dosesPerDay = 1, doseTimes = listOf(LocalTime.NOON),
            priorSchedules = listOf(previous.snapshot(today.toEpochDay() - 1)),
        ).toEntity().toDomain()
        assertEquals(previous.doseLabel, changed.forDate(first).doseLabel)
        assertFalse(changed.isScheduled(first.plusDays(1)))
        assertEquals(2, changed.forDate(first).dosesPerDay)
        assertEquals(1, changed.forDate(today).dosesPerDay)
        val marked = CourseHistory(intakes = listOf(CourseIntake(1, first.toEpochDay(), 1, 1, true)))
        assertEquals(listOf(false, true), CourseDayCalculator.dayState(changed, first, today, marked).doseStates)
    }

    @Test fun snoozeAfterMidnightKeepsOriginalDayAndRejectsStaleActions() {
        val at = today.plusDays(1).atTime(0, 10).atZone(ZoneId.of("Europe/Moscow"))
        val repeat = PendingRepeat(today.toEpochDay(), at.toInstant().toEpochMilli(), 3, course.doseTimes[1], true)
        assertEquals(repeat, PendingRepeat.parse(repeat.encode()))
        assertNull(PendingRepeat.parse("bad data"))
        assertTrue(repeat.valid(course.copy(repeatsEnabled = false), 1, CourseHistory(), at))
        assertFalse(repeat.valid(course.copy(archived = true), 1, CourseHistory(), at))
        assertFalse(repeat.valid(course, 0, CourseHistory(), at))
        val marked = CourseHistory(intakes = listOf(CourseIntake(1, today.toEpochDay(), 1, 0, true)))
        assertFalse(repeat.valid(course, 1, marked, at))
    }
}
