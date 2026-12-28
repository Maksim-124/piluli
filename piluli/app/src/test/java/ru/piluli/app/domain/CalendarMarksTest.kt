package ru.piluli.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarMarksTest {

    private fun course(
        id: Long,
        name: String = "Course $id",
        start: LocalDate,
        durationDays: Int = 10,
        dosesPerDay: Int = 1,
        color: EventColor = EventColor.SAGE,
        scheduleType: CourseScheduleType = CourseScheduleType.DAILY,
        intervalDays: Int = 2,
        restDays: Int = 0,
        createdEpochDay: Long = start.toEpochDay(),
    ) = Course(
        id = id,
        name = name,
        startEpochDay = start.toEpochDay(),
        createdEpochDay = createdEpochDay,
        durationDays = durationDays,
        dosesPerDay = dosesPerDay,
        color = color,
        scheduleType = scheduleType,
        intervalDays = intervalDays,
        restDays = restDays,
    )

    private fun intake(courseId: Long, date: LocalDate, doseIndex: Int = 0) = CourseIntake(
        courseId = courseId,
        epochDay = date.toEpochDay(),
        doseIndex = doseIndex,
        takenAtMillis = 0L,
        retroactive = false,
    )

    private fun skip(courseId: Long, date: LocalDate, doseIndex: Int = 0) = CourseSkip(
        courseId = courseId,
        epochDay = date.toEpochDay(),
        doseIndex = doseIndex,
    )

    @Test
    fun `date without assignments is empty including pause between courses`() {
        val startA = LocalDate.of(2026, 3, 1)
        val startB = LocalDate.of(2026, 3, 6)
        val today = LocalDate.of(2026, 3, 15)
        val courses = listOf(
            course(1, start = startA, durationDays = 3),
            course(2, start = startB, durationDays = 3),
        )
        val pause = LocalDate.of(2026, 3, 4)
        val marks = CalendarMarks.forDay(pause, courses, today = today, history = CourseHistory())
        assertTrue(marks.isEmpty)
        assertTrue(marks.doses.isEmpty())
        assertTrue(marks.taskColors.isEmpty())
    }

    @Test
    fun `single course past is taken today and future are scheduled only`() {
        val start = LocalDate.of(2026, 4, 1)
        val today = LocalDate.of(2026, 4, 5)
        val c = course(1, start = start, durationDays = 10, createdEpochDay = today.toEpochDay())
        val history = CourseHistory()

        val past = CalendarMarks.forDay(start, listOf(c), today = today, history = history)
        assertEquals(1, past.doses.size)
        assertTrue(past.doses.single().taken)

        val todayMarks = CalendarMarks.forDay(today, listOf(c), today = today, history = history)
        assertEquals(1, todayMarks.doses.size)
        assertFalse(todayMarks.doses.single().taken)

        val future = CalendarMarks.forDay(today.plusDays(1), listOf(c), today = today, history = history)
        assertEquals(1, future.doses.size)
        assertFalse(future.doses.single().taken)
    }

    @Test
    fun `skip in past shows not taken and explicit intake today shows taken`() {
        val start = LocalDate.of(2026, 4, 1)
        val today = LocalDate.of(2026, 4, 5)
        val c = course(1, start = start, durationDays = 10)

        val skipped = CalendarMarks.forDay(
            date = start,
            courses = listOf(c),
            today = today,
            history = CourseHistory(skips = listOf(skip(1, start))),
        )
        assertEquals(1, skipped.doses.size)
        assertFalse(skipped.doses.single().taken)

        val takenToday = CalendarMarks.forDay(
            date = today,
            courses = listOf(c),
            today = today,
            history = CourseHistory(intakes = listOf(intake(1, today))),
        )
        assertEquals(1, takenToday.doses.size)
        assertTrue(takenToday.doses.single().taken)

        // Отмена отметки — снова назначено и не принято.
        val unmarked = CalendarMarks.forDay(
            date = today,
            courses = listOf(c),
            today = today,
            history = CourseHistory(),
        )
        assertFalse(unmarked.doses.single().taken)
    }

    @Test
    fun `multiple doses per day are tracked separately`() {
        val start = LocalDate.of(2026, 5, 1)
        val today = LocalDate.of(2026, 5, 2)
        val c = course(1, start = start, durationDays = 5, dosesPerDay = 4)
        val history = CourseHistory(
            intakes = listOf(intake(1, today, 0), intake(1, today, 2)),
        )
        val marks = CalendarMarks.forDay(today, listOf(c), today = today, history = history)
        assertEquals(4, marks.doses.size)
        assertEquals(listOf(true, false, true, false), marks.doses.map { it.taken })
        assertEquals(listOf(0, 1, 2, 3), marks.doses.map { it.doseIndex })
    }

    @Test
    fun `partial overlap keeps courses independent`() {
        val startA = LocalDate.of(2026, 6, 1)
        val startB = LocalDate.of(2026, 6, 3)
        val today = LocalDate.of(2026, 6, 10)
        val a = course(1, start = startA, durationDays = 5, color = EventColor.SAGE)
        val b = course(2, start = startB, durationDays = 5, color = EventColor.TEAL)
        val overlap = LocalDate.of(2026, 6, 4)
        val history = CourseHistory(
            intakes = listOf(intake(1, overlap)),
            skips = listOf(skip(2, overlap)),
        )
        val marks = CalendarMarks.forDay(overlap, listOf(a, b), today = today, history = history)
        assertEquals(2, marks.doses.size)
        val markA = marks.doses.first { it.courseId == 1L }
        val markB = marks.doses.first { it.courseId == 2L }
        assertTrue(markA.taken)
        assertFalse(markB.taken)
        assertEquals(EventColor.SAGE, markA.color)
        assertEquals(EventColor.TEAL, markB.color)

        // Отметка курса A не влияет на курс B.
        val common = LocalDate.of(2026, 6, 5)
        assertTrue(a.isScheduled(common) && b.isScheduled(common))
        val commonMarks = CalendarMarks.forDay(
            date = common,
            courses = listOf(a, b),
            today = today,
            history = CourseHistory(
                intakes = listOf(intake(1, common)),
                skips = listOf(skip(2, common)),
            ),
        )
        assertEquals(2, commonMarks.doses.size)
        assertTrue(commonMarks.doses.first { it.courseId == 1L }.taken)
        assertFalse(commonMarks.doses.first { it.courseId == 2L }.taken)
    }

    @Test
    fun `full overlap keeps all doses of both courses separate`() {
        val start = LocalDate.of(2026, 7, 1)
        val today = LocalDate.of(2026, 7, 5)
        val a = course(
            1,
            start = start,
            durationDays = 5,
            dosesPerDay = 2,
            color = EventColor.GOLD,
            createdEpochDay = today.toEpochDay(),
        )
        val b = course(
            2,
            start = start,
            durationDays = 5,
            dosesPerDay = 2,
            color = EventColor.ROSE,
            createdEpochDay = today.toEpochDay(),
        )
        val date = LocalDate.of(2026, 7, 3)
        val history = CourseHistory(intakes = listOf(intake(2, date, 1)))
        val marks = CalendarMarks.forDay(date, listOf(a, b), today = today, history = history)
        assertEquals(4, marks.doses.size)
        assertEquals(2, marks.doses.count { it.courseId == 1L })
        assertEquals(2, marks.doses.count { it.courseId == 2L })
        assertTrue(marks.doses.first { it.courseId == 2L && it.doseIndex == 1 }.taken)
        assertTrue(marks.doses.filter { it.courseId == 1L }.all { it.taken })
        assertEquals(EventColor.GOLD, marks.doses.first { it.courseId == 1L }.color)
        assertEquals(EventColor.ROSE, marks.doses.first { it.courseId == 2L }.color)
    }

    @Test
    fun `course starting next day and course with pause`() {
        val startA = LocalDate.of(2026, 8, 1)
        val startB = LocalDate.of(2026, 8, 4)
        val today = LocalDate.of(2026, 8, 10)
        val a = course(1, start = startA, durationDays = 3) // 1,2,3
        val b = course(2, start = startB, durationDays = 3) // 4,5,6
        val courses = listOf(a, b)

        val lastA = LocalDate.of(2026, 8, 3)
        val nextDay = LocalDate.of(2026, 8, 4)
        val marksA = CalendarMarks.forDay(lastA, courses, today = today, history = CourseHistory())
        assertEquals(listOf(1L), marksA.doses.map { it.courseId })
        val marksB = CalendarMarks.forDay(nextDay, courses, today = today, history = CourseHistory())
        assertEquals(listOf(2L), marksB.doses.map { it.courseId })
        val pause = LocalDate.of(2026, 8, 7)
        assertTrue(CalendarMarks.forDay(pause, courses, today = today, history = CourseHistory()).isEmpty)
    }

    @Test
    fun `month boundary has correct marks and neighbors are empty`() {
        val start = LocalDate.of(2026, 1, 28)
        val today = LocalDate.of(2026, 2, 10)
        val c = course(
            1,
            start = start,
            durationDays = 10,
            createdEpochDay = today.toEpochDay(),
        ) // Jan 28 .. Feb 6
        val courses = listOf(c)
        val history = CourseHistory()

        val jan31 = CalendarMarks.forDay(LocalDate.of(2026, 1, 31), courses, today = today, history = history)
        assertEquals(1, jan31.doses.size)
        assertTrue(jan31.doses.single().taken)

        val feb1 = CalendarMarks.forDay(LocalDate.of(2026, 2, 1), courses, today = today, history = history)
        assertEquals(1, feb1.doses.size)
        assertTrue(feb1.doses.single().taken)

        assertTrue(
            CalendarMarks.forDay(LocalDate.of(2026, 1, 27), courses, today = today, history = history).isEmpty,
        )
        assertTrue(
            CalendarMarks.forDay(LocalDate.of(2026, 2, 7), courses, today = today, history = history).isEmpty,
        )
    }

    @Test
    fun `changing course schedule changes marks with same history`() {
        val start = LocalDate.of(2026, 9, 1)
        val today = LocalDate.of(2026, 9, 2)
        val date = today
        val history = CourseHistory(intakes = listOf(intake(1, date)))
        val original = course(1, start = start, durationDays = 2, dosesPerDay = 1)

        assertTrue(
            CalendarMarks.forDay(LocalDate.of(2026, 9, 4), listOf(original), today = today, history = history).isEmpty,
        )
        val originalDay = CalendarMarks.forDay(date, listOf(original), today = today, history = history)
        assertEquals(1, originalDay.doses.size)
        assertTrue(originalDay.doses.single().taken)

        val changed = original.copy(durationDays = 5, dosesPerDay = 2)
        val extended = CalendarMarks.forDay(
            LocalDate.of(2026, 9, 4),
            listOf(changed),
            today = today,
            history = history,
        )
        assertEquals(2, extended.doses.size)
        assertTrue(extended.doses.none { it.taken })

        val changedDay = CalendarMarks.forDay(date, listOf(changed), today = today, history = history)
        assertEquals(2, changedDay.doses.size)
        assertTrue(changedDay.doses.first { it.doseIndex == 0 }.taken)
        assertFalse(changedDay.doses.first { it.doseIndex == 1 }.taken)
    }

    @Test
    fun `unmarked past dose after midnight is shown as not taken`() {
        val start = LocalDate.of(2026, 11, 1)
        val today = start.plusDays(1)
        val c = course(1, start = start, durationDays = 5, dosesPerDay = 2)
        val marks = CalendarMarks.forDay(start, listOf(c), today = today, history = CourseHistory())
        assertEquals(2, marks.doses.size)
        assertEquals(listOf(false, false), marks.doses.map { it.taken })
    }

    @Test
    fun `bulk default marks only days before creation`() {
        val start = LocalDate.of(2026, 11, 1)
        val created = start.plusDays(3)
        val today = start.plusDays(5)
        val c = course(1, start = start, durationDays = 10, createdEpochDay = created.toEpochDay())

        val before = CalendarMarks.forDay(start.plusDays(2), listOf(c), today = today, history = CourseHistory())
        assertTrue(before.doses.single().taken)

        val createdDay = CalendarMarks.forDay(created, listOf(c), today = today, history = CourseHistory())
        assertFalse(createdDay.doses.single().taken)

        val after = CalendarMarks.forDay(created.plusDays(1), listOf(c), today = today, history = CourseHistory())
        assertFalse(after.doses.single().taken)
    }

    @Test
    fun `finished and archived courses keep marks before finish only`() {
        val start = LocalDate.of(2026, 12, 1)
        val finishedAt = start.plusDays(2)
        val today = start.plusDays(10)
        val finished = course(1, start = start, durationDays = 10).copy(
            archived = true,
            finishedEpochDay = finishedAt.toEpochDay(),
        )
        val archived = course(2, start = start, durationDays = 10).copy(archived = true)
        val history = CourseHistory(
            intakes = listOf(intake(1, start.plusDays(1)), intake(2, start.plusDays(1))),
        )

        val beforeFinish = CalendarMarks.forDay(
            start.plusDays(1),
            listOf(finished, archived),
            today = today,
            history = history,
        )
        assertEquals(2, beforeFinish.doses.size)
        assertTrue(beforeFinish.doses.all { it.taken })

        val afterFinish = CalendarMarks.forDay(
            finishedAt.plusDays(1),
            listOf(finished, archived),
            today = today,
            history = history,
        )
        assertEquals(1, afterFinish.doses.size)
        assertEquals(2L, afterFinish.doses.single().courseId)
    }

    @Test
    fun `tasks appear only on their own date`() {
        val date = LocalDate.of(2026, 10, 5)
        val tasks = listOf(
            Task(id = 1, title = "A", dateEpochDay = date.toEpochDay(), color = EventColor.BURGUNDY),
            Task(id = 2, title = "B", dateEpochDay = date.toEpochDay(), color = EventColor.SKY),
            Task(id = 3, title = "C", dateEpochDay = date.plusDays(1).toEpochDay(), color = EventColor.GOLD),
        )
        val marks = CalendarMarks.forDay(
            date = date,
            courses = emptyList(),
            tasks = tasks,
            today = date,
            history = CourseHistory(),
        )
        assertEquals(listOf(EventColor.BURGUNDY, EventColor.SKY), marks.taskColors)
        assertTrue(marks.doses.isEmpty())
        assertFalse(marks.isEmpty)

        val other = CalendarMarks.forDay(
            date = date.plusDays(2),
            courses = emptyList(),
            tasks = tasks,
            today = date,
            history = CourseHistory(),
        )
        assertTrue(other.isEmpty)
    }
}
