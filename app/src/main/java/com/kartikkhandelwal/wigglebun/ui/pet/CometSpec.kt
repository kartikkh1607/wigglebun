package com.kartikkhandelwal.wigglebun.ui.pet

import androidx.compose.ui.geometry.Offset
import com.kartikkhandelwal.wigglebun.R
import com.kartikkhandelwal.wigglebun.domain.model.AccessorySlot
import com.kartikkhandelwal.wigglebun.domain.model.PetId
import com.kartikkhandelwal.wigglebun.ui.theme.BreakEyes
import com.kartikkhandelwal.wigglebun.ui.theme.BreakNeck
import com.kartikkhandelwal.wigglebun.ui.theme.CometBlue
import com.kartikkhandelwal.wigglebun.ui.theme.CometBlueEdge
import com.kartikkhandelwal.wigglebun.ui.theme.CometCheek
import com.kartikkhandelwal.wigglebun.ui.theme.CometTail
import com.kartikkhandelwal.wigglebun.ui.theme.CometTailDrained
import com.kartikkhandelwal.wigglebun.ui.theme.Ink
import com.kartikkhandelwal.wigglebun.ui.theme.PetGrey
import com.kartikkhandelwal.wigglebun.ui.theme.PetPink
import com.kartikkhandelwal.wigglebun.ui.theme.Sun

/**
 * Comet the little star. Numbers copied from design/pets/comet/comet_pet.svg and
 * comet_<mood>.svg: a rounded five-point star standing on its lower points (its feet sit under
 * them), a short two-streak tail streaming off to the upper left ([TailSpec]) that swishes while
 * idle, and sparkles that twinkle round it when celebrating. The upper points sit where Bun's raised and shrugging arms go, so Comet's arms_up come out from the
 * sides (y 124) and its break poses move the arms clear of the points ([poseArmOffsets]).
 */
internal val CometSpec = PetSpec(
    id = PetId.COMET,
    defaultName = R.string.pet_name_comet,
    blurb = R.string.pet_blurb_comet,
    viewBoxWidth = 200f,
    viewBoxHeight = 210f,
    bodyPath = "M108.1 50.8 L121.1 71.4 Q127.0 80.8 137.8 83.5 L161.4 89.5 Q176.1 93.3 166.4 105.0 L150.9 123.6 Q143.7 132.2 144.5 143.3 L146.0 167.6 Q147.0 182.7 132.9 177.1 L110.3 168.1 Q100.0 164.0 89.7 168.1 L67.1 177.1 Q53.0 182.7 54.0 167.6 L55.5 143.3 Q56.3 132.2 49.1 123.6 L33.6 105.0 Q23.9 93.3 38.6 89.5 L62.2 83.5 Q73.0 80.8 78.9 71.4 L91.9 50.8 Q100.0 38.0 108.1 50.8 Z",
    silhouetteOvals = emptyList(),
    // Under the lower points, not Bun's 80 / 120: the star has no body between them down there.
    feet = listOf(OvalSpec(66f, 192f, 13f, 10f), OvalSpec(134f, 192f, 13f, 10f)),
    armsSide = listOf(
        OvalSpec(36f, 132f, 10f, 17f, rotationDeg = 28f),
        OvalSpec(164f, 132f, 10f, 17f, rotationDeg = -28f),
    ),
    armsUp = listOf(
        OvalSpec(26f, 124f, 9f, 18f, rotationDeg = -52f),
        OvalSpec(174f, 124f, 9f, 18f, rotationDeg = 52f),
    ),
    // The upper points hide Bun's shrug (arms at y 104): out past the points and a little lower.
    poseArmOffsets = mapOf(ArmPose.Shrug to Offset(-12f, 10f)),
    earsInner = emptyList(),
    cheeks = listOf(OvalSpec(72f, 118f, 9f, 5.5f), OvalSpec(128f, 118f, 9f, 5.5f)),
    tail = TailSpec(
        path = "M80 68 Q58 44 30 26 Q22 22 26 32 Q44 54 70 78 Z M66 80 Q44 64 18 56 Q10 54 16 62 Q36 76 60 88 Z",
        pivot = Offset(74f, 76f),
        swishDeg = 6f,
        coloredAbove = 128f,
        color = CometTail,
        drainedColor = CometTailDrained,
        sparkles = listOf(
            SparkleSpec(28f, 58f, 1f),
            SparkleSpec(172f, 46f, 0.8f),
            SparkleSpec(182f, 150f, 0.9f),
            SparkleSpec(18f, 154f, 0.7f),
        ),
        sparkleColor = Sun,
    ),
    bodyColor = CometBlue,
    bodyEdgeColor = CometBlueEdge,
    drainedColor = PetGrey,
    earInnerColor = PetPink,
    cheekColor = CometCheek,
    featureColor = Ink,
    sweatColor = BreakNeck,
    sleepZColor = BreakEyes,
    fillTopFull = 36f,
    fillRange = 160f,
    fillEdgeThickness = 4f,
    feetColoredAbove = 185f,
    armsColoredAbove = 128f,
    eyeLeft = Offset(84f, 106f),
    eyeRight = Offset(116f, 106f),
    eyeDotRadius = 5.5f,
    mouthAnchor = Offset(100f, 114f),
    pivot = Offset(100f, 192f),
    torsoPivot = Offset(100f, 172f),
    groundY = 202f,
    sweatAnchor = Offset(156f, 66f),
    sleepZAnchor = Offset(160f, 38f),
    sleepZStep = Offset(16f, -18f),
    // Bun's rule: the mirror of the right anchor, 11 further out and 6 lower.
    sleepZAnchorLeft = Offset(29f, 44f),
    // HEAD on the top point.
    accessoryAnchors = AccessorySpecs.DefaultAnchors + (AccessorySlot.HEAD to AccessoryAnchor(Offset(100f, 48f), scale = 0.9f)),
    // Its tap chirps and sigh (B2): a star: the deepest voice
    voice = 0.6f,
)
