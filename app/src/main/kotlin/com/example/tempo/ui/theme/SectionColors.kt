package com.example.tempo.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.tempo.domain.SectionColorKey

/**
 * A section color's four tokens (plan section "Section palette"): [accent]
 * colors the title, dial arc and window-bar fill; [boxBackground] and [onBox]
 * are the tinted status box's background and its text/tick color; [barTrack]
 * is the "spent" empty track behind the bar fill.
 */
data class SectionColorSet(
    val accent: Color,
    val boxBackground: Color,
    val onBox: Color,
    val barTrack: Color,
)

/** Looks a theme's [SectionColorSet]s up by [SectionColorKey], per that type's doc. */
class SectionColors(
    private val sets: Map<SectionColorKey, SectionColorSet>,
) {
    fun setFor(key: SectionColorKey): SectionColorSet = sets.getValue(key)

    fun accentFor(key: SectionColorKey): Color = setFor(key).accent
}

val DarkSectionColors =
    SectionColors(
        mapOf(
            SectionColorKey.STRENGTH to
                SectionColorSet(
                    accent = StrengthSalmonDark,
                    boxBackground = StrengthBoxBackgroundDark,
                    onBox = OnBoxDark,
                    barTrack = BarTrackDark,
                ),
            SectionColorKey.CARDIO to
                SectionColorSet(
                    accent = CardioMintDark,
                    boxBackground = CardioBoxBackgroundDark,
                    onBox = OnBoxDark,
                    barTrack = BarTrackDark,
                ),
            SectionColorKey.FOCUS to
                SectionColorSet(
                    accent = FocusVioletDark,
                    boxBackground = FocusBoxBackgroundDark,
                    onBox = OnBoxDark,
                    barTrack = BarTrackDark,
                ),
            SectionColorKey.AMBER to
                SectionColorSet(
                    accent = AmberDark,
                    boxBackground = AmberBoxBackgroundDark,
                    onBox = OnBoxDark,
                    barTrack = BarTrackDark,
                ),
            SectionColorKey.SKY to
                SectionColorSet(
                    accent = SkyDark,
                    boxBackground = SkyBoxBackgroundDark,
                    onBox = OnBoxDark,
                    barTrack = BarTrackDark,
                ),
            SectionColorKey.ORCHID to
                SectionColorSet(
                    accent = OrchidDark,
                    boxBackground = OrchidBoxBackgroundDark,
                    onBox = OnBoxDark,
                    barTrack = BarTrackDark,
                ),
            SectionColorKey.LIME to
                SectionColorSet(
                    accent = LimeDark,
                    boxBackground = LimeBoxBackgroundDark,
                    onBox = OnBoxDark,
                    barTrack = BarTrackDark,
                ),
            SectionColorKey.SLATE to
                SectionColorSet(
                    accent = SlateDark,
                    boxBackground = SlateBoxBackgroundDark,
                    onBox = OnBoxDark,
                    barTrack = BarTrackDark,
                ),
        ),
    )

val LightSectionColors =
    SectionColors(
        mapOf(
            SectionColorKey.STRENGTH to
                SectionColorSet(
                    accent = StrengthSalmonLight,
                    boxBackground = StrengthBoxBackgroundLight,
                    onBox = OnBoxLight,
                    barTrack = BarTrackLight,
                ),
            SectionColorKey.CARDIO to
                SectionColorSet(
                    accent = CardioMintLight,
                    boxBackground = CardioBoxBackgroundLight,
                    onBox = OnBoxLight,
                    barTrack = BarTrackLight,
                ),
            SectionColorKey.FOCUS to
                SectionColorSet(
                    accent = FocusVioletLight,
                    boxBackground = FocusBoxBackgroundLight,
                    onBox = OnBoxLight,
                    barTrack = BarTrackLight,
                ),
            SectionColorKey.AMBER to
                SectionColorSet(
                    accent = AmberLight,
                    boxBackground = AmberBoxBackgroundLight,
                    onBox = OnBoxLight,
                    barTrack = BarTrackLight,
                ),
            SectionColorKey.SKY to
                SectionColorSet(
                    accent = SkyLight,
                    boxBackground = SkyBoxBackgroundLight,
                    onBox = OnBoxLight,
                    barTrack = BarTrackLight,
                ),
            SectionColorKey.ORCHID to
                SectionColorSet(
                    accent = OrchidLight,
                    boxBackground = OrchidBoxBackgroundLight,
                    onBox = OnBoxLight,
                    barTrack = BarTrackLight,
                ),
            SectionColorKey.LIME to
                SectionColorSet(
                    accent = LimeLight,
                    boxBackground = LimeBoxBackgroundLight,
                    onBox = OnBoxLight,
                    barTrack = BarTrackLight,
                ),
            SectionColorKey.SLATE to
                SectionColorSet(
                    accent = SlateLight,
                    boxBackground = SlateBoxBackgroundLight,
                    onBox = OnBoxLight,
                    barTrack = BarTrackLight,
                ),
        ),
    )

val LocalSectionColors = staticCompositionLocalOf { DarkSectionColors }
