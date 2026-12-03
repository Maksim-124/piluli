package ru.piluli.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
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
            val current = settings
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (current?.themeMode ?: ThemeMode.SYSTEM) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            PiluliTheme(
                theme = current?.theme ?: AppTheme.SAGE,
                darkTheme = darkTheme,
            ) {
                when {
                    current == null -> SplashScreen()
                    !current.onboardingCompleted -> OnboardingScreen()
                    else -> PiluliApp(openTodayRequests = openTodayRequests)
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
