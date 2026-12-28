package ru.piluli.app.notifications

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import ru.piluli.app.domain.Course
import ru.piluli.app.domain.CourseDayCalculator
import ru.piluli.app.domain.CourseHistory

internal data class PendingRepeat(
    val day: Long,
    val at: Long,
    val number: Int,
    val doseTime: LocalTime,
    val manual: Boolean,
) {
    fun encode() = "$day|$at|$number|$doseTime|$manual"

    fun valid(course: Course, index: Int, history: CourseHistory, now: ZonedDateTime): Boolean {
        val date = LocalDate.ofEpochDay(day)
        return course.shouldScheduleReminders && (manual || course.repeatsEnabled) &&
            course.isScheduled(date) && course.forDate(date).doseTimes.getOrNull(index) == doseTime &&
            !CourseDayCalculator.doseTaken(course, date, index, history) &&
            date >= now.toLocalDate().minusDays(1) && date <= now.toLocalDate()
    }

    companion object {
        fun parse(value: String?): PendingRepeat? {
            if (value == null) return null
            return runCatching {
                val (day, at, index, time, manual) = value.split('|')
                PendingRepeat(day.toLong(), at.toLong(), index.toInt(), LocalTime.parse(time), manual.toBooleanStrict())
            }.getOrNull()
        }
    }
}
