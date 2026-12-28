package ru.piluli.app.ui.appearance

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.piluli.app.data.SettingsRepository
import ru.piluli.app.domain.CalendarAnimation
import ru.piluli.app.domain.IntakeIcon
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
}
