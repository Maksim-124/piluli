package ru.piluli.app.ui.calendar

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
import ru.piluli.app.data.IntakeRepository
import ru.piluli.app.data.SettingsRepository
import ru.piluli.app.domain.CourseCalendar
import ru.piluli.app.domain.DayStatus
import ru.piluli.app.domain.Intake
import ru.piluli.app.domain.UserSettings
import ru.piluli.app.notifications.NotificationHelper
import ru.piluli.app.notifications.ReminderScheduler
import ru.piluli.app.ui.model.CalendarDayUi

data class CalendarUiState(
    val isLoading: Boolean = true,
    val month: YearMonth = YearMonth.now(),
    val today: LocalDate = LocalDate.now(),
    val startDate: LocalDate = LocalDate.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val selectedStatus: DayStatus = DayStatus.TODAY_PENDING,
    val selectedIntake: Intake? = null,
    val selectedDayInCourse: Int = 0,
    val canEditSelected: Boolean = false,
    val days: List<CalendarDayUi> = emptyList(),
    val courseNumber: Int = 1,
    val dayInCourse: Int = 1,
    val courseProgress: Float = 0f,
    val takenCount: Int = 0,
    val missedCount: Int = 0,
)

class CalendarViewModel(
    private val settingsRepository: SettingsRepository,
    private val intakeRepository: IntakeRepository,
    private val reminderScheduler: ReminderScheduler,
    private val notificationHelper: NotificationHelper,
) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())
    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val refreshTrigger = MutableStateFlow(0)

    val uiState: StateFlow<CalendarUiState> = combine(
        settingsRepository.settings,
        intakeRepository.intakes,
        month,
        selectedDate,
        refreshTrigger,
    ) { settings, intakes, displayedMonth, selected, _ ->
        buildState(settings, intakes, displayedMonth, selected)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarUiState(),
    )

    fun refresh() {
        refreshTrigger.update { it + 1 }
    }

    fun previousMonth() {
        val next = month.value.minusMonths(1)
        month.value = next
        if (YearMonth.from(selectedDate.value) != next) {
            selectedDate.value = if (next == YearMonth.now()) LocalDate.now() else next.atDay(1)
        }
    }

    fun nextMonth() {
        val next = month.value.plusMonths(1)
        month.value = next
        if (YearMonth.from(selectedDate.value) != next) {
            selectedDate.value = if (next == YearMonth.now()) LocalDate.now() else next.atDay(1)
        }
    }

    fun goToToday() {
        month.value = YearMonth.now()
        selectedDate.value = LocalDate.now()
    }

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
    }

    fun markSelected() {
        val date = selectedDate.value
        val today = LocalDate.now()
        val start = uiState.value.startDate
        if (date > today || date < start) return
        viewModelScope.launch {
            intakeRepository.markTaken(date, today = today)
            if (date == today) {
                notificationHelper.cancelReminder()
                reminderScheduler.cancelRepeat()
            }
            reminderScheduler.scheduleNext()
            refresh()
        }
    }

    fun undoSelected() {
        val date = selectedDate.value
        viewModelScope.launch {
            intakeRepository.undo(date)
            reminderScheduler.scheduleNext()
            refresh()
        }
    }

    private fun buildState(
        settings: UserSettings,
        intakes: List<Intake>,
        displayedMonth: YearMonth,
        selected: LocalDate,
    ): CalendarUiState {
        val today = LocalDate.now()
        val start = settings.startDate
        val takenDays = intakes.mapTo(mutableSetOf()) { it.epochDay }
        val intakeByDay = intakes.associateBy { it.epochDay }
        val days = CourseCalendar.monthGrid(displayedMonth).map { date ->
            if (date == null) {
                CalendarDayUi(date = null)
            } else {
                CalendarDayUi(
                    date = date,
                    status = CourseCalendar.status(date, today, start, takenDays),
                    isToday = date == today,
                    isSelected = date == selected,
                )
            }
        }

        val courseProgress = CourseCalendar.courseProgress(today, start, takenDays)
        val selectedIntake = intakeByDay[selected.toEpochDay()]
        val selectedStatus = CourseCalendar.status(selected, today, start, takenDays)
        val selectedDayInCourse = if (selected < start) 0 else CourseCalendar.dayInCourse(selected, start)
        val courseNumber = if (today < start) 1 else CourseCalendar.courseNumber(today, start)
        val dayInCourse = if (today < start) 0 else CourseCalendar.dayInCourse(today, start)

        return CalendarUiState(
            isLoading = false,
            month = displayedMonth,
            today = today,
            startDate = start,
            selectedDate = selected,
            selectedStatus = selectedStatus,
            selectedIntake = selectedIntake,
            selectedDayInCourse = selectedDayInCourse,
            canEditSelected = selected in start..today,
            days = days,
            courseNumber = courseNumber,
            dayInCourse = dayInCourse,
            courseProgress = dayInCourse / 28f,
            takenCount = courseProgress.taken,
            missedCount = courseProgress.missed,
        )
    }
}
