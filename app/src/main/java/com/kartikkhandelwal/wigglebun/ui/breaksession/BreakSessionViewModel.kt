package com.kartikkhandelwal.wigglebun.ui.breaksession

import com.kartikkhandelwal.wigglebun.domain.rewards.RewardRules
import com.kartikkhandelwal.wigglebun.feedback.FeelEvents
import com.kartikkhandelwal.wigglebun.feedback.FeelEvent
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kartikkhandelwal.wigglebun.data.repo.BreakDoneResult
import com.kartikkhandelwal.wigglebun.data.repo.PetRepository
import com.kartikkhandelwal.wigglebun.data.repo.RecordBreakDone
import com.kartikkhandelwal.wigglebun.data.repo.SitRepository
import com.kartikkhandelwal.wigglebun.data.repo.WalletRepository
import com.kartikkhandelwal.wigglebun.data.time.ElapsedClock
import com.kartikkhandelwal.wigglebun.domain.model.ActivePet
import com.kartikkhandelwal.wigglebun.domain.model.BreakType
import com.kartikkhandelwal.wigglebun.domain.model.AccessoryId
import com.kartikkhandelwal.wigglebun.domain.model.PetId
import com.kartikkhandelwal.wigglebun.domain.rewards.PetPrices
import com.kartikkhandelwal.wigglebun.domain.session.SessionTimer
import com.kartikkhandelwal.wigglebun.ui.navigation.BreakSessionRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/** The countdown only redraws this often; the time itself always comes from [ElapsedClock]. */
private const val TICK_MILLIS = 100L
private const val MILLIS_PER_MINUTE = 60_000L
private const val START_ENERGY_TIMEOUT_MILLIS = 2_000L
private const val KEY_START_FELT = "start_felt"

@HiltViewModel
class BreakSessionViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val recordBreakDone: RecordBreakDone,
    private val elapsed: ElapsedClock,
    private val petRepository: PetRepository,
    private val wallet: WalletRepository,
    private val sitRepository: SitRepository,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<BreakSessionRoute>()
    val type: BreakType = route.breakType

    private var timer = SessionTimer.start(
        totalMillis = type.durationMinutes * MILLIS_PER_MINUTE,
        stepCount = type.sessionSteps().size,
        now = elapsed.nowMillis(),
    )
    private var pet: ActivePet? = null
    private var result: BreakDoneResult? = null
    private var nextPet: NextPetHint? = null

    /** The pet's energy when the session began; null until read, and the pet isn't drawn before. */
    private var startEnergy: Float? = null
    private var completing = false

    /** The last step a pop was sent for; the first step starts without one. */
    private var announcedStep = 0

    private val _state = MutableStateFlow(sessionUiState(type, null, timer, elapsed.nowMillis(), result, nextPet))
    val state: StateFlow<BreakSessionUiState> = _state.asStateFlow()

    /** Start, step and celebration feedback, played once by the route ([ConsumeFeel]). */
    private val feelEvents = FeelEvents()
    val feel = feelEvents.flow

    init {
        // Once per session, even across process restore: the flag lives in the SavedStateHandle,
        // so a recreated ViewModel does not announce the start again.
        if (savedStateHandle.get<Boolean>(KEY_START_FELT) != true) {
            savedStateHandle[KEY_START_FELT] = true
            feelEvents.send(FeelEvent.BreakStarted)
        }
        viewModelScope.launch {
            // What sitting has drained the pet to is where its colour starts to come back.
            // Outside work hours that is full, so there is nothing to bring back. Onboarding's
            // first stretch always starts drained: the wake-up has just said they sat too long,
            // and the fill shows the core idea before the paywall.
            startEnergy = if (route.startDrained) {
                SESSION_START_ENERGY
            } else {
                withTimeoutOrNull(START_ENERGY_TIMEOUT_MILLIS) { sitRepository.status.filterNotNull().first().energy }
                    ?: SESSION_START_ENERGY
            }
            publish()
        }
        viewModelScope.launch {
            petRepository.activePet.collect {
                pet = it
                publish()
            }
        }
        viewModelScope.launch {
            // Tick only while the screen is collecting (collectAsStateWithLifecycle stops at
            // ON_STOP), so a pocketed 2-min walk doesn't redraw 10× a second in the background.
            // The timer is elapsed-time based, so the first tick on return shows the real time.
            _state.subscriptionCount.collectLatest { subscribers ->
                while (subscribers > 0) {
                    delay(TICK_MILLIS)
                    if (timer.isRunning && result == null) publish()
                }
            }
        }
    }

    fun togglePause() {
        val now = elapsed.nowMillis()
        timer = if (timer.isRunning) timer.pause(now) else timer.resume(now)
        publish(now)
    }

    fun nextStep() {
        val now = elapsed.nowMillis()
        timer = timer.next(now)
        publish(now)
    }

    /**
     * The app went to the background (ON_STOP). Sessions pause, except the 2-min walk: people
     * pocket the phone and lock the screen to walk. Its timer is elapsed-time based, so on return
     * it shows the real remaining time (or the last step at 0:00 with Done).
     */
    fun onBackground() {
        if (type == BreakType.WALK || result != null) return
        val now = elapsed.nowMillis()
        timer = timer.pause(now)
        publish(now)
    }

    /** Close (X) or Back mid-session: nothing is logged or paid and the sit timer is untouched. */
    fun close() {
        val now = elapsed.nowMillis()
        timer = timer.pause(now)
        publish(now)
    }

    /** The one place a session completes: log, reset the sit timer, pay (once), then celebrate. */
    fun done() {
        if (completing) return
        completing = true
        val now = elapsed.nowMillis()
        timer = timer.pause(now)
        publish(now)
        viewModelScope.launch {
            val done = recordBreakDone(type)
            // The celebration's "save up for Pip" line, read after the payment so it is current.
            nextPet = if (done.sparksEarned > 0) nextPetHint() else null
            result = done
            publish()
            // After the break is logged and paid, once (completing is guarded above).
            feelEvents.send(
                FeelEvent.Celebrated(
                    breakKey = Any(),
                    sparksGranted = done.sparksEarned + done.bonuses.sumOf { it.bonus },
                    streakMilestone = done.bonuses.any(RewardRules::isLifetimeMilestone),
                ),
            )
        }
    }

    private fun publish(now: Long = elapsed.nowMillis()) {
        timer = timer.advance(now)
        // One pop per step change, however it came (time up, Next, or a pause that found the time
        // up), never per tick. Steps the walk ran through in the background are announced once,
        // when the screen looks again.
        if (timer.stepIndex > announcedStep) {
            announcedStep = timer.stepIndex
            if (result == null) feelEvents.send(FeelEvent.StepChanged(timer.stepIndex))
        }
        val energy = startEnergy
        // The pet waits for its starting energy, so it never flashes at the wrong colour first.
        _state.value = sessionUiState(type, if (energy == null) null else pet, timer, now, result, nextPet, energy ?: SESSION_START_ENERGY)
    }

    /**
     * The cheapest pet not adopted yet and whether the sparks already cover it. With every pet
     * adopted, the accessories are what is left to save up for; null once those are owned too.
     */
    private suspend fun nextPetHint(): NextPetHint? {
        val owned = petRepository.owned.first()
        val sparks = wallet.balance.first()
        // Only pets sparks can buy: a streak pet (Ember) isn't saved up for.
        val next = PetId.entries.filter { it !in owned }.mapNotNull { id -> PetPrices.of(id)?.let { id to it } }.minByOrNull { it.second }
        if (next != null) {
            val (id, price) = next
            return NextPetHint(id, price, affordable = sparks >= price)
        }
        val ownedAccessories = petRepository.ownedAccessories.first()
        return if (AccessoryId.entries.any { it !in ownedAccessories }) NextPetHint(id = null) else null
    }
}
