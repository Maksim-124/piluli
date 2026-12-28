package ru.piluli.app.data

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import ru.piluli.app.data.local.CourseDao
import ru.piluli.app.data.local.CourseEntity
import ru.piluli.app.data.local.CourseIntakeEntity
import ru.piluli.app.data.local.CourseSkipEntity
import ru.piluli.app.data.local.toDomain
import ru.piluli.app.data.local.toEntity
import ru.piluli.app.domain.Course
import ru.piluli.app.domain.CourseHistory
import ru.piluli.app.domain.CourseIntake
import ru.piluli.app.domain.CourseSkip
import ru.piluli.app.domain.CourseStats
import ru.piluli.app.domain.CourseDayCalculator
import ru.piluli.app.domain.snapshot

class CourseRepository(private val dao: CourseDao) {

    val courses: Flow<List<Course>> = dao.observeActive().map { list ->
        list.map(CourseEntity::toDomain)
    }

    val archivedCourses: Flow<List<Course>> = dao.observeArchived().map { list ->
        list.map(CourseEntity::toDomain)
    }

    val allCourses: Flow<List<Course>> = dao.observeAll().map { list ->
        list.map(CourseEntity::toDomain)
    }

    val intakes: Flow<List<CourseIntake>> = dao.observeIntakes().map { list ->
        list.map { it.toDomain() }
    }

    val skips: Flow<List<CourseSkip>> = dao.observeSkips().map { list ->
        list.map { it.toDomain() }
    }

    val history: Flow<CourseHistory> = combine(intakes, skips) { intakes, skips ->
        CourseHistory(intakes = intakes, skips = skips)
    }

    suspend fun get(id: Long): Course? = dao.get(id)?.toDomain()

    suspend fun historyFor(courseId: Long): CourseHistory {
        val intakes = intakes.first().filter { it.courseId == courseId }
        val skips = skips.first().filter { it.courseId == courseId }
        return CourseHistory(intakes = intakes, skips = skips)
    }

    suspend fun create(course: Course): Long =
        dao.insert(course.copy(id = 0).toEntity())

    suspend fun save(course: Course, today: LocalDate = LocalDate.now()) {
        if (course.id == 0L) {
            dao.insert(course.toEntity())
        } else {
            dao.saveSchedule(course.toEntity(), today.toEpochDay())
        }
    }

    suspend fun archive(courseId: Long) {
        val entity = dao.get(courseId) ?: return
        dao.update(entity.copy(archived = true))
    }

    suspend fun restore(courseId: Long, today: LocalDate = LocalDate.now()) {
        val entity = dao.get(courseId) ?: return
        val course = entity.toDomain()
        // Extending a completed course must not create doses during the gap.
        val through = today.toEpochDay() - 1
        val end = listOfNotNull(course.finishedEpochDay, course.endDate?.toEpochDay()).minOrNull()
        val versions = if (end != null && end < through &&
            (course.priorSchedules.lastOrNull()?.through ?: Long.MIN_VALUE) < through
        ) {
            course.priorSchedules + course.snapshot(through).copy(end = end)
        } else course.priorSchedules
        val extendedDuration = if (course.indefinite) {
            course.durationDays
        } else {
            val daysToToday = java.time.temporal.ChronoUnit.DAYS
                .between(course.startDate, today)
                .toInt() + 1
            maxOf(course.durationDays, daysToToday)
        }
        dao.update(
            course.copy(
                archived = false,
                finishedEpochDay = null,
                durationDays = extendedDuration,
                priorSchedules = versions,
            ).toEntity(),
        )
    }

    suspend fun finishEarly(courseId: Long, today: LocalDate = LocalDate.now()) {
        val entity = dao.get(courseId) ?: return
        dao.update(
            entity.copy(
                finishedEpochDay = today.toEpochDay(),
                archived = true,
            ),
        )
    }

    suspend fun hasHistory(courseId: Long): Boolean =
        dao.intakeCount(courseId) > 0 || dao.skipCount(courseId) > 0

    suspend fun delete(courseId: Long) = dao.removeHistory(courseId, true)

    suspend fun clearHistory(courseId: Long) = dao.removeHistory(courseId, false)

    suspend fun resetHistory(course: Course, today: LocalDate = LocalDate.now()) =
        dao.resetCourse(course.id, today.toEpochDay())

    suspend fun clearAllHistory() = dao.resetAll(LocalDate.now().toEpochDay())

    suspend fun markDose(
        course: Course,
        date: LocalDate,
        doseIndex: Int,
        today: LocalDate = LocalDate.now(),
    ) {
        dao.mark(
            CourseIntakeEntity(
                courseId = course.id,
                epochDay = date.toEpochDay(),
                doseIndex = doseIndex,
                takenAtMillis = System.currentTimeMillis(),
                retroactive = date != today,
            ),
        )
    }

    suspend fun unmarkDose(
        course: Course,
        date: LocalDate,
        doseIndex: Int,
        today: LocalDate = LocalDate.now(),
    ) {
        val epochDay = date.toEpochDay()
        dao.unmark(
            CourseSkipEntity(course.id, epochDay, doseIndex, System.currentTimeMillis()),
            past = date < today,
        )
    }

    suspend fun stats(course: Course, today: LocalDate, history: CourseHistory): CourseStats =
        CourseDayCalculator.stats(course, today, history)

    suspend fun allCoursesForScheduling(): List<Course> =
        dao.getAllOnce().map(CourseEntity::toDomain)
}
