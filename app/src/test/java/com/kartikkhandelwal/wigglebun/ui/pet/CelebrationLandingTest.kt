package com.kartikkhandelwal.wigglebun.ui.pet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The break's confirm haptic waits for the pet's first touchdown (motion PR 3). */
class CelebrationLandingTest {

    @Test
    fun eachCelebrationLandsWhereItsHopTouchesDown() {
        assertEquals(0.70f, Celebration.DoubleHop.firstLandingSec, 0.001f)
        assertEquals(0.70f, Celebration.Wave.firstLandingSec, 0.001f)
        assertEquals(0.98f, Celebration.Spin.firstLandingSec, 0.001f)
        assertEquals(1.12f, Celebration.BigHop.firstLandingSec, 0.001f)
    }

    /** CELEBRATE lasts 3 s; the buzz must come well inside it. */
    @Test
    fun everyLandingIsWellInsideTheCelebration() {
        Celebration.entries.forEach { assertTrue(it.name, it.firstLandingSec in 0.5f..1.5f) }
    }
}
