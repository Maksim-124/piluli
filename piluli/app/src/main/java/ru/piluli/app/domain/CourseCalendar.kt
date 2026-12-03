package ru.piluli.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

object CourseCalendar {

    fun courseNumber(date: LocalDate, start: LocalDate): Int {
        if (date < start) return 0
        return Math.floorDiv(date.toEpochDay() - start.toEpochDay(), COURSE_LENGTH.toLong())
            .toInt() + 1
    }

    fun dayInCourse(date: LocalDate, start: LocalDate): Int {
        if (date < start) return 0
        return Math.floorMod(date.toEpochDay() - start.toEpochDay(), COURSE_LENGTH.toLong())
            .toInt() + 1
    }

    fun courseStart(courseNumber: Int, start: LocalDate): LocalDate =
        start.plusDays((courseNumber - 1).toLong() * COURSE_LENGTH)

    fun courseEnd(courseNumber: Int, start: LocalDate): LocalDate =
        courseStart(courseNumber, start).plusDays((COURSE_LENGTH - 1).toLong())

    fun courseDays(courseNumber: Int, start: LocalDate): List<LocalDate> =
        (0 until COURSE_LENGTH).map { courseStart(courseNumber, start).plusDays(it.toLong()) }

    fun status(
        date: LocalDate,
        today: LocalDate,
        start: LocalDate,
        intake: Intake?,
    ): DayStatus = when {
        intake != null && date == today -> DayStatus.TODAY_TAKEN
        intake != null -> DayStatus.TAKEN
        date < start -> DayStatus.BEFORE_START
        date > today -> DayStatus.UPCOMING
        date == today -> DayStatus.TODAY_PENDING
        else -> DayStatus.MISSED
    }

    /**
     * Дни от даты начала курса до вчерашнего дня считаются принятыми, даже
     * если явной отметки нет. Дни из [skippedDays] пользователь снял сам —
     * они остаются пропусками.
     */
    fun effectiveTakenDays(
        today: LocalDate,
        start: LocalDate,
        takenDays: Set<Long>,
        skippedDays: Set<Long>,
    ): Set<Long> {
        val effective = takenDays.toMutableSet()
        var cursor = start
        val yesterday = today.minusDays(1)
        while (!cursor.isAfter(yesterday)) {
            val epochDay = cursor.toEpochDay()
            if (epochDay !in skippedDays) {
                effective.add(epochDay)
            }
            cursor = cursor.plusDays(1)
        }
        return effective
    }

    fun status(
        date: LocalDate,
        today: LocalDate,
        start: LocalDate,
        takenDays: Set<Long>,
    ): DayStatus = when {
        date.toEpochDay() in takenDays && date == today -> DayStatus.TODAY_TAKEN
        date.toEpochDay() in takenDays -> DayStatus.TAKEN
        date < start -> DayStatus.BEFORE_START
        date > today -> DayStatus.UPCOMING
        date == today -> DayStatus.TODAY_PENDING
        else -> DayStatus.MISSED
    }

    /**
     * Серия подряд идущих дней с отметкой. Если сегодня ещё не отмечено,
     * серия считается по вчерашний день и не обнуляется до конца дня.
     */
    fun streak(today: LocalDate, start: LocalDate, takenDays: Set<Long>): Int {
        if (today < start) return 0
        var cursor = if (takenDays.contains(today.toEpochDay())) today else today.minusDays(1)
        var count = 0
        while (cursor >= start && takenDays.contains(cursor.toEpochDay())) {
            count++
            cursor = cursor.minusDays(1)
        }
        return count
    }

    fun courseProgress(
        today: LocalDate,
        start: LocalDate,
        takenDays: Set<Long>,
    ): CourseProgress {
        if (today < start) return CourseProgress(taken = 0, missed = 0, passedDays = 0)
        val number = courseNumber(today, start)
        val first = courseStart(number, start)
        var taken = 0
        var missed = 0
        var passed = 0
        var cursor = first
        while (cursor <= today) {
            passed++
            if (takenDays.contains(cursor.toEpochDay())) {
                taken++
            } else if (cursor < today) {
                missed++
            }
            cursor = cursor.plusDays(1)
        }
        return CourseProgress(taken = taken, missed = missed, passedDays = passed)
    }

    /** Дни месяца с пустыми ячейками до понедельника и после воскресенья. */
    fun monthGrid(month: YearMonth): List<LocalDate?> {
        val first = month.atDay(1)
        val leading = first.dayOfWeek.value - DayOfWeek.MONDAY.value
        val days = month.lengthOfMonth()
        val trailing = (7 - (leading + days) % 7) % 7
        return buildList {
            repeat(leading) { add(null) }
            for (day in 1..days) add(month.atDay(day))
            repeat(trailing) { add(null) }
        }
    }
}
