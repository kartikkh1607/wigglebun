package com.kartikkhandelwal.wigglebun.ui.pet

import com.kartikkhandelwal.wigglebun.domain.model.Mood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The idle actions' timing and choice (PetMotion, A4), with a frame every 1/60 s. */
class PetIdleActionsTest {

    private data class Start(val sec: Float, val action: IdleAction)

    /** Runs [minutes] of frames and lists each action as it starts. */
    private fun run(
        mood: Mood,
        spec: PetSpec = PetSpecs.Bun,
        minutes: Int = 30,
        seed: Int = 1,
        posed: Boolean = false,
        motion: PetMotion = PetMotion(Random(seed)),
    ): List<Start> {
        val starts = mutableListOf<Start>()
        var previous: IdleAction? = null
        val frames = minutes * 60 * FPS
        for (frame in 0..frames) {
            val nanos = frame * NANOS_PER_FRAME
            motion.step(nanos, mood, mood.spec(), spec.idleActions, posed)
            val now = motion.idleAction
            if (now != null && now != previous) starts += Start(frame.toFloat() / FPS, now)
            previous = now
        }
        return starts
    }

    @Test
    fun anActionComesEvery15To40Seconds() {
        val starts = run(Mood.HAPPY)
        assertTrue(starts.size >= 30 * 60 / 40)
        assertTrue("first at ${starts.first().sec}", starts.first().sec in 15f..40.1f)
        starts.zipWithNext().forEach { (a, b) ->
            assertTrue("gap ${b.sec - a.sec}", b.sec - a.sec in 14.9f..40.1f)
        }
    }

    @Test
    fun neverTheSameActionTwiceInARow() {
        listOf(Mood.HAPPY, Mood.TIRED, Mood.STIFF).forEach { mood ->
            run(mood, seed = 7).zipWithNext().forEach { (a, b) -> assertNotEquals(a.action, b.action) }
        }
    }

    @Test
    fun actionsFitTheMood() {
        assertEquals(
            setOf(IdleAction.LookLeft, IdleAction.LookRight, IdleAction.EarTwitch, IdleAction.Hop),
            run(Mood.HAPPY).map { it.action }.toSet(),
        )
        assertEquals(
            setOf(IdleAction.LookLeft, IdleAction.LookRight, IdleAction.EarTwitch, IdleAction.Yawn),
            run(Mood.TIRED).map { it.action }.toSet(),
        )
        assertEquals(
            setOf(IdleAction.LookLeft, IdleAction.LookRight, IdleAction.BackRub),
            run(Mood.STIFF).map { it.action }.toSet(),
        )
    }

    /** Every pet idles; only a pet with ears twitches them. */
    @Test
    fun everyPetIdlesAndOnlyBunTwitchesItsEars() {
        listOf(PetSpecs.Pip, PetSpecs.Toast, PetSpecs.Nimbus).forEach { spec ->
            val happy = run(Mood.HAPPY, spec).map { it.action }.toSet()
            assertEquals(setOf(IdleAction.LookLeft, IdleAction.LookRight, IdleAction.Hop), happy)
            assertTrue(IdleAction.Yawn in run(Mood.TIRED, spec).map { it.action })
            assertTrue(IdleAction.BackRub in run(Mood.STIFF, spec).map { it.action })
        }
        assertTrue(IdleAction.EarTwitch in run(Mood.HAPPY, PetSpecs.Bun).map { it.action })
    }

    @Test
    fun noActionsAsleepCelebratingStretchingOrPosed() {
        listOf(Mood.SLEEPING, Mood.CELEBRATE, Mood.STRETCH).forEach { mood ->
            assertTrue(run(mood, minutes = 5).isEmpty())
        }
        assertTrue(run(Mood.HAPPY, minutes = 5, posed = true).isEmpty())
    }

    /** A mood that no longer fits stops the action at once, and everything it moved goes back. */
    @Test
    fun aMoodChangeStopsTheAction() {
        val motion = PetMotion(Random(3))
        var frame = 0
        fun step(mood: Mood) = motion.step(frame++ * NANOS_PER_FRAME, mood, mood.spec(), PetSpecs.Bun.idleActions, false)
        while (motion.idleAction != IdleAction.Yawn) step(Mood.TIRED)
        repeat(FPS / 2) { step(Mood.TIRED) }
        assertTrue(motion.yawn > 0f)
        step(Mood.SLEEPING)
        assertNull(motion.idleAction)
        assertEquals(0f, motion.yawn)
        assertEquals(0f, motion.lookX)
        assertFalse(motion.earTwitch)
    }

    /** A still frame (previews, screenshots, "Remove animations") never does anything. */
    @Test
    fun aFreshMotionIsStill() {
        val motion = PetMotion()
        assertNull(motion.idleAction)
        assertEquals(0f, motion.lookX)
        assertEquals(0f, motion.rubDeg)
        assertEquals(0f, motion.yawn)
        assertEquals(0f, motion.jumpY)
    }

    private companion object {
        const val FPS = 60
        const val NANOS_PER_FRAME = 1_000_000_000L / FPS
    }
}
