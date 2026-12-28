package com.dhikr.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhikr.app.DhikrApp
import com.dhikr.app.MainActivity
import com.dhikr.app.data.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Android 13+ notification permission: turning a reminder on explains why the permission is needed
 * before the system prompt is shown, and cancelling keeps the reminder off.
 *
 * The test only runs when POST_NOTIFICATIONS is not granted yet (fresh install); on a device where
 * it is already granted the scenario cannot occur and the test is skipped.
 */
@RunWith(AndroidJUnit4::class)
class ReminderPermissionTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val app: DhikrApp get() = ApplicationProvider.getApplicationContext()

    @Before
    fun resetSettings() {
        runBlocking { app.graph.settingsRepository.resetToDefaults() }
        composeRule.waitForIdle()
    }

    @Test
    fun enablingAReminderWithoutPermissionExplainsWhyFirstAndCancellingKeepsItOff() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        val granted = ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        assumeTrue("POST_NOTIFICATIONS already granted on this device", !granted)

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("التذكيرات").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("reminder_switch_morning").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("السماح بالإشعارات؟").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("ليصلك تذكير أذكار الصباح", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("إلغاء").performClick()
        composeRule.waitForIdle()

        val settings = runBlocking { SettingsRepository(app).settings.first() }
        assertFalse(settings.reminderMorningEnabled)
        assertTrue(composeRule.onAllNodesWithTag("reminder_time_morning").fetchSemanticsNodes().isEmpty())
    }
}
