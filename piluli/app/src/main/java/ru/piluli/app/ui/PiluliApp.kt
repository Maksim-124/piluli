package ru.piluli.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.flow.Flow
import ru.piluli.app.R
import ru.piluli.app.ui.appearance.AppearanceScreen
import ru.piluli.app.ui.calendar.CalendarScreen
import ru.piluli.app.ui.diagnostics.DiagnosticsScreen
import ru.piluli.app.ui.settings.SettingsScreen
import ru.piluli.app.ui.today.TodayScreen
import ru.piluli.app.ui.updates.UpdatesScreen

private const val ROUTE_TODAY = "today"
private const val ROUTE_CALENDAR = "calendar"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_APPEARANCE = "appearance"
private const val ROUTE_DIAGNOSTICS = "diagnostics"
private const val ROUTE_UPDATES = "updates"

@Composable
fun PiluliApp(
    openTodayRequests: Flow<Unit>,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute == ROUTE_TODAY || currentRoute == ROUTE_CALENDAR

    LaunchedEffect(openTodayRequests) {
        openTodayRequests.collect {
            navController.navigate(ROUTE_TODAY) {
                popUpTo(navController.graph.startDestinationId) { inclusive = false }
                launchSingleTop = true
            }
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                PiluliBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        if (currentRoute != route) {
                            navController.navigate(route) {
                                popUpTo(ROUTE_TODAY) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_TODAY,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(ROUTE_TODAY) {
                TodayScreen(
                    onOpenSettings = {
                        navController.navigate(ROUTE_SETTINGS) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(ROUTE_CALENDAR) {
                CalendarScreen()
            }
            composable(ROUTE_SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAppearance = {
                        navController.navigate(ROUTE_APPEARANCE) {
                            launchSingleTop = true
                        }
                    },
                    onOpenDiagnostics = {
                        navController.navigate(ROUTE_DIAGNOSTICS) {
                            launchSingleTop = true
                        }
                    },
                    onOpenUpdates = {
                        navController.navigate(ROUTE_UPDATES) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(ROUTE_APPEARANCE) {
                AppearanceScreen(onBack = { navController.popBackStack() })
            }
            composable(ROUTE_DIAGNOSTICS) {
                DiagnosticsScreen(onBack = { navController.popBackStack() })
            }
            composable(ROUTE_UPDATES) {
                UpdatesScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

@Composable
private fun PiluliBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
        ) {
            NavigationBarItem(
                selected = currentRoute == ROUTE_TODAY,
                onClick = { onNavigate(ROUTE_TODAY) },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Today,
                        contentDescription = null,
                    )
                },
                label = { Text(stringResource(R.string.today_title)) },
                colors = piluliNavigationColors(),
            )
            NavigationBarItem(
                selected = currentRoute == ROUTE_CALENDAR,
                onClick = { onNavigate(ROUTE_CALENDAR) },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                    )
                },
                label = { Text(stringResource(R.string.calendar_title)) },
                colors = piluliNavigationColors(),
            )
        }
    }
}

@Composable
private fun piluliNavigationColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.primary,
    selectedTextColor = MaterialTheme.colorScheme.primary,
    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
)
