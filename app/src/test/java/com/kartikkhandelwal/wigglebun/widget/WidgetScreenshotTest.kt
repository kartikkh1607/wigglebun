package com.kartikkhandelwal.wigglebun.widget

import android.app.Application
import android.content.Context
import android.os.Looper
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.ui.unit.DpSize
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.kartikkhandelwal.wigglebun.ui.pet.TestPetNames
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.roundToInt

/**
 * The widget as the launcher would show it: Glance content → RemoteViews → inflated views.
 * Reference PNGs: app/src/test/screenshots/widget_*.png.
 */
@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi", application = Application::class)
class WidgetScreenshotTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun capture(name: String, state: WidgetUiState, size: DpSize) {
        val medium = size.width >= WigglebunWidget.MEDIUM.width
        val remoteViews = runBlocking {
            GlanceRemoteViews().compose(context, size) { WidgetContent(state, medium) }.remoteViews
        }
        val density = context.resources.displayMetrics.density
        val width = (size.width.value * density).roundToInt()
        val height = (size.height.value * density).roundToInt()
        // Roborazzi captures views inside an Activity window, like a launcher hosting the widget.
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val host = FrameLayout(activity)
        host.addView(remoteViews.apply(activity, host), FrameLayout.LayoutParams(width, height))
        activity.setContentView(host, FrameLayout.LayoutParams(width, height))
        shadowOf(Looper.getMainLooper()).idle()
        host.captureRoboImage("widget_$name.png")
    }

    @Test
    fun smallHappy() = capture("small_happy", WidgetPreviewStates.Happy, WigglebunWidget.SMALL)

    @Test
    fun smallStiff() = capture("small_stiff", WidgetPreviewStates.Stiff, WigglebunWidget.SMALL)

    @Test
    fun mediumTired() = capture("medium_tired", WidgetPreviewStates.Tired, WigglebunWidget.MEDIUM)

    @Test
    fun mediumSleeping() = capture("medium_sleeping", WidgetPreviewStates.Sleeping, WigglebunWidget.MEDIUM)

    // ---- Bun's room: the window follows the time of day (the afternoon is the default above). ----

    @Test
    fun smallMorning() = capture("small_morning", WidgetPreviewStates.MorningHappy, WigglebunWidget.SMALL)

    @Test
    fun mediumMorning() = capture("medium_morning", WidgetPreviewStates.MorningHappy, WigglebunWidget.MEDIUM)

    @Test
    fun mediumEvening() = capture("medium_evening", WidgetPreviewStates.EveningTired, WigglebunWidget.MEDIUM)

    @Test
    fun smallNight() = capture("small_night", WidgetPreviewStates.NightStiff, WigglebunWidget.SMALL)

    @Test
    fun mediumNight() = capture("medium_night", WidgetPreviewStates.NightStiff, WigglebunWidget.MEDIUM)

    @Test
    fun smallSleeping() = capture("small_sleeping", WidgetPreviewStates.Sleeping, WigglebunWidget.SMALL)

    @Test
    @Config(fontScale = 2.0f)
    fun smallSleepingFontScale200() = capture("small_sleeping_font_2_0", WidgetPreviewStates.Sleeping, WigglebunWidget.SMALL)

    /** M8: a collection pet on the widget (its own images, same ground line as Bun). */
    @Test
    fun smallToastHappy() = capture("small_toast_happy", WidgetPreviewStates.ToastHappy, WigglebunWidget.SMALL)

    @Test
    fun mediumToastTired() = capture("medium_toast_tired", WidgetPreviewStates.ToastTired, WigglebunWidget.MEDIUM)

    // ---- A max-length pet name (MAX_PET_NAME_LENGTH). The widget only says it to TalkBack (in the
    // pet image's description), so these guard that a long name never reaches the layout. ----

    private val longName = WidgetPreviewStates.Tired.copy(petName = TestPetNames.WIDEST)

    @Test
    fun smallLongName() = capture("small_long_name", longName, WigglebunWidget.SMALL)

    @Test
    fun mediumLongName() = capture("medium_long_name", longName, WigglebunWidget.MEDIUM)

    @Test
    @Config(fontScale = 1.3f)
    fun smallLongNameFontScale130() = capture("small_long_name_font_1_3", longName, WigglebunWidget.SMALL)

    @Test
    @Config(fontScale = 1.3f)
    fun mediumLongNameFontScale130() = capture("medium_long_name_font_1_3", longName, WigglebunWidget.MEDIUM)

    // ---- Font scale on the medium widget: the text keeps the user's size; the pet gives way. ----

    @Test
    fun mediumFontScale100() = capture("medium_font_1_0", WidgetPreviewStates.Tired, WigglebunWidget.MEDIUM)

    @Test
    @Config(fontScale = 1.3f)
    fun mediumFontScale130() = capture("medium_font_1_3", WidgetPreviewStates.Tired, WigglebunWidget.MEDIUM)

    @Test
    @Config(fontScale = 2.0f)
    fun mediumFontScale200() = capture("medium_font_2_0", WidgetPreviewStates.Tired, WigglebunWidget.MEDIUM)

    @Test
    @Config(fontScale = 2.0f)
    fun mediumSleepingFontScale200() = capture("medium_sleeping_font_2_0", WidgetPreviewStates.Sleeping, WigglebunWidget.MEDIUM)

    @Test
    @Config(fontScale = 2.0f)
    fun smallFontScale200() = capture("small_font_2_0", WidgetPreviewStates.Tired, WigglebunWidget.SMALL)
}
