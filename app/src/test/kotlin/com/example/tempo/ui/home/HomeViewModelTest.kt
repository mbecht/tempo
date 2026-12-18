package com.example.tempo.ui.home

import com.example.tempo.MainDispatcherRule
import com.example.tempo.data.AppStateRepository
import com.example.tempo.data.FakeDataStore
import com.example.tempo.domain.AppState
import com.example.tempo.domain.FakeClock
import com.example.tempo.domain.Phase
import com.example.tempo.domain.Section
import com.example.tempo.domain.SectionId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = Instant.parse("2026-01-01T00:00:00Z")

    private fun newViewModel(clock: FakeClock = FakeClock(now)): HomeViewModel {
        val repository = AppStateRepository(FakeDataStore<AppState?>(null), clock)
        return HomeViewModel(repository, clock)
    }

    @Test
    fun `initial ui state reflects first launch for all three sections`() =
        runTest(mainDispatcherRule.dispatcher) {
            val viewModel = newViewModel()
            val collectJob = launch { viewModel.uiState.collect {} }
            runCurrent()

            val state = viewModel.uiState.value
            assertEquals(3, state.sections.size)
            state.sections.forEach { section ->
                assertEquals(1, section.level)
                assertEquals(0, section.streak)
                assertEquals(Phase.WINDOW, section.phase)
            }

            collectJob.cancel()
        }

    @Test
    fun `completing a section updates ui state and emits a completion event`() =
        runTest(mainDispatcherRule.dispatcher) {
            val viewModel = newViewModel()
            val collectJob = launch { viewModel.uiState.collect {} }
            val emittedEvents = mutableListOf<SectionId>()
            val eventsJob = launch { viewModel.completionEvents.collect { emittedEvents.add(it) } }
            runCurrent()

            viewModel.completeSection(Section.STRENGTH_ID)
            runCurrent()

            assertEquals(listOf(Section.STRENGTH_ID), emittedEvents)
            val strength = viewModel.uiState.value.sections.first { it.id == Section.STRENGTH_ID }
            assertEquals(Phase.REST, strength.phase)
            assertEquals(1, strength.streak)

            collectJob.cancel()
            eventsJob.cancel()
        }

    @Test
    fun `undo restores the section after a completion`() =
        runTest(mainDispatcherRule.dispatcher) {
            val viewModel = newViewModel()
            val collectJob = launch { viewModel.uiState.collect {} }
            runCurrent()

            viewModel.completeSection(Section.CARDIO_ID)
            runCurrent()
            val afterComplete = viewModel.uiState.value.sections.first { it.id == Section.CARDIO_ID }
            assertEquals(Phase.REST, afterComplete.phase)

            viewModel.undo()
            runCurrent()
            val afterUndo = viewModel.uiState.value.sections.first { it.id == Section.CARDIO_ID }
            assertEquals(Phase.WINDOW, afterUndo.phase)
            assertEquals(0, afterUndo.streak)

            collectJob.cancel()
        }

    @Test
    fun `canUndo is set right after completion and clears once the undo window elapses`() =
        runTest(mainDispatcherRule.dispatcher) {
            val clock = FakeClock(now)
            val viewModel = newViewModel(clock)
            val collectJob = launch { viewModel.uiState.collect {} }
            runCurrent()

            viewModel.completeSection(Section.CARDIO_ID)
            runCurrent()
            val justCompleted = viewModel.uiState.value.sections.first { it.id == Section.CARDIO_ID }
            assertTrue(justCompleted.canUndo)

            val pastWindow = AppStateRepository.UNDO_WINDOW.plusSeconds(1)
            clock.advanceBy(pastWindow)
            advanceTimeBy(pastWindow.toMillis())
            runCurrent()

            val expired = viewModel.uiState.value.sections.first { it.id == Section.CARDIO_ID }
            assertFalse(expired.canUndo)

            collectJob.cancel()
        }
}
