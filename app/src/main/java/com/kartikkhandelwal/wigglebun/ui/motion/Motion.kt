package com.kartikkhandelwal.wigglebun.ui.motion

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import kotlin.math.PI

/**
 * The app's named springs (CLAUDE.md §11 "Motion"). UI chrome (buttons, cards, chips, screens)
 * uses these and never picks its own numbers; the pet keeps its own, bouncier springs because it
 * is a character.
 *
 * The values follow Apple's spring model, which describes a spring by how long it takes to settle
 * (duration) and how much it bounces (bounce, 0 = no overshoot). For a mass of 1 that is
 * `dampingRatio = 1 - bounce` and `stiffness = (2π / duration)²`: Apple's own example,
 * `Spring(duration: 0.5, bounce: 0.3)`, gives stiffness 157.9 and damping 17.6 (ratio 0.7).
 * Compose's [spring] uses the same physics, so iOS values carry over as they are.
 *
 * Springs keep their speed when they get a new target halfway (a quick tap-tap never jerks), and
 * like every Compose animation they follow the system animation scale, so "Remove animations"
 * finishes them at once.
 */
object Motion {
    /** iOS's default (0.55 s, no bounce): screens and sheets coming and going. */
    const val SMOOTH_DURATION = 0.55f
    const val SMOOTH_BOUNCE = 0f

    /** 0.35 s with a hint of bounce: a button settling after a press, a sliding thumb. */
    const val SNAPPY_DURATION = 0.35f
    const val SNAPPY_BOUNCE = 0.1f

    /** 0.35 s, no bounce: anything that fades or slides in, where an overshoot would look wrong. */
    const val QUICK_DURATION = 0.35f
    const val QUICK_BOUNCE = 0f

    /** 0.4 s, light bounce: small pop-ins (chips, the done tile, the plan lift, the ring pulse). */
    const val POP_DURATION = 0.4f
    const val POP_BOUNCE = 0.15f

    /** 0.15 s, no bounce: the face of a button going down under a finger. */
    const val PRESS_DURATION = 0.15f
    const val PRESS_BOUNCE = 0f

    /** Apple's `stiffness = (2π / duration)²` for a mass of 1. */
    fun stiffnessFor(durationSeconds: Float): Float {
        val omega = (2.0 * PI / durationSeconds).toFloat()
        return omega * omega
    }

    /** Apple's `dampingRatio = 1 - bounce` (bounce 0 is critically damped: no overshoot). */
    fun dampingRatioFor(bounce: Float): Float = 1f - bounce

    fun <T> smooth(visibilityThreshold: T? = null): SpringSpec<T> =
        spec(SMOOTH_DURATION, SMOOTH_BOUNCE, visibilityThreshold)

    fun <T> snappy(visibilityThreshold: T? = null): SpringSpec<T> =
        spec(SNAPPY_DURATION, SNAPPY_BOUNCE, visibilityThreshold)

    fun <T> quick(visibilityThreshold: T? = null): SpringSpec<T> =
        spec(QUICK_DURATION, QUICK_BOUNCE, visibilityThreshold)

    fun <T> pop(visibilityThreshold: T? = null): SpringSpec<T> =
        spec(POP_DURATION, POP_BOUNCE, visibilityThreshold)

    fun <T> pressDown(visibilityThreshold: T? = null): SpringSpec<T> =
        spec(PRESS_DURATION, PRESS_BOUNCE, visibilityThreshold)

    private fun <T> spec(duration: Float, bounce: Float, visibilityThreshold: T?): SpringSpec<T> =
        spring(
            dampingRatio = dampingRatioFor(bounce),
            stiffness = stiffnessFor(duration),
            visibilityThreshold = visibilityThreshold,
        )
}
