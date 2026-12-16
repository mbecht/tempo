package com.example.tempo.ui.home

import com.example.tempo.MainDispatcherRule
import com.example.tempo.data.AppStateRepository
import com.example.tempo.data.FakeDataStore
import com.example.tempo.domain.AppState
import com.example.tempo.domain.FakeClock
import com.example.tempo.domain.SectionType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Duration
import java.time.Instant

/** Section 7's "announce level-ups and misses with a live region". */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelAnnouncementsTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = Instant.parse("2026-01-01T00:00:00Z")

    private fun newViewModel(clock: FakeClock): HomeViewModel {
        val repository = AppStateRepository(FakeDataStore<AppState?>(null), clock)
        return HomeViewModel(repository, clock)
    }

    @Test
    fun `leveling up announces it`() =
        runTest(mainDispatcherRule.dispatcher) {
            val viewModel = newViewModel(FakeClock(now))
            val collectJob = launch { viewModel.uiState.collect {} }
            val announcements = mutableListOf<String>()
            val announceJob = launch { viewModel.accessibilityAnnouncements.collect { announcements.add(it) } }
            runCurrent()

            repeat(3) {
                viewModel.completeSection(SectionType.STRENGTH)
                runCurrent()
            }

            assertTrue(announcements.any { it.contains("Strength") && it.contains("Level 2") })

            collectJob.cancel()
            announceJob.cancel()
        }

    @Test
    fun `missing a window announces it`() =
        runTest(mainDispatcherRule.dispatcher) {
            val clock = FakeClock(now)
            val viewModel = newViewModel(clock)
            val collectJob = launch { viewModel.uiState.collect {} }
            val announcements = mutableListOf<String>()
            val announceJob = launch { viewModel.accessibilityAnnouncements.collect { announcements.add(it) } }
            runCurrent()

            // Puts Strength in WINDOW with a non-zero streak and dial, so the later miss is observable.
            viewModel.completeSection(SectionType.STRENGTH)
            runCurrent()

            // Past recovery (1 day) + the next window (3 days), so that window has now expired.
            clock.advanceBy(Duration.ofDays(5))
            viewModel.onResume()
            runCurrent()

            assertTrue(announcements.any { it.contains("Strength") && it.contains("missed", ignoreCase = true) })

            collectJob.cancel()
            announceJob.cancel()
        }

    @Test
    fun `undo after a completion is not announced as a miss`() =
        runTest(mainDispatcherRule.dispatcher) {
            val viewModel = newViewModel(FakeClock(now))
            val collectJob = launch { viewModel.uiState.collect {} }
            val announcements = mutableListOf<String>()
            val announceJob = launch { viewModel.accessibilityAnnouncements.collect { announcements.add(it) } }
            runCurrent()

            viewModel.completeSection(SectionType.CARDIO)
            runCurrent()
            viewModel.undo()
            runCurrent()

            assertTrue(announcements.none { it.contains("missed", ignoreCase = true) })

            collectJob.cancel()
            announceJob.cancel()
        }
}
