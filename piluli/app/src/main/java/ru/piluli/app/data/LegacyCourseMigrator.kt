package ru.piluli.app.data

import java.time.LocalDate
import androidx.room.withTransaction
import ru.piluli.app.data.local.AppDatabase
import ru.piluli.app.data.local.CourseIntakeEntity
import ru.piluli.app.data.local.CourseSkipEntity
import ru.piluli.app.domain.CourseScheduleType
import ru.piluli.app.domain.EventColor

class LegacyCourseMigrator(
    private val settingsRepository: SettingsRepository,
    private val database: AppDatabase,
) {

    suspend fun migrateIfNeeded() {
        if (settingsRepository.isCoursesMigrated()) return

        val settings = settingsRepository.current()
        val courseDao = database.courseDao()
        val intakeDao = database.intakeDao()
        if (settings.onboardingCompleted && courseDao.count() == 0) {
            val legacyReminderTime = settingsRepository.legacyReminderTime()
            val repeats = settingsRepository.legacyRepeatsEnabled()
            database.withTransaction {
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
                        doseTimes = "%02d:%02d".format(java.util.Locale.ROOT,
                            legacyReminderTime.hour,
                            legacyReminderTime.minute,
                        ),
                        doseLabel = "1 таблетка",
                        colorKey = EventColor.TERRACOTTA.name,
                        remindersEnabled = true,
                        repeatsEnabled = repeats,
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
        }
        settingsRepository.markCoursesMigrated()
    }
}
