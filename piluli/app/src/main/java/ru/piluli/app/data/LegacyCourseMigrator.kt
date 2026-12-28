package ru.piluli.app.data

import java.time.LocalDate
import ru.piluli.app.data.local.CourseDao
import ru.piluli.app.data.local.CourseIntakeEntity
import ru.piluli.app.data.local.CourseSkipEntity
import ru.piluli.app.data.local.IntakeDao
import ru.piluli.app.domain.Course
import ru.piluli.app.domain.CourseScheduleType
import ru.piluli.app.domain.EventColor

class LegacyCourseMigrator(
    private val settingsRepository: SettingsRepository,
    private val intakeDao: IntakeDao,
    private val courseDao: CourseDao,
) {

    suspend fun migrateIfNeeded() {
        if (settingsRepository.isCoursesMigrated()) return

        val settings = settingsRepository.current()
        if (settings.onboardingCompleted && courseDao.count() == 0) {
            val legacyReminderTime = settingsRepository.legacyReminderTime()
            val courseId = courseDao.insert(
                ru.piluli.app.data.local.CourseEntity(
                    name = "Мой курс",
                    startEpochDay = settings.startEpochDay,
                    createdEpochDay = LocalDate.now().toEpochDay(),
                    durationDays = 28,
                    indefinite = false,
                    scheduleType = CourseScheduleType.DAILY.name,
                    weekdaysMask = 0,
                    intervalDays = 2,
                    restDays = 0,
                    dosesPerDay = 1,
                    doseTimes = "%02d:%02d".format(
                        legacyReminderTime.hour,
                        legacyReminderTime.minute,
                    ),
                    doseLabel = "1 таблетка",
                    colorKey = EventColor.TERRACOTTA.name,
                    remindersEnabled = true,
                    repeatsEnabled = settingsRepository.legacyRepeatsEnabled(),
                    archived = false,
                    finishedEpochDay = null,
                    createdAtMillis = System.currentTimeMillis(),
                ),
            )
            val intakes = intakeDao.getAll().map { intake ->
                CourseIntakeEntity(
                    courseId = courseId,
                    epochDay = intake.epochDay,
                    doseIndex = 0,
                    takenAtMillis = intake.takenAtMillis,
                    retroactive = intake.retroactive,
                )
            }
            if (intakes.isNotEmpty()) courseDao.upsertIntakes(intakes)
            val skips = intakeDao.getAllSkipped().map { skip ->
                CourseSkipEntity(
                    courseId = courseId,
                    epochDay = skip.epochDay,
                    doseIndex = 0,
                    skippedAtMillis = skip.skippedAtMillis,
                )
            }
            skips.forEach { courseDao.upsertSkip(it) }
        }
        settingsRepository.markCoursesMigrated()
    }
}
