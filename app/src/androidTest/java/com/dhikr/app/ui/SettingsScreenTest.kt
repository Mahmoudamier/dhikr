package com.dhikr.app.ui

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhikr.app.DhikrApp
import com.dhikr.app.MainActivity
import com.dhikr.app.data.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Settings page: the Hijri preview shows the countdown to the next occasion, the contact row is
 * present, and the redesigned default-target picker keeps its selection semantics.
 */
@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val app: DhikrApp get() = ApplicationProvider.getApplicationContext()

    @Before
    fun resetSettings() {
        runBlocking { app.graph.settingsRepository.resetToDefaults() }
        composeRule.waitForIdle()
    }

    private fun settingsNow() = runBlocking { SettingsRepository(app).settings.first() }

    private fun openSettings() {
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("التذكيرات").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
    }

    private fun textOf(tag: String): String =
        composeRule.onNodeWithTag(tag).fetchSemanticsNode()
            .config[SemanticsProperties.Text].joinToString("") { it.text }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForSnackbarToClear() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("تم تعيين الهدف الافتراضي", substring = true)
                .fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitForIdle()
    }

    @Test
    fun hijriPreviewShowsTheCountdownToTheNextOccasion() {
        openSettings()
        // Hidden by default: no countdown line either.
        assertTrue(composeRule.onAllNodesWithTag("hijri_occasion").fetchSemanticsNodes().isEmpty())

        runBlocking { app.graph.settingsRepository.setShowHijriDate(true) }
        waitForTag("hijri_occasion")
        composeRule.onNodeWithTag("hijri_occasion").performScrollTo()

        val text = textOf("hijri_occasion")
        val pattern = Regex("^(باقي .+ (أيام|يوم) على .+|اليوم: .+|غدًا: .+|بعد غد: .+)$")
        assertTrue("unexpected countdown: $text", pattern.matches(text))
    }

    @Test
    fun contactRowIsPresentInItsOwnSection() {
        openSettings()
        composeRule.onNodeWithText("تواصل معنا").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_contact").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("إرسال ملاحظة أو اقتراح").assertIsDisplayed()
        assertTrue(com.dhikr.app.ui.screens.CONTACT_FORM_URL.startsWith("https://forms.gle/"))
    }

    @Test
    fun defaultTargetDialogOffersTilesAndSavesPresetCustomAndNoTarget() {
        openSettings()
        composeRule.onNodeWithTag("settings_default_target").performScrollTo().performClick()
        waitForTag("target_option_33")

        // All five choices are visible tiles; the current value (33) starts selected.
        composeRule.onNodeWithTag("target_option_33").assertIsSelected()
        composeRule.onNodeWithTag("target_option_100").assertIsDisplayed()
        composeRule.onNodeWithTag("target_option_1000").assertIsDisplayed()
        composeRule.onNodeWithTag("target_option_none").assertIsDisplayed()
        composeRule.onNodeWithTag("target_option_custom").assertIsDisplayed()

        // Preset: 1000.
        composeRule.onNodeWithTag("target_option_1000").performClick()
        composeRule.onNodeWithTag("target_option_1000").assertIsSelected()
        composeRule.onNodeWithText("اعتماد").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { settingsNow().defaultTarget == 1000 }
        waitForSnackbarToClear()

        // Custom: 313 typed with Latin digits is stored as 313.
        composeRule.onNodeWithTag("settings_default_target").performScrollTo().performClick()
        waitForTag("target_option_custom")
        composeRule.onNodeWithTag("target_option_custom").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasSetTextAction()).performTextInput("313")
        composeRule.onNodeWithText("اعتماد").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { settingsNow().defaultTarget == 313 }
        waitForSnackbarToClear()

        // No target.
        composeRule.onNodeWithTag("settings_default_target").performScrollTo().performClick()
        waitForTag("target_option_none")
        composeRule.onNodeWithTag("target_option_none").performClick()
        composeRule.onNodeWithText("اعتماد").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { settingsNow().defaultTarget == null }
        assertNull(settingsNow().defaultTarget)
    }

    @Test
    fun newThemesAreAvailableInTheThemePicker() {
        openSettings()
        composeRule.onNodeWithText("ثيم المسبحة").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("الثيمات").fetchSemanticsNodes().isNotEmpty()
        }
        // The grid is lazy, so scroll each new theme into view before asserting it.
        for (title in listOf("ليلي", "ورد", "بحري", "رملي")) {
            composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(title))
            composeRule.onNodeWithText(title).assertIsDisplayed()
        }
        assertEquals(10, com.dhikr.app.data.TasbeehTheme.entries.size)
    }
}
