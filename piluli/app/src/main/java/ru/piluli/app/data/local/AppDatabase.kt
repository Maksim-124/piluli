package ru.piluli.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        IntakeEntity::class,
        IntakeSkipEntity::class,
        CourseEntity::class,
        CourseIntakeEntity::class,
        CourseSkipEntity::class,
        TaskEntity::class,
        DiagnosticEventEntity::class,
    ],
    version = 4,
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { instance = it }
            }
    }
}
