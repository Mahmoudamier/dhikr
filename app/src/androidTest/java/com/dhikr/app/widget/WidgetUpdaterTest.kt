package com.dhikr.app.widget

import android.content.Context
import android.content.res.Configuration
import android.view.ContextThemeWrapper
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.core.content.ContextCompat
import com.dhikr.app.R
import com.dhikr.app.data.ActiveSessionEntity
import com.dhikr.app.data.AdhkarCatalog
import com.dhikr.app.data.AdhkarPeriod
import com.dhikr.app.data.DhikrRepository
import com.dhikr.app.ui.theme.MAX_SUPPORTED_FONT_SCALE
import com.dhikr.app.util.HijriDateInfo
import com.dhikr.app.util.UpcomingOccasion
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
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

    @Test
    fun widgetLabelsAreClampedWhenTheSystemFontIsHuge() {
        // Simulate a device set to the largest font scale (2.0x): the labels must stay at their
        // design size multiplied by the capped scale, so they cannot overflow the widget bounds.
        val base = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration(base.resources.configuration).apply { fontScale = 2.0f }
        val huge = ContextThemeWrapper(
            base.createConfigurationContext(config),
            android.R.style.Theme_Material_Light
        )
        val parent = FrameLayout(huge)
        val root = WidgetUpdater.buildRemoteViews(huge, WidgetKind.CUSTOM, sample()).apply(huge, parent)

        val density = huge.resources.displayMetrics.density
        val title = root.findViewById<TextView>(R.id.widget_title)
        val hint = root.findViewById<TextView>(R.id.widget_hint)
        assertEquals(14f * density * MAX_SUPPORTED_FONT_SCALE, title.textSize, 0.5f)
        assertEquals(12f * density * MAX_SUPPORTED_FONT_SCALE, hint.textSize, 0.5f)
        assertTrue(title.textSize < 14f * density * 2.0f)
    }

    private fun data(
        active: ActiveSessionEntity = sample(),
        total: Long = 0L,
        sessions: Int = 0,
        period: AdhkarPeriod = AdhkarPeriod.MORNING,
        dhikrId: String? = null,
        daysUntil: Long = 8L
    ): WidgetData = composeWidgetData(
        active = active,
        totals = DhikrRepository.Totals(total, sessions),
        now = LocalDate.of(2026, 12, 28),
        hour = 8
    ).copy(
        hijri = HijriDateInfo(day = 19, month = 7, year = 1448),
        weekday = "الاثنين",
        occasion = UpcomingOccasion("الإسراء والمعراج", daysUntil, 27, 7),
        adhkar = dhikrId?.let { AdhkarCatalog.byId(it) },
        adhkarPeriod = period
    )

    private fun inflateData(kind: WidgetKind, data: WidgetData): View {
        val parent = FrameLayout(context)
        return WidgetUpdater.buildRemoteViews(context, kind, data).apply(context, parent)
    }

    private fun beadColors(root: View): List<Int> = listOf(
        R.id.widget_bead_0, R.id.widget_bead_1, R.id.widget_bead_2, R.id.widget_bead_3,
        R.id.widget_bead_4, R.id.widget_bead_5, R.id.widget_bead_6, R.id.widget_bead_7,
        R.id.widget_bead_8, R.id.widget_bead_9, R.id.widget_bead_10
    ).map { root.findViewById<TextView>(it).currentTextColor }

    @Test
    fun smallWidgetShowsTheTitleNextToThePlusButton() {
        val root = inflateData(WidgetKind.SMALL, data())

        assertEquals("الاستغفار", root.findViewById<TextView>(R.id.widget_title).text.toString())
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.widget_plus).visibility)
    }

    @Test
    fun stripWidgetShowsProgressOnlyWhenThereIsATarget() {
        val withTarget = inflateData(WidgetKind.STRIP, data(active = sample(count = 22, target = 33)))
        assertEquals("٢٢", withTarget.findViewById<TextView>(R.id.widget_count).text.toString())
        assertEquals("الاستغفار", withTarget.findViewById<TextView>(R.id.widget_title).text.toString())
        assertEquals(View.VISIBLE, withTarget.findViewById<View>(R.id.widget_progress).visibility)

        val noTarget = inflateData(WidgetKind.STRIP, data(active = sample(count = 22, target = null)))
        assertEquals(View.GONE, noTarget.findViewById<View>(R.id.widget_progress).visibility)
    }

    @Test
    fun customWidgetFillsBeadsInProportionToProgress() {
        val root = inflateData(WidgetKind.CUSTOM, data(active = sample(count = 12, target = 33)))
        val colors = beadColors(root)
        val gold = ContextCompat.getColor(context, R.color.widget_gold)
        val empty = ContextCompat.getColor(context, R.color.widget_bead_empty)

        // 12 of 33 ≈ 4 of 11 beads.
        assertEquals(List(4) { gold } + List(7) { empty }, colors)
    }

    @Test
    fun customWidgetBeadsGoFromEmptyAtZeroToAllGoldAtTheGoal() {
        val gold = ContextCompat.getColor(context, R.color.widget_gold)
        val empty = ContextCompat.getColor(context, R.color.widget_bead_empty)

        val atZero = beadColors(inflateData(WidgetKind.CUSTOM, data(active = sample(count = 0, target = 33))))
        assertEquals(List(11) { empty }, atZero)

        val atGoal = beadColors(inflateData(WidgetKind.CUSTOM, data(active = sample(count = 33, target = 33))))
        assertEquals(List(11) { gold }, atGoal)

        val beyondGoal = beadColors(inflateData(WidgetKind.CUSTOM, data(active = sample(count = 50, target = 33))))
        assertEquals(List(11) { gold }, beyondGoal)
    }

    @Test
    fun adhkarWidgetShowsTheDailyDhikrWithItsWirdTitleAndCountLabel() {
        val item = AdhkarCatalog.byId("morning:5")!!
        val root = inflateData(WidgetKind.ADHKAR, data(period = AdhkarPeriod.MORNING, dhikrId = "morning:5"))

        assertEquals("ورد الصباح", root.findViewById<TextView>(R.id.widget_adhkar_period).text.toString())
        assertEquals(item.text, root.findViewById<TextView>(R.id.widget_adhkar_text).text.toString())
        assertEquals(item.title, root.findViewById<TextView>(R.id.widget_adhkar_title).text.toString())
        assertEquals(item.countLabel, root.findViewById<TextView>(R.id.widget_adhkar_count).text.toString())
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.widget_adhkar_count).visibility)
    }

    @Test
    fun adhkarWidgetSwitchesToTheEveningWird() {
        val item = AdhkarCatalog.byId("evening:4")!!
        val root = inflateData(WidgetKind.ADHKAR, data(period = AdhkarPeriod.EVENING, dhikrId = "evening:4"))

        assertEquals("ورد المساء", root.findViewById<TextView>(R.id.widget_adhkar_period).text.toString())
        assertEquals(item.text, root.findViewById<TextView>(R.id.widget_adhkar_text).text.toString())
    }

    @Test
    fun hijriWidgetShowsDayMonthYearWeekdayAndTheNextOccasion() {
        val root = inflateData(WidgetKind.HIJRI, data(daysUntil = 8))

        assertEquals("١٩", root.findViewById<TextView>(R.id.widget_hijri_day).text.toString())
        assertEquals("رجب ١٤٤٨ هـ", root.findViewById<TextView>(R.id.widget_hijri_month).text.toString())
        assertEquals("الاثنين", root.findViewById<TextView>(R.id.widget_hijri_weekday).text.toString())
        assertEquals("باقي ٨ أيام على الإسراء والمعراج", root.findViewById<TextView>(R.id.widget_hijri_occasion).text.toString())
        assertEquals(
            ContextCompat.getColor(context, R.color.widget_muted),
            root.findViewById<TextView>(R.id.widget_hijri_occasion).currentTextColor
        )
    }

    @Test
    fun hijriWidgetHighlightsAnOccasionThatIsToday() {
        val root = inflateData(WidgetKind.HIJRI, data(daysUntil = 0))

        assertEquals("اليوم: الإسراء والمعراج", root.findViewById<TextView>(R.id.widget_hijri_occasion).text.toString())
        assertEquals(
            ContextCompat.getColor(context, R.color.widget_gold),
            root.findViewById<TextView>(R.id.widget_hijri_occasion).currentTextColor
        )
    }

    @Test
    fun statsWidgetShowsLifetimeTotalsAndArabicSessionAgreement() {
        val root = inflateData(WidgetKind.STATS, data(total = 12450L, sessions = 34))
        assertEquals("١٢٬٤٥٠", root.findViewById<TextView>(R.id.widget_stats_total).text.toString())
        assertEquals("٣٤ جلسة", root.findViewById<TextView>(R.id.widget_stats_sessions).text.toString())
        assertEquals(View.GONE, root.findViewById<View>(R.id.widget_zero).visibility)

        val one = inflateData(WidgetKind.STATS, data(total = 33L, sessions = 1))
        assertEquals("جلسة واحدة", one.findViewById<TextView>(R.id.widget_stats_sessions).text.toString())
    }

    @Test
    fun statsWidgetShowsTheDotWhenNothingWasCountedYet() {
        val root = inflateData(WidgetKind.STATS, data(total = 0L, sessions = 0))

        assertEquals("", root.findViewById<TextView>(R.id.widget_stats_total).text.toString())
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.widget_zero).visibility)
        assertEquals("٠ جلسة", root.findViewById<TextView>(R.id.widget_stats_sessions).text.toString())
    }

    @Test
    fun shortcutsWidgetOffersFourLabeledShortcuts() {
        val root = inflateData(WidgetKind.SHORTCUTS, data())

        assertEquals("المسبحة", root.findViewById<TextView>(R.id.widget_shortcut_home_label).text.toString())
        assertEquals("وضع الذكر", root.findViewById<TextView>(R.id.widget_shortcut_screenoff_label).text.toString())
        assertEquals("الأذكار", root.findViewById<TextView>(R.id.widget_shortcut_adhkar_label).text.toString())
        assertEquals("السجل", root.findViewById<TextView>(R.id.widget_shortcut_history_label).text.toString())
    }

    @Test
    fun compactWidgetsCapTheFontScaleAtOnePointTwo() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration(base.resources.configuration).apply { fontScale = 2.0f }
        val huge = ContextThemeWrapper(
            base.createConfigurationContext(config),
            android.R.style.Theme_Material_Light
        )
        val density = huge.resources.displayMetrics.density
        val parent = FrameLayout(huge)
        val hijri = WidgetUpdater.buildRemoteViews(huge, WidgetKind.HIJRI, data()).apply(huge, parent)
        val day = hijri.findViewById<TextView>(R.id.widget_hijri_day)
        assertEquals(38f * density * 1.2f, day.textSize, 0.5f)
        assertNotEquals(38f * density * MAX_SUPPORTED_FONT_SCALE, day.textSize)
    }
}
