package com.kartikkhandelwal.wigglebun.ui.pet

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import com.kartikkhandelwal.wigglebun.domain.model.Mood
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val NANOS_PER_SEC = 1_000_000_000f
private const val BLINK_SEC = 0.12f
private const val BLINK_MIN_GAP_SEC = 3f
private const val BLINK_MAX_GAP_SEC = 6f
private const val TWO_PI = (2 * Math.PI).toFloat()

/** Celebrate hops: two jumps of [HOP_SEC] each, starting at these times. */
private const val HOP_SEC = 0.9f
private const val SECOND_HOP_AT_SEC = 1.1f
private const val HOP_HEIGHT = 20f

/** Idle actions (A4): one every [IDLE_MIN_GAP_SEC]–[IDLE_MAX_GAP_SEC] seconds, counted from the last one's start. */
private const val IDLE_MIN_GAP_SEC = 15f
private const val IDLE_MAX_GAP_SEC = 40f
/** How far the eyes move when the pet looks aside, in viewBox units. */
private const val LOOK_X = 4.5f
/** The idle hop is a smaller version of the celebration's. */
private const val IDLE_HOP_HEIGHT = 9f
/** A back rub wiggles this far either way (degrees about the feet) and moves the arms this far. */
private const val RUB_DEG = 3f
private const val RUB_ARMS = 3f
/** A yawn stretches the body a little taller at its widest. */
private const val YAWN_STRETCH = 0.035f

/**
 * Small things a pet does now and then while it is idle on screen. [idleActionsFor] says which
 * fit a mood; [PetSpec.idleActions] which a pet can do (only a pet with ears twitches them).
 */
enum class IdleAction(val durationSec: Float) {
    LookLeft(1.8f),
    LookRight(1.8f),
    EarTwitch(0.5f),
    Hop(HOP_SEC),
    Yawn(2.2f),
    BackRub(1.8f),
}

/** Look around and twitch in any idle mood; hop only when happy, yawn when tired, rub the back when stiff. */
internal fun idleActionsFor(mood: Mood): Set<IdleAction> = when (mood) {
    Mood.HAPPY -> HappyActions
    Mood.TIRED -> TiredActions
    Mood.STIFF -> StiffActions
    Mood.STRETCH, Mood.CELEBRATE, Mood.SLEEPING -> emptySet()
}

private val HappyActions = setOf(IdleAction.LookLeft, IdleAction.LookRight, IdleAction.EarTwitch, IdleAction.Hop)
private val TiredActions = setOf(IdleAction.LookLeft, IdleAction.LookRight, IdleAction.EarTwitch, IdleAction.Yawn)
private val StiffActions = setOf(IdleAction.LookLeft, IdleAction.LookRight, IdleAction.BackRub)

/**
 * Idle motion of a pet, advanced once per frame by [step]. Only [frameNanos] is snapshot
 * state: the Canvas reads it inside its draw lambda, so each frame triggers a redraw but
 * never a recomposition. All other fields are plain floats read by [drawPet].
 *
 * A fresh instance (never stepped) is the still pose used by previews and screenshots.
 */
@Stable
internal class PetMotion(private val random: Random = Random) {
    var frameNanos by mutableLongStateOf(0L)
        private set

    /** 0..1: how far into the current breath (0 and 1 = exhaled). */
    var breathPhase = 0f
        private set
    var breathAmplitude = 0f
        private set
    var bobAmplitude = 0f
        private set

    /** 0 = eyes open, 1 = closed. */
    var blink = 0f
        private set

    var jumpY = 0f
        private set
    var jumpScaleX = 1f
        private set
    var jumpScaleY = 1f
        private set

    /** Seconds since the pet entered CELEBRATE, or -1. */
    var celebrateSec = -1f
        private set

    /** The idle action running now, or null. */
    var idleAction: IdleAction? = null
        private set

    /** Eyes moved sideways (looking aside), viewBox units. */
    var lookX = 0f
        private set

    /** The ears are flicked (the pet's twitched silhouette is drawn). */
    var earTwitch = false
        private set

    /** 0..1: how wide the yawn is; eyes close above [YAWN_EYES_CLOSED]. */
    var yawn = 0f
        private set

    /** -1..1 through a back rub: the body wiggles and the arms move with it. */
    var rub = 0f
        private set

    /** Eyes squeezed (> <) for the relief of a back rub. */
    var squeeze = false
        private set

    val rubDeg: Float get() = RUB_DEG * rub
    val armsDx: Float get() = RUB_ARMS * rub
    val armsDy: Float get() = -RUB_ARMS * abs(rub)
    val yawnStretch: Float get() = YAWN_STRETCH * yawn

    /** Free-running seconds for looping extras (z's, sweat). Wraps every hour. */
    var loopSec = 0f
        private set

    private var lastNanos = -1L
    private var startNanos = 0L
    private var nextBlinkAt = 0L
    private var blinkStartedAt = -1L
    private var celebrateStartedAt = -1L
    private var lastMood: Mood? = null
    private var nextIdleAt = 0L
    private var idleStartedAt = -1L
    private var lastIdleAction: IdleAction? = null

    /** 0 → 1 → 0 over one breath, eased (cosine). */
    val breath: Float get() = 0.5f - 0.5f * cos(TWO_PI * breathPhase)

    /**
     * @param petActions the idle actions this pet can do ([PetSpec.idleActions]).
     * @param posed a break-session pose is shown: no idle actions while the pet is doing a move.
     */
    fun step(
        nanos: Long,
        mood: Mood,
        spec: MoodSpec,
        petActions: Set<IdleAction> = emptySet(),
        posed: Boolean = false,
    ) {
        if (lastNanos < 0) {
            lastNanos = nanos
            startNanos = nanos
            breathAmplitude = spec.breathAmplitude
            bobAmplitude = spec.bobAmplitude
            nextBlinkAt = nanos + randomBlinkGap()
            nextIdleAt = nanos + randomIdleGap()
        }
        // Clamp so a long pause (app in background) doesn't make the pet lurch.
        val dt = ((nanos - lastNanos) / NANOS_PER_SEC).coerceIn(0f, 0.1f)
        lastNanos = nanos

        // Accumulate phase so a mood change alters the speed without jumping mid-breath,
        // and ease amplitudes towards the new mood.
        breathPhase = (breathPhase + dt / spec.breathPeriodSec) % 1f
        val ease = min(1f, dt * 3f)
        breathAmplitude += (spec.breathAmplitude - breathAmplitude) * ease
        bobAmplitude += (spec.bobAmplitude - bobAmplitude) * ease

        stepBlink(nanos, spec)

        if (mood != lastMood) {
            celebrateStartedAt = if (mood == Mood.CELEBRATE) nanos else -1L
            lastMood = mood
        }
        celebrateSec = if (celebrateStartedAt >= 0) (nanos - celebrateStartedAt) / NANOS_PER_SEC else -1f
        stepIdle(nanos, mood, petActions, posed)
        stepJump()

        loopSec = ((nanos - startNanos) / NANOS_PER_SEC) % 3600f
        frameNanos = nanos
    }

    private fun stepBlink(nanos: Long, spec: MoodSpec) {
        if (spec.blinks && spec.eyes == EyeShape.Dots && nanos >= nextBlinkAt) {
            blinkStartedAt = nanos
            nextBlinkAt = nanos + randomBlinkGap()
        }
        blink = if (blinkStartedAt >= 0) {
            val t = (nanos - blinkStartedAt) / NANOS_PER_SEC / BLINK_SEC
            if (t >= 1f) {
                blinkStartedAt = -1L
                0f
            } else {
                1f - abs(2f * t - 1f) // close then open
            }
        } else {
            0f
        }
    }

    /**
     * Starts an idle action when one is due and the mood has any (never twice the same in a row
     * when there is a choice), and moves the running one on. A mood change or a pose stops it.
     */
    private fun stepIdle(nanos: Long, mood: Mood, petActions: Set<IdleAction>, posed: Boolean) {
        val fitting = idleActionsFor(mood)
        val running = idleAction
        if (running != null && (posed || running !in fitting)) endIdle()
        if (idleAction == null && nanos >= nextIdleAt) {
            nextIdleAt = nanos + randomIdleGap()
            if (!posed) {
                // Allocates, but only when an action starts (every 15 s or more), never per frame.
                val choices = fitting.filter { it in petActions }
                val fresh = choices.filter { it != lastIdleAction }.ifEmpty { choices }
                if (fresh.isNotEmpty()) {
                    val action = fresh[random.nextInt(fresh.size)]
                    idleAction = action
                    lastIdleAction = action
                    idleStartedAt = nanos
                }
            }
        }
        val action = idleAction ?: return
        val t = (nanos - idleStartedAt) / NANOS_PER_SEC / action.durationSec
        if (t >= 1f) endIdle() else applyIdle(action, t)
    }

    private fun endIdle() {
        idleAction = null
        idleStartedAt = -1L
        lookX = 0f
        earTwitch = false
        yawn = 0f
        rub = 0f
        squeeze = false
    }

    /** The idle outputs [t] (0..1) of the way through [action]. */
    private fun applyIdle(action: IdleAction, t: Float) {
        lookX = 0f
        earTwitch = false
        yawn = 0f
        rub = 0f
        squeeze = false
        when (action) {
            IdleAction.LookLeft, IdleAction.LookRight -> {
                val side = if (action == IdleAction.LookLeft) -1f else 1f
                lookX = side * LOOK_X * holdEnvelope(t, 0.15f)
            }
            // Two quick flicks.
            IdleAction.EarTwitch -> earTwitch = t < 0.2f || (t >= 0.45f && t < 0.65f)
            IdleAction.Yawn -> yawn = holdEnvelope(t, 0.3f)
            IdleAction.BackRub -> {
                rub = sin(3f * TWO_PI * t) * sin(PI_F * t)
                squeeze = t > 0.1f && t < 0.9f
            }
            IdleAction.Hop -> Unit // drawn by stepJump
        }
    }

    /** Preview and screenshot frames: the pet [t] of the way through [action], with no frame loop. */
    fun showIdleFrame(action: IdleAction, t: Float) {
        idleAction = action
        applyIdle(action, t)
        if (action == IdleAction.Hop) hop(t * HOP_SEC, IDLE_HOP_HEIGHT)
    }

    /** Squash and stretch hops (CLAUDE.md §7): 1.1×0.85 → 0.92×1.1 → 1×1. */
    private fun stepJump() {
        val c = celebrateSec
        val u = when {
            c < 0f -> -1f
            c < HOP_SEC -> c
            c >= SECOND_HOP_AT_SEC && c < SECOND_HOP_AT_SEC + HOP_SEC -> c - SECOND_HOP_AT_SEC
            else -> -1f
        }
        if (u >= 0f) {
            hop(u, HOP_HEIGHT)
            return
        }
        val idle = idleAction
        if (idle == IdleAction.Hop && idleStartedAt >= 0) {
            hop((lastNanos - idleStartedAt) / NANOS_PER_SEC, IDLE_HOP_HEIGHT)
            return
        }
        hop(-1f, HOP_HEIGHT)
    }

    /** One hop [u] seconds in (negative: standing), [height] viewBox units high. */
    private fun hop(u: Float, height: Float) {
        if (u < 0f || u >= HOP_SEC) {
            jumpY = 0f
            jumpScaleX = 1f
            jumpScaleY = 1f
            return
        }
        when {
            u < 0.12f -> { // crouch
                val t = u / 0.12f
                jumpY = 0f
                jumpScaleX = lerp(1f, 1.1f, t)
                jumpScaleY = lerp(1f, 0.85f, t)
            }
            u < 0.45f -> { // launch: stretch tall, rise, then relax at the top
                val t = (u - 0.12f) / 0.33f
                jumpY = -height * (1f - (1f - t) * (1f - t))
                val stretch = min(1f, t * 3f)
                val relax = ((t - 0.5f) / 0.5f).coerceIn(0f, 1f)
                jumpScaleX = lerp(lerp(1.1f, 0.92f, stretch), 1f, relax)
                jumpScaleY = lerp(lerp(0.85f, 1.1f, stretch), 1f, relax)
            }
            u < 0.70f -> { // fall
                val t = (u - 0.45f) / 0.25f
                jumpY = -height * (1f - t * t)
                jumpScaleX = lerp(1f, 0.96f, t)
                jumpScaleY = lerp(1f, 1.06f, t)
            }
            else -> { // land: squash, then wobble back to 1×1
                val t = ((u - 0.70f) / (HOP_SEC - 0.70f)).coerceIn(0f, 1f)
                val wobble = (1f - t) * cos(TWO_PI * t)
                jumpY = 0f
                jumpScaleX = 1f + 0.1f * wobble
                jumpScaleY = 1f - 0.12f * wobble
            }
        }
    }

    private fun randomBlinkGap(): Long {
        val sec = BLINK_MIN_GAP_SEC + random.nextFloat() * (BLINK_MAX_GAP_SEC - BLINK_MIN_GAP_SEC)
        return (sec * NANOS_PER_SEC).toLong()
    }

    private fun randomIdleGap(): Long {
        val sec = IDLE_MIN_GAP_SEC + random.nextFloat() * (IDLE_MAX_GAP_SEC - IDLE_MIN_GAP_SEC)
        return (sec * NANOS_PER_SEC).toLong()
    }
}

/** Eyes close once a yawn is this wide. */
internal const val YAWN_EYES_CLOSED = 0.2f

private const val PI_F = Math.PI.toFloat()

/** 0 → 1 over the first [edge] of t, 1 in the middle, back to 0 over the last [edge], eased. */
private fun holdEnvelope(t: Float, edge: Float): Float {
    val x = when {
        t < edge -> t / edge
        t > 1f - edge -> (1f - t) / edge
        else -> 1f
    }.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

internal fun lerp(start: Float, stop: Float, fraction: Float): Float = start + (stop - start) * fraction
