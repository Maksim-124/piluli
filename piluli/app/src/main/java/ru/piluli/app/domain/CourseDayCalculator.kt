package ru.piluli.app.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class CourseHistory(
    val intakes: List<CourseIntake> = emptyList(),
    val skips: List<CourseSkip> = emptyList(),
) {
    private val takenKeys = intakes.mapTo(mutableSetOf()) {
        key(it.courseId, it.epochDay, it.doseIndex)
    }
    private val skippedKeys = skips.mapTo(mutableSetOf()) {
        key(it.courseId, it.epochDay, it.doseIndex)
    }

    fun isExplicitlyTaken(courseId: Long, epochDay: Long, doseIndex: Int): Boolean =
        key(courseId, epochDay, doseIndex) in takenKeys

    fun isSkipped(courseId: Long, epochDay: Long, doseIndex: Int): Boolean =
        key(courseId, epochDay, doseIndex) in skippedKeys

    private fun key(courseId: Long, epochDay: Long, doseIndex: Int): String =
        "$courseId:$epochDay:$doseIndex"
}

object CourseDayCalculator {

    fun doseTaken(
        course: Course,
        date: LocalDate,
        doseIndex: Int,
        history: CourseHistory,
    ): Boolean {
        if (!course.isScheduled(date)) return false
        val epochDay = date.toEpochDay()
        return when {
            history.isExplicitlyTaken(course.id, epochDay, doseIndex) -> true
            history.isSkipped(course.id, epochDay, doseIndex) -> false
            epochDay < course.createdEpochDay -> course.previousTaken != false
            else -> false
        }
    }

    fun dayState(
        course: Course,
        date: LocalDate,
        today: LocalDate,
        history: CourseHistory,
    ): CourseDayState {
        val scheduled = course.isScheduled(date)
        val totalDoses = if (scheduled) course.forDate(date).dosesPerDay.coerceIn(1, 4) else 0
        val doseStates = if (scheduled) {
            (0 until totalDoses).map { doseTaken(course, date, it, history) }
        } else {
            emptyList()
        }
        val taken = doseStates.count { it }
        val status = when {
            date < course.startDate -> CourseDayStatus.BEFORE_START
            !scheduled -> CourseDayStatus.REST
            date > today -> CourseDayStatus.UPCOMING
            date == today -> when {
                taken == totalDoses -> CourseDayStatus.TODAY_TAKEN
                taken > 0 -> CourseDayStatus.TODAY_PARTIAL
                else -> CourseDayStatus.TODAY_PENDING
            }
            course.previousTaken == false && date.toEpochDay() < course.createdEpochDay &&
                taken == 0 && (0 until totalDoses).none { history.isSkipped(course.id, date.toEpochDay(), it) } ->
                CourseDayStatus.UNKNOWN
            taken == totalDoses -> CourseDayStatus.TAKEN
            taken > 0 -> CourseDayStatus.PARTIAL
            else -> CourseDayStatus.MISSED
        }
        return CourseDayState(
            date = date,
            dayNumber = course.dayNumber(date).coerceAtLeast(1),
            status = status,
            takenDoses = taken,
            totalDoses = totalDoses,
            isScheduled = scheduled,
            doseStates = doseStates,
        )
    }

    fun visibleDays(course: Course, today: LocalDate): List<LocalDate> {
        val start = if (course.indefinite) course.displayStartDate(today) else course.startDate
        val count = if (course.indefinite) 28 else course.durationDays.coerceAtLeast(1)
        return (0 until count).map { start.plusDays(it.toLong()) }
    }

    fun stats(course: Course, today: LocalDate, history: CourseHistory): CourseStats {
        val start = if (course.indefinite) course.displayStartDate(today) else course.startDate
        val end = when {
            course.indefinite -> start.plusDays(27)
            else -> course.endDate ?: course.startDate
        }
        val last = if (today < end) today else end
        var takenDays = 0
        var partialDays = 0
        var missedDays = 0
        var takenDoses = 0
        var cursor = start
        while (!cursor.isAfter(last)) {
            val state = dayState(course, cursor, today, history)
            if (state.isScheduled) {
                takenDoses += state.takenDoses
                when (state.status) {
                    CourseDayStatus.TAKEN, CourseDayStatus.TODAY_TAKEN -> takenDays++
                    CourseDayStatus.PARTIAL, CourseDayStatus.TODAY_PARTIAL -> partialDays++
                    CourseDayStatus.MISSED -> missedDays++
                    else -> Unit
                }
            }
            cursor = cursor.plusDays(1)
        }
        var count = 0
        var planned = 0
        if (!course.indefinite) {
            var day = course.startDate
            while (!day.isAfter(end)) {
                if (course.isScheduled(day)) {
                    val doses = course.forDate(day).dosesPerDay
                    val known = if (course.previousTaken == false && day.toEpochDay() < course.createdEpochDay) {
                        (0 until doses).count {
                            history.isExplicitlyTaken(course.id, day.toEpochDay(), it) ||
                                history.isSkipped(course.id, day.toEpochDay(), it)
                        }
                    } else doses
                    if (known > 0) count++
                    planned += known
                }
                day = day.plusDays(1)
            }
        }
        val totalDays = count.takeUnless { course.indefinite }
        val totalDosesAll = planned.takeUnless { course.indefinite }
        return CourseStats(
            takenDays = takenDays,
            partialDays = partialDays,
            missedDays = missedDays,
            totalDays = totalDays,
            takenDoses = takenDoses,
            totalDoses = totalDosesAll,
        )
    }

    fun nextScheduledDate(course: Course, from: LocalDate): LocalDate? {
        var cursor = if (from.isBefore(course.startDate)) course.startDate else from
        val end = course.endDate
        var guard = 0
        while (guard < 3700) {
            if (end != null && cursor > end) return null
            if (course.isScheduled(cursor)) return cursor
            cursor = cursor.plusDays(1)
            guard++
        }
        return null
    }

    fun daysBetween(start: LocalDate, end: LocalDate): Long =
        ChronoUnit.DAYS.between(start, end)
}
