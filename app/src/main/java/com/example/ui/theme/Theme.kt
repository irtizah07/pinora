package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val PinoraDarkColorScheme = darkColorScheme(
    primary = PinoraYellow,
    onPrimary = PinoraDarkBg,
    primaryContainer = PinoraAmber.copy(alpha = 0.18f),
    onPrimaryContainer = PinoraYellow,
    secondary = PinoraAmber,
    onSecondary = PinoraDarkBg,
    secondaryContainer = PinoraDarkSurfaceElevated,
    onSecondaryContainer = PinoraDarkTextPrimary,
    background = PinoraDarkBg,
    onBackground = PinoraDarkTextPrimary,
    surface = PinoraDarkSurface,
    onSurface = PinoraDarkTextPrimary,
    surfaceVariant = PinoraDarkSurfaceElevated,
    onSurfaceVariant = PinoraDarkTextSecondary,
    surfaceContainerLowest = PinoraDarkBg,
    surfaceContainerLow = PinoraDarkSurface,
    surfaceContainer = PinoraDarkSurface,
    surfaceContainerHigh = PinoraDarkSurfaceElevated,
    surfaceContainerHighest = PinoraDarkBorder,
    outline = PinoraDarkBorder,
    outlineVariant = PinoraDarkBorder.copy(alpha = 0.65f),
    error = PinoraCoral,
    onError = PinoraDarkTextPrimary
)

private val PinoraLightColorScheme = lightColorScheme(
    primary = PinoraAmber,
    onPrimary = PinoraDarkBg,
    primaryContainer = PinoraYellow.copy(alpha = 0.25f),
    onPrimaryContainer = PinoraDarkBg,
    secondary = PinoraYellow,
    onSecondary = PinoraDarkBg,
    secondaryContainer = PinoraLightSurfaceElevated,
    onSecondaryContainer = PinoraLightTextPrimary,
    background = PinoraLightBg,
    onBackground = PinoraLightTextPrimary,
    surface = PinoraLightSurface,
    onSurface = PinoraLightTextPrimary,
    surfaceVariant = PinoraLightSurfaceElevated,
    onSurfaceVariant = PinoraLightTextSecondary,
    outline = PinoraLightBorder,
    outlineVariant = PinoraLightBorder.copy(alpha = 0.7f),
    error = PinoraCoral,
    onError = PinoraLightSurface
)

val PinoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun PinoraTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (useDark) PinoraDarkColorScheme else PinoraLightColorScheme,
        typography = PinoraTypography,
        shapes = PinoraShapes,
        content = content
    )
}
