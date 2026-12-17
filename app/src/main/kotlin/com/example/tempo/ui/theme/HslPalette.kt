package com.example.tempo.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min

/**
 * HSL derivation for Phase 7.1's per-section `boxBackground` (plan section
 * "Section palette"): same hue as the accent, lightness pulled to a fixed
 * band, saturation scaled down from the accent's own. Used once to generate
 * the starting hex values that are then hand-tuned and hard-coded in
 * [Color.kt][com.example.tempo.ui.theme] rather than recomputed at runtime.
 */
object HslPalette {
    data class Hsl(val hue: Float, val saturation: Float, val lightness: Float)

    fun toHsl(color: Color): Hsl {
        val r = color.red
        val g = color.green
        val b = color.blue
        val maxChannel = max(r, max(g, b))
        val minChannel = min(r, min(g, b))
        val lightness = (maxChannel + minChannel) / 2f
        if (maxChannel == minChannel) return Hsl(hue = 0f, saturation = 0f, lightness = lightness)

        val delta = maxChannel - minChannel
        val saturation =
            if (lightness > 0.5f) delta / (2f - maxChannel - minChannel) else delta / (maxChannel + minChannel)
        val hue =
            when (maxChannel) {
                r -> ((g - b) / delta + if (g < b) 6f else 0f)
                g -> (b - r) / delta + 2f
                else -> (r - g) / delta + 4f
            } / 6f
        return Hsl(hue = hue, saturation = saturation, lightness = lightness)
    }

    fun fromHsl(
        hue: Float,
        saturation: Float,
        lightness: Float,
    ): Color {
        if (saturation == 0f) return Color(lightness, lightness, lightness)
        val q = if (lightness < 0.5f) lightness * (1f + saturation) else lightness + saturation - lightness * saturation
        val p = 2f * lightness - q
        val r = hueToRgbChannel(p, q, hue + 1f / 3f)
        val g = hueToRgbChannel(p, q, hue)
        val b = hueToRgbChannel(p, q, hue - 1f / 3f)
        return Color(r, g, b)
    }

    /**
     * The plan's "Dark mode boxBackground: ... lightness 20-24%, saturation
     * reduced to about 40-50% of the accent's" / "Light mode boxBackground:
     * ... lightness 86-90%, saturation about 35% of the accent's."
     */
    fun boxBackground(
        accent: Color,
        isDark: Boolean,
    ): Color {
        val hsl = toHsl(accent)
        val lightness = if (isDark) 0.22f else 0.88f
        val saturationScale = if (isDark) 0.45f else 0.35f
        return fromHsl(hsl.hue, hsl.saturation * saturationScale, lightness)
    }

    private fun hueToRgbChannel(
        p: Float,
        q: Float,
        tIn: Float,
    ): Float {
        var t = tIn
        if (t < 0f) t += 1f
        if (t > 1f) t -= 1f
        return when {
            t < 1f / 6f -> p + (q - p) * 6f * t
            t < 1f / 2f -> q
            t < 2f / 3f -> p + (q - p) * (2f / 3f - t) * 6f
            else -> p
        }
    }
}
