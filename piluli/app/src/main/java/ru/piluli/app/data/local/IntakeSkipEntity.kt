package ru.piluli.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * День, который пользователь явно снял с учёта. Нужен, чтобы «по умолчанию
 * принятые» прошлые дни не становились снова принятыми после перезапуска.
 */
@Entity(tableName = "intake_skip")
data class IntakeSkipEntity(
    @PrimaryKey val epochDay: Long,
    val skippedAtMillis: Long,
)
