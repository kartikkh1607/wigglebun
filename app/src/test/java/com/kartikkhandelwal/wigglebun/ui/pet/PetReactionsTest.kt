package com.kartikkhandelwal.wigglebun.ui.pet

import androidx.compose.ui.geometry.Offset
import com.kartikkhandelwal.wigglebun.domain.model.Mood
import com.kartikkhandelwal.wigglebun.ui.home.lookDirection
import com.kartikkhandelwal.wigglebun.ui.home.newlyDone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** How the pet reacts to Home (A5): it glances at a pressed card and hops when a break is done. */
class PetReactionsTest {

    private val motion = PetMotion(Random(1))
    private var frame = 0

    private fun step(lookAt: Offset = Offset.Unspecified, mood: Mood = Mood.HAPPY, posed: Boolean = false) =
        motion.step(frame++ * NANOS_PER_FRAME, mood, mood.spec(), emptySet(), posed, lookAt)

    @Test
    fun theEyesEaseTowardTheTargetAndBack() {
        step()
        repeat(2) { step(Offset(0f, 1f)) }
        assertTrue("moving, not jumping: ${motion.eyeDy}", motion.eyeDy > 0f && motion.eyeDy < 3.9f)
        repeat(FPS / 2) { step(Offset(0f, 1f)) }
        assertEquals(4f, motion.eyeDy, 0.05f)
        assertEquals(0f, motion.eyeDx, 0.05f)

        repeat(FPS / 2) { step(Offset(-1f, 0f)) }
        assertEquals(-6.5f, motion.eyeDx, 0.05f)

        repeat(FPS) { step() }
        assertEquals(0f, motion.eyeDx, 0.05f)
        assertEquals(0f, motion.eyeDy, 0.05f)
    }

    @Test
    fun noGlanceDuringABreakPose() {
        repeat(FPS) { step(Offset(0f, 1f), posed = true) }
        assertEquals(0f, motion.eyeDy, 0.001f)
    }

    @Test
    fun aRequestedHopIsOneHop() {
        step()
        motion.requestHop()
        var highest = 0f
        repeat((0.9f * FPS).toInt()) {
            step()
            highest = minOf(highest, motion.jumpY)
        }
        assertTrue("rose: $highest", highest < -10f)
        repeat(FPS) { step() }
        assertEquals(0f, motion.jumpY, 0.001f)
        assertEquals(1f, motion.jumpScaleX, 0.001f)
    }

    /** A greeting (A6): arms up and taller first, then a yawn, then back to the mood's own pose. */
    @Test
    fun aGreetingStretchesThenYawns() {
        step(mood = Mood.TIRED)
        motion.requestGreet()
        repeat(FPS / 2) { step(mood = Mood.TIRED) }
        assertTrue(motion.greetArmsUp)
        assertTrue(motion.momentStretch > 0f)
        repeat(FPS * 3 / 2) { step(mood = Mood.TIRED) } // 2 s in: the yawn
        assertFalse(motion.greetArmsUp)
        assertTrue(motion.yawn > 0.5f)
        repeat(FPS * 2) { step(mood = Mood.TIRED) }
        assertFalse(motion.greetArmsUp)
        assertEquals(0f, motion.yawn, 0.001f)
        assertEquals(0f, motion.momentStretch, 0.001f)
    }

    /** A sigh (A6): the body sinks a little, then comes back. */
    @Test
    fun aSighSinksAndComesBack() {
        step(mood = Mood.TIRED)
        motion.requestSigh()
        repeat(FPS / 2) { step(mood = Mood.TIRED) }
        assertTrue(motion.momentStretch < 0f)
        repeat(FPS) { step(mood = Mood.TIRED) }
        assertEquals(0f, motion.momentStretch, 0.001f)
    }

    @Test
    fun aDirectionIsAUnitVectorOrNothing() {
        assertEquals(Offset(0f, 1f), lookDirection(Offset(100f, 100f), Offset(100f, 500f)))
        assertEquals(Offset(-0.6f, 0.8f), lookDirection(Offset(100f, 100f), Offset(40f, 180f)))
        assertEquals(Offset.Unspecified, lookDirection(Offset.Unspecified, Offset(1f, 1f)))
        assertEquals(Offset.Unspecified, lookDirection(Offset(5f, 5f), Offset.Unspecified))
        assertEquals(Offset.Unspecified, lookDirection(Offset(5f, 5f), Offset(5.2f, 5f)))
    }

    @Test
    fun onlyANewlyDoneBreakHops() {
        assertTrue(newlyDone(seen = emptyList(), now = listOf("NECK")))
        assertTrue(newlyDone(seen = listOf("NECK"), now = listOf("NECK", "WALK")))
        assertFalse(newlyDone(seen = listOf("NECK"), now = listOf("NECK")))
        // A new break day clears the list: nothing to hop for.
        assertFalse(newlyDone(seen = listOf("NECK", "WALK"), now = emptyList()))
    }

    private companion object {
        const val FPS = 60
        const val NANOS_PER_FRAME = 1_000_000_000L / FPS
    }
}
