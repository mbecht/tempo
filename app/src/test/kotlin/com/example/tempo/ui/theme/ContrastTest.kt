package com.example.tempo.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.tempo.domain.SectionColorKey
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WCAG 2.1 contrast ratios (section 6 of the implementation plan, extended by
 * Phase 7.1's "Section palette"): normal text needs >= 4.5:1; large text,
 * icons, the dial arc and bar fills against their background need >= 3:1.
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
    fun `dark theme section titles pass normal text contrast against the card surface`() {
        for (key in SectionColorKey.entries) {
            val accent = DarkSectionColors.setFor(key).accent
            assertNormalTextContrast(accent, DarkSurface, "dark $key title/surface")
        }
    }

    @Test
    fun `light theme section titles pass normal text contrast against the card surface`() {
        for (key in SectionColorKey.entries) {
            val accent = LightSectionColors.setFor(key).accent
            assertNormalTextContrast(accent, LightSurface, "light $key title/surface")
        }
    }

    @Test
    fun `dark theme onBox passes normal text contrast against boxBackground`() {
        for (key in SectionColorKey.entries) {
            val set = DarkSectionColors.setFor(key)
            assertNormalTextContrast(set.onBox, set.boxBackground, "dark $key onBox/boxBackground")
        }
    }

    @Test
    fun `light theme onBox passes normal text contrast against boxBackground`() {
        for (key in SectionColorKey.entries) {
            val set = LightSectionColors.setFor(key)
            assertNormalTextContrast(set.onBox, set.boxBackground, "light $key onBox/boxBackground")
        }
    }

    @Test
    fun `dark theme accent fill passes non-text contrast against boxBackground and barTrack`() {
        for (key in SectionColorKey.entries) {
            val set = DarkSectionColors.setFor(key)
            assertLargeOrIconContrast(set.accent, set.boxBackground, "dark $key accent/boxBackground")
            assertLargeOrIconContrast(set.accent, set.barTrack, "dark $key accent/barTrack")
        }
    }

    @Test
    fun `light theme accent fill passes non-text contrast against boxBackground and barTrack`() {
        for (key in SectionColorKey.entries) {
            val set = LightSectionColors.setFor(key)
            assertLargeOrIconContrast(set.accent, set.boxBackground, "light $key accent/boxBackground")
            assertLargeOrIconContrast(set.accent, set.barTrack, "light $key accent/barTrack")
        }
    }

    @Test
    fun `dark theme section colors pass non-text contrast against the card surface`() {
        for (key in SectionColorKey.entries) {
            val accent = DarkSectionColors.setFor(key).accent
            assertLargeOrIconContrast(accent, DarkSurface, "dark $key accent/surface (dial arc)")
        }
    }

    @Test
    fun `light theme section colors pass non-text contrast against the card surface`() {
        for (key in SectionColorKey.entries) {
            val accent = LightSectionColors.setFor(key).accent
            assertLargeOrIconContrast(accent, LightSurface, "light $key accent/surface (dial arc)")
        }
    }
}
