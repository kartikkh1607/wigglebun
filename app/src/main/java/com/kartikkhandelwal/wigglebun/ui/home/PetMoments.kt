package com.kartikkhandelwal.wigglebun.ui.home

import com.kartikkhandelwal.wigglebun.domain.model.Mood
import java.time.Duration

/** Small pet moments Home plays once, as they happen (A6). */
enum class PetMoment {
    /** The mood just dropped to tired or stiff while Home is open: a short sigh. */
    Sigh,

    /** Home is back after a long sit: the pet greets with a stretch and a yawn. */
    Greet,
}

/** The rules for [PetMoment]s; pure, so they are unit-tested without Home. */
object PetMomentRules {
    /** Away from Home at least this long (or a fresh start) counts as coming back. */
    val GREET_AWAY: Duration = Duration.ofMinutes(15)

    /** A sigh when sitting has just made the pet worse: happy → tired or stiff, tired → stiff. Not the first reading. */
    fun sighs(previous: Mood?, next: Mood): Boolean = when (next) {
        Mood.TIRED -> previous == Mood.HAPPY
        Mood.STIFF -> previous == Mood.HAPPY || previous == Mood.TIRED
        else -> false
    }

    /**
     * A greeting when Home comes back after [away] (null: the first time since the app started)
     * and the pet is tired or stiff from sitting during work hours.
     */
    fun greets(away: Duration?, mood: Mood, isWorkTime: Boolean): Boolean =
        isWorkTime && (mood == Mood.TIRED || mood == Mood.STIFF) && (away == null || away >= GREET_AWAY)
}
