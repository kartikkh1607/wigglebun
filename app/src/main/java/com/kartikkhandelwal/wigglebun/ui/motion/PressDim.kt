package com.kartikkhandelwal.wigglebun.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import kotlinx.coroutines.launch

/** How see-through a pressed row or link gets (iOS dims a pressed plain button instead of rippling). */
internal const val PRESSED_ALPHA = 0.55f

/**
 * The app's press feedback for plain rows, links, chips and switches (anything `clickable`,
 * `selectable` or `toggleable` that isn't a `ChunkySurface`): the content dims at once under the
 * finger and fades back when it lifts, like a plain iOS button, instead of Material's ripple.
 * [com.kartikkhandelwal.wigglebun.ui.theme.WigglebunTheme] provides it as `LocalIndication`, so
 * every such control gets it without asking. Chunky surfaces pass `indication = null` and press
 * down instead.
 *
 * Down uses [Motion.pressDown], up uses [Motion.quick]; with "Remove animations" both land at once.
 */
object PressDim : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = PressDimNode(interactionSource)

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = javaClass.hashCode()
}

private class PressDimNode(private val source: InteractionSource) : Modifier.Node(), DrawModifierNode {
    private val dim = Animatable(0f)
    private val paint = Paint()

    override fun onAttach() {
        coroutineScope.launch {
            var presses = 0
            source.interactions.collect { interaction ->
                presses = when (interaction) {
                    is PressInteraction.Press -> presses + 1
                    is PressInteraction.Release, is PressInteraction.Cancel -> (presses - 1).coerceAtLeast(0)
                    else -> return@collect
                }
                val pressed = presses > 0
                launch {
                    dim.animateTo(
                        targetValue = if (pressed) 1f else 0f,
                        animationSpec = if (pressed) Motion.pressDown() else Motion.quick(),
                    )
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val amount = dim.value
        if (amount <= 0f) {
            drawContent()
            return
        }
        paint.alpha = 1f - (1f - PRESSED_ALPHA) * amount.coerceIn(0f, 1f)
        drawContext.canvas.saveLayer(Rect(Offset.Zero, size), paint)
        drawContent()
        drawContext.canvas.restore()
    }
}
