package ru.piluli.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Transaction
    @Query("SELECT * FROM task WHERE archived = 0 ORDER BY dateEpochDay ASC, timeMinutes IS NULL, timeMinutes ASC, id ASC")
    fun observeActive(): Flow<List<TaskWithReminders>>

    @Transaction
    @Query("SELECT * FROM task WHERE archived = 1 ORDER BY completedAtMillis DESC, id DESC")
    fun observeArchived(): Flow<List<TaskWithReminders>>

    @Transaction
    @Query("SELECT * FROM task WHERE id = :id LIMIT 1")
    suspend fun get(id: Long): TaskWithReminders?

    @Transaction
    @Query("SELECT * FROM task WHERE archived = 0")
    suspend fun getActive(): List<TaskWithReminders>

    @Insert
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Query("DELETE FROM task WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM task_reminder WHERE taskId = :taskId")
    suspend fun deleteReminders(taskId: Long)

    @Insert
    suspend fun insertReminders(reminders: List<TaskReminderEntity>)

    @Transaction
    suspend fun saveWithReminders(
        task: TaskEntity,
        reminders: List<TaskReminderEntity>,
    ): Long {
        val taskId = if (task.id == 0L) {
            insert(task)
        } else {
            update(task)
            task.id
        }
        deleteReminders(taskId)
        if (reminders.isNotEmpty()) {
            insertReminders(reminders.map { it.copy(taskId = taskId) })
        }
        return taskId
    }
}
