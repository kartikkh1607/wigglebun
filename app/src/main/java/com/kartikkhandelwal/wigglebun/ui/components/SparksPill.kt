package com.kartikkhandelwal.wigglebun.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay
import com.kartikkhandelwal.wigglebun.R
import com.kartikkhandelwal.wigglebun.feedback.LocalFeel
import com.kartikkhandelwal.wigglebun.ui.motion.animationsEnabled
import com.kartikkhandelwal.wigglebun.ui.theme.Card
import com.kartikkhandelwal.wigglebun.ui.theme.Dimens
import com.kartikkhandelwal.wigglebun.ui.theme.Ink
import com.kartikkhandelwal.wigglebun.ui.theme.LocalSurface
import com.kartikkhandelwal.wigglebun.ui.theme.WigglebunShapes
import com.kartikkhandelwal.wigglebun.ui.theme.WigglebunTextStyles

private val H = Dimens.Home

/**
 * The sparks balance pill (Main.dc.html, Collection.dc.html): white, chunky edge, star + number.
 * With [rollUp], a balance that went up since the pill last showed rolls from the old number to the
 * new one with light ticks ([rememberRollingCount]); TalkBack always reads the real balance.
 */
@Composable
fun SparksPill(
    sparks: Int,
    modifier: Modifier = Modifier,
    edgeColor: Color = LocalSurface.current.edge,
    rollUp: Boolean = false,
) {
    val description = pluralStringResource(R.plurals.cd_sparks, sparks, sparks)
    val shown = if (rollUp) rememberRollingCount(sparks) else sparks
    ChunkySurface(
        shape = WigglebunShapes.Pill,
        faceColor = Card,
        edgeColor = edgeColor,
        edgeHeight = H.TopButtonEdge,
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        Row(
            modifier = Modifier
                .height(H.SparksHeight)
                .padding(start = H.SparksPaddingStart, end = H.SparksPaddingEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(H.SparksGap),
        ) {
            SparkIcon(H.SparksIcon)
            Text(shown.toString(), style = WigglebunTextStyles.Sparks, color = Ink)
        }
    }
}

/**
 * The number to show for [target], rolling up to it whenever it grows: from the value this pill
 * last settled on, over [rollSteps] steps of [SparkRoll.STEP_MILLIS], one light tick per step.
 *
 * The settled value is saved before the roll starts, so the roll runs once per increase: never
 * again on rotation, a restored process or back navigation (Home's saved state outlives the break
 * session on top of it, which is what makes the roll happen "back on Home"). A balance that goes
 * down, or "Remove animations", shows the new number at once (with one tick when it went up).
 */
@Composable
fun rememberRollingCount(target: Int): Int {
    var settled by rememberSaveable { mutableIntStateOf(target) }
    var shown by remember { mutableIntStateOf(settled) }
    val feel = LocalFeel.current
    val animate = animationsEnabled()
    LaunchedEffect(target) {
        val from = settled
        settled = target
        if (target <= from) {
            shown = target
            return@LaunchedEffect
        }
        if (!animate) {
            shown = target
            feel.tick()
            return@LaunchedEffect
        }
        shown = from
        delay(SparkRoll.START_DELAY_MILLIS)
        val steps = rollSteps(target - from)
        for (i in 1..steps) {
            delay(SparkRoll.STEP_MILLIS)
            shown = rollValue(from, target, i, steps)
            // The steps purr (the system's lightest tick); the last one, on the new balance, clicks.
            if (i < steps) feel.frequentTick() else feel.tick()
        }
    }
    // A spend, or "Remove animations", shows the new number in this very frame, not one frame later
    // when the effect has run; a gain shows the old number until the roll moves it.
    return if (!animate || target < shown) target else shown
}

/** The sparks roll's timing: a short wait so the eye finds the pill, then up to [MAX_STEPS] ticks. */
object SparkRoll {
    const val START_DELAY_MILLIS = 250L
    const val STEP_MILLIS = 70L
    const val MAX_STEPS = 10
}

/** How many ticks a gain of [gain] sparks rolls in: one per spark, at most [SparkRoll.MAX_STEPS]. */
fun rollSteps(gain: Int): Int = gain.coerceIn(1, SparkRoll.MAX_STEPS)

/** The number shown after [step] of [steps] ticks of a roll from [from] to [to]; the last is [to]. */
fun rollValue(from: Int, to: Int, step: Int, steps: Int): Int = from + ((to - from).toLong() * step / steps).toInt()

/**
 * The sparks star, in its own colours. [tint] draws it in one colour instead, for a Sun-coloured
 * background where the yellow star would vanish (the Adopt button).
 */
@Composable
fun SparkIcon(size: Dp, tint: Color = Color.Unspecified) {
    Icon(
        painter = painterResource(R.drawable.ic_spark),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(size),
    )
}
