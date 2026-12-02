package ru.piluli.app.util

import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class DateUtilsTest {

    @Test
    fun `formats day and month in Russian`() {
        assertEquals("2 декабря", LocalDate.of(2026, 12, 2).formatDayMonth())
        assertEquals("1 января", LocalDate.of(2027, 1, 1).formatDayMonth())
    }

    @Test
    fun `formats month and year in Russian`() {
        assertEquals("Декабрь 2026", YearMonth.of(2026, 12).formatMonthYear())
        assertEquals("Январь 2027", YearMonth.of(2027, 1).formatMonthYear())
    }

    @Test
    fun `formats time as 24 hours`() {
        assertEquals("21:00", LocalTime.of(21, 0).formatTime())
        assertEquals("07:05", LocalTime.of(7, 5).formatTime())
    }

    @Test
    fun `date picker conversion is stable`() {
        val date = LocalDate.of(2026, 12, 2)
        assertEquals(date, date.toUtcMillis().utcMillisToLocalDate())
    }
}
