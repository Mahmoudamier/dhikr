package com.dhikr.app.reminder

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhikr.app.DhikrApp
import com.dhikr.app.MainActivity
import com.dhikr.app.data.AdhkarPeriod
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Tapping a reminder notification opens the app directly on the matching wird page. */
@RunWith(AndroidJUnit4::class)
class ReminderDeepLinkTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val app: DhikrApp get() = ApplicationProvider.getApplicationContext()

    @Before
    fun resetHome() {
        runBlocking { app.graph.repository.startNewSession(null) }
    }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun coldLaunchFromEveningReminderOpensEveningWird() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(MainActivity.EXTRA_OPEN_PERIOD, AdhkarPeriod.EVENING.key)
        }
        ActivityScenario.launch<MainActivity>(intent).use {
            waitForTag("adhkar_card_evening:1")
            composeRule.onNodeWithTag("adhkar_card_evening:1").assertExists()
        }
    }

    @Test
    fun warmNotificationIntentSwitchesTheOpenAdhkarPageToTheRequestedWird() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            waitForTag("tasbeeh_tap_area")
            composeRule.onNodeWithTag("nav_adhkar").performClick()
            waitForTag("adhkar_card_morning:1")

            // The user is on the morning wird; an evening reminder arrives while the app is open.
            scenario.onActivity { activity ->
                activity.onNewIntent(
                    Intent(activity, MainActivity::class.java).apply {
                        putExtra(MainActivity.EXTRA_OPEN_PERIOD, AdhkarPeriod.EVENING.key)
                    }
                )
            }
            waitForTag("adhkar_card_evening:1")
        }
    }

    @Test
    fun unknownOrMiscPeriodFallsBackToTheAdhkarPageWithoutChangingTheWird() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(MainActivity.EXTRA_OPEN_PERIOD, AdhkarPeriod.MISCELLANEOUS.key)
        }
        ActivityScenario.launch<MainActivity>(intent).use {
            // No request for a reminder-only period: the app stays on the home screen.
            waitForTag("tasbeeh_tap_area")
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodes(hasTestTag("adhkar_card_misc:1")).fetchSemanticsNodes().isEmpty()
            }
        }
    }
}
