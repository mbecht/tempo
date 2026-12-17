package com.example.tempo.data

import app.cash.turbine.test
import com.example.tempo.domain.AppState
import com.example.tempo.domain.FakeClock
import com.example.tempo.domain.Phase
import com.example.tempo.domain.Section
import com.example.tempo.domain.SectionColorKey
import com.example.tempo.domain.SectionState
import com.example.tempo.domain.Settings
import com.example.tempo.notifications.NotificationRescheduler
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

private class RecordingRescheduler : NotificationRescheduler {
    val calls = mutableListOf<AppState>()

    override fun reschedule(appState: AppState) {
        calls.add(appState)
    }
}

private val BUILT_IN_IDS = setOf(Section.STRENGTH_ID, Section.CARDIO_ID, Section.FOCUS_ID)

class AppStateRepositoryTest {
    private val now = Instant.parse("2026-01-01T00:00:00Z")

    @Test
    fun `first launch exposes the default state for every section`() =
        runTest {
            val repository = AppStateRepository(FakeDataStore(null), FakeClock(now))

            repository.appState.test {
                val state = awaitItem()
                BUILT_IN_IDS.forEach { id ->
                    val sectionState = state.section(id).state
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
            val dataStore = FakeDataStore<AppState?>(null)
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
            val strength = persisted.section(Section.STRENGTH_ID).state
            assertEquals(Phase.WINDOW, strength.phase)
            assertEquals(now.plus(Duration.ofDays(9)), strength.phaseStart)
            assertEquals(0, strength.streak)
        }

    @Test
    fun `undo restores the exact previous section state when called in time`() =
        runTest {
            val dataStore = FakeDataStore<AppState?>(null)
            val clock = FakeClock(now)
            val repository = AppStateRepository(dataStore, clock)

            lateinit var beforeCompletion: SectionState
            repository.appState.test {
                beforeCompletion = awaitItem().section(Section.CARDIO_ID).state
            }

            repository.complete(Section.CARDIO_ID)
            clock.advanceBy(Duration.ofSeconds(2))

            val undone = repository.undo()
            assertTrue(undone)

            repository.appState.test {
                val restored = awaitItem().section(Section.CARDIO_ID).state
                assertEquals(beforeCompletion, restored)
            }
        }

    @Test
    fun `undo fails once the undo window has elapsed`() =
        runTest {
            val dataStore = FakeDataStore<AppState?>(null)
            val clock = FakeClock(now)
            val repository = AppStateRepository(dataStore, clock)

            repository.appState.test { awaitItem() }
            repository.complete(Section.FOCUS_ID)

            clock.advanceBy(AppStateRepository.UNDO_WINDOW.plusSeconds(1))

            assertFalse(repository.undo())
        }

    @Test
    fun `only the most recent completion can be undone`() =
        runTest {
            val dataStore = FakeDataStore<AppState?>(null)
            val clock = FakeClock(now)
            val repository = AppStateRepository(dataStore, clock)

            repository.appState.test { awaitItem() }

            repository.complete(Section.STRENGTH_ID)
            val undoneOnce = repository.undo()
            assertTrue(undoneOnce)

            // Calling undo again with nothing pending must fail, not re-apply the same undo.
            assertFalse(repository.undo())
        }

    @Test
    fun `updateSettings persists and is reflected on the next read`() =
        runTest {
            val dataStore = FakeDataStore<AppState?>(null)
            val clock = FakeClock(now)
            val repository = AppStateRepository(dataStore, clock)

            repository.appState.test { awaitItem() }
            repository.updateSettings { it.copy(recoveryDays = 5, windowDays = 7) }

            repository.appState.test {
                val state = awaitItem()
                assertEquals(Settings(recoveryDays = 5, windowDays = 7), state.settings)
            }
        }

    @Test
    fun `every mutation reschedules notifications with the latest state`() =
        runTest {
            val dataStore = FakeDataStore<AppState?>(null)
            val clock = FakeClock(now)
            val rescheduler = RecordingRescheduler()
            val repository = AppStateRepository(dataStore, clock, rescheduler)

            repository.appState.test { awaitItem() }
            assertTrue(rescheduler.calls.isNotEmpty())

            rescheduler.calls.clear()
            repository.complete(Section.STRENGTH_ID)
            assertEquals(1, rescheduler.calls.size)

            rescheduler.calls.clear()
            assertTrue(repository.undo())
            assertEquals(1, rescheduler.calls.size)

            rescheduler.calls.clear()
            repository.updateSettings { it.copy(recoveryDays = 2) }
            assertEquals(1, rescheduler.calls.size)
        }

    @Test
    fun `processWindowOpenCheck sends once per day then nothing until marked`() =
        runTest {
            val dataStore = FakeDataStore<AppState?>(null)
            val clock = FakeClock(now)
            val repository = AppStateRepository(dataStore, clock)

            repository.appState.test { awaitItem() }
            repository.updateSettings { it.copy(notifyWindowOpen = true) }

            val today = LocalDate.of(2026, 1, 1)
            val firstCheck = repository.processWindowOpenCheck(today)
            assertEquals(BUILT_IN_IDS, firstCheck.map { it.id }.toSet())

            val secondCheck = repository.processWindowOpenCheck(today)
            assertTrue(secondCheck.isEmpty())
        }

    @Test
    fun `processWindowOpenCheck does nothing while the toggle is off`() =
        runTest {
            val dataStore = FakeDataStore<AppState?>(null)
            val clock = FakeClock(now)
            val repository = AppStateRepository(dataStore, clock)

            repository.appState.test { awaitItem() }

            assertTrue(repository.processWindowOpenCheck(LocalDate.of(2026, 1, 1)).isEmpty())
        }

    @Test
    fun `processWindowOpenCheck includes the custom section`() =
        runTest {
            val dataStore = FakeDataStore<AppState?>(null)
            val clock = FakeClock(now)
            val repository = AppStateRepository(dataStore, clock)

            repository.appState.test { awaitItem() }
            repository.updateSettings { it.copy(notifyWindowOpen = true) }
            repository.addCustomSection(
                "Yoga Flow",
                SectionColorKey.AMBER,
                Duration.ofHours(4),
                Duration.ofHours(2),
                closingReminderEnabled = false,
            )

            val result = repository.processWindowOpenCheck(LocalDate.of(2026, 1, 1))
            assertTrue(result.any { it.id == Section.CUSTOM_ID })
        }

    @Test
    fun `processClosingSoonCheck combines sections due within the combine window`() =
        runTest {
            val dataStore = FakeDataStore<AppState?>(null)
            val clock = FakeClock(now)
            val repository = AppStateRepository(dataStore, clock)

            repository.appState.test { awaitItem() }
            repository.updateSettings { it.copy(notifyWindowClosingSoon = true) }

            // All three sections share the same phase timing, so their 6-hours-left marks line up exactly.
            clock.advanceBy(Duration.ofDays(3).minusHours(6))

            val result = repository.processClosingSoonCheck(LocalDate.of(2026, 1, 3))
            assertEquals(BUILT_IN_IDS, result.map { it.id }.toSet())
        }

    @Test
    fun `a closing-soon notification is not re-sent for a section already handled`() =
        runTest {
            val dataStore = FakeDataStore<AppState?>(null)
            val clock = FakeClock(now)
            val repository = AppStateRepository(dataStore, clock)

            repository.appState.test { awaitItem() }
            repository.updateSettings { it.copy(notifyWindowClosingSoon = true) }
            clock.advanceBy(Duration.ofDays(3).minusHours(6))

            val today = LocalDate.of(2026, 1, 3)
            repository.processClosingSoonCheck(today)

            assertTrue(repository.processClosingSoonCheck(today).isEmpty())
        }

    @Test
    fun `completing a section cancels its own need for a closing-soon notification`() =
        runTest {
            val dataStore = FakeDataStore<AppState?>(null)
            val clock = FakeClock(now)
            val repository = AppStateRepository(dataStore, clock)

            repository.appState.test { awaitItem() }
            repository.updateSettings { it.copy(notifyWindowClosingSoon = true) }
            clock.advanceBy(Duration.ofDays(3).minusHours(6))

            repository.complete(Section.STRENGTH_ID)

            val result = repository.processClosingSoonCheck(LocalDate.of(2026, 1, 3))
            assertEquals(setOf(Section.CARDIO_ID, Section.FOCUS_ID), result.map { it.id }.toSet())
        }

    @Test
    fun `the custom section never receives the built-in 6-hour warning`() =
        runTest {
            val dataStore = FakeDataStore<AppState?>(null)
            val clock = FakeClock(now)
            val repository = AppStateRepository(dataStore, clock)

            repository.appState.test { awaitItem() }
            repository.updateSettings { it.copy(notifyWindowClosingSoon = true) }
            repository.addCustomSection(
                "Yoga Flow",
                SectionColorKey.AMBER,
                Duration.ofHours(6),
                Duration.ofHours(2),
                closingReminderEnabled = true,
            )
            clock.advanceBy(Duration.ofHours(6).minusMinutes(1))

            val result = repository.processClosingSoonCheck(LocalDate.of(2026, 1, 1))
            assertTrue(result.none { it.id == Section.CUSTOM_ID })
        }

    @Test
    fun `processClosingSoonCheck does not exceed the daily cap but still marks sections handled`() =
        runTest {
            val dataStore = FakeDataStore<AppState?>(null)
            val clock = FakeClock(now)
            val repository = AppStateRepository(dataStore, clock)

            repository.appState.test { awaitItem() }
            repository.updateSettings { it.copy(notifyWindowClosingSoon = true) }

            val today = LocalDate.of(2026, 1, 3)
            // Pretend the shared daily cap (4) has already been reached today.
            dataStore.updateData { stored ->
                val state = requireNotNull(stored)
                state.copy(
                    notificationBookkeeping =
                        state.notificationBookkeeping.copy(
                            closingSoonNotificationDate = today,
                            closingSoonNotificationCount = 4,
                        ),
                )
            }

            clock.advanceBy(Duration.ofDays(3).minusHours(6))
            val result = repository.processClosingSoonCheck(today)

            assertTrue(result.isEmpty())
            val persisted = requireNotNull(dataStore.current)
            assertTrue(persisted.section(Section.STRENGTH_ID).state.closingSoonNotified)
        }

    @Test
    fun `addCustomSection puts it above Strength, updateCustomSection edits it, deleteCustomSection removes it`() =
        runTest {
            val dataStore = FakeDataStore<AppState?>(null)
            val clock = FakeClock(now)
            val repository = AppStateRepository(dataStore, clock)

            repository.appState.test { awaitItem() }
            repository.addCustomSection(
                "Yoga Flow",
                SectionColorKey.AMBER,
                Duration.ofHours(4),
                Duration.ofHours(2),
                closingReminderEnabled = false,
            )

            repository.appState.test {
                val state = awaitItem()
                assertEquals(Section.CUSTOM_ID, state.sections.first().id)
                assertEquals("Yoga Flow", state.customSection()?.name)
            }

            repository.updateCustomSection(
                "Yoga Flow 2",
                SectionColorKey.SKY,
                Duration.ofHours(8),
                Duration.ofHours(3),
                closingReminderEnabled = true,
            )
            repository.appState.test {
                val custom = requireNotNull(awaitItem().customSection())
                assertEquals("Yoga Flow 2", custom.name)
                assertEquals(SectionColorKey.SKY, custom.colorKey)
                assertTrue(custom.closingReminderEnabled)
                // Mid-phase: the current window's own duration doesn't change, only the stored setting.
                assertEquals(Duration.ofHours(4), custom.state.phaseDuration)
                assertEquals(Duration.ofHours(8), custom.windowDuration)
            }

            repository.deleteCustomSection()
            repository.appState.test {
                assertNull(awaitItem().customSection())
            }
        }
}
