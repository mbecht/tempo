package com.example.tempo.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.tempo.domain.SectionType

/**
 * Per-section accent colors (section 4.1): used for the radial dial arc, the
 * window bar fill, and a card's accent border/tint. [onSectionColor] is the
 * text/icon color used when drawn on top of one of these colors directly
 * (e.g. a filled button), not on the card background.
 */
data class SectionColors(
    val strength: Color,
    val cardio: Color,
    val focus: Color,
    val onSectionColor: Color,
) {
    fun colorFor(section: SectionType): Color =
        when (section) {
            SectionType.STRENGTH -> strength
            SectionType.CARDIO -> cardio
            SectionType.FOCUS -> focus
        }
}

val DarkSectionColors =
    SectionColors(
        strength = StrengthSalmonDark,
        cardio = CardioMintDark,
        focus = FocusVioletDark,
        onSectionColor = OnSectionColorDark,
    )

val LightSectionColors =
    SectionColors(
        strength = StrengthSalmonLight,
        cardio = CardioMintLight,
        focus = FocusVioletLight,
        onSectionColor = OnSectionColorLight,
    )

val LocalSectionColors = staticCompositionLocalOf { DarkSectionColors }
