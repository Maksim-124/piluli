package ru.piluli.app.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Единая точка вычисления момента срабатывания напоминания курса.
 *
 * Держим привязку «дата + локальное время → момент в зоне» в одном месте,
 * чтобы поведение на переходах DST (пропуск/повтор часа) было одинаковым
 * и легко тестировалось.
 */
object CourseSchedule {

    fun triggerAt(date: LocalDate, time: LocalTime, zone: ZoneId): ZonedDateTime =
        date.atTime(time).atZone(zone)
}
