package ru.piluli.app.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ru.piluli.app.MainActivity
import ru.piluli.app.R

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "pill_reminder_v1"
        const val REMINDER_NOTIFICATION_ID = 1001
        const val TEST_NOTIFICATION_ID = 1002

        const val ACTION_OPEN_TODAY = "ru.piluli.app.OPEN_TODAY"
        const val ACTION_MARK_TAKEN = "ru.piluli.app.MARK_TAKEN"
        const val ACTION_SNOOZE = "ru.piluli.app.SNOOZE"
        const val ACTION_DISMISS = "ru.piluli.app.DISMISS"

        const val EXTRA_TARGET_EPOCH_DAY = "target_epoch_day"
        const val EXTRA_REPEAT_INDEX = "repeat_index"
        const val EXTRA_IS_TEST = "is_test"

        private const val REQUEST_OPEN = 100
        private const val REQUEST_TAKEN = 101
        private const val REQUEST_SNOOZE = 102
        private const val REQUEST_DISMISS = 103
    }

    private val notificationManager = NotificationManagerCompat.from(context)

    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notif_channel_description)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 250, 150, 250)
            setShowBadge(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .build(),
            )
        }
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
    }

    fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return notificationManager.areNotificationsEnabled()
    }

    fun showReminder(
        targetEpochDay: Long,
        dayInCourse: Int,
        repeatIndex: Int,
    ): Boolean {
        if (!canPostNotifications()) return false

        val title = if (repeatIndex == 0) {
            context.getString(R.string.notif_title)
        } else {
            context.getString(R.string.notif_repeat_title)
        }
        val text = if (repeatIndex == 0) {
            context.getString(R.string.notif_body)
        } else {
            context.getString(R.string.notif_repeat_body)
        }

        val takenIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ACTION_MARK_TAKEN
            putExtra(EXTRA_TARGET_EPOCH_DAY, targetEpochDay)
            putExtra(EXTRA_REPEAT_INDEX, repeatIndex)
        }
        val takenPendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_TAKEN,
            takenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val snoozeIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_TARGET_EPOCH_DAY, targetEpochDay)
            putExtra(EXTRA_REPEAT_INDEX, repeatIndex)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_SNOOZE,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = baseBuilder(title, text)
            .setSubText(context.getString(R.string.notif_day, dayInCourse))
            .addAction(
                R.drawable.ic_action_check,
                context.getString(R.string.notif_action_taken),
                takenPendingIntent,
            )
            .addAction(
                R.drawable.ic_action_snooze,
                context.getString(R.string.notif_action_snooze),
                snoozePendingIntent,
            )

        return notify(REMINDER_NOTIFICATION_ID, builder.build())
    }

    fun showTest(): Boolean {
        if (!canPostNotifications()) return false

        val dismissIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ACTION_DISMISS
            putExtra(EXTRA_IS_TEST, true)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_DISMISS,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = baseBuilder(
            context.getString(R.string.notif_test_title),
            context.getString(R.string.notif_test_body),
        ).addAction(
            R.drawable.ic_action_check,
            context.getString(R.string.notif_test_action),
            dismissPendingIntent,
        )

        return notify(TEST_NOTIFICATION_ID, builder.build())
    }

    fun cancelReminder() {
        notificationManager.cancel(REMINDER_NOTIFICATION_ID)
    }

    fun cancelTest() {
        notificationManager.cancel(TEST_NOTIFICATION_ID)
    }

    private fun baseBuilder(title: String, text: String): NotificationCompat.Builder {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_TODAY
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_OPEN,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setShowWhen(false)
            .setColor(ContextCompat.getColor(context, R.color.sage))
    }

    private fun notify(id: Int, notification: Notification): Boolean = try {
        notificationManager.notify(id, notification)
        true
    } catch (_: SecurityException) {
        false
    }
}
