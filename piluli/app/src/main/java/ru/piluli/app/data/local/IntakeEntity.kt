package ru.piluli.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import ru.piluli.app.domain.Intake

@Entity(tableName = "intake")
data class IntakeEntity(
    @PrimaryKey val epochDay: Long,
    val takenAtMillis: Long,
    val retroactive: Boolean,
)

fun IntakeEntity.toDomain(): Intake = Intake(
    epochDay = epochDay,
    takenAtMillis = takenAtMillis,
    retroactive = retroactive,
)
