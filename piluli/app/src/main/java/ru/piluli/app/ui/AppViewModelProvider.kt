package ru.piluli.app.ui

import android.app.AlarmManager
import android.os.PowerManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ru.piluli.app.PiluliApplication
import ru.piluli.app.ui.appearance.AppearanceViewModel
import ru.piluli.app.ui.calendar2.CalendarV2ViewModel
import ru.piluli.app.ui.courses.CoursesViewModel
import ru.piluli.app.ui.tasks.TasksViewModel
import ru.piluli.app.ui.archive.ArchiveViewModel
import ru.piluli.app.ui.settings.SettingsViewModel

object AppViewModelProvider {

    val Factory = viewModelFactory {
        initializer {
            val app = piluliApplication()
            CoursesViewModel(
                courseRepository = app.container.courseRepository,
                scheduleEngine = app.container.scheduleEngine,
                settingsRepository = app.container.settingsRepository,
            )
        }
        initializer {
            val app = piluliApplication()
            TasksViewModel(
                taskRepository = app.container.taskRepository,
                scheduleEngine = app.container.scheduleEngine,
            )
        }
        initializer {
            val app = piluliApplication()
            CalendarV2ViewModel(
                courseRepository = app.container.courseRepository,
                taskRepository = app.container.taskRepository,
                scheduleEngine = app.container.scheduleEngine,
            )
        }
        initializer {
            val app = piluliApplication()
            ArchiveViewModel(
                courseRepository = app.container.courseRepository,
                taskRepository = app.container.taskRepository,
                scheduleEngine = app.container.scheduleEngine,
                notificationHelper = app.container.notificationHelper,
            )
        }
        initializer {
            val app = piluliApplication()
            SettingsViewModel(
                settingsRepository = app.container.settingsRepository,
                courseRepository = app.container.courseRepository,
                reminderScheduler = app.container.reminderScheduler,
                scheduleEngine = app.container.scheduleEngine,
                notificationHelper = app.container.notificationHelper,
                alarmManager = app.getSystemService(AlarmManager::class.java),
                powerManager = app.getSystemService(PowerManager::class.java),
                packageName = app.packageName,
            )
        }
        initializer {
            val app = piluliApplication()
            AppearanceViewModel(
                settingsRepository = app.container.settingsRepository,
            )
        }
    }
}

private fun CreationExtras.piluliApplication(): PiluliApplication =
    checkNotNull(this[APPLICATION_KEY] as? PiluliApplication) {
        "Application is not PiluliApplication"
    }
