package ru.piluli.app

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import ru.piluli.app.domain.AppTheme
import ru.piluli.app.domain.ThemeMode
import ru.piluli.app.notifications.NotificationHelper
import ru.piluli.app.ui.components.BotanicalBackground
import ru.piluli.app.ui.components.BrandBadge
import ru.piluli.app.ui.components.OutlinedPillButton
import ru.piluli.app.ui.components.PillButton
import ru.piluli.app.ui.theme.Lora
import ru.piluli.app.ui.theme.PiluliTheme

/** Полноэкранное напоминание поверх экрана блокировки. */
class ReminderAlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()
        val title = intent.getStringExtra(NotificationHelper.EXTRA_ALARM_TITLE)
            ?: getString(R.string.reminder_alarm_default_title)
        val text = intent.getStringExtra(NotificationHelper.EXTRA_ALARM_TEXT)
            ?: getString(R.string.reminder_alarm_default_text)
        val courseId = if (intent.hasExtra(NotificationHelper.EXTRA_COURSE_ID)) {
            intent.getLongExtra(NotificationHelper.EXTRA_COURSE_ID, -1L)
        } else {
            null
        }
        val doseIndex = if (intent.hasExtra(NotificationHelper.EXTRA_DOSE_INDEX)) {
            intent.getIntExtra(NotificationHelper.EXTRA_DOSE_INDEX, -1)
        } else {
            null
        }
        val targetEpochDay = if (intent.hasExtra(NotificationHelper.EXTRA_TARGET_EPOCH_DAY)) {
            intent.getLongExtra(NotificationHelper.EXTRA_TARGET_EPOCH_DAY, -1L)
        } else {
            null
        }
        val repeatIndex = intent.getIntExtra(NotificationHelper.EXTRA_REPEAT_INDEX, 0)
        val actionCourseId = courseId?.takeIf { it >= 0 }
        val actionDoseIndex = doseIndex?.takeIf { it >= 0 }
        val actionTargetEpochDay = targetEpochDay?.takeIf { it >= 0 }

        setContent {
            val app = application as PiluliApplication
            val settings by app.container.settingsRepository.settings
                .collectAsStateWithLifecycle(initialValue = null)
            val transfer = androidx.compose.foundation.isSystemInDarkTheme()
            val current = settings
            val darkTheme = when (current?.themeMode ?: ThemeMode.SYSTEM) {
                ThemeMode.SYSTEM -> transfer
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val activeThemeId = current?.activeThemeId
            val activeCustomTheme = current?.customThemes
                ?.firstOrNull { it.id == activeThemeId }
            val activePreset = AppTheme.entries.firstOrNull {
                it.name == activeThemeId || "preset_${it.name}" == activeThemeId
            } ?: AppTheme.BURGUNDY
            var busy by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()
            val onTaken: (() -> Unit)? = if (
                actionCourseId != null && actionDoseIndex != null && actionTargetEpochDay != null
            ) {
                val cId = actionCourseId
                val dIdx = actionDoseIndex
                val day = actionTargetEpochDay
                {
                    if (!busy) {
                        busy = true
                        scope.launch {
                            runCatching {
                                app.container.scheduleEngine.onCourseTaken(cId, dIdx, day)
                            }
                            finish()
                        }
                    }
                }
            } else {
                null
            }
            val onSnooze: (() -> Unit)? = if (
                actionCourseId != null && actionDoseIndex != null && actionTargetEpochDay != null
            ) {
                val cId = actionCourseId
                val dIdx = actionDoseIndex
                val day = actionTargetEpochDay
                {
                    if (!busy) {
                        busy = true
                        scope.launch {
                            runCatching {
                                app.container.scheduleEngine.onCourseSnooze(
                                    cId,
                                    dIdx,
                                    day,
                                    repeatIndex,
                                )
                            }
                            finish()
                        }
                    }
                }
            } else {
                null
            }
            PiluliTheme(
                theme = activePreset,
                customTheme = activeCustomTheme,
                darkTheme = darkTheme,
            ) {
                ReminderAlarmScreen(
                    title = title,
                    text = text,
                    busy = busy,
                    onOpen = {
                        if (!busy) {
                            val openIntent = Intent(this, MainActivity::class.java).apply {
                                action = NotificationHelper.ACTION_OPEN_TODAY
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                            }
                            runCatching { startActivity(openIntent) }
                            finish()
                        }
                    },
                    onClose = { if (!busy) finish() },
                    onTaken = onTaken,
                    onSnooze = onSnooze,
                )
            }
        }
    }

    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
    }
}

@Composable
private fun ReminderAlarmScreen(
    title: String,
    text: String,
    busy: Boolean,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onTaken: (() -> Unit)?,
    onSnooze: (() -> Unit)?,
) {
    BotanicalBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 40.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BrandBadge(size = 96)
            Spacer(Modifier.height(26.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = Lora),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(36.dp))
            if (onTaken != null && onSnooze != null) {
                PillButton(
                    text = stringResource(R.string.courses2_mark_taken),
                    onClick = onTaken,
                    enabled = !busy,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedPillButton(
                    text = stringResource(R.string.notif_action_snooze),
                    onClick = onSnooze,
                    enabled = !busy,
                )
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = onOpen, enabled = !busy) {
                    Text(stringResource(R.string.reminder_alarm_open))
                }
            } else {
                PillButton(
                    text = stringResource(R.string.reminder_alarm_open),
                    onClick = onOpen,
                    enabled = !busy,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedPillButton(
                    text = stringResource(R.string.reminder_alarm_close),
                    onClick = onClose,
                    enabled = !busy,
                )
            }
        }
    }
}
