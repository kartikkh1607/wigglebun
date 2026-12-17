package com.kartikkhandelwal.wigglebun.ui.home

import com.kartikkhandelwal.wigglebun.ui.theme.RoomPalette
import java.time.LocalTime

/**
 * The time of day Home's room shows, by the phone's clock (not the work hours: a night shift
 * still sees a night window). Morning 05:00–11:00, afternoon 11:00–17:00, evening 17:00–20:00,
 * night 20:00–05:00.
 */
enum class TimeOfDay(val palette: RoomPalette) {
    Morning(RoomPalette.Morning),
    Afternoon(RoomPalette.Day),
    Evening(RoomPalette.Evening),
    Night(RoomPalette.Night),
    ;

    companion object {
        private const val MORNING_FROM = 5
        private const val AFTERNOON_FROM = 11
        private const val EVENING_FROM = 17
        private const val NIGHT_FROM = 20

        fun of(time: LocalTime): TimeOfDay = when (time.hour) {
            in MORNING_FROM until AFTERNOON_FROM -> Morning
            in AFTERNOON_FROM until EVENING_FROM -> Afternoon
            in EVENING_FROM until NIGHT_FROM -> Evening
            else -> Night
        }
    }
}
