package com.kartikkhandelwal.wigglebun.widget

import android.app.Application
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kartikkhandelwal.wigglebun.billing.AccessGate
import com.kartikkhandelwal.wigglebun.billing.AppAccess
import com.kartikkhandelwal.wigglebun.data.repo.TestDataLayer
import com.kartikkhandelwal.wigglebun.domain.model.BreakType
import com.kartikkhandelwal.wigglebun.domain.model.Mood
import com.kartikkhandelwal.wigglebun.domain.model.SparkReason
import com.kartikkhandelwal.wigglebun.domain.sitting.SitStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.Instant

/** The widget's Done (CLAUDE.md §8): pays exactly as the notification's Done, never while locked. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class WidgetDoneTest {

    private val app = TestDataLayer(ApplicationProvider.getApplicationContext())

    // The notification's Done (BreakActionReceiver) calls RecordBreakDone directly; a second data
    // layer runs it for the same break, so both start from the same state.
    private val notification = TestDataLayer(ApplicationProvider.getApplicationContext())

    @After
    fun tearDown() {
        app.close()
        notification.close()
    }

    private object Locked : AccessGate {
        override val access: Flow<AppAccess> = flowOf(AppAccess.Locked)
    }

    private fun widgetDone(type: BreakType, access: AccessGate = AccessGate.AlwaysOpen) =
        runBlocking { WidgetDone.complete(type, access, app.recordBreakDone) }

    @Test
    fun paysExactlyLikeTheNotificationsDone() = runBlocking {
        app.sittingFor(40)
        notification.sittingFor(40)

        val widget = widgetDone(BreakType.NECK)!!
        val fromNotification = notification.recordBreakDone(BreakType.NECK)

        assertEquals(fromNotification.sparksEarned, widget.sparksEarned)
        assertEquals(BreakType.NECK.defaultReward, widget.sparksEarned)
        assertEquals(notification.balance(), app.balance())
        assertEquals(notification.ledger().map { it.key to it.amount }, app.ledger().map { it.key to it.amount })
        assertEquals(listOf(SparkReason.BREAK), app.ledger().map { it.reason })
        assertEquals(notification.logs().map { it.type to it.outcome }, app.logs().map { it.type to it.outcome })
    }

    /** A second Done of the same type today resets the timer and celebrates, but pays nothing. */
    @Test
    fun aRepeatPaysNothing() {
        app.sittingFor(40)
        widgetDone(BreakType.NECK)
        val repeat = widgetDone(BreakType.NECK)!!
        assertEquals(0, repeat.sparksEarned)
        assertEquals(0, WidgetDone.celebrationOf(repeat).sparks)
        assertEquals(BreakType.NECK.defaultReward, app.balance())
    }

    @Test
    fun lockedRecordsAndPaysNothing() {
        app.sittingFor(40)
        assertNull(widgetDone(BreakType.NECK, Locked))
        assertEquals(0, app.balance())
        assertTrue(app.logs().isEmpty())
    }

    @Test
    fun theCelebrationCarriesTodaysStreakProgress() {
        app.sittingFor(40)
        app.dailyGoalSince(app.today().minusDays(1))
        val celebration = WidgetDone.celebrationOf(widgetDone(BreakType.WALK)!!)
        assertEquals(BreakType.WALK.defaultReward, celebration.sparks)
        assertEquals(1, celebration.todayDone)
        assertEquals(3, celebration.goal)
        assertTrue(celebration.todayIsWorkDay)
    }

    // ---- How long the celebration shows ----

    private val doneAt = Instant.parse("2026-12-17T10:00:00Z")

    private fun status(now: Instant, timerStart: Instant = doneAt, isWorkTime: Boolean = true) = SitStatus(
        now = now,
        isWorkTime = isWorkTime,
        sitDuration = Duration.between(timerStart, now),
        intervalMinutes = 45,
        energy = 1f,
        mood = Mood.HAPPY,
        reminderDue = null,
        shouldNotify = false,
        nextAlarmAt = null,
        snoozeCount = 0,
        sessionEnd = null,
        nextSessionStart = null,
    )

    @Test
    fun showsUntilTheNextFifteenMinuteRedraw() {
        assertTrue(WidgetDone.stillShows(doneAt, status(doneAt.plusSeconds(1))))
        assertTrue(WidgetDone.stillShows(doneAt, status(doneAt.plus(Duration.ofMinutes(14)))))
        assertFalse(WidgetDone.stillShows(doneAt, status(doneAt.plus(Duration.ofMinutes(15)))))
    }

    /** The timer restarts a moment before Done records the break: still the same sit. */
    @Test
    fun theResetJustBeforeDoneStillShows() {
        assertTrue(WidgetDone.stillShows(doneAt, status(doneAt.plusSeconds(30), timerStart = doneAt.minusMillis(40))))
    }

    @Test
    fun aWalkOrAnotherBreakSinceEndsIt() {
        assertFalse(WidgetDone.stillShows(doneAt, status(doneAt.plus(Duration.ofMinutes(6)), timerStart = doneAt.plus(Duration.ofMinutes(5)))))
    }

    @Test
    fun outsideWorkHoursEndsIt() {
        assertFalse(WidgetDone.stillShows(doneAt, status(doneAt.plusSeconds(60), isWorkTime = false)))
    }

    @Test
    fun savedCelebrationReadsBack() {
        val celebration = WidgetCelebration(sparks = 25, todayDone = 3, goal = 3, todayIsWorkDay = true)
        val prefs = mutablePreferencesOf().also { WidgetDone.save(it, celebration, doneAt) }
        assertEquals(celebration, WidgetDone.read(prefs, status(doneAt.plusSeconds(90))))
        assertNull(WidgetDone.read(prefs, status(doneAt.plus(Duration.ofMinutes(20)))))
        assertNull(WidgetDone.read(mutablePreferencesOf(), status(doneAt.plusSeconds(90))))
    }

    /** While celebrating, the medium widget shows the celebrate pose; asleep or locked, none of it. */
    @Test
    fun celebratingUsesTheCelebratePose() {
        val celebrating = WidgetPreviewStates.Celebrating
        assertEquals(WidgetUiState.moodImage(celebrating.pet, Mood.CELEBRATE), celebrating.petImage)
        assertNull(celebrating.asleep().celebration)
    }
}
