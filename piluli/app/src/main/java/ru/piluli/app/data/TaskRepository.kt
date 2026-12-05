package ru.piluli.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.piluli.app.data.local.TaskDao
import ru.piluli.app.data.local.TaskWithReminders
import ru.piluli.app.data.local.toDomain
import ru.piluli.app.data.local.toEntity
import ru.piluli.app.domain.Task

class TaskRepository(private val dao: TaskDao) {

    val tasks: Flow<List<Task>> = dao.observeActive().map { list ->
        list.map(TaskWithReminders::toDomain)
    }

    val archivedTasks: Flow<List<Task>> = dao.observeArchived().map { list ->
        list.map(TaskWithReminders::toDomain)
    }

    suspend fun get(id: Long): Task? = dao.get(id)?.toDomain()

    suspend fun create(task: Task): Long = save(task)

    suspend fun save(task: Task): Long = dao.saveWithReminders(
        task = task.toEntity(),
        reminders = task.reminders.map { it.copy(id = 0).toEntity(taskId = 0) },
    )

    suspend fun complete(task: Task) {
        val now = System.currentTimeMillis()
        dao.update(
            task.copy(
                completed = true,
                archived = true,
                completedAtMillis = now,
            ).toEntity(),
        )
    }

    suspend fun restore(task: Task) {
        dao.update(
            task.copy(
                completed = false,
                archived = false,
                completedAtMillis = null,
            ).toEntity(),
        )
    }

    suspend fun delete(taskId: Long) {
        dao.deleteReminders(taskId)
        dao.delete(taskId)
    }

    suspend fun activeTasksForScheduling(): List<Task> =
        dao.getActive().map(TaskWithReminders::toDomain)
}

private fun TaskWithReminders.toDomain(): Task = task.toDomain(reminders)
