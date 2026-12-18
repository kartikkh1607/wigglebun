package com.kartikkhandelwal.wigglebun.ui.pet

import androidx.compose.runtime.staticCompositionLocalOf
import com.kartikkhandelwal.wigglebun.domain.model.Mood
import kotlin.random.Random

/** What the pet's body does when it is tapped on Home. Played through [PetView]'s signals. */
enum class TapMove {
    /** A little hop with arms up and ^ ^ eyes (a hop and a cheer together). */
    Giggle,

    /** The hello wave ([PetMotion.requestWave]). */
    Wave,

    /** One small hop ([PetMotion.requestHop]). */
    Hop,

    /** The idle ear twitch, now ([PetMotion.requestIdleAction]); only pets with ears. */
    EarTwitch,

    /** The idle yawn, now. */
    Yawn,

    /** The idle back rub, now. */
    BackRub,

    /** The body sinks a little and comes back ([PetMotion.requestSigh]). */
    Sigh,

    /** Arms up in a stretch, then a yawn ([PetMotion.requestGreet]). */
    Stretch,

    /** The body stays as it is (asleep, or already celebrating). */
    None,
}

/** What floats up from the pet's head when it is tapped ([TapMarks]). */
enum class TapMark { Hearts, HeartBurst, Sparkles, Zs, None }

/**
 * One way the pet answers a tap on Home: a move, a mark over its head and a line in its speech
 * bubble for a moment (strings `tap_line_*`). Nothing here pays sparks: petting is free and gives
 * nothing to farm.
 */
enum class TapReaction(val move: TapMove, val mark: TapMark) {
    // Happy: glad you're here.
    HappyGiggle(TapMove.Giggle, TapMark.Hearts),
    HappyWave(TapMove.Wave, TapMark.Sparkles),
    HappyTwitch(TapMove.EarTwitch, TapMark.Hearts),
    HappyHop(TapMove.Hop, TapMark.Sparkles),

    /** Four quick taps in a row on a happy pet. */
    Tickled(TapMove.Giggle, TapMark.HeartBurst),

    // Tired: perks up a little, and nudges toward a stretch.
    TiredYawn(TapMove.Yawn, TapMark.None),
    TiredPerk(TapMove.Hop, TapMark.Hearts),
    TiredSigh(TapMove.Sigh, TapMark.None),

    // Stiff: feels it in its back, and nudges toward a walk.
    StiffRub(TapMove.BackRub, TapMark.None),
    StiffSigh(TapMove.Sigh, TapMark.None),
    StiffStretch(TapMove.Stretch, TapMark.Sparkles),

    // Asleep: never wakes, only mumbles.
    SleepZzz(TapMove.None, TapMark.Zs),
    SleepFiveMore(TapMove.None, TapMark.Zs),
    SleepMumble(TapMove.None, TapMark.Zs),

    /** Four quick taps in a row on a sleeping pet. */
    Hushed(TapMove.None, TapMark.Zs),

    // On a walk, and just after a break.
    WalkCheer(TapMove.Hop, TapMark.Sparkles),
    WalkGoing(TapMove.Wave, TapMark.Sparkles),
    CelebrateThanks(TapMove.None, TapMark.Hearts),
    CelebrateTeam(TapMove.None, TapMark.Sparkles),
}

/**
 * Picks how the pet answers each tap on Home: one of its mood's [TapReaction]s at random, never
 * the one before it, so a few taps in a row all look and read differently. [TICKLE_TAPS] taps in
 * a row, each within [TICKLE_GAP_MILLIS] of the last, tickle a happy pet (or get a sleeping one to
 * shush you); then the count starts again. Only taps the pet answered count (the 800 ms cooldown
 * in [com.kartikkhandelwal.wigglebun.feedback.FeelPolicy] drops the rest before they get here).
 */
class TapReactionPicker(
    private val random: Random = Random,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    var last: TapReaction? = null
        private set
    private var lastTapAt = Long.MIN_VALUE
    private var quickTaps = 0

    /** @param canTwitch the pet has ears to twitch ([PetSpec.idleActions] holds [IdleAction.EarTwitch]). */
    fun next(mood: Mood, canTwitch: Boolean = true): TapReaction {
        val now = nowMillis()
        quickTaps = if (lastTapAt != Long.MIN_VALUE && now - lastTapAt <= TICKLE_GAP_MILLIS) quickTaps + 1 else 1
        lastTapAt = now
        val tickle = when (mood) {
            Mood.HAPPY -> TapReaction.Tickled
            Mood.SLEEPING -> TapReaction.Hushed
            else -> null
        }
        if (tickle != null && quickTaps >= TICKLE_TAPS) {
            quickTaps = 0
            return tickle.also { last = it }
        }
        val all = reactionsFor(mood).filter { canTwitch || it.move != TapMove.EarTwitch }
        val choices = all.filter { it != last }.ifEmpty { all }
        return choices[random.nextInt(choices.size)].also { last = it }
    }

    companion object {
        const val TICKLE_TAPS = 4
        const val TICKLE_GAP_MILLIS = 2_000L

        /** The reactions that fit [mood] (never [TapReaction.Tickled] or [TapReaction.Hushed], which only quick taps get). */
        fun reactionsFor(mood: Mood): List<TapReaction> = when (mood) {
            Mood.HAPPY -> HappyReactions
            Mood.TIRED -> TiredReactions
            Mood.STIFF -> StiffReactions
            Mood.SLEEPING -> SleepReactions
            Mood.STRETCH -> WalkReactions
            Mood.CELEBRATE -> CelebrateReactions
        }

        private val HappyReactions = listOf(TapReaction.HappyGiggle, TapReaction.HappyWave, TapReaction.HappyTwitch, TapReaction.HappyHop)
        private val TiredReactions = listOf(TapReaction.TiredYawn, TapReaction.TiredPerk, TapReaction.TiredSigh)
        private val StiffReactions = listOf(TapReaction.StiffRub, TapReaction.StiffSigh, TapReaction.StiffStretch)
        private val SleepReactions = listOf(TapReaction.SleepZzz, TapReaction.SleepFiveMore, TapReaction.SleepMumble)
        private val WalkReactions = listOf(TapReaction.WalkCheer, TapReaction.WalkGoing)
        private val CelebrateReactions = listOf(TapReaction.CelebrateThanks, TapReaction.CelebrateTeam)
    }
}

/**
 * Makes a picker for each Home pet. The app's picks are random; a test provides one with a seeded
 * random (or a fixed clock) so its frames and lines don't depend on chance.
 */
val LocalTapReactionPicker = staticCompositionLocalOf<() -> TapReactionPicker> { { TapReactionPicker() } }
