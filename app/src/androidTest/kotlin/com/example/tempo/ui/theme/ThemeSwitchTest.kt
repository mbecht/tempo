package com.example.tempo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.tempo.domain.SectionColorKey
import com.example.tempo.domain.ThemeOption
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Confirms rule 3.7's "theme setting ... applied app-wide without restarting":
 * changing [TempoTheme]'s themeOption must recompose the existing screen with
 * the new color scheme, not require recreating the Activity.
 */
@RunWith(AndroidJUnit4::class)
class ThemeSwitchTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun switching_theme_option_live_updates_the_color_scheme() {
        var themeOption by mutableStateOf(ThemeOption.DARK)
        var observedBackground: Color? = null
        var observedSectionColor: Color? = null

        composeTestRule.setContent {
            TempoTheme(themeOption = themeOption) {
                observedBackground = MaterialTheme.colorScheme.background
                observedSectionColor = TempoTheme.sectionColors.accentFor(SectionColorKey.STRENGTH)
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(DarkBackground, observedBackground)
        assertEquals(StrengthSalmonDark, observedSectionColor)

        composeTestRule.runOnIdle { themeOption = ThemeOption.LIGHT }
        composeTestRule.waitForIdle()
        assertEquals(LightBackground, observedBackground)
        assertEquals(StrengthSalmonLight, observedSectionColor)

        composeTestRule.runOnIdle { themeOption = ThemeOption.DARK }
        composeTestRule.waitForIdle()
        assertEquals(DarkBackground, observedBackground)
        assertEquals(StrengthSalmonDark, observedSectionColor)
    }
}
