package com.dhikr.app

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** End-to-end UI checks on the real MainActivity, real Room database and real DataStore. */
@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun parseArabicNumber(text: String): Int {
        val ascii = buildString {
            for (ch in text) {
                when (ch) {
                    in '٠'..'٩' -> append('0' + (ch - '٠'))
                    in '0'..'9' -> append(ch)
                }
            }
        }
        return ascii.toIntOrNull() ?: -1
    }

    private fun readCount(): Int? = runCatching {
        val node = composeRule.onNodeWithTag("tasbeeh_tap_area").fetchSemanticsNode()
        val description = node.config[SemanticsProperties.ContentDescription].first()
        parseArabicNumber(description.substringAfterLast(' '))
    }.getOrNull()

    private fun waitForCount(expected: Int) {
        composeRule.waitUntil(timeoutMillis = 10_000) { readCount() == expected }
    }

    @Test
    fun tappingTheDhikrAreaIncrementsExactlyOncePerTap() {
        composeRule.waitUntil(timeoutMillis = 10_000) { (readCount() ?: -1) >= 0 }
        val start = readCount()!!

        val area = composeRule.onNodeWithTag("tasbeeh_tap_area")
        area.performTouchInput { click(center) }
        waitForCount(start + 1)

        area.performTouchInput { click(center) }
        area.performTouchInput { click(center) }
        waitForCount(start + 3)

        assertEquals(start + 3, readCount())
    }

    @Test
    fun bottomNavigationOpensEveryScreen() {
        waitForCount(readCount() ?: 0)
        composeRule.onNodeWithTag("nav_home").assertExists()

        composeRule.onNodeWithTag("nav_adhkar").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("المعوذات").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_adhkar").assertIsSelected()

        composeRule.onNodeWithTag("nav_history").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("السجل").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_history").assertIsSelected()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("وضع الألوان").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_settings").assertIsSelected()

        // Themes is now a sub-page opened from Settings, with a back arrow instead of a tab.
        composeRule.onNodeWithText("ثيم المسبحة").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("كلاسيكي").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("رجوع").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("وضع الألوان").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            readCount() != null
        }
        composeRule.onNodeWithTag("nav_home").assertIsSelected()
    }
}
