package ru.piluli.app.util

import java.util.Locale

private val unitsRu = listOf("Б", "КБ", "МБ", "ГБ")
private val unitsEn = listOf("B", "KB", "MB", "GB")

fun formatBytes(bytes: Long, locale: Locale = Locale.getDefault()): String {
    if (bytes <= 0L) return "—"
    val units = if (locale.language == "ru") unitsRu else unitsEn
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit++
    }
    val pattern = if (unit == 0) "%.0f" else "%.1f"
    return String.format(locale, pattern, value) + " " + units[unit]
}
