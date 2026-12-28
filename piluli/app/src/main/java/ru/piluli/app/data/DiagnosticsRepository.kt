package ru.piluli.app.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.piluli.app.data.local.DiagnosticEventDao
import ru.piluli.app.data.local.DiagnosticEventEntity
import ru.piluli.app.data.local.toDomain
import ru.piluli.app.domain.DiagnosticEvent
import ru.piluli.app.domain.DiagnosticEventType

class DiagnosticsRepository(private val dao: DiagnosticEventDao) {

    val events: Flow<List<DiagnosticEvent>> = dao.observeRecent().map { entities ->
        entities.map(DiagnosticEventEntity::toDomain)
    }

    suspend fun log(
        type: DiagnosticEventType,
        message: String,
        timestampMillis: Long = System.currentTimeMillis(),
    ) {
        if (!ru.piluli.app.BuildConfig.DEBUG) return
        dao.insert(
            DiagnosticEventEntity(
                timestampMillis = timestampMillis,
                type = type.name,
                message = message.take(500),
            ),
        )
        dao.trim()
    }

    suspend fun clear() {
        dao.clear()
    }
}

class DiagnosticLogger(
    private val repository: DiagnosticsRepository,
    private val scope: CoroutineScope,
) {
    fun log(type: DiagnosticEventType, message: String) {
        if (!ru.piluli.app.BuildConfig.DEBUG) return
        scope.launch {
            repository.log(type, message)
        }
    }
}
