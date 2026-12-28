package com.dhikr.app.widget

import com.dhikr.app.data.AdhkarCatalog
import com.dhikr.app.data.AdhkarItem
import com.dhikr.app.data.AdhkarPeriod
import com.dhikr.app.util.ArabicText
import java.time.LocalDate

/** The dhikr shown by the «ورد اليوم» widget: its wird (morning/evening) and the chosen item. */
data class AdhkarOfDay(val period: AdhkarPeriod, val item: AdhkarItem)

/**
 * Pure content rules for the informational widgets (no Android dependencies, unit-tested).
 * Keeping them here means the widget renders exactly what these functions return, on any device.
 */
object WidgetContent {

    /**
     * Only adhkar that fit a three-line preview take part in the daily rotation, so the widget
     * never shows a wall of truncated text. If a wird has no short items, every item is used.
     */
    const val PREVIEW_MAX_CHARS = 170

    /** 04:00–15:59 is the morning wird; 16:00–03:59 is the evening wird. */
    const val MORNING_FROM_HOUR = 4
    const val EVENING_FROM_HOUR = 16

    // java.time DayOfWeek.value: 1 = Monday … 7 = Sunday.
    private val weekdayNames = arrayOf(
        "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد"
    )

    fun weekdayName(date: LocalDate): String = weekdayNames[date.dayOfWeek.value - 1]

    fun periodForHour(hour: Int): AdhkarPeriod =
        if (hour in MORNING_FROM_HOUR until EVENING_FROM_HOUR) {
            AdhkarPeriod.MORNING
        } else {
            AdhkarPeriod.EVENING
        }

    /** Deterministic daily rotation: the same date always shows the same dhikr, the next day the next one. */
    fun adhkarFor(period: AdhkarPeriod, date: LocalDate): AdhkarItem? {
        val all = AdhkarCatalog.items(period)
        val short = all.filter { it.text.length <= PREVIEW_MAX_CHARS }.ifEmpty { all }
        if (short.isEmpty()) return null
        val index = Math.floorMod(date.toEpochDay(), short.size.toLong()).toInt()
        return short[index]
    }

    fun adhkarOfDay(date: LocalDate, hour: Int): AdhkarOfDay {
        val period = periodForHour(hour)
        val item = adhkarFor(period, date) ?: AdhkarCatalog.items(period).first()
        return AdhkarOfDay(period, item)
    }

    /** Arabic number agreement for the sessions chip: جلسة واحدة / جلستان / ٤ جلسات / ٣٤ جلسة. */
    fun sessionsLabel(count: Int): String = when {
        count <= 0 -> "٠ جلسة"
        count == 1 -> "جلسة واحدة"
        count == 2 -> "جلستان"
        count in 3..10 -> "${ArabicText.formatNumber(count)} جلسات"
        else -> "${ArabicText.formatNumber(count)} جلسة"
    }
}
