package com.kartikkhandelwal.wigglebun.ui.breaksession

import android.app.Application
import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kartikkhandelwal.wigglebun.data.repo.TestDataLayer
import com.kartikkhandelwal.wigglebun.data.time.ElapsedClock
import com.kartikkhandelwal.wigglebun.domain.model.BreakOutcome
import com.kartikkhandelwal.wigglebun.domain.model.BreakType
import com.kartikkhandelwal.wigglebun.domain.model.Mood
import java.time.Instant
import com.kartikkhandelwal.wigglebun.domain.model.SparkReason
import com.kartikkhandelwal.wigglebun.domain.sitting.SittingEngine
import com.kartikkhandelwal.wigglebun.domain.model.PetId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import com.kartikkhandelwal.wigglebun.feedback.FeelEvent
import com.kartikkhandelwal.wigglebun.feedback.FeelPolicy
import com.kartikkhandelwal.wigglebun.feedback.FeelSound
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class BreakSessionViewModelTest {

    private val app = TestDataLayer(ApplicationProvider.getApplicationContext())
    private var now = 0L
    private val elapsed = ElapsedClock { now }
    private val viewModels = mutableListOf<BreakSessionViewModel>()

    @After
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
        app.close()
    }

    /**
     * The view model publishes a fresh state when the active pet first loads (DataStore, on IO;
     * up to a couple of seconds in a cold test JVM). Wait for it, so that publish happens before
     * a test moves [now] and can't show a later step at an unexpected moment.
     */
    private fun session(
        type: BreakType,
        startDrained: Boolean = false,
        handle: SavedStateHandle = SavedStateHandle(mapOf("type" to type.name, "startDrained" to startDrained)),
    ) = BreakSessionViewModel(
        savedStateHandle = handle,
        recordBreakDone = app.recordBreakDone,
        elapsed = elapsed,
        petRepository = app.pets,
        wallet = app.wallet,
        sitRepository = app.sitRepository,
    ).also { vm ->
        viewModels += vm
        waitUntil { vm.state.value.pet != null }
    }

    /** Runs main-thread work (viewModelScope) until [condition] holds; IO work resumes there. */
    private fun waitUntil(condition: () -> Boolean) {
        repeat(MAX_WAITS) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(WAIT_MILLIS)
        }
        error("Timed out")
    }

    /** What the route would play: everything the view model has sent so far, each delivered once. */
    private fun drainFeel(vm: BreakSessionViewModel): List<FeelEvent> = runBlocking {
        val events = mutableListOf<FeelEvent>()
        withTimeoutOrNull(300) { vm.feel.collect { events += it } }
        events
    }

    /** The cues' sounds, with whichever celebration sound came up named [FeelSound.Celebrate]. */
    private fun sparksSounds(event: FeelEvent.Celebrated) =
        FeelPolicy({ true }, { true }, { true }, { true }, { 0L })
            .celebrationCues(event.breakKey, event.sparksGranted)
            .map { if (it.sound in FeelPolicy.CELEBRATIONS) FeelSound.Celebrate else it.sound }

    @Test
    fun completingABreakCelebratesOnceAndSparksOnlyWhenPaid() {
        app.sittingFor(20)
        val first = session(BreakType.NECK)
        repeat(3) { first.nextStep() }
        first.done()
        first.done() // a double tap
        waitUntil { first.state.value.result != null }

        val events = drainFeel(first)
        assertEquals(listOf(FeelEvent.BreakStarted), events.filterIsInstance<FeelEvent.BreakStarted>())
        val celebrated = events.filterIsInstance<FeelEvent.Celebrated>().single()
        assertEquals(BreakType.NECK.defaultReward, celebrated.sparksGranted)
        assertEquals(listOf(FeelSound.Celebrate, FeelSound.Sparks), sparksSounds(celebrated))
        assertTrue(drainFeel(first).isEmpty()) // consumed: nothing is replayed

        // The same type again today pays nothing: still celebrates, but no sparks sound.
        val second = session(BreakType.NECK)
        repeat(3) { second.nextStep() }
        second.done()
        waitUntil { second.state.value.result != null }
        val again = drainFeel(second).filterIsInstance<FeelEvent.Celebrated>().single()
        assertEquals(0, again.sparksGranted)
        assertEquals(listOf(FeelSound.Celebrate), sparksSounds(again))
    }

    @Test
    fun recreatingTheViewModelFromTheSameStateDoesNotReplayFeedback() {
        app.sittingFor(20)
        val handle = SavedStateHandle(mapOf("type" to BreakType.NECK.name, "startDrained" to false))
        val first = session(BreakType.NECK, handle = handle)
        repeat(3) { first.nextStep() }
        first.done()
        waitUntil { first.state.value.result != null }
        // started, three step pops, celebrated
        assertEquals(5, drainFeel(first).size)

        // Process restore / recreation: same SavedStateHandle, new view model.
        val restored = session(BreakType.NECK, handle = handle)
        assertTrue(drainFeel(restored).isEmpty())
    }

    /** A pop and tick when the step changes, by Next or by its time running out; never per tick. */
    @Test
    fun eachStepChangePopsOnceAndTicksNeverDo() {
        val vm = session(BreakType.NECK)
        assertEquals(listOf(FeelEvent.BreakStarted), drainFeel(vm)) // the first step starts quietly

        vm.nextStep()
        assertEquals(listOf(FeelEvent.StepChanged(1)), drainFeel(vm))

        // Pausing, resuming and redrawing inside a step: nothing.
        now += 5_000
        vm.togglePause()
        vm.togglePause()
        assertTrue(drainFeel(vm).isEmpty())

        // The step's time runs out: the next redraw (here the pause) pops once.
        now += vm.state.value.remainingMillis
        vm.togglePause()
        assertEquals(listOf(FeelEvent.StepChanged(2)), drainFeel(vm))
        vm.togglePause()

        // Next on to each later step pops; Next on the last step does nothing, so it doesn't.
        while (!vm.state.value.isLastStep) {
            val next = vm.state.value.stepIndex + 1
            vm.nextStep()
            assertEquals(listOf(FeelEvent.StepChanged(next)), drainFeel(vm))
        }
        vm.nextStep()
        assertTrue(drainFeel(vm).isEmpty())
    }

    @Test
    fun closingMidSessionRecordsNothing() {
        val started = app.sittingFor(20)
        val vm = session(BreakType.NECK)
        now += 40_000
        vm.nextStep()
        vm.close()
        shadowOf(Looper.getMainLooper()).idle()

        assertTrue(vm.state.value.isPaused)
        assertTrue(app.logs().isEmpty())
        assertTrue(app.ledger().isEmpty())
        assertEquals(started, runBlocking { app.store.current().sitStartedAt })
    }

    @Test
    fun doneRecordsOnceAndCelebrates() {
        app.sittingFor(20)
        val vm = session(BreakType.NECK)
        repeat(3) { vm.nextStep() }
        assertTrue(vm.state.value.isLastStep)

        vm.done()
        vm.done() // a double tap must not complete twice
        waitUntil { vm.state.value.result != null }

        val state = vm.state.value
        assertEquals(Mood.CELEBRATE, state.mood)
        assertEquals(BreakType.NECK.defaultReward, state.result!!.sparksEarned)
        assertEquals(BreakType.NECK.defaultReward, app.balance())
        val log = app.logs().single()
        assertEquals(BreakType.NECK, log.type)
        assertEquals(BreakOutcome.DONE, log.outcome)
    }

    @Test
    fun theCelebrationSaysWhichPetToSaveUpFor() {
        app.sittingFor(20)
        val vm = session(BreakType.NECK)
        repeat(3) { vm.nextStep() }
        vm.done()
        waitUntil { vm.state.value.result != null }

        // 5 sparks: Pip (75) is the cheapest pet not adopted yet, and not affordable.
        assertEquals(NextPetHint(PetId.PIP, price = 75, affordable = false), vm.state.value.nextPet)
    }

    @Test
    fun theColourStartsFromWhatSittingDrainedAndFillsFromThere() {
        app.sittingFor(30) // 30 of 45 minutes: energy 1 - 30 / 54
        val vm = session(BreakType.NECK)
        val expected = SittingEngine.energyFor(sitMinutes = 30f, interval = 45)
        assertEquals(expected, vm.state.value.startEnergy, 0.02f)
        assertEquals(expected, vm.state.value.energy, 0.02f)
        assertTrue(vm.state.value.showColourChip)
        repeat(3) { vm.nextStep() }
        // Last step: not finished until its time is up, but most of the colour is back.
        assertTrue(vm.state.value.energy > expected)
    }

    @Test
    fun aPetThatBeganFullShowsNoColourChip() {
        app.sittingFor(0) // just had a break: full energy
        val vm = session(BreakType.NECK)
        assertEquals(1f, vm.state.value.startEnergy, 0.001f)
        assertFalse(vm.state.value.showColourChip)
    }

    @Test
    fun onboardingsFirstStretchStartsDrainedEvenWithAFreshSitTimer() {
        app.sittingFor(0) // the sit timer was just started: the pet is at full energy
        val vm = session(BreakType.STAND_UP, startDrained = true)
        assertEquals(SESSION_START_ENERGY, vm.state.value.startEnergy, 0.001f)
        assertEquals(0.4f, vm.state.value.energy, 0.001f)
        assertTrue(vm.state.value.showColourChip)
        // A regular break from the same sit timer starts from the pet's real (full) energy.
        val regular = session(BreakType.STAND_UP)
        assertEquals(1f, regular.state.value.startEnergy, 0.001f)
        assertFalse(regular.state.value.showColourChip)
    }

    @Test
    fun withEveryPetAdoptedTheLineSavesUpForAccessories() {
        app.sittingFor(20)
        runBlocking {
            app.wallet.award("break:test:all", 1_000, SparkReason.BREAK, Instant.now())
            PetId.entries.filter { it != PetId.Starter }.forEach { app.pets.adopt(it) }
        }
        val vm = session(BreakType.NECK)
        repeat(3) { vm.nextStep() }
        vm.done()
        waitUntil { vm.state.value.result != null }
        assertEquals(NextPetHint(id = null), vm.state.value.nextPet)
    }

    @Test
    fun aRepeatBreakThatPaysNothingHasNoSaveUpLine() {
        app.sittingFor(20)
        val first = session(BreakType.NECK)
        repeat(3) { first.nextStep() }
        first.done()
        waitUntil { first.state.value.result != null }

        val repeat = session(BreakType.NECK)
        repeat(3) { repeat.nextStep() }
        repeat.done()
        waitUntil { repeat.state.value.result != null }
        assertEquals(0, repeat.state.value.result!!.sparksEarned)
        assertEquals(null, repeat.state.value.nextPet)
    }

    @Test
    fun walkKeepsRunningInTheBackgroundOtherSessionsPause() {
        val walk = session(BreakType.WALK)
        walk.onBackground()
        assertFalse(walk.state.value.isPaused)
        now += 90_000 // pocketed for a minute and a half
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(TICK_WAIT_MILLIS))
        // Nobody is watching in the background, so nothing redraws...
        assertEquals(0, walk.state.value.stepIndex)
        // ...but the walk kept running: back on screen, the next tick shows the real time.
        val walkScreen = onScreen(walk)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(TICK_WAIT_MILLIS))
        assertEquals(1, walk.state.value.stepIndex)
        assertEquals(30_000L, walk.state.value.remainingMillis)
        walkScreen.cancel()

        val neck = session(BreakType.NECK)
        neck.onBackground()
        assertTrue(neck.state.value.isPaused)
        now += 90_000
        val neckScreen = onScreen(neck)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(TICK_WAIT_MILLIS))
        assertEquals(0, neck.state.value.stepIndex)
        assertEquals(30_000L, neck.state.value.remainingMillis)
        neckScreen.cancel()
    }

    private companion object {
        const val MAX_WAITS = 500
        const val WAIT_MILLIS = 10L
        const val TICK_WAIT_MILLIS = 250L
    }

    /** Collects the state like the screen does (collectAsStateWithLifecycle while visible). */
    private fun onScreen(vm: BreakSessionViewModel): Job = CoroutineScope(Dispatchers.Main).launch { vm.state.collect {} }
}
