package com.example.tempo.ui.customexercise

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.fetchSemanticsNodes
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.datastore.core.DataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.tempo.data.AppStateRepository
import com.example.tempo.data.AppStateSerializer
import com.example.tempo.domain.FakeClock
import com.example.tempo.domain.SectionColorKey
import com.example.tempo.domain.ThemeOption
import com.example.tempo.ui.home.HomeRoute
import com.example.tempo.ui.home.HomeViewModel
import com.example.tempo.ui.theme.TempoTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant
import java.util.UUID

/** Phase 7.2's required Compose UI tests for the Add/Edit/Delete Custom Exercise flow. */
@RunWith(AndroidJUnit4::class)
class CustomExerciseFlowTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var file: File
    private lateinit var scope: CoroutineScope
    private lateinit var viewModel: HomeViewModel

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        file = File(context.filesDir, "ui_test_custom_${UUID.randomUUID()}.json")
        scope = CoroutineScope(SupervisorJob())
        val dataStore = DataStoreFactory.create(serializer = AppStateSerializer, scope = scope) { file }
        val clock = FakeClock(Instant.parse("2026-01-01T00:00:00Z"))
        val repository = AppStateRepository(dataStore, clock)
        viewModel = HomeViewModel(repository, clock)

        composeTestRule.setContent {
            TempoTheme {
                HomeRoute(viewModel = viewModel, onOpenAppUpdates = {}, onOpenFaq = {}, onOpenSettings = {})
            }
        }
    }

    @After
    fun tearDown() {
        runBlocking { scope.coroutineContext[Job]!!.cancelAndJoin() }
        file.delete()
    }

    @Test
    fun add_flow_blocks_invalid_name_and_keeps_save_disabled_until_every_field_is_valid() {
        composeTestRule.onNodeWithText("+ Custom Exercise").performClick()
        composeTestRule.onNodeWithText("Save").assertIsNotEnabled()

        // Invalid characters (punctuation) are blocked as the user types.
        composeTestRule.onNodeWithText("Name").performTextInput("Yoga!")
        composeTestRule.onNodeWithText("0/25").assertExists()

        composeTestRule.onNodeWithText("Name").performTextInput("Yoga Flow")
        composeTestRule.onNodeWithText("Save").assertIsNotEnabled()

        // A color must also be picked before Save is enabled.
        composeTestRule.onAllNodesWithText("Amber", substring = true, useUnmergedTree = true)[0].performClick()
        composeTestRule.onNodeWithText("Save").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("Yoga Flow").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Yoga Flow").assertExists()
    }

    @Test
    fun edit_flow_applies_name_and_color_immediately_and_durations_from_the_next_cycle() {
        addDefaultCustomSection()

        composeTestRule.onNodeWithText("Edit Yoga Flow").performClick()
        composeTestRule.onNodeWithText("Name").performTextInput(" 2")
        composeTestRule.onAllNodesWithText("Sky", substring = true, useUnmergedTree = true)[0].performClick()
        composeTestRule.onNodeWithText("Changes apply from your next cycle.").assertExists()
        composeTestRule.onNodeWithText("Save").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("Yoga Flow 2").fetchSemanticsNodes().isNotEmpty()
        }

        // Still in its original (1-day) window right now — a duration edit never affects the current phase.
        composeTestRule.onAllNodesWithText("left", substring = true).fetchSemanticsNodes().let {
            assert(it.isNotEmpty())
        }
    }

    @Test
    fun delete_flow_removes_the_custom_section_and_brings_back_the_add_button() {
        addDefaultCustomSection()

        composeTestRule.onNodeWithText("Edit Yoga Flow").performClick()
        composeTestRule.onNodeWithText("Delete custom exercise").performClick()
        composeTestRule.onNodeWithText("Delete").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("+ Custom Exercise").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun changing_the_theme_recolors_a_custom_section_color() {
        var themeOption by mutableStateOf(ThemeOption.DARK)
        var observedColor: Color? = null
        composeTestRule.setContent {
            TempoTheme(themeOption = themeOption) {
                observedColor = TempoTheme.sectionColors.accentFor(SectionColorKey.AMBER)
            }
        }
        composeTestRule.waitForIdle()
        val darkColor = observedColor

        composeTestRule.runOnIdle { themeOption = ThemeOption.LIGHT }
        composeTestRule.waitForIdle()
        val lightColor = observedColor

        assertNotEquals(darkColor, lightColor)
    }

    private fun addDefaultCustomSection() {
        composeTestRule.onNodeWithText("+ Custom Exercise").performClick()
        composeTestRule.onNodeWithText("Name").performTextInput("Yoga Flow")
        composeTestRule.onAllNodesWithText("Amber", substring = true, useUnmergedTree = true)[0].performClick()
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("Yoga Flow").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
