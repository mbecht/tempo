package com.example.tempo.domain

import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.Instant

/**
 * The full state of one workout section (Strength, Cardio or Focus).
 *
 * [phaseStart] and [phaseDuration] are captured when the current phase begins
 * and never change afterward, so a later settings change only affects phases
 * that start after that change (rule 3.5).
 */
@Serializable
data class SectionState(
    val level: Int,
    val dialSegments: Int,
    val streak: Int,
    val phase: Phase,
    @Serializable(with = InstantSerializer::class) val phaseStart: Instant,
    @Serializable(with = DurationSerializer::class) val phaseDuration: Duration,
    val windowOpenedNotified: Boolean = false,
    val closingSoonNotified: Boolean = false,
) {
    init {
        require(level in 1..MAX_LEVEL) { "level must be in 1..$MAX_LEVEL, was $level" }
        require(dialSegments in 0..DIAL_SEGMENT_COUNT) {
            "dialSegments must be in 0..$DIAL_SEGMENT_COUNT, was $dialSegments"
        }
        require(streak >= 0) { "streak must not be negative, was $streak" }
        require(!phaseDuration.isNegative && !phaseDuration.isZero) {
            "phaseDuration must be positive, was $phaseDuration"
        }
    }

    val phaseEnd: Instant get() = phaseStart.plus(phaseDuration)

    companion object {
        const val MAX_LEVEL = 4
        const val DIAL_SEGMENT_COUNT = 3

        fun initial(
            now: Instant,
            windowDuration: Duration,
        ): SectionState =
            SectionState(
                level = 1,
                dialSegments = 0,
                streak = 0,
                phase = Phase.WINDOW,
                phaseStart = now,
                phaseDuration = windowDuration,
            )
    }
}
