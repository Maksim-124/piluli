package ru.piluli.app.ui.calendar2

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.piluli.app.data.CourseRepository
import ru.piluli.app.data.TaskRepository
import ru.piluli.app.notifications.ScheduleEngine
import ru.piluli.app.domain.Course
import ru.piluli.app.domain.CourseDayCalculator
import ru.piluli.app.domain.CourseDayStatus
import ru.piluli.app.domain.CourseHistory
import ru.piluli.app.domain.Task

data class CalendarMarker(
    val color: ru.piluli.app.domain.EventColor,
    val courseStatus: CourseDayStatus? = null,
    val isTask: Boolean = false,
    val title: String,
)

data class CalendarV2UiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.now(),
    val month: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate? = null,
    val courses: List<Course> = emptyList(),
    val tasks: List<Task> = emptyList(),
    val history: CourseHistory = CourseHistory(),
    val markers: Map<Long, List<CalendarMarker>> = emptyMap(),
)

class CalendarV2ViewModel(
    private val courseRepository: CourseRepository,
    private val taskRepository: TaskRepository,
    private val scheduleEngine: ScheduleEngine,
) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())
    private val selectedDate = MutableStateFlow<LocalDate?>(null)
    private val refresh = MutableStateFlow(0)

    private data class CalendarSource(
        val courses: List<Course>,
        val tasks: List<Task>,
        val history: CourseHistory,
    )

    private val source = combine(
        courseRepository.courses,
        taskRepository.tasks,
        courseRepository.history,
    ) { courses, tasks, history ->
        CalendarSource(courses, tasks, history)
    }

    val uiState: StateFlow<CalendarV2UiState> = combine(
        source,
        month,
        selectedDate,
        refresh,
    ) { source, displayedMonth, selected, _ ->
        buildState(
            courses = source.courses,
            tasks = source.tasks,
            history = source.history,
            displayedMonth = displayedMonth,
            selected = selected,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarV2UiState(),
    )

    fun setMonth(next: YearMonth) {
        month.value = next
    }

    fun selectDate(date: LocalDate?) {
        selectedDate.value = date
    }

    fun goToToday() {
        month.value = YearMonth.now()
    }

    fun refresh() {
        refresh.update { it + 1 }
    }

    fun toggleDose(course: Course, date: LocalDate, doseIndex: Int, taken: Boolean) {
        viewModelScope.launch {
            if (taken) {
                courseRepository.unmarkDose(course, date, doseIndex)
                scheduleEngine.rescheduleAll()
            } else {
                scheduleEngine.markDoseFromApp(course, date, doseIndex)
            }
            refresh()
        }
    }

    fun completeTask(task: Task) {
        viewModelScope.launch {
            taskRepository.complete(task)
            scheduleEngine.cancelTask(task)
            refresh()
        }
    }

    private fun buildState(
        courses: List<Course>,
        tasks: List<Task>,
        history: CourseHistory,
        displayedMonth: YearMonth,
        selected: LocalDate?,
    ): CalendarV2UiState {
        val today = LocalDate.now()
        val markers = mutableMapOf<Long, MutableList<CalendarMarker>>()
        val start = displayedMonth.atDay(1)
        val end = displayedMonth.atEndOfMonth()
        var date = start
        while (!date.isAfter(end)) {
            courses.forEach { course ->
                if (course.isScheduled(date)) {
                    val status = CourseDayCalculator.dayState(course, date, today, history).status
                    markers.getOrPut(date.toEpochDay()) { mutableListOf() }
                        .add(CalendarMarker(course.color, status, false, course.name))
                }
            }
            tasks.filter { it.dateEpochDay == date.toEpochDay() }.forEach { task ->
                markers.getOrPut(date.toEpochDay()) { mutableListOf() }
                    .add(CalendarMarker(task.color, null, true, task.title))
            }
            date = date.plusDays(1)
        }
        return CalendarV2UiState(
            isLoading = false,
            today = today,
            month = displayedMonth,
            selectedDate = selected,
            courses = courses,
            tasks = tasks,
            history = history,
            markers = markers,
        )
    }
}
