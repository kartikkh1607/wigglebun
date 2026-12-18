package com.kartikkhandelwal.wigglebun.ui.pet

import com.kartikkhandelwal.wigglebun.domain.model.Mood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** How the pet answers taps on Home: the picks (TapReactionPicker) and the move it asks for (PetMotion). */
class TapReactionsTest {

    private var now = 0L

    private fun picker(seed: Int = 1) = TapReactionPicker(Random(seed)) { now }

    /** Taps [count] times, [gapMillis] apart (slow enough by default never to tickle). */
    private fun TapReactionPicker.taps(mood: Mood, count: Int, gapMillis: Long = 5_000L, canTwitch: Boolean = true) =
        List(count) {
            now += gapMillis
            next(mood, canTwitch)
        }

    @Test
    fun everyMoodAnswersWithItsOwnReactionsAndNeverTheSameTwiceInARow() {
        Mood.entries.forEach { mood ->
            val picks = picker().taps(mood, 200)
            val allowed = TapReactionPicker.reactionsFor(mood)
            assertTrue("$mood: ${picks.toSet() - allowed.toSet()}", allowed.containsAll(picks))
            picks.zipWithNext().forEach { (a, b) -> assertNotEquals("$mood", a, b) }
            // Every one of them comes up.
            assertEquals("$mood", allowed.toSet(), picks.toSet())
        }
    }

    @Test
    fun aPetWithoutEarsNeverTwitchesThem() {
        val picks = picker().taps(Mood.HAPPY, 200, canTwitch = false)
        assertFalse(picks.any { it.move == TapMove.EarTwitch })
    }

    @Test
    fun fourQuickTapsTickleAHappyPetThenTheCountStartsAgain() {
        val p = picker()
        val picks = p.taps(Mood.HAPPY, 8, gapMillis = 900L)
        assertEquals(listOf(3, 7), picks.indices.filter { picks[it] == TapReaction.Tickled })
    }

    @Test
    fun quickTapsOnASleepingPetGetHushed() {
        val picks = picker().taps(Mood.SLEEPING, 4, gapMillis = 900L)
        assertEquals(TapReaction.Hushed, picks.last())
        assertTrue(picks.dropLast(1).all { it.move == TapMove.None && it.mark == TapMark.Zs })
    }

    @Test
    fun aPauseLongerThanTheGapStartsTheCountAgain() {
        val p = picker()
        p.taps(Mood.HAPPY, 3, gapMillis = 900L)
        now += TapReactionPicker.TICKLE_GAP_MILLIS + 1
        assertNotEquals(TapReaction.Tickled, p.next(Mood.HAPPY))
    }

    @Test
    fun tiredAndStiffPetsAreNeverTickled() {
        listOf(Mood.TIRED, Mood.STIFF).forEach { mood ->
            val picks = picker().taps(mood, 40, gapMillis = 900L)
            assertFalse(picks.any { it == TapReaction.Tickled || it == TapReaction.Hushed })
        }
    }

    @Test
    fun aSleepingPetNeverWakesUp() {
        TapReactionPicker.reactionsFor(Mood.SLEEPING).forEach { assertEquals(TapMove.None, it.move) }
        assertEquals(TapMove.None, TapReaction.Hushed.move)
    }

    // ---------- PetMotion.requestIdleAction ----------

    private val motion = PetMotion(Random(1))
    private var nanos = 0L

    private fun step(mood: Mood, actions: Set<IdleAction> = IdleAction.entries.toSet(), posed: Boolean = false) {
        motion.step(nanos, mood, mood.spec(), actions, posed)
        nanos += NANOS_PER_FRAME
    }

    @Test
    fun aRequestedActionStartsOnTheNextFrameAndRunsItsLength() {
        step(Mood.STIFF)
        assertNull(motion.idleAction)
        motion.requestIdleAction(IdleAction.BackRub)
        assertTrue(motion.busy)
        step(Mood.STIFF)
        assertEquals(IdleAction.BackRub, motion.idleAction)
        var frames = 1
        while (motion.idleAction == IdleAction.BackRub && frames < 5 * FPS) {
            step(Mood.STIFF)
            frames++
        }
        assertTrue("rubbed for $frames frames", frames in (1.7f * FPS).toInt()..(1.9f * FPS).toInt())
        assertFalse(motion.busy)
    }

    @Test
    fun aRequestThatDoesNotFitTheMoodOrThePetIsIgnored() {
        step(Mood.HAPPY)
        motion.requestIdleAction(IdleAction.BackRub) // not a happy action
        step(Mood.HAPPY)
        assertNull(motion.idleAction)
        motion.requestIdleAction(IdleAction.EarTwitch)
        step(Mood.HAPPY, actions = CommonIdleActions) // no ears
        assertNull(motion.idleAction)
        motion.requestIdleAction(IdleAction.Yawn)
        step(Mood.TIRED, posed = true)
        assertNull(motion.idleAction)
        assertFalse(motion.busy)
    }

    @Test
    fun aRequestReplacesTheRunningAction() {
        step(Mood.TIRED)
        motion.showIdleFrame(IdleAction.LookLeft, 0.5f)
        motion.requestIdleAction(IdleAction.Yawn)
        step(Mood.TIRED)
        assertEquals(IdleAction.Yawn, motion.idleAction)
    }

    private companion object {
        const val FPS = 60
        const val NANOS_PER_FRAME = 1_000_000_000L / FPS
    }
}
