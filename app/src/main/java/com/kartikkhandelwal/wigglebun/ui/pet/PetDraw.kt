package com.kartikkhandelwal.wigglebun.ui.pet

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import com.kartikkhandelwal.wigglebun.domain.model.AccessoryId
import com.kartikkhandelwal.wigglebun.domain.model.AccessorySlot
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** viewBox units over which feet/arms blend grey ↔ body colour as fillTop passes them. */
private const val COLOR_BLEND_BAND = 6f

/** Sleeping z's drift up and fade on this loop; sweat drips on its own. */
private const val Z_LOOP_SEC = 2.4f
private const val SWEAT_LOOP_SEC = 1.8f
private const val CONFETTI_POP_SEC = 0.45f
/** Ember's flicker: how far the core stretches and sways while idle, and how big it flares when celebrating. */
private const val FLICKER_STRETCH = 0.08f
private const val TWO_PI_F = (2 * PI).toFloat()
private const val FLICKER_WIDEN = 0.05f
private const val FLICKER_SWAY_DEG = 3f
private const val FLARE_SCALE = 1.3f
private const val FLARE_SEC = 2.4f
/** Comet's tail swishes this often while idle; its sparkles pop in this far apart and are gone by [SPARKLE_END_SEC]. */
private const val TAIL_SWISH_HZ = 0.6f
private const val SPARKLE_STAGGER_SEC = 0.2f
private const val SPARKLE_END_SEC = 2.6f
private const val FLARE_UP_SEC = 0.3f
private const val FLARE_DOWN_SEC = 0.8f

/** Each steam wisp rises this far (viewBox units) and fades over one loop; the wisps take turns. */
private const val STEAM_LOOP_SEC = 2.4f
private const val STEAM_RISE = 10f
private const val FAINT_STEAM_ALPHA = 0.5f
/** A celebration's puffs pop out, then float up and fade before CELEBRATE's 3 s are up. */
private const val PUFF_POP_SEC = 0.4f
private const val PUFF_FADE_FROM_SEC = 1.6f
private const val PUFF_FADE_SEC = 0.8f
private const val PUFF_RISE_PER_SEC = 8f

/** A celebration's spin turns about this point, this far above the ground (viewBox units): about the body's middle. */
private const val SPIN_PIVOT_HEIGHT = 72f

/**
 * Draws one frame of the pet, layer by layer in SVG order (feet, arms, silhouette fill,
 * ears_inner, eyes, cheeks, mouth, extras). Everything is drawn in viewBox units after one
 * fit-to-size transform. No allocations: only inline transforms, value-class geometry and
 * the pre-built paths in [geometry].
 *
 * @param still draw the exact pose of design/pet_moods/bun_<mood>.svg (no idle motion).
 * @param pose break-session pose: its arm / eye / feet layers replace the mood's. Its transform
 *   comes in as [poseRotation], [poseScaleX], [poseScaleY], [poseLift] (spring-animated by the
 *   caller); with no pose they are 0, 1, 1, 0 and the drawing is exactly the mood's.
 */
internal fun DrawScope.drawPet(
    geometry: PetGeometry,
    spec: PetSpec,
    mood: MoodSpec,
    energy: Float,
    leanDeg: Float,
    motion: PetMotion,
    still: Boolean,
    sleepZSide: SleepZSide,
    pose: PoseSpec? = null,
    poseRotation: Float = 0f,
    poseScaleX: Float = 1f,
    poseScaleY: Float = 1f,
    poseLift: Float = 0f,
    accessories: List<AccessoryId> = emptyList(),
) {
    val scale = min(size.width / spec.viewBoxWidth, size.height / spec.viewBoxHeight)
    val left = (size.width - spec.viewBoxWidth * scale) / 2f
    val top = (size.height - spec.viewBoxHeight * scale) / 2f
    val fillTop = spec.fillTop(energy)

    withTransform({
        translate(left, top)
        scale(scale, scale, Offset.Zero)
    }) {
        if (mood.confetti) drawConfetti(motion, still)

        withTransform({
            translate(0f, motion.jumpY)
            // A celebration's spin turns the whole pet about its middle, feet included (it is in the air).
            if (motion.spinDeg != 0f) rotate(motion.spinDeg, Offset(spec.pivot.x, spec.groundY - SPIN_PIVOT_HEIGHT))
            scale(motion.jumpScaleX, motion.jumpScaleY, Offset(spec.pivot.x, spec.groundY))
        }) {
            // Feet stay planted: they don't lean, breathe or take the pose transform (CLAUDE.md §7).
            val feet = pose?.feet ?: FeetPose.Standing
            drawPath(geometry.feet[feet.ordinal], partColor(spec, spec.feetColoredAbove, fillTop))

            val breath = motion.breath
            withTransform({
                // Mood lean tips the whole body over the feet; a pose rotation (neck stretch)
                // turns only the upper body about the lower torso, as in neck_stretch_frames.svg.
                rotate(leanDeg + motion.rubDeg + motion.swayDeg, spec.pivot)
                // Skipped at 0: an identity rotate about another pivot still shifts anti-aliasing.
                if (poseRotation != 0f) rotate(poseRotation, spec.torsoPivot)
                translate(0f, poseLift - motion.bobAmplitude * breath)
                scale(poseScaleX, poseScaleY * (1f + motion.breathAmplitude * breath + motion.momentStretch), spec.pivot)
            }) {
                drawBody(geometry, spec, mood, pose, energy, fillTop, motion, still, accessories)
            }
        }

        if (mood.sleepZ) drawSleepZs(geometry, spec, sleepZSide, motion, still)
    }
}

private fun DrawScope.drawBody(
    geometry: PetGeometry,
    spec: PetSpec,
    mood: MoodSpec,
    pose: PoseSpec?,
    energy: Float,
    fillTop: Float,
    motion: PetMotion,
    still: Boolean,
    accessories: List<AccessoryId>,
) {
    // A comet's tail streams from behind the body (Comet).
    val tail = spec.tail
    val tailPath = geometry.tail
    if (tail != null && tailPath != null) drawTail(tail, tailPath, mood.extra, fillTop, motion, still)
    // Leaves grow behind the head (Sprig): drawn first, so the body covers their stems.
    val leaves = spec.leaves
    if (leaves != null) drawLeaves(geometry, leaves, energy)
    // A celebration's wave and a greeting's stretch set the arms; a pose's own arms win.
    val armPose = pose?.arms ?: motion.waveArms ?: if (motion.greetArmsUp) ArmPose.Up else mood.arms
    val arms = geometry.arms[armPose.ordinal]
    // Rolled-back arms sit behind the body in the darker edge colour (more_stretch_frames.svg).
    val armColor = if (armPose == ArmPose.RollBack) spec.bodyEdgeColor else partColor(spec, spec.armsColoredAbove, fillTop)
    val armsInFront = pose?.armsInFront == true
    // A back rub moves the arms with the wiggle (0 otherwise).
    val armsDx = motion.armsDx
    val armsDy = motion.armsDy
    if (!armsInFront) translate(armsDx, armsDy) { drawPath(arms, armColor) }
    // An ear twitch draws the pet with that ear flicked.
    val twitch = motion.earTwitch && pose == null
    val silhouette = if (twitch) geometry.silhouetteTwitch ?: geometry.silhouette else geometry.silhouette

    // Energy fill: grey silhouette, body colour from fillTop down, darker edge line at fillTop.
    // The fill rects are drawn SrcAtop inside a layer holding only the silhouette, instead of
    // clipping: a rotated clip is not anti-aliased, which made the fill line jagged when leaning.
    drawIntoCanvas { canvas -> canvas.saveLayer(geometry.viewBox, geometry.layerPaint) }
    drawPath(silhouette, spec.drainedColor)
    drawRect(
        color = spec.bodyColor,
        topLeft = Offset(0f, fillTop),
        size = Size(spec.viewBoxWidth, spec.viewBoxHeight - fillTop),
        blendMode = BlendMode.SrcAtop,
    )
    if (energy < 1f) {
        drawRect(
            color = spec.bodyEdgeColor,
            topLeft = Offset(0f, fillTop),
            size = Size(spec.viewBoxWidth, spec.fillEdgeThickness),
            blendMode = BlendMode.SrcAtop,
        )
    }
    val crust = spec.crust
    val crustStroke = geometry.crustStroke
    if (crust != null && crustStroke != null) drawCrust(geometry, crust, crustStroke, fillTop)
    drawIntoCanvas { canvas -> canvas.restore() }
    val flame = spec.flame
    val core = geometry.flameCore
    if (flame != null && core != null) drawFlameCore(flame, core, mood.extra, fillTop, motion, still)
    // A celebrating comet twinkles (Comet).
    val sparkle = geometry.sparkle
    if (tail != null && sparkle != null && mood.extra == ExtraLevel.Burst) drawSparkles(tail, sparkle, motion, still)
    // Steam rises from the rim (Chai); a hat covers the rim, so none then.
    val steam = spec.steam
    if (steam != null && accessories.none { it.slot == AccessorySlot.HEAD }) drawSteam(geometry, steam, mood.extra, motion, still)
    // Accessories keep their colour (they don't drain); a scarf sits on the body, under the face.
    drawAccessories(spec, accessories, AccessorySlot.NECK)
    if (energy < 1f && accessories.any { it.slot == AccessorySlot.NECK }) drawFillEdgeOverNeck(geometry, spec, fillTop)
    // Hands on the lap (sit pose) are drawn over the body.
    if (armsInFront) translate(armsDx, armsDy) { drawPath(arms, armColor) }

    drawPath(if (twitch) geometry.earsInnerTwitch ?: geometry.earsInner else geometry.earsInner, spec.earInnerColor)

    // Idle actions change the eyes: closed through a yawn, squeezed through a back rub. A pose's own eyes win.
    val eyes = pose?.eyes ?: when {
        motion.happyEyes -> EyeShape.Happy
        motion.yawn > YAWN_EYES_CLOSED -> EyeShape.Closed
        motion.squeeze -> EyeShape.Squeeze
        else -> mood.eyes
    }
    val eyeLine = geometry.eyeLines[eyes.ordinal]
    // Looking aside or at something on screen moves only the eyes.
    translate(motion.eyeDx, motion.eyeDy) {
        if (eyeLine == null) {
            scale(1f, 1f - 0.9f * motion.blink, Offset(spec.pivot.x, spec.eyeLeft.y)) {
                drawPath(geometry.eyeDots, spec.featureColor)
            }
        } else {
            drawPath(eyeLine, spec.featureColor, style = geometry.eyeStroke)
        }
    }

    drawPath(geometry.cheeks, spec.cheekColor)
    // Glasses go under the mouth: Pip's beak sits right below the bridge and must show whole.
    drawAccessories(spec, accessories, AccessorySlot.FACE)

    val yawning = motion.yawn > 0f && pose == null
    val beak = spec.beak
    if (yawning && beak == null) {
        // The yawn's O grows from nothing to its full size and back.
        scale(motion.yawn, motion.yawn, geometry.yawnMouthCentre) { drawPath(geometry.yawnMouth, spec.featureColor) }
    } else {
        // A yawning beak opens wide while the yawn is at its widest.
        val shape = if (yawning && motion.yawn > YAWN_EYES_CLOSED) MouthShape.Open else mood.mouth
        val mouth = geometry.mouths[shape.ordinal]
        if (beak != null) {
            drawPath(mouth, beak.color) // a beak is filled only, as in pip_<mood>.svg
        } else {
            if (shape.filled) drawPath(mouth, spec.featureColor)
            drawPath(mouth, spec.featureColor, style = geometry.mouthStroke)
        }
    }
    drawAccessories(spec, accessories, AccessorySlot.HEAD)

    if (mood.sweat) {
        var dy = 0f
        var alpha = 1f
        if (!still) {
            val t = (motion.loopSec % SWEAT_LOOP_SEC) / SWEAT_LOOP_SEC
            dy = 6f * t
            alpha = if (t < 0.15f) t / 0.15f else 1f - ((t - 0.15f) / 0.85f).let { it * it }
        }
        translate(0f, dy) { drawPath(geometry.sweatDrop, spec.sweatColor, alpha = alpha) }
    }
}

/** Comet's tail: swishes about its root while idle (half when tired, still when stiff or asleep). */
private fun DrawScope.drawTail(tail: TailSpec, path: Path, level: ExtraLevel, fillTop: Float, motion: PetMotion, still: Boolean) {
    val color = if (fillTop < tail.coloredAbove) tail.color else tail.drainedColor
    val strength = when (level) {
        ExtraLevel.None -> 0f
        ExtraLevel.Faint -> 0.5f
        ExtraLevel.Lively, ExtraLevel.Burst -> 1f
    }
    val swish = if (still) 0f else strength * tail.swishDeg * sin(TWO_PI_F * TAIL_SWISH_HZ * motion.loopSec)
    rotate(swish, tail.pivot) { drawPath(path, color) }
}

/**
 * Comet's celebration sparkles: each pops in on its own beat, twinkles and fades before the 3 s
 * are up. Still frames show them all.
 */
private fun DrawScope.drawSparkles(tail: TailSpec, sparkle: Path, motion: PetMotion, still: Boolean) {
    val c = motion.celebrateSec
    if (!still && (c < 0f || c >= SPARKLE_END_SEC)) return
    tail.sparkles.forEachIndexed { i, s ->
        var size = s.scale
        var alpha = 1f
        if (!still) {
            val t = ((c - i * SPARKLE_STAGGER_SEC) / (SPARKLE_END_SEC - i * SPARKLE_STAGGER_SEC)).coerceIn(0f, 1f)
            if (t <= 0f) return@forEachIndexed
            size = s.scale * sin(PI.toFloat() * t) * (0.8f + 0.2f * sin(TWO_PI_F * 3f * c))
            alpha = sin(PI.toFloat() * t)
        }
        withTransform({
            translate(s.x, s.y)
            scale(size, size, Offset.Zero)
        }) { drawPath(sparkle, tail.sparkleColor, alpha = alpha) }
    }
}

/**
 * Sprig's leaves at [energy]: green at full energy, blending to grey and wilting down and out as
 * it drops (the energy tween makes them perk up again after a break).
 */
private fun DrawScope.drawLeaves(geometry: PetGeometry, leaves: LeavesSpec, energy: Float) {
    val e = energy.coerceIn(0f, 1f)
    val color = lerp(leaves.drainedColor, leaves.color, e)
    geometry.leaves.forEachIndexed { i, leaf ->
        val cx = leaves.leaves[i].cx
        val side = when {
            cx < leaves.base.x -> -1f
            cx > leaves.base.x -> 1f
            else -> 0.5f
        }
        rotate((1f - e) * leaves.wiltDeg * side, leaves.base) { drawPath(leaf, color) }
    }
}

/**
 * Ember's flame core: in its colour while the fill reaches it, pale when drained. While idle it
 * flickers (stretching, widening and swaying about its base; half as much when tired, still when
 * stiff or asleep); when celebrating it flares up and settles. Still frames show the rest pose,
 * flared for a celebration.
 */
private fun DrawScope.drawFlameCore(flame: FlameSpec, core: Path, level: ExtraLevel, fillTop: Float, motion: PetMotion, still: Boolean) {
    val color = if (fillTop < flame.coloredAbove) flame.color else flame.drainedColor
    var scaleX = 1f
    var scaleY = 1f
    var sway = 0f
    when (level) {
        ExtraLevel.None -> Unit
        ExtraLevel.Faint, ExtraLevel.Lively -> if (!still) {
            val k = if (level == ExtraLevel.Faint) 0.5f else 1f
            val t = motion.loopSec
            scaleY = 1f + k * FLICKER_STRETCH * (0.7f * sin(TWO_PI_F * 2.3f * t + 1f) + 0.3f * sin(TWO_PI_F * 5.1f * t))
            scaleX = 1f + k * FLICKER_WIDEN * sin(TWO_PI_F * 1.7f * t)
            sway = k * FLICKER_SWAY_DEG * sin(TWO_PI_F * 1.3f * t)
        }
        ExtraLevel.Burst -> {
            val c = motion.celebrateSec
            val flare = when {
                still -> 1f
                c < 0f || c >= FLARE_SEC -> 0f
                // Up in 0.3 s, held, then back down over the last 0.8 s.
                else -> min(1f, c / FLARE_UP_SEC) * (1f - ((c - (FLARE_SEC - FLARE_DOWN_SEC)) / FLARE_DOWN_SEC).coerceIn(0f, 1f))
            }
            scaleX = 1f + (FLARE_SCALE - 1f) * flare
            scaleY = scaleX
        }
    }
    withTransform({
        if (sway != 0f) rotate(sway, flame.base)
        if (scaleX != 1f || scaleY != 1f) scale(scaleX, scaleY, flame.base)
    }) {
        drawPath(core, color)
    }
}

/**
 * Chai's steam for [level]: wisps that rise and fade one after another (fainter when tired), or a
 * celebration's puffs that pop out, float up and fade. Still frames show the wisps or puffs at rest.
 */
private fun DrawScope.drawSteam(geometry: PetGeometry, steam: SteamSpec, level: ExtraLevel, motion: PetMotion, still: Boolean) {
    when (level) {
        ExtraLevel.None -> Unit
        ExtraLevel.Faint, ExtraLevel.Lively -> {
            val stroke = geometry.steamStroke ?: return
            val strength = if (level == ExtraLevel.Faint) FAINT_STEAM_ALPHA else 1f
            geometry.steamWisps.forEachIndexed { i, wisp ->
                var dy = 0f
                var alpha = 1f
                if (!still) {
                    val t = ((motion.loopSec / STEAM_LOOP_SEC) + i.toFloat() / geometry.steamWisps.size) % 1f
                    dy = -STEAM_RISE * (t - 0.5f)
                    alpha = sin(PI.toFloat() * t)
                }
                translate(0f, dy) { drawPath(wisp, steam.color, alpha = alpha * strength, style = stroke) }
            }
        }
        ExtraLevel.Burst -> {
            val c = motion.celebrateSec
            if (!still && (c < 0f || c >= PUFF_FADE_FROM_SEC + PUFF_FADE_SEC)) return
            val pop = if (still) 1f else (c / PUFF_POP_SEC).coerceIn(0f, 1f)
            val rise = if (still) 0f else -PUFF_RISE_PER_SEC * c
            val alpha = if (still) 1f else 1f - ((c - PUFF_FADE_FROM_SEC) / PUFF_FADE_SEC).coerceIn(0f, 1f)
            steam.puffs.forEach { puff ->
                drawOval(
                    steam.color,
                    topLeft = Offset(puff.cx - puff.rx * pop, puff.cy - puff.ry * pop + rise),
                    size = Size(2 * puff.rx * pop, 2 * puff.ry * pop),
                    alpha = alpha,
                )
            }
        }
    }
}

/**
 * Toast's crust, inside the silhouette layer: a nested layer holding the silhouette stroked
 * [CrustSpec.width] wide, drained colour first, then the crust colour from [fillTop] down (SrcAtop,
 * so only on the stroke). The layer is composited SrcAtop, so only the inner half of the stroke
 * lands, anti-aliased like the body fill, with no rotated clip.
 *
 * This is a second offscreen layer every frame, kept to the silhouette's bounds; check the frame
 * time on a mid-range phone (CLAUDE.md §7: < 16 ms).
 */
private fun DrawScope.drawCrust(geometry: PetGeometry, crust: CrustSpec, stroke: Stroke, fillTop: Float) {
    drawIntoCanvas { canvas -> canvas.saveLayer(geometry.silhouetteBounds, geometry.crustLayerPaint) }
    drawPath(geometry.silhouette, crust.drainedColor, style = stroke)
    drawRect(
        color = crust.color,
        topLeft = Offset(0f, fillTop),
        size = Size(geometry.viewBox.width, geometry.viewBox.height - fillTop),
        blendMode = BlendMode.SrcAtop,
    )
    drawIntoCanvas { canvas -> canvas.restore() }
}

/**
 * A pet that isn't adopted yet (Collection grid): feet, side arms and silhouette in one flat
 * [color], no face. A crust stays visible in its drained colour so the shape still reads.
 */
internal fun DrawScope.drawLockedPet(geometry: PetGeometry, spec: PetSpec, color: Color) {
    val scale = min(size.width / spec.viewBoxWidth, size.height / spec.viewBoxHeight)
    val left = (size.width - spec.viewBoxWidth * scale) / 2f
    val top = (size.height - spec.viewBoxHeight * scale) / 2f
    withTransform({
        translate(left, top)
        scale(scale, scale, Offset.Zero)
    }) {
        drawPath(geometry.feet[FeetPose.Standing.ordinal], color)
        drawPath(geometry.arms[ArmPose.Side.ordinal], color)
        drawPath(geometry.silhouette, color)
        val crust = spec.crust
        val stroke = geometry.crustStroke
        if (crust != null && stroke != null) {
            drawIntoCanvas { canvas -> canvas.saveLayer(geometry.silhouetteBounds, geometry.layerPaint) }
            drawPath(geometry.silhouette, color)
            drawPath(geometry.silhouette, crust.drainedColor, style = stroke, blendMode = BlendMode.SrcAtop)
            drawIntoCanvas { canvas -> canvas.restore() }
        }
    }
}

private fun DrawScope.drawSleepZs(geometry: PetGeometry, spec: PetSpec, side: SleepZSide, motion: PetMotion, still: Boolean) {
    val large = geometry.sleepZLarge
    val small = geometry.sleepZSmall
    val step = spec.sleepZStep
    when (side) {
        SleepZSide.RIGHT -> {
            // Positions from <pet>_sleep.svg: big z at the anchor, small z up and to the right.
            val x = spec.sleepZAnchor.x
            val y = spec.sleepZAnchor.y
            drawSleepZ(large, x, y, driftX = 1f, motion, still, loopOffsetSec = 0f)
            drawSleepZ(small, x + step.x, y + step.y, driftX = 1f, motion, still, loopOffsetSec = Z_LOOP_SEC / 2f)
        }
        SleepZSide.LEFT -> {
            // Mirror image: the anchor is the big z's right end, small z up and to the left.
            val x = spec.sleepZAnchorLeft.x
            val y = spec.sleepZAnchorLeft.y
            drawSleepZ(large, x - large.size.width, y, driftX = -1f, motion, still, loopOffsetSec = 0f)
            drawSleepZ(small, x - step.x - small.size.width, y + step.y, driftX = -1f, motion, still, loopOffsetSec = Z_LOOP_SEC / 2f)
        }
    }
}

/** @param driftX 1 drifts right while rising, -1 left (away from the head either way). */
private fun DrawScope.drawSleepZ(
    layout: TextLayoutResult,
    baselineX: Float,
    baselineY: Float,
    driftX: Float,
    motion: PetMotion,
    still: Boolean,
    loopOffsetSec: Float,
) {
    var dx = 0f
    var dy = 0f
    var alpha = 1f
    if (!still) {
        // Rest position (the SVG pose) is the middle of the loop.
        val t = ((motion.loopSec + loopOffsetSec) % Z_LOOP_SEC) / Z_LOOP_SEC
        dx = driftX * 6f * (t - 0.5f)
        dy = -16f * (t - 0.5f)
        alpha = sin(PI.toFloat() * t)
    }
    drawText(layout, topLeft = Offset(baselineX + dx, baselineY + dy - layout.firstBaseline), alpha = alpha)
}

private fun DrawScope.drawConfetti(motion: PetMotion, still: Boolean) {
    val c = motion.celebrateSec
    if (!still && (c < 0f || c >= Confetti.DURATION_SEC)) return
    val pieces = Confetti.pieces
    for (i in pieces.indices) {
        val piece = pieces[i]
        if (still) {
            if (piece.inStillPose) drawPiece(piece, 0f, 0f, 0f, 1f, 1f)
            continue
        }
        // Burst out from the chest with a little overshoot, then fall, spin and fade.
        val pop = easeOutBack((c / CONFETTI_POP_SEC).coerceIn(0f, 1f))
        val fall = max(0f, c - CONFETTI_POP_SEC)
        val dx = (piece.pivotX - Confetti.ORIGIN_X) * (pop - 1f)
        val dy = (piece.pivotY - Confetti.ORIGIN_Y) * (pop - 1f) + 22f * fall * fall
        val alpha = 1f - ((c - 2.2f) / 0.8f).coerceIn(0f, 1f)
        drawPiece(piece, dx, dy, piece.spin * fall, pop.coerceAtLeast(0f), alpha)
    }
}

private fun DrawScope.drawPiece(piece: ConfettiPiece, dx: Float, dy: Float, extraRotation: Float, scale: Float, alpha: Float) {
    val pivot = Offset(piece.pivotX + dx, piece.pivotY + dy)
    withTransform({
        rotate(piece.rotationDeg + extraRotation, pivot)
        scale(scale, scale, pivot)
    }) {
        drawRoundRect(
            color = piece.color,
            topLeft = Offset(piece.x + dx, piece.y + dy),
            size = Size(piece.width, piece.height),
            cornerRadius = CornerRadius(piece.cornerRadius),
            alpha = alpha,
        )
    }
}

/** Feet and arms are outside the clip: body colour only while fillTop is above them. */
internal fun partColor(spec: PetSpec, coloredAbove: Float, fillTop: Float) = lerp(
    spec.drainedColor,
    spec.bodyColor,
    ((coloredAbove - fillTop) / COLOR_BLEND_BAND + 0.5f).coerceIn(0f, 1f),
)

private fun easeOutBack(t: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val x = t - 1f
    return 1f + c3 * x * x * x + c1 * x * x
}

/**
 * The fill edge line again, on top of a neck item, so the energy meter never looks stuck while
 * fillTop passes behind the scarf. Its own layer: the line, then the silhouette composited DstIn
 * over the whole layer, so the line stays inside the body (and anti-aliased when leaning).
 */
private fun DrawScope.drawFillEdgeOverNeck(geometry: PetGeometry, spec: PetSpec, fillTop: Float) {
    drawIntoCanvas { canvas -> canvas.saveLayer(geometry.viewBox, geometry.layerPaint) }
    drawRect(
        color = spec.bodyEdgeColor,
        topLeft = Offset(0f, fillTop),
        size = Size(spec.viewBoxWidth, spec.fillEdgeThickness),
    )
    drawIntoCanvas { canvas -> canvas.saveLayer(geometry.viewBox, geometry.silhouetteMaskPaint) }
    drawPath(geometry.silhouette, Color.Black)
    drawIntoCanvas { canvas -> canvas.restore() }
    drawIntoCanvas { canvas -> canvas.restore() }
}

/**
 * The worn accessories of [slot], moved from their reference point on Bun to this pet's anchor.
 * Drawn inside the body's transforms, so they lean, breathe, jump and pose with the pet.
 */
private fun DrawScope.drawAccessories(spec: PetSpec, accessories: List<AccessoryId>, slot: AccessorySlot) {
    accessories.forEach { id ->
        if (id.slot != slot) return@forEach
        val reference = AccessorySpecs.referencePoint(slot)
        val anchor = spec.accessoryAnchors.getValue(slot)
        withTransform({
            translate(anchor.position.x - reference.x, anchor.position.y - reference.y)
            if (anchor.scale != 1f) scale(anchor.scale, anchor.scale, reference)
            if (anchor.rotationDeg != 0f) rotate(anchor.rotationDeg, reference)
        }) {
            AccessoryGeometry.of(id).parts.forEach { part ->
                if (part.stroke == null) drawPath(part.path, part.color) else drawPath(part.path, part.color, style = part.stroke)
            }
        }
    }
}
