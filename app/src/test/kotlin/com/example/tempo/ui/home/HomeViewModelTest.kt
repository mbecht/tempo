package com.example.tempo.ui.home

import com.example.tempo.MainDispatcherRule
import com.example.tempo.data.AppStateRepository
import com.example.tempo.data.FakeDataStore
import com.example.tempo.domain.AppState
import com.example.tempo.domain.FakeClock
import com.example.tempo.domain.Phase
import com.example.tempo.domain.SectionType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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
            val emittedEvents = mutableListOf<SectionType>()
            val eventsJob = launch { viewModel.completionEvents.collect { emittedEvents.add(it) } }
            runCurrent()

            viewModel.completeSection(SectionType.STRENGTH)
            runCurrent()

            assertEquals(listOf(SectionType.STRENGTH), emittedEvents)
            val strength = viewModel.uiState.value.sections.first { it.type == SectionType.STRENGTH }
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

            viewModel.completeSection(SectionType.CARDIO)
            runCurrent()
            val afterComplete = viewModel.uiState.value.sections.first { it.type == SectionType.CARDIO }
            assertEquals(Phase.REST, afterComplete.phase)

            viewModel.undo()
            runCurrent()
            val afterUndo = viewModel.uiState.value.sections.first { it.type == SectionType.CARDIO }
            assertEquals(Phase.WINDOW, afterUndo.phase)
            assertEquals(0, afterUndo.streak)

            collectJob.cancel()
        }
}
