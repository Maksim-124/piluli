package ru.piluli.app.domain

import java.time.LocalDate

data class DoseMark(
    val courseId: Long,
    val doseIndex: Int,
    val color: EventColor,
    val taken: Boolean,
)

data class CalendarDayMarks(
    val doses: List<DoseMark> = emptyList(),
    val taskColors: List<EventColor> = emptyList(),
) {
    val isEmpty: Boolean get() = doses.isEmpty() && taskColors.isEmpty()
}

object CalendarMarks {
    fun forDay(
        date: LocalDate,
        courses: List<Course>,
        tasks: List<Task> = emptyList(),
        today: LocalDate,
        history: CourseHistory,
    ): CalendarDayMarks {
        val doses = mutableListOf<DoseMark>()
        courses.forEach { course ->
            val state = CourseDayCalculator.dayState(course, date, today, history)
            if (state.isScheduled) {
                state.doseStates.forEachIndexed { index, taken ->
                    doses += DoseMark(
                        courseId = course.id,
                        doseIndex = index,
                        color = course.color,
                        taken = taken,
                    )
                }
            }
        }
        val taskColors = tasks
            .filter { it.dateEpochDay == date.toEpochDay() }
            .map { it.color }
        return CalendarDayMarks(doses = doses, taskColors = taskColors)
    }
}
