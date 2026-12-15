package com.example.tempo.ui.home

import com.example.tempo.domain.Phase
import com.example.tempo.domain.SectionState
import com.example.tempo.domain.SectionType
import java.time.Duration
import java.time.Instant

data class HomeUiState(
    val sections: List<SectionUiState> = emptyList(),
)

data class SectionUiState(
    val type: SectionType,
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
)

internal fun SectionState.toUiState(
    type: SectionType,
    now: Instant,
): SectionUiState {
    val dialFraction = dialSegments / SectionState.DIAL_SEGMENT_COUNT.toFloat()
    val remaining = Duration.between(now, phaseEnd).let { if (it.isNegative) Duration.ZERO else it }
    val total = phaseDuration

    val nextTick =
        if (level >= SectionState.MAX_LEVEL && dialSegments >= SectionState.DIAL_SEGMENT_COUNT) {
            null
        } else {
            (dialSegments + 1).coerceAtMost(SectionState.DIAL_SEGMENT_COUNT) / SectionState.DIAL_SEGMENT_COUNT.toFloat()
        }

    val statusText =
        when (phase) {
            Phase.WINDOW -> formatWindowRemaining(remaining)
            Phase.REST -> formatNextWindowIn(remaining)
        }

    val windowRemainingFraction =
        if (phase == Phase.WINDOW && !total.isZero) {
            (remaining.toMillis().toFloat() / total.toMillis().toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    return SectionUiState(
        type = type,
        level = level,
        streak = streak,
        phase = phase,
        dialFraction = dialFraction,
        nextTickFraction = nextTick,
        windowRemainingFraction = windowRemainingFraction,
        statusText = statusText,
    )
}
