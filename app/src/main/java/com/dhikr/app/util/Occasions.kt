package com.dhikr.app.util

import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

/** A well-known Hijri occasion and how many days are left until it. */
data class UpcomingOccasion(
    val title: String,
    val daysUntil: Long,
    val hijriDay: Int,
    val hijriMonth: Int
)

/**
 * Finds the nearest upcoming occasion in the Umm al-Qura Hijri calendar (the same calendar the app
 * shows for the Hijri date) and phrases the countdown in clear, natural Arabic.
 */
object Occasions {

    private data class Event(val month: Int, val day: Int, val title: String)

    // Ordered by Hijri month. The nearest event in time wins, so the order only breaks ties.
    private val events = listOf(
        Event(1, 1, "العام الهجري الجديد"),
        Event(1, 10, "عاشوراء"),
        Event(7, 27, "الإسراء والمعراج"),
        Event(9, 1, "رمضان"),
        Event(10, 1, "عيد الفطر"),
        Event(12, 9, "يوم عرفة"),
        Event(12, 10, "عيد الأضحى")
    )

    /** The nearest occasion on or after [today], or null if the calendar cannot produce one. */
    fun next(today: LocalDate): UpcomingOccasion? {
        val hijri = HijrahDate.from(today)
        val year = hijri.get(ChronoField.YEAR)
        var best: UpcomingOccasion? = null
        // Check this Hijri year and the next one, so occasions early in the year are still found
        // when today falls after them in the same year (e.g. late Dhul-Hijjah -> Muharram).
        for (yearOffset in 0..1) {
            for (event in events) {
                val candidate = runCatching { HijrahDate.of(year + yearOffset, event.month, event.day) }
                    .getOrNull() ?: continue
                val days = ChronoUnit.DAYS.between(today, LocalDate.from(candidate))
                if (days >= 0 && (best == null || days < best.daysUntil)) {
                    best = UpcomingOccasion(event.title, days, event.day, event.month)
                }
            }
        }
        return best
    }

    /** The nearest occasion relative to today, shifted by the user's manual Hijri offset. */
    fun upcoming(
        offsetDays: Int = 0,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): UpcomingOccasion? = next(LocalDate.now(zoneId).plusDays(offsetDays.toLong()))

    /**
     * Natural Arabic countdown with correct number agreement:
     * اليوم: رمضان — غدًا: عيد الفطر — بعد غد: يوم عرفة — باقي ٥ أيام على رمضان — باقي ٤١ يومًا على رمضان
     * — وبعد المئة والمضاعفات: باقي ١٠٠ يوم على رمضان.
     */
    fun label(occasion: UpcomingOccasion): String {
        val name = occasion.title
        val days = occasion.daysUntil
        return when {
            days == 0L -> "اليوم: $name"
            days == 1L -> "غدًا: $name"
            days == 2L -> "بعد غد: $name"
            days in 3L..10L -> "باقي ${ArabicText.formatNumber(days)} أيام على $name"
            days % 100L == 0L -> "باقي ${ArabicText.formatNumber(days)} يوم على $name"
            else -> "باقي ${ArabicText.formatNumber(days)} يومًا على $name"
        }
    }
}
