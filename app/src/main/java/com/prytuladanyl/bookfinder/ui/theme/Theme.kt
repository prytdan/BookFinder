package com.prytuladanyl.bookfinder.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = MutedBlue,
    secondary = SoftBlue,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurface,
    onPrimary = AppSurface,
    onSecondary = DarkInk,
    onBackground = DarkInk,
    onSurface = DarkInk,
    onSurfaceVariant = Color(0xFFB8BDC7),
)

private val LightColorScheme = lightColorScheme(
    primary = MutedBlue,
    secondary = SoftBlue,
    background = AppBackground,
    surface = AppSurface,
    surfaceVariant = SoftGray,
    outline = DividerGray,
    onPrimary = AppSurface,
    onSecondary = Ink,
    onBackground = Ink,
    onSurface = Ink,
    onSurfaceVariant = SecondaryInk,
)

@Composable
fun BookFinderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
