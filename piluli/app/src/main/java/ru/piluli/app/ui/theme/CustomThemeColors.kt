package ru.piluli.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.luminance
import androidx.core.graphics.toColorInt
import ru.piluli.app.domain.AppTheme
import ru.piluli.app.domain.CustomTheme
import ru.piluli.app.domain.ThemeColors

fun String.toThemeColor(fallback: Color = Color.Gray): Color =
    runCatching { Color(this.toColorInt()) }.getOrDefault(fallback)

fun Color.toHexString(): String =
    String.format("#%06X", toArgb() and 0xFFFFFF)

fun CustomTheme.colorsFor(dark: Boolean): ThemeColors = if (dark) this.dark else light

fun ThemeColors.toColorScheme(dark: Boolean): ColorScheme {
    val bg = background.toThemeColor()
    val surf = surface.toThemeColor()
    val prim = primary.toThemeColor()
    val sec = secondary.toThemeColor()
    val tert = tertiary.toThemeColor()
    val text = text.toThemeColor()
    val line = outline.toThemeColor()

    val onPrim = prim.contrast()
    val onSec = sec.contrast()
    val onTert = tert.contrast()
    val primaryContainer = lerp(prim, bg, if (dark) 0.62f else 0.80f)
    val secondaryContainer = lerp(sec, surf, if (dark) 0.68f else 0.82f)
    val tertiaryContainer = lerp(tert, surf, if (dark) 0.68f else 0.82f)
    val surfaceVariant = lerp(surf, line, if (dark) 0.22f else 0.12f)
    val onSurfaceVariant = lerp(text, bg, 0.38f)
    val outlineVariant = lerp(line, bg, 0.55f)
    val error = if (dark) ErrorRedDark else ErrorRed

    return if (dark) {
        darkColorScheme(
            primary = prim,
            onPrimary = onPrim,
            primaryContainer = primaryContainer,
            onPrimaryContainer = text,
            secondary = sec,
            onSecondary = onSec,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = text,
            tertiary = tert,
            onTertiary = onTert,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = text,
            error = error,
            onError = Color(0xFF3A0A05),
            background = bg,
            onBackground = text,
            surface = surf,
            onSurface = text,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            outline = line,
            outlineVariant = outlineVariant,
            surfaceTint = prim,
            inverseSurface = text,
            inverseOnSurface = bg,
            inversePrimary = prim,
            scrim = Color.Black,
        )
    } else {
        lightColorScheme(
            primary = prim,
            onPrimary = onPrim,
            primaryContainer = primaryContainer,
            onPrimaryContainer = text,
            secondary = sec,
            onSecondary = onSec,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = text,
            tertiary = tert,
            onTertiary = onTert,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = text,
            error = error,
            onError = Color.White,
            background = bg,
            onBackground = text,
            surface = surf,
            onSurface = text,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            outline = line,
            outlineVariant = outlineVariant,
            surfaceTint = prim,
            inverseSurface = text,
            inverseOnSurface = bg,
            inversePrimary = prim,
            scrim = Color.Black,
        )
    }
}

private fun Color.contrast(): Color =
    if (luminance() < 0.48f) Color.White else Color(0xFF1E1E1E)

fun AppTheme.presetThemeColors(dark: Boolean): ThemeColors {
    val c = when (this) {
        AppTheme.SAGE -> if (dark) SageDarkColors else SageLightColors
        AppTheme.BURGUNDY -> if (dark) BurgundyDarkColors else BurgundyLightColors
        AppTheme.LAVENDER -> if (dark) LavenderDarkColors else LavenderLightColors
    }
    return ThemeColors(
        background = c.background.toHexString(),
        surface = c.surface.toHexString(),
        primary = c.primary.toHexString(),
        secondary = c.secondary.toHexString(),
        tertiary = c.tertiary.toHexString(),
        text = c.onBackground.toHexString(),
        outline = c.outline.toHexString(),
    )
}
