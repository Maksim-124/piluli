package ru.piluli.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.TaskAlt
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.flow.Flow
import ru.piluli.app.R
import ru.piluli.app.ui.components.BotanicalBackground
import ru.piluli.app.ui.appearance.AppearanceScreen
import ru.piluli.app.ui.appearance.ThemeEditorScreen
import ru.piluli.app.ui.archive.ArchiveScreen
import ru.piluli.app.ui.calendar2.CalendarV2Screen
import ru.piluli.app.ui.courses.CourseEditScreen
import ru.piluli.app.ui.courses.CoursesScreen
import ru.piluli.app.ui.diagnostics.DiagnosticsScreen
import ru.piluli.app.ui.settings.SettingsScreen
import ru.piluli.app.ui.tasks.TaskEditScreen
import ru.piluli.app.ui.tasks.TasksScreen
import ru.piluli.app.ui.updates.UpdatesScreen

private const val ROUTE_COURSES = "courses"
private const val ROUTE_TASKS = "tasks"
private const val ROUTE_CALENDAR = "calendar"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_APPEARANCE = "appearance"
private const val ROUTE_DIAGNOSTICS = "diagnostics"
private const val ROUTE_UPDATES = "updates"
private const val ROUTE_ARCHIVE = "archive"
private const val ROUTE_THEME_EDITOR = "theme_editor/{themeId}"
private const val ROUTE_COURSE_EDIT = "course_edit/{courseId}"
private const val ROUTE_TASK_EDIT = "task_edit/{taskId}"

@Composable
fun PiluliApp(
    openTodayRequests: Flow<Unit>,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute == ROUTE_COURSES ||
        currentRoute == ROUTE_TASKS ||
        currentRoute == ROUTE_CALENDAR

    LaunchedEffect(openTodayRequests) {
        openTodayRequests.collect {
            navController.navigate(ROUTE_COURSES) {
                popUpTo(navController.graph.startDestinationId) { inclusive = false }
                launchSingleTop = true
            }
        }
    }

    BotanicalBackground(modifier = modifier) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
        bottomBar = {
            if (showBottomBar) {
                PiluliBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        if (currentRoute != route) {
                            navController.navigate(route) {
                                popUpTo(ROUTE_COURSES) { saveState = true }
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
            startDestination = ROUTE_COURSES,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(ROUTE_COURSES) {
                CoursesScreen(
                    onOpenSettings = { navController.navigate(ROUTE_SETTINGS) { launchSingleTop = true } },
                    onAddCourse = { navController.navigate("course_edit/-1") { launchSingleTop = true } },
                    onEditCourse = { id -> navController.navigate("course_edit/$id") { launchSingleTop = true } },
                )
            }
            composable(ROUTE_TASKS) {
                TasksScreen(
                    onAddTask = { navController.navigate("task_edit/-1") { launchSingleTop = true } },
                    onEditTask = { id -> navController.navigate("task_edit/$id") { launchSingleTop = true } },
                    onOpenArchive = { navController.navigate(ROUTE_ARCHIVE) { launchSingleTop = true } },
                )
            }
            composable(ROUTE_CALENDAR) {
                CalendarV2Screen(
                    onOpenTask = { id -> navController.navigate("task_edit/$id") { launchSingleTop = true } },
                )
            }
            composable(
                route = ROUTE_COURSE_EDIT,
                arguments = listOf(navArgument("courseId") { type = NavType.LongType }),
            ) { entry ->
                CourseEditScreen(
                    courseId = entry.arguments?.getLong("courseId") ?: -1L,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = ROUTE_TASK_EDIT,
                arguments = listOf(navArgument("taskId") { type = NavType.LongType }),
            ) { entry ->
                TaskEditScreen(
                    taskId = entry.arguments?.getLong("taskId") ?: -1L,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(ROUTE_SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAppearance = { navController.navigate(ROUTE_APPEARANCE) { launchSingleTop = true } },
                    onOpenDiagnostics = { navController.navigate(ROUTE_DIAGNOSTICS) { launchSingleTop = true } },
                    onOpenUpdates = { navController.navigate(ROUTE_UPDATES) { launchSingleTop = true } },
                    onOpenArchive = { navController.navigate(ROUTE_ARCHIVE) { launchSingleTop = true } },
                )
            }
            composable(ROUTE_APPEARANCE) {
                AppearanceScreen(
                    onBack = { navController.popBackStack() },
                    onCreateTheme = {
                        navController.navigate("theme_editor/new") { launchSingleTop = true }
                    },
                    onEditPreset = { theme ->
                        navController.navigate("theme_editor/preset_${theme.name}") {
                            launchSingleTop = true
                        }
                    },
                    onEditCustomTheme = { id ->
                        navController.navigate("theme_editor/$id") { launchSingleTop = true }
                    },
                )
            }
            composable(
                route = ROUTE_THEME_EDITOR,
                arguments = listOf(navArgument("themeId") { type = NavType.StringType }),
            ) { entry ->
                ThemeEditorScreen(
                    themeId = entry.arguments?.getString("themeId") ?: "new",
                    onBack = { navController.popBackStack() },
                )
            }
            composable(ROUTE_DIAGNOSTICS) {
                DiagnosticsScreen(onBack = { navController.popBackStack() })
            }
            composable(ROUTE_UPDATES) {
                UpdatesScreen(onBack = { navController.popBackStack() })
            }
            composable(ROUTE_ARCHIVE) {
                ArchiveScreen(onBack = { navController.popBackStack() })
            }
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
                selected = currentRoute == ROUTE_COURSES,
                onClick = { onNavigate(ROUTE_COURSES) },
                icon = { Icon(Icons.Rounded.Medication, contentDescription = null) },
                label = { Text(stringResource(R.string.nav2_courses)) },
                colors = piluliNavigationColors(),
            )
            NavigationBarItem(
                selected = currentRoute == ROUTE_TASKS,
                onClick = { onNavigate(ROUTE_TASKS) },
                icon = { Icon(Icons.Rounded.TaskAlt, contentDescription = null) },
                label = { Text(stringResource(R.string.nav2_tasks)) },
                colors = piluliNavigationColors(),
            )
            NavigationBarItem(
                selected = currentRoute == ROUTE_CALENDAR,
                onClick = { onNavigate(ROUTE_CALENDAR) },
                icon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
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
