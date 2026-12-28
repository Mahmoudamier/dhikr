package com.dhikr.app.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.dhikr.app.MainActivity
import com.dhikr.app.R
import com.dhikr.app.data.AdhkarPeriod

/** Builds and posts the daily adhkar reminder notification. Local only: no server, no push. */
object ReminderNotifier {

    const val CHANNEL_ID = "adhkar_reminders"

    fun title(period: AdhkarPeriod): String = when (period) {
        AdhkarPeriod.MORNING -> "حان وقت أذكار الصباح 🌅"
        AdhkarPeriod.EVENING -> "حان وقت أذكار المساء 🌙"
        AdhkarPeriod.MISCELLANEOUS -> ""
    }

    fun body(period: AdhkarPeriod): String = when (period) {
        AdhkarPeriod.MORNING -> "ابدأ ورد الصباح بهدوء وطمأنينة، واضغط لفتح الأذكار."
        AdhkarPeriod.EVENING -> "ابدأ ورد المساء بهدوء وطمأنينة، واضغط لفتح الأذكار."
        AdhkarPeriod.MISCELLANEOUS -> ""
    }

    /** Registers the reminder channel (Android 8+). Safe to call repeatedly. */
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "تذكير الأذكار",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيه يومي لأذكار الصباح والمساء"
        }
        manager.createNotificationChannel(channel)
    }

    /** True when the app may post notifications right now (runtime permission + app-level switch). */
    fun canPost(context: Context): Boolean {
        val runtimeGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** Posts the reminder of [period]. Returns false when notifications are not allowed. */
    fun show(context: Context, period: AdhkarPeriod): Boolean {
        if (period == AdhkarPeriod.MISCELLANEOUS) return false
        if (!canPost(context)) return false
        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_PERIOD, period.key)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            ReminderScheduler.requestCode(period),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title(period))
            .setContentText(body(period))
            .setStyle(NotificationCompat.BigTextStyle().bigText(body(period)))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
        return try {
            NotificationManagerCompat.from(context).notify(ReminderScheduler.requestCode(period), notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
