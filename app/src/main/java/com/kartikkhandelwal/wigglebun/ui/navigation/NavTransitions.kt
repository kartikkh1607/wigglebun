package com.kartikkhandelwal.wigglebun.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import com.kartikkhandelwal.wigglebun.ui.motion.Motion

/**
 * How screens come and go (motion PR 5), like iOS: a direction tells you where you are.
 *
 * - Tabs swap with a very short fade, close to iOS's instant tab switch.
 * - A break session and the paywall rise from the bottom like a sheet and go back down; the
 *   screen under them shrinks a little behind them ([UNDER_SHEET_SCALE]) and grows back.
 * - Onboarding steps push sideways; the step you leave slides a third of the way ([PARALLAX]).
 *
 * The pop transitions mirror the push, so on Android 16 the predictive back swipe (on by default
 * for apps that target API 36) drags the screen with the finger. Every spring and tween follows
 * the system animation scale, so with "Remove animations" screens swap at once, as before.
 */
private const val TAB_FADE_MILLIS = 120
private const val UNDER_SHEET_SCALE = 0.94f
private const val PARALLAX = 3

private fun NavBackStackEntry.isSheet(): Boolean =
    destination.hasRoute(BreakSessionRoute::class) || destination.hasRoute(PremiumPaywallRoute::class)

private val tabFadeIn: EnterTransition = fadeIn(tween(TAB_FADE_MILLIS, easing = FastOutSlowInEasing))
private val tabFadeOut: ExitTransition = fadeOut(tween(TAB_FADE_MILLIS, easing = FastOutSlowInEasing))

private val sheetIn: EnterTransition =
    slideInVertically(Motion.smooth(IntOffset.VisibilityThreshold)) { height -> height }
private val sheetOut: ExitTransition =
    slideOutVertically(Motion.smooth(IntOffset.VisibilityThreshold)) { height -> height }
private val underSheetOut: ExitTransition = scaleOut(Motion.smooth(), targetScale = UNDER_SHEET_SCALE)
private val underSheetIn: EnterTransition = scaleIn(Motion.smooth(), initialScale = UNDER_SHEET_SCALE)

// --- The app (WigglebunNavHost) --------------------------------------------------------------

internal val appEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    if (targetState.isSheet()) sheetIn else tabFadeIn
}

internal val appExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    if (targetState.isSheet()) underSheetOut else tabFadeOut
}

internal val appPopEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    if (initialState.isSheet()) underSheetIn else tabFadeIn
}

internal val appPopExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    if (initialState.isSheet()) sheetOut else tabFadeOut
}

// --- Onboarding (OnboardingFlow) -------------------------------------------------------------

internal val stepEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    slideIntoContainer(SlideDirection.Start, Motion.smooth(IntOffset.VisibilityThreshold))
}

internal val stepExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    slideOutOfContainer(SlideDirection.Start, Motion.smooth(IntOffset.VisibilityThreshold)) { full -> full / PARALLAX }
}

internal val stepPopEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    slideIntoContainer(SlideDirection.End, Motion.smooth(IntOffset.VisibilityThreshold)) { full -> full / PARALLAX }
}

internal val stepPopExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    slideOutOfContainer(SlideDirection.End, Motion.smooth(IntOffset.VisibilityThreshold))
}
