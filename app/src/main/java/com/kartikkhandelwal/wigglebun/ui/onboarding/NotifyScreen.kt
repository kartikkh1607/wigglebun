package com.kartikkhandelwal.wigglebun.ui.onboarding

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.dropUnlessResumed
import com.kartikkhandelwal.wigglebun.R
import com.kartikkhandelwal.wigglebun.domain.model.Mood
import com.kartikkhandelwal.wigglebun.ui.pet.PetSpecs
import com.kartikkhandelwal.wigglebun.ui.pet.PetView
import com.kartikkhandelwal.wigglebun.ui.theme.Card
import com.kartikkhandelwal.wigglebun.ui.theme.Coral
import com.kartikkhandelwal.wigglebun.ui.theme.Dimens
import com.kartikkhandelwal.wigglebun.ui.theme.Ink
import com.kartikkhandelwal.wigglebun.ui.theme.InkMuted
import com.kartikkhandelwal.wigglebun.ui.theme.WigglebunTextStyles
import com.kartikkhandelwal.wigglebun.ui.theme.WigglebunTheme

private val P = Dimens.OnboardingPanel

/**
 * Whether onboarding shows the reminders step (CLAUDE.md §6.2). Only Android 13+ has a
 * notification permission to ask for (POST_NOTIFICATIONS); below that, or once it is granted,
 * there's nothing to ask and the step is skipped without being shown.
 */
internal fun needsNotificationStep(sdkInt: Int, granted: () -> Boolean): Boolean =
    sdkInt >= Build.VERSION_CODES.TIRAMISU && !granted()

/** [needsNotificationStep] for this phone, read when Interval moves on. */
internal fun Context.shouldShowNotificationStep(): Boolean = needsNotificationStep(Build.VERSION.SDK_INT) {
    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
}

/**
 * The reminders step: "Turn on reminders" opens the system's own dialog, and whatever the answer
 * (allowed, refused, dismissed) onboarding moves on with [onPermissionAnswered]; "Not now" and
 * Skip move on with [onDone]. It asks once: the Home and Settings setup cards are the way back to
 * it later (`ui/setup/`), and they are left as they are.
 */
@Composable
fun NotifyScreenRoute(
    petName: String,
    onBack: () -> Unit,
    onDone: () -> Unit,
    onPermissionAnswered: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onPermissionAnswered() }
    // One dialog per tap: a second tap lands while the dialog has the screen paused, and is dropped.
    val turnOn = dropUnlessResumed {
        // Only reached on Android 13+ (needsNotificationStep), where the permission exists.
        request.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    NotifyScreen(
        petName = petName,
        onTurnOn = turnOn,
        onNotNow = onDone,
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * Can the pet nudge you? A warm-up before the system's notification dialog: the pet and a sample
 * of the reminder it would send, then why it matters (Bun Breaks, and the trial reminder the
 * paywall promises, §5.5). Skip is the same as "Not now".
 */
@Composable
fun NotifyScreen(
    petName: String,
    onTurnOn: () -> Unit,
    onNotNow: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OnboardingPanelScreen(
        step = 4,
        title = stringResource(R.string.notify_title, petName),
        body = stringResource(R.string.notify_body, petName),
        panelHeight = P.NotifyPanelHeight,
        onBack = onBack,
        onSkip = onNotNow,
        onContinue = onTurnOn,
        continueText = stringResource(R.string.notify_turn_on),
        secondaryText = stringResource(R.string.setup_not_now),
        onSecondary = onNotNow,
        modifier = modifier,
        scene = { scale -> NotifyScene(petName, scale) },
        answer = {},
    )
}

/** The pet, and under it the reminder it would send, drawn like a notification. */
@Composable
private fun NotifyScene(petName: String, scale: Float) {
    // Below Back and Skip, which grow with the font, as on the Interval step.
    val fontScale = LocalDensity.current.fontScale
    val top = P.TopButtonsClear + P.TopButtonsClearPerFont * (fontScale - 1f).coerceAtLeast(0f)
    Column(
        Modifier.fillMaxWidth().padding(top = top, bottom = P.NotifyPreviewBottom),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PetView(energy = 1f, mood = Mood.HAPPY, spec = PetSpecs.Bun, name = petName, modifier = Modifier.size(P.NotifyPetSize * scale))
        ReminderPreview(petName, Modifier.padding(start = P.NotifyPreviewHorizontal, end = P.NotifyPreviewHorizontal, top = P.NotifyPreviewTop))
    }
}

/**
 * A sample Bun Break reminder, in the words ReminderNotifier uses: its title and one of
 * `reminder_texts` with the pet's name (the first, so the screen looks the same every time).
 */
@Composable
private fun ReminderPreview(petName: String, modifier: Modifier = Modifier) {
    val text = stringArrayResource(R.array.reminder_texts).first().format(petName)
    val description = stringResource(R.string.notify_preview_description)
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(P.NotifyPreviewRadius))
            .background(Card)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(P.NotifyPreviewPadding),
        verticalArrangement = Arrangement.spacedBy(P.NotifyPreviewLineGap),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(P.NotifyPreviewHeaderGap)) {
            Icon(painterResource(R.drawable.ic_notification), contentDescription = null, tint = Coral, modifier = Modifier.size(P.NotifyPreviewIcon))
            Text(
                stringResource(R.string.notify_preview_header, stringResource(R.string.app_name)),
                style = MaterialTheme.typography.labelMedium,
                color = InkMuted,
            )
        }
        Text(stringResource(R.string.reminder_title), style = WigglebunTextStyles.StrongLabel, color = Ink)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Ink)
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun NotifyPreview() {
    WigglebunTheme { NotifyScreen("Bun", {}, {}, {}) }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun NotifyLongNamePreview() {
    WigglebunTheme { NotifyScreen("WWWWWWWWWWWW", {}, {}, {}) }
}

@Preview(widthDp = 360, heightDp = 640)
@Composable
internal fun NotifySmallPhonePreview() {
    WigglebunTheme { NotifyScreen("Bun", {}, {}, {}) }
}

@Preview(widthDp = 360, heightDp = 640, fontScale = 2f)
@Composable
internal fun NotifySmallHugeFontPreview() {
    WigglebunTheme { NotifyScreen("Bun", {}, {}, {}) }
}
