package ru.piluli.app.ui.archive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.piluli.app.data.CourseRepository
import ru.piluli.app.data.TaskRepository
import ru.piluli.app.notifications.NotificationHelper
import ru.piluli.app.notifications.ScheduleEngine
import ru.piluli.app.domain.Course
import ru.piluli.app.domain.Task

data class ArchiveUiState(
    val isLoading: Boolean = true,
    val courses: List<Course> = emptyList(),
    val tasks: List<Task> = emptyList(),
)

class ArchiveViewModel(
    private val courseRepository: CourseRepository,
    private val taskRepository: TaskRepository,
    private val scheduleEngine: ScheduleEngine,
    private val notificationHelper: NotificationHelper,
) : ViewModel() {

    val uiState: StateFlow<ArchiveUiState> = combine(
        courseRepository.archivedCourses,
        taskRepository.archivedTasks,
    ) { courses, tasks ->
        ArchiveUiState(isLoading = false, courses = courses, tasks = tasks)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ArchiveUiState(),
    )

    fun restoreCourse(course: Course) {
        viewModelScope.launch {
            courseRepository.restore(course.id)
            scheduleEngine.rescheduleAll()
        }
    }

    fun restoreTask(task: Task) {
        viewModelScope.launch {
            taskRepository.restore(task)
            scheduleEngine.rescheduleAll()
        }
    }

    fun deleteCourse(course: Course) {
        viewModelScope.launch {
            courseRepository.delete(course.id)
            scheduleEngine.cancelCourse(course.id)
            notificationHelper.deleteCourseChannel(course.id)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            scheduleEngine.cancelTask(task)
            taskRepository.delete(task.id)
        }
    }
}
