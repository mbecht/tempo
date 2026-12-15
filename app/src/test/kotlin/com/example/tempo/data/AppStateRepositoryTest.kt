package com.example.tempo.data

import app.cash.turbine.test
import com.example.tempo.domain.FakeClock
import com.example.tempo.domain.Phase
import com.example.tempo.domain.SectionType
import com.example.tempo.domain.Settings
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class AppStateRepositoryTest {
    private val now = Instant.parse("2026-01-01T00:00:00Z")

    @Test
    fun `first launch exposes the default state for every section`() =
        runTest {
            val repository = AppStateRepository(FakeDataStore(null), FakeClock(now))

            repository.appState.test {
                val state = awaitItem()
                SectionType.entries.forEach { section ->
                    val sectionState = state.sections.getValue(section)
                    assertEquals(1, sectionState.level)
                    assertEquals(0, sectionState.dialSegments)
                    assertEquals(0, sectionState.streak)
                    assertEquals(Phase.WINDOW, sectionState.phase)
                }
            }
        }

    @Test
    fun `reading persists the advanced state so a later read sees the catch-up`() =
        runTest {
            val dataStore = FakeDataStore<com.example.tempo.domain.AppState?>(null)
            val clock = FakeClock(now)
            val repository = AppStateRepository(dataStore, clock)

            // First read creates and persists the initial state.
            repository.appState.test { awaitItem() }

            // Move far past the default 3-day window without completing anything.
            clock.advanceBy(Duration.ofDays(10))
            repository.appState.test { awaitItem() }

            // The catch-up must have been written back, not just computed in memory.
            val persisted = dataStore.current
            requireNotNull(persisted)
            val strength = persisted.sections.getValue(SectionType.STRENGTH)
            assertEquals(Phase.WINDOW, strength.phase)
            assertEquals(now.plus(Duration.ofDays(9)), strength.phaseStart)
            assertEquals(0, strength.streak)
        }

    @Test
    fun `undo restores the exact previous section state when called in time`() =
        runTest {
            val dataStore = FakeDataStore<com.example.tempo.domain.AppState?>(null)
            val clock = FakeClock(now)
            val repository = AppStateRepository(dataStore, clock)

            lateinit var beforeCompletion: com.example.tempo.domain.SectionState
            repository.appState.test {
                beforeCompletion = awaitItem().sections.getValue(SectionType.CARDIO)
            }

            repository.complete(SectionType.CARDIO)
            clock.advanceBy(Duration.ofSeconds(2))

            val undone = repository.undo()
            assertTrue(undone)

            repository.appState.test {
                val restored = awaitItem().sections.getValue(SectionType.CARDIO)
                assertEquals(beforeCompletion, restored)
            }
        }

    @Test
    fun `undo fails once the undo window has elapsed`() =
        runTest {
            val dataStore = FakeDataStore<com.example.tempo.domain.AppState?>(null)
            val clock = FakeClock(now)
            val repository = AppStateRepository(dataStore, clock)

            repository.appState.test { awaitItem() }
            repository.complete(SectionType.FOCUS)

            clock.advanceBy(AppStateRepository.UNDO_WINDOW.plusSeconds(1))

            assertFalse(repository.undo())
        }

    @Test
    fun `only the most recent completion can be undone`() =
        runTest {
            val dataStore = FakeDataStore<com.example.tempo.domain.AppState?>(null)
            val clock = FakeClock(now)
            val repository = AppStateRepository(dataStore, clock)

            repository.appState.test { awaitItem() }

            repository.complete(SectionType.STRENGTH)
            val undoneOnce = repository.undo()
            assertTrue(undoneOnce)

            // Calling undo again with nothing pending must fail, not re-apply the same undo.
            assertFalse(repository.undo())
        }

    @Test
    fun `updateSettings persists and is reflected on the next read`() =
        runTest {
            val dataStore = FakeDataStore<com.example.tempo.domain.AppState?>(null)
            val clock = FakeClock(now)
            val repository = AppStateRepository(dataStore, clock)

            repository.appState.test { awaitItem() }
            repository.updateSettings { it.copy(recoveryDays = 5, windowDays = 7) }

            repository.appState.test {
                val state = awaitItem()
                assertEquals(Settings(recoveryDays = 5, windowDays = 7), state.settings)
            }
        }
}
