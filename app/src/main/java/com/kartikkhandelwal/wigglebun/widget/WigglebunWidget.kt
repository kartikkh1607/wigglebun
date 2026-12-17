package com.kartikkhandelwal.wigglebun.widget

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.unit.DpSize
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.currentState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.kartikkhandelwal.wigglebun.billing.AccessGate
import com.kartikkhandelwal.wigglebun.data.prefs.SettingsRepository
import com.kartikkhandelwal.wigglebun.data.prefs.SitStateStore
import com.kartikkhandelwal.wigglebun.data.repo.PetRepository
import com.kartikkhandelwal.wigglebun.data.repo.RecordBreakDone
import com.kartikkhandelwal.wigglebun.data.repo.StreakRepository
import com.kartikkhandelwal.wigglebun.data.time.AppClock
import com.kartikkhandelwal.wigglebun.domain.sitting.SittingEngine
import com.kartikkhandelwal.wigglebun.ui.pet.displayName
import com.kartikkhandelwal.wigglebun.ui.theme.Dimens
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface WidgetEntryPoint {
    fun engine(): SittingEngine

    fun store(): SitStateStore

    fun settings(): SettingsRepository

    fun pets(): PetRepository

    fun access(): AccessGate

    fun clock(): AppClock

    fun streaks(): StreakRepository

    fun recordBreakDone(): RecordBreakDone
}

/**
 * Reads the current sit state once; the widget is redrawn by [WidgetRefresher], not by a ticker.
 * [widgetPrefs] is the widget's own Glance state, which holds a celebration after its Done.
 */
internal suspend fun loadWidgetState(context: Context, widgetPrefs: Preferences? = null): WidgetUiState {
    val app = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
    val status = app.engine().status(app.store().current(), app.settings().current())
    val pet = app.pets().activePet.first()
    val state = WidgetUiState.from(
        status = status,
        pet = pet.id,
        petName = pet.displayName(context),
        enabledBreaks = app.settings().enabledBreaks.first(),
        zone = app.clock().zone,
        streakDays = app.streaks().current().days,
        celebration = widgetPrefs?.let { WidgetDone.read(it, status) },
    )
    // Locked (CLAUDE.md §5.5): the pet naps on the widget too, with no timer; tapping opens the app.
    return if (app.access().isOpen()) state else state.asleep()
}

/**
 * Home-screen widget (CLAUDE.md §8). Glance turns this into RemoteViews: no animation, and the
 * minutes only move when it is redrawn (every 15 min in work hours, and right after any change).
 */
class WigglebunWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM, MEDIUM_TALL))

    /** Each widget's own state: the celebration after its Done ([WidgetDone]). */
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val first = loadWidgetState(context, getAppWidgetState(context, PreferencesGlanceStateDefinition, id))
        provideContent {
            // An update while this session is still running recomposes without calling provideGlance
            // again, so reload when the widget's own state changes (Done saves its celebration there).
            val prefs = currentState<Preferences>()
            val state by produceState(first, prefs) { value = loadWidgetState(context, prefs) }
            WidgetContent(state, LocalSize.current)
        }
    }

    companion object {
        val SMALL = DpSize(Dimens.Widget.SmallMinWidth, Dimens.Widget.MinHeight)
        val MEDIUM = DpSize(Dimens.Widget.MediumMinWidth, Dimens.Widget.MinHeight)

        /** A medium widget tall enough for the "since" line above the Done row (most 4×2 launchers). */
        val MEDIUM_TALL = DpSize(Dimens.Widget.MediumMinWidth, Dimens.Widget.MediumTallMinHeight)
    }
}

/** Runs the 15-minute refresh while at least one widget is on the home screen (work hours only). */
class WigglebunWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WigglebunWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        // Scheduled without checking work hours (that needs the saved state, too slow for a
        // receiver callback): if this is outside them, the first run sees the sleeping pet and
        // cancels itself until the next session starts.
        WidgetRefreshWorker.schedule(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetRefreshWorker.cancel(context)
    }
}
