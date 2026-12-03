package ru.piluli.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DiagnosticEventDao {

    @Query("SELECT * FROM diagnostic_event ORDER BY timestampMillis DESC, id DESC LIMIT 80")
    fun observeRecent(): Flow<List<DiagnosticEventEntity>>

    @Insert
    suspend fun insert(entity: DiagnosticEventEntity)

    @Query(
        "DELETE FROM diagnostic_event WHERE id NOT IN (" +
            "SELECT id FROM diagnostic_event ORDER BY timestampMillis DESC, id DESC LIMIT 80" +
            ")",
    )
    suspend fun trim()

    @Query("DELETE FROM diagnostic_event")
    suspend fun clear()
}
