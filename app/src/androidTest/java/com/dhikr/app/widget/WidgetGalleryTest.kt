package com.dhikr.app.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.ContextThemeWrapper
import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dhikr.app.data.ActiveSessionEntity
import com.dhikr.app.data.AdhkarCatalog
import com.dhikr.app.data.AdhkarPeriod
import com.dhikr.app.util.HijriDateInfo
import com.dhikr.app.util.UpcomingOccasion
import java.io.File
import java.io.FileOutputStream
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Renders every widget at realistic launcher sizes (light + dark, normal and large font) into PNG
 * files for visual review. Not an assertion test: it writes to
 * /sdcard/Android/data/com.dhikr.app/files/widget-previews/ and the images are pulled with adb.
 */
@RunWith(AndroidJUnit4::class)
class WidgetGalleryTest {

    private val base: Context get() = ApplicationProvider.getApplicationContext()

    private fun sample(count: Int = 22, target: Int? = 33, title: String = "الاستغفار") =
        ActiveSessionEntity(
            id = 1,
            title = title,
            count = count,
            target = target,
            startedAt = 1L,
            lastActivityAt = 2L
        )

    private fun data(
        count: Int = 22,
        target: Int? = 33,
        title: String = "الاستغفار",
        total: Long = 12450L,
        sessions: Int = 34,
        period: AdhkarPeriod = AdhkarPeriod.MORNING,
        dhikrId: String? = "morning:5",
        daysUntil: Long = 8L
    ): WidgetData {
        val occasion = UpcomingOccasion("الإسراء والمعراج", daysUntil, 27, 7)
        return composeWidgetData(
            active = sample(count, target, title),
            totals = com.dhikr.app.data.DhikrRepository.Totals(total, sessions),
            now = java.time.LocalDate.of(2026, 12, 28),
            hour = if (period == AdhkarPeriod.MORNING) 8 else 20
        ).copy(
            hijri = HijriDateInfo(19, 7, 1448),
            weekday = "الاثنين",
            occasion = occasion,
            adhkar = dhikrId?.let { AdhkarCatalog.byId(it) },
            adhkarPeriod = period
        )
    }

    private fun render(
        kind: WidgetKind,
        data: WidgetData,
        widthDp: Int,
        heightDp: Int,
        dark: Boolean,
        fontScale: Float = 1f,
        name: String
    ) {
        val config = Configuration(base.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                (if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO)
            this.fontScale = fontScale
        }
        val ctx = ContextThemeWrapper(
            base.createConfigurationContext(config),
            android.R.style.Theme_Material_Light
        )
        val density = ctx.resources.displayMetrics.density
        val width = (widthDp * density).toInt()
        val height = (heightDp * density).toInt()
        val parent = FrameLayout(ctx)
        val view: View = WidgetUpdater.buildRemoteViews(ctx, kind, data).apply(ctx, parent)
        parent.addView(view)
        parent.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        parent.layout(0, 0, width, height)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        // A launcher-like backdrop so the rounded corners and shadowless card edges are visible.
        canvas.drawColor(if (dark) 0xFF0F1512.toInt() else 0xFFE7E1D3.toInt())
        parent.draw(canvas)

        val dir = File(ctx.getExternalFilesDir(null), "widget-previews").apply { mkdirs() }
        FileOutputStream(File(dir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun writesAllWidgetPreviewsForVisualReview() {
        for (dark in listOf(false, true)) {
            val mode = if (dark) "dark" else "light"
            render(WidgetKind.SMALL, data(), 156, 156, dark, name = "small_$mode.png")
            render(WidgetKind.STRIP, data(), 320, 76, dark, name = "strip_$mode.png")
            render(WidgetKind.MEDIUM, data(), 320, 156, dark, name = "medium_$mode.png")
            render(WidgetKind.CUSTOM, data(), 320, 236, dark, name = "custom_$mode.png")
            render(WidgetKind.ADHKAR, data(), 320, 156, dark, name = "adhkar_$mode.png")
            render(WidgetKind.HIJRI, data(), 156, 156, dark, name = "hijri_$mode.png")
            render(WidgetKind.STATS, data(), 156, 156, dark, name = "stats_$mode.png")
            render(WidgetKind.SHORTCUTS, data(), 320, 76, dark, name = "shortcuts_$mode.png")
        }
        // State variants.
        render(WidgetKind.CUSTOM, data(count = 33, target = 33), 320, 236, false, name = "custom_reached_light.png")
        render(WidgetKind.CUSTOM, data(count = 0, target = 33), 320, 236, false, name = "custom_zero_light.png")
        render(WidgetKind.CUSTOM, data(count = 5, target = null, title = ""), 320, 236, true, name = "custom_notarget_dark.png")
        render(WidgetKind.MEDIUM, data(count = 0, target = null), 320, 156, false, name = "medium_zero_notarget_light.png")
        render(WidgetKind.SMALL, data(count = 0), 156, 156, false, name = "small_zero_light.png")
        render(WidgetKind.STRIP, data(count = 100, target = 100, title = "لا إله إلا الله وحده لا شريك له"), 320, 76, false, name = "strip_long_title_light.png")
        render(WidgetKind.ADHKAR, data(period = AdhkarPeriod.EVENING, dhikrId = "evening:6"), 320, 156, true, name = "adhkar_evening_dark.png")
        render(WidgetKind.ADHKAR, data(period = AdhkarPeriod.EVENING, dhikrId = "evening:4"), 320, 156, false, name = "adhkar_evening_light.png")
        render(WidgetKind.HIJRI, data(daysUntil = 0L), 156, 156, false, name = "hijri_today_light.png")
        render(WidgetKind.STATS, data(total = 0, sessions = 0), 156, 156, false, name = "stats_zero_light.png")
        render(WidgetKind.STATS, data(total = 1234567, sessions = 1), 156, 156, true, name = "stats_huge_dark.png")
        // Large accessibility font (system clamps at 1.4× in the app; widgets apply the same cap).
        for (dark in listOf(false, true)) {
            val mode = if (dark) "dark" else "light"
            render(WidgetKind.SMALL, data(), 156, 156, dark, 1.4f, "font14_small_$mode.png")
            render(WidgetKind.STRIP, data(), 320, 76, dark, 1.4f, "font14_strip_$mode.png")
            render(WidgetKind.CUSTOM, data(), 320, 236, dark, 1.4f, "font14_custom_$mode.png")
            render(WidgetKind.ADHKAR, data(), 320, 156, dark, 1.4f, "font14_adhkar_$mode.png")
            render(WidgetKind.HIJRI, data(), 156, 156, dark, 1.4f, "font14_hijri_$mode.png")
            render(WidgetKind.STATS, data(), 156, 156, dark, 1.4f, "font14_stats_$mode.png")
            render(WidgetKind.SHORTCUTS, data(), 320, 76, dark, 1.4f, "font14_shortcuts_$mode.png")
        }
    }
}
