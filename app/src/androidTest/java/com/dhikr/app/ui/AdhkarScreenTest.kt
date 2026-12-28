package com.dhikr.app.ui

import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.intent.Intents
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhikr.app.DhikrApp
import com.dhikr.app.MainActivity
import com.dhikr.app.data.AdhkarCatalog
import com.dhikr.app.data.shareText
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** End-to-end checks of the adhkar page and its link to the live counter's goal. */
@RunWith(AndroidJUnit4::class)
class AdhkarScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val app: DhikrApp get() = ApplicationProvider.getApplicationContext()

    @Before
    fun resetToCleanHome() {
        // Every test starts from an empty, unlinked counter so flows are deterministic.
        runBlocking { app.graph.repository.startNewSession(null) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
    }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun openAdhkar() {
        composeRule.onNodeWithTag("nav_adhkar").performClick()
        waitForTag("adhkar_card_morning:1")
    }

    private fun scrollAdhkarTo(tag: String) {
        composeRule.onNodeWithTag("adhkar_list").performScrollToNode(hasTestTag(tag))
        composeRule.waitForIdle()
    }

    private fun scrollGoalTo(tag: String) {
        composeRule.onNodeWithTag("goal_list").performScrollToNode(hasTestTag(tag))
        composeRule.waitForIdle()
    }

    @Test
    fun adhkarPageShowsMorningWardAndSwitchesToEvening() {
        openAdhkar()

        composeRule.onNodeWithTag("adhkar_card_morning:1").assertExists()
        waitForText("المعوذات")
        waitForText("٣ مرات لكل سورة")
        waitForText("قُلْ هُوَ اللَّهُ أَحَدٌ", substring = true)

        composeRule.onNodeWithTag("period_evening").performClick()
        waitForTag("adhkar_card_evening:1")
        composeRule.onNodeWithTag("adhkar_card_evening:1").assertExists()

        scrollAdhkarTo("adhkar_card_evening:2")
        waitForText("دعاء المساء")

        composeRule.onNodeWithTag("period_morning").performClick()
        waitForTag("adhkar_card_morning:1")
        composeRule.onNodeWithTag("adhkar_card_morning:1").assertExists()
    }

    @Test
    fun meaningAndVirtueExpandOnDemand() {
        openAdhkar()

        // Collapsed by default.
        assertTrue(
            composeRule.onAllNodesWithText("قراءة سور الإخلاص والفلق والناس", substring = true)
                .fetchSemanticsNodes().isEmpty()
        )

        composeRule.onNodeWithTag("adhkar_meaning_morning:1").performScrollTo().performClick()
        waitForText("قراءة سور الإخلاص والفلق والناس", substring = true)
        waitForText("كفايةً وحماية شاملة", substring = true)
    }

    @Test
    fun startingAMorningDhikrLinksTheGoalAndOpensHome() {
        openAdhkar()
        scrollAdhkarTo("adhkar_start_morning:5")
        composeRule.onNodeWithTag("adhkar_start_morning:5").performClick()

        waitForTag("linked_dhikr_card")
        waitForText("دعاء الحفظ")
        waitForText("الهدف ٣")

        val active = app.graph.repository.active.value
        assertEquals("morning:5", active.dhikrId)
        assertEquals(3, active.target)
        assertEquals(0, active.count)
        assertEquals("دعاء الحفظ", active.title)
        assertEquals("أذكار الصباح", active.description)
    }

    @Test
    fun choosingOneHundredForAtTahleelSetsTargetOneHundred() {
        openAdhkar()
        scrollAdhkarTo("adhkar_start_morning:6")
        composeRule.onNodeWithTag("adhkar_count_morning:6_100").performScrollTo().performClick()
        composeRule.onNodeWithTag("adhkar_start_morning:6").performScrollTo().performClick()

        waitForTag("linked_dhikr_card")
        waitForText("التهليل")
        waitForText("الهدف ١٠٠")

        val active = app.graph.repository.active.value
        assertEquals("morning:6", active.dhikrId)
        assertEquals(100, active.target)
    }

    @Test
    fun pickingAGoalFromAdhkarOnHome() {
        composeRule.onNodeWithTag("home_action_target").performClick()
        waitForText("العدد المستهدف")
        waitForText("اختيار الهدف من الأذكار")
        composeRule.onNodeWithTag("target_pick_from_adhkar").performClick()

        waitForText("هدف من الأذكار")
        scrollGoalTo("goal_row_morning:5_3")
        composeRule.onNodeWithTag("goal_row_morning:5_3").performClick()

        waitForTag("linked_dhikr_card")
        waitForText("دعاء الحفظ")
        waitForText("الهدف ٣")

        val active = app.graph.repository.active.value
        assertEquals("morning:5", active.dhikrId)
        assertEquals(3, active.target)
        assertEquals("دعاء الحفظ", active.title)
    }

    @Test
    fun pickingAnEveningDhikrFromTheGoalPicker() {
        composeRule.onNodeWithTag("home_action_target").performClick()
        waitForText("العدد المستهدف")
        composeRule.onNodeWithTag("target_pick_from_adhkar").performClick()
        waitForText("هدف من الأذكار")

        composeRule.onNodeWithTag("period_evening").performClick()
        scrollGoalTo("goal_row_evening:12_100")
        composeRule.onNodeWithTag("goal_row_evening:12_100").performClick()

        waitForTag("linked_dhikr_card")
        waitForText("التسبيح")
        waitForText("الهدف ١٠٠")

        val active = app.graph.repository.active.value
        assertEquals("evening:12", active.dhikrId)
        assertEquals(100, active.target)
        assertEquals("أذكار المساء", active.description)
    }

    @Test
    fun countingALinkedDhikrToItsGoalShowsCompletion() {
        runBlocking {
            app.graph.repository.applyDhikrGoal("morning:5", "دعاء الحفظ", "أذكار الصباح", 3)
        }
        waitForTag("linked_dhikr_card")

        val area = composeRule.onNodeWithTag("tasbeeh_tap_area")
        repeat(3) {
            area.performTouchInput { click(center) }
            composeRule.waitForIdle()
        }

        waitForText("بلغت الهدف")
        waitForText("تم الهدف")
        assertEquals(3, app.graph.repository.active.value.count)
        assertEquals("morning:5", app.graph.repository.active.value.dhikrId)
    }

    @Test
    fun shortLinkedDhikrHidesExpandToggleAndLongOneShowsIt() {
        runBlocking {
            app.graph.repository.applyDhikrGoal("morning:5", "دعاء الحفظ", "أذكار الصباح", 3)
        }
        waitForTag("linked_dhikr_card")
        composeRule.waitForIdle()
        // دعاء الحفظ fits in three lines, so offering "عرض النص كاملًا" would be a dead control.
        assertTrue(
            composeRule.onAllNodes(hasTestTag("linked_dhikr_toggle")).fetchSemanticsNodes().isEmpty()
        )

        // A long dhikr such as سيد الاستغفار is clipped and must offer the expand toggle.
        runBlocking {
            app.graph.repository.applyDhikrGoal("morning:10", "سيد الاستغفار", "أذكار الصباح", 1)
        }
        waitForTag("linked_dhikr_toggle")
        composeRule.onNodeWithTag("linked_dhikr_toggle").performClick()
        waitForText("طيّ النص")
        composeRule.onNodeWithTag("linked_dhikr_toggle").performClick()
        waitForText("عرض النص كاملًا")
    }

    @Test
    fun manualTargetChangeReleasesTheDhikrLink() {
        runBlocking {
            app.graph.repository.applyDhikrGoal("morning:5", "دعاء الحفظ", "أذكار الصباح", 3)
        }
        waitForTag("linked_dhikr_card")

        composeRule.onNodeWithTag("home_action_target").performClick()
        waitForText("العدد المستهدف")
        composeRule.onNodeWithText("٣٣").performClick()
        composeRule.onNodeWithText("اعتماد").performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            app.graph.repository.active.value.target == 33
        }
        assertNull(app.graph.repository.active.value.dhikrId)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasTestTag("linked_dhikr_card")).fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun miscTabShowsLibraryAndOpenEndedDhikrRunsWithoutTarget() {
        openAdhkar()
        composeRule.onNodeWithTag("period_misc").performClick()
        waitForTag("adhkar_card_misc:1")

        waitForText("أستغفر الله وأتوب إليه")
        waitForText("بدون عدد محدد")
        composeRule.onNodeWithTag("adhkar_source_misc:1").assertExists()

        scrollAdhkarTo("adhkar_start_misc:1")
        composeRule.onNodeWithTag("adhkar_start_misc:1").performClick()

        waitForTag("linked_dhikr_card")
        waitForText("أذكار متنوعة • بدون عدد محدد")
        val active = app.graph.repository.active.value
        assertEquals("misc:1", active.dhikrId)
        assertNull(active.target)
        assertEquals("أذكار متنوعة", active.description)
        assertEquals("أستغفر الله وأتوب إليه", active.title)

        // Counting works without any goal: no completion banner appears.
        val area = composeRule.onNodeWithTag("tasbeeh_tap_area")
        repeat(2) {
            area.performTouchInput { click(center) }
            composeRule.waitForIdle()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) { app.graph.repository.active.value.count == 2 }
        assertTrue(composeRule.onAllNodesWithText("بلغت الهدف").fetchSemanticsNodes().isEmpty())

        // Moving to the next misc dhikr picks its fixed count as the new goal.
        composeRule.onNodeWithTag("linked_dhikr_next").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { app.graph.repository.active.value.dhikrId == "misc:2" }
        assertEquals(100, app.graph.repository.active.value.target)
        assertEquals("سبحان الله وبحمده", app.graph.repository.active.value.title)
    }

    @Test
    fun copyDhikrCopiesTheFullTextWithTashkeelAndConfirms() {
        openAdhkar()
        scrollAdhkarTo("adhkar_copy_morning:2")
        composeRule.onNodeWithTag("adhkar_copy_morning:2").performClick()

        waitForText("تم نسخ الذكر")
        val clipboard = app.getSystemService(ClipboardManager::class.java)
        val copied = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
        val expected = AdhkarCatalog.byId("morning:2")!!.text
        assertEquals(expected, copied)
        assertTrue(copied!!.contains("اللَّهُمَّ بِكَ أَصْبَحْنَا"))
    }

    @Suppress("DEPRECATION")
    @Test
    fun shareDhikrOpensChooserWithFullTextNameAndReference() {
        Intents.init()
        try {
            openAdhkar()
            composeRule.onNodeWithTag("period_misc").performClick()
            waitForTag("adhkar_card_misc:1")
            scrollAdhkarTo("adhkar_share_misc:1")
            composeRule.onNodeWithTag("adhkar_share_misc:1").performClick()

            val chooser = Intents.getIntents().last { it.action == Intent.ACTION_CHOOSER }
            val send = chooser.extras!!.get(Intent.EXTRA_INTENT) as Intent
            val item = AdhkarCatalog.byId("misc:1")!!
            assertEquals(Intent.ACTION_SEND, send.action)
            assertEquals("text/plain", send.type)
            assertEquals(item.shareText(), send.getStringExtra(Intent.EXTRA_TEXT))
            assertEquals(item.title, send.getStringExtra(Intent.EXTRA_SUBJECT))
            val shared = send.getStringExtra(Intent.EXTRA_TEXT)!!
            assertTrue(shared.contains(item.text))
            assertTrue(shared.contains("المصدر: ${item.source}"))
            assertTrue(shared.contains("الدرجة: ${item.grade}"))
        } finally {
            Intents.release()
        }
    }

    @Test
    fun miscEntryExpandsToMeaningVirtueOccasionSourceGradeAndLink() {
        openAdhkar()
        composeRule.onNodeWithTag("period_misc").performClick()
        waitForTag("adhkar_card_misc:2")

        scrollAdhkarTo("adhkar_meaning_misc:2")
        composeRule.onNodeWithTag("adhkar_meaning_misc:2").performClick()

        waitForText("المصدر والدرجة")
        waitForText("الوقت والمناسبة")
        waitForText("الدرجة: صحيح", substring = true)
        waitForText("فتح المصدر الأصلي")
        waitForTag("adhkar_source_link_misc:2")
        composeRule.onNodeWithTag("adhkar_source_link_misc:2").assertExists()
        val item = AdhkarCatalog.byId("misc:2")!!
        waitForText(item.occasion!!, substring = true)
        waitForText(item.virtue, substring = true)
    }

    @Test
    fun previousAndNextNavigateBetweenAdhkarOnTheHomeCard() {
        runBlocking {
            app.graph.repository.applyDhikrGoal("morning:5", "دعاء الحفظ", "أذكار الصباح", 3)
        }
        waitForTag("linked_dhikr_card")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("linked_dhikr_next").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { app.graph.repository.active.value.dhikrId == "morning:6" }
        assertEquals(10, app.graph.repository.active.value.target)
        waitForText("التهليل")

        composeRule.onNodeWithTag("linked_dhikr_prev").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { app.graph.repository.active.value.dhikrId == "morning:5" }
        assertEquals(3, app.graph.repository.active.value.target)
        waitForText("دعاء الحفظ")
    }
}
