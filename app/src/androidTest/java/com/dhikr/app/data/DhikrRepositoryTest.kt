package com.dhikr.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Exercises the real Room database + repository on a device/emulator.
 * Covers durability, auto-save, linked sessions, resume, reset, delete and concurrency.
 */
@RunWith(AndroidJUnit4::class)
class DhikrRepositoryTest {

    private lateinit var context: Context
    private lateinit var db: DhikrDatabase
    private lateinit var repo: DhikrRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, DhikrDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = DhikrRepository(context, db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun savedSessions(): List<SessionEntity> = repo.sessions.first()

    @Test
    fun freshCounterStartsAtZeroWithDefaultTarget() = runBlocking {
        val active = repo.active.value
        assertEquals(0, active.count)
        assertEquals(33, active.target)
        assertNull(active.linkedSessionId)
        assertTrue(active.startedAt > 0)
        assertEquals(0, savedSessions().size)
    }

    @Test
    fun everyIncrementIsPersistedToDisk() = runBlocking {
        repeat(182) { repo.increment() }

        assertEquals(182, repo.active.value.count)
        val onDisk = repo.currentActiveFromDisk()
        assertNotNull(onDisk)
        assertEquals(182, onDisk!!.count)
        assertEquals(0, savedSessions().size)
    }

    @Test
    fun concurrentIncrementsNeverLoseATap() = runBlocking {
        val jobs = (1..100).map { async(Dispatchers.Default) { repo.increment() } }
        jobs.awaitAll()

        assertEquals(100, repo.active.value.count)
        assertEquals(100, repo.currentActiveFromDisk()!!.count)
    }

    @Test
    fun savingCreatesHistoryRecordAndLinksTheCounter() = runBlocking {
        repo.updateTarget(33)
        repo.updateTitleAndDescription("ألفية الذكر", "بعد الفجر")
        repeat(10) { repo.increment() }

        val id = repo.saveSession("ألفية الذكر", "بعد الفجر", asNew = false)
        assertTrue(id > 0)
        assertEquals(id, repo.active.value.linkedSessionId)

        val sessions = savedSessions()
        assertEquals(1, sessions.size)
        with(sessions.first()) {
            assertEquals(id, this.id)
            assertEquals("ألفية الذكر", title)
            assertEquals("بعد الفجر", description)
            assertEquals(10, count)
            assertEquals(33, target)
            assertFalse(isCompleted)
            assertEquals(repo.active.value.startedAt, startedAt)
            assertTrue(savedAt > 0)
        }
    }

    @Test
    fun tappingAfterSaveUpdatesTheLinkedSessionAutomatically() = runBlocking {
        repo.updateTarget(33)
        repeat(10) { repo.increment() }
        val id = repo.saveSession("ذكر", "", asNew = false)

        repeat(23) { repo.increment() }
        delay(5)
        var saved = savedSessions().single()
        assertEquals(33, repo.active.value.count)
        assertEquals(33, saved.count)
        assertTrue(saved.isCompleted)
        assertEquals(33, saved.target)

        // Continue counting past the target: still the same session, still marked completed.
        repeat(2) { repo.increment() }
        saved = savedSessions().single()
        assertEquals(id, saved.id)
        assertEquals(35, saved.count)
        assertTrue(saved.isCompleted)
        assertTrue(saved.lastActivityAt >= saved.savedAt)
        assertEquals(1, savedSessions().size)
    }

    @Test
    fun saveAsNewCreatesASecondSession() = runBlocking {
        repeat(5) { repo.increment() }
        val firstId = repo.saveSession("الأول", "", asNew = false)
        repeat(5) { repo.increment() }
        delay(5)
        val secondId = repo.saveSession("الثاني", "", asNew = true)

        assertNotEquals(firstId, secondId)
        assertEquals(secondId, repo.active.value.linkedSessionId)
        val sessions = savedSessions()
        assertEquals(2, sessions.size)
        // While linked, the first session kept auto-updating during those 5 extra taps.
        assertEquals(10, sessions.first { it.id == firstId }.count)
        assertEquals("الأول", sessions.first { it.id == firstId }.title)
        assertEquals(10, sessions.first { it.id == secondId }.count)
        assertEquals("الثاني", sessions.first { it.id == secondId }.title)

        // Future taps update only the newly linked session; the first one stays frozen at 10.
        repo.increment()
        delay(5)
        assertEquals(10, savedSessions().first { it.id == firstId }.count)
        assertEquals(11, savedSessions().first { it.id == secondId }.count)
    }

    @Test
    fun saveReturnsZeroWhenThereIsNothingToSave() = runBlocking {
        assertEquals(0L, repo.saveSession("فارغ", "", asNew = false))
        assertEquals(0, savedSessions().size)
        assertNull(repo.active.value.linkedSessionId)
    }

    @Test
    fun continueRestoresCountTitleDescriptionTargetAndStartTime() = runBlocking {
        repo.updateTarget(100)
        repo.updateTitleAndDescription("الاستغفار", "مئة مرة")
        repeat(7) { repo.increment() }
        val startAt = repo.active.value.startedAt
        val id = repo.saveSession("الاستغفار", "مئة مرة", asNew = false)
        val beforeContinue = savedSessions().single().lastActivityAt

        // Start a completely different dhikr with unsaved progress.
        delay(5)
        repo.startNewSession(33)
        repo.updateTitleAndDescription("ذكر آخر", "لم يُحفظ")
        repo.updateTarget(33)
        repeat(3) { repo.increment() }
        assertEquals(3, repo.active.value.count)
        assertEquals(1, savedSessions().size)

        delay(5)
        assertTrue(repo.continueSession(id))

        val active = repo.active.value
        assertEquals(id, active.linkedSessionId)
        assertEquals("الاستغفار", active.title)
        assertEquals("مئة مرة", active.description)
        assertEquals(7, active.count)
        assertEquals(100, active.target)
        assertEquals(startAt, active.startedAt)
        assertTrue(active.lastActivityAt > beforeContinue)

        // The unsaved progress from before the switch was auto-saved, not discarded.
        val sessions = savedSessions()
        assertEquals(2, sessions.size)
        val autoSaved = sessions.first { it.id != id }
        assertEquals("ذكر آخر", autoSaved.title)
        assertEquals("لم يُحفظ", autoSaved.description)
        assertEquals(3, autoSaved.count)
        assertEquals(33, autoSaved.target)

        // The saved session's last activity is refreshed by continuing it.
        assertTrue(sessions.first { it.id == id }.lastActivityAt > beforeContinue)
    }

    @Test
    fun continueNonExistentSessionFailsWithoutTouchingTheCounter() = runBlocking {
        repeat(4) { repo.increment() }
        assertFalse(repo.continueSession(9999L))
        assertEquals(4, repo.active.value.count)
        assertNull(repo.active.value.linkedSessionId)
        assertEquals(0, savedSessions().size)
    }

    @Test
    fun continuingLinkedSessionIsANoOpThatKeepsCounting() = runBlocking {
        repeat(6) { repo.increment() }
        val id = repo.saveSession("ذكر", "", asNew = false)

        assertTrue(repo.continueSession(id))
        assertEquals(6, repo.active.value.count)
        assertEquals(id, repo.active.value.linkedSessionId)
        assertEquals(1, savedSessions().size)

        repo.increment()
        delay(5)
        assertEquals(7, savedSessions().single().count)
    }

    @Test
    fun resetDetachesLinkedSessionAndKeepsSavedCopyIntact() = runBlocking {
        repo.updateTitleAndDescription("ذكر", "وصف")
        repeat(8) { repo.increment() }
        val id = repo.saveSession("ذكر", "وصف", asNew = false)

        repo.resetCounter()

        val active = repo.active.value
        assertEquals(0, active.count)
        assertNull(active.linkedSessionId)
        assertEquals("ذكر", active.title)
        assertEquals("وصف", active.description)
        assertEquals(33, active.target)

        val saved = savedSessions().single()
        assertEquals(id, saved.id)
        assertEquals(8, saved.count)

        // New taps after reset must not modify the detached saved session.
        repeat(2) { repo.increment() }
        delay(5)
        assertEquals(2, repo.active.value.count)
        assertEquals(8, savedSessions().single().count)
    }

    @Test
    fun startNewSessionAutoSavesUnsavedProgressFirst() = runBlocking {
        repo.updateTitleAndDescription("ذكر قديم", "وصف قديم")
        repeat(12) { repo.increment() }

        repo.startNewSession(100)

        val active = repo.active.value
        assertEquals(0, active.count)
        assertEquals("", active.title)
        assertEquals("", active.description)
        assertEquals(100, active.target)
        assertNull(active.linkedSessionId)

        val autoSaved = savedSessions().single()
        assertEquals("ذكر قديم", autoSaved.title)
        assertEquals("وصف قديم", autoSaved.description)
        assertEquals(12, autoSaved.count)
    }

    @Test
    fun startNewSessionDoesNotDuplicateAnAlreadyLinkedSession() = runBlocking {
        repeat(9) { repo.increment() }
        repo.saveSession("محفوظ", "", asNew = false)

        repo.startNewSession(null)

        assertEquals(0, repo.active.value.count)
        assertNull(repo.active.value.target)
        assertNull(repo.active.value.linkedSessionId)
        val sessions = savedSessions()
        assertEquals(1, sessions.size)
        assertEquals(9, sessions.single().count)

        repeat(2) { repo.increment() }
        delay(5)
        assertEquals(2, repo.active.value.count)
        assertEquals(9, savedSessions().single().count)
    }

    @Test
    fun deleteDetachesLinkedCounterButKeepsItsProgress() = runBlocking {
        repeat(9) { repo.increment() }
        val id = repo.saveSession("للحذف", "", asNew = false)

        assertTrue(repo.deleteSession(id))

        assertEquals(9, repo.active.value.count)
        assertNull(repo.active.value.linkedSessionId)
        assertTrue(savedSessions().isEmpty())

        delay(5)
        repo.increment()
        assertEquals(10, repo.active.value.count)
        assertTrue(savedSessions().isEmpty())
    }

    @Test
    fun deleteUnknownSessionReturnsFalse() = runBlocking {
        assertFalse(repo.deleteSession(12345L))
    }

    @Test
    fun editingSavedSessionAlsoUpdatesLinkedCounter() = runBlocking {
        repeat(3) { repo.increment() }
        val id = repo.saveSession("قديم", "قديم", asNew = false)

        assertTrue(repo.updateSessionDetails(id, "  جديد  ", "  وصف جديد  "))

        val saved = savedSessions().single()
        assertEquals("جديد", saved.title)
        assertEquals("وصف جديد", saved.description)
        assertEquals("جديد", repo.active.value.title)
        assertEquals("وصف جديد", repo.active.value.description)

        // Editing an unlinked session must not touch the counter.
        repo.startNewSession(33)
        repo.updateTitleAndDescription("العداد الحالي", "")
        assertTrue(repo.updateSessionDetails(id, "معدل", ""))
        assertEquals("العداد الحالي", repo.active.value.title)
        assertEquals("معدل", savedSessions().single { it.id == id }.title)
    }

    @Test
    fun editingUnknownSessionReturnsFalse() = runBlocking {
        assertFalse(repo.updateSessionDetails(777L, "x", "y"))
    }

    @Test
    fun titleAndDescriptionAreTrimmedAndLimited() = runBlocking {
        val longTitle = "ع".repeat(150)
        val longDescription = "و".repeat(500)
        repo.updateTitleAndDescription("  $longTitle  ", "  $longDescription  ")

        assertEquals(DhikrLimits.MAX_TITLE, repo.active.value.title.length)
        assertEquals(DhikrLimits.MAX_DESCRIPTION, repo.active.value.description.length)
        repo.updateTitleAndDescription("  عنوان  ", "  وصف  ")
        assertEquals("عنوان", repo.active.value.title)
        assertEquals("وصف", repo.active.value.description)
    }

    @Test
    fun targetChangesSyncWithLinkedSessionAndNormalize() = runBlocking {
        repo.updateTarget(100)
        repeat(4) { repo.increment() }
        val id = repo.saveSession("هدف", "", asNew = false)
        assertEquals(100, savedSessions().single { it.id == id }.target)

        repo.updateTarget(50)
        assertEquals(50, savedSessions().single().target)

        repo.updateTarget(null)
        assertNull(savedSessions().single().target)
        assertNull(repo.active.value.target)
        assertFalse(repo.active.value.goalReached())

        repo.updateTarget(0)
        assertEquals(1, repo.active.value.target)
        repo.updateTarget(-55)
        assertEquals(1, repo.active.value.target)
        repo.updateTarget(Int.MAX_VALUE)
        assertEquals(DhikrLimits.MAX_TARGET, repo.active.value.target)
    }

    @Test
    fun recentSessionsAreOrderedByLastActivity() = runBlocking {
        repeat(2) { repo.increment() }
        val firstId = repo.saveSession("الأول", "", asNew = false)

        delay(10)
        repo.startNewSession(33)
        repeat(3) { repo.increment() }
        val secondId = repo.saveSession("الثاني", "", asNew = false)
        assertEquals(listOf(secondId, firstId), savedSessions().map { it.id })

        delay(10)
        repo.continueSession(firstId)
        repo.increment()
        assertEquals(listOf(firstId, secondId), savedSessions().map { it.id })
    }

    @Test
    fun savedSessionRemainsCompletedAfterContinuingPastTarget() = runBlocking {
        repo.updateTarget(10)
        repeat(12) { repo.increment() }
        val id = repo.saveSession("مكتمل", "", asNew = false)
        assertTrue(savedSessions().single().isCompleted)

        repo.startNewSession(10)
        repo.continueSession(id)
        assertEquals(12, repo.active.value.count)
        repo.increment()
        delay(5)
        val saved = savedSessions().single()
        assertEquals(13, saved.count)
        assertTrue(saved.isCompleted)
    }

    @Test
    fun counterSurvivesDatabaseReopenLikeAnAppRestart() = runBlocking {
        val dbName = "repository_persist_test.db"
        context.deleteDatabase(dbName)
        val fileDb1 = Room.databaseBuilder(context, DhikrDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        try {
            val repo1 = DhikrRepository(context, fileDb1)
            repo1.updateTitleAndDescription("بعد إعادة التشغيل", "محفوظ")
            repo1.updateTarget(1000)
            repeat(182) { repo1.increment() }
            val savedId = repo1.saveSession("بعد إعادة التشغيل", "محفوظ", asNew = false)
            repeat(3) { repo1.increment() }
            assertEquals(185, repo1.active.value.count)
            fileDb1.close()

            val fileDb2 = Room.databaseBuilder(context, DhikrDatabase::class.java, dbName)
                .allowMainThreadQueries()
                .build()
            try {
                val repo2 = DhikrRepository(context, fileDb2)
                val restored = repo2.active.value
                assertEquals(185, restored.count)
                assertEquals("بعد إعادة التشغيل", restored.title)
                assertEquals("محفوظ", restored.description)
                assertEquals(1000, restored.target)
                assertEquals(savedId, restored.linkedSessionId)
                val sessions = repo2.sessions.first()
                assertEquals(1, sessions.size)
                assertEquals(185, sessions.single().count)

                // And counting continues from the restored value.
                repo2.increment()
                assertEquals(186, repo2.active.value.count)
                assertEquals(186, repo2.currentActiveFromDisk()!!.count)
            } finally {
                fileDb2.close()
            }
        } finally {
            context.deleteDatabase(dbName)
        }
    }

    // ── Adhkar goal linking ───────────────────────────────────────────────────

    @Test
    fun applyDhikrGoalStartsFreshCounterAndKeepsPreviousProgressInHistory() = runBlocking {
        repo.updateTitleAndDescription("ذكر قديم", "وصف")
        repeat(7) { repo.increment() }

        val active = repo.applyDhikrGoal("morning:5", "دعاء الحفظ", "أذكار الصباح", 3)

        assertEquals(0, active.count)
        assertEquals(3, active.target)
        assertEquals("morning:5", active.dhikrId)
        assertEquals("دعاء الحفظ", active.title)
        assertEquals("أذكار الصباح", active.description)
        assertNull(active.linkedSessionId)
        // The previous progress was not lost: it is in history.
        val sessions = savedSessions()
        assertEquals(1, sessions.size)
        assertEquals(7, sessions.single().count)
        assertEquals("ذكر قديم", sessions.single().title)
        // And the linked counter is persisted on disk.
        val onDisk = repo.currentActiveFromDisk()!!
        assertEquals("morning:5", onDisk.dhikrId)
        assertEquals(3, onDisk.target)
    }

    @Test
    fun applyingTheSameDhikrAgainKeepsTheCountAndOnlyChangesTheGoal() = runBlocking {
        repo.applyDhikrGoal("morning:6", "التهليل", "أذكار الصباح", 10)
        repeat(4) { repo.increment() }

        val active = repo.applyDhikrGoal("morning:6", "التهليل", "أذكار الصباح", 100)

        assertEquals(4, active.count)
        assertEquals(100, active.target)
        assertEquals("morning:6", active.dhikrId)
        assertTrue(savedSessions().isEmpty())
    }

    @Test
    fun switchingToAnotherDhikrArchivesTheLinkedDhikrProgress() = runBlocking {
        repo.applyDhikrGoal("morning:5", "دعاء الحفظ", "أذكار الصباح", 3)
        repeat(3) { repo.increment() }

        val active = repo.applyDhikrGoal("evening:12", "التسبيح", "أذكار المساء", 100)

        assertEquals("evening:12", active.dhikrId)
        assertEquals(0, active.count)
        assertEquals(100, active.target)
        assertEquals("التسبيح", active.title)
        val sessions = savedSessions()
        assertEquals(1, sessions.size)
        assertEquals("دعاء الحفظ", sessions.single().title)
        assertEquals(3, sessions.single().count)
    }

    @Test
    fun manualTargetClearsTheDhikrLink() = runBlocking {
        repo.applyDhikrGoal("morning:5", "دعاء الحفظ", "أذكار الصباح", 3)
        repo.increment()

        val active = repo.updateTarget(33)

        assertNull(active.dhikrId)
        assertEquals(33, active.target)
        assertEquals(1, active.count)
    }

    @Test
    fun resetKeepsTheDhikrLinkSoTheSameDhikrCanBeRepeated() = runBlocking {
        repo.applyDhikrGoal("morning:5", "دعاء الحفظ", "أذكار الصباح", 3)
        repeat(3) { repo.increment() }

        val active = repo.resetCounter()

        assertEquals(0, active.count)
        assertEquals("morning:5", active.dhikrId)
        assertEquals(3, active.target)
        assertEquals("دعاء الحفظ", active.title)
    }

    @Test
    fun newSessionAndContinuingASavedSessionClearTheDhikrLink() = runBlocking {
        repo.applyDhikrGoal("morning:5", "دعاء الحفظ", "أذكار الصباح", 3)
        repeat(3) { repo.increment() }
        val savedId = repo.saveSession("دعاء الحفظ", "أذكار الصباح", asNew = false)

        // Saving keeps the link on the live counter.
        assertEquals("morning:5", repo.active.value.dhikrId)

        val fresh = repo.startNewSession(33)
        assertNull(fresh.dhikrId)

        // Continuing a saved session restores its data but starts unlinked.
        assertTrue(repo.continueSession(savedId))
        val continued = repo.active.value
        assertNull(continued.dhikrId)
        assertEquals("دعاء الحفظ", continued.title)
        assertEquals(3, continued.count)
    }

    @Test
    fun linkedDhikrSessionStaysInSyncWhenSaved() = runBlocking {
        repo.applyDhikrGoal("morning:5", "دعاء الحفظ", "أذكار الصباح", 3)
        repo.increment()
        repo.increment()
        val savedId = repo.saveSession("دعاء الحفظ", "أذكار الصباح", asNew = false)
        repo.increment()

        val saved = savedSessions().first { it.id == savedId }
        assertEquals(3, saved.count)
        assertEquals(3, saved.target)
        assertTrue(saved.isCompleted)
        assertEquals("morning:5", repo.active.value.dhikrId)
    }

    @Test
    fun openEndedDhikrRunsWithoutATargetAndStillCounts() = runBlocking {
        val active = repo.applyDhikrGoal("misc:1", "أستغفر الله وأتوب إليه", "أذكار متنوعة", null)

        assertEquals("misc:1", active.dhikrId)
        assertNull(active.target)
        assertFalse(active.hasTarget())
        assertFalse(active.goalReached())

        repeat(5) { repo.increment() }
        val after = repo.active.value
        assertEquals(5, after.count)
        assertNull(after.target)
        assertFalse(after.goalReached())

        val onDisk = repo.currentActiveFromDisk()!!
        assertEquals(5, onDisk.count)
        assertNull(onDisk.target)

        // Saving an open-ended dhikr works like any other session.
        val id = repo.saveSession("أستغفر الله وأتوب إليه", "أذكار متنوعة", asNew = false)
        assertTrue(id > 0)
        val saved = savedSessions().single()
        assertEquals(5, saved.count)
        assertNull(saved.target)
        assertFalse(saved.isCompleted)
    }

    @Test
    fun switchingBetweenOpenEndedAndFixedDhikrUpdatesTarget() = runBlocking {
        repo.applyDhikrGoal("misc:1", "أستغفر الله وأتوب إليه", "أذكار متنوعة", null)
        repo.increment()

        val fixed = repo.applyDhikrGoal("misc:2", "سبحان الله وبحمده", "أذكار متنوعة", 100)
        assertEquals("misc:2", fixed.dhikrId)
        assertEquals(100, fixed.target)
        assertEquals(0, fixed.count)

        val openAgain = repo.applyDhikrGoal("misc:1", "أستغفر الله وأتوب إليه", "أذكار متنوعة", null)
        assertEquals("misc:1", openAgain.dhikrId)
        assertNull(openAgain.target)
    }

    @Test
    fun clearHistoryDeletesEverySessionAndDetachesTheLiveCounter() = runBlocking {
        repeat(5) { repo.increment() }
        repo.saveSession("الأول", "", asNew = true)
        repo.startNewSession(33)
        repeat(7) { repo.increment() }
        repo.saveSession("الثاني", "", asNew = true)
        repo.increment() // the linked session is now at 8
        assertEquals(2, savedSessions().size)
        assertNotNull(repo.active.value.linkedSessionId)

        val removed = repo.clearHistory()

        assertEquals(2, removed)
        assertTrue(savedSessions().isEmpty())
        val active = repo.active.value
        assertEquals(8, active.count)
        assertNull(active.linkedSessionId)
        assertEquals("الثاني", active.title)
        val onDisk = repo.currentActiveFromDisk()!!
        assertNull(onDisk.linkedSessionId)
        assertEquals(8, onDisk.count)

        // A second clear on an empty history removes nothing and changes nothing.
        assertEquals(0, repo.clearHistory())
        assertEquals(8, repo.active.value.count)
    }

    @Test
    fun clearHistoryWithAnUnlinkedCounterLeavesItUntouched() = runBlocking {
        repeat(3) { repo.increment() }
        repo.saveSession("محفوظ", "", asNew = true)
        repo.startNewSession(33)
        repeat(2) { repo.increment() }
        assertEquals(1, savedSessions().size)

        val removed = repo.clearHistory()

        assertEquals(1, removed)
        assertTrue(savedSessions().isEmpty())
        assertEquals(2, repo.active.value.count)
        assertNull(repo.active.value.linkedSessionId)
        assertEquals("", repo.active.value.title)
    }

    // ── Lifetime totals (the «حصيلة الذكر» widget) ────────────────────────────

    @Test
    fun totalsCombineSavedSessionsWithTheUnlinkedCounterWithoutDoubleCounting() = runBlocking {
        assertEquals(DhikrRepository.Totals(0L, 0), repo.totals())

        repeat(5) { repo.increment() }
        assertEquals(DhikrRepository.Totals(5L, 1), repo.totals())

        // Saving links the counter to the saved row: the same five taps, still one session.
        repo.saveSession("ذكر", "", asNew = false)
        assertEquals(DhikrRepository.Totals(5L, 1), repo.totals())

        repeat(2) { repo.increment() }
        assertEquals(DhikrRepository.Totals(7L, 1), repo.totals())

        // A fresh empty counter adds nothing to the lifetime totals.
        repo.startNewSession(33)
        assertEquals(DhikrRepository.Totals(7L, 1), repo.totals())

        repeat(3) { repo.increment() }
        assertEquals(DhikrRepository.Totals(10L, 2), repo.totals())

        // Resetting drops the live counter's 3 taps but keeps everything saved in history.
        repo.resetCounter()
        assertEquals(DhikrRepository.Totals(7L, 1), repo.totals())

        // Clearing history empties the saved sum while an unlinked counter stays counted.
        repeat(4) { repo.increment() }
        assertEquals(DhikrRepository.Totals(11L, 2), repo.totals())
        repo.clearHistory()
        assertEquals(DhikrRepository.Totals(4L, 1), repo.totals())
    }

    // ── Undo (the large widget's «−» button) ──────────────────────────────────

    @Test
    fun decrementLowersTheCountButNeverGoesBelowZero() = runBlocking {
        val atZero = repo.active.value
        val unchanged = repo.decrement()
        assertEquals(0, unchanged.count)
        assertEquals(atZero.lastActivityAt, unchanged.lastActivityAt)
        assertEquals(atZero, repo.active.value)

        repeat(3) { repo.increment() }
        val lowered = repo.decrement()
        assertEquals(2, lowered.count)
        assertEquals(2, repo.active.value.count)
        assertEquals(2, repo.currentActiveFromDisk()!!.count)

        repeat(2) { repo.decrement() }
        assertEquals(0, repo.active.value.count)
        assertEquals(0, repo.currentActiveFromDisk()!!.count)
        val extra = repo.decrement()
        assertEquals(0, extra.count)
    }

    @Test
    fun decrementKeepsALinkedSavedSessionInSync() = runBlocking {
        repo.updateTarget(10)
        repeat(4) { repo.increment() }
        val id = repo.saveSession("ذكر", "", asNew = false)
        assertFalse(savedSessions().single().isCompleted)

        repo.increment()
        repo.decrement()
        delay(5)
        var saved = savedSessions().single()
        assertEquals(id, saved.id)
        assertEquals(4, saved.count)
        assertEquals(4, repo.active.value.count)
        assertEquals(DhikrRepository.Totals(4L, 1), repo.totals())

        // Undoing past the target clears the completion flag on the saved session too.
        repeat(4) { repo.decrement() }
        delay(5)
        saved = savedSessions().single()
        assertEquals(0, saved.count)
        assertFalse(saved.isCompleted)
        assertEquals(0, repo.active.value.count)
        assertEquals(id, repo.currentActiveFromDisk()!!.linkedSessionId)
    }
}
