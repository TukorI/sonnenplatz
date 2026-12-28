package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = SunLightPrimary,
    onPrimary = SunLightOnPrimary,
    primaryContainer = SunLightPrimaryContainer,
    onPrimaryContainer = SunLightOnPrimaryContainer,
    secondary = SunLightSecondary,
    onSecondary = SunLightOnSecondary,
    secondaryContainer = SunLightSecondaryContainer,
    onSecondaryContainer = SunLightOnSecondaryContainer,
    tertiary = SunLightTertiary,
    onTertiary = SunLightOnTertiary,
    tertiaryContainer = SunLightTertiaryContainer,
    onTertiaryContainer = SunLightOnTertiaryContainer,
    background = SunLightBackground,
    onBackground = SunLightOnSurface,
    surface = SunLightSurface,
    onSurface = SunLightOnSurface,
    surfaceContainerLow = SunLightSurfaceLow,
    surfaceContainer = SunLightSurfaceContainer,
    surfaceContainerHigh = SunLightSurfaceHigh,
    onSurfaceVariant = SunLightOnSurfaceVariant,
    outline = SunLightOutline,
    outlineVariant = SunLightOutlineVariant
)

private val DarkColorScheme = darkColorScheme(
    primary = SunDarkPrimary,
    onPrimary = SunDarkOnPrimary,
    primaryContainer = SunDarkPrimaryContainer,
    onPrimaryContainer = SunDarkOnPrimaryContainer,
    secondary = SunDarkSecondary,
    onSecondary = SunDarkOnSecondary,
    secondaryContainer = SunDarkSecondaryContainer,
    onSecondaryContainer = SunDarkOnSecondaryContainer,
    tertiary = SunDarkTertiary,
    onTertiary = SunDarkOnTertiary,
    tertiaryContainer = SunDarkTertiaryContainer,
    onTertiaryContainer = SunDarkOnTertiaryContainer,
    background = SunDarkBackground,
    onBackground = SunDarkOnSurface,
    surface = SunDarkSurface,
    onSurface = SunDarkOnSurface,
    surfaceContainerLow = SunDarkSurfaceLow,
    surfaceContainer = SunDarkSurfaceContainer,
    surfaceContainerHigh = SunDarkSurfaceHigh,
    onSurfaceVariant = SunDarkOnSurfaceVariant,
    outline = SunDarkOutline,
    outlineVariant = SunDarkOutlineVariant
)

val SonnenShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SonnenPlatzTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SonnenShapes,
        content = content
    )
}
