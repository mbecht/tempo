package com.example.tempo.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant

class AppStateTest {
    @Test
    fun `first launch starts all sections in window at level 1, dial 0 of 3, streak 0`() {
        val now = Instant.parse("2026-01-01T00:00:00Z")
        val settings = Settings(windowDays = 3)

        val appState = AppState.initial(now, settings)

        assertEquals(SectionType.entries.toSet(), appState.sections.keys)
        appState.sections.values.forEach { section ->
            assertEquals(1, section.level)
            assertEquals(0, section.dialSegments)
            assertEquals(0, section.streak)
            assertEquals(Phase.WINDOW, section.phase)
            assertEquals(now, section.phaseStart)
            assertEquals(Duration.ofDays(3), section.phaseDuration)
        }
    }
}
