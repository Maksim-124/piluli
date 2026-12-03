package ru.piluli.app.domain

enum class CalendarAnimation {
    AUTO,
    PAGER,
    ECONOMY,
    ;

    /**
     * AUTO выбирает лёгкую анимацию на устройствах с небольшим объёмом памяти.
     * Явный выбор пользователя всегда имеет приоритет.
     */
    fun resolve(lowRam: Boolean): CalendarAnimation = when (this) {
        AUTO -> if (lowRam) ECONOMY else PAGER
        PAGER, ECONOMY -> this
    }
}
