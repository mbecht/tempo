package com.example.tempo.ui.home

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Section 4.1's top bar: each 48dp icon must open its own dialog. */
@RunWith(AndroidJUnit4::class)
class TopBarTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun each_icon_invokes_its_own_callback() {
        val opened = mutableListOf<String>()
        composeTestRule.setContent {
            TopBar(
                onOpenAppUpdates = { opened += "updates" },
                onOpenFaq = { opened += "faq" },
                onOpenSettings = { opened += "settings" },
            )
        }

        composeTestRule.onNodeWithContentDescription("App updates").performClick()
        composeTestRule.onNodeWithContentDescription("FAQ").performClick()
        composeTestRule.onNodeWithContentDescription("Settings").performClick()

        assertEquals(listOf("updates", "faq", "settings"), opened)
    }
}
