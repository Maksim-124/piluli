package ru.piluli.app.ui.diagnostics

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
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
import ru.piluli.app.data.DiagnosticsRepository
import ru.piluli.app.domain.DiagnosticEvent
import ru.piluli.app.domain.DiagnosticEventType
import ru.piluli.app.notifications.NotificationHelper
import ru.piluli.app.notifications.ReminderScheduler
import ru.piluli.app.util.formatLogTime

data class DiagnosticEventUi(
    val id: Long,
    val timeLabel: String,
    val type: DiagnosticEventType,
    val message: String,
)

data class DiagnosticsUiState(
    val isLoading: Boolean = true,
    val deviceLabel: String = "",
    val androidLabel: String = "",
    val notificationsEnabled: Boolean = false,
    val channelImportance: Int = -1,
    val exactAlarmsAllowed: Boolean? = null,
    val batteryOptimizationIgnored: Boolean = true,
    val animationScale: Float = 1f,
    val events: List<DiagnosticEventUi> = emptyList(),
)

/** Local development tools. Never part of the store release. */
class DiagnosticsViewModel(
    application: Application,
    private val diagnosticsRepository: DiagnosticsRepository,
    private val reminderScheduler: ReminderScheduler,
    private val notificationHelper: NotificationHelper,
) : ViewModel() {

    private val app = application
    private val refreshTrigger = MutableStateFlow(0)
    private val _messages = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val messages: SharedFlow<Int> = _messages

    val uiState: StateFlow<DiagnosticsUiState> = combine(
        diagnosticsRepository.events,
        refreshTrigger,
    ) { events, _ ->
        buildState(events)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DiagnosticsUiState(),
    )

    fun refresh() {
        refreshTrigger.update { it + 1 }
    }

    fun scheduleTestInOneMinute() {
        if (!notificationHelper.canPostNotifications()) {
            _messages.tryEmit(R.string.diagnostics_test_no_permission)
            return
        }
        if (notificationHelper.blocked(NotificationHelper.CHANNEL_ID)) {
            _messages.tryEmit(R.string.test_channel_blocked)
            return
        }
        reminderScheduler.scheduleTest(delayMillis = 60_000L)
        _messages.tryEmit(R.string.diagnostics_test_scheduled)
    }

    fun clearLog() {
        viewModelScope.launch {
            diagnosticsRepository.clear()
        }
    }

    fun buildReport(): String {
        val state = uiState.value
        val exact = when (state.exactAlarmsAllowed) {
            null -> app.getString(R.string.diag2_report_not_required)
            true -> app.getString(R.string.diag2_report_allowed)
            false -> app.getString(R.string.diag2_report_denied)
        }
        return buildString {
            appendLine(app.getString(R.string.diag2_report_title))
            appendLine(app.getString(R.string.diag2_report_device, state.deviceLabel))
            appendLine(app.getString(R.string.diag2_report_android, state.androidLabel))
            appendLine(
                app.getString(
                    R.string.diag2_report_notifications,
                    app.getString(
                        if (state.notificationsEnabled) {
                            R.string.diag2_report_allowed
                        } else {
                            R.string.diag2_report_disabled
                        },
                    ),
                ),
            )
            appendLine(app.getString(R.string.diag2_report_channel, state.channelImportance))
            appendLine(app.getString(R.string.diag2_report_exact, exact))
            appendLine(
                app.getString(
                    R.string.diag2_report_battery,
                    app.getString(
                        if (state.batteryOptimizationIgnored) {
                            R.string.diag2_report_battery_ok
                        } else {
                            R.string.diag2_report_battery_restricted
                        },
                    ),
                ),
            )
            appendLine(
                app.getString(
                    R.string.diag2_report_animation,
                    if (state.animationScale <= 0f) {
                        app.getString(R.string.diag2_report_disabled)
                    } else {
                        String.format(java.util.Locale.US, "%.1f×", state.animationScale)
                    },
                ),
            )
            val blocked = app.getSystemService(NotificationManager::class.java).notificationChannels.count {
                it.id.startsWith("pill_reminder_course_") && it.importance == NotificationManager.IMPORTANCE_NONE
            }
            appendLine("Отключено каналов курсов — $blocked")
            appendLine("Фоновая работа ограничена Android — " + if (notificationHelper.backgroundRestricted()) "да" else "не обнаружено")
            appendLine(app.getString(R.string.diag2_report_events))
            state.events.forEach { event ->
                appendLine("${event.timeLabel}  ${event.type.name}")
            }
        }
    }

    private fun buildState(events: List<DiagnosticEvent>): DiagnosticsUiState {
        val alarmManager = app.getSystemService(AlarmManager::class.java)
        val powerManager = app.getSystemService(PowerManager::class.java)
        val notificationManager = app.getSystemService(NotificationManager::class.java)
        val channel = notificationManager.getNotificationChannel(NotificationHelper.CHANNEL_ID)

        val exactAllowed = if (Build.VERSION.SDK_INT >= 31) {
            runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
        } else {
            null
        }

        return DiagnosticsUiState(
            isLoading = false,
            deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            androidLabel = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            notificationsEnabled = notificationHelper.canPostNotifications(),
            channelImportance = channel?.importance ?: -1,
            exactAlarmsAllowed = exactAllowed,
            batteryOptimizationIgnored = powerManager.isIgnoringBatteryOptimizations(app.packageName),
            animationScale = runCatching {
                Settings.Global.getFloat(
                    app.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f,
                )
            }.getOrDefault(1f),
            events = events.map { event ->
                DiagnosticEventUi(
                    id = event.id,
                    timeLabel = event.timestampMillis.formatLogTime(),
                    type = event.type,
                    message = event.message,
                )
            },
        )
    }
}
