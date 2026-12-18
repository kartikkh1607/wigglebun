package com.kartikkhandelwal.wigglebun.ui.onboarding

import com.kartikkhandelwal.wigglebun.feedback.FeelEvents
import com.kartikkhandelwal.wigglebun.feedback.FeelEvent
import com.kartikkhandelwal.wigglebun.feedback.ConsumeFeel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.kartikkhandelwal.wigglebun.data.prefs.SettingsRepository
import com.kartikkhandelwal.wigglebun.domain.model.BreakType
import com.kartikkhandelwal.wigglebun.domain.model.cleanPetName
import com.kartikkhandelwal.wigglebun.domain.model.limitPetNameInput
import com.kartikkhandelwal.wigglebun.domain.sitting.SittingSettings
import com.kartikkhandelwal.wigglebun.ui.breaksession.BreakSessionScreenRoute
import com.kartikkhandelwal.wigglebun.ui.navigation.BreakSessionRoute
import com.kartikkhandelwal.wigglebun.ui.navigation.stepEnter
import com.kartikkhandelwal.wigglebun.ui.navigation.stepExit
import com.kartikkhandelwal.wigglebun.ui.navigation.stepPopEnter
import com.kartikkhandelwal.wigglebun.ui.navigation.stepPopExit
import com.kartikkhandelwal.wigglebun.ui.paywall.PaywallScreenRoute
import com.kartikkhandelwal.wigglebun.ui.pet.PetSpecs
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import javax.inject.Inject

@Serializable
data object WakeUpRoute

@Serializable
data object NamePetRoute

@Serializable
data object WorkHoursRoute

@Serializable
data object IntervalRoute

/** Can the pet nudge you? Only on Android 13+ while notifications aren't allowed ([needsNotificationStep]). */
@Serializable
data object NotifyRoute

@Serializable
data object FirstStretchRoute

@Serializable
data object PaywallRoute

/** One of the 1-minute breaks, and it ends with a big reach up. */
private val FirstBreak = BreakType.STAND_UP

@HiltViewModel
class OnboardingViewModel @Inject constructor(private val settings: SettingsRepository) : ViewModel() {
    /** The blocked Continue's reject tick, played once by the route ([ConsumeFeel]). */
    private val feelEvents = FeelEvents()
    val feel = feelEvents.flow

    private val _nameDraft = MutableStateFlow("")

    /** What's in the name field; starts with the saved name if onboarding was interrupted. */
    val nameDraft: StateFlow<String> = _nameDraft.asStateFlow()

    private val _workHours = MutableStateFlow(WorkHoursDraft())
    val workHours: StateFlow<WorkHoursDraft> = _workHours.asStateFlow()

    private val _hoursProblem = MutableStateFlow<WorkHoursProblem?>(null)

    /**
     * What the last Continue found (the same start and end); the next edit clears it. No work days
     * needs no Continue: the screen turns Continue off and shows why ([WorkHoursDraft.shownProblem]).
     */
    val hoursProblem: StateFlow<WorkHoursProblem?> = _hoursProblem.asStateFlow()

    private val _intervalMinutes = MutableStateFlow(SittingSettings.DEFAULT_INTERVAL_MINUTES)
    val intervalMinutes: StateFlow<Int> = _intervalMinutes.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = settings.petName.first()
            if (saved != null && _nameDraft.value.isEmpty()) _nameDraft.value = saved
            val stored = settings.current()
            _workHours.value = WorkHoursDraft.of(stored.schedule)
            _intervalMinutes.value = stored.interval
        }
    }

    fun onNameChange(input: String) {
        _nameDraft.value = limitPetNameInput(input)
    }

    fun saveName() {
        val name = cleanPetName(_nameDraft.value)
        viewModelScope.launch { settings.setPetName(name) }
    }

    fun onToggleDay(day: DayOfWeek) = editHours { it.toggled(day) }

    fun onTimePicked(time: WorkTime, minute: Int) = editHours {
        when (time) {
            WorkTime.START -> it.copy(startMinute = minute)
            WorkTime.END -> it.copy(endMinute = minute)
        }
    }

    /** The same start and end is never flagged on the way (18–18 between 9–18 and 18–02 is fine), as in Settings. */
    private fun editHours(change: (WorkHoursDraft) -> WorkHoursDraft) {
        _workHours.update(change)
        _hoursProblem.value = null
    }

    /**
     * Continue: saves the hours and returns true, or returns false and says why (the same start
     * and end). With no work days Continue is off, so nothing happens. Skipped steps never save:
     * what's stored (the defaults on a new install) stays.
     */
    fun saveWorkHours(): Boolean {
        val draft = _workHours.value
        if (!draft.canSave) return false
        _hoursProblem.value = draft.problem
        if (draft.problem != null) {
            feelEvents.send(FeelEvent.Rejected)
            return false
        }
        viewModelScope.launch { settings.setSchedule(draft.toSchedule()) }
        return true
    }

    fun onIntervalPicked(minutes: Int) {
        _intervalMinutes.value = minutes
    }

    fun saveInterval() {
        val minutes = _intervalMinutes.value
        viewModelScope.launch { settings.setInterval(minutes) }
    }

    /** Flips the [AppGate] over to the main app. */
    fun finish() {
        viewModelScope.launch { settings.finishOnboarding() }
    }
}

@Composable
fun OnboardingFlowRoute(viewModel: OnboardingViewModel = hiltViewModel()) {
    ConsumeFeel(viewModel.feel)
    val nameDraft by viewModel.nameDraft.collectAsStateWithLifecycle()
    val workHours by viewModel.workHours.collectAsStateWithLifecycle()
    val hoursProblem by viewModel.hoursProblem.collectAsStateWithLifecycle()
    val intervalMinutes by viewModel.intervalMinutes.collectAsStateWithLifecycle()
    OnboardingFlow(
        nameDraft = nameDraft,
        workHours = workHours,
        hoursProblem = hoursProblem,
        intervalMinutes = intervalMinutes,
        actions = OnboardingActions(
            onNameChange = viewModel::onNameChange,
            onSaveName = viewModel::saveName,
            onToggleDay = viewModel::onToggleDay,
            onTimePicked = viewModel::onTimePicked,
            onSaveWorkHours = viewModel::saveWorkHours,
            onIntervalPicked = viewModel::onIntervalPicked,
            onSaveInterval = viewModel::saveInterval,
            onFinish = viewModel::finish,
        ),
    )
}

/** Everything the steps can ask for; each is a no-op by default so tests set only what they check. */
class OnboardingActions(
    val onNameChange: (String) -> Unit = {},
    val onSaveName: () -> Unit = {},
    val onToggleDay: (DayOfWeek) -> Unit = {},
    val onTimePicked: (WorkTime, Int) -> Unit = { _, _ -> },
    /** True when the hours were fine and saved, so the flow moves on. */
    val onSaveWorkHours: () -> Boolean = { true },
    val onIntervalPicked: (Int) -> Unit = {},
    val onSaveInterval: () -> Unit = {},
    val onFinish: () -> Unit = {},
)

/**
 * The steps in order (CLAUDE.md §6.2). Skip moves on one step and keeps that step's default, so
 * nobody misses the first stretch and the paywall that follow it (§5.5).
 */
@Composable
fun OnboardingFlow(
    nameDraft: String,
    workHours: WorkHoursDraft,
    intervalMinutes: Int,
    actions: OnboardingActions,
    /** Why the last Continue on the hours didn't go through, shown by Continue. */
    hoursProblem: WorkHoursProblem? = null,
    navController: NavHostController = rememberNavController(),
    /** Overridable so tests can stand in for the Hilt-backed break session. */
    sessionContent: @Composable (onExit: () -> Unit, onCompleted: () -> Unit) -> Unit = { onExit, onCompleted ->
        BreakSessionScreenRoute(onExit = onExit, onCompleted = onCompleted)
    },
    /** Overridable so tests can stand in for the Hilt-backed paywall. Both ways out finish onboarding. */
    paywallContent: @Composable (petName: String, onClose: () -> Unit, onEntitled: () -> Unit) -> Unit = { name, onClose, onEntitled ->
        PaywallScreenRoute(petName = name, onClose = onClose, onEntitled = onEntitled)
    },
    /** Asked as Interval moves on, so a permission granted meanwhile (e.g. in Settings) skips the step. */
    notificationStepNeeded: () -> Boolean = LocalContext.current.let { context -> { context.shouldShowNotificationStep() } },
) {
    val defaultName = stringResource(PetSpecs.Bun.defaultName)
    val petName = cleanPetName(nameDraft) ?: defaultName
    // The reminders step is offered once per onboarding: answered or "Not now", it isn't shown again.
    var notifyOffered by rememberSaveable { mutableStateOf(false) }
    NavHost(
        navController = navController,
        startDestination = WakeUpRoute,
        enterTransition = stepEnter,
        exitTransition = stepExit,
        popEnterTransition = stepPopEnter,
        popExitTransition = stepPopExit,
    ) {
        composable<WakeUpRoute> {
            val next = dropUnlessResumed { navController.navigate(NamePetRoute) { launchSingleTop = true } }
            WakeUpScreenRoute(onContinue = next, onSkip = next)
        }
        composable<NamePetRoute> {
            val next = dropUnlessResumed { navController.navigate(WorkHoursRoute) { launchSingleTop = true } }
            NamePetScreen(
                name = nameDraft,
                onNameChange = actions.onNameChange,
                onContinue = {
                    actions.onSaveName()
                    next()
                },
                onSkip = next,
            )
        }
        composable<WorkHoursRoute> {
            val next = dropUnlessResumed { navController.navigate(IntervalRoute) { launchSingleTop = true } }
            val back = dropUnlessResumed { navController.popBackStack() }
            WorkHoursScreenRoute(
                draft = workHours,
                problem = hoursProblem,
                petName = petName,
                onToggleDay = actions.onToggleDay,
                onTimePicked = actions.onTimePicked,
                onBack = back,
                onContinue = { if (actions.onSaveWorkHours()) next() },
                onSkip = next,
            )
        }
        composable<IntervalRoute> {
            val next = dropUnlessResumed {
                val notify = !notifyOffered && notificationStepNeeded()
                navController.navigate(if (notify) NotifyRoute else FirstStretchRoute) { launchSingleTop = true }
            }
            val back = dropUnlessResumed { navController.popBackStack() }
            IntervalScreenRoute(
                minutes = intervalMinutes,
                petName = petName,
                onPicked = actions.onIntervalPicked,
                onBack = back,
                onContinue = {
                    actions.onSaveInterval()
                    next()
                },
                onSkip = next,
            )
        }
        composable<NotifyRoute> {
            // Asked once: the step leaves the back stack, so Back from the stretch offer goes to
            // Interval, and Interval then goes straight to the stretch. Not dropUnlessResumed: the
            // permission's answer arrives before the screen is resumed again.
            val done = {
                notifyOffered = true
                navController.navigate(FirstStretchRoute) {
                    popUpTo(NotifyRoute) { inclusive = true }
                    launchSingleTop = true
                }
            }
            val notNow = dropUnlessResumed { done() }
            val back = dropUnlessResumed { navController.popBackStack() }
            NotifyScreenRoute(petName = petName, onBack = back, onDone = notNow, onPermissionAnswered = done)
        }
        composable<FirstStretchRoute> {
            val start = dropUnlessResumed { navController.navigate(BreakSessionRoute(FirstBreak.name, startDrained = true)) { launchSingleTop = true } }
            val back = dropUnlessResumed { navController.popBackStack() }
            FirstStretchScreen(petName = petName, onStart = start, onSkip = { navController.openPaywall() }, onBack = back)
        }
        composable<BreakSessionRoute> {
            sessionContent({ navController.popBackStack() }, { navController.openPaywall() })
        }
        composable<PaywallRoute> {
            // Closing doesn't lock yet: the locked Home comes with M10c (CLAUDE.md §5.5).
            paywallContent(petName, actions.onFinish, actions.onFinish)
        }
    }
}

/** There's nothing to go back to from the paywall: the steps are behind us. */
private fun NavHostController.openPaywall() = navigate(PaywallRoute) {
    popUpTo(FirstStretchRoute) { inclusive = true }
    launchSingleTop = true
}
