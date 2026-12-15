package com.example.tempo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import com.example.tempo.domain.ThemeOption

private val DarkColors =
    darkColorScheme(
        background = DarkBackground,
        onBackground = DarkOnBackground,
        surface = DarkSurface,
        onSurface = DarkOnSurface,
    )

private val LightColors =
    lightColorScheme(
        background = LightBackground,
        onBackground = LightOnBackground,
        surface = LightSurface,
        onSurface = LightOnSurface,
    )

@Composable
fun TempoTheme(
    themeOption: ThemeOption = ThemeOption.DARK,
    content: @Composable () -> Unit,
) {
    val useDarkTheme =
        when (themeOption) {
            ThemeOption.DARK -> true
            ThemeOption.LIGHT -> false
            ThemeOption.SYSTEM -> isSystemInDarkTheme()
        }
    val colorScheme = if (useDarkTheme) DarkColors else LightColors
    val sectionColors = if (useDarkTheme) DarkSectionColors else LightSectionColors

    CompositionLocalProvider(LocalSectionColors provides sectionColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}

/** Mirrors [MaterialTheme]'s companion-object access pattern for the section accent palette. */
object TempoTheme {
    val sectionColors: SectionColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSectionColors.current
}
