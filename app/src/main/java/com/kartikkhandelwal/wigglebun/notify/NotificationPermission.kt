package com.kartikkhandelwal.wigglebun.notify

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Whether the app holds POST_NOTIFICATIONS. Only Android 13+ has that runtime permission; below
 * it there's nothing to grant, so this is true. (The user can still switch notifications off in
 * the phone's settings: [ReminderNotifier.canPost] checks that too.)
 */
internal fun Context.hasNotificationPermission(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
