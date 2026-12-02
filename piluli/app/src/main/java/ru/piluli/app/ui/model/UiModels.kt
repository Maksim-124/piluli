package ru.piluli.app.ui.model

import java.time.LocalDate
import ru.piluli.app.domain.DayStatus

data class PackDayUi(
    val day: Int,
    val date: LocalDate,
    val status: DayStatus,
)

data class CalendarDayUi(
    val date: LocalDate?,
    val status: DayStatus = DayStatus.BEFORE_START,
    val isToday: Boolean = false,
    val isSelected: Boolean = false,
)
