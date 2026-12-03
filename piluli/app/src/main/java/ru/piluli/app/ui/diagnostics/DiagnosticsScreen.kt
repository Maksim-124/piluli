package ru.piluli.app.ui.diagnostics

import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import ru.piluli.app.R
import ru.piluli.app.domain.DiagnosticEventType
import ru.piluli.app.ui.AppViewModelProvider
import ru.piluli.app.ui.components.BotanicalBackground
import ru.piluli.app.ui.components.OutlinedPillButton
import ru.piluli.app.ui.components.PillButton
import ru.piluli.app.ui.components.SectionCard
import ru.piluli.app.ui.components.SectionHeader
import ru.piluli.app.util.formatTime

@Composable
fun DiagnosticsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DiagnosticsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
    }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(context.getString(message))
        }
    }

    BotanicalBackground(modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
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
                    Column {
                        Text(
                            text = stringResource(R.string.diagnostics_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.diagnostics_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        text = stringResource(R.string.diagnostics_status_section),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    SectionCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                        StatusRow(
                            title = stringResource(R.string.diagnostics_notifications),
                            value = if (state.notificationsEnabled) {
                                stringResource(R.string.diagnostics_allowed)
                            } else {
                                stringResource(R.string.diagnostics_denied)
                            },
                            good = state.notificationsEnabled,
                        )
                        Divider()
                        StatusRow(
                            title = stringResource(R.string.diagnostics_channel),
                            value = channelLabel(state.channelImportance),
                            good = state.channelImportance >= NotificationManager.IMPORTANCE_DEFAULT,
                        )
                        Divider()
                        StatusRow(
                            title = stringResource(R.string.diagnostics_exact),
                            value = when (state.exactAlarmsAllowed) {
                                null -> stringResource(R.string.diagnostics_not_required)
                                true -> stringResource(R.string.diagnostics_allowed)
                                false -> stringResource(R.string.diagnostics_denied)
                            },
                            good = state.exactAlarmsAllowed != false,
                        )
                        Divider()
                        StatusRow(
                            title = stringResource(R.string.diagnostics_battery),
                            value = if (state.batteryOptimizationIgnored) {
                                stringResource(R.string.diagnostics_battery_ok)
                            } else {
                                stringResource(R.string.diagnostics_battery_restricted)
                            },
                            good = state.batteryOptimizationIgnored,
                        )
                        Divider()
                        StatusRow(
                            title = stringResource(R.string.diagnostics_reminder),
                            value = state.reminderTime.formatTime(),
                            good = true,
                        )
                        Divider()
                        StatusRow(
                            title = stringResource(R.string.diagnostics_device),
                            value = state.deviceLabel,
                            good = true,
                        )
                        Divider()
                        StatusRow(
                            title = stringResource(R.string.diagnostics_android),
                            value = state.androidLabel,
                            good = true,
                        )
                        Divider()
                        StatusRow(
                            title = stringResource(R.string.diagnostics_animation_scale),
                            value = if (state.animationScale <= 0f) {
                                stringResource(R.string.diagnostics_animation_off)
                            } else {
                                String.format(java.util.Locale.US, "%.1f×", state.animationScale)
                            },
                            good = state.animationScale == 1f,
                        )
                    }
                    if (state.exactAlarmsAllowed == false) {
                        Text(
                            text = stringResource(R.string.diagnostics_exact_hint),
                            modifier = Modifier.padding(horizontal = 4.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    if (state.animationScale != 1f) {
                        Text(
                            text = stringResource(R.string.diagnostics_animation_hint),
                            modifier = Modifier.padding(horizontal = 4.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        text = stringResource(R.string.diagnostics_test_section),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    SectionCard {
                        Text(
                            text = stringResource(R.string.diagnostics_test_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(14.dp))
                        PillButton(
                            text = stringResource(R.string.diagnostics_test_button),
                            onClick = viewModel::scheduleTestInOneMinute,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        text = stringResource(R.string.diagnostics_events_section),
                        modifier = Modifier.padding(horizontal = 4.dp),
                        trailing = {
                            TextButton(onClick = viewModel::clearLog) {
                                Text(stringResource(R.string.diagnostics_clear))
                            }
                        },
                    )
                    SectionCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                        if (state.events.isEmpty()) {
                            Text(
                                text = stringResource(R.string.diagnostics_events_empty),
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            state.events.take(30).forEachIndexed { index, event ->
                                EventRow(event)
                                if (index != state.events.take(30).lastIndex) Divider()
                            }
                        }
                    }
                }

                OutlinedPillButton(
                    text = stringResource(R.string.diagnostics_copy),
                    onClick = {
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        val report = viewModel.buildReport()
                        clipboard?.setPrimaryClip(
                            ClipData.newPlainText("Piluli diagnostics", report),
                        )
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.diagnostics_copied),
                            )
                        }
                    },
                    icon = Icons.Rounded.ContentCopy,
                )
                Spacer(Modifier.height(8.dp))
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
}

@Composable
private fun StatusRow(
    title: String,
    value: String,
    good: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.size(10.dp),
            shape = CircleShape,
            color = if (good) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.tertiary
            },
        ) {}
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = if (good) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.tertiary
            },
            textAlign = TextAlign.End,
            maxLines = 2,
        )
    }
}

@Composable
private fun EventRow(event: DiagnosticEventUi) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = event.timeLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = eventTypeLabel(event.type),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = event.message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun channelLabel(importance: Int): String = when (importance) {
    NotificationManager.IMPORTANCE_HIGH,
    NotificationManager.IMPORTANCE_MAX,
    -> stringResource(R.string.diagnostics_channel_high)
    NotificationManager.IMPORTANCE_DEFAULT -> stringResource(R.string.diagnostics_channel_default)
    NotificationManager.IMPORTANCE_LOW,
    NotificationManager.IMPORTANCE_MIN,
    -> stringResource(R.string.diagnostics_channel_low)
    NotificationManager.IMPORTANCE_NONE -> stringResource(R.string.diagnostics_channel_off)
    else -> stringResource(R.string.diagnostics_channel_missing)
}

@Composable
private fun eventTypeLabel(type: DiagnosticEventType): String = stringResource(
    when (type) {
        DiagnosticEventType.APP_START -> R.string.diagnostics_event_app_start
        DiagnosticEventType.ALARM_SCHEDULED -> R.string.diagnostics_event_alarm_scheduled
        DiagnosticEventType.ALARM_FIRED -> R.string.diagnostics_event_alarm_fired
        DiagnosticEventType.NOTIFICATION_POSTED -> R.string.diagnostics_event_notification_posted
        DiagnosticEventType.NOTIFICATION_BLOCKED -> R.string.diagnostics_event_notification_blocked
        DiagnosticEventType.TAKEN -> R.string.diagnostics_event_taken
        DiagnosticEventType.SNOOZE -> R.string.diagnostics_event_snooze
        DiagnosticEventType.DISMISS -> R.string.diagnostics_event_dismiss
        DiagnosticEventType.BOOT -> R.string.diagnostics_event_boot
        DiagnosticEventType.TEST_SCHEDULED -> R.string.diagnostics_event_test_scheduled
        DiagnosticEventType.OTHER -> R.string.diagnostics_event_other
    },
)

@Composable
private fun Divider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
}
