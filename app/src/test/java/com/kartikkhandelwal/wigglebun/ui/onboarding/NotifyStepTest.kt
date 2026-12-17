package com.kartikkhandelwal.wigglebun.ui.onboarding

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** When onboarding shows the reminders step (CLAUDE.md §6.2). */
class NotifyStepTest {

    @Test
    fun shownOnAndroid13AndUpWhileNotGranted() {
        assertTrue(needsNotificationStep(33) { false })
        assertTrue(needsNotificationStep(36) { false })
    }

    @Test
    fun skippedOnceGranted() {
        assertFalse(needsNotificationStep(33) { true })
        assertFalse(needsNotificationStep(36) { true })
    }

    /** No runtime permission below Android 13, so there's nothing to ask (and nothing is looked up). */
    @Test
    fun skippedBelowAndroid13() {
        listOf(26, 30, 32).forEach { sdk ->
            assertFalse(needsNotificationStep(sdk) { error("the permission isn't checked below Android 13") })
        }
    }
}
