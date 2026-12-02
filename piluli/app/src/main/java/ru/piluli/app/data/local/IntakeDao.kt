package ru.piluli.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface IntakeDao {

    @Query("SELECT * FROM intake ORDER BY epochDay ASC")
    fun observeAll(): Flow<List<IntakeEntity>>

    @Query("SELECT * FROM intake WHERE epochDay = :epochDay LIMIT 1")
    suspend fun get(epochDay: Long): IntakeEntity?

    @Query("SELECT * FROM intake WHERE epochDay = :epochDay LIMIT 1")
    fun observe(epochDay: Long): Flow<IntakeEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: IntakeEntity)

    @Query("DELETE FROM intake WHERE epochDay = :epochDay")
    suspend fun delete(epochDay: Long)

    @Query("DELETE FROM intake")
    suspend fun clear()
}
