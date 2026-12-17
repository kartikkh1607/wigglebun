package com.kartikkhandelwal.wigglebun.ui.paywall

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kartikkhandelwal.wigglebun.R
import com.kartikkhandelwal.wigglebun.domain.sitting.SittingSettings
import com.kartikkhandelwal.wigglebun.domain.sitting.WorkSchedule
import com.kartikkhandelwal.wigglebun.ui.home.formatClockTime
import com.kartikkhandelwal.wigglebun.ui.home.minuteOfDay
import java.time.DayOfWeek
import java.time.format.TextStyle

/**
 * What the paywall's personal line is made of: the user's own interval and work hours, as saved
 * in onboarding. A step that was skipped kept its default (45 min, Mon–Fri 9:00–18:00, CLAUDE.md
 * §5.1), so there is always something to say.
 */
data class NudgePlan(val intervalMinutes: Int, val schedule: WorkSchedule) {
    companion object {
        fun of(settings: SittingSettings) = NudgePlan(settings.interval, settings.schedule)

        /** The defaults, for previews and screenshots. */
        val Default = of(SittingSettings())
    }
}

/** How the work days read in the line. */
sealed interface DaysPhrase {
    /** All seven days. */
    data object EveryDay : DaysPhrase

    /** Three or more days in a row, Monday to Friday or across the weekend (Fri to Mon). */
    data class Range(val first: DayOfWeek, val last: DayOfWeek) : DaysPhrase

    /** Anything else, in week order (in run order for two days in a row, e.g. Sun and Mon). */
    data class Days(val days: List<DayOfWeek>) : DaysPhrase
}

/** The shortest honest way to name [days]: "every day", "Mon to Fri", or the days themselves. */
fun daysPhrase(days: Set<DayOfWeek>): DaysPhrase {
    if (days.size == DayOfWeek.entries.size) return DaysPhrase.EveryDay
    // A day that starts a run: worked, the day before it not. One such day means one run,
    // which may wrap past Sunday (Fri, Sat, Sun, Mon).
    val runStarts = days.filter { it.minus(1) !in days }
    if (runStarts.size == 1) {
        val first = runStarts.single()
        val run = List(days.size) { first.plus(it.toLong()) }
        return if (run.size >= 3) DaysPhrase.Range(run.first(), run.last()) else DaysPhrase.Days(run)
    }
    return DaysPhrase.Days(days.sorted())
}

/** "Bun will nudge you every 45 min, Mon to Fri, 9:00 to 18:00", in the phone's 12- or 24-hour clock. */
@Composable
internal fun nudgeLine(petName: String, plan: NudgePlan): String {
    val locale = LocalConfiguration.current.locales[0]
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    fun day(d: DayOfWeek) = d.getDisplayName(TextStyle.SHORT, locale)
    val days = when (val phrase = daysPhrase(plan.schedule.days)) {
        DaysPhrase.EveryDay -> stringResource(R.string.paywall_nudge_every_day)
        is DaysPhrase.Range -> stringResource(R.string.paywall_nudge_day_range, day(phrase.first), day(phrase.last))
        is DaysPhrase.Days -> {
            val names = phrase.days.map(::day)
            if (names.size == 1) {
                names.single()
            } else {
                stringResource(R.string.paywall_nudge_day_list_last, names.dropLast(1).joinToString(", "), names.last())
            }
        }
    }
    return stringResource(
        R.string.paywall_nudge_line,
        petName,
        plan.intervalMinutes,
        days,
        formatClockTime(minuteOfDay(plan.schedule.startMinute), is24Hour, locale),
        formatClockTime(minuteOfDay(plan.schedule.endMinute), is24Hour, locale),
    )
}
