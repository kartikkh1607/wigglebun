package com.kartikkhandelwal.wigglebun.widget

import android.app.Application
import android.content.Context
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kartikkhandelwal.wigglebun.R
import com.kartikkhandelwal.wigglebun.ui.home.TimeOfDay
import com.kartikkhandelwal.wigglebun.ui.theme.DoneGreen
import com.kartikkhandelwal.wigglebun.ui.theme.DoneGreenEdge
import com.kartikkhandelwal.wigglebun.ui.theme.FlameChip
import com.kartikkhandelwal.wigglebun.ui.theme.RewardChip
import com.kartikkhandelwal.wigglebun.ui.theme.RoomPalette
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The widget's room drawables can't read Compose colours, so res/values/colors.xml repeats them.
 * This keeps them the same as Home's room (RoomPalette) if either changes.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class WidgetRoomTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun color(id: Int) = context.getColor(id)

    @Test
    fun dayRoomMatchesHome() {
        assertEquals(RoomPalette.Day.wall.toArgb(), color(R.color.widget_room_wall))
        assertEquals(RoomPalette.Day.wallLower.toArgb(), color(R.color.widget_room_wall_lower))
        assertEquals(RoomPalette.Day.floor.toArgb(), color(R.color.widget_room_floor))
    }

    @Test
    fun duskRoomMatchesTheLockedHome() {
        assertEquals(RoomPalette.Dusk.wall.toArgb(), color(R.color.widget_room_dusk_wall))
        assertEquals(RoomPalette.Dusk.wallLower.toArgb(), color(R.color.widget_room_dusk_wall_lower))
        assertEquals(RoomPalette.Dusk.floor.toArgb(), color(R.color.widget_room_dusk_floor))
    }

    /** Home changes only its window with the time of day, so the awake rooms share the day walls. */
    @Test
    fun everyTimeOfDayKeepsTheDayWalls() {
        TimeOfDay.entries.forEach { time ->
            val palette = WidgetRoom.of(time, asleep = false).palette
            assertEquals(time.palette, palette)
            assertEquals(RoomPalette.Day.wall, palette.wall)
            assertEquals(RoomPalette.Day.floor, palette.floor)
            assertEquals(RoomPalette.Day.rug, palette.rug)
        }
    }

    @Test
    fun flameChipMatchesHome() {
        assertEquals(FlameChip.toArgb(), color(R.color.widget_flame_chip))
    }

    @Test
    fun doneAndSparksMatchTheApp() {
        assertEquals(DoneGreen.toArgb(), color(R.color.widget_done))
        assertEquals(DoneGreenEdge.toArgb(), color(R.color.widget_done_edge))
        assertEquals(RewardChip.toArgb(), color(R.color.widget_sparks_chip))
    }
}
