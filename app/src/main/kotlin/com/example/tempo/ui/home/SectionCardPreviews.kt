package com.example.tempo.ui.home

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.tempo.domain.Phase
import com.example.tempo.domain.Section
import com.example.tempo.domain.SectionColorKey
import com.example.tempo.domain.SectionIconKey
import com.example.tempo.domain.SectionKind
import com.example.tempo.domain.ThemeOption
import com.example.tempo.ui.theme.TempoTheme

private val windowFull =
    SectionUiState(
        id = Section.STRENGTH_ID,
        kind = SectionKind.BUILT_IN,
        name = "Strength",
        colorKey = SectionColorKey.STRENGTH,
        iconKey = SectionIconKey.HEART,
        level = 2,
        streak = 5,
        phase = Phase.WINDOW,
        dialFraction = 1f / 3f,
        nextTickFraction = 2f / 3f,
        windowRemainingFraction = 1f,
        statusText = "3d 0h left",
    )

private val windowNearlyEmpty =
    SectionUiState(
        id = Section.CARDIO_ID,
        kind = SectionKind.BUILT_IN,
        name = "Cardio",
        colorKey = SectionColorKey.CARDIO,
        iconKey = SectionIconKey.BOLT,
        level = 2,
        streak = 5,
        phase = Phase.WINDOW,
        dialFraction = 1f / 3f,
        nextTickFraction = 2f / 3f,
        windowRemainingFraction = 0.04f,
        statusText = "45m left",
    )

private val resting =
    SectionUiState(
        id = Section.FOCUS_ID,
        kind = SectionKind.BUILT_IN,
        name = "Focus",
        colorKey = SectionColorKey.FOCUS,
        iconKey = SectionIconKey.EYE,
        level = 3,
        streak = 8,
        phase = Phase.REST,
        dialFraction = 0f,
        nextTickFraction = 1f / 3f,
        windowRemainingFraction = 0f,
        statusText = "Next window in 18h",
    )

private val awaitingUndo =
    SectionUiState(
        id = Section.FOCUS_ID,
        kind = SectionKind.BUILT_IN,
        name = "Focus",
        colorKey = SectionColorKey.FOCUS,
        iconKey = SectionIconKey.EYE,
        level = 3,
        streak = 8,
        phase = Phase.REST,
        dialFraction = 0f,
        nextTickFraction = 1f / 3f,
        windowRemainingFraction = 0f,
        statusText = "Next window in 18h",
        canUndo = true,
    )

private val levelFourFull =
    SectionUiState(
        id = Section.STRENGTH_ID,
        kind = SectionKind.BUILT_IN,
        name = "Strength",
        colorKey = SectionColorKey.STRENGTH,
        iconKey = SectionIconKey.HEART,
        level = 4,
        streak = 20,
        phase = Phase.WINDOW,
        dialFraction = 1f,
        nextTickFraction = null,
        windowRemainingFraction = 0.6f,
        statusText = "1d 20h left",
    )

private val customSection =
    SectionUiState(
        id = Section.CUSTOM_ID,
        kind = SectionKind.CUSTOM,
        name = "Yoga Flow",
        colorKey = SectionColorKey.AMBER,
        iconKey = SectionIconKey.STAR,
        level = 1,
        streak = 2,
        phase = Phase.WINDOW,
        dialFraction = 1f / 3f,
        nextTickFraction = 2f / 3f,
        windowRemainingFraction = 0.8f,
        statusText = "3h left",
    )

@Composable
private fun PreviewCard(state: SectionUiState) {
    Surface {
        SectionCard(
            state = state,
            colors = TempoTheme.sectionColors.setFor(state.colorKey),
            onComplete = {},
            onUndo = {},
            modifier = Modifier.padding(16.dp),
            onEdit = if (state.kind == SectionKind.CUSTOM) ({}) else null,
        )
    }
}

@Preview(name = "Window full - Dark", showBackground = true)
@Composable
private fun WindowFullDarkPreview() {
    TempoTheme { PreviewCard(windowFull) }
}

@Preview(name = "Window full - Light", showBackground = true)
@Composable
private fun WindowFullLightPreview() {
    TempoTheme(themeOption = ThemeOption.LIGHT) { PreviewCard(windowFull) }
}

@Preview(name = "Window nearly empty - Dark", showBackground = true)
@Composable
private fun WindowNearlyEmptyDarkPreview() {
    TempoTheme { PreviewCard(windowNearlyEmpty) }
}

@Preview(name = "Window nearly empty - Light", showBackground = true)
@Composable
private fun WindowNearlyEmptyLightPreview() {
    TempoTheme(themeOption = ThemeOption.LIGHT) { PreviewCard(windowNearlyEmpty) }
}

@Preview(name = "Resting - Dark", showBackground = true)
@Composable
private fun RestingDarkPreview() {
    TempoTheme { PreviewCard(resting) }
}

@Preview(name = "Resting - Light", showBackground = true)
@Composable
private fun RestingLightPreview() {
    TempoTheme(themeOption = ThemeOption.LIGHT) { PreviewCard(resting) }
}

@Preview(name = "Awaiting undo - Dark", showBackground = true)
@Composable
private fun AwaitingUndoDarkPreview() {
    TempoTheme { PreviewCard(awaitingUndo) }
}

@Preview(name = "Awaiting undo - Light", showBackground = true)
@Composable
private fun AwaitingUndoLightPreview() {
    TempoTheme(themeOption = ThemeOption.LIGHT) { PreviewCard(awaitingUndo) }
}

@Preview(name = "Level 4 full - Dark", showBackground = true)
@Composable
private fun LevelFourFullDarkPreview() {
    TempoTheme { PreviewCard(levelFourFull) }
}

@Preview(name = "Level 4 full - Light", showBackground = true)
@Composable
private fun LevelFourFullLightPreview() {
    TempoTheme(themeOption = ThemeOption.LIGHT) { PreviewCard(levelFourFull) }
}

@Preview(name = "Custom section - Dark", showBackground = true)
@Composable
private fun CustomSectionDarkPreview() {
    TempoTheme { PreviewCard(customSection) }
}

@Preview(name = "Custom section - Light", showBackground = true)
@Composable
private fun CustomSectionLightPreview() {
    TempoTheme(themeOption = ThemeOption.LIGHT) { PreviewCard(customSection) }
}

@Preview(name = "Home screen - Dark", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun HomeScreenDarkPreview() {
    TempoTheme {
        HomeScreen(
            uiState = HomeUiState(sections = listOf(customSection, windowFull, windowNearlyEmpty, resting)),
            onComplete = {},
            onUndo = {},
            onOpenAppUpdates = {},
            onOpenFaq = {},
            onOpenSettings = {},
        )
    }
}

@Preview(name = "Home screen - Light", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun HomeScreenLightPreview() {
    TempoTheme(themeOption = ThemeOption.LIGHT) {
        HomeScreen(
            uiState = HomeUiState(sections = listOf(customSection, windowFull, windowNearlyEmpty, resting)),
            onComplete = {},
            onUndo = {},
            onOpenAppUpdates = {},
            onOpenFaq = {},
            onOpenSettings = {},
        )
    }
}
