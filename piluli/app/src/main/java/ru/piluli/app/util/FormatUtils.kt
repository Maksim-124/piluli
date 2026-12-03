package ru.piluli.app.util

import java.util.Locale

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "—"
    val units = listOf("Б", "КБ", "МБ", "ГБ")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit++
    }
    val pattern = if (unit == 0) "%.0f" else "%.1f"
    return String.format(Locale.US, pattern, value).replace('.', ',') + " " + units[unit]
}
