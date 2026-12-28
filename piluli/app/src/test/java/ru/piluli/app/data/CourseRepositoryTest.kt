package ru.piluli.app.data

import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.piluli.app.data.local.CourseDao
import ru.piluli.app.data.local.CourseEntity
import ru.piluli.app.data.local.CourseIntakeEntity
import ru.piluli.app.data.local.CourseSkipEntity
import ru.piluli.app.domain.CalendarMarks
import ru.piluli.app.domain.Course
import ru.piluli.app.domain.CourseHistory
import ru.piluli.app.domain.CourseScheduleType
import ru.piluli.app.domain.EventColor

private class FakeCourseDao : CourseDao {

    private val courses = MutableStateFlow<List<CourseEntity>>(emptyList())
    private val intakes = MutableStateFlow<List<CourseIntakeEntity>>(emptyList())
    private val skips = MutableStateFlow<List<CourseSkipEntity>>(emptyList())
    private var nextId = 1L

    private fun List<CourseEntity>.sortedCourses() =
        sortedWith(compareBy<CourseEntity> { it.startEpochDay }.thenBy { it.id })

    override fun observeActive(): Flow<List<CourseEntity>> =
        courses.map { list -> list.filter { !it.archived }.sortedCourses() }

    override fun observeArchived(): Flow<List<CourseEntity>> =
        courses.map { list -> list.filter { it.archived }.sortedByDescending { it.createdAtMillis } }

    override fun observeAll(): Flow<List<CourseEntity>> = courses.map { it.sortedCourses() }

    override suspend fun getAllOnce(): List<CourseEntity> = courses.value.sortedCourses()

    override suspend fun get(id: Long): CourseEntity? = courses.value.firstOrNull { it.id == id }

    override suspend fun count(): Int = courses.value.size

    override suspend fun insert(course: CourseEntity): Long {
        val id = if (course.id == 0L) nextId++ else course.id
        val stored = course.copy(id = id)
        courses.value = courses.value.filter { it.id != id } + stored
        return id
    }

    override suspend fun insertAll(courses: List<CourseEntity>) {
        courses.forEach { insert(it) }
    }

    override suspend fun update(course: CourseEntity) {
        courses.value = courses.value.map { if (it.id == course.id) course else it }
    }

    override suspend fun delete(id: Long) {
        courses.value = courses.value.filter { it.id != id }
    }

    override fun observeIntakes(): Flow<List<CourseIntakeEntity>> =
        intakes.map { list -> list.sortedBy { it.epochDay } }

    override fun observeSkips(): Flow<List<CourseSkipEntity>> =
        skips.map { list -> list.sortedBy { it.epochDay } }

    override fun observeIntakes(courseId: Long): Flow<List<CourseIntakeEntity>> =
        intakes.map { list -> list.filter { it.courseId == courseId }.sortedBy { it.epochDay } }

    override fun observeSkips(courseId: Long): Flow<List<CourseSkipEntity>> =
        skips.map { list -> list.filter { it.courseId == courseId }.sortedBy { it.epochDay } }

    override suspend fun intakesForDay(courseId: Long, epochDay: Long): List<CourseIntakeEntity> =
        intakes.value.filter { it.courseId == courseId && it.epochDay == epochDay }

    override suspend fun skipsForDay(courseId: Long, epochDay: Long): List<CourseSkipEntity> =
        skips.value.filter { it.courseId == courseId && it.epochDay == epochDay }

    override suspend fun upsertIntake(intake: CourseIntakeEntity) {
        intakes.value = intakes.value.filter {
            !(it.courseId == intake.courseId && it.epochDay == intake.epochDay && it.doseIndex == intake.doseIndex)
        } + intake
    }

    override suspend fun upsertIntakes(intakes: List<CourseIntakeEntity>) {
        intakes.forEach { upsertIntake(it) }
    }

    override suspend fun deleteIntake(courseId: Long, epochDay: Long, doseIndex: Int) {
        intakes.value = intakes.value.filter {
            !(it.courseId == courseId && it.epochDay == epochDay && it.doseIndex == doseIndex)
        }
    }

    override suspend fun upsertSkip(skip: CourseSkipEntity) {
        skips.value = skips.value.filter {
            !(it.courseId == skip.courseId && it.epochDay == skip.epochDay && it.doseIndex == skip.doseIndex)
        } + skip
    }

    override suspend fun deleteSkip(courseId: Long, epochDay: Long, doseIndex: Int) {
        skips.value = skips.value.filter {
            !(it.courseId == courseId && it.epochDay == epochDay && it.doseIndex == doseIndex)
        }
    }

    override suspend fun intakeCount(courseId: Long): Int =
        intakes.value.count { it.courseId == courseId }

    override suspend fun skipCount(courseId: Long): Int =
        skips.value.count { it.courseId == courseId }

    override suspend fun deleteIntakes(courseId: Long) {
        intakes.value = intakes.value.filter { it.courseId != courseId }
    }

    override suspend fun deleteSkips(courseId: Long) {
        skips.value = skips.value.filter { it.courseId != courseId }
    }
}

class CourseRepositoryTest {

    private fun course(
        id: Long = 0,
        name: String = "Course",
        start: LocalDate,
        durationDays: Int = 10,
        dosesPerDay: Int = 1,
        color: EventColor = EventColor.SAGE,
        createdEpochDay: Long = start.toEpochDay(),
    ) = Course(
        id = id,
        name = name,
        startEpochDay = start.toEpochDay(),
        createdEpochDay = createdEpochDay,
        durationDays = durationDays,
        dosesPerDay = dosesPerDay,
        doseTimes = List(dosesPerDay) { LocalTime.of(9 + it * 4, 0) },
        color = color,
        scheduleType = CourseScheduleType.DAILY,
    )

    @Test
    fun `creating second course keeps first history`() = runTest {
        val dao = FakeCourseDao()
        val repo = CourseRepository(dao)
        val today = LocalDate.of(2026, 3, 20)
        val startA = LocalDate.of(2026, 3, 1)

        val idA = repo.create(course(name = "A", start = startA))
        val a = repo.get(idA)!!
        repo.markDose(a, startA, 0, today)
        repo.unmarkDose(a, startA.plusDays(1), 0, today)

        val before = repo.history.first()
        assertTrue(before.isExplicitlyTaken(idA, startA.toEpochDay(), 0))
        assertTrue(before.isSkipped(idA, startA.plusDays(1).toEpochDay(), 0))

        repo.create(course(name = "B", start = startA.plusDays(5)))
        repo.create(course(name = "C", start = startA.plusDays(20)))

        val after = repo.history.first()
        assertEquals(before, after)
        assertTrue(after.isExplicitlyTaken(idA, startA.toEpochDay(), 0))
        assertTrue(after.isSkipped(idA, startA.plusDays(1).toEpochDay(), 0))
        assertEquals(3, repo.courses.first().size)
    }

    @Test
    fun `mark and unmark update history with independent keys`() = runTest {
        val today = LocalDate.of(2026, 4, 10)
        val past = LocalDate.of(2026, 4, 5)
        val dao = FakeCourseDao()
        val repo = CourseRepository(dao)
        val idA = repo.create(course(name = "A", start = past, dosesPerDay = 2, color = EventColor.SAGE))
        val idB = repo.create(course(name = "B", start = past, dosesPerDay = 2, color = EventColor.TEAL))
        val a = repo.get(idA)!!
        val b = repo.get(idB)!!

        repo.markDose(a, past, 0, today)
        repo.markDose(a, past, 1, today)
        repo.markDose(b, past, 0, today)
        repo.markDose(a, today, 0, today)

        val history = repo.history.first()
        assertEquals(4, history.intakes.size)
        assertTrue(history.isExplicitlyTaken(idA, past.toEpochDay(), 0))
        assertTrue(history.isExplicitlyTaken(idA, past.toEpochDay(), 1))
        assertTrue(history.isExplicitlyTaken(idB, past.toEpochDay(), 0))
        assertFalse(history.isExplicitlyTaken(idB, past.toEpochDay(), 1))
        assertTrue(history.isExplicitlyTaken(idA, today.toEpochDay(), 0))

        // Прошлый день: unmark создаёт skip только для своего ключа.
        repo.unmarkDose(a, past, 0, today)
        val afterPast = repo.history.first()
        assertFalse(afterPast.isExplicitlyTaken(idA, past.toEpochDay(), 0))
        assertTrue(afterPast.isSkipped(idA, past.toEpochDay(), 0))
        assertTrue(afterPast.isExplicitlyTaken(idA, past.toEpochDay(), 1))
        assertTrue(afterPast.isExplicitlyTaken(idB, past.toEpochDay(), 0))
        assertFalse(afterPast.isSkipped(idB, past.toEpochDay(), 0))

        // Сегодня: unmark удаляет отметку и не создаёт skip.
        repo.unmarkDose(a, today, 0, today)
        val afterToday = repo.history.first()
        assertFalse(afterToday.isExplicitlyTaken(idA, today.toEpochDay(), 0))
        assertFalse(afterToday.isSkipped(idA, today.toEpochDay(), 0))
        assertTrue(afterToday.intakes.none { it.courseId == idA && it.epochDay == today.toEpochDay() })
        assertTrue(afterToday.skips.none { it.courseId == idA && it.epochDay == today.toEpochDay() })
    }

    @Test
    fun `new repository over same dao sees same history and courses`() = runTest {
        val dao = FakeCourseDao()
        val today = LocalDate.of(2026, 5, 10)
        val start = LocalDate.of(2026, 5, 1)
        val repo = CourseRepository(dao)
        val id = repo.create(course(name = "A", start = start))
        val a = repo.get(id)!!
        repo.markDose(a, start, 0, today)
        repo.unmarkDose(a, start.plusDays(1), 0, today)

        val history = repo.history.first()
        val courses = repo.courses.first()
        val marks = CalendarMarks.forDay(start, courses, today = today, history = history)

        val relaunched = CourseRepository(dao)
        assertEquals(history, relaunched.history.first())
        assertEquals(courses, relaunched.courses.first())
        assertEquals(
            marks,
            CalendarMarks.forDay(
                start,
                relaunched.courses.first(),
                today = today,
                history = relaunched.history.first(),
            ),
        )
        assertTrue(marks.doses.single().taken)
    }

    @Test
    fun `schedule changes only affect future doses after a mark today`() = runTest {
        val today = LocalDate.of(2026, 6, 10)
        val start = today.minusDays(1)
        val dao = FakeCourseDao()
        val repo = CourseRepository(dao)
        val id = repo.create(
            course(name = "A", start = start, durationDays = 3, dosesPerDay = 1),
        )
        val initial = repo.get(id)!!
        assertEquals(1, initial.doseTimes.size)
        repo.markDose(initial, today, 0, today)
        repo.unmarkDose(initial, start, 0, today)

        val historyBefore = repo.history.first()
        assertTrue(historyBefore.isExplicitlyTaken(id, today.toEpochDay(), 0))
        assertTrue(historyBefore.isSkipped(id, start.toEpochDay(), 0))

        val nextDate = today.plusDays(1)
        val beforeMarks = CalendarMarks.forDay(
            nextDate,
            repo.courses.first(),
            today = today,
            history = historyBefore,
        )
        assertEquals(1, beforeMarks.doses.size)
        assertFalse(beforeMarks.doses.single().taken)

        val changed = initial.copy(
            durationDays = 5,
            dosesPerDay = 2,
            doseTimes = List(2) { LocalTime.of(9 + it * 4, 0) },
        )
        repo.save(changed, today)

        val updated = repo.get(id)!!
        assertEquals(5, updated.durationDays)
        assertEquals(2, updated.dosesPerDay)
        assertEquals(2, updated.doseTimes.size)
        val historyAfter = repo.history.first()
        assertEquals(historyBefore, historyAfter)
        assertTrue(historyAfter.isExplicitlyTaken(id, today.toEpochDay(), 0))
        assertTrue(historyAfter.isSkipped(id, start.toEpochDay(), 0))

        val todayMarks = CalendarMarks.forDay(
            today,
            repo.courses.first(),
            today = today,
            history = historyAfter,
        )
        assertEquals(1, todayMarks.doses.size)
        assertTrue(todayMarks.doses.first { it.doseIndex == 0 }.taken)

        val startMarks = CalendarMarks.forDay(
            start,
            repo.courses.first(),
            today = today,
            history = historyAfter,
        )
        assertEquals(1, startMarks.doses.size)
        assertFalse(startMarks.doses.first { it.doseIndex == 0 }.taken)

        val futureMarks = CalendarMarks.forDay(
            today.plusDays(3),
            repo.courses.first(),
            today = today,
            history = historyAfter,
        )
        assertEquals(2, futureMarks.doses.size)
        assertTrue(futureMarks.doses.none { it.taken })
    }

    @Test
    fun `unmark before created day creates skip and shows not taken`() = runTest {
        val start = LocalDate.of(2026, 7, 1)
        val created = start.plusDays(3)
        val today = start.plusDays(4)
        val dao = FakeCourseDao()
        val repo = CourseRepository(dao)
        val id = repo.create(
            course(name = "A", start = start, createdEpochDay = created.toEpochDay()),
        )
        val a = repo.get(id)!!

        val defaultMarks = CalendarMarks.forDay(
            start,
            repo.courses.first(),
            today = today,
            history = repo.history.first(),
        )
        assertTrue(defaultMarks.doses.single().taken)

        repo.unmarkDose(a, start, 0, today)
        val history = repo.history.first()
        assertTrue(history.isSkipped(id, start.toEpochDay(), 0))
        val skippedMarks = CalendarMarks.forDay(
            start,
            repo.courses.first(),
            today = today,
            history = history,
        )
        assertFalse(skippedMarks.doses.single().taken)

        val createdDayMarks = CalendarMarks.forDay(
            created,
            repo.courses.first(),
            today = today,
            history = history,
        )
        assertFalse(createdDayMarks.doses.single().taken)
    }

    @Test
    fun `reset history makes even default past days not taken`() = runTest {
        val start = LocalDate.of(2026, 8, 1)
        val created = start.plusDays(3)
        val today = start.plusDays(4)
        val dao = FakeCourseDao()
        val repo = CourseRepository(dao)
        val id = repo.create(
            course(name = "A", start = start, createdEpochDay = created.toEpochDay()),
        )
        val a = repo.get(id)!!

        repo.resetHistory(a, today)
        val history = repo.historyFor(id)
        assertTrue(history.skips.isEmpty())
        assertEquals(false, repo.get(id)!!.previousTaken)
        val marks = CalendarMarks.forDay(
            start,
            repo.courses.first(),
            today = today,
            history = history,
        )
        assertFalse(marks.doses.single().taken)
    }

    @Test
    fun `archiving keeps history out of active list and does not reschedule`() = runTest {
        val today = LocalDate.now()
        val dao = FakeCourseDao()
        val repo = CourseRepository(dao)
        val id = repo.create(
            course(
                name = "Archived",
                start = today,
                durationDays = 10,
                dosesPerDay = 2,
                createdEpochDay = today.toEpochDay(),
            ),
        )
        val created = repo.get(id)!!
        repo.markDose(created, today, 0, today)

        repo.archive(id)

        val activeAfterArchive = repo.courses.first()
        assertTrue(activeAfterArchive.isEmpty())
        val archived = repo.archivedCourses.first()
        assertEquals(1, archived.size)
        assertEquals(id, archived.single().id)
        assertTrue(archived.single().archived)
        assertFalse(archived.single().shouldScheduleReminders)

        val all = repo.allCourses.first()
        assertEquals(1, all.size)
        assertEquals(id, all.single().id)
        assertTrue(all.single().archived)

        val history = repo.historyFor(id)
        assertEquals(1, history.intakes.size)
        assertTrue(history.isExplicitlyTaken(id, today.toEpochDay(), 0))

        val marks = CalendarMarks.forDay(
            today,
            all,
            today = today,
            history = repo.history.first(),
        )
        assertEquals(2, marks.doses.size)
        assertEquals(listOf(true, false), marks.doses.map { it.taken })

        // Повторное наблюдение flows не сбрасывает archived.
        repo.courses.first()
        repo.archivedCourses.first()
        repo.allCourses.first()
        assertTrue(repo.get(id)!!.archived)
        assertTrue(repo.courses.first().isEmpty())
        assertTrue(repo.archivedCourses.first().single().archived)

        repo.restore(id)

        val activeAfterRestore = repo.courses.first()
        assertEquals(1, activeAfterRestore.size)
        assertEquals(id, activeAfterRestore.single().id)
        assertFalse(activeAfterRestore.single().archived)
        assertTrue(repo.archivedCourses.first().isEmpty())
        assertTrue(repo.allCourses.first().single().archived.not())
        val historyAfterRestore = repo.historyFor(id)
        assertEquals(1, historyAfterRestore.intakes.size)
        assertTrue(historyAfterRestore.isExplicitlyTaken(id, today.toEpochDay(), 0))
    }

    @Test
    fun restoringFinishedCourseDoesNotInventMissedDoses() = runTest {
        val repo = CourseRepository(FakeCourseDao())
        val today = LocalDate.of(2026, 9, 5)
        val start = today.minusDays(4)
        val id = repo.create(course(name = "QA", start = start, durationDays = 10))
        repo.markDose(repo.get(id)!!, start, 0, today)
        repo.finishEarly(id, start)
        repo.restore(id, today)
        val restored = repo.get(id)!!
        assertTrue(restored.isScheduled(start))
        assertTrue(repo.historyFor(id).isExplicitlyTaken(id, start.toEpochDay(), 0))
        assertFalse(restored.isScheduled(today.minusDays(1)))
        assertTrue(restored.isScheduled(today))
    }

    @Test
    fun restoringExpiredCourseRestartsToday() = runTest {
        val repo = CourseRepository(FakeCourseDao())
        val today = LocalDate.of(2026, 9, 5)
        val id = repo.create(course(name = "QA", start = today.minusDays(4), durationDays = 1))
        repo.archive(id)
        repo.restore(id, today)
        val restored = repo.get(id)!!
        assertFalse(restored.isScheduled(today.minusDays(1)))
        assertTrue(restored.isScheduled(today))
    }
}
