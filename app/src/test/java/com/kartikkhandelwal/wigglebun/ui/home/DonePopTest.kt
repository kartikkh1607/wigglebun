package com.kartikkhandelwal.wigglebun.ui.home

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.kartikkhandelwal.wigglebun.domain.model.BreakType
import com.kartikkhandelwal.wigglebun.ui.motion.LocalReducedMotion
import com.kartikkhandelwal.wigglebun.ui.theme.Dimens
import com.kartikkhandelwal.wigglebun.ui.theme.OnSurface
import com.kartikkhandelwal.wigglebun.ui.theme.Surfaces
import com.kartikkhandelwal.wigglebun.ui.theme.WigglebunTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A break card turning done (D3): its check pops and its icon bounces once, only for the card that
 * just turned done, never on first show, rotation or with "Remove animations".
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi", application = Application::class)
class DonePopTest {

    @get:Rule val composeRule = createComposeRule()

    private var signal by mutableIntStateOf(0)
    private var pop: DonePop? = null

    private fun showPop(initial: Int = 0, reducedMotion: Boolean = false) {
        signal = initial
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
                pop = rememberDonePop(signal)
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
    }

    /** As a ViewModel would: outside any composition, so the paused clock's next frame sees it. */
    private fun bump() {
        signal++
        Snapshot.sendApplyNotifications()
    }

    private fun advance(millis: Long) = composeRule.mainClock.advanceTimeBy(millis)

    private val check get() = pop!!.check()
    private val tile get() = pop!!.tile()

    @Test
    fun firstShowDoesNotPop() {
        showPop(initial = 3)
        advance(100)
        assertEquals(1f, check, 0f)
        assertEquals(1f, tile, 0f)
    }

    @Test
    fun aNewSignalPopsOnceAndSettles() {
        showPop()
        bump()
        advance(CHECK_POP_PEAK_MILLIS.toLong())
        assertTrue("mid-pop check is $check", check > 1.05f)
        assertTrue("mid-pop tile is $tile", tile > 1f)
        advance(1_000)
        assertEquals(1f, check, 0.001f)
        assertEquals(1f, tile, 0.001f)
    }

    @Test
    fun removeAnimationsNeverPops() {
        showPop(reducedMotion = true)
        bump()
        repeat(10) {
            advance(32)
            assertEquals(1f, check, 0f)
            assertEquals(1f, tile, 0f)
        }
    }

    @Test
    fun aRestoredCardDoesNotPopAgain() {
        val restoration = StateRestorationTester(composeRule)
        composeRule.mainClock.autoAdvance = false
        restoration.setContent { pop = rememberDonePop(signal) }
        composeRule.mainClock.advanceTimeByFrame()
        bump()
        advance(1_000)
        restoration.emulateSavedInstanceStateRestore()
        composeRule.mainClock.advanceTimeByFrame()
        advance(CHECK_POP_PEAK_MILLIS.toLong())
        assertEquals(1f, check, 0f)
    }

    @Test
    fun onlyTheNewlyDoneTypesPop() {
        assertEquals(listOf("WALK"), newlyDoneTypes(seen = listOf("NECK"), now = listOf("NECK", "WALK")))
        assertEquals(emptyList<String>(), newlyDoneTypes(seen = listOf("NECK", "WALK"), now = listOf("NECK")))
        assertEquals(emptyList<String>(), newlyDoneTypes(seen = listOf("NECK"), now = listOf("NECK")))

        val start = List(BreakType.entries.size) { 0 }
        val afterWalk = bumpPops(start, listOf("WALK"))
        BreakType.entries.forEach { type ->
            assertEquals(type.name, if (type == BreakType.WALK) 1 else 0, afterWalk[type.ordinal])
        }
        // Two at once (back from a session that finished one while another was done elsewhere).
        val afterTwo = bumpPops(afterWalk, listOf("WALK", "NECK"))
        assertEquals(2, afterTwo[BreakType.WALK.ordinal])
        assertEquals(1, afterTwo[BreakType.NECK.ordinal])
        assertEquals(0, afterTwo[BreakType.WATER.ordinal])
        // An older saved list (fewer types) still works.
        assertEquals(1, bumpPops(emptyList(), listOf("WATER"))[BreakType.WATER.ordinal])
    }

    /** The clock paused mid-pop: the check is at its biggest as it turns green. Reference: home_break_card_mid_pop.png. */
    @Test
    fun midPopScreenshot() {
        var card by mutableStateOf(BreakCardUi(BreakType.NECK, doneToday = false, skippedToday = false, sparksEarned = 0))
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            WigglebunTheme {
                OnSurface(Surfaces.Home) {
                    Box(Modifier.background(Surfaces.Home.background).padding(Dimens.ScreenPadding)) {
                        BreakCard(card = card, onOpen = {}, onCheck = {}, popSignal = signal)
                    }
                }
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        card = card.copy(doneToday = true, sparksEarned = BreakType.NECK.defaultReward)
        bump()
        advance(CHECK_POP_PEAK_MILLIS.toLong())
        composeRule.onRoot().captureRoboImage("home_break_card_mid_pop.png")
    }
}
