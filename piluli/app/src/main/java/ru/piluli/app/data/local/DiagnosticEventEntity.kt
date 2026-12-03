package ru.piluli.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import ru.piluli.app.domain.DiagnosticEvent
import ru.piluli.app.domain.DiagnosticEventType

@Entity(tableName = "diagnostic_event")
data class DiagnosticEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val type: String,
    val message: String,
)

fun DiagnosticEventEntity.toDomain(): DiagnosticEvent = DiagnosticEvent(
    id = id,
    timestampMillis = timestampMillis,
    type = runCatching { DiagnosticEventType.valueOf(type) }
        .getOrDefault(DiagnosticEventType.OTHER),
    message = message,
)
