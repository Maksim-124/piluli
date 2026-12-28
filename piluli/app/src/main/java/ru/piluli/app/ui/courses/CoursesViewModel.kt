package ru.piluli.app.ui.courses

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.piluli.app.data.CourseRepository
import ru.piluli.app.data.SettingsRepository
import ru.piluli.app.notifications.ScheduleEngine
import ru.piluli.app.domain.Course
import ru.piluli.app.domain.CourseDayCalculator
import ru.piluli.app.domain.CourseDayState
import ru.piluli.app.domain.CourseHistory
import ru.piluli.app.domain.CourseStats
import ru.piluli.app.domain.IntakeIcon
import ru.piluli.app.domain.UserSettings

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
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val refresh = MutableStateFlow(0)

    val settings: StateFlow<UserSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings(),
    )

    private val _iconImporting = MutableStateFlow(false)
    val iconImporting: StateFlow<Boolean> = _iconImporting

    private val _iconError = MutableStateFlow(false)
    val iconError: StateFlow<Boolean> = _iconError

    private val _iconImported = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val iconImported: SharedFlow<Unit> = _iconImported

    fun setIntakeIcon(icon: IntakeIcon) {
        _iconError.value = false
        viewModelScope.launch {
            runCatching { settingsRepository.setIntakeIcon(icon) }
        }
    }

    fun clearIconError() {
        _iconError.value = false
    }

    fun importIntakeIcon(uri: Uri) {
        if (_iconImporting.value) return
        viewModelScope.launch {
            _iconImporting.value = true
            _iconError.value = false
            val result = runCatching { settingsRepository.importIntakeIcon(uri) }
            _iconImporting.value = false
            if (result.isSuccess) {
                _iconImported.emit(Unit)
            } else {
                _iconError.value = true
            }
        }
    }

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
                if (!course.archived && course.isFinished(today) && !scheduleEngine.hasPendingRepeat(course.id)) {
                    courseRepository.archive(course.id)
                    scheduleEngine.cancelCourse(course.id)
                }
            }
            refresh()
        }
    }

    fun markDose(course: Course, date: LocalDate, doseIndex: Int) {
        viewModelScope.launch {
            scheduleEngine.markDoseFromApp(course, date, doseIndex)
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
                    course.forDate(today).normalizedDoseTimes().mapIndexed { index, time ->
                        DoseUi(
                            index = index,
                            time = time,
                            taken = CourseDayCalculator.doseTaken(
                                course = course,
                                date = today,
                                doseIndex = index,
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
