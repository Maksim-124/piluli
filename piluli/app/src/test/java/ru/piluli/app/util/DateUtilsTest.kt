package ru.piluli.app.util

import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class DateUtilsTest {

    private val ru = Locale.forLanguageTag("ru-RU")
    private val en = Locale.forLanguageTag("en-US")

    @Test
    fun `formats day and month in Russian`() {
        assertEquals("2 декабря", LocalDate.of(2026, 12, 2).formatDayMonth(ru))
        assertEquals("1 января", LocalDate.of(2027, 1, 1).formatDayMonth(ru))
    }

    @Test
    fun `formats day and month in English`() {
        assertEquals("2 December", LocalDate.of(2026, 12, 2).formatDayMonth(en))
        assertEquals("1 January", LocalDate.of(2027, 1, 1).formatDayMonth(en))
    }

    @Test
    fun `formats month and year in Russian`() {
        assertEquals("Декабрь 2026", YearMonth.of(2026, 12).formatMonthYear(ru))
        assertEquals("Январь 2027", YearMonth.of(2027, 1).formatMonthYear(ru))
    }

    @Test
    fun `formats month and year in English`() {
        assertEquals("December 2026", YearMonth.of(2026, 12).formatMonthYear(en))
        assertEquals("January 2027", YearMonth.of(2027, 1).formatMonthYear(en))
    }

    @Test
    fun `formats full date in Russian`() {
        assertEquals("2 декабря, среда", LocalDate.of(2026, 12, 2).formatFullDate(ru))
    }

    @Test
    fun `formats full date in English`() {
        assertEquals("2 December, Wednesday", LocalDate.of(2026, 12, 2).formatFullDate(en))
    }

    @Test
    fun `formats short weekday in Russian`() {
        assertEquals("ср", LocalDate.of(2026, 12, 2).weekdayShort(ru))
    }

    @Test
    fun `formats short weekday in English`() {
        assertEquals("Fri", LocalDate.of(2026, 12, 4).weekdayShort(en))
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
