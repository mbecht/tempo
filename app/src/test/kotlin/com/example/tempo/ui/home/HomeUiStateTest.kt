package com.example.tempo.ui.home

import com.example.tempo.domain.Phase
import com.example.tempo.domain.Section
import com.example.tempo.domain.SectionColorKey
import com.example.tempo.domain.SectionIconKey
import com.example.tempo.domain.SectionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant

class HomeUiStateTest {
    private val now = Instant.parse("2026-01-01T00:00:00Z")

    private fun section(state: SectionState) =
        Section.builtIn(Section.STRENGTH_ID, "Strength", SectionColorKey.STRENGTH, SectionIconKey.HEART, state)

    @Test
    fun `a fresh window shows a full remaining bar and the first-completion tick`() {
        val state = SectionState.initial(now, Duration.ofDays(3))

        val ui = section(state).toUiState(now)

        assertEquals(0f, ui.dialFraction, 0f)
        assertEquals(1f / 3f, ui.nextTickFraction!!, 0.0001f)
        assertEquals(1f, ui.windowRemainingFraction, 0.0001f)
        assertEquals("3d 0h left", ui.statusText)
    }

    @Test
    fun `a nearly expired window shows a small remaining bar`() {
        val state = SectionState.initial(now, Duration.ofDays(3))
        // 3 days (4320 minutes) total, with only 45 minutes left.
        val almostExpired = now.plus(Duration.ofHours(71).plusMinutes(15))

        val ui = section(state).toUiState(almostExpired)

        assertEquals(45f / 4320f, ui.windowRemainingFraction, 0.0001f)
        assertEquals("45m left", ui.statusText)
    }

    @Test
    fun `rest shows the time until the next window and no bar`() {
        val state =
            SectionState(
                level = 2,
                dialSegments = 1,
                streak = 4,
                phase = Phase.REST,
                phaseStart = now,
                phaseDuration = Duration.ofDays(1),
            )

        val ui = section(state).toUiState(now.plus(Duration.ofHours(6)))

        assertEquals(Phase.REST, ui.phase)
        assertEquals(0f, ui.windowRemainingFraction, 0f)
        assertEquals("Next window in 18h", ui.statusText)
    }

    @Test
    fun `level 4 at a full dial hides the next-completion tick`() {
        val state =
            SectionState(
                level = 4,
                dialSegments = 3,
                streak = 12,
                phase = Phase.WINDOW,
                phaseStart = now,
                phaseDuration = Duration.ofDays(3),
            )

        val ui = section(state).toUiState(now)

        assertEquals(1f, ui.dialFraction, 0f)
        assertNull(ui.nextTickFraction)
    }

    @Test
    fun `level 4 below a full dial still shows the next tick`() {
        val state =
            SectionState(
                level = 4,
                dialSegments = 1,
                streak = 12,
                phase = Phase.WINDOW,
                phaseStart = now,
                phaseDuration = Duration.ofDays(3),
            )

        val ui = section(state).toUiState(now)

        assertEquals(2f / 3f, ui.nextTickFraction!!, 0.0001f)
    }
}
