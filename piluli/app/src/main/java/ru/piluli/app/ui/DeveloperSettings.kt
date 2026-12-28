package ru.piluli.app.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.composable
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ru.piluli.app.PiluliApplication
import ru.piluli.app.R
import ru.piluli.app.ui.diagnostics.DiagnosticsScreen
import ru.piluli.app.ui.diagnostics.DiagnosticsViewModel
import ru.piluli.app.ui.settings.SettingsRow

internal val diagnosticsFactory = viewModelFactory {
    initializer {
        val app = checkNotNull(this[APPLICATION_KEY] as? PiluliApplication)
        DiagnosticsViewModel(
            application = app,
            diagnosticsRepository = app.container.diagnosticsRepository,
            reminderScheduler = app.container.reminderScheduler,
            notificationHelper = app.container.notificationHelper,
        )
    }
}

@Composable
internal fun DeveloperSettings(nav: NavHostController) {
    SettingsRow(
        icon = Icons.Rounded.BugReport,
        title = stringResource(R.string.settings_diagnostics),
        subtitle = stringResource(R.string.settings_diagnostics_desc),
        onClick = { nav.navigate("diagnostics") { launchSingleTop = true } },
    )
}

internal fun NavGraphBuilder.developerRoute(nav: NavHostController) {
    composable("diagnostics") { DiagnosticsScreen(onBack = { nav.popBackStack() }) }
}
