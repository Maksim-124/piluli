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
import ru.piluli.app.domain.AppTheme

val SageLightColors = lightColorScheme(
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

val SageDarkColors = darkColorScheme(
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

val BurgundyLightColors = lightColorScheme(
    primary = BurgundyWine,
    onPrimary = Color.White,
    primaryContainer = BurgundyPrimaryContainer,
    onPrimaryContainer = BurgundyOnPrimaryContainer,
    secondary = DustyRose,
    onSecondary = Color.White,
    secondaryContainer = BurgundySecondaryContainer,
    onSecondaryContainer = BurgundyOnSecondaryContainer,
    tertiary = BurgundyTertiary,
    onTertiary = Color.White,
    tertiaryContainer = BurgundyTertiaryContainer,
    onTertiaryContainer = BurgundyOnTertiaryContainer,
    error = ErrorRed,
    onError = Color.White,
    background = BurgundyBackground,
    onBackground = BurgundyOnBackground,
    surface = BurgundySurface,
    onSurface = BurgundyOnBackground,
    surfaceVariant = BurgundySurfaceVariant,
    onSurfaceVariant = BurgundyOnSurfaceVariant,
    outline = BurgundyOutline,
    outlineVariant = BurgundyOutlineVariant,
    surfaceTint = BurgundyWine,
    inverseSurface = BurgundyDeep,
    inverseOnSurface = BurgundyBackground,
    inversePrimary = BurgundyRose,
    scrim = Color.Black,
)

val BurgundyDarkColors = darkColorScheme(
    primary = BurgundyRose,
    onPrimary = BurgundyOnRose,
    primaryContainer = BurgundyNightPrimaryContainer,
    onPrimaryContainer = BurgundyNightOnPrimaryContainer,
    secondary = BurgundyNightSecondary,
    onSecondary = BurgundyNightOnSecondary,
    secondaryContainer = BurgundyNightSecondaryContainer,
    onSecondaryContainer = BurgundyNightOnSecondaryContainer,
    tertiary = BurgundyNightTertiary,
    onTertiary = BurgundyNightOnTertiary,
    tertiaryContainer = BurgundyNightTertiaryContainer,
    onTertiaryContainer = BurgundyNightOnTertiaryContainer,
    error = ErrorRedDark,
    onError = Color(0xFF3A0A05),
    background = BurgundyNight,
    onBackground = BurgundyNightText,
    surface = BurgundyNightSurface,
    onSurface = BurgundyNightText,
    surfaceVariant = BurgundyNightSurfaceVariant,
    onSurfaceVariant = BurgundyNightMuted,
    outline = BurgundyNightOutline,
    outlineVariant = BurgundyNightOutlineVariant,
    surfaceTint = BurgundyRose,
    inverseSurface = BurgundyNightText,
    inverseOnSurface = BurgundyNight,
    inversePrimary = BurgundyWine,
    scrim = Color.Black,
)

fun AppTheme.previewColors(): List<Color> = when (this) {
    AppTheme.SAGE -> listOf(Sage, SageLight, Terracotta, Cream)
    AppTheme.BURGUNDY -> listOf(BurgundyWine, DustyRose, RoseMist, BurgundyBackground)
}

@Composable
fun PiluliTheme(
    theme: AppTheme = AppTheme.SAGE,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = when (theme) {
        AppTheme.SAGE -> if (darkTheme) SageDarkColors else SageLightColors
        AppTheme.BURGUNDY -> if (darkTheme) BurgundyDarkColors else BurgundyLightColors
    }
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
