package ru.piluli.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarAnimationTest {

    @Test
    fun `auto uses pager on devices with enough memory`() {
        assertEquals(CalendarAnimation.PAGER, CalendarAnimation.AUTO.resolve(lowRam = false))
    }

    @Test
    fun `auto uses economy mode on low memory devices`() {
        assertEquals(CalendarAnimation.ECONOMY, CalendarAnimation.AUTO.resolve(lowRam = true))
    }

    @Test
    fun `explicit choice is not overridden`() {
        assertEquals(CalendarAnimation.PAGER, CalendarAnimation.PAGER.resolve(lowRam = true))
        assertEquals(CalendarAnimation.ECONOMY, CalendarAnimation.ECONOMY.resolve(lowRam = false))
    }
}
