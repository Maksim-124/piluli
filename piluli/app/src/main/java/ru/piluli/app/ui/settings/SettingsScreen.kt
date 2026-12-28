package ru.piluli.app.ui.settings

import android.os.Build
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
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatterySaver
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import ru.piluli.app.BuildConfig
import ru.piluli.app.R
import ru.piluli.app.ui.AppViewModelProvider
import ru.piluli.app.ui.components.BotanicalBackground
import ru.piluli.app.ui.components.honorBottomInset
import ru.piluli.app.ui.components.IconBadge
import ru.piluli.app.ui.components.SectionCard
import ru.piluli.app.ui.components.SectionHeader
import ru.piluli.app.ui.theme.Lora
import ru.piluli.app.util.openBatteryOptimizationSettings
import ru.piluli.app.util.openExactAlarmSettings
import ru.piluli.app.util.openNotificationSettings
import ru.piluli.app.util.openAppSettings
import ru.piluli.app.util.openAutostartSettings
import ru.piluli.app.util.openFullScreenIntentSettings
import ru.piluli.app.util.openLockScreenNotificationSettings
import ru.piluli.app.util.openNotificationChannelSettings

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    developerSettings: @Composable () -> Unit,
    onOpenUpdates: (() -> Unit)?,
    onOpenArchive: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showPrivacy by remember { mutableStateOf(false) }
    if (showPrivacy) {
        AlertDialog(
            onDismissRequest = { showPrivacy = false },
            title = { Text(stringResource(R.string.privacy_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.privacy_local))
                    Text(stringResource(R.string.privacy_notifications))
                    androidx.compose.foundation.text.selection.SelectionContainer {
                        Text(stringResource(R.string.privacy_contact))
                    }
                    Text(stringResource(R.string.privacy_removal))
                    ru.piluli.app.ui.updatePrivacyText?.let { Text(stringResource(it)) }
                }
            },
            confirmButton = { TextButton(onClick = { showPrivacy = false }) { Text(stringResource(R.string.privacy_close)) } },
        )
    }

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
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .honorBottomInset(),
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
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        title = stringResource(R.string.settings_sound),
                        subtitle = stringResource(R.string.settings_sound_desc),
                        onClick = {
                            openNotificationSettings(context)
                        },
                    )
                    Divider()
                    SettingsRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = stringResource(R.string.settings_test),
                        subtitle = stringResource(when {
                            !state.notificationsEnabled -> R.string.settings_test_no_permission
                            state.testChannelBlocked -> R.string.test_channel_blocked
                            else -> R.string.settings_test_desc
                        }),
                        onClick = {
                            when {
                                !state.notificationsEnabled -> openNotificationSettings(context)
                                state.testChannelBlocked -> openNotificationChannelSettings(
                                    context, ru.piluli.app.notifications.NotificationHelper.CHANNEL_ID,
                                )
                                else -> viewModel.scheduleTest()
                            }
                        },
                    )
                    Divider()
                    SettingsRow(
                        icon = Icons.Rounded.Lock,
                        title = stringResource(R.string.privacy_toggle),
                        subtitle = stringResource(R.string.privacy_toggle_hint),
                        onClick = { viewModel.setPrivacy(!state.hideDetails) },
                        trailing = {
                            Switch(checked = state.hideDetails, onCheckedChange = viewModel::setPrivacy)
                        },
                    )
                }

                SettingsSection(title = stringResource(R.string.settings_appearance)) {
                    SettingsRow(
                        icon = Icons.Rounded.Palette,
                        title = stringResource(R.string.appearance_theme_section),
                        subtitle = stringResource(R.string.settings_appearance_desc),
                        value = state.settings.customThemes
                            .firstOrNull { it.id == state.settings.activeThemeId }
                            ?.name
                            ?: when (state.settings.activeThemeId.removePrefix("preset_")) {
                                ru.piluli.app.domain.AppTheme.BURGUNDY.name -> stringResource(R.string.theme_burgundy)
                                ru.piluli.app.domain.AppTheme.LAVENDER.name -> stringResource(R.string.theme_lavender)
                                else -> stringResource(R.string.theme_sage)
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
                    if (Build.VERSION.SDK_INT >= 29) {
                        Divider()
                        PermissionRow(
                            icon = Icons.Rounded.NotificationsActive,
                            title = stringResource(R.string.settings_fullscreen),
                            subtitle = stringResource(R.string.settings_fullscreen_desc),
                            allowed = state.fullScreenAllowed,
                            allowedText = stringResource(R.string.settings_status_allowed),
                            deniedText = stringResource(R.string.settings_status_off),
                            onClick = { openFullScreenIntentSettings(context) },
                        )
                    }
                    Divider()
                    PermissionRow(
                        icon = Icons.Rounded.BatterySaver,
                        title = stringResource(R.string.settings_battery),
                        subtitle = stringResource(R.string.settings_battery_desc),
                        allowed = state.batteryOptimizationIgnored,
                        allowedText = stringResource(R.string.settings_status_battery_ok),
                        deniedText = stringResource(R.string.settings_status_battery_restricted),
                        onClick = {
                            openBatteryOptimizationSettings(context)
                        },
                    )
                    Divider()
                    SettingsRow(
                        icon = Icons.Rounded.Autorenew,
                        title = stringResource(R.string.settings_autostart),
                        subtitle = stringResource(R.string.settings_autostart_desc),
                        onClick = { openAutostartSettings(context) },
                    )
                    Divider()
                    SettingsRow(
                        icon = Icons.Rounded.Lock,
                        title = stringResource(R.string.settings_lockscreen),
                        subtitle = stringResource(R.string.settings_lockscreen_desc),
                        onClick = { openLockScreenNotificationSettings(context) },
                    )
                    state.blockedCourses.forEach { (name, channel) ->
                        Divider()
                        SettingsRow(
                            icon = Icons.Rounded.Notifications,
                            title = name,
                            subtitle = stringResource(R.string.channel_disabled),
                            onClick = { openNotificationChannelSettings(context, channel) },
                        )
                    }
                    if (state.backgroundRestricted) {
                        Divider()
                        SettingsRow(
                            icon = Icons.Rounded.Tune,
                            title = stringResource(R.string.background_limited),
                            subtitle = stringResource(R.string.background_help),
                            onClick = { openAppSettings(context) },
                        )
                    }
                    developerSettings()
                }

                SettingsSection(title = stringResource(R.string.settings_about)) {
                    SettingsRow(
                        icon = Icons.Rounded.Lock,
                        title = stringResource(R.string.settings_privacy_title),
                        subtitle = stringResource(R.string.settings_privacy),
                        onClick = { showPrivacy = true },
                    )
                    Divider()
                    SettingsRow(
                        icon = Icons.Rounded.Archive,
                        title = stringResource(R.string.settings2_archive_title),
                        subtitle = stringResource(R.string.settings2_archive_desc),
                        onClick = onOpenArchive,
                    )
                    Divider()
                    if (onOpenUpdates != null) {
                        SettingsRow(
                            icon = Icons.Rounded.SystemUpdate,
                            title = stringResource(R.string.settings_updates),
                            subtitle = stringResource(R.string.settings_updates_desc),
                            onClick = onOpenUpdates,
                        )
                        Divider()
                    }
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
internal fun SettingsRow(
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
