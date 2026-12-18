package com.kartikkhandelwal.wigglebun.ui.pet

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.kartikkhandelwal.wigglebun.domain.model.Mood
import com.kartikkhandelwal.wigglebun.ui.theme.Cream
import com.kartikkhandelwal.wigglebun.ui.theme.WigglebunTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders every mood at 384 dpi, so the 200×210 dp pet is exactly 480×504 px, the same size
 * as design/widget_png/bun_mood_<mood>.png, for a pixel comparison.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-384dpi", application = Application::class)
class PetViewScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test fun happy() = captureMood(Mood.HAPPY)

    @Test fun tired() = captureMood(Mood.TIRED)

    @Test fun stiff() = captureMood(Mood.STIFF)

    @Test fun stretch() = captureMood(Mood.STRETCH)

    @Test fun celebrate() = captureMood(Mood.CELEBRATE)

    @Test fun sleeping() = captureMood(Mood.SLEEPING)

    @Test
    fun allMoods() {
        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) { PetAllMoodsPreview() }
        }
        composeRule.onRoot().captureRoboImage("pet_all_moods.png")
    }

    /** Break-session poses (M6), to compare with the three frame SVGs. */
    @Test
    fun allPoses() {
        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) { PetAllPosesPreview() }
        }
        composeRule.onRoot().captureRoboImage("pet_all_poses.png")
    }

    /** Celebrations (A7): double hop, spin, wave, big hop. */
    @Test fun celebrationsBun() = captureCelebrations(PetSpecs.Bun, "bun")

    @Test fun celebrationsPip() = captureCelebrations(PetSpecs.Pip, "pip")

    @Test fun celebrationsToast() = captureCelebrations(PetSpecs.Toast, "toast")

    @Test fun celebrationsNimbus() = captureCelebrations(PetSpecs.Nimbus, "nimbus")

    private fun captureCelebrations(spec: PetSpec, name: String) {
        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) { PetCelebrationsPreview(spec) }
        }
        composeRule.onRoot().captureRoboImage("pet_celebrations_$name.png")
    }

    /** The paywall's hello (D1): a one-off wave with ^ ^ eyes, on every pet (its arm out, then up). */
    @Test fun helloWaveBun() = captureHelloWave(PetSpecs.Bun, "bun")

    @Test fun helloWavePip() = captureHelloWave(PetSpecs.Pip, "pip")

    @Test fun helloWaveToast() = captureHelloWave(PetSpecs.Toast, "toast")

    @Test fun helloWaveNimbus() = captureHelloWave(PetSpecs.Nimbus, "nimbus")

    @Test fun helloWaveChai() = captureHelloWave(PetSpecs.Chai, "chai")

    @Test fun helloWaveEmber() = captureHelloWave(PetSpecs.Ember, "ember")

    @Test fun helloWaveSprig() = captureHelloWave(PetSpecs.Sprig, "sprig")

    @Test fun helloWaveComet() = captureHelloWave(PetSpecs.Comet, "comet")

    private fun captureHelloWave(spec: PetSpec, name: String) {
        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) { PetHelloWavePreview(spec) }
        }
        composeRule.onRoot().captureRoboImage("pet_hello_wave_$name.png")
    }

    /** Settings' cheer (D2) at its middle: arms up, ^ ^ eyes. */
    @Test
    fun cheerBun() {
        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) { PetCheerPreview() }
        }
        composeRule.onRoot().captureRoboImage("pet_cheer_bun.png")
    }

    /** Mood moments (A6): a greeting's stretch, its yawn, a sigh. */
    @Test fun moodMomentsBun() = captureMoments(PetSpecs.Bun, "bun")

    @Test fun moodMomentsPip() = captureMoments(PetSpecs.Pip, "pip")

    @Test fun moodMomentsToast() = captureMoments(PetSpecs.Toast, "toast")

    @Test fun moodMomentsNimbus() = captureMoments(PetSpecs.Nimbus, "nimbus")

    private fun captureMoments(spec: PetSpec, name: String) {
        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) { PetMoodMomentsPreview(spec) }
        }
        composeRule.onRoot().captureRoboImage("pet_mood_moments_$name.png")
    }

    /** Tapping the pet on Home: hearts, a tickle's burst of hearts, sparkles and z's, mid-way through. */
    @Test fun tapMarksBun() = captureTapMarks(PetSpecs.Bun, "bun")

    @Test fun tapMarksComet() = captureTapMarks(PetSpecs.Comet, "comet")

    private fun captureTapMarks(spec: PetSpec, name: String) {
        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) { PetTapMarksPreview(spec) }
        }
        composeRule.onRoot().captureRoboImage("pet_tap_marks_$name.png")
    }

    /** Home reactions (A5): eyes on a pressed card down-left, down, down-right, then mid-hop. */
    @Test fun homeReactionsBun() = captureReactions(PetSpecs.Bun, "bun")

    @Test fun homeReactionsPip() = captureReactions(PetSpecs.Pip, "pip")

    @Test fun homeReactionsToast() = captureReactions(PetSpecs.Toast, "toast")

    @Test fun homeReactionsNimbus() = captureReactions(PetSpecs.Nimbus, "nimbus")

    private fun captureReactions(spec: PetSpec, name: String) {
        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) { PetHomeReactionsPreview(spec) }
        }
        composeRule.onRoot().captureRoboImage("pet_home_reactions_$name.png")
    }

    /** Each idle action at its most visible moment, for every pet (A4). */
    @Test fun idleActionsBun() = captureIdle(PetSpecs.Bun, "bun")

    @Test fun idleActionsPip() = captureIdle(PetSpecs.Pip, "pip")

    @Test fun idleActionsToast() = captureIdle(PetSpecs.Toast, "toast")

    @Test fun idleActionsNimbus() = captureIdle(PetSpecs.Nimbus, "nimbus")

    private fun captureIdle(spec: PetSpec, name: String) {
        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) { PetIdleActionsPreview(spec) }
        }
        composeRule.onRoot().captureRoboImage("pet_idle_actions_$name.png")
    }

    /** Bun's poses on the collection pets: every arm must stay visible (M8). */
    @Test fun allPosesPip() = capturePoses(PetSpecs.Pip, "pip")

    @Test fun allPosesToast() = capturePoses(PetSpecs.Toast, "toast")

    @Test fun allPosesNimbus() = capturePoses(PetSpecs.Nimbus, "nimbus")

    @Test fun allPosesChai() = capturePoses(PetSpecs.Chai, "chai")

    @Test fun allPosesEmber() = capturePoses(PetSpecs.Ember, "ember")

    @Test fun allPosesSprig() = capturePoses(PetSpecs.Sprig, "sprig")

    @Test fun allPosesComet() = capturePoses(PetSpecs.Comet, "comet")

    private fun capturePoses(spec: PetSpec, name: String) {
        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) { PetAllPosesPreview(spec) }
        }
        composeRule.onRoot().captureRoboImage("pet_all_poses_$name.png")
    }

    /** One live frame mid-hop with confetti flying, to sanity-check the animation drawing. */
    @Test
    fun celebrateAnimatedFrame() {
        var mood by mutableStateOf(Mood.HAPPY)
        composeRule.mainClock.autoAdvance = false
        // The double hop every time, so the frame doesn't depend on which jump came up (A7).
        val picker = CelebrationPicker(kinds = listOf(Celebration.DoubleHop))
        composeRule.setContent {
            CompositionLocalProvider(LocalCelebrationPicker provides picker) {
                WigglebunTheme {
                    PetView(
                        energy = 1f,
                        mood = mood,
                        animated = true,
                        modifier = Modifier.testTag("pet").background(Cream).size(200.dp, 210.dp),
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(500)
        mood = Mood.CELEBRATE
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.onNodeWithTag("pet").captureRoboImage("pet_celebrate_frame.png")
    }

    private fun captureMood(mood: Mood) {
        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) { PetMoodPreview(mood) }
        }
        composeRule.onNodeWithTag("pet")
            .captureRoboImage("pet_${mood.name.lowercase()}.png")
    }
}
