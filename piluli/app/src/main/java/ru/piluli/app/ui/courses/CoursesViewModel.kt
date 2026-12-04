package ru.piluli.app.ui.courses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.piluli.app.data.CourseRepository
import ru.piluli.app.notifications.ScheduleEngine
import ru.piluli.app.domain.Course
import ru.piluli.app.domain.CourseDayCalculator
import ru.piluli.app.domain.CourseDayState
import ru.piluli.app.domain.CourseHistory
import ru.piluli.app.domain.CourseStats

data class DoseUi(
    val index: Int,
    val time: LocalTime,
    val taken: Boolean,
)

data class CourseUi(
    val course: Course,
    val days: List<CourseDayState>,
    val stats: CourseStats,
    val todayDoses: List<DoseUi>,
    val todayScheduled: Boolean,
    val hasMoreDays: Boolean,
)

data class CoursesUiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.now(),
    val courses: List<CourseUi> = emptyList(),
    val history: CourseHistory = CourseHistory(),
)

class CoursesViewModel(
    private val courseRepository: CourseRepository,
    private val scheduleEngine: ScheduleEngine,
) : ViewModel() {

    private val refresh = MutableStateFlow(0)

    val uiState: StateFlow<CoursesUiState> = combine(
        courseRepository.courses,
        courseRepository.history,
        refresh,
    ) { courses, history, _ ->
        buildState(courses, history)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CoursesUiState(),
    )

    fun refresh() {
        refresh.update { it + 1 }
    }

    fun archiveFinishedCourses() {
        viewModelScope.launch {
            val today = LocalDate.now()
            courseRepository.courses.first().forEach { course ->
                if (!course.archived && course.isFinished(today)) {
                    courseRepository.archive(course.id)
                    scheduleEngine.cancelCourse(course.id)
                }
            }
            refresh()
        }
    }

    fun markDose(course: Course, date: LocalDate, doseIndex: Int) {
        viewModelScope.launch {
            courseRepository.markDose(course, date, doseIndex)
            scheduleEngine.rescheduleAll()
            refresh()
        }
    }

    fun unmarkDose(course: Course, date: LocalDate, doseIndex: Int) {
        viewModelScope.launch {
            courseRepository.unmarkDose(course, date, doseIndex)
            scheduleEngine.rescheduleAll()
            refresh()
        }
    }

    private fun buildState(
        courses: List<Course>,
        history: CourseHistory,
    ): CoursesUiState {
        val today = LocalDate.now()
        val items = courses
            .sortedWith(compareByDescending<Course> { it.isActive(today) }.thenBy { it.startDate })
            .map { course ->
                val days = CourseDayCalculator.visibleDays(course, today)
                    .map { CourseDayCalculator.dayState(course, it, today, history) }
                val stats = CourseDayCalculator.stats(course, today, history)
                val todayState = if (course.isScheduled(today)) {
                    CourseDayCalculator.dayState(course, today, today, history)
                } else {
                    null
                }
                val doses = if (todayState != null) {
                    course.normalizedDoseTimes().mapIndexed { index, time ->
                        DoseUi(
                            index = index,
                            time = time,
                            taken = CourseDayCalculator.doseTaken(
                                course = course,
                                date = today,
                                doseIndex = index,
                                today = today,
                                history = history,
                            ),
                        )
                    }
                } else {
                    emptyList()
                }
                CourseUi(
                    course = course,
                    days = days,
                    stats = stats,
                    todayDoses = doses,
                    todayScheduled = todayState != null,
                    hasMoreDays = !course.indefinite && course.durationDays > 28,
                )
            }
        return CoursesUiState(
            isLoading = false,
            today = today,
            courses = items,
            history = history,
        )
    }
}
