package com.kartikkhandelwal.wigglebun.feedback

import com.kartikkhandelwal.wigglebun.domain.model.Mood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Feel rules (CLAUDE.md §11): when sounds and haptics may fire. Pure Kotlin, no Android. */
class FeelPolicyTest {
    private var foreground = true
    private var sounds = true
    private var haptics = true
    private var ringerNormal = true
    private var now = 10_000L

    private fun policy() = FeelPolicy(
        isForeground = { foreground },
        soundsOn = { sounds },
        hapticsOn = { haptics },
        ringerNormal = { ringerNormal },
        nowMillis = { now },
    )

    @Test fun `sound plays when foreground, Sounds on and ringer normal`() {
        assertTrue(policy().maySound())
    }

    @Test fun `Sounds setting off means no sound`() {
        sounds = false
        assertFalse(policy().maySound())
    }

    @Test fun `silent or vibrate ringer means no sound`() {
        // The platform's silent and vibrate modes are both "not normal" to the policy.
        ringerNormal = false
        assertFalse(policy().maySound())
    }

    @Test fun `background means no sound`() {
        foreground = false
        assertFalse(policy().maySound())
    }

    @Test fun `haptics follow only their own setting`() {
        sounds = false
        ringerNormal = false
        foreground = false
        assertTrue(policy().mayVibrate())
        haptics = false
        assertFalse(policy().mayVibrate())
    }

    @Test fun `twenty fast Bun taps give one reaction`() {
        val p = policy()
        var reactions = 0
        repeat(20) {
            if (p.tryBunTap()) reactions++
            now += 40 // 20 taps in 800 ms
        }
        assertEquals(1, reactions)
    }

    @Test fun `Bun reacts again once the cooldown has passed`() {
        val p = policy()
        assertTrue(p.tryBunTap())
        now += FeelPolicy.BUN_TAP_COOLDOWN_MILLIS - 1
        assertFalse(p.tryBunTap())
        now += 1
        assertTrue(p.tryBunTap())
    }

    @Test fun `no sparks sound when no sparks were granted`() {
        val cues = policy().celebrationCues(breakKey = 1L, sparksGranted = 0)
        assertEquals(1, cues.size)
        assertTrue(cues.single().sound in FeelPolicy.CELEBRATIONS)
    }

    @Test fun `sparks follow the celebration by 400 ms when sparks were granted`() {
        val cues = policy().celebrationCues(breakKey = 1L, sparksGranted = 5)
        assertTrue(cues[0].sound in FeelPolicy.CELEBRATIONS)
        assertEquals(FeelSound.Sparks, cues[1].sound)
        assertEquals(0L, cues[0].delayMillis)
        assertEquals(400L, cues[1].delayMillis)
    }

    @Test fun `celebrate plays once per logged break`() {
        val p = policy()
        assertEquals(2, p.celebrationCues(breakKey = "break-7", sparksGranted = 5).size)
        // The same break reported again (recomposition, a repeated Flow emission): nothing.
        assertTrue(p.celebrationCues(breakKey = "break-7", sparksGranted = 5).isEmpty())
        // The next break celebrates again.
        assertEquals(2, p.celebrationCues(breakKey = "break-8", sparksGranted = 5).size)
    }

    @Test fun `a streak milestone adds its jingle after the celebration has ended`() {
        val cues = policy().celebrationCues(breakKey = 1L, sparksGranted = 25, streakMilestone = true)
        assertEquals(FeelSound.StreakMilestone, cues.last().sound)
        assertEquals(FeelPolicy.MILESTONE_DELAY_MILLIS, cues.last().delayMillis)
        // It starts after the longest celebration sound (1.25 s), so the two jingles never overlap.
        assertTrue(FeelPolicy.MILESTONE_DELAY_MILLIS >= 1_250L)
        assertFalse(FeelSound.Success in cues.map { it.sound })
    }

    @Test fun `no streak milestone jingle without a milestone, and none when the break is reported again`() {
        val p = policy()
        assertFalse(FeelSound.StreakMilestone in p.celebrationCues(breakKey = 1L, sparksGranted = 5).map { it.sound })
        assertTrue(p.celebrationCues(breakKey = 2L, sparksGranted = 25, streakMilestone = true).isNotEmpty())
        assertTrue(p.celebrationCues(breakKey = 2L, sparksGranted = 25, streakMilestone = true).isEmpty())
    }

    @Test fun `celebrate and success are never played together`() {
        val sounds = policy().celebrationCues(breakKey = 1L, sparksGranted = 50).map { it.sound }
        assertFalse(FeelSound.Success in sounds)
    }

    @Test fun `Bun chirp follows the mood`() {
        assertEquals(FeelSound.BunChirpBright, FeelPolicy.bunChirp(Mood.HAPPY))
        assertEquals(FeelSound.BunChirpLow, FeelPolicy.bunChirp(Mood.TIRED))
        assertEquals(FeelSound.BunChirpLow, FeelPolicy.bunChirp(Mood.STIFF))
        assertTrue(FeelSound.BunChirpLow.volume < FeelSound.BunChirpBright.volume)
    }

    @Test fun `the celebration sound is never the same twice in a row and all three take turns`() {
        val p = FeelPolicy({ true }, { true }, { true }, { true }, { now }, random = kotlin.random.Random(4))
        val sounds = (1..300).map { p.celebrationCues(breakKey = it, sparksGranted = 0).single().sound }
        sounds.zipWithNext().forEach { (a, b) -> assertTrue("$a twice", a != b) }
        assertEquals(FeelPolicy.CELEBRATIONS.toSet(), sounds.toSet())
    }

    @Test fun `a pet's voice changes the rate within SoundPool's range`() {
        assertEquals(1f, FeelPolicy.rate(FeelSound.BunChirpMid, 1f))
        assertEquals(1.3f, FeelPolicy.rate(FeelSound.BunChirpMid, 1.3f), 0.0001f)
        assertEquals(FeelPolicy.MAX_RATE, FeelPolicy.rate(FeelSound.BunChirpMid, 5f))
        assertEquals(FeelPolicy.MIN_RATE, FeelPolicy.rate(FeelSound.BunChirpMid, 0.1f))
    }

    @Test fun `a signature haptic through the Vibrator also needs the foreground`() {
        assertTrue(policy().mayVibrateDirectly())
        foreground = false
        assertFalse(policy().mayVibrateDirectly())
        foreground = true
        haptics = false
        assertFalse(policy().mayVibrateDirectly())
    }
}
