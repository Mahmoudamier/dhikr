package com.dhikr.app.util

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ArabicTextTest {

    @Test
    fun `converts ascii digits to arabic indic digits`() {
        assertEquals("٠١٢٣٤٥٦٧٨٩", ArabicText.toArabicDigits("0123456789"))
        assertEquals("العدد ٢٥", ArabicText.toArabicDigits("العدد 25"))
    }

    @Test
    fun `converts arabic and persian digits back to ascii`() {
        assertEquals("0123456789", ArabicText.toAsciiDigits("٠١٢٣٤٥٦٧٨٩"))
        assertEquals("0123456789", ArabicText.toAsciiDigits("۰۱۲۳۴۵۶۷۸۹"))
        assertEquals("123", ArabicText.toAsciiDigits("1٢3"))
    }

    @Test
    fun `formats numbers with arabic thousands separator`() {
        assertEquals("٠", ArabicText.formatNumber(0))
        assertEquals("٧", ArabicText.formatNumber(7))
        assertEquals("٣٣", ArabicText.formatNumber(33))
        assertEquals("١٠٠", ArabicText.formatNumber(100))
        assertEquals("١٬٠٠٠", ArabicText.formatNumber(1000))
        assertEquals("١٬٢٣٤", ArabicText.formatNumber(1234))
        assertEquals("١٢٬٣٤٥", ArabicText.formatNumber(12345))
        assertEquals("١٬٠٠٠٬٠٠٠", ArabicText.formatNumber(1_000_000))
        assertEquals("٢٬١٤٧٬٤٨٣٬٦٤٧", ArabicText.formatNumber(Int.MAX_VALUE.toLong()))
    }

    @Test
    fun `formats progress in natural arabic order`() {
        assertEquals("٧ من ٣٣", ArabicText.formatProgress(7, 33))
        assertEquals("٠ من ١٬٠٠٠", ArabicText.formatProgress(0, 1000))
        assertEquals("١٢٣ من ١٢٣", ArabicText.formatProgress(123, 123))
    }

    @Test
    fun `formats negative numbers with a real minus sign`() {
        assertEquals("−٣", ArabicText.formatNumber(-3))
        assertEquals("−١٬٢٥٠", ArabicText.formatNumber(-1250))
    }

    @Test
    fun `long and int overloads agree`() {
        assertEquals(ArabicText.formatNumber(1234L), ArabicText.formatNumber(1234))
    }

    @Test
    fun `formats date and time in arabic`() {
        val zone = ZoneId.of("UTC")
        val morning = ZonedDateTime.of(2026, 12, 27, 5, 16, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals("٢٧ ديسمبر ٢٠٢٦، ٥:١٦ ص", ArabicText.formatDateTime(morning, zone))

        val noon = ZonedDateTime.of(2026, 1, 5, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals("٥ يناير ٢٠٢٦، ١٢:٠٠ م", ArabicText.formatDateTime(noon, zone))

        val night = ZonedDateTime.of(2026, 7, 9, 23, 59, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals("٩ يوليو ٢٠٢٦، ١١:٥٩ م", ArabicText.formatDateTime(night, zone))
    }

    @Test
    fun `formats date only`() {
        val zone = ZoneId.of("UTC")
        val millis = ZonedDateTime.of(2026, 3, 1, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals("١ مارس ٢٠٢٦", ArabicText.formatDate(millis, zone))
    }

    @Test
    fun `formats time of day in twelve hour arabic`() {
        assertEquals("١٢:٠٠ ص", ArabicText.formatTimeOfDay(0))
        assertEquals("١:٠٥ ص", ArabicText.formatTimeOfDay(65))
        assertEquals("٦:٣٠ ص", ArabicText.formatTimeOfDay(390))
        assertEquals("١٢:٠٠ م", ArabicText.formatTimeOfDay(720))
        assertEquals("٦:٠٠ م", ArabicText.formatTimeOfDay(1080))
        assertEquals("١١:٥٩ م", ArabicText.formatTimeOfDay(1439))
        // Out-of-range input is clamped to a valid time of day.
        assertEquals("١٢:٠٠ ص", ArabicText.formatTimeOfDay(-10))
        assertEquals("١١:٥٩ م", ArabicText.formatTimeOfDay(5000))
    }
}

class HijriDateTest {

    private val sampleDates = listOf(
        LocalDate.of(2024, 3, 11) to HijriDateInfo(1, 9, 1445),   // 1 Ramadan 1445
        LocalDate.of(2025, 3, 1) to HijriDateInfo(1, 9, 1446),    // 1 Ramadan 1446
        LocalDate.of(2026, 12, 27) to HijriDateInfo(18, 7, 1448)  // 18 Rajab 1448
    )

    @Test
    fun `maps gregorian dates to umm al qura hijri dates`() {
        // java.time's HijrahDate uses the Umm al-Qura calendar.
        for ((gregorian, expected) in sampleDates) {
            assertEquals("Failed for $gregorian", expected, HijriDate.fromLocalDate(gregorian))
        }
    }

    @Test
    fun `formats hijri date in arabic`() {
        assertEquals("١ رمضان ١٤٤٥ هـ", HijriDate.format(HijriDateInfo(1, 9, 1445)))
        assertEquals("١٨ رجب ١٤٤٨ هـ", HijriDate.format(HijriDateInfo(18, 7, 1448)))
        assertEquals("٢٩ ذو الحجة ١٤٤٧ هـ", HijriDate.format(HijriDateInfo(29, 12, 1447)))
    }

    @Test
    fun `manual offset shifts the hijri day`() {
        val zone = ZoneId.of("UTC")
        val base = HijriDate.today(0, zone)
        val plusOne = HijriDate.today(1, zone)
        val minusOne = HijriDate.today(-1, zone)
        assertNotEquals(base, plusOne)
        assertNotEquals(base, minusOne)
        assertEquals(HijriDate.fromLocalDate(LocalDate.now(zone).plusDays(1)), plusOne)
        assertEquals(HijriDate.fromLocalDate(LocalDate.now(zone).minusDays(1)), minusOne)
    }

    @Test
    fun `month name falls back safely for out of range values`() {
        assertEquals("١٥ ذو الحجة ١٤٤٨ هـ", HijriDate.format(HijriDateInfo(15, 99, 1448)))
    }
}
