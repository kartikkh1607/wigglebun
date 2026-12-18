package com.kartikkhandelwal.wigglebun.ui.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The named springs carry Apple's duration/bounce values over exactly (CLAUDE.md §11 "Motion"). */
class MotionTest {

    @Test
    fun `matches the Apple Spring example with duration 0_5 and bounce 0_3`() {
        // Apple: stiffness 157.9, damping 17.6 for a mass of 1, so a damping ratio of 0.7.
        val stiffness = Motion.stiffnessFor(0.5f)
        assertEquals(157.9f, stiffness, 0.1f)
        val ratio = Motion.dampingRatioFor(0.3f)
        assertEquals(17.6f, ratio * 2f * kotlin.math.sqrt(stiffness), 0.1f)
    }

    @Test
    fun `smooth is the iOS default spring with no bounce`() {
        val spec = Motion.smooth<Float>()
        assertEquals(1f, spec.dampingRatio, 0.0001f)
        assertEquals(130.5f, spec.stiffness, 0.5f)
    }

    @Test
    fun `every token has the planned values`() {
        assertEquals(0.9f, Motion.snappy<Float>().dampingRatio, 0.0001f)
        assertEquals(322.3f, Motion.snappy<Float>().stiffness, 0.5f)
        assertEquals(1f, Motion.quick<Float>().dampingRatio, 0.0001f)
        assertEquals(322.3f, Motion.quick<Float>().stiffness, 0.5f)
        assertEquals(0.85f, Motion.pop<Float>().dampingRatio, 0.0001f)
        assertEquals(246.7f, Motion.pop<Float>().stiffness, 0.5f)
        assertEquals(1f, Motion.pressDown<Float>().dampingRatio, 0.0001f)
        assertEquals(1754.6f, Motion.pressDown<Float>().stiffness, 1f)
    }

    @Test
    fun `no UI token bounces more than 0_15`() {
        listOf(Motion.smooth<Float>(), Motion.snappy<Float>(), Motion.quick<Float>(), Motion.pop<Float>(), Motion.pressDown<Float>())
            .forEach { assertTrue("dampingRatio ${it.dampingRatio}", it.dampingRatio >= 0.85f) }
    }
}
