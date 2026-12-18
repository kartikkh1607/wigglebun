package com.kartikkhandelwal.wigglebun.ui.components

import com.kartikkhandelwal.wigglebun.ui.motion.Motion
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.kartikkhandelwal.wigglebun.feedback.FeelSound
import com.kartikkhandelwal.wigglebun.feedback.LocalFeel
import com.kartikkhandelwal.wigglebun.ui.theme.LocalSurface
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Shared "chunky" look: a solid face with a darker, same-shaped edge offset below it.
 * When pressed, the face slides down by the edge height and covers the edge, and the whole
 * surface shrinks to [PRESSED_SCALE] ([Motion.pressDown]); on release it settles back without a
 * wobble ([Motion.snappy]). A press always shows for at least [MIN_PRESS_MILLIS], so a very quick
 * tap (or one in a scrolling screen, where the press is reported only as the finger lifts) is
 * still seen.
 */
@Composable
internal fun ChunkySurface(
    shape: Shape,
    faceColor: Color,
    edgeHeight: Dp,
    modifier: Modifier = Modifier,
    /** Defaults to the edge of the surface it sits on ([LocalSurface]). */
    edgeColor: Color = LocalSurface.current.edge,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    /** What TalkBack says after "Double tap to"; null uses the default ("activate"). */
    onClickLabel: String? = null,
    enabled: Boolean = true,
    role: Role = Role.Button,
    interactionSource: MutableInteractionSource? = null,
    /** Played with the click's haptic tick; null (the default) is silent. Only primary CTAs set it. */
    sound: FeelSound? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    // Each press keeps the surface down for at least MIN_PRESS_MILLIS, even if the finger lifts sooner.
    var minHold by remember { mutableStateOf(false) }
    val holdScope = rememberCoroutineScope()
    LaunchedEffect(source) {
        var holdJob: Job? = null
        source.interactions.collect { interaction ->
            if (interaction is PressInteraction.Press) {
                holdJob?.cancel()
                minHold = true
                holdJob = holdScope.launch {
                    delay(MIN_PRESS_MILLIS)
                    minHold = false
                }
            }
        }
    }
    val pressedDown = (pressed || minHold) && enabled && onClick != null
    val press by animateFloatAsState(
        targetValue = if (pressedDown) 1f else 0f,
        animationSpec = if (pressedDown) Motion.pressDown() else Motion.snappy(),
        label = "chunkyPress",
    )

    val feel = LocalFeel.current
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = source,
            indication = null, // the press-down motion is the feedback
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            // A disabled surface never delivers a click, so it never ticks.
            onClick = {
                feel.tick(sound)
                onClick()
            },
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            // The whole surface (edge and face) shrinks a little under the finger; no layout change.
            .graphicsLayer {
                val scale = 1f - (1f - PRESSED_SCALE) * press
                scaleX = scale
                scaleY = scale
            }
            // Reserve room for the edge so it never overlaps neighbours.
            .padding(bottom = edgeHeight)
            .drawBehind {
                // The edge stays put; when pressed, the face slides down over it.
                val outline = shape.createOutline(size, layoutDirection, this)
                translate(top = edgeHeight.toPx()) {
                    drawOutline(outline, edgeColor)
                }
            }
            .graphicsLayer { translationY = edgeHeight.toPx() * press }
            .clip(shape)
            .background(faceColor)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .then(clickModifier),
        contentAlignment = contentAlignment,
        propagateMinConstraints = true,
        content = content,
    )
}

/** How far a pressed chunky surface shrinks (iOS-style press-down). */
internal const val PRESSED_SCALE = 0.97f

/** The shortest a press shows, so a quick tap is still seen going down. */
internal const val MIN_PRESS_MILLIS = 90L
