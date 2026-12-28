package com.dhikr.app.util

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.ZoneId

data class HijriDateInfo(val day: Int, val month: Int, val year: Int)

/**
 * Hijri (Umm al-Qura) date helper backed by java.time.chrono.HijrahDate.
 * The user can shift it by a few days manually to match local moon sighting.
 */
object HijriDate {

    private val monthNames = arrayOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    fun fromLocalDate(date: LocalDate): HijriDateInfo {
        val hijri = HijrahDate.from(date)
        return HijriDateInfo(
            day = hijri.get(ChronoField.DAY_OF_MONTH),
            month = hijri.get(ChronoField.MONTH_OF_YEAR),
            year = hijri.get(ChronoField.YEAR)
        )
    }

    fun today(offsetDays: Int = 0, zoneId: ZoneId = ZoneId.systemDefault()): HijriDateInfo =
        fromLocalDate(LocalDate.now(zoneId).plusDays(offsetDays.toLong()))

    /** Month and year only, e.g. «رجب ١٤٤٨ هـ». Used by the hijri widget next to the big day number. */
    fun formatMonthYear(info: HijriDateInfo): String {
        val monthName = monthNames[(info.month - 1).coerceIn(0, monthNames.lastIndex)]
        // Years are never digit-grouped: ١٤٤٨ هـ, not ١٬٤٤٨ هـ.
        val yearText = ArabicText.toArabicDigits(info.year.toString())
        return "$monthName $yearText هـ"
    }

    fun format(info: HijriDateInfo): String =
        "${ArabicText.formatNumber(info.day)} ${formatMonthYear(info)}"

    fun formatToday(offsetDays: Int = 0): String = format(today(offsetDays))
}
