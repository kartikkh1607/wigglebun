package com.kartikkhandelwal.wigglebun.feedback

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.provider.Settings
import android.os.Vibrator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.kartikkhandelwal.wigglebun.R
import com.kartikkhandelwal.wigglebun.data.ApplicationScope
import com.kartikkhandelwal.wigglebun.data.prefs.SettingsRepository
import com.kartikkhandelwal.wigglebun.domain.model.Mood
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The only place that plays sounds (SoundPool) or performs haptics (CLAUDE.md §11 "Feel").
 * Screens never call these directly: they use [Feel] from [LocalFeel]. Callers must trigger it
 * from one-shot events (a click, a consumed ViewModel event), never from state or recomposition.
 *
 * Sounds are for the foreground app only. This class is never used from workers, receivers, the
 * widget or notifications: a sound there would play with the screen off.
 */
@Singleton
class FeelPlayer @Inject constructor(
    @ApplicationContext private val context: Context,
    settings: SettingsRepository,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val soundsOn: StateFlow<Boolean> = settings.soundsEnabled.stateIn(scope, SharingStarted.Eagerly, true)
    private val hapticsOn: StateFlow<Boolean> = settings.hapticsEnabled.stateIn(scope, SharingStarted.Eagerly, true)
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val main = Handler(Looper.getMainLooper())

    internal val policy = FeelPolicy(
        isForeground = { ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) },
        soundsOn = { soundsOn.value },
        hapticsOn = { hapticsOn.value },
        ringerNormal = { audio.ringerMode == AudioManager.RINGER_MODE_NORMAL },
        nowMillis = { SystemClock.elapsedRealtime() },
    )

    private var pool: SoundPool? = null
    private val soundIds = HashMap<FeelSound, Int>()
    private val loaded = HashSet<Int>()

    /** Loads every sound once, at app start. Until a sound has loaded, playing it is skipped silently. */
    fun preload() {
        if (pool != null) return
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val soundPool = SoundPool.Builder().setMaxStreams(MAX_STREAMS).setAudioAttributes(attributes).build()
        soundPool.setOnLoadCompleteListener { _, id, status ->
            if (status == 0) synchronized(loaded) { loaded += id }
        }
        pool = soundPool
        FeelSound.entries.forEach { soundIds[it] = soundPool.load(context, it.rawRes(), 1) }
    }

    /**
     * Plays [sound] (after [delayMillis]) if the policy allows it; never throws. [voice] is the
     * pet's voice: the sound plays that much faster (higher) or slower (lower).
     */
    fun play(sound: FeelSound, delayMillis: Long = 0, voice: Float = 1f) {
        val rate = FeelPolicy.rate(sound, voice)
        if (delayMillis > 0) {
            scope.launch {
                delay(delayMillis)
                // Checked again after the delay: the app may have gone to the background meanwhile.
                playNow(sound, rate)
            }
        } else {
            playNow(sound, rate)
        }
    }

    private fun playNow(sound: FeelSound, rate: Float) {
        if (!policy.maySound()) return
        val id = soundIds[sound] ?: return
        if (!synchronized(loaded) { id in loaded }) return
        runCatching { pool?.play(id, sound.volume, sound.volume, 1, 0, rate) }
    }

    /** The celebration's sounds, once per logged break. */
    fun celebrate(breakKey: Any, sparksGranted: Int, streakMilestone: Boolean = false) {
        policy.celebrationCues(breakKey, sparksGranted, streakMilestone).forEach { play(it.sound, it.delayMillis) }
    }

    /** A pet tap reaction, chirping in the pet's [voice]; false (and nothing played) while the 800 ms cooldown runs. */
    fun tryBunTap(haptic: HapticFeedback, mood: Mood, voice: Float = 1f): Boolean {
        if (!policy.tryBunTap()) return false
        signature(haptic, Signature.PetTap)
        play(FeelPolicy.bunChirp(mood), voice = voice)
        return true
    }

    /**
     * Whether this phone's vibrator can play the prebaked ticks the toggle and segment haptics are
     * made of (the SDK only lets us ask about [VibrationEffect.EFFECT_TICK], the same family). Some
     * phones can't (one reports no supported effects) and then drop those haptics silently, so
     * [vibrate] uses the light tick instead (see [resolveBuzz]). Asked once; "unknown" counts as
     * supported, so a phone that can't say keeps the system's own haptic. Below API 30 there is no
     * way to ask.
     */
    private val tickEffectSupported: Boolean by lazy {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return@lazy true
        val vibrator = context.getSystemService(Vibrator::class.java) ?: return@lazy true
        vibrator.areAllEffectsSupported(VibrationEffect.EFFECT_TICK) != Vibrator.VIBRATION_EFFECT_SUPPORT_NO
    }

    /**
     * A [Signature] haptic after [delayMillis] (at once for 0): the composed effect on a phone that
     * can play all of it, the signature's system fallback everywhere else. The policy is checked
     * when it fires.
     */
    internal fun signature(haptic: HapticFeedback, signature: Signature, delayMillis: Long = 0L) {
        val fire = Runnable {
            if (!policy.mayVibrate()) return@Runnable
            if (!playSignature(signature)) vibrate(haptic, signature.fallback)
        }
        if (delayMillis <= 0L) fire.run() else main.postDelayed(fire, delayMillis)
    }

    private val vibrator: Vibrator? by lazy { context.getSystemService(Vibrator::class.java) }

    /** Signatures this phone can play whole, asked once each (a composition with one missing primitive plays nothing). */
    private val playable = HashMap<Signature, Boolean>()

    /**
     * True when the signature was handled here: played, or deliberately silent because the phone's
     * Touch feedback setting is off (the Vibrator doesn't check it for us, a view's haptic does).
     * False means "use the fallback".
     */
    private fun playSignature(signature: Signature): Boolean {
        // Per-primitive support checks are only reliable from Android 12 (on 11 they always say yes).
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        if (!policy.mayVibrateDirectly()) return true
        if (!touchFeedbackOn()) return true
        val v = vibrator ?: return false
        if (!v.hasVibrator()) return false
        val canPlay = playable.getOrPut(signature) { SignatureEffects.supported(v, signature) }
        if (!canPlay) return false
        return runCatching { SignatureEffects.play(v, signature) }.isSuccess
    }

    private fun touchFeedbackOn(): Boolean =
        Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0

    /** [vibrate] after [delayMillis] (at once for 0), checking the policy again when it fires. */
    internal fun vibrateLater(haptic: HapticFeedback, wanted: Buzz, delayMillis: Long) {
        if (delayMillis <= 0L) vibrate(haptic, wanted) else main.postDelayed({ vibrate(haptic, wanted) }, delayMillis)
    }

    internal fun vibrate(haptic: HapticFeedback, wanted: Buzz) {
        if (!policy.mayVibrate()) return
        // Still the system's haptic through the view, so the phone's touch-feedback setting applies.
        val buzz = resolveBuzz(wanted, tickEffectSupported)
        when (buzz) {
            // ContextClick is the lighter of the two candidates on most phones; see the PR notes.
            Buzz.Tick -> haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            Buzz.Segment -> haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            Buzz.FrequentTick -> haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
            Buzz.ToggleOn -> haptic.performHapticFeedback(HapticFeedbackType.ToggleOn)
            Buzz.ToggleOff -> haptic.performHapticFeedback(HapticFeedbackType.ToggleOff)
            Buzz.Confirm -> haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            Buzz.Reject ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    haptic.performHapticFeedback(HapticFeedbackType.Reject)
                } else {
                    // Below API 30 Compose maps Reject to LONG_PRESS, a long buzz. Two short ticks instead.
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    main.postDelayed({ haptic.performHapticFeedback(HapticFeedbackType.ContextClick) }, REJECT_GAP_MILLIS)
                }
        }
    }

    private fun FeelSound.rawRes(): Int = when (this) {
        FeelSound.TapSoft -> R.raw.tap_soft
        FeelSound.Toggle -> R.raw.toggle
        FeelSound.BunChirpBright -> R.raw.bun_chirp_1
        FeelSound.BunChirpMid -> R.raw.bun_chirp_2
        FeelSound.BunChirpLow -> R.raw.bun_chirp_3
        FeelSound.BreakStart -> R.raw.break_start
        FeelSound.StepPop -> R.raw.step_pop
        FeelSound.Celebrate -> R.raw.celebrate
        FeelSound.Celebrate2 -> R.raw.celebrate_2
        FeelSound.Celebrate3 -> R.raw.celebrate_3
        FeelSound.Sparks -> R.raw.sparks
        FeelSound.Success -> R.raw.success
        FeelSound.StreakMilestone -> R.raw.streak_milestone
        FeelSound.Sigh -> R.raw.sigh
    }

    private companion object {
        const val MAX_STREAMS = 3
        const val REJECT_GAP_MILLIS = 90L
    }
}

internal enum class Buzz { Tick, Segment, FrequentTick, ToggleOn, ToggleOff, Confirm, Reject }

/**
 * The buzz to perform: a toggle or a segment tick falls back to the light [Buzz.Tick] (a context
 * click, never a long buzz) when the phone can't play the tick effects they are made of;
 * everything else is left as asked.
 */
internal fun resolveBuzz(buzz: Buzz, tickEffectSupported: Boolean): Buzz =
    if (buzz in NeedsTickEffect && !tickEffectSupported) Buzz.Tick else buzz

private val NeedsTickEffect = setOf(Buzz.ToggleOn, Buzz.ToggleOff, Buzz.Segment, Buzz.FrequentTick)

/**
 * What composables use. Previews and screenshot tests get [Silent], which does nothing.
 * Tick, segment and toggle are for controls the user just touched; [confirm] and [reject] are for
 * outcomes, so call them from a consumed one-shot event after the work has succeeded.
 */
@Immutable
class Feel internal constructor(private val player: FeelPlayer?, private val haptic: HapticFeedback?) {
    /** A light tick on a click, and [sound] if given (primary CTAs only). */
    fun tick(sound: FeelSound? = null) {
        val p = player ?: return
        haptic?.let { p.vibrate(it, Buzz.Tick) }
        sound?.let { p.play(it) }
    }

    /** One step of a slider or one segment of a group (a day, a tab). */
    fun segment() {
        val p = player ?: return
        haptic?.let { p.vibrate(it, Buzz.Segment) }
    }

    /**
     * One of many quick steps in a row (the sparks count rolling up): the system's lightest tick,
     * so a run of them purrs instead of tapping. End the run with [tick].
     */
    fun frequentTick() {
        val p = player ?: return
        haptic?.let { p.vibrate(it, Buzz.FrequentTick) }
    }

    fun toggle(on: Boolean, withSound: Boolean = true) {
        val p = player ?: return
        haptic?.let { p.vibrate(it, if (on) Buzz.ToggleOn else Buzz.ToggleOff) }
        if (withSound) p.play(FeelSound.Toggle)
    }

    /**
     * Something changed the app's data. Never fire it before the repository call has returned.
     * [delayMillis] times the buzz to the picture (the adopted pet's jump); the policy is checked
     * again when it fires.
     */
    fun confirm(sound: FeelSound? = null, delayMillis: Long = 0L) {
        val p = player ?: return
        haptic?.let { p.vibrateLater(it, Buzz.Confirm, delayMillis) }
        sound?.let { p.play(it, delayMillis) }
    }

    /** The pet's first touchdown in a break's celebration (a signature haptic, else Confirm). */
    fun landing() {
        val p = player ?: return
        haptic?.let { p.signature(it, Signature.Landing) }
    }

    /**
     * A pet was adopted: the adoption signature (a swell, then a thud as the pet jumps, [jumpAfterMillis]
     * from now), else Confirm on the jump. Only after the adoption succeeded.
     */
    fun adopted(jumpAfterMillis: Long) {
        val p = player ?: return
        val h = haptic ?: return
        if (jumpAfterMillis <= 0L) {
            p.signature(h, Signature.Adoption)
        } else {
            p.signature(h, Signature.Adoption, (jumpAfterMillis - ADOPTION_SWELL_LEAD_MILLIS).coerceAtLeast(0L))
        }
    }

    /** An action that was blocked. */
    fun reject() {
        val p = player ?: return
        haptic?.let { p.vibrate(it, Buzz.Reject) }
    }

    /** [sound] alone, in a pet's [voice] (1 = as recorded), [delayMillis] from now (the policy is checked again when it plays). */
    fun play(sound: FeelSound, voice: Float = 1f, delayMillis: Long = 0L) {
        player?.play(sound, delayMillis = delayMillis, voice = voice)
    }

    /** Break celebration: sounds once per [breakKey]; the sparks sound only if [sparksGranted] > 0. */
    fun celebrate(breakKey: Any, sparksGranted: Int, streakMilestone: Boolean = false) {
        player?.celebrate(breakKey, sparksGranted, streakMilestone)
    }

    /** The pet was tapped; it chirps in its [voice]. Returns false inside the cooldown, so the caller skips its squash too. */
    fun bunTap(mood: Mood, voice: Float = 1f): Boolean {
        val p = player ?: return true
        val h = haptic ?: return true
        return p.tryBunTap(h, mood, voice)
    }

    companion object {
        val Silent = Feel(null, null)
    }
}

val LocalFeel = staticCompositionLocalOf { Feel.Silent }

/** `clickable` with the light tick, for plain tappable text, chips and rows that are not a `ChunkySurface`. */
@Composable
fun Modifier.tickClickable(
    onClickLabel: String? = null,
    role: Role = Role.Button,
    onClick: () -> Unit,
): Modifier {
    val feel = LocalFeel.current
    return clickable(onClickLabel = onClickLabel, role = role) {
        feel.tick()
        onClick()
    }
}

/** Makes [Feel] available below, wrapping the host's [LocalHapticFeedback]. */
@Composable
fun ProvideFeel(player: FeelPlayer, content: @Composable () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val feel = remember(player, haptic) { Feel(player, haptic) }
    CompositionLocalProvider(LocalFeel provides feel, content = content)
}
