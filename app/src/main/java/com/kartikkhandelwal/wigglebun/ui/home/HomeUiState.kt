package com.kartikkhandelwal.wigglebun.ui.home

import com.kartikkhandelwal.wigglebun.data.db.BreakLogEntity
import com.kartikkhandelwal.wigglebun.data.repo.StreakSummary
import com.kartikkhandelwal.wigglebun.domain.model.ActivePet
import com.kartikkhandelwal.wigglebun.domain.model.BreakOutcome
import com.kartikkhandelwal.wigglebun.domain.model.BreakType
import com.kartikkhandelwal.wigglebun.domain.model.Mood
import com.kartikkhandelwal.wigglebun.domain.sitting.SitStatus
import com.kartikkhandelwal.wigglebun.domain.sitting.SittingSettings
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * What the pet says in its speech bubble on Home (design/ui_v2/Main.dc.html), which also colours
 * the timer bar. None while it sleeps: the z's say it.
 */
enum class PetLine { HAPPY, TIRED, STIFF, WALK, CELEBRATE }

sealed interface PillState {
    /** In work hours: the timer. [progress] is the fraction of the interval, capped at 1. */
    data class Sitting(val minutes: Int, val progress: Float) : PillState

    /** Outside work hours: no timer, no guilt, just when work hours start next. */
    data class Asleep(val nextStart: LocalDateTime?) : PillState
}

data class BreakCardUi(
    val type: BreakType,
    val doneToday: Boolean,
    val skippedToday: Boolean,
    /** What today's first Done of this type paid (from the ledger); 0 when nothing was paid. */
    val sparksEarned: Int = 0,
)

/** The timer card's "Streak goal" row; only on work days (the goal means nothing on a day off). */
data class StreakGoalUi(
    /** Breaks toward today's goal, at most [goal]. */
    val done: Int,
    val goal: Int,
    /** The streak so far; the flame chip is hidden at 0. */
    val days: Int,
)

/** The focused card overlay (FocusCard.dc.html). */
data class FocusUi(
    val type: BreakType,
    val doneToday: Boolean,
    /** Snooze is only offered once the reminder is due (the engine refuses earlier). */
    val canSnooze: Boolean,
)

data class HomeUiState(
    /** The pet with the user (M8): drawn in the desk scene, named in the pill. */
    val pet: ActivePet,
    val energy: Float,
    val mood: Mood,
    /** The speech bubble; null while asleep. */
    val line: PetLine?,
    val pill: PillState,
    val showBreakCta: Boolean,
    val sparks: Int,
    val breaks: List<BreakCardUi>,
    val intervalMinutes: Int,
    val workStartMinute: Int,
    val workEndMinute: Int,
    /** The sit-timer reminder is due right now (decides what Skip does). */
    val reminderDue: Boolean,
    val today: LocalDate,
    val focus: FocusUi?,
    /**
     * Night-shift hours and outside them: the list is the last shift's breaks (the break day runs
     * on until the next shift starts), so it isn't called "today" at 6 pm (CLAUDE.md §5.4).
     */
    val lastShift: Boolean = false,
    val streakGoal: StreakGoalUi? = null,
    /** What the room's window shows (and whether the lamp is on), by the phone's clock. */
    val timeOfDay: TimeOfDay = TimeOfDay.Afternoon,
) {
    val doneCount: Int get() = breaks.count { it.doneToday }
    val totalCount: Int get() = breaks.size
}

/** True once this session's reminder time has passed (in work hours). */
fun SitStatus.isReminderDue(): Boolean {
    val due = reminderDue ?: return false
    return isWorkTime && !now.isBefore(due)
}

/** Pure mapping from engine/settings/BreakLog to the screen state (unit-tested). */
fun toHomeUiState(
    status: SitStatus,
    settings: SittingSettings,
    pet: ActivePet,
    sparks: Int,
    logsToday: List<BreakLogEntity>,
    focused: BreakType?,
    zone: ZoneId,
    enabledTypes: List<BreakType> = BreakType.entries,
    streak: StreakSummary? = null,
    /** The types whose break reward was paid this break day (the ledger's break keys). */
    paidToday: Set<BreakType> = emptySet(),
): HomeUiState {
    val done = logsToday.filter { it.outcome == BreakOutcome.DONE }.map { it.type }.toSet()
    val skipped = logsToday.filter { it.outcome == BreakOutcome.SKIPPED }.map { it.type }.toSet()
    val reminderDue = status.isReminderDue()

    val pill = if (!status.isWorkTime) {
        PillState.Asleep(status.nextSessionStart?.atZone(zone)?.toLocalDateTime())
    } else {
        PillState.Sitting(minutes = status.sitMinutes, progress = quantize(status.sitFraction.coerceIn(0f, 1f)))
    }

    return HomeUiState(
        pet = pet,
        energy = quantize(status.energy),
        mood = status.mood,
        line = when {
            !status.isWorkTime -> null
            status.isOnWalk -> PetLine.WALK
            status.mood == Mood.CELEBRATE -> PetLine.CELEBRATE
            status.mood == Mood.STIFF -> PetLine.STIFF
            status.mood == Mood.TIRED -> PetLine.TIRED
            else -> PetLine.HAPPY // HAPPY, STRETCH
        },
        pill = pill,
        // The button starts the 2-min walk, so it goes if the walk is switched off.
        showBreakCta = status.isWorkTime && status.mood == Mood.STIFF && !status.isOnWalk && BreakType.WALK in enabledTypes,
        sparks = sparks,
        breaks = enabledTypes.map {
            BreakCardUi(
                type = it,
                doneToday = it in done,
                skippedToday = it in skipped && it !in done,
                sparksEarned = if (it in done && it in paidToday) it.defaultReward else 0,
            )
        },
        intervalMinutes = settings.interval,
        workStartMinute = settings.schedule.startMinute,
        workEndMinute = settings.schedule.endMinute,
        reminderDue = reminderDue,
        today = status.now.atZone(zone).toLocalDate(),
        focus = focused?.let {
            FocusUi(it, doneToday = it in done, canSnooze = reminderDue && status.snoozesLeft > 0)
        },
        lastShift = settings.schedule.crossesMidnight && !status.isWorkTime,
        timeOfDay = TimeOfDay.of(status.now.atZone(zone).toLocalTime()),
        streakGoal = streak?.takeIf { it.todayIsWorkDay }?.let {
            StreakGoalUi(done = it.todayDone.coerceAtMost(it.goal), goal = it.goal, days = it.days)
        },
    )
}

/**
 * The sit timer ticks every second, but energy and progress move by ~0.03% a second. Rounding to
 * 0.5% steps keeps most ticks equal to the previous state, so the StateFlow skips them and Home
 * isn't recomposed every second (the ≥ 600 ms energy tween hides the steps).
 */
internal fun quantize(fraction: Float): Float = (fraction * QUANTA).roundToInt() / QUANTA

private const val QUANTA = 200f
