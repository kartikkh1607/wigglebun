package com.kartikkhandelwal.wigglebun.ui.home

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.kartikkhandelwal.wigglebun.ui.pet.LocalTapReactionPicker
import com.kartikkhandelwal.wigglebun.ui.pet.TapReactionPicker
import kotlin.random.Random
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kartikkhandelwal.wigglebun.ui.theme.WigglebunTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The speech bubble took over from the mood chip, so TalkBack must read it, with the pet. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi", application = Application::class)
class HomeSceneTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun show(state: HomeUiState) = composeRule.setContent {
        CompositionLocalProvider(
            LocalInspectionMode provides true,
            // Always the mood's first answer, so the line after a tap is known.
            LocalTapReactionPicker provides { TapReactionPicker(FirstPick) },
        ) { WigglebunTheme { HomeScreen(state) } }
    }

    /** A Random whose every pick is the first choice. */
    private object FirstPick : Random() {
        override fun nextBits(bitCount: Int): Int = 0
    }

    private fun tapPet(node: SemanticsNodeInteraction) {
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        node.performSemanticsAction(SemanticsActions.OnClick)
        // The tap writes state outside a composition; with the clock paused nothing else would
        // tell the recomposer, and the next frame would still show the mood's line.
        Snapshot.sendApplyNotifications()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
    }

    private fun shown(text: String): Int = composeRule.onAllNodesWithText(text).fetchSemanticsNodes().size

    @Test
    fun aTapGetsAnAnswerInTheBubbleThenTheMoodsLineComesBack() {
        show(HomePreviewStates.Tired)
        tapPet(composeRule.onNodeWithText("Getting sleepy… stretch with me?"))
        assertEquals(1, shown("Yawn… a stretch would help us."))
        assertEquals(0, shown("Getting sleepy… stretch with me?"))
        composeRule.mainClock.advanceTimeBy(TAP_LINE_MILLIS + 200)
        assertEquals(0, shown("Yawn… a stretch would help us."))
        assertEquals(1, shown("Getting sleepy… stretch with me?"))
    }

    @Test
    fun aSleepingPetMumblesInABubbleForAMoment() {
        show(HomePreviewStates.Asleep)
        tapPet(composeRule.onNodeWithContentDescription("Bun, sleeping"))
        assertEquals(1, shown("Zzz…"))
        composeRule.mainClock.advanceTimeBy(TAP_LINE_MILLIS + 200)
        assertEquals(0, shown("Zzz…"))
    }

    @Test
    fun thePetAndItsBubbleAreOneItem() {
        show(HomePreviewStates.Tired)
        // The merged node that holds the bubble's words also describes the pet.
        val node = composeRule.onNodeWithText("Getting sleepy… stretch with me?").fetchSemanticsNode()
        val description = node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
        assertEquals(listOf("Bun, energy draining from sitting"), description)
    }

    @Test
    fun theTalkBackActionOnThePetNamesIt() {
        show(HomePreviewStates.Tired)
        // The pet's click action is merged into the same item as its bubble; its label is what
        // TalkBack says after "Double tap to": "Pet Bun", never "Pet ".
        val node = composeRule.onNodeWithText("Getting sleepy… stretch with me?").fetchSemanticsNode()
        val label = node.config.getOrNull(SemanticsActions.OnClick)?.label
        assertEquals("Pet Bun", label)
    }

    @Test
    fun eachMoodHasItsLine() {
        mapOf(
            HomePreviewStates.Happy to "Feeling bouncy!",
            HomePreviewStates.Stiff to "So stiff… walk with me?",
            HomePreviewStates.OnWalk to "Ooh, a walk!",
            HomePreviewStates.Celebrate to "Ahh, much better!",
        ).forEach { (state, line) ->
            assertEquals(line, state.line?.let { lineText(it) })
        }
    }

    @Test
    fun noBubbleWhileAsleep() {
        show(HomePreviewStates.Asleep)
        listOf("Feeling bouncy!", "Getting sleepy… stretch with me?").forEach {
            assertEquals(0, composeRule.onAllNodesWithText(it).fetchSemanticsNodes().size)
        }
    }

    private fun lineText(line: PetLine): String = when (line) {
        PetLine.HAPPY -> "Feeling bouncy!"
        PetLine.TIRED -> "Getting sleepy… stretch with me?"
        PetLine.STIFF -> "So stiff… walk with me?"
        PetLine.WALK -> "Ooh, a walk!"
        PetLine.CELEBRATE -> "Ahh, much better!"
    }
}
