package ru.piluli.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Base64
import ru.piluli.app.domain.PriorSchedule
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
    val previousTaken: Boolean? = null,
    @ColumnInfo(defaultValue = "''") val priorSchedules: String = "",
)

fun CourseEntity.toDomain(): Course = Course(
    previousTaken = previousTaken,
    priorSchedules = decodeSchedules(priorSchedules),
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
    previousTaken = previousTaken,
    priorSchedules = encodeSchedules(priorSchedules),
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
    doseTimes = doseTimes.joinToString(",") { it.toString() },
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

// Ordered calendar boundaries. Encode the free-text label independently of separators.
private fun encodeSchedules(versions: List<PriorSchedule>) = versions.joinToString("\n") { v ->
    listOf(
        v.through, v.type.name, weekdaysToMask(v.weekdays), v.interval, v.rest,
        v.times.joinToString(","), v.end ?: "",
        Base64.getEncoder().encodeToString(v.label.toByteArray()),
    ).joinToString("|")
}

private fun decodeSchedules(raw: String) = raw.lineSequence().filter { it.isNotEmpty() }.map { row ->
    val v = row.split('|')
    PriorSchedule(
        through = v[0].toLong(), type = CourseScheduleType.valueOf(v[1]),
        weekdays = maskToWeekdays(v[2].toInt()), interval = v[3].toInt(), rest = v[4].toInt(),
        times = parseTimes(v[5]), end = v[6].toLongOrNull(),
        label = Base64.getDecoder().decode(v[7]).toString(Charsets.UTF_8),
    )
}.toList()
