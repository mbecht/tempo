package com.example.tempo.ui.components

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
import com.example.tempo.ui.faq.FaqDialog
import com.example.tempo.ui.updates.AppUpdatesDialog
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Section 7's required Compose UI tests: open and close the FAQ and App Updates dialogs (sections 4.3-4.4). */
@RunWith(AndroidJUnit4::class)
class DialogsSmokeTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun faq_dialog_shows_its_title_and_closes() {
        composeTestRule.setContent {
            var dismissed by remember { mutableStateOf(false) }
            if (!dismissed) FaqDialog(onDismiss = { dismissed = true })
        }

        composeTestRule.onNodeWithText("FAQ").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Close").performClick()
        composeTestRule.onNodeWithText("FAQ").assertDoesNotExist()
    }

    @Test
    fun app_updates_dialog_shows_its_title_and_closes() {
        composeTestRule.setContent {
            var dismissed by remember { mutableStateOf(false) }
            if (!dismissed) AppUpdatesDialog(onDismiss = { dismissed = true })
        }

        composeTestRule.onNodeWithText("App Updates").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Close").performClick()
        composeTestRule.onNodeWithText("App Updates").assertDoesNotExist()
    }
}
