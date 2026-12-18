package com.kartikkhandelwal.wigglebun.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import com.kartikkhandelwal.wigglebun.ui.pet.Celebration
import com.kartikkhandelwal.wigglebun.ui.pet.LocalCelebrationPicker
import com.kartikkhandelwal.wigglebun.ui.pet.firstLandingSec
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.kartikkhandelwal.wigglebun.ui.motion.animationsEnabled
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * One-shot outcomes a ViewModel reports once its work has finished. They travel in a [Channel], so
 * each is delivered to exactly one collector and then gone: not replayed on rotation, on coming
 * back to the screen, or when a state Flow emits the same value again.
 */
sealed interface FeelEvent {
    /**
     * A break was logged and paid; the celebration is on screen. [breakKey] is one per logged break.
     * [streakMilestone] is true when this break paid a lifetime streak milestone (3 / 7 / 14 / 30 days).
     */
    data class Celebrated(val breakKey: Any, val sparksGranted: Int, val streakMilestone: Boolean = false) : FeelEvent

    /** An accessory was bought or a purchase went through: the confirm tick and the `success` sound. */
    data object Success : FeelEvent

    /**
     * A pet was adopted: the confirm tick now, and the `success` jingle once its colour has filled
     * in, [jingleAfterMillis] later (at once with "Remove animations", when there is no fill).
     */
    data class Adopted(val jingleAfterMillis: Long) : FeelEvent

    /** A session just started. */
    data object BreakStarted : FeelEvent

    /** The pet's mood dropped to tired or stiff while Home is open: a short sigh, no haptic. */
    data class Sighed(val voice: Float = 1f) : FeelEvent
    /**
     * A break session moved on to its next step (its time ran out, or Next): a soft pop and a light
     * tick. Never per second: only when the step really changes. [stepIndex] is the new step.
     */
    data class StepChanged(val stepIndex: Int) : FeelEvent

    /** An action was blocked (e.g. work hours that start and end together). */
    data object Rejected : FeelEvent
}

/** A ViewModel's outbox of [FeelEvent]s. */
class FeelEvents {
    private val channel = Channel<FeelEvent>(Channel.BUFFERED)
    val flow: Flow<FeelEvent> = channel.receiveAsFlow()
    fun send(event: FeelEvent) {
        channel.trySend(event)
    }
}

/** Plays each event once, as it arrives. Put it in the route composable that owns the ViewModel. */
@Composable
fun ConsumeFeel(events: Flow<FeelEvent>) {
    val feel = LocalFeel.current
    val animate = animationsEnabled()
    val picker = LocalCelebrationPicker.current
    LaunchedEffect(events, feel) {
        events.collect { event ->
            when (event) {
                is FeelEvent.Celebrated -> {
                    feel.celebrate(event.breakKey, event.sparksGranted, event.streakMilestone)
                    if (animate) {
                        // The confirm lands with the pet's first touchdown, not before it jumps. The
                        // pet picks its celebration on its first frame in CELEBRATE, so wait for it.
                        launch {
                            withFrameNanos { }
                            withFrameNanos { }
                            val kind = picker.last ?: Celebration.DoubleHop
                            delay((kind.firstLandingSec * MILLIS_PER_SEC).toLong())
                            feel.landing()
                        }
                    } else {
                        feel.confirm()
                    }
                }
                FeelEvent.Success -> feel.confirm(FeelSound.Success)
                is FeelEvent.Adopted -> {
                    // The confirm and the jingle both come as the filled pet jumps (at once with
                    // "Remove animations", when there is no fill).
                    feel.adopted(jumpAfterMillis = if (animate) event.jingleAfterMillis else 0L)
                    feel.play(FeelSound.Success, delayMillis = if (animate) event.jingleAfterMillis else 0L)
                }
                FeelEvent.BreakStarted -> feel.play(FeelSound.BreakStart)
                is FeelEvent.StepChanged -> feel.tick(FeelSound.StepPop)
                FeelEvent.Rejected -> feel.reject()
                is FeelEvent.Sighed -> feel.play(FeelSound.Sigh, event.voice)
            }
        }
    }
}

private const val MILLIS_PER_SEC = 1000f
