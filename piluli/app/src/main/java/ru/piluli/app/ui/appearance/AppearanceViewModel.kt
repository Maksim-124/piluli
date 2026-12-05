package ru.piluli.app.ui.appearance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.piluli.app.data.SettingsRepository
import ru.piluli.app.domain.CalendarAnimation
import ru.piluli.app.domain.ThemeMode
import ru.piluli.app.domain.UserSettings

class AppearanceViewModel(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings(),
    )

    fun setTheme(themeId: String) {
        viewModelScope.launch {
            settingsRepository.setActiveTheme(themeId)
        }
    }

    fun deleteCustomTheme(themeId: String) {
        viewModelScope.launch {
            settingsRepository.deleteCustomTheme(themeId)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun setCalendarAnimation(mode: CalendarAnimation) {
        viewModelScope.launch {
            settingsRepository.setCalendarAnimation(mode)
        }
    }
}
