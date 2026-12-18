package com.kartikkhandelwal.wigglebun.ui.pet

import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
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

/** A spin: one higher, slower hop with a full turn in the air. */
private const val SPIN_HEIGHT = 30f
private const val SPIN_STRETCH = 1.4f
/** A wave: two small hops while one arm waves (up, out, up, out) and the body sways. */
private const val WAVE_SEC = 2.2f
private const val WAVE_HOP_HEIGHT = 8f
private const val WAVE_SWAY_DEG = 5f
private const val WAVE_FLAPS_PER_SEC = 3f
/** A big hop: one slow, high hop with a long hang. */
private const val BIG_HOP_HEIGHT = 34f
private const val BIG_HOP_STRETCH = 1.6f

/** The ways a pet celebrates a break (A7). Every one lands before CELEBRATE's 3 s are up. */
enum class Celebration { DoubleHop, Spin, Wave, BigHop }

/** Where a hop touches down on its own clock: crouch, launch and fall are over by here (see `hop`). */
private const val LANDING_U = 0.70f

/**
 * Seconds from the start of this celebration to its first touchdown. The break's confirm haptic
 * fires then, so the buzz lands with the pet instead of before it jumps (motion PR 3).
 */
val Celebration.firstLandingSec: Float
    get() = when (this) {
        Celebration.DoubleHop, Celebration.Wave -> LANDING_U
        Celebration.Spin -> LANDING_U * SPIN_STRETCH
        Celebration.BigHop -> LANDING_U * BIG_HOP_STRETCH
    }

/**
 * Picks the next [Celebration] at random, never the one picked last time. [Shared] remembers the
 * last pick for the whole app, so two breaks in a row look different even on different screens.
 */
class CelebrationPicker(
    private val random: Random = Random,
    /** Only these kinds; a test pins one so its frames don't depend on chance. */
    private val kinds: List<Celebration> = Celebration.entries,
) {
    var last: Celebration? = null
        private set

    fun next(): Celebration {
        val choices = kinds.filter { it != last }.ifEmpty { kinds }
        return choices[random.nextInt(choices.size)].also { last = it }
    }

    companion object {
        val Shared = CelebrationPicker()
    }
}

/**
 * The picker every [PetView] celebrates with: [CelebrationPicker.Shared] in the app. A screenshot
 * test of a live celebration provides one that always picks the same kind.
 */
val LocalCelebrationPicker = staticCompositionLocalOf { CelebrationPicker.Shared }

/** Idle actions (A4): one every [IDLE_MIN_GAP_SEC]–[IDLE_MAX_GAP_SEC] seconds, counted from the last one's start. */
private const val IDLE_MIN_GAP_SEC = 15f
private const val IDLE_MAX_GAP_SEC = 40f
/** How far the eyes move when the pet looks aside, in viewBox units. */
private const val LOOK_X = 6.5f
/** A hop when a break is done on Home: between the idle hop and the celebration's. */
private const val REACTION_HOP_HEIGHT = 13f
/** The idle hop is a smaller version of the celebration's. */
private const val IDLE_HOP_HEIGHT = 9f
/** A back rub wiggles this far either way (degrees about the feet) and moves the arms this far. */
private const val RUB_DEG = 3f
private const val RUB_ARMS = 3f
/** How far the eyes go when the pet looks at something on screen ([PetMotion.step]'s lookAt), viewBox units. */
private const val GAZE_X = 6.5f
private const val GAZE_Y = 4f
/** How fast the eyes follow a look target (per second; about 150 ms to get there). */
private const val GAZE_SPEED = 14f

/** A sigh: the body sinks a little and comes back (Home, mood dropping). */
private const val SIGH_SEC = 1.1f
private const val SIGH_SINK = 0.035f
/** A greeting: arms up in a stretch, then a yawn. */
private const val GREET_STRETCH_SEC = 1.2f
private const val GREET_YAWN_SEC = 2.2f
private const val GREET_STRETCH = 0.04f

/** A cheer: arms up, ^ ^ eyes and a quick stretch, the greeting's stretch without the yawn (D2). */
private const val CHEER_SEC = 0.7f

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
internal class PetMotion(
    private val random: Random = Random,
    private val celebrations: CelebrationPicker = CelebrationPicker.Shared,
) {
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

    /** How the pet celebrates this time; picked each time it enters CELEBRATE. */
    var celebration = Celebration.DoubleHop
        private set

    /** A spin's turn, degrees about the body's middle (0 otherwise). */
    var spinDeg = 0f
        private set

    /** A wave's sway, degrees about the feet (0 otherwise). */
    var swayDeg = 0f
        private set

    /** A wave's waving arms, or null. */
    var waveArms: ArmPose? = null
        private set

    /** A one-off wave or cheer outside a celebration has the eyes ^ ^ (true only while it runs). */
    var happyEyes = false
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

    /** Where the eyes look because something on screen has the pet's attention (eased), viewBox units. */
    var gazeX = 0f
        private set
    var gazeY = 0f
        private set

    /** The eyes' offset as drawn: a look target wins over an idle glance. */
    val eyeDx: Float get() = if (gazing) gazeX else lookX + gazeX
    val eyeDy: Float get() = gazeY
    private var gazing = false

    /** The ears are flicked (the pet's twitched silhouette is drawn). */
    var earTwitch = false
        private set

    /** 0..1: how wide the yawn is; eyes close above [YAWN_EYES_CLOSED]. */
    var yawn = 0f
        private set

    /** -1..1 through a back rub: the body wiggles and the arms move with it. */
    var rub = 0f
        private set

    /** 0..1 through a sigh's sink (body a little shorter). */
    var sigh = 0f
        private set

    /** Arms up for a greeting's stretch. */
    var greetArmsUp = false
        private set

    /** 0..1: how far a greeting's stretch has the body up. */
    var greetStretch = 0f
        private set

    /** Body scale from moments: taller while stretching or yawning, shorter while sighing. */
    val momentStretch: Float get() = YAWN_STRETCH * yawn + GREET_STRETCH * greetStretch - SIGH_SINK * sigh

    /** Eyes squeezed (> <) for the relief of a back rub. */
    var squeeze = false
        private set

    val rubDeg: Float get() = RUB_DEG * rub
    val armsDx: Float get() = RUB_ARMS * rub
    val armsDy: Float get() = -RUB_ARMS * abs(rub)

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
    private var hopRequested = false
    private var sighRequested = false
    private var greetRequested = false
    private var sighAt = -1L
    private var greetAt = -1L
    private var reactionHopAt = -1L
    private var waveRequested = false
    private var waveAt = -1L
    private var cheerRequested = false
    private var cheerAt = -1L
    private var requestedIdle: IdleAction? = null

    /**
     * A one-shot move is asked for or still playing (a reaction hop, a sigh, a greeting, a wave or
     * a cheer). A pet without its idle loop ([PetView]'s idle = false) runs frames only while this
     * is true, then stands still again.
     */
    val busy: Boolean
        get() = hopRequested || sighRequested || greetRequested || waveRequested || cheerRequested ||
            requestedIdle != null || reactionHopAt >= 0 || sighAt >= 0 || greetAt >= 0 || waveAt >= 0 || cheerAt >= 0

    /** 0 → 1 → 0 over one breath, eased (cosine). */
    val breath: Float get() = 0.5f - 0.5f * cos(TWO_PI * breathPhase)

    /**
     * @param petActions the idle actions this pet can do ([PetSpec.idleActions]).
     * @param posed a break-session pose is shown: no idle actions while the pet is doing a move.
     * @param lookAt where something has the pet's attention, as a direction (-1..1 each way, y down),
     *   or [Offset.Unspecified]: the eyes ease there and back.
     * @param idle false: no breathing, bob, blinking or idle actions, only the one-shot moves asked
     *   for (Settings, D2). The pet holds its still pose between them.
     */
    fun step(
        nanos: Long,
        mood: Mood,
        spec: MoodSpec,
        petActions: Set<IdleAction> = emptySet(),
        posed: Boolean = false,
        lookAt: Offset = Offset.Unspecified,
        idle: Boolean = true,
    ) {
        if (lastNanos < 0) {
            lastNanos = nanos
            startNanos = nanos
            breathAmplitude = if (idle) spec.breathAmplitude else 0f
            bobAmplitude = if (idle) spec.bobAmplitude else 0f
            nextBlinkAt = nanos + randomBlinkGap()
            nextIdleAt = nanos + randomIdleGap()
        }
        // Clamp so a long pause (app in background) doesn't make the pet lurch.
        val dt = ((nanos - lastNanos) / NANOS_PER_SEC).coerceIn(0f, 0.1f)
        lastNanos = nanos

        if (idle) {
            // Accumulate phase so a mood change alters the speed without jumping mid-breath,
            // and ease amplitudes towards the new mood.
            breathPhase = (breathPhase + dt / spec.breathPeriodSec) % 1f
            val ease = min(1f, dt * 3f)
            breathAmplitude += (spec.breathAmplitude - breathAmplitude) * ease
            bobAmplitude += (spec.bobAmplitude - bobAmplitude) * ease
            stepBlink(nanos, spec)
        } else {
            breathPhase = 0f
            breathAmplitude = 0f
            bobAmplitude = 0f
            blink = 0f
            blinkStartedAt = -1L
        }

        if (mood != lastMood) {
            celebrateStartedAt = if (mood == Mood.CELEBRATE) nanos else -1L
            if (mood == Mood.CELEBRATE) celebration = celebrations.next()
            lastMood = mood
        }
        celebrateSec = if (celebrateStartedAt >= 0) (nanos - celebrateStartedAt) / NANOS_PER_SEC else -1f
        // Without the idle loop no idle action starts (and none is left running).
        stepIdle(nanos, mood, if (idle) petActions else emptySet(), posed || !idle)
        stepGaze(dt, lookAt, posed)
        if (hopRequested) {
            hopRequested = false
            reactionHopAt = nanos
        }
        stepWaveRequest(nanos, posed)
        stepMoments(nanos, posed)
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
        val requested = requestedIdle
        if (requested != null) {
            requestedIdle = null
            // A tap asked for this one: it starts now (replacing a running one) if it fits the mood
            // and this pet can do it; the next random one then waits a full gap.
            if (!posed && requested in fitting && requested in petActions) {
                endIdle()
                idleAction = requested
                lastIdleAction = requested
                idleStartedAt = nanos
                nextIdleAt = nanos + randomIdleGap()
            }
        }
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

    /** The eyes follow [lookAt] (eased); with none they drift back to the middle. Not during a pose. */
    private fun stepGaze(dt: Float, lookAt: Offset, posed: Boolean) {
        gazing = lookAt.isSpecified && !posed
        val targetX = if (gazing) GAZE_X * lookAt.x.coerceIn(-1f, 1f) else 0f
        val targetY = if (gazing) GAZE_Y * lookAt.y.coerceIn(-1f, 1f) else 0f
        val ease = min(1f, dt * GAZE_SPEED)
        gazeX += (targetX - gazeX) * ease
        gazeY += (targetY - gazeY) * ease
    }

    /** A sigh on the next frame (Home: the mood just dropped). */
    fun requestSigh() {
        sighRequested = true
    }

    /** A stretch and a yawn on the next frame (Home: back after a long sit). Stops a running idle action. */
    fun requestGreet() {
        greetRequested = true
    }

    /**
     * One cheer on the next frame: arms up, ^ ^ eyes and a quick stretch over [CHEER_SEC] (Settings:
     * a setup step just turned on, or a shorter break interval, D2). Ignored during a pose.
     */
    fun requestCheer() {
        cheerRequested = true
    }

    /** Runs a requested sigh, greeting or cheer; a greeting's yawn takes over the idle yawn's outputs. */
    private fun stepMoments(nanos: Long, posed: Boolean) {
        if (sighRequested) {
            sighRequested = false
            sighAt = nanos
        }
        if (greetRequested) {
            greetRequested = false
            greetAt = nanos
            endIdle()
            // The idle action due next waits until the greeting is over.
            nextIdleAt = maxOf(nextIdleAt, nanos + ((GREET_STRETCH_SEC + GREET_YAWN_SEC) * NANOS_PER_SEC).toLong())
        }
        if (cheerRequested) {
            cheerRequested = false
            cheerAt = nanos
            endIdle()
        }
        sigh = 0f
        greetArmsUp = false
        greetStretch = 0f
        // An idle yawn sets its own; otherwise only a greeting's yawn may open the mouth.
        if (idleAction == null) yawn = 0f
        if (posed) {
            sighAt = -1L
            greetAt = -1L
            cheerAt = -1L
            return
        }
        if (cheerAt >= 0) {
            val t = (nanos - cheerAt) / NANOS_PER_SEC / CHEER_SEC
            if (t >= 1f) {
                cheerAt = -1L
            } else {
                greetArmsUp = true
                greetStretch = holdEnvelope(t, 0.3f)
            }
        }
        if (sighAt >= 0) {
            val t = (nanos - sighAt) / NANOS_PER_SEC / SIGH_SEC
            if (t >= 1f) sighAt = -1L else sigh = sin(PI_F * t)
        }
        if (greetAt >= 0) {
            val sec = (nanos - greetAt) / NANOS_PER_SEC
            applyGreet(sec)
            if (sec >= GREET_STRETCH_SEC + GREET_YAWN_SEC) greetAt = -1L
        }
    }

    /** [sec] into a greeting: arms up and the body stretched, then a yawn. */
    private fun applyGreet(sec: Float) {
        if (sec < GREET_STRETCH_SEC) {
            greetArmsUp = true
            greetStretch = holdEnvelope(sec / GREET_STRETCH_SEC, 0.3f)
        } else if (sec < GREET_STRETCH_SEC + GREET_YAWN_SEC) {
            yawn = holdEnvelope((sec - GREET_STRETCH_SEC) / GREET_YAWN_SEC, 0.3f)
        }
    }

    /** Preview frames: [sec] into a greeting, or a sigh at its deepest. */
    fun showGreetFrame(sec: Float) = applyGreet(sec)

    fun showSighFrame() {
        sigh = 1f
    }

    /**
     * One wave on the next frame, outside a celebration (the paywall says hello, D1): the
     * celebration's [Celebration.Wave] (two small hops, a waving arm, a sway; [WAVE_SEC]) with
     * ^ ^ eyes, then back to idling. It never repeats by itself. Ignored during a pose or a
     * celebration; a running idle action stops, and the next one waits until the wave is over.
     */
    fun requestWave() {
        waveRequested = true
    }

    private fun stepWaveRequest(nanos: Long, posed: Boolean) {
        if (waveRequested) {
            waveRequested = false
            if (!posed && celebrateSec < 0f) {
                waveAt = nanos
                endIdle()
                nextIdleAt = maxOf(nextIdleAt, nanos + (WAVE_SEC * NANOS_PER_SEC).toLong())
            }
        }
        if (posed) waveAt = -1L
    }

    /**
     * [action] on the next frame instead of waiting for the next random one (Home: the pet was
     * tapped). Ignored when it doesn't fit the mood ([idleActionsFor]), the pet can't do it
     * ([PetSpec.idleActions]) or a pose is shown.
     */
    fun requestIdleAction(action: IdleAction) {
        requestedIdle = action
    }

    /** One little hop on the next frame (Home: a break card was marked done). Ignored while celebrating. */
    fun requestHop() {
        hopRequested = true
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

    /** Preview and screenshot frames: eyes already on [lookAt], and [hopSec] into a reaction hop (or standing). */
    fun showReactionFrame(lookAt: Offset, hopSec: Float = -1f) {
        gazing = lookAt.isSpecified
        if (gazing) {
            gazeX = GAZE_X * lookAt.x.coerceIn(-1f, 1f)
            gazeY = GAZE_Y * lookAt.y.coerceIn(-1f, 1f)
        }
        hop(hopSec, REACTION_HOP_HEIGHT)
    }

    /** Preview and screenshot frames: the pet [t] of the way through [action], with no frame loop. */
    fun showIdleFrame(action: IdleAction, t: Float) {
        idleAction = action
        applyIdle(action, t)
        if (action == IdleAction.Hop) hop(t * HOP_SEC, IDLE_HOP_HEIGHT)
    }

    /** Squash and stretch hops (CLAUDE.md §7): 1.1×0.85 → 0.92×1.1 → 1×1. */
    private fun stepJump() {
        spinDeg = 0f
        swayDeg = 0f
        waveArms = null
        // A cheer has ^ ^ eyes for as long as it runs (set in stepMoments, just before).
        happyEyes = cheerAt >= 0
        if (celebrateSec >= 0f && celebrate(celebration, celebrateSec)) return
        if (waveAt >= 0) {
            if (celebrate(Celebration.Wave, (lastNanos - waveAt) / NANOS_PER_SEC)) {
                happyEyes = true
                return
            }
            waveAt = -1L
        }
        if (reactionHopAt >= 0) {
            val r = (lastNanos - reactionHopAt) / NANOS_PER_SEC
            if (r < HOP_SEC) {
                hop(r, REACTION_HOP_HEIGHT)
                return
            }
            reactionHopAt = -1L
        }
        val idle = idleAction
        if (idle == IdleAction.Hop && idleStartedAt >= 0) {
            hop((lastNanos - idleStartedAt) / NANOS_PER_SEC, IDLE_HOP_HEIGHT)
            return
        }
        hop(-1f, HOP_HEIGHT)
    }

    /** [sec] into a celebration of [kind]; false once it is over, so the pet stands as usual. */
    private fun celebrate(kind: Celebration, sec: Float): Boolean {
        when (kind) {
            Celebration.DoubleHop -> {
                val u = when {
                    sec < HOP_SEC -> sec
                    sec >= SECOND_HOP_AT_SEC && sec < SECOND_HOP_AT_SEC + HOP_SEC -> sec - SECOND_HOP_AT_SEC
                    else -> -1f
                }
                if (u < 0f) return false
                hop(u, HOP_HEIGHT)
            }
            Celebration.Spin -> {
                val u = sec / SPIN_STRETCH
                if (u >= HOP_SEC) return false
                hop(u, SPIN_HEIGHT)
                // One full turn while off the ground (launch to landing), eased in and out.
                val air = ((u - 0.12f) / (0.70f - 0.12f)).coerceIn(0f, 1f)
                spinDeg = 360f * (0.5f - 0.5f * cos(PI_F * air))
            }
            Celebration.Wave -> {
                if (sec >= WAVE_SEC) return false
                val half = WAVE_SEC / 2f
                val hopAt = sec % half
                hop(if (hopAt < HOP_SEC) hopAt else -1f, WAVE_HOP_HEIGHT)
                swayDeg = WAVE_SWAY_DEG * sin(PI_F * sec / WAVE_SEC) * sin(PI_F * sec * WAVE_FLAPS_PER_SEC)
                waveArms = if ((sec * WAVE_FLAPS_PER_SEC).toInt() % 2 == 0) ArmPose.ReachRight else ArmPose.Up
            }
            Celebration.BigHop -> {
                val u = sec / BIG_HOP_STRETCH
                if (u >= HOP_SEC) return false
                hop(u, BIG_HOP_HEIGHT)
            }
        }
        return true
    }

    /** Preview and screenshot frames: the middle of a cheer ([requestCheer]), arms up and ^ ^ eyes. */
    fun showCheerFrame() {
        greetArmsUp = true
        greetStretch = 1f
        happyEyes = true
    }

    /** Preview and screenshot frames: [sec] into a one-off wave ([requestWave]), with no frame loop. */
    fun showWaveFrame(sec: Float) {
        spinDeg = 0f
        swayDeg = 0f
        waveArms = null
        happyEyes = celebrate(Celebration.Wave, sec)
        if (!happyEyes) hop(-1f, HOP_HEIGHT)
    }

    /** Preview and screenshot frames: [sec] into a celebration of [kind], with no frame loop. */
    fun showCelebrationFrame(kind: Celebration, sec: Float) {
        celebration = kind
        celebrateSec = sec
        spinDeg = 0f
        swayDeg = 0f
        waveArms = null
        if (!celebrate(kind, sec)) hop(-1f, HOP_HEIGHT)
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
