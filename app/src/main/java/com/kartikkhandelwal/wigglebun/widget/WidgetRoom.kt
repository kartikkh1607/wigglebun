package com.kartikkhandelwal.wigglebun.widget

import androidx.annotation.DrawableRes
import com.kartikkhandelwal.wigglebun.R
import com.kartikkhandelwal.wigglebun.ui.home.TimeOfDay
import com.kartikkhandelwal.wigglebun.ui.theme.RoomPalette

/**
 * The corner of Bun's room the widget shows (Home's room, CLAUDE.md §6.3), drawn from boxes and
 * shapes: wall, lower wall, floor, a window and the rug, no new art. As on Home, the walls and floor
 * keep the day colours and the window follows the time of day. With the pet asleep (outside work
 * hours, or the app locked) it is the locked Home's dusk room: a time of day redrawn at the end of
 * work would otherwise stay on the widget all night, because nothing redraws it until the next session.
 */
internal enum class WidgetRoom(
    val palette: RoomPalette,
    /** The small widget's background: the whole tile is the room. */
    @DrawableRes val small: Int,
    /** The medium widget's left tile, round on the widget's left corners only. */
    @DrawableRes val medium: Int,
) {
    MORNING(RoomPalette.Morning, R.drawable.widget_room_small, R.drawable.widget_room_medium),
    AFTERNOON(RoomPalette.Day, R.drawable.widget_room_small, R.drawable.widget_room_medium),
    EVENING(RoomPalette.Evening, R.drawable.widget_room_small, R.drawable.widget_room_medium),
    NIGHT(RoomPalette.Night, R.drawable.widget_room_small, R.drawable.widget_room_medium),
    ASLEEP(RoomPalette.Dusk, R.drawable.widget_room_small_dusk, R.drawable.widget_room_medium_dusk),
    ;

    companion object {
        fun of(timeOfDay: TimeOfDay, asleep: Boolean): WidgetRoom = if (asleep) {
            ASLEEP
        } else {
            when (timeOfDay) {
                TimeOfDay.Morning -> MORNING
                TimeOfDay.Afternoon -> AFTERNOON
                TimeOfDay.Evening -> EVENING
                TimeOfDay.Night -> NIGHT
            }
        }
    }
}
