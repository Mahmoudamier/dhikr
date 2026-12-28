package com.dhikr.app.reminder

import com.dhikr.app.data.AdhkarPeriod
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure logic of the daily reminders: next trigger time, distinct request codes and wording. */
class ReminderSchedulerTest {

    private val zone = ZoneId.of("Asia/Riyadh")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): ZonedDateTime =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone)

    @Test
    fun `same day trigger when the time is still ahead`() {
        val next = ReminderScheduler.nextTriggerAt(390, at(2026, 12, 28, 5, 0))
        assertEquals(at(2026, 12, 28, 6, 30), next)
    }

    @Test
    fun `next day trigger when the time already passed`() {
        val next = ReminderScheduler.nextTriggerAt(390, at(2026, 12, 28, 7, 0))
        assertEquals(at(2026, 12, 29, 6, 30), next)
    }

    @Test
    fun `exactly at the trigger time schedules the following day`() {
        val next = ReminderScheduler.nextTriggerAt(390, at(2026, 12, 28, 6, 30))
        assertEquals(at(2026, 12, 29, 6, 30), next)
    }

    @Test
    fun `evening reminder defaults to six in the afternoon`() {
        val next = ReminderScheduler.nextTriggerAt(1080, at(2026, 12, 28, 9, 0))
        assertEquals(at(2026, 12, 28, 18, 0), next)
        assertTrue(next.isAfter(at(2026, 12, 28, 9, 0)))
    }

    @Test
    fun `trigger rolls over month and year boundaries`() {
        val next = ReminderScheduler.nextTriggerAt(0, at(2026, 12, 31, 23, 50))
        assertEquals(at(2027, 1, 1, 0, 0), next)
    }

    @Test
    fun `out of range minutes are clamped`() {
        assertEquals(at(2026, 12, 28, 23, 59), ReminderScheduler.nextTriggerAt(5000, at(2026, 12, 28, 10, 0)))
        assertEquals(at(2026, 12, 29, 0, 0), ReminderScheduler.nextTriggerAt(-5, at(2026, 12, 28, 10, 0)))
    }

    @Test
    fun `seconds and nanos of now are ignored`() {
        val now = ZonedDateTime.of(2026, 12, 28, 6, 29, 59, 999_000_000, zone)
        assertEquals(at(2026, 12, 28, 6, 30), ReminderScheduler.nextTriggerAt(390, now))
    }

    @Test
    fun `request codes are distinct so morning and evening alarms never collide`() {
        val codes = AdhkarPeriod.entries.map { ReminderScheduler.requestCode(it) }
        assertEquals(codes.size, codes.toSet().size)
        assertNotEquals(ReminderScheduler.requestCode(AdhkarPeriod.MORNING), ReminderScheduler.requestCode(AdhkarPeriod.EVENING))
    }

    @Test
    fun `reminder texts match the requested wording`() {
        assertEquals("حان وقت أذكار الصباح 🌅", ReminderNotifier.title(AdhkarPeriod.MORNING))
        assertEquals("حان وقت أذكار المساء 🌙", ReminderNotifier.title(AdhkarPeriod.EVENING))
        assertTrue(ReminderNotifier.body(AdhkarPeriod.MORNING).isNotBlank())
        assertTrue(ReminderNotifier.body(AdhkarPeriod.EVENING).isNotBlank())
        assertEquals("", ReminderNotifier.title(AdhkarPeriod.MISCELLANEOUS))
    }
}
