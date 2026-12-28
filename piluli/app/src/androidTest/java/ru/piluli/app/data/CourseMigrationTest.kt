package ru.piluli.app.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import ru.piluli.app.data.local.AppDatabase
import ru.piluli.app.domain.CourseDayCalculator

@RunWith(AndroidJUnit4::class)
class CourseMigrationTest {
    @Test fun fromFive() = verify(5)
    @Test fun fromSix() = verify(6)

    private fun verify(version: Int) = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val resource = "ru.piluli.app.data.local.AppDatabase/$version.json"
        val schema = instrumentation.context.assets.open(resource).bufferedReader().use { it.readText() }
        val tables = JSONObject(schema).getJSONObject("database").getJSONArray("entities")
        val name = "migration-${UUID.randomUUID()}.db"
        val today = LocalDate.now()
        val start = today.toEpochDay() - 3
        try {
            context.openOrCreateDatabase(name, 0, null).use { db ->
                for (i in 0 until tables.length()) {
                    val table = tables.getJSONObject(i)
                    val tableName = table.getString("tableName")
                    fun expand(sql: String) = sql.replace("\${TABLE_NAME}", tableName)
                    db.execSQL(expand(table.getString("createSql")))
                    val indices = table.optJSONArray("indices") ?: continue
                    for (n in 0 until indices.length()) {
                        db.execSQL(expand(indices.getJSONObject(n).getString("createSql")))
                    }
                }
                db.version = version
                val creation = if (version == 6) "${today.toEpochDay()}," else ""
                db.execSQL("INSERT INTO course VALUES(1,'QA',$start,$creation 7,0,'DAILY',0,2,0,1,'09:00','X','SAGE',1,1,1,NULL,0)")
                db.execSQL("INSERT INTO course_intake VALUES(1,$start,0,123,1)")
                db.execSQL("INSERT INTO course_skip VALUES(1,${start + 1},0,456)")
                db.execSQL("INSERT INTO diagnostic_event VALUES(1,0,'TAKEN','private QA name')")
            }
            val database = Room.databaseBuilder(context, AppDatabase::class.java, name)
                .addMigrations(AppDatabase.MIGRATION_5_6, AppDatabase.MIGRATION_6_7).build()
            try {
                val repo = CourseRepository(database.courseDao())
                val course = repo.archivedCourses.first().single()
                assertNull(course.previousTaken)
                val history = repo.history.first()
                assertEquals(123L, history.intakes.single().takenAtMillis)
                assertTrue(history.isSkipped(1, start + 1, 0))
                assertTrue(CourseDayCalculator.doseTaken(course, today.minusDays(1), 0, history))
                assertFalse(database.diagnosticEventDao().observeRecent().first().single().message.contains("private"))
                // Exercise rollback of the first write if the second write fails.
                database.openHelper.writableDatabase.execSQL(
                    "CREATE TRIGGER reject_test BEFORE INSERT ON course_intake BEGIN SELECT RAISE(ABORT,'test'); END",
                )
                assertTrue(runCatching { repo.markDose(course, today.minusDays(2), 0) }.isFailure)
                assertTrue(repo.history.first().isSkipped(1, start + 1, 0))
            } finally {
                database.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
