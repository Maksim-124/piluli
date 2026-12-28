package ru.piluli.app.util

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatUtilsTest {

    private val ru = Locale.forLanguageTag("ru-RU")
    private val en = Locale.forLanguageTag("en-US")

    @Test
    fun `formats bytes in Russian`() {
        assertEquals("512 Б", formatBytes(512, ru))
    }

    @Test
    fun `formats kilobytes in Russian`() {
        assertEquals("1,5 КБ", formatBytes(1536, ru))
    }

    @Test
    fun `formats megabytes in Russian`() {
        assertEquals("2,0 МБ", formatBytes(2 * 1024 * 1024, ru))
    }

    @Test
    fun `formats bytes in English`() {
        assertEquals("512 B", formatBytes(512, en))
    }

    @Test
    fun `formats kilobytes in English`() {
        assertEquals("1.5 KB", formatBytes(1536, en))
    }

    @Test
    fun `formats megabytes in English`() {
        assertEquals("2.0 MB", formatBytes(2 * 1024 * 1024, en))
    }

    @Test
    fun `returns dash for unknown size`() {
        assertEquals("—", formatBytes(0, ru))
        assertEquals("—", formatBytes(0, en))
    }
}
