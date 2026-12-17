package com.kartikkhandelwal.wigglebun.ui.pet

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextLayoutResult

/** Sweat drop from bun_stiff.svg, relative to [PetSpec.sweatAnchor]. */
private const val SWEAT_DROP = "M0 0 Q-7 13 0 18 Q7 13 0 0 Z"

/**
 * Every [Path] and [Stroke] a pet needs, built once per [PetSpec] (and remembered), so the
 * per-frame draw code never allocates.
 */
internal class PetGeometry(
    spec: PetSpec,
    /** The two sleeping z's ("z" at 24 and 16 viewBox units). */
    val sleepZLarge: TextLayoutResult,
    val sleepZSmall: TextLayoutResult,
) {
    /** Body + ears (or tuft, puffs), unioned so overlapping shapes never leave winding holes. */
    val silhouette: Path = Path.combine(PathOperation.Union, parse(spec.bodyPath), ovals(spec.silhouetteOvals))
    private val feetStanding: Path = ovals(spec.feet)
    private val armsSide: Path = ovals(spec.armsSide)

    /** Indexed by [ArmPose.ordinal]. */
    val arms: List<Path> = ArmPose.entries.map { pose ->
        when (pose) {
            ArmPose.Side -> armsSide
            ArmPose.Up -> ovals(spec.armsUp)
            else -> PoseLayers.arms[pose]?.let { ovals(poseArmOvals(spec, it, spec.poseArmOffsets[pose])) } ?: armsSide
        }
    }

    /**
     * Indexed by [FeetPose.ordinal]. The pose frames were drawn for feet at x 80 / 120; a pet whose
     * feet stand elsewhere (Comet's, under its lower points) gets them moved out by the same amount.
     */
    val feet: List<Path> = FeetPose.entries.map { pose ->
        if (pose == FeetPose.Standing) feetStanding
        else PoseLayers.feet[pose]?.let { ovals(poseFeetOvals(spec, it)) } ?: feetStanding
    }
    val earsInner: Path = ovals(spec.earsInner)

    /** The silhouette and inner ears with one ear flicked ([PetSpec.earTwitch]); null for a pet without ears. */
    val silhouetteTwitch: Path? = spec.earTwitch?.let { twitch ->
        val ears = spec.silhouetteOvals.mapIndexed { i, oval -> if (i == twitch.silhouetteOval) oval.turned(twitch) else oval }
        Path.combine(PathOperation.Union, parse(spec.bodyPath), ovals(ears))
    }
    val earsInnerTwitch: Path? = spec.earTwitch?.let { twitch ->
        ovals(spec.earsInner.mapIndexed { i, oval -> if (i == twitch.innerOval) oval.turned(twitch) else oval })
    }

    /** A yawn's open mouth: an O under the nose, filled; scaled by how wide the yawn is. */
    val yawnMouth: Path = ovals(listOf(OvalSpec(spec.mouthAnchor.x, spec.mouthAnchor.y + YAWN_MOUTH_DROP, YAWN_MOUTH_RX, YAWN_MOUTH_RY)))
    val yawnMouthCentre = Offset(spec.mouthAnchor.x, spec.mouthAnchor.y + YAWN_MOUTH_DROP - YAWN_MOUTH_RY)
    val cheeks: Path = ovals(spec.cheeks)

    val eyeDots: Path = ovals(
        listOf(
            OvalSpec(spec.eyeLeft.x, spec.eyeLeft.y, spec.eyeDotRadius),
            OvalSpec(spec.eyeRight.x, spec.eyeRight.y, spec.eyeDotRadius),
        ),
    )

    /** Indexed by [EyeShape.ordinal]; null for [EyeShape.Dots], which uses [eyeDots]. */
    val eyeLines: List<Path?> = EyeShape.entries.map { shape ->
        shape.pathData?.let { data ->
            val one = parse(data)
            val right = if (shape.mirrorRight) parse(data).apply { transform(Matrix().apply { scale(-1f, 1f) }) } else one
            Path().apply {
                addPath(one, spec.eyeLeft)
                addPath(right, spec.eyeRight)
            }
        }
    }

    /**
     * Indexed by [MouthShape.ordinal]. A beak (Pip) replaces every mouth: closed, or open where
     * the mood's mouth is open (CELEBRATE).
     */
    val mouths: List<Path> = MouthShape.entries.map { shape ->
        val beak = spec.beak
        when {
            beak == null -> parse(shape.pathData).apply { translate(spec.mouthAnchor) }
            shape == MouthShape.Open -> parse(beak.openPath)
            else -> parse(beak.closedPath)
        }
    }

    val sweatDrop: Path = parse(SWEAT_DROP).apply { translate(spec.sweatAnchor) }

    /** Bounds and paint for the silhouette fill layer (see drawPet). */
    val viewBox = Rect(0f, 0f, spec.viewBoxWidth, spec.viewBoxHeight)
    val layerPaint = Paint()

    /** Crust layer (Toast): only as big as the silhouette, and composited onto it (SrcAtop). */
    val silhouetteBounds: Rect = silhouette.getBounds()
    val crustLayerPaint = Paint().apply { blendMode = BlendMode.SrcAtop }

    /** Fill edge over a neck item: the silhouette composited DstIn keeps the line inside the body. */
    val silhouetteMaskPaint = Paint().apply { blendMode = BlendMode.DstIn }
    val crustStroke: Stroke? = spec.crust?.let { Stroke(width = it.width, join = StrokeJoin.Round) }

    /** Sprig's leaves, one path each, so each can wilt on its own side. */
    val leaves: List<Path> = spec.leaves?.leaves?.map { ovals(listOf(it)) }.orEmpty()

    /** Comet's tail, and one four-point sparkle (centred on 0, 0) for its celebration. */
    val tail: Path? = spec.tail?.let { parse(it.path) }
    val sparkle: Path? = spec.tail?.let { parse(SPARKLE) }

    /** Ember's flame core. */
    val flameCore: Path? = spec.flame?.let { parse(it.path) }

    /** Steam (Chai): each wisp on its own, so each can rise on its own phase. */
    val steamWisps: List<Path> = spec.steam?.wisps?.map(::parse).orEmpty()
    val steamStroke: Stroke? = spec.steam?.let { Stroke(width = it.width, cap = StrokeCap.Round) }

    // Stroke widths from the mood SVGs, in viewBox units (the canvas is scaled before drawing).
    val eyeStroke = Stroke(width = 3.6f, cap = StrokeCap.Round)
    val mouthStroke = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    internal companion object {
        /** A four-point twinkle, 18 viewBox units across, centred on (0, 0). */
        const val SPARKLE = "M0 -9 Q1.5 -1.5 9 0 Q1.5 1.5 0 9 Q-1.5 1.5 -9 0 Q-1.5 -1.5 0 -9 Z"
        private const val YAWN_MOUTH_DROP = 4f
        private const val YAWN_MOUTH_RX = 5f
        private const val YAWN_MOUTH_RY = 6.5f

        /** [this] oval turned about the twitch's pivot (its own rotation turns with it). */
        fun OvalSpec.turned(twitch: EarTwitchSpec): OvalSpec {
            val rad = Math.toRadians(twitch.degrees.toDouble())
            val dx = cx - twitch.pivot.x
            val dy = cy - twitch.pivot.y
            val x = twitch.pivot.x + dx * kotlin.math.cos(rad) - dy * kotlin.math.sin(rad)
            val y = twitch.pivot.y + dx * kotlin.math.sin(rad) + dy * kotlin.math.cos(rad)
            return copy(cx = x.toFloat(), cy = y.toFloat(), rotationDeg = rotationDeg + twitch.degrees)
        }

        fun parse(pathData: String): Path = PathParser().parsePathString(pathData).toPath()

        /**
         * A pose's ovals for [spec]: a side without its own layer keeps the pet's resting arm;
         * [offset] moves the pose's own ovals (mirrored for the right arm).
         */
        /** Pose feet (left, right) moved by how far the pet's own standing feet sit from x 80 / 120. */
        fun poseFeetOvals(spec: PetSpec, feet: List<OvalSpec>): List<OvalSpec> {
            val dx = (spec.feet.firstOrNull()?.cx ?: BUN_LEFT_FOOT_X) - BUN_LEFT_FOOT_X
            if (dx == 0f || feet.size != 2) return feet
            return listOf(feet[0].copy(cx = feet[0].cx + dx), feet[1].copy(cx = feet[1].cx - dx))
        }

        private const val BUN_LEFT_FOOT_X = 80f

        fun poseArmOvals(spec: PetSpec, arms: PoseArms, offset: Offset?): List<OvalSpec> {
            fun List<OvalSpec>.moved(dx: Float): List<OvalSpec> =
                if (offset == null) this else map { it.copy(cx = it.cx + dx, cy = it.cy + offset.y) }
            val left = arms.left?.moved(offset?.x ?: 0f) ?: listOf(spec.armsSide.first())
            val right = arms.right?.moved(-(offset?.x ?: 0f)) ?: listOf(spec.armsSide.last())
            return left + right
        }

        fun ovals(specs: List<OvalSpec>): Path = Path().apply {
            specs.forEach { oval ->
                val one = Path().apply {
                    addOval(Rect(oval.cx - oval.rx, oval.cy - oval.ry, oval.cx + oval.rx, oval.cy + oval.ry))
                }
                if (oval.rotationDeg != 0f) {
                    // SVG rotate(deg cx cy): rotate about the oval's own centre.
                    one.transform(
                        Matrix().apply {
                            translate(oval.cx, oval.cy)
                            rotateZ(oval.rotationDeg)
                            translate(-oval.cx, -oval.cy)
                        },
                    )
                }
                addPath(one, Offset.Zero)
            }
        }
    }
}
