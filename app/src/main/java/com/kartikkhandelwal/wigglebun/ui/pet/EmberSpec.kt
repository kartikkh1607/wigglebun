package com.kartikkhandelwal.wigglebun.ui.pet

import androidx.compose.ui.geometry.Offset
import com.kartikkhandelwal.wigglebun.R
import com.kartikkhandelwal.wigglebun.domain.model.AccessorySlot
import com.kartikkhandelwal.wigglebun.domain.model.PetId
import com.kartikkhandelwal.wigglebun.ui.theme.BreakEyes
import com.kartikkhandelwal.wigglebun.ui.theme.BreakNeck
import com.kartikkhandelwal.wigglebun.ui.theme.EmberCheek
import com.kartikkhandelwal.wigglebun.ui.theme.EmberCoral
import com.kartikkhandelwal.wigglebun.ui.theme.EmberCoralEdge
import com.kartikkhandelwal.wigglebun.ui.theme.EmberCoreDrained
import com.kartikkhandelwal.wigglebun.ui.theme.Ink
import com.kartikkhandelwal.wigglebun.ui.theme.PetGrey
import com.kartikkhandelwal.wigglebun.ui.theme.PetPink
import com.kartikkhandelwal.wigglebun.ui.theme.Sun

/**
 * Ember the little flame, earned by keeping a 14-day streak and never sold
 * ([com.kartikkhandelwal.wigglebun.domain.rewards.PetPrices.STREAK_PETS]). Numbers copied from
 * design/pets/ember/ember_pet.svg and ember_<mood>.svg: a teardrop whose tip stops at the fill's
 * top (y 36), so the tip fills too; a yellow core ([FlameSpec]) that flickers while idle and flares
 * when celebrating; yellow cheeks, as the usual blush would vanish on the coral.
 */
internal val EmberSpec = PetSpec(
    id = PetId.EMBER,
    defaultName = R.string.pet_name_ember,
    blurb = R.string.pet_blurb_ember,
    viewBoxWidth = 200f,
    viewBoxHeight = 210f,
    bodyPath = "M100 36 C114 62 162 88 162 138 C162 172 136 190 100 190 C64 190 38 172 38 138 C38 88 86 62 100 36 Z",
    silhouetteOvals = emptyList(),
    feet = listOf(OvalSpec(80f, 192f, 13f, 10f), OvalSpec(120f, 192f, 13f, 10f)),
    armsSide = listOf(
        OvalSpec(36f, 132f, 10f, 17f, rotationDeg = 28f),
        OvalSpec(164f, 132f, 10f, 17f, rotationDeg = -28f),
    ),
    armsUp = listOf(
        OvalSpec(44f, 76f, 10f, 19f, rotationDeg = -22f),
        OvalSpec(156f, 76f, 10f, 19f, rotationDeg = 22f),
    ),
    earsInner = emptyList(),
    cheeks = listOf(OvalSpec(72f, 118f, 9f, 5.5f), OvalSpec(128f, 118f, 9f, 5.5f)),
    flame = FlameSpec(
        path = "M100 52 C107 64 118 72 117 83 C116 92 108 97 100 97 C92 97 84 92 83 83 C82 72 93 64 100 52 Z",
        base = Offset(100f, 97f),
        coloredAbove = 96f,
        color = Sun,
        drainedColor = EmberCoreDrained,
    ),
    bodyColor = EmberCoral,
    bodyEdgeColor = EmberCoralEdge,
    drainedColor = PetGrey,
    earInnerColor = PetPink,
    cheekColor = EmberCheek,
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
    sweatAnchor = Offset(150f, 78f),
    sleepZAnchor = Offset(150f, 40f),
    sleepZStep = Offset(16f, -18f),
    // Bun's rule: the mirror of the right anchor, 11 further out and 6 lower.
    sleepZAnchorLeft = Offset(39f, 46f),
    // HEAD over the flame's tip.
    accessoryAnchors = AccessorySpecs.DefaultAnchors + (AccessorySlot.HEAD to AccessoryAnchor(Offset(100f, 50f), scale = 0.9f)),
    // Its tap chirps and sigh (B2): a bright little flame: a touch higher than Bun
    voice = 1.15f,
)
