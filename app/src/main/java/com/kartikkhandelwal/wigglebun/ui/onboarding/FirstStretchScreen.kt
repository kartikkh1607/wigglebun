package com.kartikkhandelwal.wigglebun.ui.onboarding

import com.kartikkhandelwal.wigglebun.feedback.FeelSound
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kartikkhandelwal.wigglebun.R
import com.kartikkhandelwal.wigglebun.domain.model.Mood
import com.kartikkhandelwal.wigglebun.ui.breaksession.SESSION_START_ENERGY
import com.kartikkhandelwal.wigglebun.ui.components.ChunkyButton
import com.kartikkhandelwal.wigglebun.ui.components.ChunkyButtonStyle
import com.kartikkhandelwal.wigglebun.ui.components.SheetPanel
import com.kartikkhandelwal.wigglebun.ui.components.SpeechBubble
import com.kartikkhandelwal.wigglebun.ui.components.StepDots
import com.kartikkhandelwal.wigglebun.ui.home.RoomScene
import com.kartikkhandelwal.wigglebun.ui.pet.PetNameSentence
import com.kartikkhandelwal.wigglebun.ui.pet.PetSpecs
import com.kartikkhandelwal.wigglebun.ui.pet.PetView
import com.kartikkhandelwal.wigglebun.ui.theme.Card
import com.kartikkhandelwal.wigglebun.ui.theme.Dimens
import com.kartikkhandelwal.wigglebun.ui.theme.Ink
import com.kartikkhandelwal.wigglebun.ui.theme.InkMuted
import com.kartikkhandelwal.wigglebun.ui.theme.OnSurface
import com.kartikkhandelwal.wigglebun.ui.theme.Surfaces
import com.kartikkhandelwal.wigglebun.ui.theme.WigglebunTheme
import com.kartikkhandelwal.wigglebun.ui.theme.balanced

private val S = Dimens.Onboarding

/**
 * The offer of the first 1-minute stretch, the "value moment" before the paywall (CLAUDE.md §5.5),
 * in the UI v2 style of the naming screen: the day room with the pet tired and drained on its rug
 * (the colour the stretch is about to bring back, [SESSION_START_ENERGY]), then the white panel
 * with the last step dot, the offer and the button. The panel always reaches the bottom of the
 * screen, so there is no empty gap under the text.
 *
 * On a short phone or with a bigger font the room shrinks first (never below
 * [Dimens.Onboarding.NameMinRoomScale]); above [Dimens.Onboarding.NameLargeFontScale] the button
 * scrolls with the panel instead of staying pinned.
 */
@Composable
fun FirstStretchScreen(
    petName: String,
    onStart: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    // The system bar's height; a parameter so a screenshot can show a phone that has one.
    statusTop: Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
) {
    val fontScale = LocalDensity.current.fontScale
    val fontShrink = (S.NameLargeFontScale / fontScale).coerceAtMost(1f)
    val fontRoomScale = fontShrink * fontShrink
    val buttonInPanel = fontScale > S.NameLargeFontScale
    val cta: @Composable () -> Unit = {
        ChunkyButton(
            text = stringResource(R.string.stretch_start),
            onClick = onStart,
            sound = FeelSound.TapSoft,
            style = ChunkyButtonStyle.Highlight,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    OnSurface(Surfaces.Home) {
        Box(modifier.fillMaxSize().background(Card)) {
            Column(Modifier.fillMaxSize()) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val viewport = maxHeight
                    val panelNeed = S.StretchPanelHeight * fontScale
                    // What the room may take once the panel has what it needs at this font size.
                    val heightScale = (viewport - panelNeed) / S.NamePanelTop
                    val roomScale = minOf(fontRoomScale, heightScale).coerceIn(S.NameMinRoomScale, 1f)
                    // A tall phone has more than the naming screen's room: the room takes it (bubble
                    // first, then a bigger pet, then plain wall), so the panel is no taller than its text.
                    val spare = (viewport - panelNeed - S.NamePanelTop * roomScale).coerceAtLeast(0.dp)
                    val bubble = spare >= S.StretchBubbleNeed && fontScale < S.NameHugeFontScale
                    val petGrowth = (if (bubble) spare - S.StretchBubbleNeed else spare)
                        .coerceAtMost(S.StretchPetMax - S.NamePetSize)
                    val roomHeight = maxOf(S.NamePanelTop * roomScale, viewport - panelNeed)
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        StretchRoom(
                            petName = petName,
                            roomScale = roomScale,
                            roomHeight = roomHeight,
                            petSize = S.NamePetSize * roomScale + petGrowth,
                            bubble = bubble,
                            statusTop = statusTop,
                        )
                        SheetPanel(Modifier.fillMaxWidth().heightIn(min = viewport - roomHeight)) {
                            StepDots(step = ONBOARDING_STEPS, count = ONBOARDING_STEPS)
                            Column(verticalArrangement = Arrangement.spacedBy(S.NameTextGap)) {
                                PetNameSentence(
                                    template = R.string.stretch_title,
                                    name = petName,
                                    style = MaterialTheme.typography.displayMedium.copy(fontSize = S.NameTitleSize).balanced(),
                                    color = Ink,
                                    modifier = Modifier.semantics { heading() },
                                )
                                Text(
                                    stringResource(R.string.stretch_body),
                                    style = MaterialTheme.typography.bodyLarge.balanced(),
                                    color = InkMuted,
                                )
                            }
                            if (buttonInPanel) Box(Modifier.padding(bottom = S.NameCtaBottom)) { cta() }
                        }
                    }
                }
                // Part of the panel: white to the bottom of the screen, under the system bar.
                if (!buttonInPanel) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(Card)
                            .navigationBarsPadding()
                            .padding(start = S.NameCtaHorizontal, end = S.NameCtaHorizontal, top = S.NameCtaTop, bottom = S.NameCtaBottom),
                    ) { cta() }
                }
            }
            OnboardingTopBar(onSkip = onSkip, onBack = onBack, modifier = Modifier.align(Alignment.TopStart).padding(top = statusTop))
        }
    }
}

/**
 * The day room (clock and shelf included, as on Home) with the pet tired on its rug and, where
 * there is room, its Home line for a tired pet in a bubble above it. The room is [roomHeight]
 * tall including the floor that carries on below it to where the panel starts (as on the naming
 * screen); extra height is plain wall. It never gets shorter than the top bar plus the pet, so the
 * pet never slides under Back or Skip.
 */
@Composable
private fun StretchRoom(petName: String, roomScale: Float, roomHeight: Dp, petSize: Dp, bubble: Boolean, statusTop: Dp) {
    val floor = (S.NamePanelTop - S.NameRoomHeight) * roomScale
    Column(Modifier.fillMaxWidth().background(Surfaces.Home.background)) {
        Box(Modifier.fillMaxWidth().heightIn(min = roomHeight - floor)) {
            RoomScene(Modifier.matchParentSize(), topInset = statusTop, roomScale = roomScale)
            Column(Modifier.fillMaxWidth().align(Alignment.BottomCenter), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(statusTop + S.TopBarTop + S.TopBarButton))
                if (bubble) {
                    SpeechBubble(stringResource(R.string.home_line_tired), Modifier.widthIn(max = S.NameBubbleWidth))
                    Spacer(Modifier.height(S.NameBubbleToPet))
                }
                PetView(
                    energy = SESSION_START_ENERGY,
                    mood = Mood.TIRED,
                    spec = PetSpecs.Bun,
                    name = petName,
                    modifier = Modifier.size(petSize),
                )
                Spacer(Modifier.height(S.NamePetFloorGap * roomScale))
            }
        }
        Spacer(Modifier.height(floor))
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun FirstStretchPreview() {
    WigglebunTheme { FirstStretchScreen("Bun", {}, {}, onBack = {}) }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun FirstStretchLongNamePreview() {
    WigglebunTheme { FirstStretchScreen("WWWWWWWWWWWW", {}, {}, onBack = {}) }
}

/** A tall phone with a status bar: the room starts under it, Back and Skip sit on the wall. */
@Preview(widthDp = 411, heightDp = 914)
@Composable
internal fun FirstStretchTallPhonePreview() {
    WigglebunTheme { FirstStretchScreen("Bun", {}, {}, onBack = {}, statusTop = 32.dp) }
}

@Preview(widthDp = 360, heightDp = 640)
@Composable
internal fun FirstStretchSmallPhonePreview() {
    WigglebunTheme { FirstStretchScreen("Bun", {}, {}, onBack = {}) }
}

@Preview(widthDp = 360, heightDp = 640, fontScale = 1.3f)
@Composable
internal fun FirstStretchSmallLargeFontPreview() {
    WigglebunTheme { FirstStretchScreen("Bun", {}, {}, onBack = {}) }
}

@Preview(widthDp = 360, heightDp = 640, fontScale = 2f)
@Composable
internal fun FirstStretchSmallHugeFontPreview() {
    WigglebunTheme { FirstStretchScreen("WWWWWWWWWWWW", {}, {}, onBack = {}) }
}
