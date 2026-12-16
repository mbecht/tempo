package com.example.tempo.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.fetchSemanticsNodes
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.datastore.core.DataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.tempo.data.AppStateRepository
import com.example.tempo.data.AppStateSerializer
import com.example.tempo.domain.FakeClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant
import java.util.UUID

/**
 * Section 7's required Compose UI tests: the Settings dialog opens and closes
 * (section 4.2), and a slider change is saved (section 5 Phase 5's "settings
 * save across restarts"), verified here the same way Phase 2's persistence
 * is: a second DataStore instance pointed at the same file.
 */
@RunWith(AndroidJUnit4::class)
class SettingsDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun the_dialog_shows_its_title_and_closes() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.filesDir, "ui_test_settings_${UUID.randomUUID()}.json")
        try {
            val scope = CoroutineScope(SupervisorJob())
            val dataStore = DataStoreFactory.create(serializer = AppStateSerializer, scope = scope) { file }
            val repository = AppStateRepository(dataStore, FakeClock(Instant.parse("2026-01-01T00:00:00Z")))
            val viewModel = SettingsViewModel(repository)

            composeTestRule.setContent {
                var dismissed by remember { mutableStateOf(false) }
                if (!dismissed) SettingsDialog(viewModel = viewModel, onDismiss = { dismissed = true })
            }

            composeTestRule.onNodeWithText("Settings").assertIsDisplayed()
            composeTestRule.onNodeWithContentDescription("Close").performClick()
            composeTestRule.onNodeWithText("Settings").assertDoesNotExist()

            runBlocking { scope.coroutineContext[Job]!!.cancelAndJoin() }
        } finally {
            file.delete()
        }
    }

    @Test
    fun changing_the_recovery_slider_persists_across_a_simulated_restart() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.filesDir, "ui_test_settings_${UUID.randomUUID()}.json")
        try {
            val scope1 = CoroutineScope(SupervisorJob())
            val dataStore1 = DataStoreFactory.create(serializer = AppStateSerializer, scope = scope1) { file }
            val repository1 = AppStateRepository(dataStore1, FakeClock(Instant.parse("2026-01-01T00:00:00Z")))
            val viewModel1 = SettingsViewModel(repository1)

            composeTestRule.setContent {
                SettingsDialog(viewModel = viewModel1, onDismiss = {})
            }

            composeTestRule.onNodeWithContentDescription("Recovery period")
                .performSemanticsAction(SemanticsActions.SetProgress) { it(5f) }

            // Poll (rather than a single waitForIdle) until the new value has round-tripped
            // back from the DataStore write, since that write finishes on a background
            // dispatcher the test's idling resources don't track by themselves.
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                composeTestRule.onAllNodesWithText("5 days").fetchSemanticsNodes().isNotEmpty()
            }

            runBlocking { scope1.coroutineContext[Job]!!.cancelAndJoin() }

            val scope2 = CoroutineScope(SupervisorJob())
            val dataStore2 = DataStoreFactory.create(serializer = AppStateSerializer, scope = scope2) { file }
            val repository2 = AppStateRepository(dataStore2, FakeClock(Instant.parse("2026-01-01T00:00:00Z")))

            val reloaded = runBlocking { repository2.appState.first() }
            assertEquals(5, reloaded.settings.recoveryDays)

            runBlocking { scope2.coroutineContext[Job]!!.cancelAndJoin() }
        } finally {
            file.delete()
        }
    }
}
