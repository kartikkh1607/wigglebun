package com.kartikkhandelwal.wigglebun.ui.home

import androidx.compose.animation.core.VisibilityThreshold
import com.kartikkhandelwal.wigglebun.ui.motion.Motion
import com.kartikkhandelwal.wigglebun.feedback.FeelSound
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import com.kartikkhandelwal.wigglebun.R
import com.kartikkhandelwal.wigglebun.domain.model.AccessoryId
import com.kartikkhandelwal.wigglebun.domain.model.BreakType
import com.kartikkhandelwal.wigglebun.domain.model.Mood
import com.kartikkhandelwal.wigglebun.ui.components.ChunkyButton
import com.kartikkhandelwal.wigglebun.ui.components.ChunkySurface
import com.kartikkhandelwal.wigglebun.ui.pet.bunTap
import com.kartikkhandelwal.wigglebun.ui.pet.IdleAction
import com.kartikkhandelwal.wigglebun.ui.pet.TapMark
import com.kartikkhandelwal.wigglebun.ui.pet.TapMarks
import com.kartikkhandelwal.wigglebun.ui.components.PillCard
import com.kartikkhandelwal.wigglebun.ui.components.SparkIcon
import com.kartikkhandelwal.wigglebun.ui.components.SparksPill
import com.kartikkhandelwal.wigglebun.ui.components.SpeechBubble
import com.kartikkhandelwal.wigglebun.ui.motion.animationsEnabled
import com.kartikkhandelwal.wigglebun.ui.iconRes
import com.kartikkhandelwal.wigglebun.ui.labelRes
import com.kartikkhandelwal.wigglebun.ui.pet.PetNameSentence
import com.kartikkhandelwal.wigglebun.ui.pet.PetSpec
import com.kartikkhandelwal.wigglebun.ui.pet.PetView
import com.kartikkhandelwal.wigglebun.ui.theme.ButtonBorder
import com.kartikkhandelwal.wigglebun.ui.theme.ButtonEdge
import com.kartikkhandelwal.wigglebun.ui.theme.Card
import com.kartikkhandelwal.wigglebun.ui.theme.CheckIdle
import com.kartikkhandelwal.wigglebun.ui.theme.Dimens
import com.kartikkhandelwal.wigglebun.ui.theme.DoneGreen
import com.kartikkhandelwal.wigglebun.ui.theme.DoneGreenEdge
import com.kartikkhandelwal.wigglebun.ui.theme.FlameChip
import com.kartikkhandelwal.wigglebun.ui.theme.FlameChipText
import com.kartikkhandelwal.wigglebun.ui.theme.Ink
import com.kartikkhandelwal.wigglebun.ui.theme.InkMuted
import com.kartikkhandelwal.wigglebun.ui.theme.OnSurface
import com.kartikkhandelwal.wigglebun.ui.theme.RewardChip
import com.kartikkhandelwal.wigglebun.ui.theme.StreakSegmentIdle
import com.kartikkhandelwal.wigglebun.ui.theme.Surfaces
import com.kartikkhandelwal.wigglebun.ui.theme.TimerHappy
import com.kartikkhandelwal.wigglebun.ui.theme.TimerStiff
import com.kartikkhandelwal.wigglebun.ui.theme.TimerTired
import com.kartikkhandelwal.wigglebun.ui.theme.Track
import com.kartikkhandelwal.wigglebun.ui.theme.WigglebunShapes
import com.kartikkhandelwal.wigglebun.ui.theme.WigglebunTextStyles
import com.kartikkhandelwal.wigglebun.ui.tint
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** List items stagger in this far apart (CLAUDE.md §11). */
internal const val STAGGER_MILLIS = 40L
private const val PROGRESS_TWEEN_MILLIS = 600

// A break card turning done (D3): the check pops 0.85× → 1.12× → 1× and the icon tile gives one
// small bounce, while the header's count slides up. Scale only, so the list never re-lays out.
private const val CHECK_POP_FROM = 0.85f
private const val CHECK_POP_PEAK = 1.12f
internal const val CHECK_POP_PEAK_MILLIS = 140
private const val CHECK_POP_MILLIS = 360
private const val TILE_BOUNCE_PEAK = 1.08f
private const val TILE_BOUNCE_DELAY_MILLIS = 60
private const val TILE_BOUNCE_UP_MILLIS = 120

private val H = Dimens.Home

// ---------- Room scene ----------

/**
 * Top of Home (design/ui_v2/Main.dc.html): the room, the menu button and sparks pill on the wall,
 * and the pet on the rug with what it says above its head ([line]; none while it sleeps). The
 * scene is 340 dp below the status bar; at large font sizes it grows at the top, so the bubble
 * never covers the buttons or the pet.
 */
@Composable
fun HomeScene(
    energy: Float,
    mood: Mood,
    pet: PetSpec,
    petName: String,
    line: PetLine?,
    sparks: Int,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
    accessories: List<AccessoryId> = emptyList(),
    /** A point on screen (root coordinates) the pet glances at, e.g. a card being pressed; Unspecified for none. */
    lookAtInRoot: Offset = Offset.Unspecified,
    /** Each increase makes the pet hop once (a break card was marked done). */
    hopSignal: Int = 0,
    /** Each increase: one sigh, or one greeting ([PetMoment]). */
    sighSignal: Int = 0,
    greetSignal: Int = 0,
    timeOfDay: TimeOfDay = TimeOfDay.Afternoon,
) {
    // Edge-to-edge: the wall runs under the status bar; the mockup layout starts below it.
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    OnSurface(Surfaces.HomeWall) {
        Layout(
            modifier = modifier.fillMaxWidth(),
            content = {
                RoomScene(palette = timeOfDay.palette, topInset = topInset)
                Row(Modifier.padding(horizontal = H.TopBarPadding), verticalAlignment = Alignment.CenterVertically) {
                    MenuButton(onOpenMenu)
                    Spacer(Modifier.weight(1f))
                    // Rolls up from the old balance when Home shows again after a break (A8).
                    SparksPill(sparks, rollUp = true)
                }
                PetWithLine(energy, mood, pet, petName, line, accessories, lookAtInRoot, hopSignal, sighSignal, greetSignal)
            },
        ) { measurables, constraints ->
            val width = constraints.maxWidth
            val top = topInset.roundToPx()
            val bar = measurables[1].measure(Constraints.fixedWidth(width))
            val petUnit = measurables[2].measure(Constraints(maxWidth = width))
            val barBottom = H.TopBarPadding.roundToPx() + bar.height
            val belowPet = H.PetAboveSceneBottom.roundToPx()
            val scene = maxOf(H.SceneHeight.roundToPx(), barBottom + H.BubbleBelowTopBar.roundToPx() + petUnit.height + belowPet)
            val height = top + scene
            val room = measurables[0].measure(Constraints.fixed(width, height))
            layout(width, height) {
                room.place(0, 0)
                petUnit.place((width - petUnit.width) / 2, height - belowPet - petUnit.height)
                bar.place(0, top + H.TopBarPadding.roundToPx())
            }
        }
    }
}

/**
 * The pet with its speech bubble above its head, the tail pointing at it. TalkBack reads the two
 * as one item ("Bun, energy draining from sitting. Getting sleepy… stretch with me?"): the bubble
 * says what the old mood chip said.
 *
 * Tapping the pet ([bunTap]) gets an answer that fits its mood ([PetTaps], [TapReaction]): a move,
 * hearts, sparkles or z's beside its head ([TapMarks]) and a line in the bubble for
 * [TAP_LINE_MILLIS], even while it sleeps. With "Remove animations" only the line changes.
 */
@Composable
private fun PetWithLine(
    energy: Float,
    mood: Mood,
    pet: PetSpec,
    petName: String,
    line: PetLine?,
    accessories: List<AccessoryId>,
    lookAtInRoot: Offset,
    hopSignal: Int,
    sighSignal: Int,
    greetSignal: Int,
) {
    val fontScale = LocalDensity.current.fontScale
    // The pet's eyes, in root coordinates, to turn a point on screen into a direction to look in.
    var eyesInRoot by remember { mutableStateOf(Offset.Unspecified) }
    val lookAt = lookDirection(from = eyesInRoot, to = lookAtInRoot)
    val taps = rememberPetTaps()
    val canTwitch = IdleAction.EarTwitch in pet.idleActions
    // The answer's line stays a moment; a mood change ends it (it was an answer to the old mood).
    LaunchedEffect(taps.count) {
        if (taps.reaction != null) {
            delay(TAP_LINE_MILLIS)
            taps.clear()
        }
    }
    LaunchedEffect(mood) { taps.clear() }
    val said = taps.reaction?.let { stringResource(it.lineRes) } ?: line?.let { stringResource(it.textRes) }
    Layout(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        content = {
            PetView(
                energy = energy,
                mood = mood,
                spec = pet,
                name = petName,
                accessories = accessories,
                lookAt = lookAt,
                // Home's signals and the taps' only ever go up, so their sums do too.
                hopSignal = hopSignal + taps.hops,
                sighSignal = sighSignal + taps.sighs,
                greetSignal = greetSignal + taps.greets,
                waveSignal = taps.waves,
                cheerSignal = taps.cheers,
                actionSignal = taps.actions,
                action = taps.action,
                modifier = Modifier
                    .size(H.PetWidth, H.PetHeight)
                    .onGloballyPositioned { coordinates ->
                        val size = coordinates.size
                        eyesInRoot = coordinates.localToRoot(Offset(size.width / 2f, size.height * H.PetEyesFraction))
                    }
                    .bunTap(mood, petName, pet.voice, onReact = { taps.tap(mood, canTwitch) }),
            )
            // Over the pet, under the bubble, so a mark never covers the words.
            TapMarks(
                key = taps.count,
                mark = taps.reaction?.mark ?: TapMark.None,
                zColor = pet.sleepZColor,
            )
            if (said != null) SpeechBubble(said)
        },
    ) { measurables, constraints ->
        val petBox = measurables[0].measure(Constraints())
        val marks = measurables[1].measure(Constraints.fixed(petBox.width, petBox.height))
        // The mockup's width at 100%; larger fonts may use more of the screen before wrapping.
        val maxBubble = minOf(
            (H.BubbleMaxWidth * fontScale.coerceAtLeast(1f)).roundToPx(),
            constraints.maxWidth - 2 * H.BubbleSideMargin.roundToPx(),
        )
        val bubble = measurables.getOrNull(2)?.measure(Constraints(maxWidth = maxBubble.coerceAtLeast(0)))
        val above = bubble?.let { (it.height - H.BubbleIntoPet.roundToPx()).coerceAtLeast(0) } ?: 0
        val width = maxOf(petBox.width, bubble?.width ?: 0)
        layout(width, above + petBox.height) {
            petBox.place((width - petBox.width) / 2, above)
            marks.place((width - petBox.width) / 2, above)
            bubble?.place((width - bubble.width) / 2, 0)
        }
    }
}

/**
 * The direction from [from] to [to] for [PetView]'s lookAt: a unit vector, or Unspecified when
 * either point is unknown or they are (almost) the same place.
 */
internal fun lookDirection(from: Offset, to: Offset): Offset {
    if (!from.isSpecified || !to.isSpecified) return Offset.Unspecified
    val delta = to - from
    val length = delta.getDistance()
    return if (length < 1f) Offset.Unspecified else delta / length
}

private val PetLine.textRes: Int
    get() = when (this) {
        PetLine.HAPPY -> R.string.home_line_happy
        PetLine.TIRED -> R.string.home_line_tired
        PetLine.STIFF -> R.string.home_line_stiff
        PetLine.WALK -> R.string.home_line_walk
        PetLine.CELEBRATE -> R.string.home_line_celebrate
    }

/** The timer bar keeps the mood's colour (D1). */
private val PetLine?.barColor: Color
    get() = when (this) {
        PetLine.TIRED -> TimerTired
        PetLine.STIFF -> TimerStiff
        else -> TimerHappy
    }

@Composable
private fun MenuButton(onClick: () -> Unit) {
    val description = stringResource(R.string.cd_open_menu)
    ChunkySurface(
        shape = RoundedCornerShape(H.MenuButtonRadius),
        faceColor = Card,
        edgeHeight = H.TopButtonEdge,
        onClick = onClick,
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(H.MenuButtonSize, H.MenuButtonSize + H.TopButtonEdge)
            .semantics { contentDescription = description },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_menu), contentDescription = null, tint = Ink, modifier = Modifier.size(H.MenuIcon))
        }
    }
}

// ---------- Timer card ----------

/**
 * The card under the room (design/ui_v2/Main.dc.html): minutes since the last break and the
 * timer bar in the mood's colour, or when work starts while asleep; then today's streak goal.
 */
@Composable
fun TimerCard(
    pill: PillState,
    line: PetLine?,
    petName: String,
    today: LocalDate,
    showBreakCta: Boolean,
    streakGoal: StreakGoalUi?,
    onTakeBreak: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PillCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = H.PillPaddingHorizontal,
            end = H.PillPaddingHorizontal,
            top = H.PillPaddingTop,
            bottom = H.PillPaddingBottom,
        ),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(H.PillGap)) {
            when (pill) {
                is PillState.Sitting -> SittingContent(pill, line, showBreakCta, onTakeBreak)
                is PillState.Asleep -> AsleepContent(pill, petName, today)
            }
            if (streakGoal != null) {
                HorizontalDivider(thickness = H.DividerThickness, color = Track)
                StreakGoalRow(streakGoal)
            }
        }
    }
}

@Composable
private fun SittingContent(pill: PillState.Sitting, line: PetLine?, showBreakCta: Boolean, onTakeBreak: () -> Unit) {
    // TalkBack reads "32 min, since your last break" as one item.
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(
            pluralStringResource(R.plurals.home_minutes, pill.minutes, pill.minutes),
            style = WigglebunTextStyles.TimerMinutes,
            color = Ink,
        )
        Text(stringResource(R.string.home_since_last_break), style = MaterialTheme.typography.labelMedium, color = InkMuted)
    }
    ProgressBar(pill.progress, line.barColor)
    if (showBreakCta) {
        ChunkyButton(
            text = stringResource(R.string.home_take_break),
            onClick = onTakeBreak,
            sound = FeelSound.TapSoft,
            modifier = Modifier.fillMaxWidth().padding(top = H.CtaTopGap),
            wrap = true,
        )
    }
}

/**
 * "Streak goal ▬▬▭ 2 of 3" and the streak's flame chip (hidden at 0). One TalkBack item. At large
 * font sizes the goal's parts wrap; the chip stays on the right.
 */
@Composable
private fun StreakGoalRow(goal: StreakGoalUi) {
    val description = buildString {
        append(stringResource(R.string.cd_home_streak_goal, goal.done, goal.goal))
        if (goal.days > 0) append(' ').append(pluralStringResource(R.plurals.cd_home_streak_days, goal.days, goal.days))
    }
    Row(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(H.PillGap),
    ) {
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(H.StreakGap),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.home_streak_goal), style = WigglebunTextStyles.StrongLabel, color = Ink)
            Row(horizontalArrangement = Arrangement.spacedBy(H.SegmentGap)) {
                repeat(goal.goal) { index ->
                    Box(
                        Modifier
                            .size(H.SegmentWidth, H.SegmentHeight)
                            .clip(WigglebunShapes.Pill)
                            .background(if (index < goal.done) DoneGreen else StreakSegmentIdle),
                    )
                }
            }
            Text(stringResource(R.string.home_streak_progress, goal.done, goal.goal), style = MaterialTheme.typography.labelMedium, color = InkMuted)
        }
        if (goal.days > 0) {
            Row(
                modifier = Modifier
                    .clip(WigglebunShapes.Pill)
                    .background(FlameChip)
                    .padding(start = H.FlamePaddingStart, end = H.FlamePaddingEnd, top = H.FlamePaddingVertical, bottom = H.FlamePaddingVertical),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(H.FlameGap),
            ) {
                Image(painterResource(R.drawable.ic_flame), contentDescription = null, modifier = Modifier.size(H.FlameIcon))
                Text(pluralStringResource(R.plurals.home_streak_days, goal.days, goal.days), style = WigglebunTextStyles.Chip, color = FlameChipText)
            }
        }
    }
}

@Composable
private fun ProgressBar(progress: Float, color: Color) {
    val animated by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(PROGRESS_TWEEN_MILLIS, easing = FastOutSlowInEasing),
        label = "sitProgress",
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(H.ProgressHeight)
            .clip(WigglebunShapes.Pill)
            .background(Track)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f) },
    ) {
        Box(
            Modifier
                .fillMaxWidth(animated)
                .fillMaxHeight()
                .clip(WigglebunShapes.Pill)
                .background(color),
        )
    }
}

@Composable
private fun AsleepContent(pill: PillState.Asleep, petName: String, today: LocalDate) {
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(H.PillLabelGap),
    ) {
        PetNameSentence(R.string.home_asleep_title, petName, style = MaterialTheme.typography.titleLarge, color = Ink)
        val next = pill.nextStart
        if (next == null) {
            // No work hours: the pet asks for them in its own voice (D4); the name never adds a line.
            PetNameSentence(R.string.home_no_work_hours, petName, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
        } else {
            Text(workStartsText(next, today), style = MaterialTheme.typography.bodyMedium, color = InkMuted)
        }
    }
}

@Composable
private fun workStartsText(next: LocalDateTime, today: LocalDate): String {
    val time = formatTime(next.toLocalTime())
    return when (next.toLocalDate()) {
        today -> stringResource(R.string.home_work_starts_today, time)
        today.plusDays(1) -> stringResource(R.string.home_work_starts_tomorrow, time)
        else -> stringResource(
            R.string.home_work_starts_on,
            next.dayOfWeek.getDisplayName(TextStyle.FULL, currentLocale()),
            time,
        )
    }
}

/** A time in the user's 12/24-hour preference, see [formatClockTime]. */
@Composable
internal fun formatTime(time: LocalTime): String =
    formatClockTime(time, DateFormat.is24HourFormat(LocalContext.current), currentLocale())

/** The app's locale, read so a language change recomposes (Locale.getDefault() would not). */
@Composable
private fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

/**
 * "9 AM", "9:30 AM" (12-hour) or "9:00", "18:00" (24-hour). Whole hours drop ":00" in 12-hour
 * form so "9 AM–6 PM" fits the focused card on one line; 24-hour keeps it ("9–18" reads like a
 * number range). The space before AM/PM is non-breaking so a time never splits across lines.
 */
internal fun formatClockTime(time: LocalTime, is24Hour: Boolean, locale: Locale): String {
    val pattern = when {
        is24Hour -> "H:mm"
        time.minute == 0 -> "h a"
        else -> "h:mm a"
    }
    return DateTimeFormatter.ofPattern(pattern, locale).format(time).replace(' ', NO_BREAK_SPACE)
}

private const val NO_BREAK_SPACE = '\u00A0'

/** Minutes after midnight (1440 = midnight) as a time. */
internal fun minuteOfDay(minute: Int): LocalTime = LocalTime.of((minute / 60) % 24, minute % 60)

// ---------- Breaks list ----------

@Composable
fun BreaksHeader(doneCount: Int, totalCount: Int, modifier: Modifier = Modifier, lastShift: Boolean = false) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = H.HeaderPaddingHorizontal,
                end = H.HeaderPaddingHorizontal,
                top = H.HeaderPaddingTop,
                bottom = H.HeaderPaddingBottom,
            ),
        horizontalArrangement = Arrangement.spacedBy(H.CardGap),
    ) {
        Text(
            stringResource(if (lastShift) R.string.home_breaks_title_last_shift else R.string.home_breaks_title),
            style = MaterialTheme.typography.titleLarge,
            color = Ink,
            modifier = Modifier.weight(1f).alignByBaseline(),
        )
        // The count slides up when it goes up (the old one out the top, the new one in from
        // below); a count that goes down (a new day) or "Remove animations" just changes it.
        val animate = animationsEnabled()
        AnimatedContent(
            targetState = doneCount,
            transitionSpec = { countTransition(rising = animate && targetState > initialState) },
            label = "breaksDone",
            modifier = Modifier.alignByBaseline(),
        ) { count ->
            Text(
                stringResource(R.string.home_breaks_done, count, totalCount),
                style = WigglebunTextStyles.Count,
                color = InkMuted,
            )
        }
    }
}

private fun AnimatedContentTransitionScope<Int>.countTransition(rising: Boolean): ContentTransform =
    if (rising) {
        val spec = Motion.quick(IntOffset.VisibilityThreshold)
        (slideInVertically(spec) { height -> height } togetherWith slideOutVertically(spec) { height -> -height })
            .using(SizeTransform(clip = true))
    } else {
        (EnterTransition.None togetherWith ExitTransition.None).using(null)
    }

@Composable
fun BreakCard(
    card: BreakCardUi,
    onOpen: () -> Unit,
    onCheck: () -> Unit,
    modifier: Modifier = Modifier,
    /** Where a finger is pressing the card, in root coordinates, or Unspecified once it lifts (the pet glances there). */
    onPress: (Offset) -> Unit = {},
    /** Each increase pops the check and bounces the icon once (the card just turned done, D3). */
    popSignal: Int = 0,
) {
    val title = stringResource(card.type.labelRes)
    val pop = rememberDonePop(popSignal)
    val source = remember { MutableInteractionSource() }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentOnPress by rememberUpdatedState(onPress)
    LaunchedEffect(source) {
        source.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> coordinates?.takeIf { it.isAttached }?.let {
                    currentOnPress(it.localToRoot(interaction.pressPosition))
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> currentOnPress(Offset.Unspecified)
            }
        }
    }
    ChunkySurface(
        shape = WigglebunShapes.BreakCard,
        faceColor = Card,
        edgeHeight = H.CardEdge,
        onClick = onOpen,
        onClickLabel = stringResource(R.string.cd_open_break),
        interactionSource = source,
        modifier = modifier.fillMaxWidth().onGloballyPositioned { coordinates = it },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = H.CardPaddingHorizontal, vertical = H.CardPaddingVertical),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(H.CardGap),
        ) {
            BreakIconTile(
                card.type,
                H.IconTileSize,
                WigglebunShapes.IconTile,
                H.BreakIcon,
                modifier = Modifier.graphicsLayer {
                    val scale = pop.tile()
                    scaleX = scale
                    scaleY = scale
                },
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(H.CardTextGap)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Ink)
                when {
                    // What it paid today, in green; the reward chip goes (design/ui_v2/Main.dc.html).
                    card.doneToday -> Text(
                        text = if (card.sparksEarned > 0) {
                            pluralStringResource(R.plurals.home_break_done_sparks, card.sparksEarned, card.sparksEarned)
                        } else {
                            stringResource(R.string.home_break_done)
                        },
                        style = WigglebunTextStyles.Count,
                        color = DoneGreenEdge,
                    )
                    card.skippedToday -> Text(stringResource(R.string.home_break_skipped), style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    else -> Text(
                        pluralStringResource(R.plurals.home_minutes, card.type.durationMinutes, card.type.durationMinutes),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                    )
                }
            }
            if (!card.doneToday) SparkReward(card.type.defaultReward)
            CheckButton(done = card.doneToday, title = title, onClick = onCheck, scale = pop.check)
        }
    }
}

/** The two scales a card reads while it pops, each 1 at rest. Read in graphicsLayer, so no recomposition. */
internal class DonePop(val check: () -> Float, val tile: () -> Float)

/**
 * One pop each time [signal] goes up: the check 0.85× → 1.12× → 1× and the icon tile a small
 * bounce, both within 0.4 s. Nothing on first show; the last signal played is saved with the
 * card's item state, so rotation or scrolling the card away and back never plays it again. With
 * "Remove animations" (or in a still screenshot) the card just shows done.
 */
@Composable
internal fun rememberDonePop(signal: Int): DonePop {
    val check = remember { Animatable(1f) }
    val tile = remember { Animatable(1f) }
    var poppedFor by rememberSaveable { mutableIntStateOf(signal) }
    val animate = animationsEnabled()
    LaunchedEffect(signal) {
        if (signal <= poppedFor) return@LaunchedEffect
        poppedFor = signal
        if (!animate) return@LaunchedEffect
        coroutineScope {
            launch {
                check.snapTo(CHECK_POP_FROM)
                check.animateTo(1f, keyframes {
                    durationMillis = CHECK_POP_MILLIS
                    CHECK_POP_PEAK at CHECK_POP_PEAK_MILLIS using FastOutSlowInEasing
                })
            }
            launch {
                delay(TILE_BOUNCE_DELAY_MILLIS.toLong())
                tile.animateTo(TILE_BOUNCE_PEAK, tween(TILE_BOUNCE_UP_MILLIS, easing = FastOutSlowInEasing))
                tile.animateTo(1f, Motion.pop())
            }
        }
    }
    return remember(check, tile) { DonePop(check = { check.value }, tile = { tile.value }) }
}

/** A card's spark reward: star and number on a pale yellow pill, read as "5 sparks". */
@Composable
private fun SparkReward(sparks: Int) {
    val description = pluralStringResource(R.plurals.cd_sparks, sparks, sparks)
    Row(
        modifier = Modifier
            .clearAndSetSemantics { contentDescription = description }
            .clip(WigglebunShapes.Pill)
            .background(RewardChip)
            .padding(start = H.RewardChipPaddingStart, end = H.RewardChipPaddingEnd, top = H.RewardChipPaddingVertical, bottom = H.RewardChipPaddingVertical),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(H.RewardGap),
    ) {
        SparkIcon(H.RewardChipIcon)
        Text(sparks.toString(), style = WigglebunTextStyles.StrongLabel, color = Ink)
    }
}

/** The break's full-colour icon (design/ui_v2/icons) on its light tint. */
@Composable
internal fun BreakIconTile(type: BreakType, size: Dp, shape: Shape, iconSize: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(size).clip(shape).background(type.tint),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(type.iconRes), contentDescription = null, modifier = Modifier.size(iconSize))
    }
}

@Composable
internal fun Reward(sparks: Int, modifier: Modifier = Modifier) {
    val description = pluralStringResource(R.plurals.cd_sparks, sparks, sparks)
    Row(
        // "5 sparks" instead of "plus 5" and an unlabelled icon.
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(H.RewardGap),
    ) {
        Text(stringResource(R.string.home_reward, sparks), style = MaterialTheme.typography.titleSmall, color = Ink)
        SparkIcon(H.RewardIcon)
    }
}

/**
 * Chunky check: grey outline until done, then green with a white tick (Main.dc.html). Once done
 * it is a status indicator, not a button: repeat breaks go through the focused card's Done.
 */
@Composable
private fun CheckButton(done: Boolean, title: String, onClick: () -> Unit, scale: () -> Float = { 1f }) {
    val description = if (done) {
        stringResource(R.string.cd_break_done, title)
    } else {
        stringResource(R.string.cd_mark_break_done, title)
    }
    ChunkySurface(
        shape = WigglebunShapes.IconTile,
        faceColor = if (done) DoneGreen else Card,
        edgeColor = if (done) DoneGreenEdge else ButtonEdge,
        edgeHeight = H.CheckEdge,
        border = BorderStroke(Dimens.ButtonBorder, if (done) DoneGreen else ButtonBorder),
        onClick = if (done) null else onClick,
        contentAlignment = Alignment.Center,
        // 52×48 face: at least the 48 dp touch target. Merged so "Neck stretch, done" stays its
        // own TalkBack stop instead of folding into the card's description.
        modifier = Modifier
            .graphicsLayer {
                val s = scale()
                scaleX = s
                scaleY = s
            }
            .width(H.CheckWidth)
            .height(H.CheckHeight + H.CheckEdge)
            .semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = if (done) Card else CheckIdle,
                modifier = Modifier.size(H.CheckIcon),
            )
        }
    }
}

/** Fade + short slide in, [STAGGER_MILLIS] apart (only on first show). */
@Composable
internal fun Modifier.staggerIn(index: Int, enabled: Boolean): Modifier {
    if (!enabled) return this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * STAGGER_MILLIS)
        progress.animateTo(1f, Motion.quick())
    }
    val slide = with(LocalDensity.current) { H.StaggerSlide.toPx() }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * slide
    }
}
