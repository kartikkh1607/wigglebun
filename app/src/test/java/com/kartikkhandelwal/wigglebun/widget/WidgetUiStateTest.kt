package com.kartikkhandelwal.wigglebun.widget

import com.kartikkhandelwal.wigglebun.R
import com.kartikkhandelwal.wigglebun.domain.model.Mood
import com.kartikkhandelwal.wigglebun.domain.model.PetId
import com.kartikkhandelwal.wigglebun.domain.sitting.SitStatus
import com.kartikkhandelwal.wigglebun.ui.home.TimeOfDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

class WidgetUiStateTest {

    private fun status(mood: Mood, sitMinutes: Long, isWorkTime: Boolean = true, now: Instant = Instant.parse("2026-10-27T10:00:00Z")) = SitStatus(
        now = now,
        isWorkTime = isWorkTime,
        sitDuration = Duration.ofMinutes(sitMinutes),
        intervalMinutes = 45,
        energy = 1f,
        mood = mood,
        reminderDue = null,
        shouldNotify = false,
        nextAlarmAt = null,
        snoozeCount = 0,
        sessionEnd = null,
        nextSessionStart = null,
    )

    @Test
    fun workTimeShowsMinutesAndMood() {
        val state = WidgetUiState.from(status(Mood.TIRED, sitMinutes = 32), PetId.BUN, "Bun")
        assertEquals(32, state.minutes)
        assertEquals(Mood.TIRED, state.mood)
        assertEquals(R.drawable.bun_mood_tired, state.petImage)
    }

    @Test
    fun overIntervalIsStiff() {
        val state = WidgetUiState.from(status(Mood.STIFF, sitMinutes = 60), PetId.BUN, "Bun")
        assertEquals(R.drawable.bun_mood_stiff, state.petImage)
    }

    @Test
    fun outsideWorkHoursSleepsWithoutTimer() {
        val state = WidgetUiState.from(status(Mood.SLEEPING, sitMinutes = 0, isWorkTime = false), PetId.BUN, "Bun")
        assertNull(state.minutes)
        assertTrue(state.isSleeping)
        assertEquals(R.drawable.bun_mood_sleep, state.petImage)
    }

    /** The 3-second celebration would otherwise stay on the widget until the next redraw. */
    @Test
    fun celebrateIsShownAsHappy() {
        val state = WidgetUiState.from(status(Mood.CELEBRATE, sitMinutes = 0), PetId.BUN, "Bun")
        assertEquals(Mood.HAPPY, state.mood)
        assertEquals(0, state.minutes)
    }

    @Test
    fun celebrateAfterWorkHoursIsAsleep() {
        val state = WidgetUiState.from(status(Mood.CELEBRATE, sitMinutes = 0, isWorkTime = false), PetId.BUN, "Bun")
        assertEquals(Mood.SLEEPING, state.mood)
    }

    /** M8: the widget draws the active pet's own images. */
    @Test
    fun activePetPicksItsOwnImages() {
        assertEquals(R.drawable.pip_mood_tired, WidgetUiState.from(status(Mood.TIRED, 32), PetId.PIP, "Pip").petImage)
        assertEquals(R.drawable.toast_mood_sleep, WidgetUiState.from(status(Mood.SLEEPING, 0, isWorkTime = false), PetId.TOAST, "Toast").petImage)
        assertEquals(R.drawable.nimbus_mood_stiff, WidgetUiState.from(status(Mood.STIFF, 60), PetId.NIMBUS, "Nimbus").petImage)
        assertEquals(R.drawable.chai_mood_stiff, WidgetUiState.from(status(Mood.STIFF, 60), PetId.CHAI, "Chai").petImage)
        assertEquals(R.drawable.ember_mood_stiff, WidgetUiState.from(status(Mood.STIFF, 60), PetId.EMBER, "Ember").petImage)
        assertEquals(R.drawable.sprig_mood_stiff, WidgetUiState.from(status(Mood.STIFF, 60), PetId.SPRIG, "Sprig").petImage)
        assertEquals(R.drawable.comet_mood_stiff, WidgetUiState.from(status(Mood.STIFF, 60), PetId.COMET, "Comet").petImage)
    }

    /** Every pet × mood has its own image, so no pet ever shows another pet's art. */
    @Test
    fun everyPetAndMoodHasADistinctImage() {
        val images = PetId.entries.flatMap { pet -> Mood.entries.map { mood -> WidgetUiState.moodImage(pet, mood) } }
        assertEquals(PetId.entries.size * Mood.entries.size, images.toSet().size)
    }

    // ---- Bun's room: the window follows the phone's clock, the room dims to dusk while asleep. ----

    private fun roomAt(time: String, zone: ZoneId = ZoneOffset.UTC, isWorkTime: Boolean = true) = WidgetUiState.from(
        status(if (isWorkTime) Mood.HAPPY else Mood.SLEEPING, sitMinutes = 5, isWorkTime = isWorkTime, now = Instant.parse("2026-10-27T${time}Z")),
        PetId.BUN,
        "Bun",
        zone = zone,
    )

    @Test
    fun roomFollowsTheTimeOfDayLikeHome() {
        assertEquals(TimeOfDay.Morning, roomAt("09:30:00").timeOfDay)
        assertEquals(WidgetRoom.MORNING, roomAt("09:30:00").room)
        assertEquals(WidgetRoom.AFTERNOON, roomAt("13:00:00").room)
        assertEquals(WidgetRoom.EVENING, roomAt("17:30:00").room)
        assertEquals(WidgetRoom.NIGHT, roomAt("23:00:00").room)
    }

    /** The phone's own zone decides the time of day, not UTC. */
    @Test
    fun roomUsesThePhonesZone() {
        // 13:00 UTC is 18:30 in India: evening.
        assertEquals(WidgetRoom.EVENING, roomAt("13:00:00", zone = ZoneId.of("Asia/Kolkata")).room)
    }

    /** Asleep (outside work hours or locked), the room is the locked Home's dusk room at any hour. */
    @Test
    fun asleepIsTheDuskRoom() {
        assertEquals(WidgetRoom.ASLEEP, roomAt("13:00:00", isWorkTime = false).room)
        assertEquals(WidgetRoom.ASLEEP, roomAt("13:00:00").asleep().room)
        assertEquals(R.drawable.widget_room_small_dusk, WidgetRoom.ASLEEP.small)
        assertEquals(R.drawable.widget_room_medium, WidgetRoom.NIGHT.medium)
    }

    // ---- Home's timer bar, the "since" clock time and the streak flame. ----

    @Test
    fun barIsTheShareOfTheIntervalCappedAtOne() {
        assertEquals(30 / 45f, WidgetUiState.from(status(Mood.TIRED, sitMinutes = 30), PetId.BUN, "Bun").progress, 0.001f)
        assertEquals(1f, WidgetUiState.from(status(Mood.STIFF, sitMinutes = 70), PetId.BUN, "Bun").progress, 0f)
    }

    /** "since 9:28" is when the sit timer started, on the phone's clock: it stays true between redraws. */
    @Test
    fun sinceIsWhenTheTimerStartedInThePhonesZone() {
        val state = WidgetUiState.from(status(Mood.TIRED, sitMinutes = 32), PetId.BUN, "Bun", zone = ZoneOffset.UTC)
        assertEquals(LocalTime.of(9, 28), state.since)
        // 09:28 UTC is 14:58 in India.
        assertEquals(LocalTime.of(14, 58), WidgetUiState.from(status(Mood.TIRED, sitMinutes = 32), PetId.BUN, "Bun", zone = ZoneId.of("Asia/Kolkata")).since)
    }

    @Test
    fun asleepHasNoBarAndNoSince() {
        val state = WidgetUiState.from(status(Mood.SLEEPING, sitMinutes = 0, isWorkTime = false), PetId.BUN, "Bun", streakDays = 4)
        assertNull(state.since)
        assertEquals(0f, state.progress, 0f)
        // Outside work hours the streak still shows: it is the user's, and nothing is owed.
        assertEquals(4, state.streakDays)
    }

    /** Locked: the pet naps with no timer, no bar and no streak, as calm as the locked Home. */
    @Test
    fun lockedHidesTheTimerAndTheStreak() {
        val state = WidgetUiState.from(status(Mood.TIRED, sitMinutes = 32), PetId.BUN, "Bun", streakDays = 4).asleep()
        assertNull(state.minutes)
        assertNull(state.since)
        assertEquals(0f, state.progress, 0f)
        assertEquals(0, state.streakDays)
    }
}
