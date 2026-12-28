package ru.piluli.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.DayOfWeek
import java.time.LocalTime
import ru.piluli.app.domain.Course
import ru.piluli.app.domain.CourseScheduleType
import ru.piluli.app.domain.EventColor

@Entity(tableName = "course")
data class CourseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val startEpochDay: Long,
    @ColumnInfo(defaultValue = "0") val createdEpochDay: Long,
    val durationDays: Int,
    val indefinite: Boolean,
    val scheduleType: String,
    val weekdaysMask: Int,
    val intervalDays: Int,
    val restDays: Int,
    val dosesPerDay: Int,
    val doseTimes: String,
    val doseLabel: String,
    val colorKey: String,
    val remindersEnabled: Boolean,
    val repeatsEnabled: Boolean,
    val archived: Boolean,
    val finishedEpochDay: Long?,
    val createdAtMillis: Long,
)

fun CourseEntity.toDomain(): Course = Course(
    id = id,
    name = name,
    startEpochDay = startEpochDay,
    createdEpochDay = createdEpochDay,
    durationDays = durationDays,
    indefinite = indefinite,
    scheduleType = runCatching { CourseScheduleType.valueOf(scheduleType) }
        .getOrDefault(CourseScheduleType.DAILY),
    weekdays = maskToWeekdays(weekdaysMask),
    intervalDays = intervalDays,
    restDays = restDays,
    dosesPerDay = dosesPerDay,
    doseTimes = parseTimes(doseTimes),
    doseLabel = doseLabel,
    color = EventColor.fromKey(colorKey),
    remindersEnabled = remindersEnabled,
    repeatsEnabled = repeatsEnabled,
    archived = archived,
    finishedEpochDay = finishedEpochDay,
    createdAtMillis = createdAtMillis,
)

fun Course.toEntity(): CourseEntity = CourseEntity(
    id = id,
    name = name,
    startEpochDay = startEpochDay,
    createdEpochDay = createdEpochDay,
    durationDays = durationDays,
    indefinite = indefinite,
    scheduleType = scheduleType.name,
    weekdaysMask = weekdaysToMask(weekdays),
    intervalDays = intervalDays,
    restDays = restDays,
    dosesPerDay = dosesPerDay,
    doseTimes = doseTimes.joinToString(",") { "%02d:%02d".format(it.hour, it.minute) },
    doseLabel = doseLabel,
    colorKey = color.name,
    remindersEnabled = remindersEnabled,
    repeatsEnabled = repeatsEnabled,
    archived = archived,
    finishedEpochDay = finishedEpochDay,
    createdAtMillis = createdAtMillis,
)

private fun maskToWeekdays(mask: Int): Set<DayOfWeek> =
    DayOfWeek.entries.filter { mask and (1 shl (it.value - 1)) != 0 }.toSet()

private fun weekdaysToMask(days: Set<DayOfWeek>): Int =
    days.fold(0) { mask, day -> mask or (1 shl (day.value - 1)) }

private fun parseTimes(value: String): List<LocalTime> =
    value.split(',')
        .mapNotNull { part ->
            runCatching {
                val (hour, minute) = part.trim().split(':')
                LocalTime.of(hour.toInt(), minute.toInt())
            }.getOrNull()
        }
        .ifEmpty { listOf(LocalTime.of(21, 0)) }
