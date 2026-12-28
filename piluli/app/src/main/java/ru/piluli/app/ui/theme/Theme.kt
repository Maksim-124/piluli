package ru.piluli.app.ui.theme

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import ru.piluli.app.domain.AppTheme
import ru.piluli.app.domain.CustomTheme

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

val LavenderLightColors = lightColorScheme(
    primary = LavenderPurple,
    onPrimary = Color.White,
    primaryContainer = LavenderPrimaryContainer,
    onPrimaryContainer = LavenderOnPrimaryContainer,
    secondary = LavenderOlive,
    onSecondary = Color(0xFF2F2D22),
    secondaryContainer = LavenderSecondaryContainer,
    onSecondaryContainer = LavenderOnSecondaryContainer,
    tertiary = LavenderDeep,
    onTertiary = Color.White,
    tertiaryContainer = LavenderTertiaryContainer,
    onTertiaryContainer = LavenderOnTertiaryContainer,
    error = ErrorRed,
    onError = Color.White,
    background = LavenderBackground,
    onBackground = LavenderOnBackground,
    surface = LavenderSurface,
    onSurface = LavenderOnBackground,
    surfaceVariant = LavenderSurfaceVariant,
    onSurfaceVariant = LavenderOnSurfaceVariant,
    outline = LavenderOutline,
    outlineVariant = LavenderOutlineVariant,
    surfaceTint = LavenderPurple,
    inverseSurface = LavenderDeep,
    inverseOnSurface = LavenderBackground,
    inversePrimary = LavenderMist,
    scrim = Color.Black,
)

val LavenderDarkColors = darkColorScheme(
    primary = LavenderNightPrimary,
    onPrimary = LavenderNightOnPrimary,
    primaryContainer = LavenderNightPrimaryContainer,
    onPrimaryContainer = LavenderNightOnPrimaryContainer,
    secondary = LavenderNightSecondary,
    onSecondary = LavenderNightOnSecondary,
    secondaryContainer = LavenderNightSecondaryContainer,
    onSecondaryContainer = LavenderNightOnSecondaryContainer,
    tertiary = LavenderNightTertiary,
    onTertiary = LavenderNightOnTertiary,
    tertiaryContainer = LavenderNightTertiaryContainer,
    onTertiaryContainer = LavenderNightOnTertiaryContainer,
    error = ErrorRedDark,
    onError = Color(0xFF3A0A05),
    background = LavenderNight,
    onBackground = LavenderNightText,
    surface = LavenderNightSurface,
    onSurface = LavenderNightText,
    surfaceVariant = LavenderNightSurfaceVariant,
    onSurfaceVariant = LavenderNightMuted,
    outline = LavenderNightOutline,
    outlineVariant = LavenderNightOutlineVariant,
    surfaceTint = LavenderNightPrimary,
    inverseSurface = LavenderNightText,
    inverseOnSurface = LavenderNight,
    inversePrimary = LavenderPurple,
    scrim = Color.Black,
)

val LocalPhotoBackground = staticCompositionLocalOf { false }
val LocalThemedActions = staticCompositionLocalOf { false }
val LocalCustomBackground = staticCompositionLocalOf<String?> { null }
val LocalCardAlpha = staticCompositionLocalOf { 1f }
val LocalCustomBackgroundBlur = staticCompositionLocalOf { 0f }
val LocalCustomBackgroundDim = staticCompositionLocalOf { 0f }
val LocalCustomBackgroundWhite = staticCompositionLocalOf { 0f }

@Composable
fun appCardColor(): Color {
    val alpha = LocalCardAlpha.current.coerceIn(0.4f, 1f)
    return MaterialTheme.colorScheme.surface.copy(alpha = alpha)
}

@Composable
fun AppTheme.previewColors(): List<Color> = when (this) {
    AppTheme.SAGE -> listOf(Sage, SageLight, Terracotta, Cream)
    AppTheme.BURGUNDY -> listOf(BurgundyWine, DustyRose, RoseMist, BurgundyBackground)
    AppTheme.LAVENDER -> listOf(LavenderPurple, LavenderMist, LavenderOlive, LavenderBackground)
}

@Composable
fun PiluliTheme(
    theme: AppTheme = AppTheme.BURGUNDY,
    customTheme: CustomTheme? = null,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (customTheme != null) {
        customTheme.colorsFor(darkTheme).toColorScheme(darkTheme)
    } else {
        when (theme) {
            AppTheme.SAGE -> if (darkTheme) SageDarkColors else SageLightColors
            AppTheme.BURGUNDY -> if (darkTheme) BurgundyDarkColors else BurgundyLightColors
            AppTheme.LAVENDER -> if (darkTheme) LavenderDarkColors else LavenderLightColors
        }
    }
    val photoBackground = theme == AppTheme.LAVENDER
    val themedActions = customTheme != null || theme == AppTheme.LAVENDER
    val cardAlpha = customTheme?.cardAlpha
        ?: if (theme == AppTheme.LAVENDER) 0.84f else 1f
    val customBackground = customTheme?.backgroundImage
    val customBackgroundBlur = customTheme?.backgroundBlur?.coerceIn(0f, 1f) ?: 0f
    val customBackgroundDim = if (customBackground != null) {
        customTheme?.backgroundDim?.coerceIn(0f, 1f) ?: 0f
    } else {
        0f
    }
    val customBackgroundWhite = if (customBackground != null) {
        customTheme?.backgroundWhite?.coerceIn(0f, 1f) ?: 0f
    } else {
        0f
    }
    val view = LocalView.current
    val activity = LocalActivity.current

    val lightSystemBarIcons = colors.background.luminance() > 0.5f
    if (!view.isInEditMode && activity != null) {
        SideEffect {
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.isAppearanceLightStatusBars = lightSystemBarIcons
            controller.isAppearanceLightNavigationBars = lightSystemBarIcons
            @Suppress("DEPRECATION")
            activity.window.statusBarColor = Color.Transparent.toArgb()
            @Suppress("DEPRECATION")
            activity.window.navigationBarColor = Color.Transparent.toArgb()
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                activity.window.isNavigationBarContrastEnforced = false
            }
        }
    }

    CompositionLocalProvider(
        androidx.compose.material3.LocalContentColor provides colors.onBackground,
        LocalPhotoBackground provides photoBackground,
        LocalThemedActions provides themedActions,
        LocalCustomBackground provides customBackground,
        LocalCustomBackgroundBlur provides customBackgroundBlur,
        LocalCustomBackgroundDim provides customBackgroundDim,
        LocalCustomBackgroundWhite provides customBackgroundWhite,
        LocalCardAlpha provides cardAlpha,
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = PiluliTypography,
            shapes = PiluliShapes,
            content = content,
        )
    }
}
