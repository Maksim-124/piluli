package ru.piluli.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.LocalDate

@Database(
    entities = [
        IntakeEntity::class,
        IntakeSkipEntity::class,
        CourseEntity::class,
        CourseIntakeEntity::class,
        CourseSkipEntity::class,
        TaskEntity::class,
        TaskReminderEntity::class,
        DiagnosticEventEntity::class,
    ],
    version = 7,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun intakeDao(): IntakeDao

    abstract fun courseDao(): CourseDao

    abstract fun taskDao(): TaskDao

    abstract fun diagnosticEventDao(): DiagnosticEventDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        internal val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE course ADD COLUMN previousTaken INTEGER")
                database.execSQL("ALTER TABLE course ADD COLUMN priorSchedules TEXT NOT NULL DEFAULT ''")
                // Earlier free-text diagnostics could contain course names.
                database.execSQL("UPDATE diagnostic_event SET message = 'Событие предыдущей версии'")
            }
        }

        internal val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE `course` ADD COLUMN `createdEpochDay` INTEGER NOT NULL DEFAULT 0",
                )
                val todayEpochDay = LocalDate.now().toEpochDay()
                database.execSQL(
                    "UPDATE `course` SET `createdEpochDay` = $todayEpochDay",
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `task_reminder` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`taskId` INTEGER NOT NULL, " +
                        "`dateEpochDay` INTEGER NOT NULL, " +
                        "`timeMinutes` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`taskId`) REFERENCES `task`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)",
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_task_reminder_taskId` " +
                        "ON `task_reminder` (`taskId`)",
                )
                database.execSQL(
                    "INSERT INTO `task_reminder` (`taskId`, `dateEpochDay`, `timeMinutes`) " +
                        "SELECT `id`, `dateEpochDay`, `timeMinutes` FROM `task` " +
                        "WHERE `timeMinutes` IS NOT NULL AND `reminderAtTime` = 1",
                )
                database.execSQL(
                    "INSERT INTO `task_reminder` (`taskId`, `dateEpochDay`, `timeMinutes`) " +
                        "SELECT `id`, " +
                        "(`dateEpochDay` * 1440 + `timeMinutes` - `reminderHoursBefore` * 60) / 1440, " +
                        "(`dateEpochDay` * 1440 + `timeMinutes` - `reminderHoursBefore` * 60) % 1440 " +
                        "FROM `task` " +
                        "WHERE `timeMinutes` IS NOT NULL AND `reminderHoursBefore` IS NOT NULL",
                )
                database.execSQL(
                    "INSERT INTO `task_reminder` (`taskId`, `dateEpochDay`, `timeMinutes`) " +
                        "SELECT `id`, `dateEpochDay` - `reminderDaysBefore`, `timeMinutes` " +
                        "FROM `task` " +
                        "WHERE `timeMinutes` IS NOT NULL AND `reminderDaysBefore` IS NOT NULL",
                )
                database.execSQL(
                    "DELETE FROM `task_reminder` WHERE `id` NOT IN (" +
                        "SELECT MIN(`id`) FROM `task_reminder` " +
                        "GROUP BY `taskId`, `dateEpochDay`, `timeMinutes`)",
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `course` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`startEpochDay` INTEGER NOT NULL, " +
                        "`durationDays` INTEGER NOT NULL, " +
                        "`indefinite` INTEGER NOT NULL, " +
                        "`scheduleType` TEXT NOT NULL, " +
                        "`weekdaysMask` INTEGER NOT NULL, " +
                        "`intervalDays` INTEGER NOT NULL, " +
                        "`restDays` INTEGER NOT NULL, " +
                        "`dosesPerDay` INTEGER NOT NULL, " +
                        "`doseTimes` TEXT NOT NULL, " +
                        "`doseLabel` TEXT NOT NULL, " +
                        "`colorKey` TEXT NOT NULL, " +
                        "`remindersEnabled` INTEGER NOT NULL, " +
                        "`repeatsEnabled` INTEGER NOT NULL, " +
                        "`archived` INTEGER NOT NULL, " +
                        "`finishedEpochDay` INTEGER, " +
                        "`createdAtMillis` INTEGER NOT NULL)",
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `course_intake` (" +
                        "`courseId` INTEGER NOT NULL, " +
                        "`epochDay` INTEGER NOT NULL, " +
                        "`doseIndex` INTEGER NOT NULL, " +
                        "`takenAtMillis` INTEGER NOT NULL, " +
                        "`retroactive` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`courseId`, `epochDay`, `doseIndex`))",
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `course_skip` (" +
                        "`courseId` INTEGER NOT NULL, " +
                        "`epochDay` INTEGER NOT NULL, " +
                        "`doseIndex` INTEGER NOT NULL, " +
                        "`skippedAtMillis` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`courseId`, `epochDay`, `doseIndex`))",
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `task` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`description` TEXT NOT NULL, " +
                        "`dateEpochDay` INTEGER NOT NULL, " +
                        "`timeMinutes` INTEGER, " +
                        "`colorKey` TEXT NOT NULL, " +
                        "`reminderDaysBefore` INTEGER, " +
                        "`reminderHoursBefore` INTEGER, " +
                        "`reminderAtTime` INTEGER NOT NULL, " +
                        "`completed` INTEGER NOT NULL, " +
                        "`archived` INTEGER NOT NULL, " +
                        "`createdAtMillis` INTEGER NOT NULL, " +
                        "`completedAtMillis` INTEGER)",
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `intake_skip` (" +
                        "`epochDay` INTEGER NOT NULL, " +
                        "`skippedAtMillis` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`epochDay`))",
                )
            }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `diagnostic_event` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`timestampMillis` INTEGER NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`message` TEXT NOT NULL)",
                )
            }
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "piluli.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build()
                    .also { instance = it }
            }
    }
}
