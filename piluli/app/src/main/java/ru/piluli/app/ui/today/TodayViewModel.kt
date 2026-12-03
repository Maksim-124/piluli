package ru.piluli.app.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.piluli.app.data.IntakeRepository
import ru.piluli.app.data.SettingsRepository
import ru.piluli.app.domain.CourseCalendar
import ru.piluli.app.domain.CourseProgress
import ru.piluli.app.domain.DayStatus
import ru.piluli.app.domain.IntakeHistory
import ru.piluli.app.domain.UserSettings
import ru.piluli.app.notifications.NotificationHelper
import ru.piluli.app.notifications.ReminderScheduler
import ru.piluli.app.ui.model.PackDayUi
import ru.piluli.app.util.toLocalTime

data class TodayUiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.now(),
    val startDate: LocalDate = LocalDate.now(),
    val courseNumber: Int = 1,
    val dayInCourse: Int = 1,
    val status: DayStatus = DayStatus.TODAY_PENDING,
    val isTaken: Boolean = false,
    val takenAt: LocalTime? = null,
    val takenRetroactively: Boolean = false,
    val reminderTime: LocalTime = LocalTime.of(21, 0),
    val reminderPassed: Boolean = false,
    val streak: Int = 0,
    val packDays: List<PackDayUi> = emptyList(),
    val progress: CourseProgress = CourseProgress(0, 0, 0),
    val notificationsEnabled: Boolean = false,
)

class TodayViewModel(
    private val settingsRepository: SettingsRepository,
    private val intakeRepository: IntakeRepository,
    private val reminderScheduler: ReminderScheduler,
    private val notificationHelper: NotificationHelper,
) : ViewModel() {

    private val refreshTrigger = MutableStateFlow(0)

    val uiState: StateFlow<TodayUiState> = combine(
        settingsRepository.settings,
        intakeRepository.history,
        refreshTrigger,
    ) { settings, history, _ ->
        buildState(settings, history)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(),
    )

    fun refresh() {
        refreshTrigger.update { it + 1 }
    }

    fun markTaken() {
        viewModelScope.launch {
            val today = LocalDate.now()
            intakeRepository.markTaken(today)
            notificationHelper.cancelReminder()
            reminderScheduler.cancelRepeat()
            reminderScheduler.scheduleNext()
            refresh()
        }
    }

    fun undo() {
        viewModelScope.launch {
            intakeRepository.undo(LocalDate.now())
            reminderScheduler.scheduleNext()
            refresh()
        }
    }

    private fun buildState(
        settings: UserSettings,
        history: IntakeHistory,
    ): TodayUiState {
        val today = LocalDate.now()
        val start = settings.startDate
        val takenDays = CourseCalendar.effectiveTakenDays(
            today = today,
            start = start,
            takenDays = history.takenDays,
            skippedDays = history.skippedDays,
        )
        val intakeToday = history.intakes.firstOrNull { it.epochDay == today.toEpochDay() }
        val courseNumber = if (today < start) 1 else CourseCalendar.courseNumber(today, start)
        val dayInCourse = if (today < start) 0 else CourseCalendar.dayInCourse(today, start)
        val status = CourseCalendar.status(today, today, start, intakeToday)
        val progress = CourseCalendar.courseProgress(today, start, takenDays)

        val packDays = CourseCalendar.courseDays(courseNumber, start).mapIndexed { index, date ->
            PackDayUi(
                day = index + 1,
                date = date,
                status = CourseCalendar.status(date, today, start, takenDays),
            )
        }

        return TodayUiState(
            isLoading = false,
            today = today,
            startDate = start,
            courseNumber = courseNumber,
            dayInCourse = dayInCourse,
            status = status,
            isTaken = intakeToday != null,
            takenAt = intakeToday?.takenAtMillis?.toLocalTime(),
            takenRetroactively = intakeToday?.retroactive == true,
            reminderTime = settings.reminderTime,
            reminderPassed = LocalTime.now().isAfter(settings.reminderTime),
            streak = CourseCalendar.streak(today, start, takenDays),
            packDays = packDays,
            progress = progress,
            notificationsEnabled = notificationHelper.canPostNotifications(),
        )
    }
}
