package com.kartikkhandelwal.wigglebun.ui.home

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.kartikkhandelwal.wigglebun.R
import com.kartikkhandelwal.wigglebun.domain.model.Mood
import com.kartikkhandelwal.wigglebun.ui.pet.IdleAction
import com.kartikkhandelwal.wigglebun.ui.pet.LocalTapReactionPicker
import com.kartikkhandelwal.wigglebun.ui.pet.TapMove
import com.kartikkhandelwal.wigglebun.ui.pet.TapReaction
import com.kartikkhandelwal.wigglebun.ui.pet.TapReactionPicker

/** How long the pet's answer to a tap stays in its bubble before its mood's own line comes back. */
internal const val TAP_LINE_MILLIS = 2_600L

/**
 * The Home pet's answers to taps: which [TapReaction] is showing (its line stands in for the
 * mood's line until [clear]) and the signals that make [com.kartikkhandelwal.wigglebun.ui.pet.PetView]
 * move. Every signal only goes up, so it can be added to Home's own hop, sigh and greet signals.
 */
@Stable
internal class PetTaps(private val picker: TapReactionPicker) {
    /** Goes up by one for every tap answered; keys the marks and the line's timer. */
    var count by mutableIntStateOf(0)
        private set
    var reaction by mutableStateOf<TapReaction?>(null)
        private set

    var hops by mutableIntStateOf(0)
        private set
    var cheers by mutableIntStateOf(0)
        private set
    var waves by mutableIntStateOf(0)
        private set
    var sighs by mutableIntStateOf(0)
        private set
    var greets by mutableIntStateOf(0)
        private set
    var actions by mutableIntStateOf(0)
        private set
    var action by mutableStateOf<IdleAction?>(null)
        private set

    /** The pet was tapped (and answered, past the cooldown) while in [mood]. */
    fun tap(mood: Mood, canTwitch: Boolean) {
        val next = picker.next(mood, canTwitch)
        reaction = next
        count++
        when (next.move) {
            TapMove.Giggle -> {
                hops++
                cheers++
            }
            TapMove.Wave -> waves++
            TapMove.Hop -> hops++
            TapMove.EarTwitch -> act(IdleAction.EarTwitch)
            TapMove.Yawn -> act(IdleAction.Yawn)
            TapMove.BackRub -> act(IdleAction.BackRub)
            TapMove.Sigh -> sighs++
            TapMove.Stretch -> greets++
            TapMove.None -> Unit
        }
    }

    private fun act(idle: IdleAction) {
        action = idle
        actions++
    }

    /** Back to the mood's own line (the time is up, or the mood changed). */
    fun clear() {
        reaction = null
    }
}

@Composable
internal fun rememberPetTaps(): PetTaps {
    val newPicker = LocalTapReactionPicker.current
    return remember(newPicker) { PetTaps(newPicker()) }
}

/** What the pet says for a moment after [TapReaction]. */
@get:StringRes
internal val TapReaction.lineRes: Int
    get() = when (this) {
        TapReaction.HappyGiggle -> R.string.tap_line_happy_giggle
        TapReaction.HappyWave -> R.string.tap_line_happy_wave
        TapReaction.HappyTwitch -> R.string.tap_line_happy_twitch
        TapReaction.HappyHop -> R.string.tap_line_happy_hop
        TapReaction.Tickled -> R.string.tap_line_tickled
        TapReaction.TiredYawn -> R.string.tap_line_tired_yawn
        TapReaction.TiredPerk -> R.string.tap_line_tired_perk
        TapReaction.TiredSigh -> R.string.tap_line_tired_sigh
        TapReaction.StiffRub -> R.string.tap_line_stiff_rub
        TapReaction.StiffSigh -> R.string.tap_line_stiff_sigh
        TapReaction.StiffStretch -> R.string.tap_line_stiff_stretch
        TapReaction.SleepZzz -> R.string.tap_line_sleep_zzz
        TapReaction.SleepFiveMore -> R.string.tap_line_sleep_five_more
        TapReaction.SleepMumble -> R.string.tap_line_sleep_mumble
        TapReaction.Hushed -> R.string.tap_line_hushed
        TapReaction.WalkCheer -> R.string.tap_line_walk_cheer
        TapReaction.WalkGoing -> R.string.tap_line_walk_going
        TapReaction.CelebrateThanks -> R.string.tap_line_celebrate_thanks
        TapReaction.CelebrateTeam -> R.string.tap_line_celebrate_team
    }
