package com.example.tempo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class ProgressionEngineTest {
    private val now = Instant.parse("2026-01-01T00:00:00Z")
    private val defaultSettings = Settings(recoveryDays = 1, windowDays = 3)

    private fun windowState(
        level: Int = 1,
        dialSegments: Int = 0,
        streak: Int = 0,
        phaseStart: Instant = now,
        phaseDuration: Duration = Duration.ofDays(3),
    ) = SectionState(
        level = level,
        dialSegments = dialSegments,
        streak = streak,
        phase = Phase.WINDOW,
        phaseStart = phaseStart,
        phaseDuration = phaseDuration,
    )

    private fun restState(
        level: Int = 1,
        dialSegments: Int = 0,
        streak: Int = 0,
        phaseStart: Instant = now,
        phaseDuration: Duration = Duration.ofDays(1),
    ) = SectionState(
        level = level,
        dialSegments = dialSegments,
        streak = streak,
        phase = Phase.REST,
        phaseStart = phaseStart,
        phaseDuration = phaseDuration,
    )

    @Test
    fun `three completions take level 1 to level 2 with dial reset to 0`() {
        var state = windowState()

        repeat(3) { state = ProgressionEngine.applyCompletion(state) }

        assertEquals(2, state.level)
        assertEquals(0, state.dialSegments)
        assertEquals(3, state.streak)
    }

    @Test
    fun `level 4 dial caps at 3 and does not level up further`() {
        val atDialTwo = windowState(level = 4, dialSegments = 2, streak = 10)
        val atDialThree = windowState(level = 4, dialSegments = 3, streak = 11)

        val afterFirstCompletion = ProgressionEngine.applyCompletion(atDialTwo)
        val afterSecondCompletion = ProgressionEngine.applyCompletion(atDialThree)

        assertEquals(4, afterFirstCompletion.level)
        assertEquals(3, afterFirstCompletion.dialSegments)
        assertEquals(11, afterFirstCompletion.streak)

        assertEquals(4, afterSecondCompletion.level)
        assertEquals(3, afterSecondCompletion.dialSegments)
        assertEquals(12, afterSecondCompletion.streak)
    }

    @Test
    fun `miss with a partially filled dial drains one segment and resets streak`() {
        val state = windowState(level = 2, dialSegments = 2, streak = 5)

        val missed = ProgressionEngine.applyMiss(state)

        assertEquals(2, missed.level)
        assertEquals(1, missed.dialSegments)
        assertEquals(0, missed.streak)
    }

    @Test
    fun `miss with an empty dial above level 1 drops a level to dial 2 of 3`() {
        val state = windowState(level = 3, dialSegments = 0, streak = 4)

        val missed = ProgressionEngine.applyMiss(state)

        assertEquals(2, missed.level)
        assertEquals(2, missed.dialSegments)
        assertEquals(0, missed.streak)
    }

    @Test
    fun `miss at level 1 with an empty dial is a floor with no further penalty`() {
        val state = windowState(level = 1, dialSegments = 0, streak = 0)

        val missed = ProgressionEngine.applyMiss(state)

        assertEquals(1, missed.level)
        assertEquals(0, missed.dialSegments)
        assertEquals(0, missed.streak)
    }

    @Test
    fun `miss at level 4 full dial drops to level 4 at 2 of 3`() {
        val state = windowState(level = 4, dialSegments = 3, streak = 8)

        val missed = ProgressionEngine.applyMiss(state)

        assertEquals(4, missed.level)
        assertEquals(2, missed.dialSegments)
        assertEquals(0, missed.streak)
    }

    @Test
    fun `streak increments on completion and resets to zero on miss`() {
        var state = windowState(streak = 2)

        state = ProgressionEngine.applyCompletion(state)
        assertEquals(3, state.streak)

        state = ProgressionEngine.applyMiss(state)
        assertEquals(0, state.streak)
    }

    @Test
    fun `completing during window ends rest and starts it using the current recovery setting`() {
        val state = windowState(level = 1, dialSegments = 2, streak = 4)
        val completionTime = now.plus(Duration.ofHours(5))
        val settings = Settings(recoveryDays = 2, windowDays = 3)

        val result = ProgressionEngine.complete(state, completionTime, settings)

        assertEquals(2, result.level)
        assertEquals(0, result.dialSegments)
        assertEquals(5, result.streak)
        assertEquals(Phase.REST, result.phase)
        assertEquals(completionTime, result.phaseStart)
        assertEquals(Duration.ofDays(2), result.phaseDuration)
    }

    @Test
    fun `completing during rest is rejected`() {
        val state = restState()

        assertThrows(IllegalStateException::class.java) {
            ProgressionEngine.complete(state, now, defaultSettings)
        }
    }

    @Test
    fun `rest to window transition happens at the exact instant rest ends`() {
        val state =
            restState(level = 2, dialSegments = 1, streak = 3, phaseStart = now, phaseDuration = Duration.ofDays(1))
        val restEnd = now.plus(Duration.ofDays(1))

        val justBefore = ProgressionEngine.advance(state, restEnd.minusNanos(1), defaultSettings)
        assertEquals(Phase.REST, justBefore.phase)
        assertEquals(now, justBefore.phaseStart)

        val atTheInstant = ProgressionEngine.advance(state, restEnd, defaultSettings)
        assertEquals(Phase.WINDOW, atTheInstant.phase)
        assertEquals(restEnd, atTheInstant.phaseStart)
        assertEquals(Duration.ofDays(defaultSettings.windowDays.toLong()), atTheInstant.phaseDuration)
        // Progression stats are untouched by a rest ending.
        assertEquals(2, atTheInstant.level)
        assertEquals(1, atTheInstant.dialSegments)
        assertEquals(3, atTheInstant.streak)
    }

    @Test
    fun `settings changed mid-phase only affect phases that start afterward`() {
        val state = windowState(phaseDuration = Duration.ofDays(3))
        val changedSettings = Settings(recoveryDays = 1, windowDays = 7)

        val stillMidWindow = ProgressionEngine.advance(state, now.plus(Duration.ofDays(1)), changedSettings)
        assertEquals(Phase.WINDOW, stillMidWindow.phase)
        assertEquals(now, stillMidWindow.phaseStart)
        assertEquals(Duration.ofDays(3), stillMidWindow.phaseDuration)

        val windowEnd = now.plus(Duration.ofDays(3))
        val nextWindowAfterMiss = ProgressionEngine.advance(state, windowEnd, changedSettings)
        assertEquals(Phase.WINDOW, nextWindowAfterMiss.phase)
        assertEquals(windowEnd, nextWindowAfterMiss.phaseStart)
        assertEquals(Duration.ofDays(7), nextWindowAfterMiss.phaseDuration)
    }

    @Test
    fun `catch-up after a 30-day absence applies one miss per missed 3-day window`() {
        val state = windowState(level = 3, dialSegments = 2, streak = 5, phaseDuration = Duration.ofDays(3))
        val thirtyDaysLater = now.plus(Duration.ofDays(30))

        val result = ProgressionEngine.advance(state, thirtyDaysLater, defaultSettings)

        // 10 missed 3-day windows: dial drains to 0 (2 misses), level drops with
        // dial reset to 2 (1 miss), drains again (2 misses) — repeating down to
        // the level 1 / dial 0 floor, where the remaining misses have no effect.
        assertEquals(1, result.level)
        assertEquals(0, result.dialSegments)
        assertEquals(0, result.streak)
        assertEquals(Phase.WINDOW, result.phase)
        assertEquals(thirtyDaysLater, result.phaseStart)
        assertEquals(Duration.ofDays(3), result.phaseDuration)
    }

    @Test
    fun `a window missed exactly at a spring-forward DST boundary still uses a full 24-hour day`() {
        // 2026-03-08 is when America New_York springs forward (2:00am -> 3:00am).
        val phaseStart = Instant.parse("2026-03-07T12:00:00Z")
        val zone = ZoneId.of("America/New_York")

        // What naive "add one calendar day" local-time arithmetic would produce:
        // only 23 real hours later, because that local day is short.
        val naiveCalendarDayLater = ZonedDateTime.ofInstant(phaseStart, zone).plusDays(1).toInstant()
        val correctAbsoluteDayLater = phaseStart.plus(Duration.ofDays(1))
        assertNotEquals(naiveCalendarDayLater, correctAbsoluteDayLater)
        assertEquals(Duration.ofHours(24), Duration.between(phaseStart, correctAbsoluteDayLater))

        val state = restState(phaseStart = phaseStart, phaseDuration = Duration.ofDays(1))

        val result = ProgressionEngine.advance(state, correctAbsoluteDayLater, defaultSettings)

        assertEquals(Phase.WINDOW, result.phase)
        assertEquals(correctAbsoluteDayLater, result.phaseStart)
    }

    @Test
    fun `advance on a whole app state advances every section independently`() {
        val appState = AppState.initial(now, defaultSettings)
        val missedWindowEnd = now.plus(Duration.ofDays(3))

        val advanced = ProgressionEngine.advance(appState, missedWindowEnd)

        advanced.sections.forEach { section ->
            val sectionState = section.state
            assertEquals(Phase.WINDOW, sectionState.phase)
            assertEquals(missedWindowEnd, sectionState.phaseStart)
            assertEquals(1, sectionState.level)
            assertEquals(0, sectionState.dialSegments)
        }
    }

    // --- Phase 7.2: custom sections read their own durations, not Settings ---

    private fun customSection(
        state: SectionState,
        windowDuration: Duration = Duration.ofHours(1),
        restDuration: Duration = Duration.ofHours(1),
    ) = Section.custom(
        name = "Yoga Flow",
        colorKey = SectionColorKey.AMBER,
        windowDuration = windowDuration,
        restDuration = restDuration,
        state = state,
    )

    @Test
    fun `durationsFor reads a custom section's own hour-based window and rest, not Settings`() {
        val section =
            customSection(windowState(), windowDuration = Duration.ofHours(1), restDuration = Duration.ofHours(2))

        val durations = ProgressionEngine.durationsFor(section, defaultSettings)

        assertEquals(Duration.ofHours(1), durations.window)
        assertEquals(Duration.ofHours(2), durations.rest)
    }

    @Test
    fun `completing a custom section rests for its own hour-based rest duration`() {
        val section = customSection(windowState(), restDuration = Duration.ofHours(2))

        val completed = ProgressionEngine.complete(section, now, defaultSettings)

        assertEquals(Phase.REST, completed.state.phase)
        assertEquals(Duration.ofHours(2), completed.state.phaseDuration)
    }

    @Test
    fun `a custom section catches up over a 30-day absence with 1-hour windows`() {
        val section =
            customSection(windowState(level = 3, dialSegments = 2, streak = 5), windowDuration = Duration.ofHours(1))
        val thirtyDaysLater = now.plus(Duration.ofDays(30))

        val advanced = ProgressionEngine.advance(section, thirtyDaysLater, defaultSettings)

        assertEquals(1, advanced.state.level)
        assertEquals(0, advanced.state.dialSegments)
        assertEquals(0, advanced.state.streak)
        assertEquals(Phase.WINDOW, advanced.state.phase)
        assertEquals(thirtyDaysLater, advanced.state.phaseStart)
        assertEquals(Duration.ofHours(1), advanced.state.phaseDuration)
    }

    @Test
    fun `editing a custom section's durations mid-phase does not affect the current phase`() {
        val section =
            customSection(windowState(phaseDuration = Duration.ofHours(1)), windowDuration = Duration.ofHours(1))
        val edited = section.copy(windowDuration = Duration.ofHours(10))

        val stillMidWindow = ProgressionEngine.advance(edited, now.plus(Duration.ofMinutes(30)), defaultSettings)

        assertEquals(Phase.WINDOW, stillMidWindow.state.phase)
        assertEquals(now, stillMidWindow.state.phaseStart)
        assertEquals(Duration.ofHours(1), stillMidWindow.state.phaseDuration)

        val windowEnd = now.plus(Duration.ofHours(1))
        val nextWindow = ProgressionEngine.advance(edited, windowEnd, defaultSettings)
        assertEquals(Duration.ofHours(10), nextWindow.state.phaseDuration)
    }

    @Test
    fun `deleting a custom section removes its state from the app state`() {
        val appState = AppState.initial(now, defaultSettings).withCustomSection(customSection(windowState()))
        assertEquals(4, appState.sections.size)
        assertEquals("Yoga Flow", appState.customSection()?.name)

        val withoutCustom = appState.withoutCustomSection()

        assertEquals(3, withoutCustom.sections.size)
        assertEquals(null, withoutCustom.customSection())
    }
}
