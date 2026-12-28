package com.dhikr.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dhikr.app.data.AdhkarPeriod
import com.dhikr.app.data.SettingsRepository
import com.dhikr.app.data.isReminderEnabled
import com.dhikr.app.data.reminderMinute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Fired by the alarm of one reminder. Posts the notification and schedules the next day's alarm.
 * The current settings are read first so a reminder that was switched off while the alarm was in
 * flight never notifies.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val period = AdhkarPeriod.fromKeyOrNull(intent.getStringExtra(ReminderScheduler.EXTRA_PERIOD))
            ?.takeIf { it != AdhkarPeriod.MISCELLANEOUS } ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = SettingsRepository(appContext).settings.first()
                if (settings.isReminderEnabled(period)) {
                    ReminderNotifier.show(appContext, period)
                    ReminderScheduler.schedule(appContext, period, settings.reminderMinute(period))
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
