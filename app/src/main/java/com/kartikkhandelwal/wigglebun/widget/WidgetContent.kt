package com.kartikkhandelwal.wigglebun.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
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
import com.kartikkhandelwal.wigglebun.ui.theme.Dimens
import com.kartikkhandelwal.wigglebun.ui.theme.Ink
import com.kartikkhandelwal.wigglebun.ui.theme.InkMuted

/**
 * Widget UI (CLAUDE.md §8). Stateless, so previews and screenshot tests can render it.
 * Small (2×2): Bun's room with the minutes on a pill, tap opens the app. Medium (4×2): a room tile
 * on the left and the minutes with a "Take a break" button on the white card.
 */
@Composable
fun WidgetContent(state: WidgetUiState, medium: Boolean) {
    val context = LocalContext.current
    val fit = WidgetTextFit.of(context.resources.configuration.fontScale)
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
        if (medium) MediumContent(state, fit) else SmallContent(state, fit)
    }
}

@Composable
private fun SmallContent(state: WidgetUiState, fit: WidgetTextFit) {
    val context = LocalContext.current
    Box(modifier = GlanceModifier.fillMaxSize()) {
        RoomWindow(state.room)
        Rug(state.room, Dimens.Widget.SmallRugWidth, Dimens.Widget.SmallRugHeight, Dimens.Widget.SmallRugBottom)
        StandingPet(state, Dimens.Widget.SmallPetHeight, Dimens.Widget.SmallPetBottom)
        Box(
            modifier = GlanceModifier.fillMaxSize().padding(bottom = Dimens.Widget.PillBottom),
            contentAlignment = Alignment.BottomCenter,
        ) {
            // From 160% font the pill hugs its text, so "32 min" never runs out of room.
            val horizontal = if (fit == WidgetTextFit.HUGE) Dimens.Widget.PillPaddingHorizontalHugeText else Dimens.Widget.PillPaddingHorizontal
            Box(
                modifier = GlanceModifier
                    .background(ImageProvider(R.drawable.widget_pill))
                    .padding(horizontal = horizontal, vertical = Dimens.Widget.PillPaddingVertical),
                contentAlignment = Alignment.Center,
            ) {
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
private fun MediumContent(state: WidgetUiState, fit: WidgetTextFit) {
    val context = LocalContext.current
    Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        // From 160% font the room gives way and the text gets the whole card.
        if (fit != WidgetTextFit.HUGE) RoomTile(state, fit)
        val padding = if (fit == WidgetTextFit.HUGE) Dimens.Widget.PaddingHugeText else Dimens.Widget.Padding
        Column(
            modifier = GlanceModifier.defaultWeight().fillMaxHeight().padding(horizontal = padding, vertical = Dimens.Widget.PaddingHugeText),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.isSleeping) {
                Text(text = context.getString(R.string.widget_sleeping_title), style = titleStyle(), maxLines = 1)
                Text(text = context.getString(R.string.widget_asleep_detail), style = labelStyle(InkMuted), maxLines = 2)
            } else {
                val time = timeText(context, state)
                if (fit == WidgetTextFit.HUGE) {
                    val spoken = context.getString(R.string.widget_cd_time_and_pet, time, petDescription(context, state))
                    Text(text = time, style = titleStyle(), maxLines = 1, modifier = GlanceModifier.semantics { contentDescription = spoken })
                } else {
                    Text(text = time, style = titleStyle(), maxLines = 1)
                    Text(text = context.getString(R.string.widget_since_break), style = labelStyle(InkMuted), maxLines = 1)
                }
                val gap = if (fit == WidgetTextFit.REGULAR) Dimens.Widget.ColumnGap else Dimens.Widget.ColumnGapLargeText
                Spacer(GlanceModifier.height(gap))
                BreakButton(state.suggestedBreak)
            }
        }
    }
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

@Composable
private fun BreakButton(type: BreakType) {
    val context = LocalContext.current
    Box(
        modifier = GlanceModifier
            .height(Dimens.Widget.ButtonHeight)
            .background(ImageProvider(R.drawable.widget_button_background))
            .padding(horizontal = Dimens.Widget.ButtonHorizontalPadding)
            .clickable(startBreak(context, type)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = context.getString(R.string.widget_take_break),
            style = TextStyle(color = fixed(Ink), fontSize = Dimens.Widget.ButtonTextSize, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
    }
}

private fun petDescription(context: Context, state: WidgetUiState): String =
    context.getString(R.string.widget_cd_pet, state.petName, context.getString(moodLabel(state.mood)))

private fun timeText(context: Context, state: WidgetUiState): String {
    val minutes = state.minutes ?: return context.getString(R.string.widget_sleeping_short)
    return context.resources.getQuantityString(R.plurals.home_minutes, minutes, minutes)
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
    WidgetContent(WidgetPreviewStates.Tired, medium = false)
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 250, heightDp = 110)
@Composable
internal fun WidgetMediumPreview() {
    WidgetContent(WidgetPreviewStates.Tired, medium = true)
}

internal object WidgetPreviewStates {
    val Happy = WidgetUiState(Mood.HAPPY, minutes = 8, pet = PetId.BUN, petName = "Bun", suggestedBreak = BreakType.NECK)
    val Tired = WidgetUiState(Mood.TIRED, minutes = 32, pet = PetId.BUN, petName = "Bun", suggestedBreak = BreakType.NECK)
    val MorningHappy = Happy.copy(timeOfDay = TimeOfDay.Morning)
    val EveningTired = Tired.copy(timeOfDay = TimeOfDay.Evening)
    val NightStiff = WidgetUiState(Mood.STIFF, minutes = 52, pet = PetId.BUN, petName = "Bun", suggestedBreak = BreakType.STAND_UP, timeOfDay = TimeOfDay.Night)
    val Stiff = WidgetUiState(Mood.STIFF, minutes = 52, pet = PetId.BUN, petName = "Bun", suggestedBreak = BreakType.STAND_UP)
    val Sleeping = WidgetUiState(Mood.SLEEPING, minutes = null, pet = PetId.BUN, petName = "Bun", suggestedBreak = BreakType.STAND_UP)
    val ToastHappy = WidgetUiState(Mood.HAPPY, minutes = 8, pet = PetId.TOAST, petName = "Toast", suggestedBreak = BreakType.NECK)
    val ToastTired = WidgetUiState(Mood.TIRED, minutes = 32, pet = PetId.TOAST, petName = "Toast", suggestedBreak = BreakType.NECK)
}
