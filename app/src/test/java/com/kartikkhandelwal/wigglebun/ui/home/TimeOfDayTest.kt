package com.kartikkhandelwal.wigglebun.ui.home

import com.kartikkhandelwal.wigglebun.ui.theme.RoomPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalTime

/** Home's room by the phone's clock (A10). */
class TimeOfDayTest {

    private fun at(hour: Int, minute: Int = 0) = TimeOfDay.of(LocalTime.of(hour, minute))

    @Test
    fun boundaries() {
        assertEquals(TimeOfDay.Night, at(4, 59))
        assertEquals(TimeOfDay.Morning, at(5))
        assertEquals(TimeOfDay.Morning, at(10, 59))
        assertEquals(TimeOfDay.Afternoon, at(11))
        assertEquals(TimeOfDay.Afternoon, at(16, 59))
        assertEquals(TimeOfDay.Evening, at(17))
        assertEquals(TimeOfDay.Evening, at(19, 59))
        assertEquals(TimeOfDay.Night, at(20))
        assertEquals(TimeOfDay.Night, at(0))
    }

    @Test
    fun theAfternoonIsTheDayRoomAndOnlyTheNightHasTheLampOn() {
        assertEquals(RoomPalette.Day, TimeOfDay.Afternoon.palette)
        TimeOfDay.entries.forEach { time ->
            if (time == TimeOfDay.Night) assertNotNull(time.palette.lamp) else assertNull(time.palette.lamp)
        }
    }

    /** Only the window and the lamp change: the walls and floor still meet Home's floor and pills. */
    @Test
    fun wallsAndFloorStayTheSame() {
        TimeOfDay.entries.forEach { time ->
            val p = time.palette
            assertEquals(RoomPalette.Day.wall, p.wall)
            assertEquals(RoomPalette.Day.wallLower, p.wallLower)
            assertEquals(RoomPalette.Day.floor, p.floor)
            assertEquals(RoomPalette.Day.rug, p.rug)
        }
    }
}
