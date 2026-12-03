package ru.piluli.app.data.local

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.piluli.app.domain.DiagnosticEventType

class DiagnosticEventEntityTest {

    @Test
    fun `maps known event type`() {
        val entity = DiagnosticEventEntity(
            id = 1,
            timestampMillis = 100,
            type = DiagnosticEventType.ALARM_FIRED.name,
            message = "fired",
        )

        val domain = entity.toDomain()

        assertEquals(1, domain.id)
        assertEquals(100, domain.timestampMillis)
        assertEquals(DiagnosticEventType.ALARM_FIRED, domain.type)
        assertEquals("fired", domain.message)
    }

    @Test
    fun `unknown event type falls back to other`() {
        val entity = DiagnosticEventEntity(
            timestampMillis = 200,
            type = "SOMETHING_NEW",
            message = "text",
        )

        assertEquals(DiagnosticEventType.OTHER, entity.toDomain().type)
    }
}
