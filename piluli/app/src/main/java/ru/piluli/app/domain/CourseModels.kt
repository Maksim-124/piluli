package ru.piluli.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

enum class CourseScheduleType {
    DAILY,
    WEEKDAYS,
    EVERY_N_DAYS,
    CYCLE,
}

enum class EventColor {
    SAGE,
    TERRACOTTA,
    BURGUNDY,
    GOLD,
    TEAL,
    LAVENDER,
    SKY,
    ROSE,
    ;

    companion object {
        fun fromKey(value: String?): EventColor =
            entries.firstOrNull { it.name == value } ?: SAGE
    }
}

/**
 * Курс приёма. Длительность считается в календарных днях от даты начала,
 * расписание определяет, в какие из этих дней нужен приём.
 */
data class Course(
    // null keeps the interpretation of pre-v7 calculated days without inventing intake records.
    val previousTaken: Boolean? = null,
    val priorSchedules: List<PriorSchedule> = emptyList(),
    val id: Long = 0,
    val name: String,
    val startEpochDay: Long,
    val createdEpochDay: Long = startEpochDay,
    val durationDays: Int,
    val indefinite: Boolean = false,
    val scheduleType: CourseScheduleType = CourseScheduleType.DAILY,
    val weekdays: Set<DayOfWeek> = emptySet(),
    val intervalDays: Int = 2,
    val restDays: Int = 0,
    val dosesPerDay: Int = 1,
    val doseTimes: List<LocalTime> = listOf(LocalTime.of(21, 0)),
    val doseLabel: String = "1 таблетка",
    val color: EventColor = EventColor.SAGE,
    val remindersEnabled: Boolean = true,
    val repeatsEnabled: Boolean = true,
    val archived: Boolean = false,
    val finishedEpochDay: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
) : java.io.Serializable {
    val doseLabelSuffix: String
        get() = if (doseLabel.isBlank()) "" else " · $doseLabel"

    val startDate: LocalDate
        get() = LocalDate.ofEpochDay(startEpochDay)

    val endDate: LocalDate?
        get() = if (indefinite) null else startDate.plusDays((durationDays - 1).coerceAtLeast(0).toLong())

    val finishedDate: LocalDate?
        get() = finishedEpochDay?.let(LocalDate::ofEpochDay)

    fun isFinished(today: LocalDate): Boolean =
        finishedEpochDay != null || (!indefinite && today > (endDate ?: today))

    fun isActive(today: LocalDate): Boolean =
        !archived && !isFinished(today) && !today.isBefore(startDate)

    fun isUpcoming(today: LocalDate): Boolean =
        !archived && !isFinished(today) && today.isBefore(startDate)

    fun isShownInMiniCalendar(today: LocalDate): Boolean =
        !archived && !isFinished(today)

    val shouldScheduleReminders: Boolean
        get() = !archived && remindersEnabled

    fun dayNumber(date: LocalDate): Int =
        ChronoUnit.DAYS.between(startDate, date).toInt() + 1

    fun isWithinCourse(date: LocalDate): Boolean =
        !date.isBefore(startDate) && (indefinite || date <= (endDate ?: date))

    fun forDate(date: LocalDate): Course {
        val prior = priorSchedules.firstOrNull { date.toEpochDay() <= it.through } ?: return this
        return prior.applyTo(this)
    }

    fun isScheduled(date: LocalDate): Boolean {
        val version = forDate(date)
        if (version !== this) return version.isScheduled(date)
        if (!isWithinCourse(date)) return false
        if (finishedEpochDay != null && date > LocalDate.ofEpochDay(finishedEpochDay)) return false
        val offset = ChronoUnit.DAYS.between(startDate, date).toInt()
        return when (scheduleType) {
            CourseScheduleType.DAILY -> true
            CourseScheduleType.WEEKDAYS -> date.dayOfWeek in weekdays
            CourseScheduleType.EVERY_N_DAYS -> offset % intervalDays.coerceAtLeast(1) == 0
            CourseScheduleType.CYCLE -> {
                val on = intervalDays.coerceAtLeast(1)
                val rest = restDays.coerceAtLeast(0)
                offset % (on + rest) < on
            }
        }
    }

    fun normalizedDoseTimes(): List<LocalTime> {
        val source = doseTimes.take(dosesPerDay.coerceIn(1, 4))
        return if (source.isEmpty()) listOf(LocalTime.of(21, 0)) else source
    }

    fun dayCountForDisplay(today: LocalDate): Int = when {
        indefinite -> 28
        else -> durationDays
    }

    fun displayStartDate(today: LocalDate): LocalDate {
        if (!indefinite) return startDate
        val daysSinceStart = ChronoUnit.DAYS.between(startDate, today).toInt()
        val block = (daysSinceStart.coerceAtLeast(0) / 28) * 28
        return startDate.plusDays(block.toLong())
    }
}

data class CourseIntake(
    val courseId: Long,
    val epochDay: Long,
    val doseIndex: Int,
    val takenAtMillis: Long,
    val retroactive: Boolean,
) {
    val date: LocalDate
        get() = LocalDate.ofEpochDay(epochDay)
}

data class CourseSkip(
    val courseId: Long,
    val epochDay: Long,
    val doseIndex: Int,
)

/** Immutable schedule in effect through the given calendar day, inclusive. */
data class PriorSchedule(
    val through: Long,
    val type: CourseScheduleType,
    val weekdays: Set<DayOfWeek>,
    val interval: Int,
    val rest: Int,
    val times: List<LocalTime>,
    val label: String,
    val end: Long?,
) : java.io.Serializable {
    fun applyTo(course: Course) = course.copy(
        scheduleType = type, weekdays = weekdays, intervalDays = interval, restDays = rest,
        doseTimes = times, dosesPerDay = times.size, doseLabel = label,
        indefinite = end == null, durationDays = end?.let { (it - course.startEpochDay + 1).toInt() } ?: 1,
        priorSchedules = emptyList(),
    )
}

fun Course.snapshot(through: Long) = PriorSchedule(
    through, scheduleType, weekdays, intervalDays, restDays, normalizedDoseTimes(), doseLabel,
    endDate?.toEpochDay(),
)

enum class CourseDayStatus {
    UNKNOWN,
    TAKEN,
    PARTIAL,
    MISSED,
    TODAY_TAKEN,
    TODAY_PARTIAL,
    TODAY_PENDING,
    UPCOMING,
    REST,
    BEFORE_START,
}

data class CourseDayState(
    val date: LocalDate,
    val dayNumber: Int,
    val status: CourseDayStatus,
    val takenDoses: Int,
    val totalDoses: Int,
    val isScheduled: Boolean,
    val doseStates: List<Boolean> = emptyList(),
)

data class CourseStats(
    val takenDays: Int,
    val partialDays: Int,
    val missedDays: Int,
    val totalDays: Int?,
    val takenDoses: Int,
    val totalDoses: Int?,
)

data class TaskReminder(
    val id: Long = 0,
    val dateEpochDay: Long,
    val timeMinutes: Int,
) {
    val date: LocalDate
        get() = LocalDate.ofEpochDay(dateEpochDay)

    val time: LocalTime
        get() = LocalTime.of(timeMinutes / 60, timeMinutes % 60)

    val dateTime: java.time.LocalDateTime
        get() = date.atTime(time)
}

data class Task(
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val dateEpochDay: Long,
    val timeMinutes: Int? = null,
    val color: EventColor = EventColor.BURGUNDY,
    val reminders: List<TaskReminder> = emptyList(),
    val completed: Boolean = false,
    val archived: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val completedAtMillis: Long? = null,
) {
    val date: LocalDate
        get() = LocalDate.ofEpochDay(dateEpochDay)

    val time: LocalTime?
        get() = timeMinutes?.let { LocalTime.of(it / 60, it % 60) }

    val isAllDay: Boolean
        get() = timeMinutes == null

    fun hasReminders(): Boolean = reminders.isNotEmpty()
}
