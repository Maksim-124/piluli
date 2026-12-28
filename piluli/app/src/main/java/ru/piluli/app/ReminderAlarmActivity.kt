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
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
            PiluliTheme(
                theme = activePreset,
                customTheme = activeCustomTheme,
                darkTheme = darkTheme,
            ) {
                ReminderAlarmScreen(
                    title = title,
                    text = text,
                    onOpen = {
                        val openIntent = Intent(this, MainActivity::class.java).apply {
                            action = NotificationHelper.ACTION_OPEN_TODAY
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                        }
                        runCatching { startActivity(openIntent) }
                        finish()
                    },
                    onClose = { finish() },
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
    onOpen: () -> Unit,
    onClose: () -> Unit,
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
            PillButton(
                text = stringResource(R.string.reminder_alarm_open),
                onClick = onOpen,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedPillButton(
                text = stringResource(R.string.reminder_alarm_close),
                onClick = onClose,
            )
        }
    }
}
