package ru.piluli.app.data

import java.time.LocalDate
import java.time.LocalTime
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
import ru.piluli.app.domain.EventColor
import ru.piluli.app.domain.UserSettings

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

    suspend fun save(course: Course) {
        if (course.id == 0L) {
            dao.insert(course.toEntity())
        } else {
            dao.update(course.toEntity())
        }
    }

    suspend fun archive(courseId: Long) {
        val entity = dao.get(courseId) ?: return
        dao.update(entity.copy(archived = true))
    }

    suspend fun restore(courseId: Long) {
        val entity = dao.get(courseId) ?: return
        val course = entity.toDomain()
        val today = LocalDate.now()
        val extendedDuration = if (course.indefinite) {
            course.durationDays
        } else {
            val daysToToday = java.time.temporal.ChronoUnit.DAYS
                .between(course.startDate, today)
                .toInt() + 1
            maxOf(course.durationDays, daysToToday)
        }
        dao.update(
            entity.copy(
                archived = false,
                finishedEpochDay = null,
                durationDays = extendedDuration,
            ),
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

    suspend fun delete(courseId: Long) {
        dao.deleteIntakes(courseId)
        dao.deleteSkips(courseId)
        dao.delete(courseId)
    }

    suspend fun clearHistory(courseId: Long) {
        dao.deleteIntakes(courseId)
        dao.deleteSkips(courseId)
    }

    suspend fun resetHistory(course: Course, today: LocalDate = LocalDate.now()) {
        dao.deleteIntakes(course.id)
        dao.deleteSkips(course.id)
        var cursor = course.startDate
        while (cursor < today) {
            if (course.isScheduled(cursor)) {
                for (doseIndex in 0 until course.dosesPerDay.coerceIn(1, 4)) {
                    dao.upsertSkip(
                        CourseSkipEntity(
                            courseId = course.id,
                            epochDay = cursor.toEpochDay(),
                            doseIndex = doseIndex,
                            skippedAtMillis = System.currentTimeMillis(),
                        ),
                    )
                }
            }
            cursor = cursor.plusDays(1)
        }
    }

    suspend fun clearAllHistory() {
        dao.getAllOnce().map(CourseEntity::toDomain).forEach { resetHistory(it) }
    }

    suspend fun markDose(
        course: Course,
        date: LocalDate,
        doseIndex: Int,
        today: LocalDate = LocalDate.now(),
    ) {
        dao.deleteSkip(course.id, date.toEpochDay(), doseIndex)
        dao.upsertIntake(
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
        dao.deleteIntake(course.id, epochDay, doseIndex)
        if (date < today) {
            dao.upsertSkip(
                CourseSkipEntity(
                    courseId = course.id,
                    epochDay = epochDay,
                    doseIndex = doseIndex,
                    skippedAtMillis = System.currentTimeMillis(),
                ),
            )
        } else {
            dao.deleteSkip(course.id, epochDay, doseIndex)
        }
    }

    suspend fun stats(course: Course, today: LocalDate, history: CourseHistory): CourseStats =
        CourseDayCalculator.stats(course, today, history)

    suspend fun ensureDefaultCourse(
        settings: UserSettings,
        name: String = "Мой курс",
        color: EventColor = EventColor.TERRACOTTA,
        doseTime: LocalTime = LocalTime.of(21, 0),
        today: LocalDate = LocalDate.now(),
    ): Course? {
        if (dao.count() > 0) return null
        val course = Course(
            name = name,
            startEpochDay = settings.startEpochDay,
            createdEpochDay = today.toEpochDay(),
            durationDays = 28,
            scheduleType = ru.piluli.app.domain.CourseScheduleType.DAILY,
            dosesPerDay = 1,
            doseTimes = listOf(doseTime),
            color = color,
        )
        val id = create(course)
        return course.copy(id = id)
    }

    suspend fun allCoursesForScheduling(): List<Course> =
        dao.getAllOnce().map(CourseEntity::toDomain)
}
