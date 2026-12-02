package ru.piluli.app.data

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.piluli.app.data.local.IntakeDao
import ru.piluli.app.data.local.IntakeEntity
import ru.piluli.app.data.local.toDomain
import ru.piluli.app.domain.Intake

class IntakeRepository(private val dao: IntakeDao) {

    val intakes: Flow<List<Intake>> = dao.observeAll().map { entities ->
        entities.map(IntakeEntity::toDomain)
    }

    suspend fun isTaken(date: LocalDate): Boolean = dao.get(date.toEpochDay()) != null

    suspend fun markTaken(
        date: LocalDate,
        takenAtMillis: Long = System.currentTimeMillis(),
        today: LocalDate = LocalDate.now(),
    ) {
        dao.upsert(
            IntakeEntity(
                epochDay = date.toEpochDay(),
                takenAtMillis = takenAtMillis,
                retroactive = date != today,
            ),
        )
    }

    suspend fun undo(date: LocalDate) {
        dao.delete(date.toEpochDay())
    }

    suspend fun clear() {
        dao.clear()
    }
}
