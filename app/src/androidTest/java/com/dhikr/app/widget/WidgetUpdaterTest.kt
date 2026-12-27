package com.dhikr.app.widget

import android.content.Context
import android.view.ContextThemeWrapper
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhikr.app.R
import com.dhikr.app.data.ActiveSessionEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Inflates the real widget RemoteViews on a device/emulator and checks what the user actually sees:
 * count, title, progress text in natural Arabic order, zero state and target-less state.
 */
@RunWith(AndroidJUnit4::class)
class WidgetUpdaterTest {

    private val context: Context
        get() = ContextThemeWrapper(
            ApplicationProvider.getApplicationContext(),
            android.R.style.Theme_Material_Light
        )

    private fun inflate(kind: WidgetKind, active: ActiveSessionEntity): View {
        val parent = FrameLayout(context)
        return WidgetUpdater.buildRemoteViews(context, kind, active).apply(context, parent)
    }

    private fun sample(count: Int = 7, target: Int? = 33, title: String = "الاستغفار") =
        ActiveSessionEntity(
            id = 1,
            title = title,
            count = count,
            target = target,
            startedAt = 1L,
            lastActivityAt = 2L
        )

    @Test
    fun mediumWidgetShowsCountTitleAndNaturalArabicProgress() {
        val root = inflate(WidgetKind.MEDIUM, sample())

        assertEquals("٧", root.findViewById<TextView>(R.id.widget_count).text.toString())
        assertEquals("الاستغفار", root.findViewById<TextView>(R.id.widget_title).text.toString())
        assertEquals("٧ من ٣٣", root.findViewById<TextView>(R.id.widget_progress_text).text.toString())
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.widget_progress_container).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.widget_zero).visibility)
    }

    @Test
    fun zeroCountShowsTheDotGlyphInsteadOfTheGeometricZero() {
        val root = inflate(WidgetKind.SMALL, sample(count = 0))

        assertEquals("", root.findViewById<TextView>(R.id.widget_count).text.toString())
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.widget_zero).visibility)
    }

    @Test
    fun customWidgetShowsGoalBadgeOnlyAfterReachingTheTarget() {
        val reached = inflate(WidgetKind.CUSTOM, sample(count = 33, target = 33))
        assertEquals(View.VISIBLE, reached.findViewById<View>(R.id.widget_badge).visibility)
        assertEquals("٣٣ من ٣٣", reached.findViewById<TextView>(R.id.widget_progress_text).text.toString())

        val inProgress = inflate(WidgetKind.CUSTOM, sample(count = 12, target = 33))
        assertEquals(View.GONE, inProgress.findViewById<View>(R.id.widget_badge).visibility)
    }

    @Test
    fun widgetWithoutTargetHidesTheProgressRow() {
        val root = inflate(WidgetKind.CUSTOM, sample(count = 5, target = null, title = "ذكر"))

        assertEquals("٥", root.findViewById<TextView>(R.id.widget_count).text.toString())
        assertEquals(View.GONE, root.findViewById<View>(R.id.widget_progress_container).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.widget_badge).visibility)
    }

    @Test
    fun blankTitleFallsBackToTheAppName() {
        val root = inflate(WidgetKind.MEDIUM, sample(title = "   "))

        assertEquals(
            context.getString(R.string.widget_default_title),
            root.findViewById<TextView>(R.id.widget_title).text.toString()
        )
    }
}
