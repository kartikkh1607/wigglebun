package com.kartikkhandelwal.wigglebun.feedback

import com.kartikkhandelwal.wigglebun.domain.model.Mood
import kotlin.random.Random

/** Every sound the app can make (CLAUDE.md §11 "Feel"). Files live in res/raw; see design/sounds/LICENSES.md. */
enum class FeelSound(val volume: Float, val rate: Float = 1f) {
    TapSoft(0.6f),
    Toggle(0.35f),
    BunChirpBright(0.6f),
    BunChirpMid(0.5f),
    BunChirpLow(0.4f),
    BreakStart(0.7f),
    StepPop(0.45f),
    Celebrate(0.8f),
    Celebrate2(0.8f),
    Celebrate3(0.8f),
    Sparks(0.5f),
    Success(0.8f),

    /** A once-per-lifetime streak milestone (3 / 7 / 14 / 30 days) was paid: a longer jingle after the celebration. */
    StreakMilestone(0.8f),

    /** The pet sighs as its mood drops: a breathy out-breath over a soft falling hum (sigh.ogg). */
    Sigh(0.4f),
}

/** A sound and how long after the event it starts. */
data class SoundCue(val sound: FeelSound, val delayMillis: Long = 0)

/**
 * The rules for when feedback may fire. Pure Kotlin: the phone's state arrives as lambdas so the
 * rules are unit-tested without Android. Nothing here plays anything.
 */
class FeelPolicy(
    private val isForeground: () -> Boolean,
    private val soundsOn: () -> Boolean,
    private val hapticsOn: () -> Boolean,
    /** Silent and vibrate ringer modes mean no sound. */
    private val ringerNormal: () -> Boolean,
    private val nowMillis: () -> Long,
    private val random: Random = Random,
) {
    private var lastCelebration: FeelSound? = null
    private var lastBunTap = Long.MIN_VALUE
    private val celebrated = ArrayDeque<Any>()

    fun mayVibrate(): Boolean = hapticsOn()

    /**
     * A signature haptic played through the Vibrator (not a view) also needs the app in the
     * foreground: unlike a view's haptic, nothing else stops it from buzzing with the screen off.
     */
    fun mayVibrateDirectly(): Boolean = hapticsOn() && isForeground()

    /** Sounds need all three: foreground, the Sounds setting, and a normal ringer. */
    fun maySound(): Boolean = isForeground() && soundsOn() && ringerNormal()

    /** One Bun tap per [BUN_TAP_COOLDOWN_MILLIS]; 20 fast taps give 1 reaction, not 20. */
    fun tryBunTap(): Boolean {
        val now = nowMillis()
        if (lastBunTap != Long.MIN_VALUE && now - lastBunTap < BUN_TAP_COOLDOWN_MILLIS) return false
        lastBunTap = now
        return true
    }

    /**
     * The celebration's sounds, once per logged break ([breakKey] identifies it). The sparks sound
     * follows only when sparks were granted, and `success` is never part of it. When the break paid
     * a lifetime streak milestone ([streakMilestone]), its jingle follows once the celebration ends.
     */
    fun celebrationCues(breakKey: Any, sparksGranted: Int, streakMilestone: Boolean = false): List<SoundCue> {
        if (breakKey in celebrated) return emptyList()
        celebrated.addLast(breakKey)
        if (celebrated.size > REMEMBERED_CELEBRATIONS) celebrated.removeFirst()
        return buildList {
            add(SoundCue(nextCelebration()))
            if (sparksGranted > 0) add(SoundCue(FeelSound.Sparks, SPARKS_DELAY_MILLIS))
            if (streakMilestone) add(SoundCue(FeelSound.StreakMilestone, MILESTONE_DELAY_MILLIS))
        }
    }

    /** One of [CELEBRATIONS] at random, never the one played last time. */
    private fun nextCelebration(): FeelSound {
        val choices = CELEBRATIONS.filter { it != lastCelebration }
        return choices[random.nextInt(choices.size)].also { lastCelebration = it }
    }

    companion object {
        /** The celebration sounds that take turns (B2). */
        val CELEBRATIONS = listOf(FeelSound.Celebrate, FeelSound.Celebrate2, FeelSound.Celebrate3)

        /** SoundPool plays at 0.5–2× speed; a pet's voice and a sound's own rate stay inside it. */
        const val MIN_RATE = 0.5f
        const val MAX_RATE = 2f

        /** [sound]'s own rate in [voice] (a pet's [com.kartikkhandelwal.wigglebun.ui.pet.PetSpec.voice]), kept within SoundPool's range. */
        fun rate(sound: FeelSound, voice: Float): Float = (sound.rate * voice).coerceIn(MIN_RATE, MAX_RATE)

        const val BUN_TAP_COOLDOWN_MILLIS = 800L
        const val SPARKS_DELAY_MILLIS = 400L

        /** After the longest celebration sound (1.25 s), so the two jingles never overlap. */
        const val MILESTONE_DELAY_MILLIS = 1300L
        private const val REMEMBERED_CELEBRATIONS = 8

        /** HAPPY brighter; TIRED and STIFF lower and softer. Others use the middle chirp. */
        fun bunChirp(mood: Mood): FeelSound = when (mood) {
            Mood.HAPPY, Mood.CELEBRATE, Mood.STRETCH -> FeelSound.BunChirpBright
            Mood.TIRED, Mood.STIFF -> FeelSound.BunChirpLow
            else -> FeelSound.BunChirpMid
        }
    }
}
