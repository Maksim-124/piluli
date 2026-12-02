package ru.piluli.app

import android.app.Application
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import ru.piluli.app.data.IntakeRepository
import ru.piluli.app.data.SettingsRepository
import ru.piluli.app.data.local.AppDatabase
import ru.piluli.app.notifications.NotificationHelper
import ru.piluli.app.notifications.ReminderScheduler

class PiluliApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notificationHelper.createChannel()
        container.start()
    }
}

class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase = AppDatabase.get(appContext)
    val settingsRepository = SettingsRepository(appContext)
    val intakeRepository = IntakeRepository(database.intakeDao())
    val notificationHelper = NotificationHelper(appContext)
    val reminderScheduler = ReminderScheduler(
        context = appContext,
        settingsRepository = settingsRepository,
        intakeRepository = intakeRepository,
    )

    fun start() {
        appScope.launch {
            reminderScheduler.scheduleNext()
        }
    }
}
