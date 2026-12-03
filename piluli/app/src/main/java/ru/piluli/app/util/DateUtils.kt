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

val RU_LOCALE: Locale = Locale.forLanguageTag("ru-RU")

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", RU_LOCALE)
private val logTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss, dd.MM", RU_LOCALE)

fun LocalDate.formatDayMonth(): String =
    "$dayOfMonth ${month.getDisplayName(TextStyle.FULL, RU_LOCALE)}"

fun LocalDate.formatFullDate(): String =
    "${formatDayMonth()}, ${dayOfWeek.getDisplayName(TextStyle.FULL, RU_LOCALE)}"

fun YearMonth.formatMonthYear(): String {
    val monthName = month.getDisplayName(TextStyle.FULL_STANDALONE, RU_LOCALE)
    val capitalized = monthName.replaceFirstChar { char ->
        if (char.isLowerCase()) char.titlecase(RU_LOCALE) else char.toString()
    }
    return "$capitalized $year"
}

fun LocalTime.formatTime(): String = format(timeFormatter)

fun Long.formatLogTime(): String =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(logTimeFormatter)

fun LocalDate.weekdayShort(): String =
    dayOfWeek.getDisplayName(TextStyle.SHORT, RU_LOCALE)

fun Long.toLocalTime(zoneId: ZoneId = ZoneId.systemDefault()): LocalTime =
    Instant.ofEpochMilli(this).atZone(zoneId).toLocalTime()

fun LocalDate.toUtcMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun Long.utcMillisToLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

/**
 * Склонение по русским правилам для случаев, когда не хочется тянуть plurals
 * в доменный слой (например, в уведомлениях).
 */
fun pluralRu(count: Int, one: String, few: String, many: String): String {
    val mod100 = count % 100
    val mod10 = count % 10
    return when {
        mod100 in 11..14 -> many
        mod10 == 1 -> one
        mod10 in 2..4 -> few
        else -> many
    }
}
