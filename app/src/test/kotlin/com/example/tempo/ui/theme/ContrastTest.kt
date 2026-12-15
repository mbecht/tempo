package com.example.tempo.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WCAG 2.1 contrast ratios (section 6 of the implementation plan): normal
 * text needs >= 4.5:1; large text, icons, the dial arc and bar fills against
 * their background need >= 3:1.
 */
class ContrastTest {
    private fun contrastRatio(
        a: Color,
        b: Color,
    ): Double {
        val lighter = maxOf(a.luminance(), b.luminance())
        val darker = minOf(a.luminance(), b.luminance())
        return ((lighter + 0.05) / (darker + 0.05)).toDouble()
    }

    private fun assertNormalTextContrast(
        foreground: Color,
        background: Color,
        label: String,
    ) {
        val ratio = contrastRatio(foreground, background)
        assertTrue("$label contrast was $ratio, needs >= 4.5:1", ratio >= 4.5)
    }

    private fun assertLargeOrIconContrast(
        foreground: Color,
        background: Color,
        label: String,
    ) {
        val ratio = contrastRatio(foreground, background)
        assertTrue("$label contrast was $ratio, needs >= 3.0:1", ratio >= 3.0)
    }

    @Test
    fun `dark theme body text passes normal text contrast`() {
        assertNormalTextContrast(DarkOnBackground, DarkBackground, "dark onBackground/background")
        assertNormalTextContrast(DarkOnSurface, DarkSurface, "dark onSurface/surface")
    }

    @Test
    fun `light theme body text passes normal text contrast`() {
        assertNormalTextContrast(LightOnBackground, LightBackground, "light onBackground/background")
        assertNormalTextContrast(LightOnSurface, LightSurface, "light onSurface/surface")
    }

    @Test
    fun `dark theme section colors pass large text and icon contrast against onSectionColor`() {
        assertLargeOrIconContrast(OnSectionColorDark, StrengthSalmonDark, "dark strength/onSectionColor")
        assertLargeOrIconContrast(OnSectionColorDark, CardioMintDark, "dark cardio/onSectionColor")
        assertLargeOrIconContrast(OnSectionColorDark, FocusVioletDark, "dark focus/onSectionColor")
    }

    @Test
    fun `light theme section colors pass large text and icon contrast against onSectionColor`() {
        assertLargeOrIconContrast(OnSectionColorLight, StrengthSalmonLight, "light strength/onSectionColor")
        assertLargeOrIconContrast(OnSectionColorLight, CardioMintLight, "light cardio/onSectionColor")
        assertLargeOrIconContrast(OnSectionColorLight, FocusVioletLight, "light focus/onSectionColor")
    }

    @Test
    fun `dark theme section colors pass non-text contrast against the card surface`() {
        assertLargeOrIconContrast(StrengthSalmonDark, DarkSurface, "dark strength/surface (dial arc, bar fill)")
        assertLargeOrIconContrast(CardioMintDark, DarkSurface, "dark cardio/surface (dial arc, bar fill)")
        assertLargeOrIconContrast(FocusVioletDark, DarkSurface, "dark focus/surface (dial arc, bar fill)")
    }

    @Test
    fun `light theme section colors pass non-text contrast against the card surface`() {
        assertLargeOrIconContrast(StrengthSalmonLight, LightSurface, "light strength/surface (dial arc, bar fill)")
        assertLargeOrIconContrast(CardioMintLight, LightSurface, "light cardio/surface (dial arc, bar fill)")
        assertLargeOrIconContrast(FocusVioletLight, LightSurface, "light focus/surface (dial arc, bar fill)")
    }
}
