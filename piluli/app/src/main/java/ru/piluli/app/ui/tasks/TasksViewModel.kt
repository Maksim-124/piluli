package ru.piluli.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.piluli.app.data.TaskRepository
import ru.piluli.app.notifications.ScheduleEngine
import ru.piluli.app.domain.Task

data class TasksUiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.now(),
    val tasks: List<Task> = emptyList(),
)

class TasksViewModel(
    private val taskRepository: TaskRepository,
    private val scheduleEngine: ScheduleEngine,
) : ViewModel() {

    private val refresh = MutableStateFlow(0)

    val uiState: StateFlow<TasksUiState> = combine(
        taskRepository.tasks,
        refresh,
    ) { tasks, _ ->
        TasksUiState(isLoading = false, today = LocalDate.now(), tasks = tasks)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasksUiState(),
    )

    fun refresh() {
        refresh.update { it + 1 }
    }

    fun complete(task: Task) {
        viewModelScope.launch {
            taskRepository.complete(task)
            scheduleEngine.cancelTask(task.id)
            refresh()
        }
    }

    fun delete(task: Task) {
        viewModelScope.launch {
            taskRepository.delete(task.id)
            refresh()
        }
    }
}
