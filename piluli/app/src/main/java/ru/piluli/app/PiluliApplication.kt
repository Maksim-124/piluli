package ru.piluli.app

import android.app.Application
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import ru.piluli.app.data.CourseRepository
import ru.piluli.app.data.DiagnosticLogger
import ru.piluli.app.data.DiagnosticsRepository
import ru.piluli.app.data.IntakeRepository
import ru.piluli.app.data.LegacyCourseMigrator
import ru.piluli.app.data.SettingsRepository
import ru.piluli.app.data.TaskRepository
import ru.piluli.app.data.UpdateRepository
import ru.piluli.app.data.local.AppDatabase
import ru.piluli.app.domain.DiagnosticEventType
import ru.piluli.app.notifications.NotificationHelper
import ru.piluli.app.notifications.ReminderScheduler
import ru.piluli.app.notifications.ScheduleEngine

class PiluliApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notificationHelper.createChannel()
        container.notificationHelper.createTaskChannel()
        container.start()
    }
}

class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase = AppDatabase.get(appContext)
    val settingsRepository = SettingsRepository(appContext)
    val updateRepository = UpdateRepository()
    val courseRepository = CourseRepository(database.courseDao())
    val taskRepository = TaskRepository(database.taskDao())
    val intakeRepository = IntakeRepository(database.intakeDao())

    init {
        runBlocking(Dispatchers.IO) {
            LegacyCourseMigrator(
                settingsRepository = settingsRepository,
                intakeDao = database.intakeDao(),
                courseDao = database.courseDao(),
            ).migrateIfNeeded()
        }
    }
    val diagnosticsRepository = DiagnosticsRepository(database.diagnosticEventDao())
    val diagnosticLogger = DiagnosticLogger(diagnosticsRepository, appScope)
    val notificationHelper = NotificationHelper(appContext)
    val reminderScheduler = ReminderScheduler(
        context = appContext,
        settingsRepository = settingsRepository,
        intakeRepository = intakeRepository,
        diagnosticLogger = diagnosticLogger,
    )
    val scheduleEngine = ScheduleEngine(
        context = appContext,
        courseRepository = courseRepository,
        taskRepository = taskRepository,
        notificationHelper = notificationHelper,
        diagnosticLogger = diagnosticLogger,
    )

    fun start() {
        // Чистим будильники и уведомления старого однокурсового планировщика
        // (1.2.0), которые могли пережить обновление приложения.
        reminderScheduler.cancelAll()
        notificationHelper.cancelReminder()
        notificationHelper.cancelTest()
        diagnosticLogger.log(
            DiagnosticEventType.APP_START,
            "Приложение запущено; старые будильники 1.2.0 очищены",
        )
        appScope.launch {
            scheduleEngine.rescheduleAll()
        }
    }
}
