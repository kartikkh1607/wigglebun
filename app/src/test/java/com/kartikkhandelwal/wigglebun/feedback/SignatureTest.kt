package com.kartikkhandelwal.wigglebun.feedback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The signature haptics' shapes (motion PR 6), checked against Android's composition guidance. */
class SignatureTest {

    @Test
    fun eachSignatureFallsBackToASystemConstant() {
        assertEquals(Buzz.Confirm, Signature.Landing.fallback)
        assertEquals(Buzz.Confirm, Signature.Adoption.fallback)
        assertEquals(Buzz.Tick, Signature.PetTap.fallback)
    }

    /** Scales stay in 0..1 (0 is the faintest felt, not off); gaps above 100 ms stop blending. */
    @Test
    fun scalesAndGapsAreInRange() {
        Signature.entries.forEach { signature ->
            assertTrue(signature.name, signature.steps.isNotEmpty())
            signature.steps.forEach { step ->
                assertTrue("${signature.name} scale ${step.scale}", step.scale in 0f..1f)
                assertTrue("${signature.name} delay ${step.delayMillis}", step.delayMillis in 0..100)
            }
        }
    }

    /** The adoption's swell starts before the jump, never after it. */
    @Test
    fun adoptionSwellLeadsTheJump() {
        assertTrue(ADOPTION_SWELL_LEAD_MILLIS in 100L..500L)
    }
}
