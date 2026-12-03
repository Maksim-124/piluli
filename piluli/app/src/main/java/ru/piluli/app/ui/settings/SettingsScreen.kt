package ru.piluli.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.LocalTime
import ru.piluli.app.BuildConfig
import ru.piluli.app.R
import ru.piluli.app.notifications.NotificationHelper
import ru.piluli.app.ui.AppViewModelProvider
import ru.piluli.app.ui.components.BotanicalBackground
import ru.piluli.app.ui.components.IconBadge
import ru.piluli.app.ui.components.SectionCard
import ru.piluli.app.ui.components.SectionHeader
import ru.piluli.app.ui.theme.Lora
import ru.piluli.app.util.formatDayMonth
import ru.piluli.app.util.formatTime
import ru.piluli.app.util.openBatteryOptimizationSettings
import ru.piluli.app.util.openExactAlarmSettings
import ru.piluli.app.util.openNotificationChannelSettings
import ru.piluli.app.util.openNotificationSettings
import ru.piluli.app.util.requestIgnoreBatteryOptimizations
import ru.piluli.app.util.toUtcMillis
import ru.piluli.app.util.utcMillisToLocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenUpdates: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showTimePicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var pendingStartDate by remember { mutableStateOf<LocalDate?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
    }
    LaunchedEffect(Unit) {
        viewModel.events.collect { messageRes ->
            snackbarHostState.showSnackbar(context.getString(messageRes))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        BotanicalBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.common_back),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                SettingsSection(title = stringResource(R.string.settings_reminder)) {
                    SettingsRow(
                        icon = Icons.Rounded.Schedule,
                        title = stringResource(R.string.settings_time),
                        subtitle = stringResource(R.string.settings_time_desc),
                        value = LocalTime.of(
                            state.settings.reminderHour,
                            state.settings.reminderMinute,
                        ).formatTime(),
                        onClick = { showTimePicker = true },
                    )
                    Divider()
                    SettingsRow(
                        icon = Icons.Rounded.EventRepeat,
                        title = stringResource(R.string.settings_repeats),
                        subtitle = stringResource(R.string.settings_repeats_desc),
                        onClick = null,
                        trailing = {
                            Switch(
                                checked = state.settings.repeatsEnabled,
                                onCheckedChange = viewModel::setRepeatsEnabled,
                            )
                        },
                    )
                    Divider()
                    SettingsRow(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        title = stringResource(R.string.settings_sound),
                        subtitle = stringResource(R.string.settings_sound_desc),
                        onClick = {
                            openNotificationChannelSettings(context, NotificationHelper.CHANNEL_ID)
                        },
                    )
                    Divider()
                    SettingsRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = stringResource(R.string.settings_test),
                        subtitle = stringResource(R.string.settings_test_desc),
                        onClick = viewModel::scheduleTest,
                    )
                }

                SettingsSection(title = stringResource(R.string.settings_course)) {
                    SettingsRow(
                        icon = Icons.Rounded.Alarm,
                        title = stringResource(R.string.settings_start_date),
                        subtitle = stringResource(R.string.settings_start_date_desc),
                        value = state.settings.startDate.formatDayMonth(),
                        onClick = { showDatePicker = true },
                    )
                    Divider()
                    SettingsRow(
                        icon = Icons.Rounded.Tune,
                        title = stringResource(R.string.settings_current),
                        subtitle = stringResource(
                            R.string.settings_current_value,
                            state.courseNumber,
                            state.dayInCourse,
                        ),
                        onClick = null,
                    )
                }

                SettingsSection(title = stringResource(R.string.settings_appearance)) {
                    SettingsRow(
                        icon = Icons.Rounded.Palette,
                        title = stringResource(R.string.appearance_theme_section),
                        subtitle = stringResource(R.string.settings_appearance_desc),
                        value = when (state.settings.theme) {
                            ru.piluli.app.domain.AppTheme.SAGE -> stringResource(R.string.theme_sage)
                            ru.piluli.app.domain.AppTheme.BURGUNDY -> stringResource(R.string.theme_burgundy)
                        },
                        onClick = onOpenAppearance,
                    )
                }

                SettingsSection(title = stringResource(R.string.settings_reliability)) {
                    PermissionRow(
                        icon = Icons.Rounded.Notifications,
                        title = stringResource(R.string.settings_notifications),
                        subtitle = stringResource(R.string.settings_notifications_desc),
                        allowed = state.notificationsEnabled,
                        allowedText = stringResource(R.string.settings_status_allowed),
                        deniedText = stringResource(R.string.settings_status_off),
                        onClick = { openNotificationSettings(context) },
                    )
                    Divider()
                    PermissionRow(
                        icon = Icons.Rounded.Schedule,
                        title = stringResource(R.string.settings_exact_alarms),
                        subtitle = stringResource(R.string.settings_exact_alarms_desc),
                        allowed = state.exactAlarmsAllowed,
                        allowedText = stringResource(R.string.settings_status_exact),
                        deniedText = stringResource(R.string.settings_status_inexact),
                        onClick = { openExactAlarmSettings(context) },
                    )
                    Divider()
                    PermissionRow(
                        icon = Icons.Rounded.BatterySaver,
                        title = stringResource(R.string.settings_battery),
                        subtitle = stringResource(R.string.settings_battery_desc),
                        allowed = state.batteryOptimizationIgnored,
                        allowedText = stringResource(R.string.settings_status_battery_ok),
                        deniedText = stringResource(R.string.settings_status_battery_restricted),
                        onClick = {
                            requestIgnoreBatteryOptimizations(context)
                        },
                    )
                    Divider()
                    Text(
                        text = stringResource(R.string.settings_oem_note),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Divider()
                    SettingsRow(
                        icon = Icons.Rounded.BugReport,
                        title = stringResource(R.string.settings_diagnostics),
                        subtitle = stringResource(R.string.settings_diagnostics_desc),
                        onClick = onOpenDiagnostics,
                    )
                }

                SettingsSection(title = stringResource(R.string.settings_about)) {
                    SettingsRow(
                        icon = Icons.Rounded.Lock,
                        title = stringResource(R.string.settings_privacy_title),
                        subtitle = stringResource(R.string.settings_privacy),
                        onClick = null,
                    )
                    Divider()
                    SettingsRow(
                        icon = Icons.Rounded.SystemUpdate,
                        title = stringResource(R.string.settings_updates),
                        subtitle = stringResource(R.string.settings_updates_desc),
                        onClick = onOpenUpdates,
                    )
                    Divider()
                    SettingsRow(
                        icon = Icons.Rounded.Info,
                        title = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                        onClick = null,
                    )
                    Divider()
                    Text(
                        text = stringResource(R.string.settings_disclaimer),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                SettingsSection(title = stringResource(R.string.settings_data)) {
                    SettingsRow(
                        icon = Icons.Rounded.Replay,
                        title = stringResource(R.string.settings_reset),
                        subtitle = stringResource(R.string.settings_reset_desc),
                        onClick = { showResetDialog = true },
                        danger = true,
                    )
                }

                Text(
                    text = stringResource(R.string.settings_footer, BuildConfig.VERSION_NAME),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 18.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    textAlign = TextAlign.Center,
                )
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(16.dp),
            )
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = state.settings.reminderHour,
            initialMinute = state.settings.reminderMinute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.settings_time)) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.setReminderTime(timePickerState.hour, timePickerState.minute)
                        showTimePicker = false
                    },
                ) {
                    Text(stringResource(R.string.common_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (showDatePicker) {
        val today = LocalDate.now()
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.settings.startDate.toUtcMillis(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis <= today.toUtcMillis()

                override fun isSelectableYear(year: Int): Boolean = year <= today.year
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val picked = millis.utcMillisToLocalDate()
                            if (picked != state.settings.startDate) {
                                pendingStartDate = picked
                            }
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(stringResource(R.string.common_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val newStartDate = pendingStartDate
    if (newStartDate != null) {
        AlertDialog(
            onDismissRequest = { pendingStartDate = null },
            title = { Text(stringResource(R.string.settings_change_start_title)) },
            text = { Text(stringResource(R.string.settings_change_start_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.setStartDate(newStartDate)
                        pendingStartDate = null
                    },
                ) {
                    Text(stringResource(R.string.common_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingStartDate = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.settings_reset_title)) },
            text = { Text(stringResource(R.string.settings_reset_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearHistory()
                        showResetDialog = false
                    },
                ) {
                    Text(stringResource(R.string.settings_reset_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(text = title, modifier = Modifier.padding(horizontal = 4.dp))
        SectionCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp)) {
            content()
        }
    }
}

@Composable
private fun Divider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    onClick: (() -> Unit)?,
    trailing: (@Composable () -> Unit)? = null,
    danger: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconBadge(
            icon = icon,
            contentDescription = null,
            tint = if (danger) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
            background = if (danger) {
                MaterialTheme.colorScheme.tertiaryContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer
            },
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (danger) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (trailing != null) {
            trailing()
        } else if (onClick != null) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    allowed: Boolean,
    allowedText: String,
    deniedText: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconBadge(
            icon = icon,
            contentDescription = null,
            tint = if (allowed) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.tertiary
            },
            background = if (allowed) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.tertiaryContainer
            },
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = if (allowed) allowedText else deniedText,
            style = MaterialTheme.typography.labelMedium,
            color = if (allowed) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.tertiary
            },
            textAlign = TextAlign.End,
        )
    }
}
