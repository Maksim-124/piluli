package ru.piluli.app.notifications

import android.Manifest
import androidx.core.content.edit
import androidx.core.net.toUri
import android.app.AppOpsManager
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
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ru.piluli.app.MainActivity
import ru.piluli.app.ReminderAlarmActivity
import ru.piluli.app.domain.TaskReminder
import ru.piluli.app.util.formatDayMonth
import ru.piluli.app.util.formatTime
import ru.piluli.app.R

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "pill_reminder_alarm_v2"
        const val TASK_CHANNEL_ID = "task_reminder_alarm_v2"
        private const val LEGACY_CHANNEL_ID = "pill_reminder_v1"
        private const val LEGACY_TASK_CHANNEL_ID = "task_reminder_v1"
        const val REMINDER_NOTIFICATION_ID = 1001
        const val TEST_NOTIFICATION_ID = 1002

        const val ACTION_OPEN_TODAY = "ru.piluli.app.OPEN_TODAY"
        const val ACTION_MARK_TAKEN = "ru.piluli.app.MARK_TAKEN"
        const val ACTION_SNOOZE = "ru.piluli.app.SNOOZE"
        const val ACTION_DISMISS = "ru.piluli.app.DISMISS"
        const val ACTION_COURSE_TAKEN = "ru.piluli.app.COURSE_TAKEN"
        const val ACTION_COURSE_SNOOZE = "ru.piluli.app.COURSE_SNOOZE"
        // Оставлено для уведомлений, созданных до обновления приложения.
        const val ACTION_TASK_DONE = "ru.piluli.app.TASK_DONE"
        const val ACTION_TASK_DISMISS = "ru.piluli.app.TASK_DISMISS"
        const val ACTION_TASK_SNOOZE = "ru.piluli.app.TASK_SNOOZE"

        const val EXTRA_TARGET_EPOCH_DAY = "target_epoch_day"
        const val EXTRA_REPEAT_INDEX = "repeat_index"
        const val EXTRA_IS_TEST = "is_test"
        const val EXTRA_COURSE_ID = "course_id"
        const val EXTRA_DOSE_INDEX = "dose_index"
        const val EXTRA_TASK_ID = "task_id"
        const val EXTRA_TASK_REMINDER_ID = "task_reminder_id"
        const val EXTRA_ALARM_TITLE = "alarm_title"
        const val EXTRA_ALARM_TEXT = "alarm_text"
        const val ACTION_FULL_SCREEN_REMINDER = "ru.piluli.app.FULL_SCREEN_REMINDER"

        private const val REQUEST_OPEN = 100
        private const val REQUEST_TAKEN = 101
        private const val REQUEST_SNOOZE = 102
        private const val REQUEST_DISMISS = 103
    }

    private val notificationManager = NotificationManagerCompat.from(context)
    private val androidNotificationManager = context.getSystemService(NotificationManager::class.java)

    private fun alarmSoundUri(): android.net.Uri =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: Settings.System.DEFAULT_ALARM_ALERT_URI

    private fun alarmAudioAttributes(): AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    fun createTaskChannel() {
        androidNotificationManager.deleteNotificationChannel(LEGACY_TASK_CHANNEL_ID)
        val channel = NotificationChannel(
            TASK_CHANNEL_ID,
            context.getString(R.string.notif_task_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notif_task_channel_description)
            enableVibration(true)
            setShowBadge(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(alarmSoundUri(), alarmAudioAttributes())
        }
        androidNotificationManager.createNotificationChannel(channel)
    }

    fun createChannel() {
        androidNotificationManager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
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
            setSound(alarmSoundUri(), alarmAudioAttributes())
        }
        androidNotificationManager.createNotificationChannel(channel)
    }

    fun courseChannelId(courseId: Long): String = "pill_reminder_course_alarm_$courseId"

    fun createCourseChannel(course: ru.piluli.app.domain.Course) {
        androidNotificationManager.deleteNotificationChannel("pill_reminder_course_${course.id}")
        val channel = NotificationChannel(
            courseChannelId(course.id),
            context.getString(R.string.notif_course_channel_name, course.id.toString()),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(
                R.string.notif_course_channel_description,
                course.id.toString(),
            )
            enableVibration(true)
            setShowBadge(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(alarmSoundUri(), alarmAudioAttributes())
        }
        androidNotificationManager.createNotificationChannel(channel)
    }

    fun deleteCourseChannel(courseId: Long) {
        androidNotificationManager.deleteNotificationChannel(courseChannelId(courseId))
    }

    private val privacy = context.getSharedPreferences("notification_privacy", Context.MODE_PRIVATE)
    var hideDetails: Boolean
        get() = privacy.getBoolean("hideDetails", false)
        set(value) { privacy.edit { putBoolean("hideDetails", value) } }

    fun blocked(channel: String) = context.getSystemService(NotificationManager::class.java)
        .getNotificationChannel(channel)?.importance == NotificationManager.IMPORTANCE_NONE

    fun backgroundRestricted(): Boolean = Build.VERSION.SDK_INT >= 28 &&
        context.getSystemService(android.app.ActivityManager::class.java).isBackgroundRestricted

    fun canScheduleExactAlarms(): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        val alarms = context.getSystemService(android.app.AlarmManager::class.java)
        return runCatching { alarms.canScheduleExactAlarms() }.getOrDefault(false)
    }

    fun canUseFullScreenIntent(): Boolean {
        if (Build.VERSION.SDK_INT < 29) return true
        if (Build.VERSION.SDK_INT >= 34) {
            return runCatching {
                context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
            }.getOrDefault(true)
        }
        return runCatching {
            val appOps = context.getSystemService(AppOpsManager::class.java)
            appOps.checkOpNoThrow(
                "android:use_full_screen_intent",
                Process.myUid(),
                context.packageName,
            ) != AppOpsManager.MODE_ERRORED
        }.getOrDefault(true)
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
        if (!canPostNotifications() || blocked(CHANNEL_ID)) return false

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
            category = NotificationCompat.CATEGORY_ALARM,
            fullScreen = true,
            requestCode = TEST_NOTIFICATION_ID,
        ).addAction(
            R.drawable.ic_action_check,
            context.getString(R.string.notif_test_action),
            dismissPendingIntent,
        )

        cancelTest()
        return notify(TEST_NOTIFICATION_ID, builder.build())
    }

    fun showCourseReminder(
        course: ru.piluli.app.domain.Course,
        doseIndex: Int,
        targetEpochDay: Long,
        repeatIndex: Int,
    ): Boolean {
        if (!canPostNotifications()) return false
        createCourseChannel(course)
        if (blocked(courseChannelId(course.id))) return false
        val notificationId = courseNotificationId(course.id, doseIndex)
        val slotTime = course.doseTimes.getOrNull(doseIndex)?.toSecondOfDay() ?: return false
        val takenIntent = Intent(context, CourseActionReceiver::class.java).apply {
            action = ACTION_COURSE_TAKEN
            putExtra(EXTRA_COURSE_ID, course.id)
            putExtra(EXTRA_DOSE_INDEX, doseIndex)
            putExtra(EXTRA_TARGET_EPOCH_DAY, targetEpochDay)
            putExtra("slotTime", slotTime)
            data = "piluli://dose/$targetEpochDay/$slotTime".toUri()
        }
        val takenPendingIntent = PendingIntent.getBroadcast(
            context,
            300_000 + notificationId,
            takenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val snoozeIntent = Intent(context, CourseActionReceiver::class.java).apply {
            action = ACTION_COURSE_SNOOZE
            putExtra(EXTRA_COURSE_ID, course.id)
            putExtra(EXTRA_DOSE_INDEX, doseIndex)
            putExtra(EXTRA_TARGET_EPOCH_DAY, targetEpochDay)
            putExtra("slotTime", slotTime)
            data = "piluli://dose/$targetEpochDay/$slotTime".toUri()
            putExtra(EXTRA_REPEAT_INDEX, repeatIndex)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            400_000 + notificationId,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = if (repeatIndex == 0) {
            context.getString(R.string.notif_title)
        } else {
            context.getString(R.string.notif_repeat_title)
        }
        val text = if (course.doseLabel.isBlank()) course.name else context.getString(
            R.string.notif_course_body,
            course.name,
            course.doseLabel,
        )
        // Never allow an unidentified dose to be marked from a generic notification.
        val redacted = redactNow()
        val builder = baseBuilder(
            title = title,
            text = text,
            channelId = courseChannelId(course.id),
            locked = redacted,
            category = NotificationCompat.CATEGORY_ALARM,
            fullScreen = true,
            requestCode = notificationId,
            fullScreenExtras = if (redacted) {
                null
            } else {
                Bundle().apply {
                    putLong(EXTRA_COURSE_ID, course.id)
                    putInt(EXTRA_DOSE_INDEX, doseIndex)
                    putLong(EXTRA_TARGET_EPOCH_DAY, targetEpochDay)
                    putInt(EXTRA_REPEAT_INDEX, repeatIndex)
                }
            },
        )
        if (!redacted) {
            builder.addAction(
                R.drawable.ic_action_check,
                context.getString(R.string.notif_action_taken),
                takenPendingIntent,
            )
        }
        builder.addAction(
            R.drawable.ic_action_snooze,
            context.getString(R.string.notif_action_snooze),
            snoozePendingIntent,
        )
        return notify(notificationId, builder.build())
    }

    fun showTaskReminder(
        task: ru.piluli.app.domain.Task,
        reminder: TaskReminder,
    ): Boolean {
        if (!canPostNotifications() || blocked(TASK_CHANNEL_ID)) return false
        val notificationId = taskNotificationId(reminder.id)
        val closeIntent = Intent(context, TaskActionReceiver::class.java).apply {
            action = ACTION_TASK_DISMISS
            putExtra(EXTRA_TASK_ID, task.id)
            putExtra(EXTRA_TASK_REMINDER_ID, reminder.id)
        }
        val closePendingIntent = PendingIntent.getBroadcast(
            context,
            500_000 + notificationId,
            closeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val snoozeIntent = Intent(context, TaskActionReceiver::class.java).apply {
            action = ACTION_TASK_SNOOZE
            putExtra(EXTRA_TASK_ID, task.id)
            putExtra(EXTRA_TASK_REMINDER_ID, reminder.id)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            600_000 + notificationId,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = buildString {
            append(task.date.formatDayMonth())
            task.time?.let {
                append(", ")
                append(it.formatTime())
            } ?: append(" · весь день")
            if (task.description.isNotBlank()) {
                append(" · ")
                append(task.description)
            }
        }
        val builder = baseBuilder(task.title, text, TASK_CHANNEL_ID)
            .setSubText("Задача")
            .addAction(
                R.drawable.ic_action_close,
                context.getString(R.string.notif_task_action_close),
                closePendingIntent,
            )
            .addAction(
                R.drawable.ic_action_snooze,
                taskSnoozeLabel(),
                snoozePendingIntent,
            )
        return notify(notificationId, builder.build())
    }

    fun cancelNotification(id: Int) {
        notificationManager.cancel(id)
    }

    fun courseNotificationId(courseId: Long, doseIndex: Int): Int =
        100_000 + courseId.toInt() * 10 + doseIndex

    fun taskNotificationId(reminderId: Long): Int =
        300_000 + (reminderId % 100_000L).toInt()

    private fun taskSnoozeLabel(): String =
        context.getString(R.string.notif_task_action_later)

    fun cancelReminder() {
        notificationManager.cancel(REMINDER_NOTIFICATION_ID)
    }

    fun cancelTest() {
        notificationManager.cancel(TEST_NOTIFICATION_ID)
    }

    private fun redactNow(): Boolean =
        hideDetails && context.getSystemService(android.app.KeyguardManager::class.java).isKeyguardLocked

    private fun baseBuilder(
        title: String,
        text: String,
        channelId: String = CHANNEL_ID,
        locked: Boolean = redactNow(),
        category: String = NotificationCompat.CATEGORY_REMINDER,
        fullScreen: Boolean = false,
        requestCode: Int = 0,
        fullScreenExtras: Bundle? = null,
    ): NotificationCompat.Builder {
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

        val privateMode = hideDetails
        val publicTitle = context.getString(if (channelId == TASK_CHANNEL_ID) R.string.settings_reminder else R.string.notif_title)
        val publicText = context.getString(R.string.privacy_open)
        val body = if (locked) publicText else text
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (locked) publicTitle else title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(category)
            .setVisibility(if (privateMode) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC)
            .setPublicVersion(
                NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle(publicTitle)
                    .setContentText(publicText)
                    .setContentIntent(contentPendingIntent)
                    .setAutoCancel(true)
                    .build(),
            )
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setShowWhen(false)
            .setColor(ContextCompat.getColor(context, R.color.burgundy))
        if (fullScreen) {
            val alarmIntent = Intent(context, ReminderAlarmActivity::class.java).apply {
                action = ACTION_FULL_SCREEN_REMINDER
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(
                    EXTRA_ALARM_TITLE,
                    if (locked) context.getString(R.string.reminder_alarm_default_title) else title,
                )
                putExtra(
                    EXTRA_ALARM_TEXT,
                    if (locked) context.getString(R.string.reminder_alarm_default_text) else text,
                )
                if (!locked && fullScreenExtras != null) {
                    putExtras(fullScreenExtras)
                }
            }
            val fullScreenPendingIntent = PendingIntent.getActivity(
                context,
                700_000 + requestCode,
                alarmIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.setFullScreenIntent(fullScreenPendingIntent, true)
        }
        return builder
    }

    private fun notify(id: Int, notification: Notification): Boolean = try {
        notificationManager.notify(id, notification)
        true
    } catch (_: SecurityException) {
        false
    }
}
