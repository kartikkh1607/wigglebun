package com.kartikkhandelwal.wigglebun.ui.pet

import com.kartikkhandelwal.wigglebun.domain.model.Mood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The paywall's hello (D1): one wave on request, outside a celebration, over within 2.2 s, never again by itself. */
class PetWaveTest {

    private val motion = PetMotion(Random(1))
    private var nanos = 0L

    private fun step(mood: Mood = Mood.HAPPY, posed: Boolean = false) {
        motion.step(nanos, mood, mood.spec(), CommonIdleActions, posed)
        nanos += NANOS_PER_FRAME
    }

    /** Steps [seconds] and returns the time (seconds from now) of the last frame the pet was waving, or -1. */
    private fun lastWavingWithin(seconds: Float, mood: Mood = Mood.HAPPY, posed: Boolean = false): Float {
        var last = -1f
        repeat((seconds * FPS).toInt()) { frame ->
            step(mood, posed)
            if (motion.waveArms != null || motion.happyEyes) last = frame.toFloat() / FPS
        }
        return last
    }

    @Test
    fun oneRequestWavesOnceAndEndsWithin2_2Seconds() {
        step()
        motion.requestWave()
        var sawHappyEyes = false
        var sawArmUp = false
        var sawArmOut = false
        repeat((2.4f * FPS).toInt()) {
            step()
            sawHappyEyes = sawHappyEyes || motion.happyEyes
            sawArmUp = sawArmUp || motion.waveArms == ArmPose.Up
            sawArmOut = sawArmOut || motion.waveArms == ArmPose.ReachRight
        }
        assertTrue(sawHappyEyes && sawArmUp && sawArmOut)
        // Over: standing, eyes back to the mood's, no sway.
        assertNull(motion.waveArms)
        assertFalse(motion.happyEyes)
        assertEquals(0f, motion.swayDeg, 0f)
        assertEquals(0f, motion.jumpY, 0f)
        // And it never comes back by itself.
        assertEquals(-1f, lastWavingWithin(30f), 0f)
    }

    @Test
    fun theWaveLastsNoLongerThan2_2Seconds() {
        step()
        motion.requestWave()
        val last = lastWavingWithin(4f)
        assertTrue("last waving frame at $last s", last in 2.0f..2.2f)
    }

    @Test
    fun noWaveDuringAPose() {
        step(posed = true)
        motion.requestWave()
        assertEquals(-1f, lastWavingWithin(3f, posed = true), 0f)
    }

    @Test
    fun noExtraWaveDuringACelebration() {
        step(Mood.CELEBRATE)
        motion.requestWave()
        step(Mood.CELEBRATE)
        // Once the celebration is over (3 s), nothing waves on its own.
        repeat(3 * FPS) { step(Mood.CELEBRATE) }
        assertEquals(-1f, lastWavingWithin(3f), 0f)
    }

    private companion object {
        const val FPS = 60
        const val NANOS_PER_FRAME = 1_000_000_000L / FPS
    }
}
