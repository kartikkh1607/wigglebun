package com.kartikkhandelwal.wigglebun.ui.home

import com.kartikkhandelwal.wigglebun.domain.model.Mood
import com.kartikkhandelwal.wigglebun.ui.pet.IdleAction
import com.kartikkhandelwal.wigglebun.ui.pet.TapMove
import com.kartikkhandelwal.wigglebun.ui.pet.TapReactionPicker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

/** Each answer to a tap on Home moves the pet the way its [TapMove] says, through PetView's signals. */
class PetTapsTest {

    private var now = 0L

    @Test
    fun eachTapRaisesExactlyTheSignalsOfItsMove() {
        val taps = PetTaps(TapReactionPicker(Random(3)) { now })
        Mood.entries.forEach { mood ->
            repeat(30) {
                now += 5_000L
                val before = listOf(taps.hops, taps.cheers, taps.waves, taps.sighs, taps.greets, taps.actions)
                val count = taps.count
                taps.tap(mood, canTwitch = true)
                val reaction = taps.reaction
                assertNotNull(reaction)
                assertEquals(count + 1, taps.count)
                val after = listOf(taps.hops, taps.cheers, taps.waves, taps.sighs, taps.greets, taps.actions)
                val raised = before.zip(after).map { (b, a) -> a - b }
                val expected = when (reaction!!.move) {
                    TapMove.Giggle -> listOf(1, 1, 0, 0, 0, 0)
                    TapMove.Wave -> listOf(0, 0, 1, 0, 0, 0)
                    TapMove.Hop -> listOf(1, 0, 0, 0, 0, 0)
                    TapMove.EarTwitch, TapMove.Yawn, TapMove.BackRub -> listOf(0, 0, 0, 0, 0, 1)
                    TapMove.Sigh -> listOf(0, 0, 0, 1, 0, 0)
                    TapMove.Stretch -> listOf(0, 0, 0, 0, 1, 0)
                    TapMove.None -> listOf(0, 0, 0, 0, 0, 0)
                }
                assertEquals("$mood $reaction", expected, raised)
                when (reaction.move) {
                    TapMove.EarTwitch -> assertEquals(IdleAction.EarTwitch, taps.action)
                    TapMove.Yawn -> assertEquals(IdleAction.Yawn, taps.action)
                    TapMove.BackRub -> assertEquals(IdleAction.BackRub, taps.action)
                    else -> Unit
                }
            }
        }
    }

    @Test
    fun clearGoesBackToTheMoodsLine() {
        val taps = PetTaps(TapReactionPicker(Random(1)) { now })
        taps.tap(Mood.HAPPY, canTwitch = false)
        assertNotNull(taps.reaction)
        taps.clear()
        assertNull(taps.reaction)
        assertEquals(1, taps.count)
    }
}
