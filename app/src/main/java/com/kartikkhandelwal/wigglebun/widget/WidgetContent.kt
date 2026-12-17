package com.kartikkhandelwal.wigglebun.widget

import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.actionRunCallback
import com.kartikkhandelwal.wigglebun.ui.labelRes
import com.kartikkhandelwal.wigglebun.ui.theme.Card
import com.kartikkhandelwal.wigglebun.ui.theme.DoneGreen
import com.kartikkhandelwal.wigglebun.ui.theme.StreakSegmentIdle
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNightColor
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.size
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.kartikkhandelwal.wigglebun.MainActivity
import com.kartikkhandelwal.wigglebun.R
import com.kartikkhandelwal.wigglebun.domain.model.BreakType
import com.kartikkhandelwal.wigglebun.domain.model.Mood
import com.kartikkhandelwal.wigglebun.domain.model.PetId
import com.kartikkhandelwal.wigglebun.ui.home.TimeOfDay
import com.kartikkhandelwal.wigglebun.ui.home.formatClockTime
import com.kartikkhandelwal.wigglebun.ui.theme.Dimens
import com.kartikkhandelwal.wigglebun.ui.theme.FlameChipText
import com.kartikkhandelwal.wigglebun.ui.theme.Ink
import com.kartikkhandelwal.wigglebun.ui.theme.InkMuted
import com.kartikkhandelwal.wigglebun.ui.theme.TimerHappy
import com.kartikkhandelwal.wigglebun.ui.theme.TimerStiff
import com.kartikkhandelwal.wigglebun.ui.theme.TimerTired
import com.kartikkhandelwal.wigglebun.ui.theme.Track
import java.text.NumberFormat
import java.time.LocalTime

/**
 * Widget UI (CLAUDE.md §8). Stateless, so previews and screenshot tests can render it.
 * Small (2×2): Bun's room with the minutes on a pill, tap opens the app. Medium (4×2): a room tile
 * on the left and, on the white card, the minutes with the named break (opens its session) and a
 * green Done; right after that Done, the celebration.
 */
@Composable
fun WidgetContent(state: WidgetUiState, size: DpSize) {
    val context = LocalContext.current
    val fit = WidgetTextFit.of(context.resources.configuration.fontScale)
    val medium = size.width >= WigglebunWidget.MEDIUM.width
    val tall = size.height >= WigglebunWidget.MEDIUM_TALL.height
    // Shape drawables, not cornerRadius(): that one is ignored below Android 12. Their corner is the
    // system's widget radius on Android 12+ (values-v31/dimens.xml).
    val background = if (medium) R.drawable.widget_background else state.room.small
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(ImageProvider(background))
            .clickable(openApp(context)),
    ) {
        if (medium) MediumContent(state, fit, tall) else SmallContent(state, fit)
    }
}

@Composable
private fun SmallContent(state: WidgetUiState, fit: WidgetTextFit) {
    val context = LocalContext.current
    Box(modifier = GlanceModifier.fillMaxSize()) {
        RoomWindow(state.room)
        Rug(state.room, Dimens.Widget.SmallRugWidth, Dimens.Widget.SmallRugHeight, Dimens.Widget.SmallRugBottom)
        StandingPet(state, Dimens.Widget.SmallPetHeight, Dimens.Widget.SmallPetBottom)
        if (state.streakDays > 0) {
            Box(
                modifier = GlanceModifier.fillMaxSize().padding(top = Dimens.Widget.FlameInset, end = Dimens.Widget.FlameInset),
                contentAlignment = Alignment.TopEnd,
            ) {
                FlameChip(state.streakDays)
            }
        }
        Box(
            modifier = GlanceModifier.fillMaxSize().padding(bottom = Dimens.Widget.PillBottom),
            contentAlignment = Alignment.BottomCenter,
        ) {
            // From 160% font the pill hugs its text, so "32 min" never runs out of room.
            val huge = fit == WidgetTextFit.HUGE
            val horizontal = if (huge) Dimens.Widget.PillPaddingHorizontalHugeText else Dimens.Widget.PillPaddingHorizontal
            Row(
                modifier = GlanceModifier
                    .background(ImageProvider(R.drawable.widget_pill))
                    .padding(horizontal = horizontal, vertical = Dimens.Widget.PillPaddingVertical),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Home's timer bar in one dot: the mood's colour (none while asleep, or where the text needs the room).
                if (!state.isSleeping && !huge) {
                    Oval(moodColor(state.mood), GlanceModifier.size(Dimens.Widget.MoodDot, Dimens.Widget.MoodDot))
                    Spacer(GlanceModifier.width(Dimens.Widget.MoodDotGap))
                }
                Text(
                    text = timeText(context, state),
                    style = labelStyle(Ink, FontWeight.Bold, TextAlign.Center),
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * The room tile: wall, lower wall and floor come from [WidgetRoom]'s background drawable; the
 * window, the rug and the pet are stacked over it, each placed from the tile's top or bottom.
 */
@Composable
private fun RoomTile(state: WidgetUiState, fit: WidgetTextFit) {
    val large = fit == WidgetTextFit.LARGE
    val width = if (large) Dimens.Widget.MediumRoomWidthLargeText else Dimens.Widget.MediumRoomWidth
    Box(
        modifier = GlanceModifier
            .width(width)
            .fillMaxHeight()
            .background(ImageProvider(state.room.medium)),
    ) {
        RoomWindow(state.room)
        if (large) {
            Rug(state.room, Dimens.Widget.MediumRugWidthLargeText, Dimens.Widget.MediumRugHeightLargeText, Dimens.Widget.MediumRugBottomLargeText)
            StandingPet(state, Dimens.Widget.MediumPetHeightLargeText, Dimens.Widget.MediumPetBottomLargeText)
        } else {
            Rug(state.room, Dimens.Widget.MediumRugWidth, Dimens.Widget.MediumRugHeight, Dimens.Widget.MediumRugBottom)
            StandingPet(state, Dimens.Widget.MediumPetHeight, Dimens.Widget.MediumPetBottom)
        }
    }
}

/** A small window high on the wall: a white frame round the time of day's sky, as on Home. */
@Composable
private fun RoomWindow(room: WidgetRoom) {
    Box(
        modifier = GlanceModifier.fillMaxSize().padding(start = Dimens.Widget.WindowInset, top = Dimens.Widget.WindowInset),
        contentAlignment = Alignment.TopStart,
    ) {
        Box(
            modifier = GlanceModifier
                .size(Dimens.Widget.WindowWidth, Dimens.Widget.WindowHeight)
                .background(fixed(room.palette.windowFrame))
                .padding(Dimens.Widget.WindowFrame),
        ) {
            Box(modifier = GlanceModifier.fillMaxSize().background(fixed(room.palette.sky))) {}
        }
    }
}

/** The rug the pet stands on: its edge colour with the rug inset by [Dimens.Widget.RugEdge]. */
@Composable
private fun Rug(room: WidgetRoom, width: Dp, height: Dp, bottom: Dp) {
    Box(
        modifier = GlanceModifier.fillMaxSize().padding(bottom = bottom),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(modifier = GlanceModifier.size(width, height), contentAlignment = Alignment.Center) {
            Oval(room.palette.rugEdge, GlanceModifier.size(width, height))
            Oval(room.palette.rug, GlanceModifier.size(width - Dimens.Widget.RugEdge * 2, height - Dimens.Widget.RugEdge * 2))
        }
    }
}

@Composable
private fun Oval(color: Color, modifier: GlanceModifier) {
    Image(
        provider = ImageProvider(R.drawable.widget_oval),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        colorFilter = ColorFilter.tint(fixed(color)),
        modifier = modifier,
    )
}

/** The pet at [height], its feet on the rug: [bottom] is from the tile's bottom to the image's. */
@Composable
private fun StandingPet(state: WidgetUiState, height: Dp, bottom: Dp) {
    Box(
        modifier = GlanceModifier.fillMaxSize().padding(bottom = bottom),
        contentAlignment = Alignment.BottomCenter,
    ) {
        PetImage(state, GlanceModifier.size(height * PET_IMAGE_ASPECT, height))
    }
}

/** Width over height of the widget's pet images (480×504). */
private const val PET_IMAGE_ASPECT = 480f / 504f

/**
 * How the medium widget makes room for the user's font size. The text is never shrunk below it;
 * the text column takes priority and the pet gives way, because the 4×2 widget can be as short
 * as 110 dp and the pet is decoration (its mood is in the minutes and, for TalkBack, in words).
 */
internal enum class WidgetTextFit {
    /** Up to 100%: pet at full width, every line. */
    REGULAR,

    /** Above 100% (e.g. 130%): a smaller pet so "since last break" and "Take a break" fit whole. */
    LARGE,

    /**
     * From 160% (e.g. 200%): no pet, and the "since last break" line is left out, as on the small
     * widget, so the minutes and the button still fit 110 dp. TalkBack still reads the whole sentence.
     */
    HUGE;

    companion object {
        private const val HUGE_FROM = 1.6f

        fun of(fontScale: Float): WidgetTextFit = when {
            fontScale <= 1f -> REGULAR
            fontScale < HUGE_FROM -> LARGE
            else -> HUGE
        }
    }
}

@Composable
private fun MediumContent(state: WidgetUiState, fit: WidgetTextFit, tall: Boolean) {
    val context = LocalContext.current
    Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        // From 160% font the room gives way and the text gets the whole card.
        if (fit != WidgetTextFit.HUGE) RoomTile(state, fit)
        val huge = fit == WidgetTextFit.HUGE
        val horizontal = if (huge) Dimens.Widget.PaddingHugeText else Dimens.Widget.Padding
        val vertical = if (huge) Dimens.Widget.ColumnPaddingVerticalHugeText else Dimens.Widget.ColumnPaddingVertical
        Column(
            modifier = GlanceModifier.defaultWeight().fillMaxHeight().padding(horizontal = horizontal, vertical = vertical),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val celebration = state.celebration
            when {
                state.isSleeping -> {
                    TitleRow(context.getString(R.string.widget_sleeping_title), state.streakDays)
                    Text(text = context.getString(R.string.widget_asleep_detail), style = labelStyle(InkMuted), maxLines = 2)
                }
                celebration != null -> CelebrationColumn(celebration, fit, tall)
                else -> Sitting(state, fit, tall)
            }
        }
    }
}

/**
 * The minutes and streak, "since 2:15 PM", Home's timer bar, then the named break and Done. The
 * 48 dp buttons come first: below 130 dp tall the "since" line is left out (TalkBack still reads it),
 * and above 100% font the bar is, so the text keeps the user's size.
 */
@Composable
private fun Sitting(state: WidgetUiState, fit: WidgetTextFit, tall: Boolean) {
    val context = LocalContext.current
    val time = timeText(context, state)
    val since = state.since?.let { clockText(context, it) }
    val showSince = since != null && tall && fit != WidgetTextFit.HUGE
    // When the "since" line is left out, TalkBack reads it with the minutes (and the pet, if hidden too).
    val spoken = if (fit == WidgetTextFit.HUGE) {
        context.getString(R.string.widget_cd_time_since, time, since.orEmpty(), petDescription(context, state))
    } else {
        context.getString(R.string.widget_cd_time_since_short, time, since.orEmpty())
    }
    TitleRow(time, state.streakDays, if (showSince) GlanceModifier else GlanceModifier.semantics { contentDescription = spoken })
    if (showSince) {
        Text(text = context.getString(R.string.widget_since_time, since), style = labelStyle(InkMuted), maxLines = 1)
    }
    if (fit == WidgetTextFit.REGULAR) {
        Spacer(GlanceModifier.height(Dimens.Widget.BarGap))
        TimerBar(state)
        Spacer(GlanceModifier.height(Dimens.Widget.ButtonGap))
    } else {
        Spacer(GlanceModifier.height(Dimens.Widget.ColumnGapLargeText))
    }
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BreakButton(state.suggestedBreak, GlanceModifier.defaultWeight())
        Spacer(GlanceModifier.width(Dimens.Widget.ButtonGap))
        DoneButton(state.suggestedBreak)
    }
}

/**
 * Right after the widget's Done: "Ahh, much better!", what the break paid and today's streak dots,
 * until the next 15-minute redraw or a new sit ([WidgetDone.stillShows]). No buttons: the break is done.
 */
@Composable
private fun CelebrationColumn(celebration: WidgetCelebration, fit: WidgetTextFit, tall: Boolean) {
    val context = LocalContext.current
    val line = context.getString(R.string.home_line_celebrate)
    val sparks = if (celebration.sparks > 0) {
        context.resources.getQuantityString(R.plurals.celebrate_sparks, celebration.sparks, celebration.sparks)
    } else {
        null
    }
    val goal = if (celebration.todayIsWorkDay && celebration.goal > 0) {
        context.getString(R.string.cd_home_streak_goal, celebration.todayDone.coerceAtMost(celebration.goal), celebration.goal)
    } else {
        null
    }
    val spoken = listOfNotNull(line, sparks, goal).joinToString(" ")
    if (fit == WidgetTextFit.HUGE) {
        // From 160% font one line has the room: what the break paid, or Bun's line for a repeat.
        Text(
            text = sparks ?: line,
            style = TextStyle(color = fixed(Ink), fontSize = Dimens.Widget.TitleSize, fontWeight = FontWeight.Bold),
            maxLines = 2,
            modifier = GlanceModifier.semantics { contentDescription = spoken },
        )
        return
    }
    Text(
        text = line,
        style = TextStyle(color = fixed(Ink), fontSize = Dimens.Widget.CelebrateTitleSize, fontWeight = FontWeight.Bold),
        maxLines = 2,
        modifier = GlanceModifier.semantics { contentDescription = spoken },
    )
    if (sparks != null) {
        Spacer(GlanceModifier.height(Dimens.Widget.CelebrateGap))
        Box(
            modifier = GlanceModifier
                .background(ImageProvider(R.drawable.widget_sparks_chip))
                .padding(horizontal = Dimens.Widget.SparksPaddingHorizontal, vertical = Dimens.Widget.SparksPaddingVertical),
        ) {
            Text(text = sparks, style = labelStyle(Ink, FontWeight.Bold), maxLines = 1)
        }
    }
    // The dots need the room: at 130% font only on a tall widget.
    if (goal != null && (fit == WidgetTextFit.REGULAR || tall)) {
        Spacer(GlanceModifier.height(Dimens.Widget.CelebrateGap))
        StreakDots(celebration)
    }
}

/** Home's "Streak goal" segments ("▬▬▭ 2 of 3"), green for the breaks done today. */
@Composable
private fun StreakDots(celebration: WidgetCelebration) {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        repeat(celebration.goal) { index ->
            val color = if (index < celebration.todayDone) DoneGreen else StreakSegmentIdle
            Image(
                provider = ImageProvider(R.drawable.widget_segment),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                colorFilter = ColorFilter.tint(fixed(color)),
                modifier = GlanceModifier.size(Dimens.Widget.SegmentWidth, Dimens.Widget.SegmentHeight),
            )
            Spacer(GlanceModifier.width(Dimens.Widget.SegmentGap))
        }
        Spacer(GlanceModifier.width(Dimens.Widget.SegmentGap))
        Text(
            text = context.getString(R.string.home_streak_progress, celebration.todayDone.coerceAtMost(celebration.goal), celebration.goal),
            style = labelStyle(InkMuted),
            maxLines = 1,
        )
    }
}

/** The minutes (or "Sleeping") with the streak's flame chip on the right, hidden at 0 as on Home. */
@Composable
private fun TitleRow(title: String, streakDays: Int, titleModifier: GlanceModifier = GlanceModifier) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text = title, style = titleStyle(), maxLines = 1, modifier = titleModifier.defaultWeight())
        if (streakDays > 0) FlameChip(streakDays)
    }
}

/** Home's streak flame chip: the flame and the days in a row ("5"), read as "5-day streak." */
@Composable
private fun FlameChip(days: Int) {
    val context = LocalContext.current
    val spoken = context.resources.getQuantityString(R.plurals.cd_home_streak_days, days, days)
    Row(
        modifier = GlanceModifier
            .background(ImageProvider(R.drawable.widget_flame_chip))
            .padding(
                start = Dimens.Widget.FlamePaddingStart,
                end = Dimens.Widget.FlamePaddingEnd,
                top = Dimens.Widget.FlamePaddingVertical,
                bottom = Dimens.Widget.FlamePaddingVertical,
            )
            .semantics { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_flame),
            contentDescription = null,
            modifier = GlanceModifier.size(Dimens.Widget.FlameIcon, Dimens.Widget.FlameIcon),
        )
        Spacer(GlanceModifier.width(Dimens.Widget.FlameGap))
        Text(
            text = NumberFormat.getIntegerInstance(context.resources.configuration.locales[0]).format(days),
            style = labelStyle(FlameChipText, FontWeight.Bold),
            maxLines = 1,
        )
    }
}

/** Home's timer bar: the share of the break interval sat so far, in the mood's colour. */
@Composable
private fun TimerBar(state: WidgetUiState) {
    LinearProgressIndicator(
        progress = state.progress,
        modifier = GlanceModifier.fillMaxWidth().height(Dimens.Widget.BarHeight),
        color = fixed(moodColor(state.mood)),
        backgroundColor = fixed(Track),
    )
}

@Composable
private fun PetImage(state: WidgetUiState, modifier: GlanceModifier) {
    val context = LocalContext.current
    Image(
        provider = ImageProvider(state.petImage),
        contentDescription = petDescription(context, state),
        contentScale = ContentScale.Fit,
        modifier = modifier,
    )
}

/** The suggested break by name ("Neck stretch"), yellow: opens its guided session. */
@Composable
private fun BreakButton(type: BreakType, modifier: GlanceModifier) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .height(Dimens.Widget.ButtonHeight)
            .background(ImageProvider(R.drawable.widget_button_background))
            .padding(horizontal = Dimens.Widget.ButtonHorizontalPadding)
            .clickable(startBreak(context, type)),
        contentAlignment = Alignment.Center,
    ) {
        // Two lines on the narrowest widget ("Shoulder / rolls"), never cut.
        Text(
            text = context.getString(type.labelRes),
            style = TextStyle(color = fixed(Ink), fontSize = Dimens.Widget.ButtonTextSize, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
            maxLines = 2,
        )
    }
}

/**
 * The green Done: marks [type] done without opening the app, paying as the notification's Done
 * does ([WidgetDoneAction]). Shown only while awake and unlocked.
 */
@Composable
private fun DoneButton(type: BreakType) {
    val context = LocalContext.current
    val spoken = context.getString(R.string.widget_cd_done, context.getString(type.labelRes))
    Box(
        modifier = GlanceModifier
            .size(Dimens.Widget.DoneSize, Dimens.Widget.DoneSize)
            .background(ImageProvider(R.drawable.widget_done_background))
            .clickable(actionRunCallback<WidgetDoneAction>(actionParametersOf(BreakTypeParam to type.name)))
            .semantics { contentDescription = spoken },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_check),
            contentDescription = null,
            colorFilter = ColorFilter.tint(fixed(Card)),
            modifier = GlanceModifier.size(Dimens.Widget.DoneIcon, Dimens.Widget.DoneIcon),
        )
    }
}

private val BreakTypeParam = ActionParameters.Key<String>(WidgetDone.PARAM_BREAK_TYPE)

private fun petDescription(context: Context, state: WidgetUiState): String =
    context.getString(R.string.widget_cd_pet, state.petName, context.getString(moodLabel(state.mood)))

private fun timeText(context: Context, state: WidgetUiState): String {
    val minutes = state.minutes ?: return context.getString(R.string.widget_sleeping_short)
    return context.resources.getQuantityString(R.plurals.home_minutes, minutes, minutes)
}

/** "2:15 PM" or "14:15", as the phone's 12/24-hour setting says (the same form as Home's times). */
private fun clockText(context: Context, time: LocalTime): String =
    formatClockTime(time, DateFormat.is24HourFormat(context), context.resources.configuration.locales[0])

/** Home's timer bar colours: happy green, tired orange, stiff coral. */
private fun moodColor(mood: Mood): Color = when (mood) {
    Mood.TIRED -> TimerTired
    Mood.STIFF -> TimerStiff
    else -> TimerHappy
}

private fun moodLabel(mood: Mood): Int = when (mood) {
    Mood.HAPPY, Mood.CELEBRATE, Mood.STRETCH -> R.string.widget_mood_happy
    Mood.TIRED -> R.string.widget_mood_tired
    Mood.STIFF -> R.string.widget_mood_stiff
    Mood.SLEEPING -> R.string.widget_mood_sleeping
}

private fun titleStyle() = TextStyle(color = fixed(Ink), fontSize = Dimens.Widget.TitleSize, fontWeight = FontWeight.Bold)

private fun labelStyle(color: Color, weight: FontWeight = FontWeight.Medium, align: TextAlign = TextAlign.Start) =
    TextStyle(color = fixed(color), fontSize = Dimens.Widget.LabelSize, fontWeight = weight, textAlign = align)

/** The app is light-only, so the widget uses the same colour in dark mode. */
private fun fixed(color: Color): ColorProvider = DayNightColor(day = color, night = color)

private fun openApp(context: Context): Action = actionStartActivity(Intent(context, MainActivity::class.java))

private fun startBreak(context: Context, type: BreakType): Action =
    actionStartActivity(MainActivity.startBreakIntent(context, type))

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 110, heightDp = 110)
@Composable
internal fun WidgetSmallPreview() {
    WidgetContent(WidgetPreviewStates.Tired, WigglebunWidget.SMALL)
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 250, heightDp = 110)
@Composable
internal fun WidgetMediumPreview() {
    WidgetContent(WidgetPreviewStates.Tired, WigglebunWidget.MEDIUM)
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 250, heightDp = 130)
@Composable
internal fun WidgetMediumCelebratingPreview() {
    WidgetContent(WidgetPreviewStates.Celebrating, WigglebunWidget.MEDIUM_TALL)
}

internal object WidgetPreviewStates {
    private val AT_2_15_PM = LocalTime.of(14, 15)
    val Happy = WidgetUiState(Mood.HAPPY, minutes = 8, pet = PetId.BUN, petName = "Bun", suggestedBreak = BreakType.NECK, progress = 8 / 45f, since = LocalTime.of(14, 39), streakDays = 5)
    val Tired = WidgetUiState(Mood.TIRED, minutes = 32, pet = PetId.BUN, petName = "Bun", suggestedBreak = BreakType.NECK, progress = 32 / 45f, since = AT_2_15_PM, streakDays = 5)
    val MorningHappy = Happy.copy(timeOfDay = TimeOfDay.Morning, since = LocalTime.of(9, 52))
    val EveningTired = Tired.copy(timeOfDay = TimeOfDay.Evening, since = LocalTime.of(17, 3))
    val NightStiff = WidgetUiState(Mood.STIFF, minutes = 52, pet = PetId.BUN, petName = "Bun", suggestedBreak = BreakType.STAND_UP, timeOfDay = TimeOfDay.Night, progress = 1f, since = LocalTime.of(21, 8), streakDays = 5)
    val Stiff = WidgetUiState(Mood.STIFF, minutes = 52, pet = PetId.BUN, petName = "Bun", suggestedBreak = BreakType.STAND_UP, progress = 1f, since = LocalTime.of(13, 55), streakDays = 5)
    val Sleeping = WidgetUiState(Mood.SLEEPING, minutes = null, pet = PetId.BUN, petName = "Bun", suggestedBreak = BreakType.STAND_UP, streakDays = 5)
    val ToastHappy = Happy.copy(pet = PetId.TOAST, petName = "Toast")
    val ToastTired = Tired.copy(pet = PetId.TOAST, petName = "Toast")

    /** No streak yet (a first day): no flame chip. */
    val TiredNoStreak = Tired.copy(streakDays = 0)

    /** A long streak: the chip's widest likely number. */
    val TiredLongStreak = Tired.copy(streakDays = 120)

    /** Right after the widget's Done: the third break of the day, 5 sparks. */
    val Celebrating = Happy.copy(minutes = 0, progress = 0f, since = LocalTime.of(14, 47), celebration = WidgetCelebration(sparks = 5, todayDone = 3, goal = 3, todayIsWorkDay = true))

    /** A repeat of a type already done today: no sparks, the dots at 2 of 3. */
    val CelebratingRepeat = Celebrating.copy(celebration = WidgetCelebration(sparks = 0, todayDone = 2, goal = 3, todayIsWorkDay = true))

    /** The suggested break with the longest name, for the narrowest widget. */
    val TiredShoulders = Tired.copy(suggestedBreak = BreakType.SHOULDERS)

    /** Just started sitting: an empty bar. */
    val JustStarted = Happy.copy(minutes = 0, progress = 0f, since = LocalTime.of(14, 47))
}
