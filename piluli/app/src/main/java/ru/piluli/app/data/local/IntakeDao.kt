package ru.piluli.app.data.local

import androidx.room.Dao
import androidx.room.Query

@Dao
interface IntakeDao {

    @Query("SELECT * FROM intake ORDER BY epochDay ASC")
    suspend fun getAll(): List<IntakeEntity>

    @Query("SELECT * FROM intake_skip ORDER BY epochDay ASC")
    suspend fun getAllSkipped(): List<IntakeSkipEntity>
}
