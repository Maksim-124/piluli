package ru.piluli.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IntakeAndBackgroundDefaultsTest {

    @Test
    fun customThemeBackgroundDimDefaultsToZero() {
        val theme = CustomTheme(
            id = "t",
            name = "T",
            light = colors(),
            dark = colors(),
        )
        assertEquals(0f, theme.backgroundDim, 0f)
        assertEquals(0f, theme.backgroundWhite, 0f)
    }

    @Test
    fun userSettingsIntakeIconDefaultsToPill() {
        val settings = UserSettings()
        assertEquals(IntakeIcon.PILL, settings.intakeIcon)
        assertNull(settings.intakeIconImage)
    }

    private fun colors() = ThemeColors(
        background = "#FFFFFF",
        surface = "#FFFFFF",
        primary = "#000000",
        secondary = "#000000",
        tertiary = "#000000",
        text = "#000000",
        outline = "#000000",
    )
}
