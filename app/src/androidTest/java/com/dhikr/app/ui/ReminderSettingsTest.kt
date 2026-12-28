package com.dhikr.app.ui

import android.Manifest
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.dhikr.app.DhikrApp
import com.dhikr.app.MainActivity
import com.dhikr.app.data.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/**
 * Settings → التذكيرات: independent toggles, per-reminder time picker, persistence and reset.
 * The notification permission is granted by [permissionRule] so the toggles apply immediately; the
 * rationale / denial flows are exercised separately.
 */
@RunWith(AndroidJUnit4::class)
class ReminderSettingsTest {

    private val permissionRule: GrantPermissionRule =
        GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(permissionRule).around(composeRule)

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

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /**
     * Snackbars sit at the bottom of the screen and swallow taps on whatever is under them. After
     * an action that shows one, wait for it to time out before tapping the next row (which
     * `performScrollTo` brings to the bottom edge, right behind the snackbar).
     */
    private fun waitForSnackbarToClear() {
        val prefixes = listOf("تم تفعيل", "تم إيقاف", "تم ضبط وقت")
        composeRule.waitUntil(timeoutMillis = 10_000) {
            prefixes.all { prefix ->
                composeRule.onAllNodesWithText(prefix, substring = true).fetchSemanticsNodes().isEmpty()
            }
        }
        composeRule.waitForIdle()
    }

    private fun textOf(tag: String): String =
        composeRule.onNodeWithTag(tag).fetchSemanticsNode()
            .config[SemanticsProperties.Text].joinToString("") { it.text }

    @Test
    fun remindersAreOffByDefaultAndEachHasItsOwnToggleAndTime() {
        openSettings()
        val initial = settingsNow()
        assertFalse(initial.reminderMorningEnabled)
        assertFalse(initial.reminderEveningEnabled)
        assertEquals(390, initial.reminderMorningMinute)
        assertEquals(1080, initial.reminderEveningMinute)
        // Disabled reminders show no time row.
        assertTrue(composeRule.onAllNodesWithTag("reminder_time_morning").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("reminder_time_evening").fetchSemanticsNodes().isEmpty())

        // Morning: turn on, then move the time from 6:30 to 6:45 ص.
        composeRule.onNodeWithTag("reminder_switch_morning").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { settingsNow().reminderMorningEnabled }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("reminder_time_morning").fetchSemanticsNodes().isNotEmpty()
        }
        waitForText("يوميًا الساعة ٦:٣٠ ص")
        assertFalse("evening must stay independent", settingsNow().reminderEveningEnabled)
        waitForSnackbarToClear()

        composeRule.onNodeWithTag("reminder_time_morning").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("time_preview").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals("٦:٣٠ ص", textOf("time_preview"))
        composeRule.onNodeWithTag("time_minute_up").performClick()
        composeRule.onNodeWithTag("time_minute_up").performClick()
        assertEquals("٦:٣٢ ص", textOf("time_preview"))
        composeRule.onNodeWithTag("time_quick_45").performClick()
        assertEquals("٦:٤٥ ص", textOf("time_preview"))
        composeRule.onNodeWithTag("time_confirm").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { settingsNow().reminderMorningMinute == 405 }
        waitForText("يوميًا الساعة ٦:٤٥ ص")
        waitForSnackbarToClear()

        // Evening: turn on, then move the time from 6:00 م to 7:15 م.
        composeRule.onNodeWithTag("reminder_switch_evening").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { settingsNow().reminderEveningEnabled }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("reminder_time_evening").fetchSemanticsNodes().isNotEmpty()
        }
        waitForText("يوميًا الساعة ٦:٠٠ م")
        waitForSnackbarToClear()

        composeRule.onNodeWithTag("reminder_time_evening").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("time_preview").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals("٦:٠٠ م", textOf("time_preview"))
        composeRule.onNodeWithTag("time_hour_up").performClick()
        composeRule.onNodeWithTag("time_quick_15").performClick()
        assertEquals("٧:١٥ م", textOf("time_preview"))
        composeRule.onNodeWithTag("time_confirm").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { settingsNow().reminderEveningMinute == 19 * 60 + 15 }
        waitForText("يوميًا الساعة ٧:١٥ م")
        waitForSnackbarToClear()

        // Both settings are persisted in DataStore, so they survive an app restart.
        val persisted = settingsNow()
        assertTrue(persisted.reminderMorningEnabled)
        assertTrue(persisted.reminderEveningEnabled)
        assertEquals(405, persisted.reminderMorningMinute)
        assertEquals(1155, persisted.reminderEveningMinute)

        // Turning the morning reminder off keeps the evening one untouched and hides its time row.
        composeRule.onNodeWithTag("reminder_switch_morning").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { !settingsNow().reminderMorningEnabled }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("reminder_time_morning").fetchSemanticsNodes().isEmpty()
        }
        assertTrue(settingsNow().reminderEveningEnabled)
    }

    @Test
    fun cancellingTheTimePickerKeepsThePreviousTime() {
        openSettings()
        composeRule.onNodeWithTag("reminder_switch_morning").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { settingsNow().reminderMorningEnabled }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("reminder_time_morning").fetchSemanticsNodes().isNotEmpty()
        }
        waitForSnackbarToClear()
        composeRule.onNodeWithTag("reminder_time_morning").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("time_preview").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("time_hour_up").performClick()
        composeRule.onNodeWithTag("time_quick_15").performClick()
        composeRule.onNodeWithText("إلغاء").performClick()
        composeRule.waitForIdle()

        assertEquals(390, settingsNow().reminderMorningMinute)
        waitForText("يوميًا الساعة ٦:٣٠ ص")
    }

    @Test
    fun resettingSettingsTurnsRemindersOffAndRestoresTheirTimes() {
        runBlocking {
            app.graph.settingsRepository.setReminderEnabled(com.dhikr.app.data.AdhkarPeriod.MORNING, true)
            app.graph.settingsRepository.setReminderMinute(com.dhikr.app.data.AdhkarPeriod.MORNING, 400)
        }
        openSettings()
        composeRule.onNodeWithText("إعادة ضبط الإعدادات").performScrollTo().performClick()
        waitForText("إعادة ضبط الإعدادات؟")
        composeRule.onNodeWithText("إعادة الضبط").performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            val now = settingsNow()
            !now.reminderMorningEnabled && !now.reminderEveningEnabled && now.reminderMorningMinute == 390
        }
        assertTrue(composeRule.onAllNodesWithTag("reminder_time_morning").fetchSemanticsNodes().isEmpty())
    }
}
