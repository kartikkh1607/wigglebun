package com.kartikkhandelwal.wigglebun.ui.pet

import com.kartikkhandelwal.wigglebun.domain.model.Mood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Celebration variety (A7): a random jump each time, never the same twice in a row, always landing. */
class CelebrationTest {

    @Test
    fun neverTheSameCelebrationTwiceInARow() {
        val picker = CelebrationPicker(Random(3))
        val picks = List(500) { picker.next() }
        picks.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b) }
        assertEquals(Celebration.entries.toSet(), picks.toSet())
    }

    /** Each time the pet starts celebrating, a new kind is picked; staying in CELEBRATE keeps it. */
    @Test
    fun eachCelebrationPicksANewKind() {
        val motion = PetMotion(Random(1), CelebrationPicker(Random(5)))
        val kinds = mutableListOf<Celebration>()
        var nanos = 0L
        repeat(20) {
            listOf(Mood.HAPPY, Mood.CELEBRATE).forEach { mood ->
                var first: Celebration? = null
                repeat(30) {
                    motion.step(nanos, mood, mood.spec(), emptySet(), false)
                    nanos += NANOS_PER_FRAME
                    if (mood == Mood.CELEBRATE) {
                        if (first == null) first = motion.celebration
                        assertEquals(first, motion.celebration)
                    }
                }
                first?.let { kinds += it }
            }
        }
        kinds.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b) }
    }

    /** Every kind leaves the ground, lands back at 1×1 with no turn or sway, all within CELEBRATE's 3 s. */
    @Test
    fun everyCelebrationLandsBeforeThreeSeconds() {
        Celebration.entries.forEach { kind ->
            val motion = PetMotion()
            var highest = 0f
            var sec = 0f
            while (sec < 3f) {
                motion.showCelebrationFrame(kind, sec)
                highest = minOf(highest, motion.jumpY)
                sec += 1f / FPS
            }
            assertTrue("$kind never left the ground", highest < -5f)
            motion.showCelebrationFrame(kind, 2.6f)
            assertEquals("$kind", 0f, motion.jumpY, 0.001f)
            assertEquals("$kind", 1f, motion.jumpScaleX, 0.001f)
            assertEquals("$kind", 1f, motion.jumpScaleY, 0.001f)
            assertEquals("$kind", 0f, motion.spinDeg, 0.001f)
            assertEquals("$kind", 0f, motion.swayDeg, 0.001f)
            assertEquals("$kind", null, motion.waveArms)
        }
    }

    @Test
    fun aSpinTurnsOnceAndAWaveWaves() {
        val motion = PetMotion()
        val turns = (0..180).map { motion.apply { showCelebrationFrame(Celebration.Spin, it / 60f) }.spinDeg }
        assertEquals(360f, turns.max(), 1f)
        val arms = (0..132).mapNotNull { motion.apply { showCelebrationFrame(Celebration.Wave, it / 60f) }.waveArms }.toSet()
        assertEquals(setOf(ArmPose.Up, ArmPose.ReachRight), arms)
    }

    private companion object {
        const val FPS = 60
        const val NANOS_PER_FRAME = 1_000_000_000L / FPS
    }
}
