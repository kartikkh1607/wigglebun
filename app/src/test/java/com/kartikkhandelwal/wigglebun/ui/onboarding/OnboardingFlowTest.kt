package com.kartikkhandelwal.wigglebun.ui.onboarding

import android.Manifest
import android.app.Application
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.hasSetTextAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kartikkhandelwal.wigglebun.domain.sitting.SittingSettings
import com.kartikkhandelwal.wigglebun.ui.paywall.PaywallActions
import com.kartikkhandelwal.wigglebun.ui.paywall.PaywallPreviewStates
import com.kartikkhandelwal.wigglebun.ui.paywall.PaywallScreen
import com.kartikkhandelwal.wigglebun.ui.theme.WigglebunTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/** Walks the steps with real navigation. Inspection mode keeps the pet still, so Compose goes idle. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi", application = Application::class)
class OnboardingFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val saved = mutableListOf<String>()
    private var finished = 0
    private var backDispatcher: OnBackPressedDispatcher? = null

    /** What the reminders step asked the system for; [permissionAnswer] is the dialog's answer. */
    private val requested = mutableListOf<String>()
    private var permissionAnswer = true

    /** Stands in for the system's permission dialog: answers at once, as the user would. */
    private val registryOwner = object : ActivityResultRegistryOwner {
        override val activityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
                requested += input.toString()
                dispatchResult(requestCode, permissionAnswer)
            }
        }
    }

    private fun start() {
        var draft by mutableStateOf("")
        var hours by mutableStateOf(WorkHoursDraft())
        var hoursProblem by mutableStateOf<WorkHoursProblem?>(null)
        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true, LocalActivityResultRegistryOwner provides registryOwner) {
                WigglebunTheme {
                    OnboardingFlow(
                        nameDraft = draft,
                        workHours = hours,
                        hoursProblem = hoursProblem,
                        intervalMinutes = SittingSettings.DEFAULT_INTERVAL_MINUTES,
                        actions = OnboardingActions(
                            onNameChange = { draft = it },
                            onSaveName = { saved += "name" },
                            // As OnboardingViewModel does: edits clear the reason, Continue checks.
                            onToggleDay = {
                                hours = hours.toggled(it)
                                hoursProblem = null
                            },
                            onSaveWorkHours = {
                                hours.canSave && run {
                                    hoursProblem = hours.problem
                                    (hoursProblem == null).also { ok -> if (ok) saved += "hours" }
                                }
                            },
                            onSaveInterval = { saved += "interval" },
                            onFinish = { finished++ },
                        ),
                        sessionContent = { onExit, onCompleted ->
                            Column {
                                Text("session")
                                Button(onClick = onExit) { Text("close session") }
                                Button(onClick = onCompleted) { Text("session done") }
                            }
                        },
                        // The real screen with sample plans; the Hilt-backed route isn't available here.
                        paywallContent = { name, onClose, onEntitled ->
                            PaywallScreen(
                                state = PaywallPreviewStates.yearly,
                                petName = name,
                                actions = PaywallActions(onClose = onClose, onPurchase = onEntitled),
                            )
                        },
                    )
                    backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
                }
            }
        }
    }

    private fun tap(text: String) = composeRule.onNodeWithText(text).performClick()

    @Test
    fun wakingThePetThenNamingIt() {
        start()
        composeRule.onNodeWithText("Tap to wake them up").assertIsDisplayed()

        tap("Tap to wake them up")
        // The stretch plays out, then the pet says hello on the naming screen.
        composeRule.mainClock.advanceTimeBy(2_000)
        composeRule.onNodeWithText("Hi! That was some nap!").assertIsDisplayed()
        composeRule.onNodeWithText("What will you call me?").assertIsDisplayed()

        composeRule.onNode(hasSetTextAction()).performTextInput("Biscuit")
        composeRule.onNodeWithText("7/12").assertIsDisplayed()
        tap("Nice to meet you!")

        composeRule.onNodeWithText("When do you work?").assertIsDisplayed()
        tap("Continue")

        composeRule.onNodeWithText("How often should I nudge you?").assertIsDisplayed()
        tap("Continue")

        // Android 13+ without the permission (Robolectric grants nothing): the reminders step.
        composeRule.onNodeWithText("Can Biscuit nudge you?").assertIsDisplayed()
        composeRule.onNodeWithText("Biscuit is getting stiff… 2-minute stretch?").assertIsDisplayed()
        tap("Turn on reminders")
        assertEquals(listOf(Manifest.permission.POST_NOTIFICATIONS), requested)

        composeRule.onNodeWithText("Stretch with Biscuit").assertIsDisplayed()
        tap("Start stretching")
        composeRule.onNodeWithText("session").assertIsDisplayed()
        tap("session done")

        composeRule.onNodeWithText("Keep Biscuit moving with you").assertIsDisplayed()
        assertEquals(0, finished) // not until the paywall is left behind
        tap("Start 7-day free trial")

        assertEquals(listOf("name", "hours", "interval"), saved)
        assertEquals(1, finished)
    }

    /** Closing the session earns nothing and goes back to the offer, not on to the paywall. */
    @Test
    fun closingTheStretchGoesBackToTheOffer() {
        toTheStretchOffer()
        tap("Start stretching")
        tap("close session")
        composeRule.onNodeWithText("Start stretching").assertIsDisplayed()
        composeRule.onNodeWithText("Keep Bun moving with you").assertDoesNotExist()
    }

    /** The stretch offer has the same Back as the other steps: it goes back to the interval question. */
    @Test
    fun backFromTheStretchOfferGoesToTheInterval() {
        toTheStretchOffer()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("How often should I nudge you?").assertIsDisplayed()
    }

    /** Leaving the paywall with Back finishes onboarding, as closing the real one will (§5.5). */
    @Test
    fun backOnThePaywallFinishes() {
        toTheStretchOffer()
        tap("Skip")
        composeRule.waitForIdle() // the paywall has to be on screen for its Back to be registered
        composeRule.runOnUiThread { backDispatcher!!.onBackPressed() }
        composeRule.waitForIdle()
        assertEquals(1, finished)
    }

    private fun toTheStretchOffer() {
        start()
        repeat(5) {
            tap("Skip")
            composeRule.waitForIdle()
        }
    }

    private fun toggle(day: DayOfWeek) =
        composeRule.onNodeWithContentDescription(day.getDisplayName(TextStyle.FULL, Locale.getDefault())).performClick()

    /**
     * No work days means the pet would never wake. The moment the last day is unticked, Continue
     * turns off and the reason shows above it; ticking a day brings Continue back. Skip always
     * moves on.
     */
    @Test
    fun noWorkDaysTurnsContinueOffAtOnce() {
        start()
        tap("Skip")
        tap("Skip")
        DayOfWeek.entries.take(4).forEach(::toggle)
        composeRule.onNodeWithText("Pick at least one work day", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Continue").assertIsEnabled()

        toggle(DayOfWeek.FRIDAY)
        composeRule.onNodeWithText("Pick at least one work day", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Continue").assertIsNotEnabled()
        tap("Continue")
        composeRule.onNodeWithText("When do you work?").assertIsDisplayed()

        toggle(DayOfWeek.MONDAY)
        composeRule.onNodeWithText("Pick at least one work day", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Continue").assertIsEnabled()
        toggle(DayOfWeek.MONDAY)
        tap("Skip")
        composeRule.onNodeWithText("How often should I nudge you?").assertIsDisplayed()
        assertTrue(saved.isEmpty())
    }

    /** Back on Hours and Interval goes one step back, with what was answered still there. */
    @Test
    fun backGoesOneStepBack() {
        start()
        tap("Skip")
        composeRule.onNode(hasSetTextAction()).performTextInput("Biscuit")
        tap("Nice to meet you!")
        composeRule.onNodeWithText("When do you work?").assertIsDisplayed()

        tap("Continue")
        composeRule.onNodeWithText("How often should I nudge you?").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithText("When do you work?").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithText("What will you call me?").assertIsDisplayed()
        composeRule.onNodeWithText("7/12").assertIsDisplayed()
    }

    /** "Skip" is on every step and keeps the default: nothing is saved. */
    @Test
    fun skippingEveryStepSavesNothing() {
        start()
        tap("Skip")
        composeRule.onNodeWithText("What will you call me?").assertIsDisplayed()
        tap("Skip")
        composeRule.onNodeWithText("When do you work?").assertIsDisplayed()
        tap("Skip")
        composeRule.onNodeWithText("How often should I nudge you?").assertIsDisplayed()
        tap("Skip")
        composeRule.onNodeWithText("Can Bun nudge you?").assertIsDisplayed()
        tap("Skip")
        composeRule.onNodeWithText("Stretch with Bun").assertIsDisplayed()
        tap("Skip")
        composeRule.onNodeWithText("Keep Bun moving with you").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close").performClick()
        assertTrue(saved.isEmpty())
        assertTrue(requested.isEmpty())
        assertEquals(1, finished)
    }

    private fun toTheRemindersStep() {
        start()
        repeat(3) {
            tap("Skip")
            composeRule.waitForIdle()
        }
        tap("Continue")
        composeRule.onNodeWithText("Can Bun nudge you?").assertIsDisplayed()
    }

    /** A refusal in the system's dialog moves on to the stretch too; nothing asks again. */
    @Test
    fun refusingRemindersStillMovesOn() {
        permissionAnswer = false
        toTheRemindersStep()
        tap("Turn on reminders")
        composeRule.onNodeWithText("Stretch with Bun").assertIsDisplayed()
        assertEquals(listOf(Manifest.permission.POST_NOTIFICATIONS), requested)
    }

    /**
     * "Not now" moves on without the system's dialog, and the step is offered once: Back from the
     * stretch offer goes to Interval, and Interval's Continue then goes straight to the stretch.
     */
    @Test
    fun notNowMovesOnAndIsNotAskedAgain() {
        toTheRemindersStep()
        tap("Not now")
        composeRule.onNodeWithText("Stretch with Bun").assertIsDisplayed()
        assertTrue(requested.isEmpty())

        composeRule.runOnUiThread { backDispatcher!!.onBackPressed() }
        composeRule.onNodeWithText("How often should I nudge you?").assertIsDisplayed()
        tap("Continue")
        composeRule.onNodeWithText("Stretch with Bun").assertIsDisplayed()
        composeRule.onNodeWithText("Can Bun nudge you?").assertDoesNotExist()
    }

    /** Back on the reminders step goes to Interval. */
    @Test
    fun backOnTheRemindersStepGoesToInterval() {
        toTheRemindersStep()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithText("How often should I nudge you?").assertIsDisplayed()
    }

    /** Already allowed (e.g. restored from a backup or granted in Settings): no step to show. */
    @Test
    fun alreadyGrantedSkipsTheRemindersStep() {
        shadowOf(ApplicationProvider.getApplicationContext<Application>()).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        start()
        repeat(3) {
            tap("Skip")
            composeRule.waitForIdle()
        }
        tap("Continue")
        composeRule.onNodeWithText("Stretch with Bun").assertIsDisplayed()
        composeRule.onNodeWithText("Can Bun nudge you?").assertDoesNotExist()
    }

    /** Android 12 and lower have no notification permission to ask for: Interval goes straight to the stretch. */
    @Config(sdk = [32])
    @Test
    fun belowAndroid13SkipsTheRemindersStep() {
        start()
        repeat(3) {
            tap("Skip")
            composeRule.waitForIdle()
        }
        tap("Continue")
        composeRule.onNodeWithText("Stretch with Bun").assertIsDisplayed()
        composeRule.onNodeWithText("Can Bun nudge you?").assertDoesNotExist()
        assertTrue(requested.isEmpty())
    }
}
