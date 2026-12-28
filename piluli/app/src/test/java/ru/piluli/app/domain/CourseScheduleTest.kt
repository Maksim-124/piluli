package ru.piluli.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class CourseScheduleTest {

    private val berlin = ZoneId.of("Europe/Berlin")

    @Test
    fun `spring forward gap moves 02-30 to 03-30`() {
        val date = LocalDate.of(2026, 3, 29)

        val zoned = CourseSchedule.triggerAt(date, LocalTime.of(2, 30), berlin)

        assertEquals(LocalTime.of(3, 30), zoned.toLocalTime())
        assertEquals(date, zoned.toLocalDate())
        assertEquals(ZoneOffset.ofHours(2), zoned.offset)
        assertEquals(Instant.parse("2026-03-29T01:30:00Z"), zoned.toInstant())
    }

    @Test
    fun `fall back overlap keeps the earlier offset`() {
        val date = LocalDate.of(2026, 10, 25)

        val zoned = CourseSchedule.triggerAt(date, LocalTime.of(2, 30), berlin)

        assertEquals(LocalTime.of(2, 30), zoned.toLocalTime())
        assertEquals(date, zoned.toLocalDate())
        // В повторяющемся часе Java выбирает первый offset — ещё летний (+02:00).
        assertEquals(ZoneOffset.ofHours(2), zoned.offset)
        assertEquals(Instant.parse("2026-10-25T00:30:00Z"), zoned.toInstant())
    }

    @Test
    fun `same wall clock in different zones gives different instants`() {
        val date = LocalDate.of(2026, 7, 1)
        val time = LocalTime.of(9, 0)

        val moscow = CourseSchedule.triggerAt(date, time, ZoneId.of("Europe/Moscow"))
        val newYork = CourseSchedule.triggerAt(date, time, ZoneId.of("America/New_York"))

        assertEquals(LocalTime.of(9, 0), moscow.toLocalTime())
        assertEquals(LocalTime.of(9, 0), newYork.toLocalTime())
        assertNotEquals(moscow.toInstant(), newYork.toInstant())
        assertEquals(Instant.parse("2026-07-01T06:00:00Z"), moscow.toInstant())
        assertEquals(Instant.parse("2026-07-01T13:00:00Z"), newYork.toInstant())
    }

    @Test
    fun `local midnight before dst shift lands on previous utc day`() {
        val date = LocalDate.of(2026, 3, 29)

        val zoned = CourseSchedule.triggerAt(date, LocalTime.of(0, 30), berlin)

        // Локально ещё 29-е, но в UTC это вечер 28-го: полночь переходит через сутки.
        assertEquals(date, zoned.toLocalDate())
        assertEquals(Instant.parse("2026-03-28T23:30:00Z"), zoned.toInstant())
    }

    @Test
    fun `trigger keeps local date and time outside dst transitions`() {
        val date = LocalDate.of(2026, 6, 15)
        val time = LocalTime.of(21, 15)

        val zoned = CourseSchedule.triggerAt(date, time, berlin)

        assertEquals(date, zoned.toLocalDate())
        assertEquals(time, zoned.toLocalTime())
        assertEquals(berlin, zoned.zone)
    }
}
