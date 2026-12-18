package com.kartikkhandelwal.wigglebun.ui.components

import android.app.Application
import androidx.compose.foundation.Indication
import androidx.compose.foundation.LocalIndication
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.kartikkhandelwal.wigglebun.ui.motion.PressDim
import com.kartikkhandelwal.wigglebun.ui.theme.WigglebunTheme
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** iOS-style press feel (motion PR 2): no ripple anywhere, and a quick tap is still seen. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi", application = Application::class)
class PressFeelTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun themeDimsInsteadOfRippling() {
        var indication: Indication? = null
        composeRule.setContent { WigglebunTheme { indication = LocalIndication.current } }
        composeRule.waitForIdle()
        assertSame(PressDim, indication)
    }

    /** A tap that lifts at once still shows the button down (MIN_PRESS_MILLIS). Reference: chunky_button_quick_tap.png. */
    @Test
    fun quickTapStillShowsThePress() {
        composeRule.setContent { WigglebunTheme { ChunkyButton(text = "Quick tap", onClick = {}) } }
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithText("Quick tap").performTouchInput {
            down(center)
            up()
        }
        composeRule.mainClock.advanceTimeBy(MIN_PRESS_MILLIS / 2)
        composeRule.onRoot().captureRoboImage("chunky_button_quick_tap.png")
    }
}
