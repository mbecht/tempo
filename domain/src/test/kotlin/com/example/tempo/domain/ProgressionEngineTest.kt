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

        SectionType.entries.forEach { section ->
            val sectionState = advanced.sections.getValue(section)
            assertEquals(Phase.WINDOW, sectionState.phase)
            assertEquals(missedWindowEnd, sectionState.phaseStart)
            assertEquals(1, sectionState.level)
            assertEquals(0, sectionState.dialSegments)
        }
    }
}
