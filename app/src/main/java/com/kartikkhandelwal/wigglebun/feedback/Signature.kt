package com.kartikkhandelwal.wigglebun.feedback

/**
 * Wigglebun's three signature haptics (motion PR 6): richer than the system's constants, built from
 * Android's composition primitives. They play only on phones that support every primitive in them
 * (Android 12+, where that check is reliable); everywhere else [fallback], a system constant,
 * plays instead. Pure data, so the shapes are unit-tested without Android.
 */
enum class Signature(val steps: List<SignatureStep>, internal val fallback: Buzz) {
    /** The pet's first touchdown in a break's celebration: a quick swell, then a crisp click. */
    Landing(listOf(SignatureStep(Primitive.QuickRise, 0.5f), SignatureStep(Primitive.Click, 1f)), Buzz.Confirm),

    /** A new pet: a slow swell as its colour finishes filling, then a thud as it jumps. */
    Adoption(listOf(SignatureStep(Primitive.SlowRise, 0.5f), SignatureStep(Primitive.Thud, 1f)), Buzz.Confirm),

    /** Petting the pet: a soft, low "boop" instead of the usual sharp tick. */
    PetTap(listOf(SignatureStep(Primitive.LowTick, 0.7f)), Buzz.Tick),
}

/** One primitive of a [Signature]: how strong (0–1, 0 is the faintest felt, not off) and how long after the one before. */
data class SignatureStep(val primitive: Primitive, val scale: Float, val delayMillis: Int = 0)

/** The composition primitives Wigglebun uses (`VibrationEffect.Composition.PRIMITIVE_*`, Android 11+). */
enum class Primitive { Click, LowTick, Thud, QuickRise, SlowRise }

/** How long before the adopted pet's jump the adoption's swell starts, so the thud meets the jump. */
const val ADOPTION_SWELL_LEAD_MILLIS = 300L
