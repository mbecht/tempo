package com.example.tempo.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The shared dialog shell used by Settings, FAQ and App Updates (section 4.2-4.4):
 * the X icon must dismiss it, matching Phase 5's "closes with X or back" requirement.
 */
@RunWith(AndroidJUnit4::class)
class AppDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun the_close_icon_dismisses_the_dialog() {
        composeTestRule.setContent {
            var open by remember { mutableStateOf(true) }
            if (open) {
                AppDialog(title = "Test dialog", onDismiss = { open = false }) {
                    Text("Dialog body")
                }
            }
        }

        composeTestRule.onNodeWithText("Test dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dialog body").assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Close").performClick()

        composeTestRule.onNodeWithText("Dialog body").assertDoesNotExist()
    }
}
