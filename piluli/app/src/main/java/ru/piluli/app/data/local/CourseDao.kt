package ru.piluli.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CourseDao {

    @Query("SELECT * FROM course WHERE archived = 0 ORDER BY startEpochDay ASC, id ASC")
    fun observeActive(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM course WHERE archived = 1 ORDER BY createdAtMillis DESC")
    fun observeArchived(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM course ORDER BY startEpochDay ASC, id ASC")
    fun observeAll(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM course ORDER BY startEpochDay ASC, id ASC")
    suspend fun getAllOnce(): List<CourseEntity>

    @Query("SELECT * FROM course WHERE id = :id LIMIT 1")
    suspend fun get(id: Long): CourseEntity?

    @Query("SELECT COUNT(*) FROM course")
    suspend fun count(): Int

    @Insert
    suspend fun insert(course: CourseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(courses: List<CourseEntity>)

    @Update
    suspend fun update(course: CourseEntity)

    @Query("DELETE FROM course WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM course_intake ORDER BY epochDay ASC")
    fun observeIntakes(): Flow<List<CourseIntakeEntity>>

    @Query("SELECT * FROM course_skip ORDER BY epochDay ASC")
    fun observeSkips(): Flow<List<CourseSkipEntity>>

    @Query("SELECT * FROM course_intake WHERE courseId = :courseId ORDER BY epochDay ASC")
    fun observeIntakes(courseId: Long): Flow<List<CourseIntakeEntity>>

    @Query("SELECT * FROM course_skip WHERE courseId = :courseId ORDER BY epochDay ASC")
    fun observeSkips(courseId: Long): Flow<List<CourseSkipEntity>>

    @Query("SELECT * FROM course_intake WHERE courseId = :courseId AND epochDay = :epochDay")
    suspend fun intakesForDay(courseId: Long, epochDay: Long): List<CourseIntakeEntity>

    @Query("SELECT * FROM course_skip WHERE courseId = :courseId AND epochDay = :epochDay")
    suspend fun skipsForDay(courseId: Long, epochDay: Long): List<CourseSkipEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIntake(intake: CourseIntakeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIntakes(intakes: List<CourseIntakeEntity>)

    @Query("DELETE FROM course_intake WHERE courseId = :courseId AND epochDay = :epochDay AND doseIndex = :doseIndex")
    suspend fun deleteIntake(courseId: Long, epochDay: Long, doseIndex: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkip(skip: CourseSkipEntity)

    @Query("DELETE FROM course_skip WHERE courseId = :courseId AND epochDay = :epochDay AND doseIndex = :doseIndex")
    suspend fun deleteSkip(courseId: Long, epochDay: Long, doseIndex: Int)

    @Query("SELECT COUNT(*) FROM course_intake WHERE courseId = :courseId")
    suspend fun intakeCount(courseId: Long): Int

    @Query("SELECT COUNT(*) FROM course_skip WHERE courseId = :courseId")
    suspend fun skipCount(courseId: Long): Int

    @Query("DELETE FROM course_intake WHERE courseId = :courseId")
    suspend fun deleteIntakes(courseId: Long)

    @Query("DELETE FROM course_skip WHERE courseId = :courseId")
    suspend fun deleteSkips(courseId: Long)
}
