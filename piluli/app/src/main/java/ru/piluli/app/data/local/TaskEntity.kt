package ru.piluli.app.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import ru.piluli.app.domain.EventColor
import ru.piluli.app.domain.Task
import ru.piluli.app.domain.TaskReminder

@Entity(tableName = "task")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val dateEpochDay: Long,
    val timeMinutes: Int?,
    val colorKey: String,
    // Старые поля каскадных напоминаний. Оставлены для миграции 4→5;
    // приложение больше их не читает и не показывает.
    val reminderDaysBefore: Int?,
    val reminderHoursBefore: Int?,
    val reminderAtTime: Boolean,
    val completed: Boolean,
    val archived: Boolean,
    val createdAtMillis: Long,
    val completedAtMillis: Long?,
)

@Entity(
    tableName = "task_reminder",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("taskId")],
)
data class TaskReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val dateEpochDay: Long,
    val timeMinutes: Int,
)

data class TaskWithReminders(
    @Embedded val task: TaskEntity,
    @Relation(parentColumn = "id", entityColumn = "taskId")
    val reminders: List<TaskReminderEntity>,
)

fun TaskReminderEntity.toDomain(): TaskReminder = TaskReminder(
    id = id,
    dateEpochDay = dateEpochDay,
    timeMinutes = timeMinutes,
)

fun TaskReminder.toEntity(taskId: Long): TaskReminderEntity = TaskReminderEntity(
    id = if (id > 0) id else 0,
    taskId = taskId,
    dateEpochDay = dateEpochDay,
    timeMinutes = timeMinutes,
)

fun TaskEntity.toDomain(reminders: List<TaskReminderEntity> = emptyList()): Task = Task(
    id = id,
    title = title,
    description = description,
    dateEpochDay = dateEpochDay,
    timeMinutes = timeMinutes,
    color = EventColor.fromKey(colorKey),
    reminders = reminders
        .sortedWith(compareBy({ it.dateEpochDay }, { it.timeMinutes }))
        .map(TaskReminderEntity::toDomain),
    completed = completed,
    archived = archived,
    createdAtMillis = createdAtMillis,
    completedAtMillis = completedAtMillis,
)

fun Task.toEntity(): TaskEntity = TaskEntity(
    id = id,
    title = title,
    description = description,
    dateEpochDay = dateEpochDay,
    timeMinutes = timeMinutes,
    colorKey = color.name,
    reminderDaysBefore = null,
    reminderHoursBefore = null,
    reminderAtTime = false,
    completed = completed,
    archived = archived,
    createdAtMillis = createdAtMillis,
    completedAtMillis = completedAtMillis,
)
