package com.kartikkhandelwal.wigglebun.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import java.time.Instant
import java.time.Duration
import com.kartikkhandelwal.wigglebun.domain.sitting.SitStatus
import com.kartikkhandelwal.wigglebun.feedback.FeelEvents
import com.kartikkhandelwal.wigglebun.feedback.FeelEvent
import com.kartikkhandelwal.wigglebun.feedback.ConsumeFeel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import com.kartikkhandelwal.wigglebun.data.prefs.SettingsRepository
import com.kartikkhandelwal.wigglebun.data.repo.BreakActions
import com.kartikkhandelwal.wigglebun.data.repo.BreakRepository
import com.kartikkhandelwal.wigglebun.data.repo.PetRepository
import com.kartikkhandelwal.wigglebun.data.db.BreakLogEntity
import com.kartikkhandelwal.wigglebun.data.repo.SitRepository
import com.kartikkhandelwal.wigglebun.data.repo.StreakRepository
import com.kartikkhandelwal.wigglebun.data.repo.StreakSummary
import com.kartikkhandelwal.wigglebun.data.repo.WalletRepository
import com.kartikkhandelwal.wigglebun.data.time.AppClock
import com.kartikkhandelwal.wigglebun.domain.model.ActivePet
import com.kartikkhandelwal.wigglebun.domain.model.BreakType
import com.kartikkhandelwal.wigglebun.domain.model.Mood
import com.kartikkhandelwal.wigglebun.domain.rewards.RewardRules
import com.kartikkhandelwal.wigglebun.domain.sitting.BreakDays
import com.kartikkhandelwal.wigglebun.domain.sitting.SittingSettings
import com.kartikkhandelwal.wigglebun.ui.motion.animationsEnabled
import com.kartikkhandelwal.wigglebun.ui.pet.displayName
import com.kartikkhandelwal.wigglebun.ui.pet.spec
import com.kartikkhandelwal.wigglebun.ui.theme.Dimens
import com.kartikkhandelwal.wigglebun.ui.theme.OnSurface
import com.kartikkhandelwal.wigglebun.ui.theme.Surfaces
import com.kartikkhandelwal.wigglebun.ui.theme.WigglebunTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

private val H = Dimens.Home
private const val ENTRANCE_SETTLE_MILLIS = 400L
/** The pet keeps looking at a card this long after the finger lifts. */
private const val GLANCE_HOLD_MILLIS = 600L

/** True when a break type is done in [now] that wasn't in [seen]: the pet hops (once, whatever the count). */
internal fun newlyDone(seen: List<String>, now: List<String>): Boolean = now.any { it !in seen }

/** The break types done in [now] that weren't in [seen]: only their cards pop (D3). */
internal fun newlyDoneTypes(seen: List<String>, now: List<String>): List<String> = now.filter { it !in seen }

/**
 * Each break type's pop count (by [BreakType] ordinal), one higher for every type in [newly]. A
 * card pops each time its count goes up. A plain list of numbers, so it can be saved.
 */
internal fun bumpPops(pops: List<Int>, newly: List<String>): List<Int> =
    BreakType.entries.map { type -> pops.getOrElse(type.ordinal) { 0 } + if (type.name in newly) 1 else 0 }

@HiltViewModel
class HomeViewModel @Inject constructor(
    sitRepository: SitRepository,
    settingsRepository: SettingsRepository,
    breakRepository: BreakRepository,
    walletRepository: WalletRepository,
    petRepository: PetRepository,
    streakRepository: StreakRepository,
    private val actions: BreakActions,
    private val clock: AppClock,
) : ViewModel() {

    private val focused = MutableStateFlow<BreakType?>(null)
    private val status = sitRepository.status.filterNotNull()

    /**
     * The break day, changing at midnight, or at the shift start when work hours cross midnight
     * (see [BreakDays]), and when a change of hours moves it.
     */
    private val breakDay = combine(status, settingsRepository.dayBoundaryHistory) { st, history ->
        history to BreakDays(history, clock.zone).dayOf(st.now)
    }.distinctUntilChanged()

    private data class Day(val logs: List<BreakLogEntity>, val paid: Set<BreakType>, val streak: StreakSummary)

    /** Today's BreakLog, the types whose reward was paid today (the ledger), and the streak. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val today = combine(
        breakDay.flatMapLatest { (history, day) -> breakRepository.observeDay(BreakDays(history, clock.zone).span(day)) },
        breakDay.flatMapLatest { (_, day) ->
            walletRepository.keysStartingWith(RewardRules.breakKeysOn(day))
                .map { keys -> BreakType.entries.filter { RewardRules.breakKey(day, it) in keys }.toSet() }
        },
        streakRepository.summary,
        ::Day,
    )

    private data class Profile(val settings: SittingSettings, val pet: ActivePet, val sparks: Int, val breaks: List<BreakType>)

    private val profile = combine(
        settingsRepository.settings,
        petRepository.activePet,
        walletRepository.balance,
        settingsRepository.enabledBreaks,
        ::Profile,
    )

    /** Null until the saved state has loaded (no default pet flashing on a cold start). */
    val state: StateFlow<HomeUiState?> = combine(status, profile, today, focused) { st, (settings, pet, sparks, breaks), day, focus ->
        toHomeUiState(st, settings, pet, sparks, day.logs, focus, clock.zone, breaks, streak = day.streak, paidToday = day.paid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun openBreak(type: BreakType) {
        focused.value = type
    }

    fun closeBreak() {
        focused.value = null
    }

    private val _events = Channel<HomeEvent>(Channel.BUFFERED)

    /** One-shot navigation requests, collected by the route. */
    val events: Flow<HomeEvent> = _events.receiveAsFlow()

    /**
     * The single place a "Done" request lands (card check button, focused card, stiff CTA): it
     * opens the guided break session, which completes the break through RecordBreakDone.
     * A type already done today can be done again: it resets the timer and celebrates, but pays
     * sparks only the first time each day (CLAUDE.md §5.4).
     */
    fun requestDone(type: BreakType) {
        focused.value = null
        _events.trySend(HomeEvent.StartSession(type))
    }

    fun skipFocused() {
        val type = focused.value ?: return
        val due = state.value?.reminderDue ?: false
        focused.value = null
        viewModelScope.launch { actions.skip(type, reminderDue = due) }
    }

    fun snoozeFocused() {
        focused.value = null
        viewModelScope.launch { actions.snooze() }
    }

    /** "Take a 2-min break" (stiff CTA) starts the 2-min walk session. */
    fun takeBreak() = requestDone(BreakType.WALK)

    // ---------- Pet moments (A6): a sigh as the mood drops, a greeting back after a long sit ----------

    private val _moments = Channel<PetMoment>(Channel.BUFFERED)

    /** One-shot pet moments, played once by the route. */
    val moments: Flow<PetMoment> = _moments.receiveAsFlow()

    /** The sigh's sound, played once by the route ([ConsumeFeel]); never from the background. */
    private val feelEvents = FeelEvents()
    val feel: Flow<FeelEvent> = feelEvents.flow

    private var shown = false
    /** When Home was last hidden; null until it has been, so a fresh start counts as coming back. */
    private var hiddenAt: Instant? = null
    private var latest: SitStatus? = null
    /** Home was shown before the first reading arrived: decide the greeting on that reading. */
    private var greetPending = false

    init {
        viewModelScope.launch {
            var previous: Mood? = null
            status.collect { st ->
                latest = st
                if (greetPending) {
                    greetPending = false
                    maybeGreet(st, away = null)
                }
                // Only while Home is on screen; a change seen while away is the greeting's business.
                if (shown && PetMomentRules.sighs(previous, st.mood)) {
                    _moments.trySend(PetMoment.Sigh)
                    feelEvents.send(FeelEvent.Sighed(voice = state.value?.pet?.spec?.voice ?: 1f))
                }
                previous = st.mood
            }
        }
    }

    /** Home is on screen (ON_START): greet if it has been away a while and the pet is tired or stiff. */
    fun onHomeShown() {
        shown = true
        val st = latest
        val away = hiddenAt?.let { Duration.between(it, clock.instant()) }
        if (st == null) greetPending = away == null || away >= PetMomentRules.GREET_AWAY else maybeGreet(st, away)
    }

    /** Home left the screen (ON_STOP). */
    fun onHomeHidden() {
        shown = false
        greetPending = false
        hiddenAt = clock.instant()
    }

    private fun maybeGreet(st: SitStatus, away: Duration?) {
        if (PetMomentRules.greets(away, st.mood, st.isWorkTime)) _moments.trySend(PetMoment.Greet)
    }
}

sealed interface HomeEvent {
    data class StartSession(val type: BreakType) : HomeEvent
}

/** Navigation and debug hooks Home needs from the app shell. */
class HomeNavigation(
    val onOpenMenu: () -> Unit = {},
    val onStartBreak: (BreakType) -> Unit = {},
    val debugEntry: @Composable () -> Unit = {},
    /** The just-in-time setup card under the timer (CLAUDE.md §6.3); empty when there's none. */
    val setupPrompt: @Composable () -> Unit = {},
)

@Composable
fun HomeScreenRoute(
    navigation: HomeNavigation,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onHomeShown() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onHomeHidden() }
    ConsumeFeel(viewModel.feel)
    // Not saved: a recreated screen starts again from 0, which PetView never plays.
    var sighSignal by remember { mutableIntStateOf(0) }
    var greetSignal by remember { mutableIntStateOf(0) }
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.moments.collect { moment ->
                when (moment) {
                    PetMoment.Sigh -> sighSignal++
                    PetMoment.Greet -> greetSignal++
                }
            }
        }
    }
    LaunchedEffect(viewModel, lifecycleOwner) {
        // Only while visible, so a navigation request is never handled behind another screen.
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                when (event) {
                    is HomeEvent.StartSession -> navigation.onStartBreak(event.type)
                }
            }
        }
    }
    val loaded = state
    if (loaded == null) {
        // Only the background until the real state arrives (a few ms from DataStore).
        Box(modifier.fillMaxSize().background(Surfaces.Home.background))
        return
    }
    HomeScreen(
        state = loaded,
        onOpenMenu = navigation.onOpenMenu,
        onOpenBreak = viewModel::openBreak,
        onCheck = viewModel::requestDone,
        onTakeBreak = viewModel::takeBreak,
        sighSignal = sighSignal,
        greetSignal = greetSignal,
        modifier = modifier,
        debugEntry = navigation.debugEntry,
        setupPrompt = navigation.setupPrompt,
    )
    loaded.focus?.let { focus ->
        FocusCardDialog(onDismissRequest = viewModel::closeBreak) {
            FocusCardOverlay(
                focus = focus,
                intervalMinutes = loaded.intervalMinutes,
                workStartMinute = loaded.workStartMinute,
                workEndMinute = loaded.workEndMinute,
                onSkip = viewModel::skipFocused,
                onDone = { viewModel.requestDone(focus.type) },
                onSnooze = viewModel::snoozeFocused,
                onClose = viewModel::closeBreak,
            )
        }
    }
}

/**
 * Home (CLAUDE.md §6.3, design/ui_v2/Main.dc.html). One scrolling list: the room with the pet and
 * its speech bubble, the timer card on the floor below it, "Breaks for today" header, break cards.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    modifier: Modifier = Modifier,
    onOpenMenu: () -> Unit = {},
    onOpenBreak: (BreakType) -> Unit = {},
    onCheck: (BreakType) -> Unit = {},
    onTakeBreak: () -> Unit = {},
    debugEntry: @Composable () -> Unit = {},
    setupPrompt: @Composable () -> Unit = {},
    animateEntrance: Boolean = animationsEnabled(),
    /** Each increase: the pet sighs, or greets ([PetMoment]). */
    sighSignal: Int = 0,
    greetSignal: Int = 0,
) {
    val petName = state.pet.displayName()
    // Cards stagger in once per visit, not every time they scroll back into view.
    var entered by rememberSaveable { mutableStateOf(!animateEntrance) }
    LaunchedEffect(Unit) {
        if (!entered) {
            delay(state.breaks.size * STAGGER_MILLIS + ENTRANCE_SETTLE_MILLIS)
            entered = true
        }
    }

    // The pet glances at a card while it is pressed, and a moment after (a quick tap still reads).
    var pressedAt by remember { mutableStateOf(Offset.Unspecified) }
    var lookAt by remember { mutableStateOf(Offset.Unspecified) }
    LaunchedEffect(pressedAt) {
        if (pressedAt.isSpecified) {
            lookAt = pressedAt
        } else {
            delay(GLANCE_HOLD_MILLIS)
            lookAt = Offset.Unspecified
        }
    }
    // One hop each time a card turns done while Home is shown, or since Home was last shown (back
    // from the session that did it). Saved, so rotation or coming back again doesn't hop twice.
    val doneTypes = state.breaks.filter { it.doneToday }.map { it.type.name }
    var seenDone by rememberSaveable { mutableStateOf(doneTypes) }
    var hopSignal by rememberSaveable { mutableIntStateOf(0) }
    // At the same moment, each newly done card's check pops and the header count slides up (D3).
    var pops by rememberSaveable { mutableStateOf(List(BreakType.entries.size) { 0 }) }
    LaunchedEffect(doneTypes) {
        val newly = newlyDoneTypes(seen = seenDone, now = doneTypes)
        if (newly.isNotEmpty()) {
            hopSignal++
            pops = bumpPops(pops, newly)
        }
        seenDone = doneTypes
    }

    // The floor: the timer card, setup prompt and break cards sit on it (design/ui_v2/Main.dc.html).
    OnSurface(Surfaces.Home) {
        LazyColumn(
            modifier = modifier.fillMaxSize().background(Surfaces.Home.background),
            contentPadding = PaddingValues(bottom = H.ListBottomPadding),
        ) {
            item(key = "top") {
                Column {
                    HomeScene(
                        energy = state.energy,
                        mood = state.mood,
                        pet = state.pet.spec,
                        petName = petName,
                        line = state.line,
                        accessories = state.pet.wearing,
                        sparks = state.sparks,
                        onOpenMenu = onOpenMenu,
                        lookAtInRoot = lookAt,
                        hopSignal = hopSignal,
                        sighSignal = sighSignal,
                        greetSignal = greetSignal,
                        timeOfDay = state.timeOfDay,
                    )
                    TimerCard(
                        pill = state.pill,
                        line = state.line,
                        petName = petName,
                        today = state.today,
                        showBreakCta = state.showBreakCta,
                        streakGoal = state.streakGoal,
                        onTakeBreak = onTakeBreak,
                        modifier = Modifier.padding(horizontal = Dimens.ScreenPadding),
                    )
                }
            }
            item(key = "setup") { setupPrompt() }
            item(key = "header") { BreaksHeader(state.doneCount, state.totalCount, lastShift = state.lastShift) }
            itemsIndexed(state.breaks, key = { _, card -> card.type }) { index, card ->
                BreakCard(
                    card = card,
                    onOpen = { onOpenBreak(card.type) },
                    onCheck = { onCheck(card.type) },
                    onPress = { pressedAt = it },
                    popSignal = pops.getOrElse(card.type.ordinal) { 0 },
                    modifier = Modifier
                        .padding(horizontal = Dimens.ScreenPadding)
                        // Mockup gap is 10 dp with the 3 dp edge drawn inside it.
                        .padding(bottom = Dimens.ListGap - H.CardEdge)
                        .staggerIn(index, enabled = !entered),
                )
            }
            item(key = "debug") {
                Box(Modifier.fillMaxWidth().padding(top = Dimens.ListGap), contentAlignment = Alignment.Center) { debugEntry() }
            }
        }
    }
}

/** Sample states for previews and screenshot tests. */
internal object HomePreviewStates {
    private val today: LocalDate = LocalDate.of(2026, 10, 26) // Monday
    private val doneTwo = setOf(BreakType.STAND_UP, BreakType.NECK)

    private fun state(
        mood: Mood,
        energy: Float,
        line: PetLine?,
        pill: PillState,
        cta: Boolean = false,
        done: Set<BreakType> = doneTwo,
        skipped: Set<BreakType> = emptySet(),
        streakDays: Int = STREAK_DAYS,
    ) = HomeUiState(
        pet = ActivePet.Default,
        energy = energy,
        mood = mood,
        line = line,
        pill = pill,
        showBreakCta = cta,
        sparks = 120,
        breaks = BreakType.entries.map {
            BreakCardUi(it, doneToday = it in done, skippedToday = it in skipped, sparksEarned = if (it in done) it.defaultReward else 0)
        },
        intervalMinutes = 45,
        workStartMinute = 9 * 60,
        workEndMinute = 18 * 60,
        reminderDue = false,
        today = today,
        focus = null,
        streakGoal = StreakGoalUi(done = minOf(done.size, GOAL), goal = GOAL, days = streakDays),
    )

    private const val GOAL = 3
    private const val STREAK_DAYS = 5

    /** No streak yet: the flame chip is hidden. */
    val Happy = state(Mood.HAPPY, 0.78f, PetLine.HAPPY, PillState.Sitting(12, 12 / 45f), streakDays = 0)
    val Tired = state(Mood.TIRED, 0.41f, PetLine.TIRED, PillState.Sitting(32, 32 / 45f))
    val Stiff = state(Mood.STIFF, 0.15f, PetLine.STIFF, PillState.Sitting(52, 1f), cta = true)
    val OnWalk = state(Mood.HAPPY, 1f, PetLine.WALK, PillState.Sitting(0, 0f))
    val Asleep = state(
        Mood.SLEEPING,
        1f,
        null,
        PillState.Asleep(LocalDateTime.of(2026, 10, 27, 9, 0)),
        skipped = setOf(BreakType.WATER),
    )
    val AllDone = state(Mood.HAPPY, 0.9f, PetLine.HAPPY, PillState.Sitting(5, 5 / 45f), done = BreakType.entries.toSet())

    /** 6 pm after a 22:00–06:00 shift: the list is last night's breaks, so it says "Last shift". */
    val AsleepAfterNightShift = state(
        Mood.SLEEPING,
        1f,
        null,
        PillState.Asleep(LocalDateTime.of(2026, 10, 26, 22, 0)),
    ).copy(workStartMinute = 22 * 60, workEndMinute = 6 * 60, lastShift = true)

    /** Just after Done on the 2-min walk: timer back to 0, card green, pet celebrating. */
    val Celebrate = state(
        Mood.CELEBRATE,
        1f,
        PetLine.CELEBRATE,
        PillState.Sitting(0, 0f),
        done = doneTwo + BreakType.WALK,
    )
    val FocusDue = Stiff.copy(focus = FocusUi(BreakType.WALK, doneToday = false, canSnooze = true), reminderDue = true)
    val FocusNotDue = Tired.copy(focus = FocusUi(BreakType.WALK, doneToday = false, canSnooze = false))

    /** Neck stretch was done earlier today: Done still works, but no reward is promised. */
    val FocusDoneToday = Tired.copy(focus = FocusUi(BreakType.NECK, doneToday = true, canSnooze = false))
}

/**
 * Home with the focused card on top, for previews/screenshots. [inDialog] uses the real
 * [FocusCardDialog] window (screenshot tests only: previews can't show dialogs).
 */
@Composable
internal fun HomeWithFocusPreview(state: HomeUiState, inDialog: Boolean = false) {
    WigglebunTheme {
        Box {
            HomeScreen(state)
            state.focus?.let { focus ->
                val overlay = @Composable {
                    FocusCardOverlay(focus, state.intervalMinutes, state.workStartMinute, state.workEndMinute, {}, {}, {}, {})
                }
                if (inDialog) FocusCardDialog(onDismissRequest = {}, content = overlay) else overlay()
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun HomeHappyPreview() {
    WigglebunTheme { HomeScreen(HomePreviewStates.Happy) }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun HomeTiredPreview() {
    WigglebunTheme { HomeScreen(HomePreviewStates.Tired) }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun HomeStiffPreview() {
    WigglebunTheme { HomeScreen(HomePreviewStates.Stiff) }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun HomeOnWalkPreview() {
    WigglebunTheme { HomeScreen(HomePreviewStates.OnWalk) }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun HomeAsleepPreview() {
    WigglebunTheme { HomeScreen(HomePreviewStates.Asleep) }
}

@Preview(widthDp = 390, heightDp = 1100)
@Composable
private fun HomeAsleepAfterNightShiftPreview() {
    WigglebunTheme { HomeScreen(HomePreviewStates.AsleepAfterNightShift) }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun HomeCelebratePreview() {
    WigglebunTheme { HomeScreen(HomePreviewStates.Celebrate) }
}

@Preview(widthDp = 390, heightDp = 1400)
@Composable
private fun HomeAllDonePreview() {
    WigglebunTheme { HomeScreen(HomePreviewStates.AllDone) }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun HomeFocusDuePreview() = HomeWithFocusPreview(HomePreviewStates.FocusDue)

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun HomeFocusNotDuePreview() = HomeWithFocusPreview(HomePreviewStates.FocusNotDue)

@Preview(widthDp = 360, heightDp = 640, fontScale = 1.3f)
@Composable
private fun HomeSmallLargeFontPreview() {
    WigglebunTheme { HomeScreen(HomePreviewStates.Stiff) }
}

@Preview(widthDp = 360, heightDp = 640, fontScale = 1.3f)
@Composable
private fun HomeSmallLargeFontFocusPreview() = HomeWithFocusPreview(HomePreviewStates.FocusDue)
