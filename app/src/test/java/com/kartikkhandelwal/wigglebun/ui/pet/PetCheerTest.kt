package com.kartikkhandelwal.wigglebun.ui.pet

import com.kartikkhandelwal.wigglebun.domain.model.Mood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Settings' pet (D2): a cheer on request, and with no idle loop nothing else moves. */
class PetCheerTest {

    private val motion = PetMotion(Random(1))
    private var nanos = 0L

    private fun step(idle: Boolean = false, posed: Boolean = false) {
        motion.step(nanos, Mood.HAPPY, Mood.HAPPY.spec(), CommonIdleActions, posed, idle = idle)
        nanos += NANOS_PER_FRAME
    }

    @Test
    fun aCheerRaisesTheArmsWithHappyEyesForAboutSevenTenthsOfASecond() {
        step()
        assertFalse(motion.busy)
        motion.requestCheer()
        assertTrue(motion.busy)
        var cheeringFrames = 0
        var stretched = false
        repeat(2 * FPS) {
            step()
            if (motion.greetArmsUp) {
                cheeringFrames++
                assertTrue(motion.happyEyes)
            }
            stretched = stretched || motion.momentStretch > 0.03f
        }
        assertTrue(stretched)
        assertTrue("cheered for $cheeringFrames frames", cheeringFrames in (0.6f * FPS).toInt()..(0.75f * FPS).toInt())
        assertFalse(motion.greetArmsUp)
        assertFalse(motion.happyEyes)
        assertFalse(motion.busy)
    }

    @Test
    fun withoutTheIdleLoopThePetNeitherBreathesNorBlinksNorActs() {
        repeat(60 * FPS) {
            step(idle = false)
            assertEquals(0f, motion.breathAmplitude, 0f)
            assertEquals(0f, motion.bobAmplitude, 0f)
            assertEquals(0f, motion.blink, 0f)
            assertNull(motion.idleAction)
            assertEquals(0f, motion.jumpY, 0f)
        }
        assertFalse(motion.busy)
    }

    @Test
    fun aHopWithTheCheerEndsBusyAfterTheHop() {
        step()
        motion.requestHop()
        motion.requestCheer()
        var frames = 0
        do {
            step()
            frames++
        } while (motion.busy && frames < 5 * FPS)
        // The hop (0.9 s) outlasts the cheer (0.7 s); then the pet is still again.
        assertTrue("busy for $frames frames", frames in (0.85f * FPS).toInt()..(1f * FPS).toInt())
        assertEquals(0f, motion.jumpY, 0f)
        assertFalse(motion.greetArmsUp)
    }

    @Test
    fun noCheerDuringAPose() {
        step(posed = true)
        motion.requestCheer()
        repeat(FPS) {
            step(posed = true)
            assertFalse(motion.happyEyes)
        }
        assertFalse(motion.busy)
    }

    private companion object {
        const val FPS = 60
        const val NANOS_PER_FRAME = 1_000_000_000L / FPS
    }
}
