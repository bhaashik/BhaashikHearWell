package org.bhaashik.hearwell.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Clay,
    onPrimary = Fog,
    primaryContainer = Sand,
    onPrimaryContainer = Ink,
    secondary = Forest,
    onSecondary = Fog,
    secondaryContainer = Moss,
    onSecondaryContainer = Ink,
    tertiary = ColorSeed.tertiary,
    onTertiary = Fog,
    tertiaryContainer = ColorSeed.tertiaryContainer,
    onTertiaryContainer = Ink,
    background = Fog,
    onBackground = Ink,
    surface = Fog,
    onSurface = Ink,
    surfaceVariant = Sand,
    onSurfaceVariant = Ink,
)

private val DarkColors = darkColorScheme(
    primary = Sand,
    onPrimary = Ink,
    primaryContainer = Forest,
    onPrimaryContainer = Fog,
    secondary = Moss,
    onSecondary = Ink,
    secondaryContainer = ColorSeed.darkSecondaryContainer,
    onSecondaryContainer = Fog,
    tertiary = ColorSeed.darkTertiary,
    onTertiary = Ink,
    tertiaryContainer = ColorSeed.darkTertiaryContainer,
    onTertiaryContainer = Fog,
    background = ColorSeed.darkBackground,
    onBackground = Fog,
    surface = ColorSeed.darkBackground,
    onSurface = Fog,
    surfaceVariant = ColorSeed.darkSurfaceVariant,
    onSurfaceVariant = Fog,
)

@Composable
fun BhaashikHearWellTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content,
    )
}

private object ColorSeed {
    val tertiary = Color(0xFF7B8E3A)
    val tertiaryContainer = Color(0xFFE3E7C8)
    val darkSecondaryContainer = Color(0xFF223A31)
    val darkTertiary = Color(0xFFC7D790)
    val darkTertiaryContainer = Color(0xFF46541C)
    val darkBackground = Color(0xFF12110F)
    val darkSurfaceVariant = Color(0xFF26221D)
}
