package com.kartikkhandelwal.wigglebun.ui.paywall

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY

class DaysPhraseTest {

    @Test
    fun allSevenDaysAreEveryDay() {
        assertEquals(DaysPhrase.EveryDay, daysPhrase(DayOfWeek.entries.toSet()))
    }

    @Test
    fun theWorkWeekIsARange() {
        assertEquals(DaysPhrase.Range(MONDAY, FRIDAY), daysPhrase(setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)))
    }

    @Test
    fun aRunAcrossTheWeekendIsOneRange() {
        assertEquals(DaysPhrase.Range(FRIDAY, MONDAY), daysPhrase(setOf(FRIDAY, SATURDAY, SUNDAY, MONDAY)))
        assertEquals(DaysPhrase.Range(SATURDAY, THURSDAY), daysPhrase(DayOfWeek.entries.toSet() - FRIDAY))
    }

    @Test
    fun daysApartAreListedInWeekOrder() {
        assertEquals(DaysPhrase.Days(listOf(MONDAY, WEDNESDAY, FRIDAY)), daysPhrase(setOf(FRIDAY, MONDAY, WEDNESDAY)))
        assertEquals(DaysPhrase.Days(listOf(MONDAY, TUESDAY, THURSDAY, FRIDAY)), daysPhrase(setOf(MONDAY, TUESDAY, THURSDAY, FRIDAY)))
    }

    @Test
    fun twoDaysInARowAreListedNotARange() {
        assertEquals(DaysPhrase.Days(listOf(SATURDAY, SUNDAY)), daysPhrase(setOf(SATURDAY, SUNDAY)))
        assertEquals(DaysPhrase.Days(listOf(SUNDAY, MONDAY)), daysPhrase(setOf(SUNDAY, MONDAY)))
    }

    @Test
    fun oneDayIsJustThatDay() {
        assertEquals(DaysPhrase.Days(listOf(WEDNESDAY)), daysPhrase(setOf(WEDNESDAY)))
    }
}
