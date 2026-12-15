package com.example.tempo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// Phase 0 placeholder scheme. Phase 3 replaces this with the full
// SectionColors + contrast-tested Dark/Light schemes.
private val DarkColors =
    darkColorScheme(
        background = DarkBackground,
        surface = DarkSurface,
    )

private val LightColors =
    lightColorScheme(
        background = LightBackground,
        surface = LightSurface,
    )

@Composable
fun TempoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
