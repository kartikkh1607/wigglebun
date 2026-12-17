package com.kartikkhandelwal.wigglebun.ui.settings

import com.kartikkhandelwal.wigglebun.ui.setup.SetupCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** When Settings' pet reacts (D2): a step opened from here turning on, and a shorter interval. */
class SettingsReactionsTest {

    private val notifications = SetupCard.NOTIFICATIONS
    private val movement = SetupCard.MOVEMENT
    private val widget = SetupCard.WIDGET

    @Test
    fun onlyAStepOpenedFromHereThatJustTurnedOnCheers() {
        // Turned on after tapping its row here.
        assertEquals(setOf(notifications), newlyOn(seen = emptySet(), now = setOf(notifications), armed = setOf(notifications)))
        // Already on: nothing new.
        assertEquals(emptySet<SetupCard>(), newlyOn(seen = setOf(notifications), now = setOf(notifications), armed = setOf(notifications)))
        // Turned on elsewhere (Home's card) and found on coming back: not opened from here.
        assertEquals(emptySet<SetupCard>(), newlyOn(seen = emptySet(), now = setOf(widget), armed = emptySet()))
        // Turned off: nothing.
        assertEquals(emptySet<SetupCard>(), newlyOn(seen = setOf(movement), now = emptySet(), armed = setOf(movement)))
        // Two at once, only the one opened from here.
        assertEquals(setOf(movement), newlyOn(seen = emptySet(), now = setOf(movement, widget), armed = setOf(movement)))
    }

    @Test
    fun onlyTheStepsThatTurnedOnPop() {
        val start = List(SetupCard.entries.size) { 0 }
        val afterWidget = bumpChipPops(start, setOf(widget))
        assertEquals(listOf(0, 0, 1), SetupCard.entries.map { afterWidget[it.ordinal] })
        val afterTwo = bumpChipPops(afterWidget, setOf(widget, notifications))
        assertEquals(listOf(1, 0, 2), SetupCard.entries.map { afterTwo[it.ordinal] })
        assertEquals(1, bumpChipPops(emptyList(), setOf(movement))[movement.ordinal])
    }

    @Test
    fun aShorterIntervalStretchesOnceALongerOneNever() {
        // 45 → 40: below the saved 45, stretch.
        assertTrue(pickedShorter(initial = 45, before = 45, after = 40))
        // Further down while already shorter: no second stretch.
        assertFalse(pickedShorter(initial = 45, before = 40, after = 30))
        // Longer: never.
        assertFalse(pickedShorter(initial = 45, before = 45, after = 50))
        assertFalse(pickedShorter(initial = 30, before = 30, after = 60))
        // Back above and down again: a new stretch.
        assertTrue(pickedShorter(initial = 45, before = 50, after = 40))
        // Back to the same interval: nothing.
        assertFalse(pickedShorter(initial = 45, before = 40, after = 45))
    }
}
