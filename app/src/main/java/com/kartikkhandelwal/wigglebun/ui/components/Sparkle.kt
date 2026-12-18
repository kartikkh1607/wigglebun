package com.kartikkhandelwal.wigglebun.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.kartikkhandelwal.wigglebun.ui.theme.Card

/**
 * A four-point sparkle: arms [arm] long from [centre] with a waist of 0.3, white by default.
 * Shared by the break session's disc, the celebration and the paywall sky.
 */
internal fun DrawScope.drawSparkle(centre: Offset, arm: Float, color: Color = Card) {
    val waist = arm * 0.3f
    val path = Path().apply {
        moveTo(centre.x, centre.y - arm)
        lineTo(centre.x + waist, centre.y - waist)
        lineTo(centre.x + arm, centre.y)
        lineTo(centre.x + waist, centre.y + waist)
        lineTo(centre.x, centre.y + arm)
        lineTo(centre.x - waist, centre.y + waist)
        lineTo(centre.x - arm, centre.y)
        lineTo(centre.x - waist, centre.y - waist)
        close()
    }
    drawPath(path, color)
}
