package com.dhikr.app.util

import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

/** Text and number formatting helpers. The app is Arabic-only, so all digits are Arabic-Indic (٠١٢٣...). */
object ArabicText {

    private val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    private val gregorianMonths = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    fun toArabicDigits(input: String): String = buildString(input.length) {
        for (ch in input) {
            if (ch in '0'..'9') append(arabicDigits[ch - '0']) else append(ch)
        }
    }

    fun toAsciiDigits(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                in '٠'..'٩' -> append(('0' + (ch - '٠')))
                in '۰'..'۹' -> append(('0' + (ch - '۰')))
                else -> append(ch)
            }
        }
    }

    /** Formats a non-negative integer with Arabic-Indic digits and the Arabic thousands separator (٬). */
    fun formatNumber(value: Long): String {
        val negative = value < 0
        val raw = abs(value).toString()
        val grouped = buildString {
            val firstGroup = raw.length % 3
            if (firstGroup > 0) {
                append(raw, 0, firstGroup)
                if (raw.length > firstGroup) append('٬')
            }
            var index = firstGroup
            while (index < raw.length) {
                append(raw, index, index + 3)
                index += 3
                if (index < raw.length) append('٬')
            }
        }
        val converted = toArabicDigits(grouped)
        return if (negative) "−$converted" else converted
    }

    fun formatNumber(value: Int): String = formatNumber(value.toLong())

    /**
     * Progress in natural Arabic order. A raw "٧ / ٣٣" inside an RTL paragraph is reordered by the
     * bidi algorithm and renders as "٣٣ / ٧", so the word "من" is used to keep the numbers in place.
     */
    fun formatProgress(current: Int, target: Int): String =
        "${formatNumber(current)} من ${formatNumber(target)}"

    /** Example: ٦:٣٠ ص — 12-hour clock with Arabic-Indic digits. */
    fun formatTimeOfDay(minuteOfDay: Int): String {
        val minute = minuteOfDay.coerceIn(0, 1439)
        val hour24 = minute / 60
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val mm = toArabicDigits((minute % 60).toString().padStart(2, '0'))
        val period = if (hour24 < 12) "ص" else "م"
        return "${toArabicDigits(hour12.toString())}:$mm $period"
    }

    /** Example: ٢٧ ديسمبر ٢٠٢٦، ٣:٤٥ م */
    fun formatDateTime(timestamp: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val dateTime = Instant.ofEpochMilli(timestamp).atZone(zoneId)
        val day = toArabicDigits(dateTime.dayOfMonth.toString())
        val month = gregorianMonths[dateTime.monthValue - 1]
        val year = toArabicDigits(dateTime.year.toString())
        return "$day $month $year، ${formatTimeOfDay(dateTime.hour * 60 + dateTime.minute)}"
    }

    /** Example: ٢٧ ديسمبر ٢٠٢٦ */
    fun formatDate(timestamp: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val date = Instant.ofEpochMilli(timestamp).atZone(zoneId)
        return "${toArabicDigits(date.dayOfMonth.toString())} ${gregorianMonths[date.monthValue - 1]} ${toArabicDigits(date.year.toString())}"
    }
}
