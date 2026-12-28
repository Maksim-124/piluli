package ru.piluli.app.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.piluli.app.data.CourseRepository
import ru.piluli.app.data.SettingsRepository
import ru.piluli.app.notifications.NotificationHelper
import ru.piluli.app.notifications.ScheduleEngine

data class OnboardingUiState(
    val step: Int = 0,
    val startDate: LocalDate = LocalDate.now(),
    val reminderHour: Int = 21,
    val reminderMinute: Int = 0,
    val notificationsEnabled: Boolean = false,
    val exactAlarmsAllowed: Boolean = true,
    val isSaving: Boolean = false,
) {
    companion object {
        const val STEP_COUNT = 4
    }
}

class OnboardingViewModel(
    private val settingsRepository: SettingsRepository,
    private val courseRepository: CourseRepository,
    private val scheduleEngine: ScheduleEngine,
    private val notificationHelper: NotificationHelper,
    private val exactAlarmsAllowedProvider: () -> Boolean = { true },
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        OnboardingUiState(
            notificationsEnabled = notificationHelper.canPostNotifications(),
            exactAlarmsAllowed = exactAlarmsAllowedProvider(),
        ),
    )
    val uiState: StateFlow<OnboardingUiState> = _uiState

    fun refreshPermissions() {
        _uiState.update {
            it.copy(
                notificationsEnabled = notificationHelper.canPostNotifications(),
                exactAlarmsAllowed = exactAlarmsAllowedProvider(),
            )
        }
    }

    fun next() {
        _uiState.update { it.copy(step = (it.step + 1).coerceAtMost(OnboardingUiState.STEP_COUNT - 1)) }
    }

    fun back() {
        _uiState.update { it.copy(step = (it.step - 1).coerceAtLeast(0)) }
    }

    fun setStartDate(date: LocalDate) {
        if (date > LocalDate.now()) return
        _uiState.update { it.copy(startDate = date) }
    }

    fun setTime(hour: Int, minute: Int) {
        _uiState.update { it.copy(reminderHour = hour, reminderMinute = minute) }
    }

    fun finish() {
        val state = _uiState.value
        if (state.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            withContext(NonCancellable) {
                settingsRepository.completeOnboarding(
                    startEpochDay = state.startDate.toEpochDay(),
                )
                courseRepository.ensureDefaultCourse(
                    settings = settingsRepository.current(),
                    doseTime = LocalTime.of(state.reminderHour, state.reminderMinute),
                )
                // Курс уже создан онбордингом: мигратор не должен повторно
                // создавать «Мой курс», если пользователь удалит все курсы.
                settingsRepository.markCoursesMigrated()
                scheduleEngine.rescheduleAll()
            }
        }
    }

    /**
     * Завершает онбординг без создания курса. Пользователь сможет добавить
     * курс позже с экрана «Курсы».
     */
    fun skip() {
        val state = _uiState.value
        if (state.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            withContext(NonCancellable) {
                settingsRepository.completeOnboarding(
                    startEpochDay = LocalDate.now().toEpochDay(),
                )
                // Не даём мигратору создать «Мой курс» после пропуска.
                settingsRepository.markCoursesMigrated()
                scheduleEngine.rescheduleAll()
            }
        }
    }
}
