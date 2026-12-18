package com.example.tempo.ui.home

import com.example.tempo.domain.Phase
import com.example.tempo.domain.Section
import com.example.tempo.domain.SectionColorKey
import com.example.tempo.domain.SectionIconKey
import com.example.tempo.domain.SectionId
import com.example.tempo.domain.SectionKind
import com.example.tempo.domain.SectionState
import java.time.Duration
import java.time.Instant

data class HomeUiState(
    val sections: List<SectionUiState> = emptyList(),
)

data class SectionUiState(
    val id: SectionId,
    val kind: SectionKind,
    val name: String,
    val colorKey: SectionColorKey,
    val iconKey: SectionIconKey,
    val level: Int,
    val streak: Int,
    val phase: Phase,
    /** 0f..1f: how much of the dial's three segments are filled. */
    val dialFraction: Float,
    /** Where the dial arc will reach after one more completion, or null to hide the tick (Level 4 at 3/3). */
    val nextTickFraction: Float?,
    /** 0f..1f: how much of the current window remains, anchored left (rule 4.1). Only meaningful in WINDOW. */
    val windowRemainingFraction: Float,
    val statusText: String,
    /** True for the 30 seconds after this section's most recent completion (rule 3.6): the status box stays
     * tappable to undo instead of showing the normal rest copy. */
    val canUndo: Boolean = false,
    /** Only set for the [SectionKind.CUSTOM] section — the Edit dialog's prefill. */
    val windowDuration: Duration? = null,
    val restDuration: Duration? = null,
    val closingReminderEnabled: Boolean = false,
)

internal fun Section.toUiState(
    now: Instant,
    canUndo: Boolean = false,
): SectionUiState {
    val dialFraction = state.dialSegments / SectionState.DIAL_SEGMENT_COUNT.toFloat()
    val remaining = Duration.between(now, state.phaseEnd).let { if (it.isNegative) Duration.ZERO else it }
    val total = state.phaseDuration

    val nextTick =
        if (state.level >= SectionState.MAX_LEVEL && state.dialSegments >= SectionState.DIAL_SEGMENT_COUNT) {
            null
        } else {
            val filledAfterNext = (state.dialSegments + 1).coerceAtMost(SectionState.DIAL_SEGMENT_COUNT)
            filledAfterNext / SectionState.DIAL_SEGMENT_COUNT.toFloat()
        }

    val statusText =
        when (state.phase) {
            Phase.WINDOW -> formatWindowRemaining(remaining)
            Phase.REST -> formatNextWindowIn(remaining)
        }

    val windowRemainingFraction =
        if (state.phase == Phase.WINDOW && !total.isZero) {
            (remaining.toMillis().toFloat() / total.toMillis().toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    return SectionUiState(
        id = id,
        kind = kind,
        name = name,
        colorKey = colorKey,
        iconKey = iconKey,
        level = state.level,
        streak = state.streak,
        phase = state.phase,
        dialFraction = dialFraction,
        nextTickFraction = nextTick,
        windowRemainingFraction = windowRemainingFraction,
        statusText = statusText,
        canUndo = canUndo,
        windowDuration = windowDuration,
        restDuration = restDuration,
        closingReminderEnabled = closingReminderEnabled,
    )
}
