package ru.piluli.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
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
    private var initialPermissionsStarted = false
    private var initialPermissionsStep = 0

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        advanceInitialPermissions()
    }

    private val settingsScreenLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        advanceInitialPermissions()
    }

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
            LaunchedEffect(current?.initialPermissionsRequested) {
                if (current != null && !current.initialPermissionsRequested) {
                    startInitialPermissions()
                }
            }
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

    private fun startInitialPermissions() {
        if (initialPermissionsStarted) return
        initialPermissionsStarted = true
        initialPermissionsStep = 1
        advanceInitialPermissions()
    }

    /**
     * Один раз после установки/обновления: уведомления, точные будильники
     * и полноэкранные уведомления. Каждый шаг пробуется не более одного раза,
     * отказ не зацикливает последовательность.
     */
    private fun advanceInitialPermissions() {
        val app = application as PiluliApplication
        val helper = app.container.notificationHelper
        while (true) {
            when (initialPermissionsStep) {
                1 -> {
                    initialPermissionsStep = 2
                    if (Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        val launched = runCatching {
                            notificationPermissionLauncher.launch(
                                Manifest.permission.POST_NOTIFICATIONS,
                            )
                        }.isSuccess
                        if (launched) return
                    }
                }
                2 -> {
                    initialPermissionsStep = 3
                    if (Build.VERSION.SDK_INT >= 31 && !helper.canScheduleExactAlarms()) {
                        val intent = Intent(
                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            "package:$packageName".toUri(),
                        )
                        val launched = runCatching {
                            settingsScreenLauncher.launch(intent)
                        }.isSuccess
                        if (launched) return
                    }
                }
                3 -> {
                    initialPermissionsStep = 4
                    if (Build.VERSION.SDK_INT >= 34 && !helper.canUseFullScreenIntent()) {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                            "package:$packageName".toUri(),
                        )
                        val launched = runCatching {
                            settingsScreenLauncher.launch(intent)
                        }.isSuccess
                        if (launched) return
                        val fallback = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                        }
                        val fallbackLaunched = runCatching {
                            settingsScreenLauncher.launch(fallback)
                        }.isSuccess
                        if (fallbackLaunched) return
                    }
                }
                else -> {
                    finishInitialPermissions()
                    return
                }
            }
        }
    }

    private fun finishInitialPermissions() {
        val app = application as PiluliApplication
        lifecycleScope.launch {
            runCatching { app.container.settingsRepository.markInitialPermissionsRequested() }
            runCatching { app.container.scheduleEngine.rescheduleAll() }
        }
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == NotificationHelper.ACTION_OPEN_TODAY) {
            openTodayRequests.tryEmit(Unit)
        }
    }
}
