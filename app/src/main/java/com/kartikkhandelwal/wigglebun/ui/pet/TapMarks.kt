package com.kartikkhandelwal.wigglebun.ui.pet

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.kartikkhandelwal.wigglebun.domain.model.Mood
import com.kartikkhandelwal.wigglebun.ui.components.drawSparkle
import com.kartikkhandelwal.wigglebun.ui.motion.animationsEnabled
import com.kartikkhandelwal.wigglebun.ui.theme.Dimens
import com.kartikkhandelwal.wigglebun.ui.theme.Fredoka
import com.kartikkhandelwal.wigglebun.ui.theme.HomeWall
import com.kartikkhandelwal.wigglebun.ui.theme.TapHeart
import com.kartikkhandelwal.wigglebun.ui.theme.TapSparkle
import com.kartikkhandelwal.wigglebun.ui.theme.WigglebunTheme
import kotlin.math.sin

/** How long a tap's marks take, from the first popping in to the last fading out. */
internal const val TAP_MARKS_MILLIS = 1_400

/**
 * One mark: where it starts and where it drifts to (fractions of the pet's box, which is the
 * pet's viewBox, so the head top is near y 0.17), when it starts and how long it lives
 * (fractions of [TAP_MARKS_MILLIS]), its size (fraction of the box width) and a tilt.
 */
private class Particle(
    val fromX: Float,
    val fromY: Float,
    val toX: Float,
    val toY: Float,
    val start: Float,
    val life: Float,
    val size: Float,
    val tiltDeg: Float = 0f,
)

// They stay beside the head and below the bubble's body, so nothing floats through the words.
private val Hearts = listOf(
    Particle(0.20f, 0.36f, 0.10f, 0.14f, start = 0.00f, life = 0.75f, size = 0.10f, tiltDeg = -12f),
    Particle(0.80f, 0.34f, 0.90f, 0.12f, start = 0.12f, life = 0.75f, size = 0.09f, tiltDeg = 12f),
    Particle(0.74f, 0.50f, 0.86f, 0.30f, start = 0.28f, life = 0.70f, size = 0.06f, tiltDeg = 18f),
)
private val HeartBurst = Hearts + listOf(
    Particle(0.26f, 0.52f, 0.06f, 0.34f, start = 0.08f, life = 0.70f, size = 0.07f, tiltDeg = -20f),
    Particle(0.84f, 0.42f, 0.98f, 0.22f, start = 0.20f, life = 0.70f, size = 0.08f, tiltDeg = 22f),
    Particle(0.16f, 0.26f, 0.04f, 0.06f, start = 0.30f, life = 0.68f, size = 0.07f, tiltDeg = -8f),
)
private val Sparkles = listOf(
    Particle(0.14f, 0.30f, 0.12f, 0.26f, start = 0.00f, life = 0.55f, size = 0.07f),
    Particle(0.86f, 0.22f, 0.88f, 0.18f, start = 0.15f, life = 0.55f, size = 0.08f),
    Particle(0.82f, 0.48f, 0.84f, 0.44f, start = 0.32f, life = 0.55f, size = 0.05f),
    Particle(0.20f, 0.50f, 0.18f, 0.46f, start = 0.42f, life = 0.55f, size = 0.05f),
)

// The loop's own z's drift up on the right, so a tap's go up on the left.
private val Zs = listOf(
    Particle(0.30f, 0.34f, 0.20f, 0.20f, start = 0.00f, life = 0.70f, size = 0.08f, tiltDeg = -8f),
    Particle(0.24f, 0.26f, 0.12f, 0.10f, start = 0.20f, life = 0.70f, size = 0.11f, tiltDeg = -12f),
    Particle(0.18f, 0.18f, 0.06f, 0.02f, start = 0.40f, life = 0.60f, size = 0.14f, tiltDeg = -16f),
)

/**
 * Hearts, sparkles or z's that pop up beside the pet's head and drift away after a tap (Home).
 * Draw it over the pet, in a box the pet's size: marks may go a little past its edges. Each
 * increase of [key] plays [mark] once; the starting value plays nothing. Draw-phase only, so no
 * recomposition per frame. It always lays out (an empty Canvas between taps). Nothing shows with "Remove animations" or in previews and tests that
 * don't set [progress].
 *
 * @param progress a still frame this far through (0..1) for screenshots, instead of playing.
 */
@Composable
fun TapMarks(
    key: Int,
    mark: TapMark,
    modifier: Modifier = Modifier,
    zColor: Color = TapSparkle,
    progress: Float? = null,
) {
    val animate = animationsEnabled()
    val time = remember { Animatable(1f) }
    val textMeasurer = rememberTextMeasurer()
    val z = remember(textMeasurer, zColor) {
        // Density(1): sizes in px of a 100-unit box, scaled when drawn.
        textMeasurer.measure(
            text = "z",
            style = TextStyle(color = zColor, fontFamily = Fredoka, fontWeight = FontWeight.SemiBold, fontSize = 100.sp),
            density = Density(1f),
        )
    }
    val startKey = remember { key }
    LaunchedEffect(key) {
        if (key == startKey || !animate) return@LaunchedEffect
        time.snapTo(0f)
        time.animateTo(1f, tween(TAP_MARKS_MILLIS, easing = LinearEasing))
    }
    // Always there (drawing nothing when idle), so a parent Layout always gets the same children.
    Canvas(modifier) {
        if (mark == TapMark.None || (progress == null && !animate)) return@Canvas
        val p = progress ?: time.value
        if (p >= 1f) return@Canvas
        val particles = when (mark) {
            TapMark.Hearts -> Hearts
            TapMark.HeartBurst -> HeartBurst
            TapMark.Sparkles -> Sparkles
            TapMark.Zs -> Zs
            TapMark.None -> emptyList()
        }
        particles.forEach { particle ->
            val t = (p - particle.start) / particle.life
            if (t <= 0f || t >= 1f) return@forEach
            // Eased drift; pops in with a little overshoot, fades out over the last 40%.
            val drift = 1f - (1f - t) * (1f - t)
            val centre = Offset(
                size.width * (particle.fromX + (particle.toX - particle.fromX) * drift),
                size.height * (particle.fromY + (particle.toY - particle.fromY) * drift),
            )
            val pop = if (t < 0.25f) popIn(t / 0.25f) else 1f
            val alpha = if (t > 0.6f) 1f - (t - 0.6f) / 0.4f else 1f
            val side = size.width * particle.size
            when (mark) {
                TapMark.Hearts, TapMark.HeartBurst -> {
                    // A gentle side-to-side sway as it rises.
                    val sway = particle.tiltDeg + 8f * sin(t * 2f * Math.PI.toFloat())
                    drawHeart(centre, side * pop, sway, TapHeart.copy(alpha = alpha))
                }
                TapMark.Sparkles -> {
                    // A twinkle: grows in, then shrinks away instead of fading.
                    val twinkle = if (t < 0.5f) popIn(t / 0.5f) else 1f - (t - 0.5f) / 0.5f
                    rotate(45f * t, centre) { drawSparkle(centre, side * twinkle, TapSparkle) }
                }
                TapMark.Zs -> {
                    val s = side * pop / z.size.height * 1.4f
                    rotate(particle.tiltDeg, centre) {
                        translate(centre.x, centre.y) {
                            scale(s, s, pivot = Offset.Zero) {
                                drawText(z, alpha = alpha, topLeft = Offset(-z.size.width / 2f, -z.size.height / 2f))
                            }
                        }
                    }
                }
                TapMark.None -> Unit
            }
        }
    }
}

/** 0 → 1.15 → 1 over [t] 0..1. */
private fun popIn(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return if (x < 0.7f) 1.15f * (x / 0.7f) else 1.15f - 0.15f * ((x - 0.7f) / 0.3f)
}

/** A heart [side] wide, centred on [centre], tilted [tiltDeg]. */
private fun DrawScope.drawHeart(centre: Offset, side: Float, tiltDeg: Float, color: Color) {
    if (side <= 0f) return
    val h = side * 0.9f
    val path = Path().apply {
        moveTo(0f, h * 0.45f)
        cubicTo(-side * 0.62f, h * 0.02f, -side * 0.42f, -h * 0.58f, 0f, -h * 0.22f)
        cubicTo(side * 0.42f, -h * 0.58f, side * 0.62f, h * 0.02f, 0f, h * 0.45f)
        close()
    }
    rotate(tiltDeg, centre) {
        translate(centre.x, centre.y) { drawPath(path, color) }
    }
}

/**
 * Each mark a tap can show, at the moment the most of it is up, on the mood it comes with: hearts
 * and a tickle's burst on a happy pet, sparkles on a stiff one stretching, z's on a sleeping one.
 */
@Preview(name = "Tap marks", widthDp = 420)
@Composable
internal fun PetTapMarksPreview(spec: PetSpec = PetSpecs.Bun) {
    val frames = listOf(
        Mood.HAPPY to TapMark.Hearts,
        Mood.HAPPY to TapMark.HeartBurst,
        Mood.STIFF to TapMark.Sparkles,
        Mood.SLEEPING to TapMark.Zs,
    )
    WigglebunTheme {
        FlowRow(
            modifier = Modifier.background(HomeWall).padding(Dimens.ScreenPadding),
            horizontalArrangement = Arrangement.spacedBy(Dimens.ListGap),
            verticalArrangement = Arrangement.spacedBy(Dimens.ListGap),
            maxItemsInEachRow = 2,
        ) {
            frames.forEach { (mood, mark) ->
                Box(Modifier.padding(horizontal = 16.dp)) {
                    val size = Modifier.size(150.dp, 157.5.dp)
                    PetView(energy = mood.previewEnergy(), mood = mood, spec = spec, animated = false, modifier = size)
                    TapMarks(key = 0, mark = mark, zColor = spec.sleepZColor, progress = 0.45f, modifier = size)
                }
            }
        }
    }
}
