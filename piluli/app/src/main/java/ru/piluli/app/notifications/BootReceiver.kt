package ru.piluli.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.piluli.app.PiluliApplication
import ru.piluli.app.domain.DiagnosticEventType

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult = goAsync()
        val app = context.applicationContext as PiluliApplication
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.container.diagnosticsRepository.log(
                    DiagnosticEventType.BOOT,
                    "Получен $action, перепланирую будильник",
                )
                app.container.scheduleEngine.rescheduleAll()
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
        ) + if (android.os.Build.VERSION.SDK_INT >= 31) {
            setOf(android.app.AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)
        } else emptySet()
    }
}
