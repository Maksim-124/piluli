package ru.piluli.app.domain

import java.time.LocalDate
import java.time.LocalTime

const val COURSE_LENGTH = 28

enum class DayStatus {
    TAKEN,
    MISSED,
    TODAY_PENDING,
    TODAY_TAKEN,
    UPCOMING,
    BEFORE_START,
}

data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val startEpochDay: Long = LocalDate.now().toEpochDay(),
    val reminderHour: Int = 21,
    val reminderMinute: Int = 0,
    val repeatsEnabled: Boolean = true,
    val activeThemeId: String = AppTheme.SAGE.name,
    val customThemes: List<CustomTheme> = emptyList(),
    val customPalette: List<String> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val calendarAnimation: CalendarAnimation = CalendarAnimation.AUTO,
) {
    val startDate: LocalDate
        get() = LocalDate.ofEpochDay(startEpochDay)

    val reminderTime: LocalTime
        get() = LocalTime.of(reminderHour, reminderMinute)
}

data class Intake(
    val epochDay: Long,
    val takenAtMillis: Long,
    val retroactive: Boolean,
) {
    val date: LocalDate
        get() = LocalDate.ofEpochDay(epochDay)
}

/**
 * Снимок истории приёма: явные отметки и дни, которые пользователь снял
 * вручную. Всё, что между датой начала курса и вчерашним днём, считается
 * принятым по умолчанию, если не попало в [skippedDays].
 */
data class IntakeHistory(
    val intakes: List<Intake> = emptyList(),
    val skippedDays: Set<Long> = emptySet(),
) {
    val takenDays: Set<Long>
        get() = intakes.mapTo(mutableSetOf()) { it.epochDay }
}

data class CourseProgress(
    val taken: Int,
    val missed: Int,
    val passedDays: Int,
    val totalDays: Int = COURSE_LENGTH,
)
