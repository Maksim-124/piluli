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
    val fullScreenAllowed: Boolean = true,
    val batteryOptimizationIgnored: Boolean = true,
    val testChannelBlocked: Boolean = false,
    val hideDetails: Boolean = false,
    val blockedCourses: List<Pair<String, String>> = emptyList(),
    val backgroundRestricted: Boolean = false,
)

private data class PermissionSnapshot(
    val notificationsEnabled: Boolean = false,
    val exactAlarmsAllowed: Boolean = true,
    val fullScreenAllowed: Boolean = true,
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
        courseRepository.courses,
    ) { settings, permissionSnapshot, _, courses ->
        val blocked = courses.filter { it.shouldScheduleReminders }
            .map { it.name to notificationHelper.courseChannelId(it.id) }
            .filter { (_, channel) -> notificationHelper.blocked(channel) }
        buildState(settings, permissionSnapshot).copy(
            hideDetails = notificationHelper.hideDetails,
            blockedCourses = blocked,
            backgroundRestricted = notificationHelper.backgroundRestricted(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun setPrivacy(hide: Boolean) {
        notificationHelper.hideDetails = hide
        refreshTrigger.update { it + 1 }
    }

    fun refresh() {
        val updated = readPermissions()
        if (updated != permissions.value) {
            viewModelScope.launch { scheduleEngine.rescheduleAll() }
        }
        permissions.value = updated
        refreshTrigger.update { it + 1 }
    }

    fun scheduleTest() {
        if (!notificationHelper.canPostNotifications()) {
            _events.tryEmit(R.string.settings_test_no_permission)
            return
        }
        if (notificationHelper.blocked(NotificationHelper.CHANNEL_ID)) {
            _events.tryEmit(R.string.test_channel_blocked)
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
        val fullScreen = notificationHelper.canUseFullScreenIntent()
        val battery = powerManager.isIgnoringBatteryOptimizations(packageName)
        return PermissionSnapshot(
            notificationsEnabled = notifications,
            exactAlarmsAllowed = exact,
            fullScreenAllowed = fullScreen,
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
        fullScreenAllowed = permissionSnapshot.fullScreenAllowed,
        batteryOptimizationIgnored = permissionSnapshot.batteryOptimizationIgnored,
        testChannelBlocked = notificationHelper.blocked(NotificationHelper.CHANNEL_ID),
    )
}
