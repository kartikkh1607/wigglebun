package com.kartikkhandelwal.wigglebun.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kartikkhandelwal.wigglebun.MainActivity
import com.kartikkhandelwal.wigglebun.R
import com.kartikkhandelwal.wigglebun.domain.model.ActivePet
import com.kartikkhandelwal.wigglebun.domain.model.BreakType
import com.kartikkhandelwal.wigglebun.ui.labelRes
import com.kartikkhandelwal.wigglebun.ui.pet.displayName
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/** Builds and posts the "Bun Break" reminder (CLAUDE.md §9). */
@Singleton
class ReminderNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val manager: NotificationManagerCompat,
) {

    /**
     * Creates the channels; safe to call on every app start.
     *
     * Break reminders play the pet's own chirp (`res/raw/reminder_chirp`, B3). A channel's sound
     * is fixed once the channel exists, and installs from the internal and closed tests already
     * have [LEGACY_CHANNEL_ID] with the phone's default sound, so the chirp needs a new channel id.
     * The old channel is deleted (Android then lists it under "deleted categories"), after
     * carrying over how loud the user had set it: a user who had silenced or blocked break
     * reminders keeps them silenced or blocked.
     */
    fun createChannel() {
        val previous = manager.getNotificationChannelCompat(LEGACY_CHANNEL_ID)
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, previous?.importance ?: NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.channel_break_reminders_name))
                .setDescription(context.getString(R.string.channel_break_reminders_description))
                .setSound(reminderSound(), reminderAudio)
                .build(),
        )
        if (previous != null) manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
        // Its own channel, so muting break reminders doesn't also hide the trial's end.
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(TRIAL_CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.channel_trial_name))
                .setDescription(context.getString(R.string.channel_trial_description))
                .build(),
        )
    }

    /**
     * Whether a notification would actually be shown. On Android 13+ this needs the
     * POST_NOTIFICATIONS runtime permission, asked once in onboarding (the reminders step before
     * the first stretch) and after that from the Home and Settings setup cards; until it is
     * granted, reminders (the trial-end one too) silently no-op and the in-app timer keeps working (§10).
     */
    fun canPost(): Boolean {
        if (!manager.areNotificationsEnabled()) return false
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    /** Returns true if the reminder was posted. */
    @SuppressLint("MissingPermission") // checked in canPost()
    fun showReminder(pet: ActivePet, suggested: BreakType, snoozesLeft: Int): Boolean {
        if (!canPost()) return false
        val name = pet.displayName(context)
        val texts = context.resources.getStringArray(R.array.reminder_texts)
        val text = texts[Random.nextInt(texts.size)].format(name)
        val suggestion = context.getString(
            R.string.reminder_suggestion,
            context.getString(suggested.labelRes),
            suggested.durationMinutes,
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.notification_accent))
            .setContentTitle(context.getString(R.string.reminder_title))
            .setContentText(text)
            .setSubText(suggestion)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .addAction(0, context.getString(R.string.action_done), BreakActionReceiver.intent(context, BreakActionReceiver.ACTION_DONE, suggested))
        if (snoozesLeft > 0) {
            builder.addAction(0, context.getString(R.string.action_snooze), BreakActionReceiver.intent(context, BreakActionReceiver.ACTION_SNOOZE, suggested))
        }
        builder.addAction(0, context.getString(R.string.action_skip), BreakActionReceiver.intent(context, BreakActionReceiver.ACTION_SKIP, suggested))

        return try {
            manager.notify(NOTIFICATION_ID, builder.build())
            true
        } catch (_: SecurityException) {
            false // permission revoked between the check and the post
        }
    }

    fun cancel() = manager.cancel(NOTIFICATION_ID)

    /**
     * "Your free trial ends on 18 Nov 2026" (CLAUDE.md §5.5): Android sends no such notice itself.
     * Returns true if it was posted; like every notification it needs the permission.
     */
    @SuppressLint("MissingPermission") // checked in canPost()
    fun showTrialEnding(endsAt: Instant): Boolean {
        if (!canPost()) return false
        val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(endsAt.atZone(ZoneId.systemDefault()))
        val text = context.getString(R.string.trial_reminder_text)
        val notification = NotificationCompat.Builder(context, TRIAL_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.notification_accent))
            .setContentTitle(context.getString(R.string.trial_reminder_title, date))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .build()
        return try {
            manager.notify(TRIAL_NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    /** By resource name, not id: the channel keeps this address across app updates. */
    private fun reminderSound(): Uri = Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/raw/$REMINDER_SOUND")

    private val reminderAudio = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    companion object {
        /** Break reminders, with the pet's chirp (B3). */
        const val CHANNEL_ID = "break_reminders_chirp"
        /** The first break reminders channel, with the default sound; deleted on start (see [createChannel]). */
        const val LEGACY_CHANNEL_ID = "break_reminders"
        /** `res/raw/reminder_chirp.ogg`, made by design/sounds/generate_sounds.py. */
        const val REMINDER_SOUND = "reminder_chirp"
        const val NOTIFICATION_ID = 1
        const val TRIAL_CHANNEL_ID = "trial"
        const val TRIAL_NOTIFICATION_ID = 2
    }
}
