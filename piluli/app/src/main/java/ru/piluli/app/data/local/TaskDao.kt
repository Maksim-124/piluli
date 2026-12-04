package ru.piluli.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Query("SELECT * FROM task WHERE archived = 0 ORDER BY dateEpochDay ASC, timeMinutes IS NULL, timeMinutes ASC, id ASC")
    fun observeActive(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM task WHERE archived = 1 ORDER BY completedAtMillis DESC, id DESC")
    fun observeArchived(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM task WHERE id = :id LIMIT 1")
    suspend fun get(id: Long): TaskEntity?

    @Query("SELECT * FROM task WHERE archived = 0")
    suspend fun getActive(): List<TaskEntity>

    @Insert
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Query("DELETE FROM task WHERE id = :id")
    suspend fun delete(id: Long)
}
