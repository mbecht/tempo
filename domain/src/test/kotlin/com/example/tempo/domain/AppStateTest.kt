package com.example.tempo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Duration
import java.time.Instant

class AppStateTest {
    private val now = Instant.parse("2026-01-01T00:00:00Z")

    @Test
    fun `first launch starts all three built-in sections in window at level 1, dial 0 of 3, streak 0`() {
        val settings = Settings(windowDays = 3)

        val appState = AppState.initial(now, settings)

        assertEquals(
            setOf(Section.STRENGTH_ID, Section.CARDIO_ID, Section.FOCUS_ID),
            appState.sections.map { it.id }.toSet(),
        )
        appState.sections.forEach { section ->
            assertEquals(SectionKind.BUILT_IN, section.kind)
            assertEquals(1, section.state.level)
            assertEquals(0, section.state.dialSegments)
            assertEquals(0, section.state.streak)
            assertEquals(Phase.WINDOW, section.state.phase)
            assertEquals(now, section.state.phaseStart)
            assertEquals(Duration.ofDays(3), section.state.phaseDuration)
        }
    }

    @Test
    fun `a new custom section starts in window at level 1, dial 0 of 3, streak 0`() {
        val appState = AppState.initial(now)
        val custom =
            Section.custom(
                name = "Yoga Flow",
                colorKey = SectionColorKey.AMBER,
                windowDuration = Duration.ofDays(2),
                restDuration = Duration.ofDays(1),
                state = SectionState.initial(now, Duration.ofDays(2)),
            )

        val withCustom = appState.withCustomSection(custom)

        assertEquals(4, withCustom.sections.size)
        // The custom section sits above Strength (rule: "sits above Strength").
        assertEquals(Section.CUSTOM_ID, withCustom.sections.first().id)
        val state = withCustom.customSection()!!.state
        assertEquals(1, state.level)
        assertEquals(0, state.dialSegments)
        assertEquals(0, state.streak)
        assertEquals(Phase.WINDOW, state.phase)
    }

    @Test
    fun `only one custom section is allowed at a time`() {
        val appState = AppState.initial(now)
        val custom =
            Section.custom(
                name = "Yoga Flow",
                colorKey = SectionColorKey.AMBER,
                windowDuration = Duration.ofDays(2),
                restDuration = Duration.ofDays(1),
                state = SectionState.initial(now, Duration.ofDays(2)),
            )
        val withCustom = appState.withCustomSection(custom)

        assertThrows(IllegalStateException::class.java) {
            withCustom.withCustomSection(custom.copy(name = "Second"))
        }
    }

    @Test
    fun `deleting the custom section brings the state back to just the three built-ins`() {
        val appState = AppState.initial(now)
        val custom =
            Section.custom(
                name = "Yoga Flow",
                colorKey = SectionColorKey.AMBER,
                windowDuration = Duration.ofDays(2),
                restDuration = Duration.ofDays(1),
                state = SectionState.initial(now, Duration.ofDays(2)),
            )
        val withCustom = appState.withCustomSection(custom)

        val withoutCustom = withCustom.withoutCustomSection()

        assertEquals(3, withoutCustom.sections.size)
        assertNull(withoutCustom.customSection())
    }

    @Test
    fun `a built-in section cannot be removed or duplicated`() {
        val appState = AppState.initial(now)

        assertThrows(IllegalArgumentException::class.java) {
            appState.copy(sections = appState.sections.filterNot { it.id == Section.STRENGTH_ID })
        }
        assertThrows(IllegalArgumentException::class.java) {
            appState.copy(sections = appState.sections + appState.section(Section.STRENGTH_ID))
        }
    }
}
