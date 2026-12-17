package com.kartikkhandelwal.wigglebun.widget

import androidx.annotation.DrawableRes
import com.kartikkhandelwal.wigglebun.R
import com.kartikkhandelwal.wigglebun.domain.model.BreakType
import com.kartikkhandelwal.wigglebun.domain.model.Mood
import com.kartikkhandelwal.wigglebun.domain.model.PetId
import com.kartikkhandelwal.wigglebun.domain.sitting.SitStatus
import com.kartikkhandelwal.wigglebun.ui.home.TimeOfDay
import java.time.LocalTime
import java.time.ZoneId

/** What the home-screen widget shows (CLAUDE.md §8). One static PNG per mood per pet: Glance can't animate. */
data class WidgetUiState(
    val mood: Mood,
    /** Minutes since the last break; null outside work hours (the pet sleeps, no timer). */
    val minutes: Int?,
    /** The active pet (M8), drawn from its own images. */
    val pet: PetId,
    val petName: String,
    /** Named on the medium widget's yellow button (opens its session) and marked by its Done. */
    val suggestedBreak: BreakType,
    /** By the phone's clock when the widget was drawn, as Home's room (not the work hours). */
    val timeOfDay: TimeOfDay = TimeOfDay.Afternoon,
    /** Home's timer bar: the fraction of the break interval sat so far, capped at 1. */
    val progress: Float = 0f,
    /**
     * When the sit timer started (the last break, walk or the session's start), on the phone's
     * clock. Unlike the minutes, a clock time stays true between redraws. Null while asleep.
     */
    val since: LocalTime? = null,
    /** Work days in a row that met the daily goal; the flame chip is hidden at 0, as on Home. */
    val streakDays: Int = 0,
    /** Right after the widget's own Done (see [WidgetDone]): the celebration instead of the timer. */
    val celebration: WidgetCelebration? = null,
) {
    val isSleeping: Boolean get() = minutes == null

    /** The room behind the pet: the time of day's window, or the dusk room while asleep. */
    internal val room: WidgetRoom get() = WidgetRoom.of(timeOfDay, asleep = isSleeping)

    /**
     * The same pet asleep with no timer, as outside work hours: what a locked app shows. The streak
     * is hidden too, so the locked widget stays as calm as the locked Home.
     */
    fun asleep(): WidgetUiState = copy(mood = Mood.SLEEPING, minutes = null, progress = 0f, since = null, streakDays = 0, celebration = null)

    /** The celebrate pose while the widget celebrates its Done; otherwise the mood's. */
    @get:DrawableRes
    val petImage: Int get() = moodImage(pet, if (celebration != null && !isSleeping) Mood.CELEBRATE else mood)

    companion object {
        fun from(
            status: SitStatus,
            pet: PetId,
            petName: String,
            enabledBreaks: List<BreakType> = BreakType.entries,
            zone: ZoneId = ZoneId.systemDefault(),
            streakDays: Int = 0,
            celebration: WidgetCelebration? = null,
        ): WidgetUiState = WidgetUiState(
            mood = widgetMood(status),
            minutes = if (status.isWorkTime) status.sitMinutes else null,
            pet = pet,
            petName = petName,
            suggestedBreak = BreakType.suggestedFor(status.now.epochSecond / 60, enabledBreaks),
            timeOfDay = TimeOfDay.of(status.now.atZone(zone).toLocalTime()),
            progress = if (status.isWorkTime) status.sitFraction.coerceIn(0f, 1f) else 0f,
            since = if (status.isWorkTime) status.now.minus(status.sitDuration).atZone(zone).toLocalTime() else null,
            streakDays = streakDays,
            celebration = celebration?.takeIf { status.isWorkTime },
        )

        /**
         * CELEBRATE lasts 3 s, but the widget may not be redrawn for 15 min, so it would be stuck
         * cheering. Show the mood the pet settles into instead.
         */
        private fun widgetMood(status: SitStatus): Mood = when {
            !status.isWorkTime -> Mood.SLEEPING
            status.mood == Mood.CELEBRATE -> Mood.HAPPY
            else -> status.mood
        }

        /** res/drawable-nodpi/<pet>_mood_<mood>.png, rendered from PetView by WidgetPetImageTest. */
        @DrawableRes
        fun moodImage(pet: PetId, mood: Mood): Int = when (pet) {
            PetId.BUN -> when (mood) {
                Mood.HAPPY -> R.drawable.bun_mood_happy
                Mood.TIRED -> R.drawable.bun_mood_tired
                Mood.STIFF -> R.drawable.bun_mood_stiff
                Mood.STRETCH -> R.drawable.bun_mood_stretch
                Mood.CELEBRATE -> R.drawable.bun_mood_celebrate
                Mood.SLEEPING -> R.drawable.bun_mood_sleep
            }
            PetId.PIP -> when (mood) {
                Mood.HAPPY -> R.drawable.pip_mood_happy
                Mood.TIRED -> R.drawable.pip_mood_tired
                Mood.STIFF -> R.drawable.pip_mood_stiff
                Mood.STRETCH -> R.drawable.pip_mood_stretch
                Mood.CELEBRATE -> R.drawable.pip_mood_celebrate
                Mood.SLEEPING -> R.drawable.pip_mood_sleep
            }
            PetId.TOAST -> when (mood) {
                Mood.HAPPY -> R.drawable.toast_mood_happy
                Mood.TIRED -> R.drawable.toast_mood_tired
                Mood.STIFF -> R.drawable.toast_mood_stiff
                Mood.STRETCH -> R.drawable.toast_mood_stretch
                Mood.CELEBRATE -> R.drawable.toast_mood_celebrate
                Mood.SLEEPING -> R.drawable.toast_mood_sleep
            }
            PetId.NIMBUS -> when (mood) {
                Mood.HAPPY -> R.drawable.nimbus_mood_happy
                Mood.TIRED -> R.drawable.nimbus_mood_tired
                Mood.STIFF -> R.drawable.nimbus_mood_stiff
                Mood.STRETCH -> R.drawable.nimbus_mood_stretch
                Mood.CELEBRATE -> R.drawable.nimbus_mood_celebrate
                Mood.SLEEPING -> R.drawable.nimbus_mood_sleep
            }
            PetId.CHAI -> when (mood) {
                Mood.HAPPY -> R.drawable.chai_mood_happy
                Mood.TIRED -> R.drawable.chai_mood_tired
                Mood.STIFF -> R.drawable.chai_mood_stiff
                Mood.STRETCH -> R.drawable.chai_mood_stretch
                Mood.CELEBRATE -> R.drawable.chai_mood_celebrate
                Mood.SLEEPING -> R.drawable.chai_mood_sleep
            }
            PetId.EMBER -> when (mood) {
                Mood.HAPPY -> R.drawable.ember_mood_happy
                Mood.TIRED -> R.drawable.ember_mood_tired
                Mood.STIFF -> R.drawable.ember_mood_stiff
                Mood.STRETCH -> R.drawable.ember_mood_stretch
                Mood.CELEBRATE -> R.drawable.ember_mood_celebrate
                Mood.SLEEPING -> R.drawable.ember_mood_sleep
            }
            PetId.SPRIG -> when (mood) {
                Mood.HAPPY -> R.drawable.sprig_mood_happy
                Mood.TIRED -> R.drawable.sprig_mood_tired
                Mood.STIFF -> R.drawable.sprig_mood_stiff
                Mood.STRETCH -> R.drawable.sprig_mood_stretch
                Mood.CELEBRATE -> R.drawable.sprig_mood_celebrate
                Mood.SLEEPING -> R.drawable.sprig_mood_sleep
            }
            PetId.COMET -> when (mood) {
                Mood.HAPPY -> R.drawable.comet_mood_happy
                Mood.TIRED -> R.drawable.comet_mood_tired
                Mood.STIFF -> R.drawable.comet_mood_stiff
                Mood.STRETCH -> R.drawable.comet_mood_stretch
                Mood.CELEBRATE -> R.drawable.comet_mood_celebrate
                Mood.SLEEPING -> R.drawable.comet_mood_sleep
            }
        }
    }
}
