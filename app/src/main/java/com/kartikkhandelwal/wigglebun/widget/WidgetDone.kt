package com.kartikkhandelwal.wigglebun.widget

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import com.kartikkhandelwal.wigglebun.billing.AccessGate
import com.kartikkhandelwal.wigglebun.data.repo.BreakDoneResult
import com.kartikkhandelwal.wigglebun.data.repo.RecordBreakDone
import com.kartikkhandelwal.wigglebun.domain.model.BreakType
import com.kartikkhandelwal.wigglebun.domain.sitting.SitStatus
import dagger.hilt.android.EntryPointAccessors
import java.time.Duration
import java.time.Instant

/**
 * What the medium widget shows right after its Done: the celebrate pose, "Ahh, much better!",
 * what the break paid and today's streak dots.
 */
data class WidgetCelebration(
    /** 0 for a repeat of a type already done today: no sparks line then (CLAUDE.md §5.4). */
    val sparks: Int,
    /** Today's progress toward the streak goal, after this break. */
    val todayDone: Int,
    val goal: Int,
    /** No dots on a day off: the goal doesn't apply. */
    val todayIsWorkDay: Boolean,
)

/**
 * The widget's Done (CLAUDE.md §8): completes the suggested break without opening the app,
 * through [RecordBreakDone], the same call as the notification's Done, so it pays exactly as that
 * does (the type's sparks once a day, any streak milestone, a repeat pays nothing). Never while the
 * app is locked. No sound and no haptic (FeelPolicy: never from the widget).
 */
internal object WidgetDone {
    /** How long the celebration stays: the widget's refresh period, so the next 15-minute redraw ends it. */
    val SHOWN_FOR: Duration = Duration.ofMinutes(15)

    /** The sit timer restarts a moment before Done records the break; anything later is a new sit. */
    private val RESTART_SLACK: Duration = Duration.ofSeconds(5)

    /** Completes [type] like the notification's Done, or nothing (null) while the app is locked. */
    suspend fun complete(type: BreakType, access: AccessGate, record: RecordBreakDone): BreakDoneResult? =
        if (access.isOpen()) record(type) else null

    fun celebrationOf(result: BreakDoneResult) = WidgetCelebration(
        sparks = result.sparksEarned + result.bonuses.sumOf { it.bonus },
        todayDone = result.streak.todayDone,
        goal = result.streak.goal,
        todayIsWorkDay = result.streak.todayIsWorkDay,
    )

    /**
     * Whether a celebration saved [at] still shows: in work hours, for [SHOWN_FOR], and only while
     * the timer is still the sit that Done started (a walk or another break since ends it).
     */
    fun stillShows(at: Instant, status: SitStatus): Boolean {
        if (!status.isWorkTime) return false
        val timerStart = status.now.minus(status.sitDuration)
        return status.now.isBefore(at.plus(SHOWN_FOR)) && !timerStart.isAfter(at.plus(RESTART_SLACK))
    }

    // The celebration is kept in the widget's own Glance state (PreferencesGlanceStateDefinition),
    // so it outlives the process and each widget celebrates only its own Done.
    private val AT = longPreferencesKey("celebration_at")
    private val SPARKS = intPreferencesKey("celebration_sparks")
    private val TODAY_DONE = intPreferencesKey("celebration_today_done")
    private val GOAL = intPreferencesKey("celebration_goal")
    private val WORK_DAY = booleanPreferencesKey("celebration_work_day")

    fun save(prefs: MutablePreferences, celebration: WidgetCelebration, at: Instant) {
        prefs[AT] = at.toEpochMilli()
        prefs[SPARKS] = celebration.sparks
        prefs[TODAY_DONE] = celebration.todayDone
        prefs[GOAL] = celebration.goal
        prefs[WORK_DAY] = celebration.todayIsWorkDay
    }

    /** The saved celebration, if it still shows at [status]. */
    fun read(prefs: Preferences, status: SitStatus): WidgetCelebration? {
        val at = prefs[AT]?.let(Instant::ofEpochMilli) ?: return null
        if (!stillShows(at, status)) return null
        return WidgetCelebration(
            sparks = prefs[SPARKS] ?: 0,
            todayDone = prefs[TODAY_DONE] ?: 0,
            goal = prefs[GOAL] ?: 0,
            todayIsWorkDay = prefs[WORK_DAY] ?: false,
        )
    }

    const val PARAM_BREAK_TYPE = "break_type"
}

/** The medium widget's green Done button. Glance runs it in a broadcast receiver, without the app's UI. */
class WidgetDoneAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val type = BreakType.fromName(parameters[ActionParameters.Key<String>(WidgetDone.PARAM_BREAK_TYPE)]) ?: return
        val app = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
        val result = WidgetDone.complete(type, app.access(), app.recordBreakDone())
        if (result != null) {
            val at = app.clock().instant()
            updateAppWidgetState(context, glanceId) { prefs -> WidgetDone.save(prefs, WidgetDone.celebrationOf(result), at) }
        }
        // Locked: nothing was recorded, and the redraw shows the pet asleep with no button.
        WigglebunWidget().update(context, glanceId)
    }
}
