package com.kartikkhandelwal.wigglebun.ui.pet

import com.kartikkhandelwal.wigglebun.domain.model.PetId
import com.kartikkhandelwal.wigglebun.feedback.FeelPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Each pet chirps in its own voice (B2): a SoundPool rate, different for every pet, inside 0.5–2. */
class PetVoiceTest {

    @Test
    fun everyPetHasItsOwnVoiceInsideSoundPoolsRange() {
        val voices = PetId.entries.map { PetSpecs.of(it).voice }
        voices.forEach { assertTrue("$it", it in FeelPolicy.MIN_RATE..FeelPolicy.MAX_RATE) }
        assertEquals(voices.size, voices.toSet().size)
        assertEquals(1f, PetSpecs.of(PetId.Starter).voice)
    }
}
