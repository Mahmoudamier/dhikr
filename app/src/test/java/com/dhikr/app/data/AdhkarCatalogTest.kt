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
        assertEquals(24, AdhkarCatalog.all.size)
    }

    @Test
    fun `ids are unique and follow the period order scheme`() {
        val ids = AdhkarCatalog.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        AdhkarCatalog.morning.forEach { assertEquals("morning:${it.order}", it.id) }
        AdhkarCatalog.evening.forEach { assertEquals("evening:${it.order}", it.id) }
        AdhkarCatalog.all.forEach { assertEquals(it.period, AdhkarPeriod.fromKey(it.id.substringBefore(':'))) }
    }

    @Test
    fun `every dhikr is complete`() {
        AdhkarCatalog.all.forEach { item ->
            assertTrue("empty title for ${item.id}", item.title.isNotBlank())
            assertTrue("empty text for ${item.id}", item.text.isNotBlank())
            assertTrue("no counts for ${item.id}", item.counts.isNotEmpty())
            assertTrue("invalid count for ${item.id}", item.counts.all { it in 1..1000 })
            assertTrue("empty count label for ${item.id}", item.countLabel.isNotBlank())
            assertTrue("empty meaning for ${item.id}", item.meaning.isNotBlank())
            assertTrue("empty virtue for ${item.id}", item.virtue.isNotBlank())
            assertEquals("default count must be first", item.counts.first(), item.defaultCount)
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
                assertTrue(goal.count in goal.item.counts)
                assertEquals(period, goal.item.period)
            }
        }
        // at-tahleel contributes two goals per period, the rest one each: 13 per period.
        assertEquals(13, AdhkarCatalog.goals(AdhkarPeriod.MORNING).size)
        assertEquals(13, AdhkarCatalog.goals(AdhkarPeriod.EVENING).size)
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
