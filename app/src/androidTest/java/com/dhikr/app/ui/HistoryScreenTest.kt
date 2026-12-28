package com.dhikr.app.ui

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhikr.app.DhikrApp
import com.dhikr.app.MainActivity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** End-to-end checks of the history page: clear-all with confirmation and single-item delete. */
@RunWith(AndroidJUnit4::class)
class HistoryScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val app: DhikrApp get() = ApplicationProvider.getApplicationContext()

    @Before
    fun seedTwoSessions() {
        runBlocking {
            val repo = app.graph.repository
            // A previous test may leave an unlinked live counter with progress behind; flush it
            // into history first, then wipe everything so seeding always starts from zero.
            repo.startNewSession(null)
            repo.clearHistory()
            repo.startNewSession(null)
            repeat(4) { repo.increment() }
            repo.saveSession("جلسة أولى", "اختبار", asNew = true)
            repo.startNewSession(null)
            repeat(6) { repo.increment() }
            repo.saveSession("جلسة ثانية", "اختبار", asNew = true)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        waitForSessions(2)
    }

    private fun sessionCount(): Int = runBlocking { app.graph.repository.sessions.first().size }

    private fun waitForSessions(expected: Int) {
        composeRule.waitUntil(timeoutMillis = 10_000) { sessionCount() == expected }
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun openHistory() {
        composeRule.onNodeWithTag("nav_history").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasTestTag("history_clear")).fetchSemanticsNodes().isNotEmpty()
        }
        waitForText("جلسة أولى")
    }

    @Test
    fun clearHistoryAsksForConfirmationThenEmptiesTheListAndShowsEmptyState() {
        openHistory()
        val linkedBefore = app.graph.repository.active.value.linkedSessionId
        assertEquals(6, app.graph.repository.active.value.count)
        assertTrue(linkedBefore != null)

        // Cancelling the confirmation keeps every session and the live link.
        composeRule.onNodeWithTag("history_clear").performClick()
        waitForText("مسح السجل كله؟")
        composeRule.onNodeWithText("إلغاء").performClick()
        composeRule.waitForIdle()
        assertEquals(2, sessionCount())
        assertEquals(linkedBefore, app.graph.repository.active.value.linkedSessionId)

        // Confirming deletes everything at once and shows the empty state right away.
        composeRule.onNodeWithTag("history_clear").performClick()
        waitForText("مسح الكل")
        composeRule.onNodeWithText("مسح الكل").performClick()

        waitForText("لا توجد جلسات محفوظة")
        waitForText("تم مسح السجل")
        waitForSessions(0)
        assertTrue(composeRule.onAllNodes(hasTestTag("history_clear")).fetchSemanticsNodes().isEmpty())

        // The persisted data is gone, while the live counter keeps its value without a session link.
        val active = app.graph.repository.active.value
        assertEquals(6, active.count)
        assertNull(active.linkedSessionId)
        assertEquals("جلسة ثانية", active.title)
    }

    @Test
    fun singleSessionDeleteStillWorksFromDetails() {
        openHistory()

        composeRule.onAllNodesWithText("التفاصيل")[0].performClick()
        waitForText("حذف الجلسة")
        composeRule.onNodeWithText("حذف الجلسة").performScrollTo().performClick()
        waitForText("حذف الجلسة؟")
        composeRule.onNodeWithText("حذف").performClick()

        // Deleting from the details page returns to the history list with a confirmation message.
        waitForText("تم حذف الجلسة", substring = true)
        waitForSessions(1)
        waitForText("جلسة أولى")
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("تم حذف الجلسة", substring = true).fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("جلسة ثانية").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodes(hasTestTag("history_clear")).fetchSemanticsNodes().isNotEmpty())
    }
}
