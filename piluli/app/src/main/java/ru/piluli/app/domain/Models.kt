package ru.piluli.app.domain

import java.time.LocalDate

data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val startEpochDay: Long = LocalDate.now().toEpochDay(),
    val activeThemeId: String = AppTheme.BURGUNDY.name,
    val customThemes: List<CustomTheme> = emptyList(),
    val customPalette: List<String> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val calendarAnimation: CalendarAnimation = CalendarAnimation.AUTO,
)
