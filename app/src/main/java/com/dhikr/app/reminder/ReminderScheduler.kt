package com.dhikr.app.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.dhikr.app.data.AdhkarPeriod
import com.dhikr.app.data.AppSettings
import com.dhikr.app.data.REMINDER_PERIODS
import com.dhikr.app.data.isReminderEnabled
import com.dhikr.app.data.reminderMinute
import java.time.ZonedDateTime

/**
 * Schedules the daily morning/evening adhkar reminders with [AlarmManager].
 *
 * Each enabled reminder is a single alarm for its next occurrence; when it fires,
 * [ReminderReceiver] posts the notification and schedules the following day. Alarms are local to
 * the device (no server, no push) and are restored after a reboot or a time/timezone change by
 * [BootReceiver].
 *
 * Exact alarms are used when the system allows them; otherwise the alarm falls back to
 * `setAndAllowWhileIdle`, which still fires in Doze but may be delayed by a few minutes.
 */
object ReminderScheduler {

    const val ACTION_REMINDER = "com.dhikr.app.action.ADHKAR_REMINDER"
    const val EXTRA_PERIOD = "com.dhikr.app.extra.REMINDER_PERIOD"

    fun requestCode(period: AdhkarPeriod): Int = when (period) {
        AdhkarPeriod.MORNING -> 4101
        AdhkarPeriod.EVENING -> 4102
        AdhkarPeriod.MISCELLANEOUS -> 4100
    }

    /** The next time [minuteOfDay] occurs strictly after [now] in the device time zone. */
    fun nextTriggerAt(minuteOfDay: Int, now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime {
        val minute = minuteOfDay.coerceIn(0, 1439)
        val candidate = now
            .withHour(minute / 60)
            .withMinute(minute % 60)
            .withSecond(0)
            .withNano(0)
        return if (candidate.isAfter(now)) candidate else candidate.plusDays(1)
    }

    /** Brings the alarms in line with [settings]: one alarm per enabled reminder, none for the rest. */
    fun syncAll(context: Context, settings: AppSettings) {
        REMINDER_PERIODS.forEach { period ->
            if (settings.isReminderEnabled(period)) {
                schedule(context, period, settings.reminderMinute(period))
            } else {
                cancel(context, period)
            }
        }
    }

    /** Schedules the next occurrence of [period]'s reminder at [minuteOfDay] (minutes from midnight). */
    fun schedule(context: Context, period: AdhkarPeriod, minuteOfDay: Int) {
        if (period == AdhkarPeriod.MISCELLANEOUS) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = nextTriggerAt(minuteOfDay).toInstant().toEpochMilli()
        val operation = pendingIntent(context, period)
        if (canScheduleExact(alarmManager)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
                return
            } catch (_: SecurityException) {
                // Permission revoked between the check and the call: use the inexact fallback below.
            }
        }
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
    }

    fun cancel(context: Context, period: AdhkarPeriod) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(pendingIntent(context, period))
    }

    private fun pendingIntent(context: Context, period: AdhkarPeriod): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_REMINDER
            putExtra(EXTRA_PERIOD, period.key)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode(period),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun canScheduleExact(alarmManager: AlarmManager): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
}
