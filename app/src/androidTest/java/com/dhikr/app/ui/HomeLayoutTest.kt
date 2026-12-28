package com.dhikr.app.ui

import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhikr.app.DhikrApp
import com.dhikr.app.MainActivity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * Layout checks for the home screen: no wordmark, one centred visual axis for title, linked dhikr,
 * medallion and hint, and a generous vertical gap between the medallion and the hint.
 */
@RunWith(AndroidJUnit4::class)
class HomeLayoutTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val app: DhikrApp get() = ApplicationProvider.getApplicationContext()

    @Before
    fun resetHome() {
        runBlocking {
            app.graph.repository.startNewSession(null)
            app.graph.settingsRepository.resetToDefaults()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasTestTag("tasbeeh_tap_area")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
    }

    private fun centerX(tag: String): Float =
        composeRule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center.x

    private fun assertCenteredOnSameAxis(tag: String, axis: Float) {
        val delta = abs(centerX(tag) - axis)
        assertTrue("$tag is off the centre axis by $delta px", delta <= 2f)
    }

    @Test
    fun homeTopBarHasNoWordmarkAndKeepsItsActions() {
        // The "ذِكر" logo is gone from the home screen.
        assertTrue(composeRule.onAllNodesWithText("ذِكر").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("وضع الذكر").assertExists()
        composeRule.onNodeWithContentDescription("المزيد من الخيارات").assertExists()
    }

    @Test
    fun hintSitsCentredBelowTheMedallionWithAGenerousGap() {
        val density = composeRule.density.density
        val area = composeRule.onNodeWithTag("tasbeeh_tap_area").fetchSemanticsNode().boundsInRoot
        val visual = composeRule.onNodeWithTag("tasbeeh_visual").fetchSemanticsNode().boundsInRoot
        val hint = composeRule.onNodeWithTag("tasbeeh_hint").fetchSemanticsNode().boundsInRoot

        assertTrue("medallion off centre: ${visual.center.x} vs ${area.center.x}", abs(visual.center.x - area.center.x) <= 2f)
        assertTrue("hint off centre: ${hint.center.x} vs ${area.center.x}", abs(hint.center.x - area.center.x) <= 2f)

        val gapDp = (hint.top - visual.bottom) / density
        assertTrue("vertical gap between medallion and hint is only $gapDp dp", gapDp >= 36f)
        assertTrue("hint should be below the medallion", hint.top >= visual.bottom)
    }

    @Test
    fun linkedDhikrNameTextAndHintShareOneCentredAxis() {
        runBlocking {
            app.graph.repository.applyDhikrGoal("morning:5", "دعاء الحفظ", "أذكار الصباح", 3)
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasTestTag("linked_dhikr_card")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        val axis = composeRule.onNodeWithTag("tasbeeh_tap_area").fetchSemanticsNode().boundsInRoot.center.x
        assertCenteredOnSameAxis("linked_dhikr_card", axis)
        assertCenteredOnSameAxis("tasbeeh_visual", axis)
        assertCenteredOnSameAxis("tasbeeh_hint", axis)
    }

    @Test
    fun linkedCardTitleTextIsCenteredOnTheCounterAxis() {
        runBlocking {
            app.graph.repository.applyDhikrGoal("morning:5", "دعاء الحفظ", "أذكار الصباح", 3)
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasTestTag("linked_dhikr_card")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        val axis = composeRule.onNodeWithTag("tasbeeh_tap_area").fetchSemanticsNode().boundsInRoot.center.x
        val titleBounds = composeRule.onNodeWithText("دعاء الحفظ").fetchSemanticsNode().boundsInRoot
        assertTrue("dhikr title off centre by ${abs(titleBounds.center.x - axis)} px", abs(titleBounds.center.x - axis) <= 2f)

        // The dhikr text itself is a full-width centred block on the same axis.
        val textNode = composeRule.onAllNodesWithText("بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ", substring = true)[0]
            .fetchSemanticsNode().boundsInRoot
        assertTrue("dhikr text off centre by ${abs(textNode.center.x - axis)} px", abs(textNode.center.x - axis) <= 2f)
    }

    @Test
    fun titleAndDescriptionAreCenteredWhenShown() {
        runBlocking {
            app.graph.repository.updateTitleAndDescription("ورد الصباح", "بعد صلاة الفجر")
            app.graph.settingsRepository.setShowTitle(true)
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("ورد الصباح").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        val axis = composeRule.onNodeWithTag("tasbeeh_tap_area").fetchSemanticsNode().boundsInRoot.center.x
        assertCenteredOnSameAxis("home_title", axis)
        val description = composeRule.onNodeWithText("بعد صلاة الفجر", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertTrue("description off centre by ${abs(description.center.x - axis)} px", abs(description.center.x - axis) <= 2f)
    }

    @Test
    fun reachingTheGoalOffersTheNextDhikr() {
        runBlocking {
            app.graph.repository.applyDhikrGoal("morning:5", "دعاء الحفظ", "أذكار الصباح", 3)
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasTestTag("linked_dhikr_card")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        val area = composeRule.onNodeWithTag("tasbeeh_tap_area")
        repeat(3) {
            area.performTouchInput { click(center) }
            composeRule.waitForIdle()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("بلغت الهدف").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("الذكر التالي").assertExists()

        composeRule.onNodeWithTag("linked_dhikr_next").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            app.graph.repository.active.value.dhikrId == "morning:6"
        }
        assertEquals(10, app.graph.repository.active.value.target)
    }
}
