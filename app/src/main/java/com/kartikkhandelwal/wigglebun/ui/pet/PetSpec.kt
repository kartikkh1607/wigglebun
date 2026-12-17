package com.kartikkhandelwal.wigglebun.ui.pet

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.kartikkhandelwal.wigglebun.domain.model.AccessorySlot
import com.kartikkhandelwal.wigglebun.domain.model.PetId

/** An ellipse in viewBox units, optionally rotated about its own centre (SVG `rotate(deg cx cy)`). */
@Immutable
data class OvalSpec(
    val cx: Float,
    val cy: Float,
    val rx: Float,
    val ry: Float = rx,
    val rotationDeg: Float = 0f,
)

/**
 * An ear the pet can twitch while idle: [silhouetteOval] (in [PetSpec.silhouetteOvals]) and
 * [innerOval] (in [PetSpec.earsInner]) turn [degrees] about [pivot], the ear's root on the head.
 */
@Immutable
data class EarTwitchSpec(val silhouetteOval: Int, val innerOval: Int, val pivot: Offset, val degrees: Float)

/** What every pet can do while idle; flicking an ear needs ears ([PetSpec.earTwitch]). */
val CommonIdleActions: Set<IdleAction> = IdleAction.entries.toSet() - IdleAction.EarTwitch

/** Which side of the head the sleeping z's float on. */
enum class SleepZSide { RIGHT, LEFT }

/**
 * A beak that replaces the mouth layer (Pip): [closedPath] in every mood, [openPath] (upper and
 * lower beak) where the mood has an open mouth (CELEBRATE). Absolute viewBox path data, filled.
 */
@Immutable
data class BeakSpec(val closedPath: String, val openPath: String, val color: Color)

/**
 * A band along the inside of the silhouette (Toast's crust): the silhouette stroked [width] wide
 * and clipped to itself. It drains with the fill: [color] below fillTop, [drainedColor] above.
 */
@Immutable
data class CrustSpec(val width: Float, val color: Color, val drainedColor: Color)

/**
 * Steam rising from a pet (Chai's cup): [wisps] are stroked S-curves (absolute viewBox path data)
 * that rise and fade on a loop; [puffs] are the round clouds a celebration blows out instead.
 * How much shows follows the mood ([MoodSpec.steam]). Never drained; hidden under a hat.
 */
@Immutable
data class SteamSpec(val wisps: List<String>, val puffs: List<OvalSpec>, val width: Float, val color: Color)

/**
 * A flame's core (Ember): [path] (absolute viewBox data) in [color] while the fill reaches it
 * (fillTop above [coloredAbove]), in [drainedColor] otherwise. It flickers about [base] while
 * idle and flares when celebrating ([MoodSpec.extra]).
 */
@Immutable
data class FlameSpec(val path: String, val base: Offset, val coloredAbove: Float, val color: Color, val drainedColor: Color)

/**
 * A draining top layer (Sprig's leaves), the counterpart of Toast's crust for parts above the
 * fill's top, which the fill never reaches: the [leaves] blend from [drainedColor] to [color] with
 * energy, and wilt as it drops, each side leaf turning down and out by up to [wiltDeg] about
 * [base] (a middle leaf half as far). A break refills the energy, so they perk up with it.
 */
@Immutable
data class LeavesSpec(val leaves: List<OvalSpec>, val base: Offset, val wiltDeg: Float, val color: Color, val drainedColor: Color)

/** One twinkle around a celebrating Comet: where it sits and how big ([TailSpec.sparkles]). */
@Immutable
data class SparkleSpec(val x: Float, val y: Float, val scale: Float)

/**
 * A comet's tail (Comet): [path] (absolute viewBox data) drawn behind the body, in [color] while
 * the fill is above [coloredAbove] (as the arms) and [drainedColor] after. It swishes about
 * [pivot] by up to [swishDeg] while idle ([MoodSpec.extra]; half when tired, still when stiff or
 * asleep), and when celebrating [sparkles] twinkle around the pet in [sparkleColor].
 */
@Immutable
data class TailSpec(
    val path: String,
    val pivot: Offset,
    val swishDeg: Float,
    val coloredAbove: Float,
    val color: Color,
    val drainedColor: Color,
    val sparkles: List<SparkleSpec>,
    val sparkleColor: Color,
)

/**
 * Everything needed to draw one pet with [PetView]. All coordinates are in the pet's SVG
 * viewBox (0 0 200 210 for every pet so far). Face shapes ([EyeShape], [MouthShape]) are
 * relative to the eye/mouth anchors and break-session arms come from [PoseLayers], so every pet
 * reuses them.
 */
@Immutable
data class PetSpec(
    val id: PetId,
    @StringRes val defaultName: Int,
    /** One short line about the pet (Collection sheet). */
    @StringRes val blurb: Int,
    val viewBoxWidth: Float,
    val viewBoxHeight: Float,

    /** `silhouette` layer: this shape is what drains/fills. */
    val bodyPath: String,
    /** Shapes unioned with [bodyPath]: Bun's ears, Pip's feather tuft, Nimbus's three puffs. */
    val silhouetteOvals: List<OvalSpec>,
    val feet: List<OvalSpec>,
    /** Left arm first, then right (pose layers rely on the order). */
    val armsSide: List<OvalSpec>,
    val armsUp: List<OvalSpec>,
    /**
     * Moves a break-session arm layer where the pet's body would hide it (e.g. Toast's dome).
     * The offset is for the left arm; the right arm gets it mirrored.
     */
    val poseArmOffsets: Map<ArmPose, Offset> = emptyMap(),
    val earsInner: List<OvalSpec>,
    val cheeks: List<OvalSpec>,
    val beak: BeakSpec? = null,
    val crust: CrustSpec? = null,
    val steam: SteamSpec? = null,
    val flame: FlameSpec? = null,
    val leaves: LeavesSpec? = null,
    val tail: TailSpec? = null,

    val bodyColor: Color,
    val bodyEdgeColor: Color,
    val drainedColor: Color,
    val earInnerColor: Color,
    val cheekColor: Color,
    val featureColor: Color,
    val sweatColor: Color,
    val sleepZColor: Color,

    /** fillTop = fillTopFull + (1 - energy) * fillRange (CLAUDE.md §7). */
    val fillTopFull: Float,
    val fillRange: Float,
    val fillEdgeThickness: Float,
    /** Feet / side arms sit outside the clip; they are body-coloured only while fillTop is above these. */
    val feetColoredAbove: Float,
    val armsColoredAbove: Float,

    val eyeLeft: Offset,
    val eyeRight: Offset,
    val eyeDotRadius: Float,
    val mouthAnchor: Offset,

    /** Lean and breathing pivot (on the floor between the feet). */
    val pivot: Offset,
    /** Break-session pose rotations turn the upper body about this point on the lower torso. */
    val torsoPivot: Offset,
    /** Lowest point of the feet; squash and stretch scale about this. */
    val groundY: Float,
    val sweatAnchor: Offset,
    /** Baseline-left of the big sleeping z; the small one floats up and to the right. */
    val sleepZAnchor: Offset,
    /** Where the small z sits relative to the big one (right side; mirrored for the left). */
    val sleepZStep: Offset,
    /**
     * [SleepZSide.LEFT]: baseline-right of the big z; the small one floats up and to the left.
     * Lower and further out than a straight mirror so the z's sit on plain wall in the desk scene.
     */
    val sleepZAnchorLeft: Offset,
    /** Where each accessory slot sits on this pet (AccessorySpecs); only HEAD differs between pets. */
    val accessoryAnchors: Map<AccessorySlot, AccessoryAnchor> = AccessorySpecs.DefaultAnchors,
    /** The small things this pet does while idle ([IdleAction], [PetMotion]). */
    val idleActions: Set<IdleAction> = CommonIdleActions,
    /** The ear an [IdleAction.EarTwitch] flicks; null for a pet without ears. */
    val earTwitch: EarTwitchSpec? = null,
    /**
     * The pet's voice (B2): its tap chirps and sigh play this much faster (higher) or slower
     * (lower) than recorded, SoundPool's rate, 0.5–2. Bun is 1.
     */
    val voice: Float = 1f,
) {
    fun fillTop(energy: Float): Float = fillTopFull + (1f - energy.coerceIn(0f, 1f)) * fillRange
}
