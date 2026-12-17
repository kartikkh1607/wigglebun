package com.kartikkhandelwal.wigglebun.ui.pet

import androidx.compose.ui.geometry.Offset
import com.kartikkhandelwal.wigglebun.R
import com.kartikkhandelwal.wigglebun.domain.model.AccessorySlot
import com.kartikkhandelwal.wigglebun.domain.model.PetId
import com.kartikkhandelwal.wigglebun.ui.theme.BreakEyes
import com.kartikkhandelwal.wigglebun.ui.theme.BreakNeck
import com.kartikkhandelwal.wigglebun.ui.theme.ChaiBlush
import com.kartikkhandelwal.wigglebun.ui.theme.ChaiClay
import com.kartikkhandelwal.wigglebun.ui.theme.ChaiClayEdge
import com.kartikkhandelwal.wigglebun.ui.theme.ChaiSteam
import com.kartikkhandelwal.wigglebun.ui.theme.Ink
import com.kartikkhandelwal.wigglebun.ui.theme.PetGrey
import com.kartikkhandelwal.wigglebun.ui.theme.PetPink

/**
 * Chai the clay cup (a kulhad). Numbers copied from design/pets/chai/chai_pet.svg and
 * chai_<mood>.svg: a tapering cup with a wide lip (the ellipse), deeper cheeks than the other pets
 * so they show on the clay, and steam from the rim ([SteamSpec]: wisps when happy, fainter when
 * tired, none when stiff or asleep, puffs when celebrating). The lip sits where Bun's raised arms
 * start, so Chai's arms_up come out from the sides, lower down (y 86).
 */
internal val ChaiSpec = PetSpec(
    id = PetId.CHAI,
    defaultName = R.string.pet_name_chai,
    blurb = R.string.pet_blurb_chai,
    viewBoxWidth = 200f,
    viewBoxHeight = 210f,
    bodyPath = "M40 62 L160 62 L140 176 Q138 188 125 188 L75 188 Q62 188 60 176 Z",
    silhouetteOvals = listOf(OvalSpec(100f, 58f, 66f, 11f)),
    feet = listOf(OvalSpec(80f, 192f, 13f, 10f), OvalSpec(120f, 192f, 13f, 10f)),
    armsSide = listOf(
        OvalSpec(36f, 132f, 10f, 17f, rotationDeg = 28f),
        OvalSpec(164f, 132f, 10f, 17f, rotationDeg = -28f),
    ),
    armsUp = listOf(
        OvalSpec(30f, 86f, 10f, 19f, rotationDeg = -32f),
        OvalSpec(170f, 86f, 10f, 19f, rotationDeg = 32f),
    ),
    // The cup's sides hide Bun's shrug (arms at y 104): move the arms out past the clay.
    poseArmOffsets = mapOf(ArmPose.Shrug to Offset(-10f, 0f)),
    earsInner = emptyList(),
    cheeks = listOf(OvalSpec(72f, 118f, 9f, 5.5f), OvalSpec(128f, 118f, 9f, 5.5f)),
    steam = SteamSpec(
        wisps = listOf("M78 42 C72 34 84 28 78 18", "M100 38 C94 28 106 22 100 10", "M122 42 C116 34 128 28 122 18"),
        puffs = listOf(
            OvalSpec(78f, 30f, 8f),
            OvalSpec(100f, 20f, 11f),
            OvalSpec(122f, 30f, 8f),
            OvalSpec(90f, 8f, 5f),
            OvalSpec(112f, 6f, 5f),
        ),
        width = 5f,
        color = ChaiSteam,
    ),
    bodyColor = ChaiClay,
    bodyEdgeColor = ChaiClayEdge,
    drainedColor = PetGrey,
    earInnerColor = PetPink,
    cheekColor = ChaiBlush,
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
    sweatAnchor = Offset(150f, 72f),
    sleepZAnchor = Offset(160f, 30f),
    sleepZStep = Offset(16f, -18f),
    // Bun's rule: the mirror of the right anchor, 11 further out and 6 lower.
    sleepZAnchorLeft = Offset(29f, 36f),
    // HEAD sits on the lip.
    accessoryAnchors = AccessorySpecs.DefaultAnchors + (AccessorySlot.HEAD to AccessoryAnchor(Offset(100f, 48f), scale = 1.1f)),
    // Its tap chirps and sigh (B2): a warm clay cup: a touch lower than Bun
    voice = 0.93f,
)
