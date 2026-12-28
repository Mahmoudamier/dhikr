package com.dhikr.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Validates the bundled morning/evening adhkar: completeness, wording rules and lookups. */
class AdhkarCatalogTest {

    @Test
    fun `both periods contain twelve ordered adhkar`() {
        assertEquals(12, AdhkarCatalog.morning.size)
        assertEquals(12, AdhkarCatalog.evening.size)
        assertEquals((1..12).toList(), AdhkarCatalog.morning.map { it.order })
        assertEquals((1..12).toList(), AdhkarCatalog.evening.map { it.order })
        assertEquals(24 + AdhkarCatalog.misc.size, AdhkarCatalog.all.size)
    }

    @Test
    fun `ids are unique and follow the period order scheme`() {
        val ids = AdhkarCatalog.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        AdhkarCatalog.morning.forEach { assertEquals("morning:${it.order}", it.id) }
        AdhkarCatalog.evening.forEach { assertEquals("evening:${it.order}", it.id) }
        AdhkarCatalog.misc.forEach { assertEquals("misc:${it.order}", it.id) }
        AdhkarCatalog.all.forEach { assertEquals(it.period, AdhkarPeriod.fromKey(it.id.substringBefore(':'))) }
    }

    @Test
    fun `every dhikr is complete`() {
        AdhkarCatalog.all.forEach { item ->
            assertTrue("empty title for ${item.id}", item.title.isNotBlank())
            assertTrue("empty text for ${item.id}", item.text.isNotBlank())
            assertTrue("empty count label for ${item.id}", item.countLabel.isNotBlank())
            assertTrue("empty meaning for ${item.id}", item.meaning.isNotBlank())
            assertTrue("empty virtue for ${item.id}", item.virtue.isNotBlank())
            assertTrue("invalid count for ${item.id}", item.counts.all { it in 1..1000 })
            if (item.period == AdhkarPeriod.MISCELLANEOUS) {
                // Misc entries either fix a count or explicitly say "بدون عدد محدد".
                if (item.counts.isEmpty()) {
                    assertTrue(item.countLabel.contains("بدون عدد محدد"))
                    assertTrue(!item.hasFixedCount)
                    assertEquals(0, item.defaultCount)
                } else {
                    assertEquals("default count must be first", item.counts.first(), item.defaultCount)
                }
            } else {
                assertTrue("no counts for ${item.id}", item.counts.isNotEmpty())
                assertEquals("default count must be first", item.counts.first(), item.defaultCount)
            }
        }
    }

    @Test
    fun `al-muawwidhat lists the three surahs and totals nine repetitions`() {
        listOf(AdhkarCatalog.morning.first(), AdhkarCatalog.evening.first()).forEach { item ->
            assertEquals("المعوذات", item.title)
            assertEquals(listOf("سورة الإخلاص", "سورة الفلق", "سورة الناس"), item.sections.map { it.title })
            assertEquals(listOf(9), item.counts)
            assertTrue(item.text.contains("قُلْ هُوَ اللَّهُ أَحَدٌ"))
            assertTrue(item.text.contains("قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ"))
            assertTrue(item.text.contains("قُلْ أَعُوذُ بِرَبِّ النَّاسِ"))
        }
    }

    @Test
    fun `at-tahleel offers ten and one hundred`() {
        listOf("morning:6", "evening:6").forEach { id ->
            val item = AdhkarCatalog.byId(id)!!
            assertEquals("التهليل", item.title)
            assertEquals(listOf(10, 100), item.counts)
            assertEquals(2, item.goalOptions().size)
        }
    }

    @Test
    fun `morning and evening texts differ where they should`() {
        val morning2 = AdhkarCatalog.byId("morning:2")!!
        val evening2 = AdhkarCatalog.byId("evening:2")!!
        assertTrue(morning2.text.contains("أَصْبَحْنَا"))
        assertTrue(morning2.text.contains("النُّشُورُ"))
        assertTrue(evening2.text.contains("أَمْسَيْنَا"))
        assertTrue(evening2.text.contains("الْمَصِيرُ"))

        val morning7 = AdhkarCatalog.byId("morning:7")!!
        val evening7 = AdhkarCatalog.byId("evening:7")!!
        assertTrue(morning7.text.startsWith("أَصْبَحْنَا"))
        assertTrue(evening7.text.startsWith("أَمْسَيْنَا"))

        val morning9 = AdhkarCatalog.byId("morning:9")!!
        val evening9 = AdhkarCatalog.byId("evening:9")!!
        assertTrue(morning9.text.contains("هَذَا الْيَوْمِ"))
        assertTrue(evening9.text.contains("هَذِهِ اللَّيْلَةِ"))

        val morning11 = AdhkarCatalog.byId("morning:11")!!
        val evening11 = AdhkarCatalog.byId("evening:11")!!
        assertTrue(morning11.text.startsWith("أَصْبَحْتُ"))
        assertTrue(evening11.text.startsWith("أَمْسَيْتُ"))
    }

    @Test
    fun `shared adhkar are identical in both periods`() {
        listOf(3, 4, 5, 6, 8, 10, 12).forEach { order ->
            val morning = AdhkarCatalog.byId("morning:$order")!!
            val evening = AdhkarCatalog.byId("evening:$order")!!
            assertEquals(morning.title, evening.title)
            assertEquals(morning.text, evening.text)
            assertEquals(morning.counts, evening.counts)
        }
    }

    @Test
    fun `lookup by id resolves items and rejects unknown ids`() {
        val item = AdhkarCatalog.byId("evening:5")
        assertNotNull(item)
        assertEquals("دعاء الحفظ", item!!.title)
        assertEquals(listOf(3), item.counts)
        assertNull(AdhkarCatalog.byId(null))
        assertNull(AdhkarCatalog.byId("morning:99"))
        assertNull(AdhkarCatalog.byId("night:1"))
    }

    @Test
    fun `goals cover every allowed count of every dhikr`() {
        AdhkarPeriod.entries.forEach { period ->
            val goals = AdhkarCatalog.goals(period)
            val expected = AdhkarCatalog.items(period).sumOf { it.counts.size }
            assertEquals(expected, goals.size)
            goals.forEach { goal ->
                assertNotNull(goal.count)
                assertTrue(goal.count!! in goal.item.counts)
                assertEquals(period, goal.item.period)
            }
        }
        // at-tahleel contributes two goals per period, the rest one each: 13 per period.
        assertEquals(13, AdhkarCatalog.goals(AdhkarPeriod.MORNING).size)
        assertEquals(13, AdhkarCatalog.goals(AdhkarPeriod.EVENING).size)
        // The misc library exposes a goal only for adhkar with a fixed count.
        val miscFixed = AdhkarCatalog.misc.filter { it.hasFixedCount }
        assertEquals(miscFixed.sumOf { it.counts.size }, AdhkarCatalog.goals(AdhkarPeriod.MISCELLANEOUS).size)
        AdhkarCatalog.misc.filter { !it.hasFixedCount }.forEach { open ->
            assertTrue(AdhkarCatalog.goals(AdhkarPeriod.MISCELLANEOUS).none { it.item.id == open.id })
        }
    }

    @Test
    fun `misc library has at least twenty complete referenced entries`() {
        val misc = AdhkarCatalog.misc
        assertTrue("expected at least 20 misc adhkar, found ${misc.size}", misc.size >= 20)
        assertEquals((1..misc.size).toList(), misc.map { it.order })
        misc.forEach { item ->
            assertEquals(AdhkarPeriod.MISCELLANEOUS, item.period)
            assertTrue("empty title for ${item.id}", item.title.isNotBlank())
            assertTrue("empty body for ${item.id}", item.body.isNotBlank())
            assertTrue("empty meaning for ${item.id}", item.meaning.isNotBlank())
            assertTrue("empty virtue for ${item.id}", item.virtue.isNotBlank())
            assertTrue("missing occasion for ${item.id}", !item.occasion.isNullOrBlank())
            assertTrue("missing source for ${item.id}", !item.source.isNullOrBlank())
            assertTrue(
                "source url for ${item.id} must be a direct sunnah.com link",
                item.sourceUrl != null && item.sourceUrl!!.startsWith("https://sunnah.com/")
            )
            assertTrue("missing grade for ${item.id}", !item.grade.isNullOrBlank())
            // Only authentic narrations: the grade always starts with صحيح or حسن.
            assertTrue(
                "unexpected grade for ${item.id}: ${item.grade}",
                item.grade!!.startsWith("صحيح") || item.grade!!.startsWith("حسن")
            )
        }
        // The library covers both fixed-count and open-ended adhkar.
        assertTrue(misc.any { it.hasFixedCount })
        assertTrue(misc.any { !it.hasFixedCount })
    }

    @Test
    fun `misc items keep distinct texts and sources are varied`() {
        val misc = AdhkarCatalog.misc
        val texts = misc.map { it.body }
        assertEquals(texts.size, texts.toSet().size)
        assertTrue("sources should cover several books", misc.map { it.sourceUrl!!.substringAfter("sunnah.com/").substringBefore(":") }.toSet().size >= 4)
        assertTrue("at least one hasan narration", misc.any { it.grade!!.startsWith("حسن") })
    }

    @Test
    fun `share text carries the dhikr and its reference`() {
        val item = AdhkarCatalog.byId("misc:2")!!
        val shared = item.shareText()
        assertTrue(shared.contains(item.title))
        assertTrue(shared.contains(item.text))
        assertTrue(shared.contains("الفضل: ${item.virtue}"))
        assertTrue(shared.contains("المصدر: ${item.source}"))
        assertTrue(shared.contains("الدرجة: ${item.grade}"))
        assertTrue(shared.contains("— من تطبيق ذِكر"))

        val morning = AdhkarCatalog.byId("morning:2")!!
        val sharedMorning = morning.shareText()
        assertTrue(sharedMorning.contains(morning.title))
        assertTrue(sharedMorning.contains(morning.text))
        assertTrue(sharedMorning.contains("الفضل: ${morning.virtue}"))
        assertTrue(!sharedMorning.contains("المصدر:"))
    }

    @Test
    fun `goal count phrase distinguishes fixed and open goals`() {
        assertEquals("بدون عدد محدد", goalCountPhrase(null))
        assertEquals("بعدد ٣", goalCountPhrase(3))
        assertEquals("بعدد ١٠٠", goalCountPhrase(100))
    }

    @Test
    fun `next and previous stay inside the same section`() {
        assertEquals("morning:2", AdhkarCatalog.next(AdhkarCatalog.byId("morning:1")!!)!!.id)
        assertEquals("morning:1", AdhkarCatalog.previous(AdhkarCatalog.byId("morning:2")!!)!!.id)
        assertNull(AdhkarCatalog.previous(AdhkarCatalog.byId("morning:1")!!))
        assertNull(AdhkarCatalog.next(AdhkarCatalog.byId("morning:12")!!))

        assertEquals("misc:2", AdhkarCatalog.next(AdhkarCatalog.byId("misc:1")!!)!!.id)
        assertNull(AdhkarCatalog.previous(AdhkarCatalog.byId("misc:1")!!))
        assertNull(AdhkarCatalog.next(AdhkarCatalog.byId("misc:${AdhkarCatalog.misc.size}")!!))
        assertEquals("misc:1", AdhkarCatalog.previous(AdhkarCatalog.byId("misc:2")!!)!!.id)
        // Never crosses into another section.
        AdhkarCatalog.all.forEach { item ->
            AdhkarCatalog.next(item)?.let { assertEquals(item.period, it.period) }
            AdhkarCatalog.previous(item)?.let { assertEquals(item.period, it.period) }
        }
    }

    @Test
    fun `misc period resolves from its key`() {
        assertEquals(AdhkarPeriod.MISCELLANEOUS, AdhkarPeriod.fromKey("misc"))
        assertEquals(AdhkarPeriod.MISCELLANEOUS, AdhkarPeriod.fromKeyOrNull("misc"))
        assertNull(AdhkarPeriod.fromKeyOrNull("unknown"))
        assertNull(AdhkarPeriod.fromKeyOrNull(null))
        assertEquals(AdhkarPeriod.MORNING, AdhkarPeriod.fromKey(null))
        assertEquals(listOf("morning", "evening", "misc"), AdhkarPeriod.entries.map { it.key })
    }

    @Test
    fun `count wording follows arabic number rules`() {
        assertEquals("مرة واحدة", countOptionLabel(1))
        assertEquals("٣ مرات", countOptionLabel(3))
        assertEquals("١٠ مرات", countOptionLabel(10))
        assertEquals("١٠٠ مرة", countOptionLabel(100))
    }

    private fun AdhkarItem.goalOptions(): List<AdhkarGoal> = counts.map { AdhkarGoal(this, it) }
}
