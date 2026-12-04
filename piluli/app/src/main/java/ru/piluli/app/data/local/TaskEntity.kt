package ru.piluli.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import ru.piluli.app.domain.EventColor
import ru.piluli.app.domain.Task

@Entity(tableName = "task")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val dateEpochDay: Long,
    val timeMinutes: Int?,
    val colorKey: String,
    val reminderDaysBefore: Int?,
    val reminderHoursBefore: Int?,
    val reminderAtTime: Boolean,
    val completed: Boolean,
    val archived: Boolean,
    val createdAtMillis: Long,
    val completedAtMillis: Long?,
)

fun TaskEntity.toDomain(): Task = Task(
    id = id,
    title = title,
    description = description,
    dateEpochDay = dateEpochDay,
    timeMinutes = timeMinutes,
    color = EventColor.fromKey(colorKey),
    reminderDaysBefore = reminderDaysBefore,
    reminderHoursBefore = reminderHoursBefore,
    reminderAtTime = reminderAtTime,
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
    reminderDaysBefore = reminderDaysBefore,
    reminderHoursBefore = reminderHoursBefore,
    reminderAtTime = reminderAtTime,
    completed = completed,
    archived = archived,
    createdAtMillis = createdAtMillis,
    completedAtMillis = completedAtMillis,
)
