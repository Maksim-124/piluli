package ru.piluli.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableSharedFlow
import ru.piluli.app.domain.AppTheme
import ru.piluli.app.domain.ThemeMode
import ru.piluli.app.notifications.NotificationHelper
import ru.piluli.app.ui.PiluliApp
import ru.piluli.app.ui.SplashScreen
import ru.piluli.app.ui.onboarding.OnboardingScreen
import ru.piluli.app.ui.theme.PiluliTheme

class MainActivity : ComponentActivity() {

    private val openTodayRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            val app = application as PiluliApplication
            val settings by app.container.settingsRepository.settings
                .collectAsStateWithLifecycle(initialValue = null)
            var openEditor by rememberSaveable { mutableStateOf(false) }
            var busy by remember { mutableStateOf(false) }
            var failed by remember { mutableStateOf(false) }
            val current = settings
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (current?.themeMode ?: ThemeMode.SYSTEM) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            val activeCustomTheme = current?.customThemes
                ?.firstOrNull { it.id == current.activeThemeId }
            val activePreset = AppTheme.entries.firstOrNull {
                it.name == current?.activeThemeId ||
                    "preset_${it.name}" == current?.activeThemeId
            } ?: AppTheme.BURGUNDY
            PiluliTheme(
                theme = activePreset,
                customTheme = activeCustomTheme,
                darkTheme = darkTheme,
            ) {
                when {
                    current == null -> SplashScreen()
                    !current.onboardingCompleted -> OnboardingScreen(busy, failed) { create ->
                        if (!busy) {
                            busy = true
                            openEditor = create
                            lifecycleScope.launch {
                                try {
                                    app.container.settingsRepository.completeOnboarding(LocalDate.now().toEpochDay())
                                } catch (_: java.io.IOException) {
                                    failed = true
                                    busy = false
                                }
                            }
                        }
                    }
                    else -> PiluliApp(
                        openTodayRequests = openTodayRequests,
                        openEditor = openEditor,
                        onEditorOpened = { openEditor = false },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == NotificationHelper.ACTION_OPEN_TODAY) {
            openTodayRequests.tryEmit(Unit)
        }
    }
}
