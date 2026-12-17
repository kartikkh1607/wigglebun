package com.kartikkhandelwal.wigglebun.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * The room behind the pet on Home (design/ui_v2/Main.dc.html). Home follows the time of day
 * ([Morning], [Day] in the afternoon, [Evening], [Night] with the lamp on); the locked Home's
 * [Dusk] is another palette of the same room.
 */
@Immutable
data class RoomPalette(
    val wall: Color,
    val wallLower: Color,
    val wallEdge: Color,
    val trim: Color,
    val skirtingShadow: Color,
    val floor: Color,
    val floorSeam: Color,
    val rug: Color,
    val rugEdge: Color,
    val rugStitch: Color,
    val rugShadow: Color,
    val clockFace: Color,
    val clockRim: Color,
    val clockRimShadow: Color,
    val clockHands: Color,
    val windowFrame: Color,
    val sky: Color,
    val cloud: Color,
    val hillNear: Color,
    val hillFar: Color,
    val treeTrunk: Color,
    val treeTop: Color,
    val sill: Color,
    val shelf: Color,
    val shelfShadow: Color,
    val books: List<Color>,
    val shelfPot: Color,
    val leafLight: Color,
    val leafMid: Color,
    val leafDark: Color,
    val deskTop: Color,
    val deskEdge: Color,
    val deskLeg: Color,
    val laptop: Color,
    val laptopScreen: Color,
    val laptopBase: Color,
    val glare: Color,
    val mug: Color,
    val steam: Color,
    val plantPot: Color,
    val plantPotRim: Color,
    /** A crescent in the window; null by day. */
    val moon: Color? = null,
    /** A low sun behind the hills (morning and evening); null otherwise. */
    val sun: WindowSun? = null,
    /** Small stars in the night window; null otherwise. */
    val stars: Color? = null,
    /** The wall lamp over the desk, drawn only when it is on (at night). */
    val lamp: LampColors? = null,
) {
    companion object {
        val Day = RoomPalette(
            wall = HomeWall,
            wallLower = HomeWallLower,
            wallEdge = HomeWallEdge,
            trim = Card,
            skirtingShadow = Color(0xFFE6D5BD),
            floor = HomeFloor,
            floorSeam = HomeFloorSeam,
            rug = Rug,
            rugEdge = RugEdge,
            rugStitch = Card,
            rugShadow = Color(0xFFB6D0EE),
            clockFace = Card,
            clockRim = BreakNeck,
            clockRimShadow = Color(0xFF5E9FE6),
            clockHands = Ink,
            windowFrame = Card,
            sky = Color(0xFFBFE3F8),
            cloud = Card,
            hillNear = Color(0xFFA8D8AE),
            hillFar = Color(0xFF8CC99C),
            treeTrunk = Color(0xFFB07A52),
            treeTop = Color(0xFF6FB585),
            sill = Color(0xFFF3EEE6),
            shelf = Color(0xFFE2B888),
            shelfShadow = Color(0xFFCF9F6B),
            books = listOf(BreakNeck, BreakWrist, BreakStand, BreakEyes),
            shelfPot = BreakWater,
            leafLight = Color(0xFF7CBF8E),
            leafMid = Color(0xFF6FB585),
            leafDark = Color(0xFF5DA373),
            deskTop = Color(0xFFECC797),
            deskEdge = Color(0xFFD2A26C),
            deskLeg = Color(0xFFD8AC77),
            laptop = Color(0xFFB4BACA),
            laptopScreen = Color(0xFFE8F1FA),
            laptopBase = Color(0xFFD3D7E1),
            glare = Card.copy(alpha = 0.5f),
            mug = BreakWrist,
            steam = Card,
            plantPot = Color(0xFFE58B62),
            plantPotRim = Color(0xFFCC7350),
        )

        /** Home before 11:00: a peach sunrise sky with the sun coming up behind the hills. */
        val Morning = Day.copy(
            sky = Color(0xFFFFE0C2),
            cloud = Color(0xFFFFF6EC),
            sun = WindowSun(Sun, x = 292f, y = 158f),
        )

        /** Home from 17:00: an orange sky, the sun going down, the hills and tree a little darker. */
        val Evening = Day.copy(
            sky = Color(0xFFF8B88E),
            cloud = Color(0xFFFCDCC4),
            hillNear = Color(0xFF94C39C),
            hillFar = Color(0xFF7CB08C),
            treeTop = Color(0xFF5E9E73),
            sun = WindowSun(Color(0xFFF07B4F), x = 344f, y = 164f),
        )

        /**
         * Home from 20:00 until 05:00: a night window with the moon and stars, the laptop screen
         * dimmed, and the wall lamp over the desk switched on. The walls stay as by day, so the
         * room still meets Home's floor and pills.
         */
        val Night = Day.copy(
            sky = Color(0xFF3F4B82),
            cloud = Color(0xFF3F4B82),
            hillNear = Color(0xFF52619A),
            hillFar = Color(0xFF48578D),
            treeTrunk = Color(0xFF3E4C7E),
            treeTop = Color(0xFF3E4C7E),
            laptopScreen = Color(0xFFC9D3E6),
            glare = Color.Transparent,
            moon = Color(0xFFFFF3C9),
            stars = Color(0xFFFFF3C9),
            lamp = LampColors(
                shade = Sun,
                shadeEdge = SunEdge,
                bracket = Color(0xFFB9A58A),
                bulb = Color(0xFFFFF3C9),
                glow = Color(0xFFFFE7A8).copy(alpha = 0.35f),
            ),
        )

        /**
         * The same room at dusk, for the locked Home (design/ui_v2/Locked.dc.html): muted walls,
         * a night window with a moon, the laptop closed for the day.
         */
        val Dusk = Day.copy(
            wall = Color(0xFFB9D3C2),
            wallLower = Color(0xFFA9C8B4),
            wallEdge = Color(0xFF9FBCA9),
            trim = Color(0xFFEEF2EE),
            skirtingShadow = Color(0xFFD6C8B2),
            floor = Color(0xFFE9DECD),
            floorSeam = Color(0xFFDED0BA),
            rug = Color(0xFFB7CDE6),
            rugEdge = Color(0xFF9DB9DB),
            rugStitch = Color(0xFFEEF2F8),
            rugShadow = Color(0xFF9DB9DB),
            windowFrame = Color(0xFFEEF2EE),
            sky = Color(0xFF7F8FC4),
            cloud = Color(0xFF7F8FC4),
            hillNear = Color(0xFF6E86AE),
            hillFar = Color(0xFF6880A8),
            treeTrunk = Color(0xFF5F78A3),
            treeTop = Color(0xFF5F78A3),
            sill = Color(0xFFE2E3DD),
            leafLight = Color(0xFF6EA67E),
            leafMid = Color(0xFF64997A),
            leafDark = Color(0xFF5A8D69),
            deskTop = Color(0xFFD9B88D),
            deskEdge = Color(0xFFBE9466),
            deskLeg = Color(0xFFC49C6E),
            laptop = Color(0xFFA9AFBD),
            laptopScreen = Color(0xFFBFC4CF),
            laptopBase = Color(0xFFBFC4CF),
            glare = Color.Transparent,
            steam = Color.Transparent,
            plantPot = Color(0xFFC97A57),
            plantPotRim = Color(0xFFB26746),
            moon = Color(0xFFFFF3C9),
        )
    }
}

/** The wall lamp's colours: shade, its darker rim, the bracket, the bulb and the warm glow around it. */
@Immutable
data class LampColors(
    val shade: Color,
    val shadeEdge: Color,
    val bracket: Color,
    val bulb: Color,
    val glow: Color,
)

/** The sun in the window, in artboard units: low on the left in the morning, on the right in the evening. */
@Immutable
data class WindowSun(val color: Color, val x: Float, val y: Float)
