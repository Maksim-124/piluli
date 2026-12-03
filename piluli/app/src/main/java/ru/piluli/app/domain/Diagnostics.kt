package ru.piluli.app.domain

enum class DiagnosticEventType {
    APP_START,
    ALARM_SCHEDULED,
    ALARM_FIRED,
    NOTIFICATION_POSTED,
    NOTIFICATION_BLOCKED,
    TAKEN,
    SNOOZE,
    DISMISS,
    BOOT,
    TEST_SCHEDULED,
    OTHER,
}

data class DiagnosticEvent(
    val id: Long,
    val timestampMillis: Long,
    val type: DiagnosticEventType,
    val message: String,
)
