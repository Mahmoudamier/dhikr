package com.dhikr.app.reminder

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.dhikr.app.data.AdhkarPeriod
import com.dhikr.app.data.SettingsRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Real notifications on the device: channel, wording, per-reminder ids and the receiver guard. */
@RunWith(AndroidJUnit4::class)
class ReminderNotificationTest {

    @get:Rule
    val permissionRule: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val manager: NotificationManager get() = context.getSystemService(NotificationManager::class.java)
    private val settingsRepo: SettingsRepository by lazy { SettingsRepository(context) }

    @Before
    fun clean() {
        manager.cancelAll()
        runBlocking {
            settingsRepo.setReminderEnabled(AdhkarPeriod.MORNING, false)
            settingsRepo.setReminderEnabled(AdhkarPeriod.EVENING, false)
        }
    }

    @After
    fun tearDown() {
        manager.cancelAll()
    }

    private fun reminderNotification(period: AdhkarPeriod): Notification? =
        manager.activeNotifications.firstOrNull { it.id == ReminderScheduler.requestCode(period) }?.notification

    private fun awaitNotification(period: AdhkarPeriod, timeoutMs: Long = 5_000): Notification? {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            reminderNotification(period)?.let { return it }
            Thread.sleep(50)
        }
        return null
    }

    private fun fire(period: AdhkarPeriod) {
        context.sendBroadcast(
            Intent(context, ReminderReceiver::class.java).apply {
                action = ReminderScheduler.ACTION_REMINDER
                putExtra(ReminderScheduler.EXTRA_PERIOD, period.key)
            }
        )
    }

    @Test
    fun notifierPostsMorningReminderWithExpectedTitleAndChannel() {
        assertTrue(ReminderNotifier.show(context, AdhkarPeriod.MORNING))
        val posted = reminderNotification(AdhkarPeriod.MORNING)
        assertNotNull(posted)
        assertEquals("حان وقت أذكار الصباح 🌅", posted!!.extras.getString(Notification.EXTRA_TITLE))
        assertTrue(posted.extras.getString(Notification.EXTRA_TEXT)!!.isNotBlank())
        assertEquals(ReminderNotifier.CHANNEL_ID, posted.channelId)
        assertNotNull(posted.contentIntent)
        val channel = manager.getNotificationChannel(ReminderNotifier.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)
    }

    @Test
    fun notifierPostsEveningReminderWithExpectedTitleAndOwnId() {
        assertTrue(ReminderNotifier.show(context, AdhkarPeriod.EVENING))
        val posted = reminderNotification(AdhkarPeriod.EVENING)
        assertNotNull(posted)
        assertEquals("حان وقت أذكار المساء 🌙", posted!!.extras.getString(Notification.EXTRA_TITLE))

        // Each reminder has its own notification id, so both can coexist.
        assertTrue(ReminderNotifier.show(context, AdhkarPeriod.MORNING))
        assertNotNull(reminderNotification(AdhkarPeriod.MORNING))
        assertNotNull(reminderNotification(AdhkarPeriod.EVENING))
        assertTrue(manager.activeNotifications.size >= 2)
    }

    @Test
    fun receiverPostsTheReminderOnlyWhileItIsEnabled() {
        runBlocking { settingsRepo.setReminderEnabled(AdhkarPeriod.MORNING, true) }
        fire(AdhkarPeriod.MORNING)
        val posted = awaitNotification(AdhkarPeriod.MORNING)
        assertNotNull("enabled reminder should notify when its alarm fires", posted)
        assertEquals("حان وقت أذكار الصباح 🌅", posted!!.extras.getString(Notification.EXTRA_TITLE))

        manager.cancelAll()
        runBlocking { settingsRepo.setReminderEnabled(AdhkarPeriod.MORNING, false) }
        fire(AdhkarPeriod.MORNING)
        Thread.sleep(800)
        assertFalse("a disabled reminder must never notify", reminderNotification(AdhkarPeriod.MORNING) != null)
    }

    @Test
    fun miscPeriodIsNeverNotified() {
        assertFalse(ReminderNotifier.show(context, AdhkarPeriod.MISCELLANEOUS))
        assertTrue(manager.activeNotifications.isEmpty())
        fire(AdhkarPeriod.MISCELLANEOUS)
        Thread.sleep(500)
        assertTrue(manager.activeNotifications.isEmpty())
    }
}
