package com.kartikkhandelwal.wigglebun.ui.pet

import androidx.compose.ui.geometry.Offset
import com.kartikkhandelwal.wigglebun.R
import com.kartikkhandelwal.wigglebun.domain.model.AccessorySlot
import com.kartikkhandelwal.wigglebun.domain.model.PetId
import com.kartikkhandelwal.wigglebun.ui.theme.BreakEyes
import com.kartikkhandelwal.wigglebun.ui.theme.BreakNeck
import com.kartikkhandelwal.wigglebun.ui.theme.Ink
import com.kartikkhandelwal.wigglebun.ui.theme.PetGrey
import com.kartikkhandelwal.wigglebun.ui.theme.PetPink
import com.kartikkhandelwal.wigglebun.ui.theme.SprigCheek
import com.kartikkhandelwal.wigglebun.ui.theme.SprigLeaf
import com.kartikkhandelwal.wigglebun.ui.theme.SprigLeafDrained
import com.kartikkhandelwal.wigglebun.ui.theme.SprigPink
import com.kartikkhandelwal.wigglebun.ui.theme.SprigPinkEdge

/**
 * Sprig the radish. Numbers copied from design/pets/sprig/sprig_pet.svg and sprig_<mood>.svg: a
 * round pink bulb with three leaves on top ([LeavesSpec]) that wilt and grey as energy drains and
 * perk up after a break; deeper cheeks than the others so they show on the pink. The bulb is
 * widest where Bun's raised arms start, so Sprig's arms_up come out from the sides (y 86).
 */
internal val SprigSpec = PetSpec(
    id = PetId.SPRIG,
    defaultName = R.string.pet_name_sprig,
    blurb = R.string.pet_blurb_sprig,
    viewBoxWidth = 200f,
    viewBoxHeight = 210f,
    bodyPath = "M100 40 C142 40 168 76 166 118 C164 156 136 184 100 186 C64 184 36 156 34 118 C32 76 58 40 100 40 Z",
    silhouetteOvals = emptyList(),
    feet = listOf(OvalSpec(80f, 192f, 13f, 10f), OvalSpec(120f, 192f, 13f, 10f)),
    armsSide = listOf(
        OvalSpec(36f, 132f, 10f, 17f, rotationDeg = 28f),
        OvalSpec(164f, 132f, 10f, 17f, rotationDeg = -28f),
    ),
    armsUp = listOf(
        OvalSpec(34f, 86f, 10f, 19f, rotationDeg = -30f),
        OvalSpec(166f, 86f, 10f, 19f, rotationDeg = 30f),
    ),
    earsInner = emptyList(),
    cheeks = listOf(OvalSpec(72f, 118f, 9f, 5.5f), OvalSpec(128f, 118f, 9f, 5.5f)),
    leaves = LeavesSpec(
        leaves = listOf(
            OvalSpec(84f, 26f, 8f, 17f, rotationDeg = -32f),
            OvalSpec(100f, 20f, 8.5f, 19f),
            OvalSpec(116f, 26f, 8f, 17f, rotationDeg = 32f),
        ),
        base = Offset(100f, 42f),
        wiltDeg = 40f,
        color = SprigLeaf,
        drainedColor = SprigLeafDrained,
    ),
    bodyColor = SprigPink,
    bodyEdgeColor = SprigPinkEdge,
    drainedColor = PetGrey,
    earInnerColor = PetPink,
    cheekColor = SprigCheek,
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
    sweatAnchor = Offset(152f, 74f),
    sleepZAnchor = Offset(156f, 30f),
    sleepZStep = Offset(16f, -18f),
    // Bun's rule: the mirror of the right anchor, 11 further out and 6 lower.
    sleepZAnchorLeft = Offset(33f, 36f),
    // HEAD on top of the bulb; the leaves poke out above a hat.
    accessoryAnchors = AccessorySpecs.DefaultAnchors + (AccessorySlot.HEAD to AccessoryAnchor(Offset(100f, 44f))),
    // Its tap chirps and sigh (B2): a tiny sprout: the highest voice
    voice = 1.5f,
)
