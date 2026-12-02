package ru.piluli.app.ui.theme

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = Sage,
    onPrimary = Color.White,
    primaryContainer = SageLight,
    onPrimaryContainer = DeepGreen,
    secondary = WarmBrown,
    onSecondary = Color.White,
    secondaryContainer = Sand,
    onSecondaryContainer = BrownDark,
    tertiary = Terracotta,
    onTertiary = Color.White,
    tertiaryContainer = Peach,
    onTertiaryContainer = TerracottaDark,
    error = ErrorRed,
    onError = Color.White,
    background = Cream,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = MutedInk,
    outline = Outline,
    outlineVariant = OutlineVariant,
    surfaceTint = Sage,
    inverseSurface = DeepGreen,
    inverseOnSurface = Cream,
    inversePrimary = SageDark,
    scrim = Color.Black,
)

private val DarkColors = darkColorScheme(
    primary = SageDark,
    onPrimary = OnSageDark,
    primaryContainer = SageContainerDark,
    onPrimaryContainer = OnSageContainerDark,
    secondary = SandDark,
    onSecondary = BrownDark,
    secondaryContainer = SandContainerDark,
    onSecondaryContainer = SandDark,
    tertiary = TerracottaDarkTheme,
    onTertiary = OnTerracottaDark,
    tertiaryContainer = PeachDark,
    onTertiaryContainer = TerracottaDarkTheme,
    error = ErrorRedDark,
    onError = Color(0xFF3A0A05),
    background = Night,
    onBackground = WarmTextDark,
    surface = NightSurface,
    onSurface = WarmTextDark,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = MutedTextDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    surfaceTint = SageDark,
    inverseSurface = WarmTextDark,
    inverseOnSurface = Night,
    inversePrimary = Sage,
    scrim = Color.Black,
)

@Composable
fun PiluliTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current
    val activity = LocalActivity.current

    if (!view.isInEditMode && activity != null) {
        SideEffect {
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colors,
        typography = PiluliTypography,
        shapes = PiluliShapes,
        content = content,
    )
}
