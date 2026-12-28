package ru.piluli.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "intake")
data class IntakeEntity(
    @PrimaryKey val epochDay: Long,
    val takenAtMillis: Long,
    val retroactive: Boolean,
)
