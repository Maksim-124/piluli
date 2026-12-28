package ru.piluli.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val logTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss, dd.MM")

fun LocalDate.formatDayMonth(locale: Locale = Locale.getDefault()): String =
    "$dayOfMonth ${month.getDisplayName(TextStyle.FULL, locale)}"

fun LocalDate.formatFullDate(locale: Locale = Locale.getDefault()): String =
    "${formatDayMonth(locale)}, ${dayOfWeek.getDisplayName(TextStyle.FULL, locale)}"

fun YearMonth.formatMonthYear(locale: Locale = Locale.getDefault()): String {
    val monthName = month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
    val capitalized = monthName.replaceFirstChar { char ->
        if (char.isLowerCase()) char.titlecase(locale) else char.toString()
    }
    return "$capitalized $year"
}

fun LocalTime.formatTime(): String = format(timeFormatter)

fun Long.formatLogTime(): String =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(logTimeFormatter)

fun LocalDate.weekdayShort(locale: Locale = Locale.getDefault()): String =
    dayOfWeek.getDisplayName(TextStyle.SHORT, locale)

fun Long.toLocalTime(zoneId: ZoneId = ZoneId.systemDefault()): LocalTime =
    Instant.ofEpochMilli(this).atZone(zoneId).toLocalTime()

fun LocalDate.toUtcMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun Long.utcMillisToLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
