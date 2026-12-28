package com.dhikr.app.widget

import com.dhikr.app.data.AdhkarCatalog
import com.dhikr.app.data.AdhkarPeriod
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetContentTest {

    @Test
    fun weekdaysAreNamedInArabicFromMondayToSunday() {
        // 2026-12-28 is a Monday.
        val monday = LocalDate.of(2026, 12, 28)
        assertEquals("الاثنين", WidgetContent.weekdayName(monday))
        assertEquals("الثلاثاء", WidgetContent.weekdayName(monday.plusDays(1)))
        assertEquals("الجمعة", WidgetContent.weekdayName(monday.plusDays(4)))
        assertEquals("الأحد", WidgetContent.weekdayName(monday.plusDays(6)))
    }

    @Test
    fun morningWirdRunsFromFourInTheMorningUntilFourInTheAfternoon() {
        assertEquals(AdhkarPeriod.MORNING, WidgetContent.periodForHour(4))
        assertEquals(AdhkarPeriod.MORNING, WidgetContent.periodForHour(12))
        assertEquals(AdhkarPeriod.MORNING, WidgetContent.periodForHour(15))
        assertEquals(AdhkarPeriod.EVENING, WidgetContent.periodForHour(16))
        assertEquals(AdhkarPeriod.EVENING, WidgetContent.periodForHour(23))
        assertEquals(AdhkarPeriod.EVENING, WidgetContent.periodForHour(0))
        assertEquals(AdhkarPeriod.EVENING, WidgetContent.periodForHour(3))
    }

    @Test
    fun adhkarOfTheDayAlwaysComesFromTheMatchingWirdAndFitsThePreview() {
        var date = LocalDate.of(2026, 1, 1)
        val morningIds = mutableSetOf<String>()
        val eveningIds = mutableSetOf<String>()
        repeat(60) {
            val morning = WidgetContent.adhkarOfDay(date, 7)
            assertEquals(AdhkarPeriod.MORNING, morning.period)
            assertEquals(AdhkarPeriod.MORNING, morning.item.period)
            assertTrue(morning.item.text.length <= WidgetContent.PREVIEW_MAX_CHARS)
            morningIds += morning.item.id

            val evening = WidgetContent.adhkarOfDay(date, 20)
            assertEquals(AdhkarPeriod.EVENING, evening.period)
            assertEquals(AdhkarPeriod.EVENING, evening.item.period)
            assertTrue(evening.item.text.length <= WidgetContent.PREVIEW_MAX_CHARS)
            eveningIds += evening.item.id
            date = date.plusDays(1)
        }
        // Over two months the rotation must visit several adhkar, not stick to one.
        assertTrue(morningIds.size >= 4)
        assertTrue(eveningIds.size >= 4)
    }

    @Test
    fun adhkarOfTheDayIsStableForTheSameDayAndMovesTheNextDay() {
        val date = LocalDate.of(2027, 3, 15)
        assertEquals(
            WidgetContent.adhkarOfDay(date, 9).item.id,
            WidgetContent.adhkarOfDay(date, 11).item.id
        )
        val tomorrow = WidgetContent.adhkarOfDay(date.plusDays(1), 9).item
        val pool = AdhkarCatalog.items(AdhkarPeriod.MORNING)
            .filter { it.text.length <= WidgetContent.PREVIEW_MAX_CHARS }
        assertNotNull(tomorrow)
        assertTrue(pool.size > 1)
        // Consecutive days take consecutive items of the pool, so they always differ when the pool has 2+.
        assertTrue(tomorrow.id != WidgetContent.adhkarOfDay(date, 9).item.id)
    }

    @Test
    fun sessionsLabelFollowsArabicNumberAgreement() {
        assertEquals("٠ جلسة", WidgetContent.sessionsLabel(0))
        assertEquals("جلسة واحدة", WidgetContent.sessionsLabel(1))
        assertEquals("جلستان", WidgetContent.sessionsLabel(2))
        assertEquals("٣ جلسات", WidgetContent.sessionsLabel(3))
        assertEquals("١٠ جلسات", WidgetContent.sessionsLabel(10))
        assertEquals("١١ جلسة", WidgetContent.sessionsLabel(11))
        assertEquals("٣٤ جلسة", WidgetContent.sessionsLabel(34))
        assertEquals("١٢٣ جلسة", WidgetContent.sessionsLabel(123))
    }
}
