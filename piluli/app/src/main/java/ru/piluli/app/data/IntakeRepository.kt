package ru.piluli.app.data

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import ru.piluli.app.data.local.IntakeDao
import ru.piluli.app.data.local.IntakeEntity
import ru.piluli.app.data.local.IntakeSkipEntity
import ru.piluli.app.data.local.toDomain
import ru.piluli.app.domain.Intake
import ru.piluli.app.domain.IntakeHistory

class IntakeRepository(private val dao: IntakeDao) {

    val intakes: Flow<List<Intake>> = dao.observeAll().map { entities ->
        entities.map(IntakeEntity::toDomain)
    }

    val skippedDays: Flow<Set<Long>> = dao.observeSkipped().map { entities ->
        entities.mapTo(mutableSetOf()) { it.epochDay }
    }

    val history: Flow<IntakeHistory> = combine(intakes, skippedDays) { intakes, skipped ->
        IntakeHistory(intakes = intakes, skippedDays = skipped)
    }

    suspend fun isTaken(date: LocalDate): Boolean = dao.get(date.toEpochDay()) != null

    suspend fun markTaken(
        date: LocalDate,
        takenAtMillis: Long = System.currentTimeMillis(),
        today: LocalDate = LocalDate.now(),
    ) {
        dao.deleteSkipped(date.toEpochDay())
        dao.upsert(
            IntakeEntity(
                epochDay = date.toEpochDay(),
                takenAtMillis = takenAtMillis,
                retroactive = date != today,
            ),
        )
    }

    suspend fun undo(date: LocalDate, today: LocalDate = LocalDate.now()) {
        val epochDay = date.toEpochDay()
        dao.delete(epochDay)
        if (date < today) {
            dao.upsertSkipped(
                IntakeSkipEntity(
                    epochDay = epochDay,
                    skippedAtMillis = System.currentTimeMillis(),
                ),
            )
        } else {
            dao.deleteSkipped(epochDay)
        }
    }

    /**
     * Сброс истории: удаляем отметки и исключения, а прошлые дни явно
     * помечаем пропусками, чтобы они не стали «принятыми по умолчанию».
     */
    suspend fun clear(start: LocalDate, today: LocalDate = LocalDate.now()) {
        dao.clear()
        dao.clearSkipped()
        if (today > start) {
            val now = System.currentTimeMillis()
            val skipped = buildList {
                var cursor = start
                while (cursor < today) {
                    add(IntakeSkipEntity(cursor.toEpochDay(), now))
                    cursor = cursor.plusDays(1)
                }
            }
            dao.upsertSkippedAll(skipped)
        }
    }
}
