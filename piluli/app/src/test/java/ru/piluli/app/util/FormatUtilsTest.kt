package ru.piluli.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatUtilsTest {

    @Test
    fun `formats bytes`() {
        assertEquals("512 Б", formatBytes(512))
    }

    @Test
    fun `formats kilobytes`() {
        assertEquals("1,5 КБ", formatBytes(1536))
    }

    @Test
    fun `formats megabytes`() {
        assertEquals("2,0 МБ", formatBytes(2 * 1024 * 1024))
    }

    @Test
    fun `returns dash for unknown size`() {
        assertEquals("—", formatBytes(0))
    }
}
