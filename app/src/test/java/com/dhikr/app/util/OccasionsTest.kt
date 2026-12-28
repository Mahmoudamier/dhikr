package com.dhikr.app.util

import java.time.LocalDate
import java.time.chrono.HijrahDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OccasionsTest {

    private fun hijri(year: Int, month: Int, day: Int): LocalDate =
        LocalDate.from(HijrahDate.of(year, month, day))

    @Test
    fun findsTheNearestOccasionWithAnAccurateCountdown() {
        val ramadan = hijri(1448, 9, 1)

        val before = Occasions.next(ramadan.minusDays(14))!!
        assertEquals("رمضان", before.title)
        assertEquals(14L, before.daysUntil)
        assertEquals("باقي ١٤ يومًا على رمضان", Occasions.label(before))

        val soon = Occasions.next(ramadan.minusDays(5))!!
        assertEquals("باقي ٥ أيام على رمضان", Occasions.label(soon))

        val tomorrow = Occasions.next(ramadan.minusDays(1))!!
        assertEquals("غدًا: رمضان", Occasions.label(tomorrow))

        val dayAfterTomorrow = Occasions.next(ramadan.minusDays(2))!!
        assertEquals("بعد غد: رمضان", Occasions.label(dayAfterTomorrow))
    }

    @Test
    fun onTheOccasionDayTheCountdownSaysToday() {
        val eid = hijri(1448, 10, 1)
        val today = Occasions.next(eid)!!
        assertEquals("عيد الفطر", today.title)
        assertEquals(0L, today.daysUntil)
        assertEquals("اليوم: عيد الفطر", Occasions.label(today))
    }

    @Test
    fun afterRamadanComesEidThenArafahThenEidAlAdha() {
        val ramadan = hijri(1448, 9, 1)
        val eidFitr = hijri(1448, 10, 1)
        val arafah = hijri(1448, 12, 9)
        val eidAdha = hijri(1448, 12, 10)

        val afterRamadan = Occasions.next(ramadan.plusDays(1))!!
        assertEquals("عيد الفطر", afterRamadan.title)
        assertEquals(java.time.temporal.ChronoUnit.DAYS.between(ramadan.plusDays(1), eidFitr), afterRamadan.daysUntil)

        val afterEidFitr = Occasions.next(eidFitr.plusDays(1))!!
        assertEquals("يوم عرفة", afterEidFitr.title)
        assertEquals(java.time.temporal.ChronoUnit.DAYS.between(eidFitr.plusDays(1), arafah), afterEidFitr.daysUntil)

        val onArafah = Occasions.next(arafah)!!
        assertEquals("يوم عرفة", onArafah.title)
        assertEquals(0L, onArafah.daysUntil)
        assertEquals("اليوم: يوم عرفة", Occasions.label(onArafah))

        val afterArafah = Occasions.next(arafah.plusDays(1))!!
        assertEquals("عيد الأضحى", afterArafah.title)
        assertEquals(0L, afterArafah.daysUntil)
        assertEquals(arafah.plusDays(1), eidAdha)

        val afterEidAdha = Occasions.next(eidAdha.plusDays(2))!!
        assertEquals("العام الهجري الجديد", afterEidAdha.title)
        assertEquals(
            java.time.temporal.ChronoUnit.DAYS.between(eidAdha.plusDays(2), hijri(1449, 1, 1)),
            afterEidAdha.daysUntil
        )
    }

    @Test
    fun everyDayOfTheYearHasANearestOccasionWithinReasonableRange() {
        var day = LocalDate.of(2026, 1, 1)
        repeat(400) {
            val occasion = Occasions.next(day)
            assertNotNull("no occasion for $day", occasion)
            val found = occasion!!
            assertTrue("days out of range for $day: ${found.daysUntil}", found.daysUntil in 0..360)
            assertTrue(Occasions.label(found).isNotBlank())
            // Moving one day forward brings the same occasion one day closer.
            if (found.daysUntil > 0) {
                assertEquals(found.daysUntil - 1, Occasions.next(day.plusDays(1))!!.daysUntil)
            }
            day = day.plusDays(1)
        }
    }

    @Test
    fun labelUsesCorrectArabicNumberAgreement() {
        fun label(days: Long) = Occasions.label(UpcomingOccasion("رمضان", days, 1, 9))
        assertEquals("باقي ٣ أيام على رمضان", label(3))
        assertEquals("باقي ١٠ أيام على رمضان", label(10))
        assertEquals("باقي ١١ يومًا على رمضان", label(11))
        assertEquals("باقي ١٠٠ يوم على رمضان", label(100))
        assertEquals("باقي ١٢٣ يومًا على رمضان", label(123))
    }
}
