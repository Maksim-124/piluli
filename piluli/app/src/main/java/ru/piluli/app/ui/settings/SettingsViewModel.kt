package ru.piluli.app.ui.settings

import android.os.Build
import android.os.PowerManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.piluli.app.BuildConfig
import ru.piluli.app.R
import ru.piluli.app.data.CourseRepository
import ru.piluli.app.data.SettingsRepository
import ru.piluli.app.domain.UserSettings
import ru.piluli.app.notifications.NotificationHelper
import ru.piluli.app.notifications.ReminderScheduler
import ru.piluli.app.notifications.ScheduleEngine

data class SettingsUiState(
    val isLoading: Boolean = true,
    val settings: UserSettings = UserSettings(),
    val notificationsEnabled: Boolean = false,
    val exactAlarmsAllowed: Boolean = true,
    val batteryOptimizationIgnored: Boolean = true,
    val versionName: String = BuildConfig.VERSION_NAME,
)

private data class PermissionSnapshot(
    val notificationsEnabled: Boolean = false,
    val exactAlarmsAllowed: Boolean = true,
    val batteryOptimizationIgnored: Boolean = true,
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val courseRepository: CourseRepository,
    private val reminderScheduler: ReminderScheduler,
    private val scheduleEngine: ScheduleEngine,
    private val notificationHelper: NotificationHelper,
    private val alarmManager: android.app.AlarmManager,
    private val powerManager: PowerManager,
    private val packageName: String,
) : ViewModel() {

    private val permissions = MutableStateFlow(readPermissions())
    private val refreshTrigger = MutableStateFlow(0)
    private val _events = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val events: SharedFlow<Int> = _events

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        permissions,
        refreshTrigger,
    ) { settings, permissionSnapshot, _ ->
        buildState(settings, permissionSnapshot)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun refresh() {
        permissions.value = readPermissions()
        refreshTrigger.update { it + 1 }
    }

    fun scheduleTest() {
        if (!notificationHelper.canPostNotifications()) {
            _events.tryEmit(R.string.settings_test_no_permission)
            return
        }
        reminderScheduler.scheduleTest()
        _events.tryEmit(R.string.settings_test_scheduled)
    }

    fun clearHistory() {
        viewModelScope.launch {
            courseRepository.clearAllHistory()
            notificationHelper.cancelReminder()
            scheduleEngine.rescheduleAll()
            _events.tryEmit(R.string.settings_reset_done)
            refresh()
        }
    }

    private fun readPermissions(): PermissionSnapshot {
        val notifications = notificationHelper.canPostNotifications()
        val exact = if (Build.VERSION.SDK_INT >= 31) {
            runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
        } else {
            true
        }
        val battery = powerManager.isIgnoringBatteryOptimizations(packageName)
        return PermissionSnapshot(
            notificationsEnabled = notifications,
            exactAlarmsAllowed = exact,
            batteryOptimizationIgnored = battery,
        )
    }

    private fun buildState(
        settings: UserSettings,
        permissionSnapshot: PermissionSnapshot,
    ): SettingsUiState = SettingsUiState(
        isLoading = false,
        settings = settings,
        notificationsEnabled = permissionSnapshot.notificationsEnabled,
        exactAlarmsAllowed = permissionSnapshot.exactAlarmsAllowed,
        batteryOptimizationIgnored = permissionSnapshot.batteryOptimizationIgnored,
        versionName = BuildConfig.VERSION_NAME,
    )
}
