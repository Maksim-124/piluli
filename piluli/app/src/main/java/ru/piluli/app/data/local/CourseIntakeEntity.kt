package ru.piluli.app.data.local

import androidx.room.Entity
import ru.piluli.app.domain.CourseIntake
import ru.piluli.app.domain.CourseSkip

@Entity(
    tableName = "course_intake",
    primaryKeys = ["courseId", "epochDay", "doseIndex"],
)
data class CourseIntakeEntity(
    val courseId: Long,
    val epochDay: Long,
    val doseIndex: Int,
    val takenAtMillis: Long,
    val retroactive: Boolean,
)

@Entity(
    tableName = "course_skip",
    primaryKeys = ["courseId", "epochDay", "doseIndex"],
)
data class CourseSkipEntity(
    val courseId: Long,
    val epochDay: Long,
    val doseIndex: Int,
    val skippedAtMillis: Long,
)

fun CourseIntakeEntity.toDomain(): CourseIntake = CourseIntake(
    courseId = courseId,
    epochDay = epochDay,
    doseIndex = doseIndex,
    takenAtMillis = takenAtMillis,
    retroactive = retroactive,
)

fun CourseSkipEntity.toDomain(): CourseSkip = CourseSkip(
    courseId = courseId,
    epochDay = epochDay,
    doseIndex = doseIndex,
)
