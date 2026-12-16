package com.example.tempo.domain

import java.time.Duration
import java.time.Instant

/**
 * Pure functions implementing the business rules in section 3 of the
 * implementation plan. Nothing here reads a clock directly — callers always
 * pass in `now`, so behavior is fully deterministic and testable.
 */
object ProgressionEngine {
    /**
     * Applies one completion's progress rules (3.2): dial +1 segment, level
     * up and dial reset to 0 at 3/3 (below Level 4), or dial capped at 3/3
     * at Level 4. Streak always +1. Phase fields are left untouched —
     * [complete] handles the WINDOW -> REST transition.
     */
    fun applyCompletion(state: SectionState): SectionState {
        val newStreak = state.streak + 1
        if (state.level >= SectionState.MAX_LEVEL) {
            return state.copy(dialSegments = SectionState.DIAL_SEGMENT_COUNT, streak = newStreak)
        }
        val filledDial = state.dialSegments + 1
        return if (filledDial >= SectionState.DIAL_SEGMENT_COUNT) {
            state.copy(level = state.level + 1, dialSegments = 0, streak = newStreak)
        } else {
            state.copy(dialSegments = filledDial, streak = newStreak)
        }
    }

    /**
     * Applies one miss's penalty rules (3.3): streak resets to 0, dial -1
     * segment if any are filled, otherwise level -1 with dial set to 2/3
     * (floored at Level 1, dial 0/3). Phase fields are left untouched —
     * [advance] handles starting the new WINDOW.
     */
    fun applyMiss(state: SectionState): SectionState =
        when {
            state.dialSegments > 0 -> state.copy(dialSegments = state.dialSegments - 1, streak = 0)
            state.level > 1 -> state.copy(level = state.level - 1, dialSegments = 2, streak = 0)
            else -> state.copy(streak = 0)
        }

    /**
     * Completes a workout. Only valid while [SectionState.phase] is
     * [Phase.WINDOW]; throws [IllegalStateException] otherwise. The section
     * immediately switches to REST, with rest length taken from [settings]
     * at this moment (rule 3.5).
     */
    fun complete(
        state: SectionState,
        now: Instant,
        settings: Settings,
    ): SectionState {
        check(state.phase == Phase.WINDOW) {
            "Cannot complete a workout while the section is resting"
        }
        return applyCompletion(state).copy(
            phase = Phase.REST,
            phaseStart = now,
            phaseDuration = Duration.ofDays(settings.recoveryDays.toLong()),
            windowOpenedNotified = false,
            closingSoonNotified = false,
        )
    }

    /**
     * Recalculates [state] up to [now] by processing every phase end in
     * order (rule 3.4): REST ending opens a new WINDOW, and a WINDOW ending
     * without a completion is a miss that immediately opens another full
     * WINDOW. Each new phase's duration is taken from the current [settings]
     * (rule 3.5) — it is never reinterpreted for a phase already in
     * progress. Stops once the current phase end is in the future.
     */
    fun advance(
        state: SectionState,
        now: Instant,
        settings: Settings,
    ): SectionState {
        var current = state
        while (!current.phaseEnd.isAfter(now)) {
            val phaseEnd = current.phaseEnd
            current =
                when (current.phase) {
                    Phase.REST ->
                        current.copy(
                            phase = Phase.WINDOW,
                            phaseStart = phaseEnd,
                            phaseDuration = Duration.ofDays(settings.windowDays.toLong()),
                            windowOpenedNotified = false,
                            closingSoonNotified = false,
                        )
                    Phase.WINDOW ->
                        applyMiss(current).copy(
                            phase = Phase.WINDOW,
                            phaseStart = phaseEnd,
                            phaseDuration = Duration.ofDays(settings.windowDays.toLong()),
                            windowOpenedNotified = false,
                            closingSoonNotified = false,
                        )
                }
        }
        return current
    }

    /** Convenience overload that advances every section in [appState]. */
    fun advance(
        appState: AppState,
        now: Instant,
    ): AppState =
        appState.copy(
            sections =
                appState.sections.mapValues { (_, section) ->
                    advance(section, now, appState.settings)
                },
        )
}
