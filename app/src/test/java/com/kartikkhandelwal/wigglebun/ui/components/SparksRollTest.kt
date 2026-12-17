package com.kartikkhandelwal.wigglebun.ui.components

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kartikkhandelwal.wigglebun.ui.motion.LocalReducedMotion
import com.kartikkhandelwal.wigglebun.ui.theme.WigglebunTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The sparks pill's roll-up (A8): old number → new one in a few ticks, once per increase. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class SparksRollTest {

    @get:Rule val composeRule = createComposeRule()

    private var sparks by mutableIntStateOf(30)

    /** The number the pill would show, read straight from [rememberRollingCount]. */
    private var shown = -1

    private fun show(reducedMotion: Boolean = false) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
                // The pill itself hides its digits from the semantics tree (it reads "30 sparks"
                // as one label), so the test shows the rolling number on its own.
                WigglebunTheme {
                    shown = rememberRollingCount(sparks)
                    Text(shown.toString())
                }
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
    }

    /**
     * Changes the balance as a ViewModel would. The write happens outside any composition, so the
     * snapshot change is sent on at once: with the test clock paused nothing else would tell the
     * recomposer, and the next frame would still draw the old balance.
     */
    private fun changeBalance(value: Int) {
        sparks = value
        Snapshot.sendApplyNotifications()
    }

    private fun advance(millis: Long) = composeRule.mainClock.advanceTimeBy(millis)

    @Test
    fun firstShowDoesNotRoll() {
        show()
        assertEquals(30, shown)
    }

    @Test
    fun aGainRollsUpThroughTheNumbersInBetween() {
        show()
        changeBalance(45)
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(30, shown)
        advance(SparkRoll.START_DELAY_MILLIS + SparkRoll.STEP_MILLIS * 4)
        assertTrue("mid-roll shows $shown", shown in 31..44)
        advance(SparkRoll.STEP_MILLIS * 12)
        assertEquals(45, shown)
    }

    @Test
    fun aSpendShowsTheNewNumberAtOnce() {
        show()
        changeBalance(5)
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(5, shown)
    }

    @Test
    fun removeAnimationsShowsTheNewNumberAtOnce() {
        show(reducedMotion = true)
        changeBalance(80)
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(80, shown)
    }

    @Test
    fun stepsAndValues() {
        assertEquals(1, rollSteps(1))
        assertEquals(5, rollSteps(5))
        assertEquals(SparkRoll.MAX_STEPS, rollSteps(250))
        assertEquals(30, rollValue(30, 45, 0, 10))
        assertEquals(36, rollValue(30, 45, 4, 10))
        assertEquals(45, rollValue(30, 45, 10, 10))
        // Every tick moves the number, and the last one lands on the new balance.
        val values = (1..10).map { rollValue(100, 350, it, 10) }
        assertEquals(values.sorted().distinct(), values)
        assertEquals(350, values.last())
    }
}
