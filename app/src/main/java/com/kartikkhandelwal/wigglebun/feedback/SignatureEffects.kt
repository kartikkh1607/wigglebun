package com.kartikkhandelwal.wigglebun.feedback

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.annotation.RequiresApi

/** The Android side of [Signature]: support checks and playing the composed effect (Android 12+). */
@RequiresApi(Build.VERSION_CODES.S)
internal object SignatureEffects {

    // Lint can't follow the ids through Primitive.id(), which only ever returns PRIMITIVE_* constants.
    @SuppressLint("WrongConstant")
    fun supported(vibrator: Vibrator, signature: Signature): Boolean =
        vibrator.areAllPrimitivesSupported(*signature.steps.map { it.primitive.id() }.toIntArray())

    @SuppressLint("WrongConstant") // as above: ids come from Primitive.id()
    fun play(vibrator: Vibrator, signature: Signature) {
        val composition = VibrationEffect.startComposition()
        signature.steps.forEach { composition.addPrimitive(it.primitive.id(), it.scale, it.delayMillis) }
        val effect = composition.compose()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Touch usage: follows the phone's touch-haptics intensity.
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, SONIFICATION)
        }
    }

    private val SONIFICATION: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private fun Primitive.id(): Int = when (this) {
        Primitive.Click -> VibrationEffect.Composition.PRIMITIVE_CLICK
        Primitive.LowTick -> VibrationEffect.Composition.PRIMITIVE_LOW_TICK
        Primitive.Thud -> VibrationEffect.Composition.PRIMITIVE_THUD
        Primitive.QuickRise -> VibrationEffect.Composition.PRIMITIVE_QUICK_RISE
        Primitive.SlowRise -> VibrationEffect.Composition.PRIMITIVE_SLOW_RISE
    }
}
