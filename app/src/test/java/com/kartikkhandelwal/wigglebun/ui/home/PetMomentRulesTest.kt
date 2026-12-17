package com.kartikkhandelwal.wigglebun.ui.home

import com.kartikkhandelwal.wigglebun.domain.model.Mood
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

class PetMomentRulesTest {

    @Test
    fun aSighOnlyWhenSittingMakesThePetWorse() {
        assertTrue(PetMomentRules.sighs(Mood.HAPPY, Mood.TIRED))
        assertTrue(PetMomentRules.sighs(Mood.TIRED, Mood.STIFF))
        assertTrue(PetMomentRules.sighs(Mood.HAPPY, Mood.STIFF))
        // Not the first reading, not getting better, not the same mood again.
        assertFalse(PetMomentRules.sighs(null, Mood.TIRED))
        assertFalse(PetMomentRules.sighs(Mood.STIFF, Mood.TIRED))
        assertFalse(PetMomentRules.sighs(Mood.TIRED, Mood.TIRED))
        assertFalse(PetMomentRules.sighs(Mood.CELEBRATE, Mood.HAPPY))
        assertFalse(PetMomentRules.sighs(Mood.SLEEPING, Mood.TIRED))
        assertFalse(PetMomentRules.sighs(Mood.TIRED, Mood.SLEEPING))
    }

    @Test
    fun aGreetingAfterALongSitAway() {
        val long = Duration.ofMinutes(40)
        assertTrue(PetMomentRules.greets(long, Mood.TIRED, isWorkTime = true))
        assertTrue(PetMomentRules.greets(long, Mood.STIFF, isWorkTime = true))
        assertTrue(PetMomentRules.greets(null, Mood.STIFF, isWorkTime = true)) // the app just started
        assertTrue(PetMomentRules.greets(PetMomentRules.GREET_AWAY, Mood.TIRED, isWorkTime = true))
    }

    @Test
    fun noGreetingForAShortTripAHappyPetOrOutsideWork() {
        assertFalse(PetMomentRules.greets(Duration.ofMinutes(5), Mood.STIFF, isWorkTime = true))
        assertFalse(PetMomentRules.greets(Duration.ofHours(2), Mood.HAPPY, isWorkTime = true))
        assertFalse(PetMomentRules.greets(Duration.ofHours(2), Mood.SLEEPING, isWorkTime = false))
        assertFalse(PetMomentRules.greets(null, Mood.TIRED, isWorkTime = false))
    }
}
