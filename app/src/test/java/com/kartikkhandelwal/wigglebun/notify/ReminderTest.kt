package com.kartikkhandelwal.wigglebun.notify

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kartikkhandelwal.wigglebun.data.time.AppClock
import com.kartikkhandelwal.wigglebun.domain.model.ActivePet
import com.kartikkhandelwal.wigglebun.domain.model.BreakType
import com.kartikkhandelwal.wigglebun.domain.model.PetId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class ReminderTest {

    private val context: Application = ApplicationProvider.getApplicationContext()
    private val notifier = ReminderNotifier(context, NotificationManagerCompat.from(context)).apply { createChannel() }
    private val systemNotifications = shadowOf(context.getSystemService<NotificationManager>()!!)

    @Test
    fun withoutPermissionReminderIsSkippedQuietly() {
        shadowOf(context).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertFalse(notifier.canPost())
        assertFalse(notifier.showReminder(ActivePet.Default, BreakType.NECK, snoozesLeft = 3))
        assertTrue(systemNotifications.allNotifications.isEmpty())
    }

    /** CLAUDE.md §5.5: our own notice, on its own channel, saying when and how to cancel. */
    @Test
    fun trialEndingSaysTheDateAndHowToCancel() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertTrue(notifier.showTrialEnding(java.time.Instant.parse("2026-11-18T10:00:00Z")))
        val n = systemNotifications.allNotifications.single()
        assertEquals(ReminderNotifier.TRIAL_CHANNEL_ID, n.channelId)
        assertTrue(n.extras.getCharSequence("android.title").toString().startsWith("Your free trial ends on "))
        assertTrue(n.extras.getCharSequence("android.title").toString().contains("2026"))
        assertTrue(n.extras.getCharSequence("android.text").toString().contains("Google Play"))
        assertTrue(n.actions.isNullOrEmpty())
    }

    @Test
    fun trialEndingNeedsThePermissionToo() {
        shadowOf(context).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertFalse(notifier.showTrialEnding(java.time.Instant.parse("2026-11-18T10:00:00Z")))
        assertTrue(systemNotifications.allNotifications.isEmpty())
    }

    @Test
    fun reminderHasDoneSnoozeSkip() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertTrue(notifier.showReminder(ActivePet(PetId.BUN, chosenName = "Mochi"), BreakType.NECK, snoozesLeft = 3))
        val n = systemNotifications.allNotifications.single()
        assertEquals(ReminderNotifier.CHANNEL_ID, n.channelId)
        assertEquals(listOf("Done", "Snooze 10 min", "Skip"), n.actions.map { it.title.toString() })
        assertTrue(n.extras.getCharSequence("android.text").toString().contains("Mochi"))
        assertEquals("Time for a Bun Break", n.extras.getCharSequence("android.title").toString())
    }

    @Test
    fun snoozeHiddenWhenNoneLeft() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        notifier.showReminder(ActivePet.Default, BreakType.WALK, snoozesLeft = 0)
        val n = systemNotifications.allNotifications.single()
        assertEquals(listOf("Done", "Skip"), n.actions.map { it.title.toString() })
        assertTrue(n.extras.getCharSequence("android.text").toString().contains("Bun"))
    }

    /** M8: the reminder speaks as the active pet; Bun's chosen name never sticks to another pet. */
    @Test
    fun reminderUsesTheActivePetsName() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        notifier.showReminder(ActivePet(PetId.TOAST, chosenName = "Mochi"), BreakType.WALK, snoozesLeft = 3)
        val text = systemNotifications.allNotifications.single().extras.getCharSequence("android.text").toString()
        assertTrue(text, text.contains("Toast"))
        assertFalse(text, text.contains("Mochi"))
    }

    @Test
    fun schedulesOneInexactAlarmInRealTime() {
        val alarmManager = context.getSystemService<AlarmManager>()!!
        val clock = AppClock()
        val scheduler = ReminderScheduler(context, alarmManager, clock)
        val shadow = shadowOf(alarmManager)

        val at = clock.instant().plus(Duration.ofMinutes(45))
        scheduler.schedule(at)
        val alarm = shadow.scheduledAlarms.single()
        assertEquals(AlarmManager.RTC_WAKEUP, alarm.type)
        assertEquals(at.toEpochMilli(), alarm.triggerAtMs)
        assertTrue(alarm.isAllowWhileIdle)

        // Fast clock: 45 app-minutes away is ~45 real seconds away.
        clock.setSpeed(AppClock.FAST_SPEED)
        val realNow = System.currentTimeMillis()
        scheduler.schedule(clock.instant().plus(Duration.ofMinutes(45)))
        val fast = shadow.scheduledAlarms.single() // same PendingIntent replaces the old alarm
        assertTrue(fast.triggerAtMs - realNow in 44_000..46_000)

        scheduler.schedule(null)
        assertNull(shadow.peekNextScheduledAlarm())
    }

    /** B3: break reminders play the pet's chirp, on a new channel (a channel's sound can't change). */
    @Test
    fun breakRemindersChirpOnTheirOwnChannel() {
        val channel = NotificationManagerCompat.from(context).getNotificationChannelCompat(ReminderNotifier.CHANNEL_ID)!!
        assertEquals("android.resource://${context.packageName}/raw/reminder_chirp", channel.sound.toString())
        assertEquals(android.media.AudioAttributes.USAGE_NOTIFICATION, channel.audioAttributes!!.usage)
        assertEquals(NotificationManagerCompat.IMPORTANCE_DEFAULT, channel.importance)
        assertEquals(null, NotificationManagerCompat.from(context).getNotificationChannelCompat(ReminderNotifier.LEGACY_CHANNEL_ID))
        // The sound file is in the app.
        assertTrue(context.resources.getIdentifier(ReminderNotifier.REMINDER_SOUND, "raw", context.packageName) != 0)
    }

    /** An install from the tests has the old channel: it goes, and a silenced choice carries over. */
    @Test
    fun theOldChannelIsReplacedKeepingHowLoudItWas() {
        val manager = NotificationManagerCompat.from(context)
        manager.deleteNotificationChannel(ReminderNotifier.CHANNEL_ID)
        manager.createNotificationChannel(
            androidx.core.app.NotificationChannelCompat.Builder(ReminderNotifier.LEGACY_CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName("Break reminders")
                .build(),
        )
        notifier.createChannel()
        assertEquals(null, manager.getNotificationChannelCompat(ReminderNotifier.LEGACY_CHANNEL_ID))
        assertEquals(NotificationManagerCompat.IMPORTANCE_LOW, manager.getNotificationChannelCompat(ReminderNotifier.CHANNEL_ID)!!.importance)
    }
}
