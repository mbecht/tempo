package com.example.tempo.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HslPaletteTest {
    @Test
    fun `toHsl and fromHsl round-trip a color`() {
        val colors = listOf(StrengthSalmonDark, CardioMintDark, FocusVioletDark, StrengthSalmonLight)

        for (color in colors) {
            val hsl = HslPalette.toHsl(color)
            val roundTripped = HslPalette.fromHsl(hsl.hue, hsl.saturation, hsl.lightness)
            assertEquals(color.red, roundTripped.red, 0.01f)
            assertEquals(color.green, roundTripped.green, 0.01f)
            assertEquals(color.blue, roundTripped.blue, 0.01f)
        }
    }

    @Test
    fun `dark boxBackground lands in the plan's 20-24 percent lightness band`() {
        for (accent in listOf(StrengthSalmonDark, CardioMintDark, FocusVioletDark)) {
            val lightness = HslPalette.toHsl(HslPalette.boxBackground(accent, isDark = true)).lightness
            assertTrue("lightness was $lightness", lightness in 0.19f..0.25f)
        }
    }

    @Test
    fun `light boxBackground lands in the plan's 86-90 percent lightness band`() {
        for (accent in listOf(StrengthSalmonLight, CardioMintLight, FocusVioletLight)) {
            val lightness = HslPalette.toHsl(HslPalette.boxBackground(accent, isDark = false)).lightness
            assertTrue("lightness was $lightness", lightness in 0.85f..0.91f)
        }
    }

    @Test
    fun `boxBackground keeps the accent's hue`() {
        val accent = CardioMintDark
        val derivedHue = HslPalette.toHsl(HslPalette.boxBackground(accent, isDark = true)).hue
        val accentHue = HslPalette.toHsl(accent).hue
        assertEquals(accentHue, derivedHue, 0.01f)
    }
}
