package com.example.tempo.ui.home

import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.fetchSemanticsNodes
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNode
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.datastore.core.DataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.tempo.data.AppStateRepository
import com.example.tempo.data.AppStateSerializer
import com.example.tempo.domain.FakeClock
import com.example.tempo.ui.theme.TempoTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant
import java.util.UUID

/**
 * Section 7's required Compose UI tests: the Complete flow (section 4.1) and
 * the Undo flow (rule 3.6), updated for Phase 7.1's status box (the box
 * itself is the tap target now, with no separate "Complete" button).
 */
@RunWith(AndroidJUnit4::class)
class HomeScreenInteractionTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var file: File
    private lateinit var scope: CoroutineScope
    private lateinit var viewModel: HomeViewModel
    private lateinit var clock: FakeClock

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        file = File(context.filesDir, "ui_test_home_${UUID.randomUUID()}.json")
        scope = CoroutineScope(SupervisorJob())
        val dataStore = DataStoreFactory.create(serializer = AppStateSerializer, scope = scope) { file }
        clock = FakeClock(Instant.parse("2026-01-01T00:00:00Z"))
        val repository = AppStateRepository(dataStore, clock)
        viewModel = HomeViewModel(repository, clock)

        composeTestRule.setContent {
            TempoTheme {
                HomeRoute(
                    viewModel = viewModel,
                    onOpenAppUpdates = {},
                    onOpenFaq = {},
                    onOpenSettings = {},
                )
            }
        }
    }

    @After
    fun tearDown() {
        runBlocking { scope.coroutineContext[Job]!!.cancelAndJoin() }
        file.delete()
    }

    @Test
    fun completing_a_workout_moves_the_section_to_rest_and_offers_undo() {
        composeTestRule.onAllNodesWithText("Tap to complete")[0].performClick()

        // The repository's DataStore write finishes on a background dispatcher the
        // test's idling resources don't track by themselves, so poll instead of a
        // single waitForIdle.
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("Workout logged").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithText("Tap to undo").assertExists()
    }

    @Test
    fun undo_restores_the_section_to_its_workout_window() {
        composeTestRule.onAllNodesWithText("Tap to complete")[0].performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("Workout logged").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithText("Workout logged").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("Workout logged").fetchSemanticsNodes().isEmpty()
        }

        composeTestRule.onAllNodesWithText("Tap to complete")[0].assertExists()
    }

    @Test
    fun window_status_box_is_clickable_and_rest_status_box_is_not() {
        composeTestRule.onAllNodesWithText("Tap to complete")[0].performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("Workout logged").fetchSemanticsNodes().isNotEmpty()
        }

        // Still within the 30-second undo window (rule 3.6): the box stays clickable.
        composeTestRule
            .onNode(hasText("Workout logged", substring = true))
            .assertHasClickAction()

        // Past the window: the box falls back to the static, non-clickable rest copy.
        clock.advanceBy(AppStateRepository.UNDO_WINDOW.plusSeconds(1))
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("Workout complete. Rest and Recover").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule
            .onNode(hasText("Workout complete. Rest and Recover", substring = true))
            .assertHasNoClickAction()
    }
}
