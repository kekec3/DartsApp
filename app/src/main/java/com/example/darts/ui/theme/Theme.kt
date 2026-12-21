package com.example.darts.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = LimePrimary,
    onPrimary = BlackPrimary,

    secondary = LimeSecondary,
    onSecondary = BlackPrimary,

    background = BlackPrimary,
    onBackground = TextPrimary,

    surface = BlackSurface,
    onSurface = TextPrimary,

    outline = DividerColor
)

@Composable
fun DartsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}