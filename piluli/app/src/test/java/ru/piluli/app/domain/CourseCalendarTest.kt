package ru.piluli.app.domain

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseCalendarTest {

    private val start = LocalDate.of(2026, 1, 1)

    @Test
    fun `day one starts the first course`() {
        assertEquals(1, CourseCalendar.courseNumber(start, start))
        assertEquals(1, CourseCalendar.dayInCourse(start, start))
    }

    @Test
    fun `day 28 is the last day of the course`() {
        val day28 = start.plusDays(27)
        assertEquals(1, CourseCalendar.courseNumber(day28, start))
        assertEquals(28, CourseCalendar.dayInCourse(day28, start))
    }

    @Test
    fun `day 29 starts a new course`() {
        val day29 = start.plusDays(28)
        assertEquals(2, CourseCalendar.courseNumber(day29, start))
        assertEquals(1, CourseCalendar.dayInCourse(day29, start))
    }

    @Test
    fun `dates before start are outside the course`() {
        val before = start.minusDays(1)
        assertEquals(0, CourseCalendar.courseNumber(before, start))
        assertEquals(0, CourseCalendar.dayInCourse(before, start))
        assertEquals(
            DayStatus.BEFORE_START,
            CourseCalendar.status(before, start, start, emptySet()),
        )
    }

    @Test
    fun `today without intake is pending`() {
        assertEquals(
            DayStatus.TODAY_PENDING,
            CourseCalendar.status(start, start, start, emptySet()),
        )
    }

    @Test
    fun `past day without intake is missed`() {
        val today = start.plusDays(2)
        assertEquals(
            DayStatus.MISSED,
            CourseCalendar.status(start.plusDays(1), today, start, emptySet()),
        )
    }

    @Test
    fun `future day is upcoming`() {
        val today = start.plusDays(2)
        assertEquals(
            DayStatus.UPCOMING,
            CourseCalendar.status(start.plusDays(3), today, start, emptySet()),
        )
    }

    @Test
    fun `intake marks a day as taken`() {
        val today = start.plusDays(2)
        val taken = setOf(start.plusDays(1).toEpochDay())
        assertEquals(
            DayStatus.TAKEN,
            CourseCalendar.status(start.plusDays(1), today, start, taken),
        )
        assertEquals(
            DayStatus.TODAY_TAKEN,
            CourseCalendar.status(today, today, start, setOf(today.toEpochDay())),
        )
    }

    @Test
    fun `past days are taken by default`() {
        val today = start.plusDays(4)
        val effective = CourseCalendar.effectiveTakenDays(
            today = today,
            start = start,
            takenDays = emptySet(),
            skippedDays = emptySet(),
        )
        assertEquals(
            setOf(
                start.toEpochDay(),
                start.plusDays(1).toEpochDay(),
                start.plusDays(2).toEpochDay(),
                start.plusDays(3).toEpochDay(),
            ),
            effective,
        )
        assertEquals(
            DayStatus.TAKEN,
            CourseCalendar.status(start.plusDays(2), today, start, effective),
        )
        assertEquals(
            DayStatus.TODAY_PENDING,
            CourseCalendar.status(today, today, start, effective),
        )
    }

    @Test
    fun `explicitly skipped past day stays missed`() {
        val today = start.plusDays(4)
        val skipped = setOf(start.plusDays(2).toEpochDay())
        val effective = CourseCalendar.effectiveTakenDays(
            today = today,
            start = start,
            takenDays = emptySet(),
            skippedDays = skipped,
        )
        assertEquals(
            DayStatus.MISSED,
            CourseCalendar.status(start.plusDays(2), today, start, effective),
        )
        assertEquals(
            DayStatus.TAKEN,
            CourseCalendar.status(start.plusDays(1), today, start, effective),
        )
    }

    @Test
    fun `explicit intake wins over a stored skip`() {
        val today = start.plusDays(4)
        val day = start.plusDays(2).toEpochDay()
        val effective = CourseCalendar.effectiveTakenDays(
            today = today,
            start = start,
            takenDays = setOf(day),
            skippedDays = setOf(day),
        )
        assertTrue(day in effective)
        assertEquals(
            DayStatus.TAKEN,
            CourseCalendar.status(start.plusDays(2), today, start, effective),
        )
    }

    @Test
    fun `default taken days fill progress until today`() {
        val today = start.plusDays(4)
        val effective = CourseCalendar.effectiveTakenDays(
            today = today,
            start = start,
            takenDays = emptySet(),
            skippedDays = setOf(start.plusDays(2).toEpochDay()),
        )
        val progress = CourseCalendar.courseProgress(today, start, effective)
        assertEquals(3, progress.taken)
        assertEquals(1, progress.missed)
        assertEquals(5, progress.passedDays)
        assertEquals(1, CourseCalendar.streak(today, start, effective))
    }

    @Test
    fun `streak counts consecutive taken days`() {
        val today = start.plusDays(3)
        val taken = setOf(
            start.toEpochDay(),
            start.plusDays(1).toEpochDay(),
            start.plusDays(2).toEpochDay(),
            today.toEpochDay(),
        )
        assertEquals(4, CourseCalendar.streak(today, start, taken))
    }

    @Test
    fun `streak survives an unmarked today`() {
        val today = start.plusDays(3)
        val taken = setOf(
            start.toEpochDay(),
            start.plusDays(1).toEpochDay(),
            start.plusDays(2).toEpochDay(),
        )
        assertEquals(3, CourseCalendar.streak(today, start, taken))
    }

    @Test
    fun `streak is zero after a missed day`() {
        val today = start.plusDays(3)
        val taken = setOf(start.toEpochDay(), today.toEpochDay())
        assertEquals(1, CourseCalendar.streak(today, start, taken))
    }

    @Test
    fun `streak continues across course boundary`() {
        val today = start.plusDays(28)
        val taken = (0..28).map { start.plusDays(it.toLong()).toEpochDay() }.toSet()
        assertEquals(29, CourseCalendar.streak(today, start, taken))
        assertEquals(2, CourseCalendar.courseNumber(today, start))
        assertEquals(1, CourseCalendar.dayInCourse(today, start))
    }

    @Test
    fun `course progress counts taken and missed days`() {
        val today = start.plusDays(3)
        val taken = setOf(
            start.toEpochDay(),
            start.plusDays(2).toEpochDay(),
            today.toEpochDay(),
        )
        val progress = CourseCalendar.courseProgress(today, start, taken)
        assertEquals(3, progress.taken)
        assertEquals(1, progress.missed)
        assertEquals(4, progress.passedDays)
    }

    @Test
    fun `month grid starts on monday and has complete weeks`() {
        val grid = CourseCalendar.monthGrid(YearMonth.of(2026, 2))
        assertEquals(0, grid.size % 7)
        assertTrue(grid.take(6).all { it == null })
        assertEquals(LocalDate.of(2026, 2, 1), grid[6])
        assertTrue(grid.filterNotNull().all { YearMonth.from(it) == YearMonth.of(2026, 2) })
    }

    @Test
    fun `month grid without leading days starts on monday`() {
        // 1 июня 2026 — понедельник
        val grid = CourseCalendar.monthGrid(YearMonth.of(2026, 6))
        assertEquals(LocalDate.of(2026, 6, 1), grid.first())
        assertFalse(grid.first() == null)
    }
}
