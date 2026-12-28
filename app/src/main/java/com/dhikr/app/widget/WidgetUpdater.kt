package com.dhikr.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.dhikr.app.DhikrApp
import com.dhikr.app.MainActivity
import com.dhikr.app.R
import com.dhikr.app.ScreenOffActivity
import com.dhikr.app.data.ActiveSessionEntity
import com.dhikr.app.data.AdhkarItem
import com.dhikr.app.data.AdhkarPeriod
import com.dhikr.app.data.AppSettings
import com.dhikr.app.data.DhikrRepository
import com.dhikr.app.data.goalReached
import com.dhikr.app.ui.theme.MAX_SUPPORTED_FONT_SCALE
import com.dhikr.app.ui.theme.effectiveFontScale
import com.dhikr.app.util.ArabicText
import com.dhikr.app.util.HijriDate
import com.dhikr.app.util.HijriDateInfo
import com.dhikr.app.util.Occasions
import com.dhikr.app.util.UpcomingOccasion
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Every home-screen widget the app offers.
 *
 *  - Counter widgets (SMALL, STRIP, MEDIUM, CUSTOM) are interactive: «+» adds a dhikr without
 *    opening the app, and the large one also has «−» (undo) and a shortcut to screen-off mode.
 *  - ADHKAR, HIJRI and STATS are informational: they show the day's wird, the hijri date with the
 *    next occasion, and lifetime totals. Tapping them opens the matching screen in the app.
 *  - SHORTCUTS is a row of four one-tap shortcuts: tasbeeh, screen-off mode, adhkar, history.
 */
enum class WidgetKind(val layoutRes: Int) {
    SMALL(R.layout.widget_small),
    STRIP(R.layout.widget_strip),
    MEDIUM(R.layout.widget_medium),
    CUSTOM(R.layout.widget_custom),
    ADHKAR(R.layout.widget_adhkar),
    HIJRI(R.layout.widget_hijri),
    STATS(R.layout.widget_stats),
    SHORTCUTS(R.layout.widget_shortcuts)
}

/** One immutable snapshot rendered into every widget instance. */
data class WidgetData(
    val active: ActiveSessionEntity,
    val totalCount: Long = 0L,
    val totalSessions: Int = 0,
    val hijri: HijriDateInfo = HijriDate.today(),
    val weekday: String = "",
    val occasion: UpcomingOccasion? = null,
    val adhkar: AdhkarItem? = null,
    val adhkarPeriod: AdhkarPeriod = AdhkarPeriod.MORNING
)

/** Builds the snapshot for a given moment; [now]/[hour] are injectable so tests are deterministic. */
fun composeWidgetData(
    active: ActiveSessionEntity,
    settings: AppSettings = AppSettings.DEFAULT,
    totals: DhikrRepository.Totals? = null,
    now: LocalDate = LocalDate.now(),
    hour: Int = LocalTime.now().hour
): WidgetData {
    val shifted = now.plusDays(settings.hijriOffsetDays.toLong())
    val ofDay = WidgetContent.adhkarOfDay(now, hour)
    return WidgetData(
        active = active,
        totalCount = totals?.totalCount ?: 0L,
        totalSessions = totals?.sessions ?: 0,
        hijri = HijriDate.fromLocalDate(shifted),
        weekday = WidgetContent.weekdayName(shifted),
        occasion = Occasions.next(shifted),
        adhkar = ofDay.item,
        adhkarPeriod = ofDay.period
    )
}

/**
 * Renders and updates every widget directly from the live counter, the lifetime totals, the
 * settings and today's date. Updates are push-based on taps and app changes, plus a 30-minute
 * system refresh for the three date-dependent widgets (adhkar of the day, hijri date, totals).
 */
object WidgetUpdater {

    const val ACTION_WIDGET_INCREMENT = "com.dhikr.app.action.WIDGET_INCREMENT"
    const val ACTION_WIDGET_DECREMENT = "com.dhikr.app.action.WIDGET_DECREMENT"

    private const val REQUEST_OPEN_APP = 4101
    private const val REQUEST_INCREMENT = 4103
    private const val REQUEST_DECREMENT = 4104
    private const val REQUEST_SCREEN_OFF = 4105
    private const val REQUEST_PERIOD_MORNING = 4110
    private const val REQUEST_PERIOD_EVENING = 4111
    private const val REQUEST_TAB_HOME = 4120
    private const val REQUEST_TAB_ADHKAR = 4121
    private const val REQUEST_TAB_HISTORY = 4122

    /** Eleven beads on the large widget: ten tenths of the goal plus the closing bead. */
    const val BEAD_COUNT = 11

    private val BEAD_IDS = intArrayOf(
        R.id.widget_bead_0, R.id.widget_bead_1, R.id.widget_bead_2, R.id.widget_bead_3,
        R.id.widget_bead_4, R.id.widget_bead_5, R.id.widget_bead_6, R.id.widget_bead_7,
        R.id.widget_bead_8, R.id.widget_bead_9, R.id.widget_bead_10
    )

    private val PROVIDERS = listOf(
        SmallDhikrWidgetProvider::class.java to WidgetKind.SMALL,
        StripDhikrWidgetProvider::class.java to WidgetKind.STRIP,
        MediumDhikrWidgetProvider::class.java to WidgetKind.MEDIUM,
        CustomDhikrWidgetProvider::class.java to WidgetKind.CUSTOM,
        AdhkarWidgetProvider::class.java to WidgetKind.ADHKAR,
        HijriWidgetProvider::class.java to WidgetKind.HIJRI,
        StatsWidgetProvider::class.java to WidgetKind.STATS,
        ShortcutsWidgetProvider::class.java to WidgetKind.SHORTCUTS
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Fire-and-forget refresh used after every committed change in the app or a widget tap. */
    fun refresh(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            try {
                updateAll(appContext)
            } catch (_: Exception) {
                // A launcher/widget-host failure must never affect the counter.
            }
        }
    }

    /** Loads a fresh snapshot from the app graph. Returns null when the process has no graph yet. */
    suspend fun loadData(context: Context): WidgetData? {
        val app = context.applicationContext as? DhikrApp ?: return null
        return try {
            val settings = app.graph.settingsRepository.settings.first()
            val totals = app.graph.repository.totals()
            composeWidgetData(app.graph.repository.active.value, settings, totals)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun updateAll(context: Context) {
        val data = loadData(context) ?: return
        updateAll(context, data)
    }

    fun updateAll(context: Context, data: WidgetData) {
        try {
            val manager = AppWidgetManager.getInstance(context)
            val app = context.applicationContext
            for ((provider, kind) in PROVIDERS) {
                updateIds(context, manager, manager.getAppWidgetIds(ComponentName(app, provider)), kind, data)
            }
        } catch (_: Exception) {
            // Ignore widget-host failures.
        }
    }

    fun updateIds(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
        kind: WidgetKind,
        data: WidgetData
    ) {
        if (ids.isEmpty()) return
        try {
            for (id in ids) {
                manager.updateAppWidget(id, buildRemoteViews(context, kind, data))
            }
        } catch (_: Exception) {
            // Ignore individual widget-host errors.
        }
    }

    /** Convenience overload for the counter widgets and tests: only the live counter is known. */
    fun buildRemoteViews(context: Context, kind: WidgetKind, active: ActiveSessionEntity): RemoteViews =
        buildRemoteViews(context, kind, composeWidgetData(active))

    fun buildRemoteViews(context: Context, kind: WidgetKind, data: WidgetData): RemoteViews {
        val views = RemoteViews(context.packageName, kind.layoutRes)
        views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context))

        return when (kind) {
            WidgetKind.SMALL -> bindSmall(context, views, data)
            WidgetKind.STRIP -> bindStrip(context, views, data)
            WidgetKind.MEDIUM -> bindMedium(context, views, data)
            WidgetKind.CUSTOM -> bindCustom(context, views, data)
            WidgetKind.ADHKAR -> bindAdhkar(context, views, data)
            WidgetKind.HIJRI -> bindHijri(context, views, data)
            WidgetKind.STATS -> bindStats(context, views, data)
            WidgetKind.SHORTCUTS -> bindShortcuts(context, views)
        }
    }

    private fun bindSmall(context: Context, views: RemoteViews, data: WidgetData): RemoteViews {
        bindCount(views, data.active.count)
        views.setTextViewText(R.id.widget_title, displayTitle(context, data.active))
        views.setOnClickPendingIntent(R.id.widget_plus, incrementPendingIntent(context))
        applyClampedTextSizes(context, views, WidgetKind.SMALL)
        return views
    }

    private fun bindStrip(context: Context, views: RemoteViews, data: WidgetData): RemoteViews {
        val active = data.active
        bindCount(views, active.count)
        views.setTextViewText(R.id.widget_title, displayTitle(context, active))
        val target = active.target
        if (target != null && target > 0) {
            views.setViewVisibility(R.id.widget_progress, View.VISIBLE)
            views.setProgressBar(R.id.widget_progress, 100, progressPercent(active), false)
        } else {
            views.setViewVisibility(R.id.widget_progress, View.GONE)
        }
        views.setOnClickPendingIntent(R.id.widget_plus, incrementPendingIntent(context))
        applyClampedTextSizes(context, views, WidgetKind.STRIP)
        return views
    }

    private fun bindMedium(context: Context, views: RemoteViews, data: WidgetData): RemoteViews {
        val active = data.active
        bindCount(views, active.count)
        views.setTextViewText(R.id.widget_title, displayTitle(context, active))
        val target = active.target
        if (target != null && target > 0) {
            views.setViewVisibility(R.id.widget_progress_container, View.VISIBLE)
            views.setProgressBar(R.id.widget_progress, 100, progressPercent(active), false)
            views.setTextViewText(R.id.widget_progress_text, ArabicText.formatProgress(active.count, target))
        } else {
            views.setViewVisibility(R.id.widget_progress_container, View.GONE)
        }
        views.setOnClickPendingIntent(R.id.widget_plus, incrementPendingIntent(context))
        applyClampedTextSizes(context, views, WidgetKind.MEDIUM)
        return views
    }

    private fun bindCustom(context: Context, views: RemoteViews, data: WidgetData): RemoteViews {
        val active = data.active
        bindCount(views, active.count)
        views.setTextViewText(R.id.widget_title, displayTitle(context, active))
        val target = active.target
        if (target != null && target > 0) {
            views.setViewVisibility(R.id.widget_progress_container, View.VISIBLE)
            val fraction = (active.count.toFloat() / target.toFloat()).coerceIn(0f, 1f)
            val filled = (fraction * BEAD_COUNT).roundToInt().coerceIn(0, BEAD_COUNT)
            val gold = ContextCompat.getColor(context, R.color.widget_gold)
            val empty = ContextCompat.getColor(context, R.color.widget_bead_empty)
            BEAD_IDS.forEachIndexed { index, id ->
                views.setTextColor(id, if (index < filled) gold else empty)
            }
            views.setTextViewText(R.id.widget_progress_text, ArabicText.formatProgress(active.count, target))
            views.setViewVisibility(R.id.widget_badge, if (active.goalReached()) View.VISIBLE else View.GONE)
        } else {
            views.setViewVisibility(R.id.widget_progress_container, View.GONE)
            views.setViewVisibility(R.id.widget_badge, View.GONE)
        }
        views.setOnClickPendingIntent(R.id.widget_plus, incrementPendingIntent(context))
        views.setOnClickPendingIntent(R.id.widget_undo, decrementPendingIntent(context))
        views.setOnClickPendingIntent(R.id.widget_screenoff, screenOffPendingIntent(context))
        applyClampedTextSizes(context, views, WidgetKind.CUSTOM)
        return views
    }

    private fun bindAdhkar(context: Context, views: RemoteViews, data: WidgetData): RemoteViews {
        val morning = data.adhkarPeriod == AdhkarPeriod.MORNING
        views.setTextViewText(
            R.id.widget_adhkar_period,
            context.getString(if (morning) R.string.widget_adhkar_morning else R.string.widget_adhkar_evening)
        )
        views.setImageViewResource(
            R.id.widget_adhkar_icon,
            if (morning) R.drawable.ic_widget_sun else R.drawable.ic_widget_moon
        )
        val item = data.adhkar
        if (item != null) {
            views.setTextViewText(R.id.widget_adhkar_text, item.text)
            views.setTextViewText(R.id.widget_adhkar_title, item.title)
            views.setViewVisibility(R.id.widget_adhkar_count, View.VISIBLE)
            views.setTextViewText(R.id.widget_adhkar_count, item.countLabel)
        } else {
            views.setViewVisibility(R.id.widget_adhkar_count, View.GONE)
        }
        views.setOnClickPendingIntent(R.id.widget_root, openPeriodPendingIntent(context, data.adhkarPeriod))
        applyClampedTextSizes(context, views, WidgetKind.ADHKAR)
        return views
    }

    private fun bindHijri(context: Context, views: RemoteViews, data: WidgetData): RemoteViews {
        views.setTextViewText(R.id.widget_hijri_day, ArabicText.formatNumber(data.hijri.day))
        views.setTextViewText(R.id.widget_hijri_month, HijriDate.formatMonthYear(data.hijri))
        views.setTextViewText(R.id.widget_hijri_weekday, data.weekday)
        val occasion = data.occasion
        if (occasion != null) {
            views.setTextViewText(R.id.widget_hijri_occasion, Occasions.label(occasion))
            val color = ContextCompat.getColor(
                context,
                if (occasion.daysUntil == 0L) R.color.widget_gold else R.color.widget_muted
            )
            views.setTextColor(R.id.widget_hijri_occasion, color)
        } else {
            views.setTextViewText(R.id.widget_hijri_occasion, context.getString(R.string.widget_hijri_no_occasion))
        }
        applyClampedTextSizes(context, views, WidgetKind.HIJRI)
        return views
    }

    private fun bindStats(context: Context, views: RemoteViews, data: WidgetData): RemoteViews {
        val zero = data.totalCount <= 0L
        views.setTextViewText(R.id.widget_stats_total, if (zero) "" else ArabicText.formatNumber(data.totalCount))
        views.setViewVisibility(R.id.widget_zero, if (zero) View.VISIBLE else View.GONE)
        views.setTextViewText(R.id.widget_stats_sessions, WidgetContent.sessionsLabel(data.totalSessions))
        views.setOnClickPendingIntent(
            R.id.widget_root,
            openTabPendingIntent(context, MainActivity.TAB_HISTORY)
        )
        applyClampedTextSizes(context, views, WidgetKind.STATS)
        return views
    }

    private fun bindShortcuts(context: Context, views: RemoteViews): RemoteViews {
        views.setOnClickPendingIntent(
            R.id.widget_shortcut_home,
            openTabPendingIntent(context, MainActivity.TAB_HOME)
        )
        views.setOnClickPendingIntent(R.id.widget_shortcut_screenoff, screenOffPendingIntent(context))
        views.setOnClickPendingIntent(
            R.id.widget_shortcut_adhkar,
            openTabPendingIntent(context, MainActivity.TAB_ADHKAR)
        )
        views.setOnClickPendingIntent(
            R.id.widget_shortcut_history,
            openTabPendingIntent(context, MainActivity.TAB_HISTORY)
        )
        applyClampedTextSizes(context, views, WidgetKind.SHORTCUTS)
        return views
    }

    private fun bindCount(views: RemoteViews, count: Int) {
        val isZero = count == 0
        // Tajawal renders the Arabic-Indic zero as a geometric diamond; show a classic rounded dot
        // instead at the starting state so "٠" is unmistakable.
        views.setTextViewText(R.id.widget_count, if (isZero) "" else ArabicText.formatNumber(count))
        views.setViewVisibility(R.id.widget_zero, if (isZero) View.VISIBLE else View.GONE)
    }

    private fun displayTitle(context: Context, active: ActiveSessionEntity): String =
        active.title.trim().ifBlank { context.getString(R.string.widget_default_title) }

    private fun progressPercent(active: ActiveSessionEntity): Int {
        val target = active.target ?: return 0
        if (target <= 0) return 0
        return ((active.count.toDouble() / target.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    }

    /**
     * Widget text is declared in sp in the layouts, so the launcher would blow it up with the
     * device font scale and push it out of the fixed widget bounds. Re-apply each label at its
     * design size multiplied by the same clamped scale the app itself uses. The compact 2×2
     * widgets cap it a little lower (1.2×) so their two lines always fit.
     */
    private fun applyClampedTextSizes(context: Context, views: RemoteViews, kind: WidgetKind) {
        val density = context.resources.displayMetrics.density
        val scale = effectiveFontScale(context.resources.configuration.fontScale)
        fun size(sp: Float, cap: Float = MAX_SUPPORTED_FONT_SCALE): Float =
            sp * density * scale.coerceAtMost(cap)
        val unit = TypedValue.COMPLEX_UNIT_PX
        when (kind) {
            WidgetKind.SMALL -> views.setTextViewTextSize(R.id.widget_title, unit, size(11f))
            WidgetKind.STRIP -> views.setTextViewTextSize(R.id.widget_title, unit, size(12f))
            WidgetKind.MEDIUM -> {
                views.setTextViewTextSize(R.id.widget_title, unit, size(13f))
                views.setTextViewTextSize(R.id.widget_progress_text, unit, size(11f))
            }
            WidgetKind.CUSTOM -> {
                views.setTextViewTextSize(R.id.widget_title, unit, size(14f))
                views.setTextViewTextSize(R.id.widget_progress_text, unit, size(12f))
                views.setTextViewTextSize(R.id.widget_badge, unit, size(11f))
                views.setTextViewTextSize(R.id.widget_hint, unit, size(12f))
                for (id in BEAD_IDS) views.setTextViewTextSize(id, unit, size(13f))
            }
            WidgetKind.ADHKAR -> {
                views.setTextViewTextSize(R.id.widget_adhkar_period, unit, size(12f))
                views.setTextViewTextSize(R.id.widget_adhkar_count, unit, size(11f))
                views.setTextViewTextSize(R.id.widget_adhkar_title, unit, size(11f))
                views.setTextViewTextSize(R.id.widget_adhkar_hint, unit, size(10f))
            }
            WidgetKind.HIJRI -> {
                views.setTextViewTextSize(R.id.widget_hijri_label, unit, size(11f, 1.2f))
                views.setTextViewTextSize(R.id.widget_hijri_day, unit, size(38f, 1.2f))
                views.setTextViewTextSize(R.id.widget_hijri_month, unit, size(13f, 1.2f))
                views.setTextViewTextSize(R.id.widget_hijri_weekday, unit, size(11f, 1.2f))
                views.setTextViewTextSize(R.id.widget_hijri_occasion, unit, size(11f, 1.2f))
            }
            WidgetKind.STATS -> {
                views.setTextViewTextSize(R.id.widget_stats_title, unit, size(11f))
                views.setTextViewTextSize(R.id.widget_stats_sessions, unit, size(11f))
            }
            WidgetKind.SHORTCUTS -> {
                views.setTextViewTextSize(R.id.widget_shortcut_home_label, unit, size(10f, 1.2f))
                views.setTextViewTextSize(R.id.widget_shortcut_screenoff_label, unit, size(10f, 1.2f))
                views.setTextViewTextSize(R.id.widget_shortcut_adhkar_label, unit, size(10f, 1.2f))
                views.setTextViewTextSize(R.id.widget_shortcut_history_label, unit, size(10f, 1.2f))
            }
        }
    }

    private fun mainIntent(context: Context): Intent =
        Intent(context.applicationContext, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

    private fun openAppPendingIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context.applicationContext,
            REQUEST_OPEN_APP,
            mainIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun openPeriodPendingIntent(context: Context, period: AdhkarPeriod): PendingIntent {
        val requestCode = if (period == AdhkarPeriod.MORNING) REQUEST_PERIOD_MORNING else REQUEST_PERIOD_EVENING
        val intent = mainIntent(context).putExtra(MainActivity.EXTRA_OPEN_PERIOD, period.key)
        return PendingIntent.getActivity(
            context.applicationContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun openTabPendingIntent(context: Context, tab: String): PendingIntent {
        val requestCode = when (tab) {
            MainActivity.TAB_HOME -> REQUEST_TAB_HOME
            MainActivity.TAB_ADHKAR -> REQUEST_TAB_ADHKAR
            else -> REQUEST_TAB_HISTORY
        }
        val intent = mainIntent(context).putExtra(MainActivity.EXTRA_OPEN_TAB, tab)
        return PendingIntent.getActivity(
            context.applicationContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun screenOffPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context.applicationContext, ScreenOffActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context.applicationContext,
            REQUEST_SCREEN_OFF,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun incrementPendingIntent(context: Context): PendingIntent =
        actionPendingIntent(context, ACTION_WIDGET_INCREMENT, REQUEST_INCREMENT)

    private fun decrementPendingIntent(context: Context): PendingIntent =
        actionPendingIntent(context, ACTION_WIDGET_DECREMENT, REQUEST_DECREMENT)

    private fun actionPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context.applicationContext, DhikrWidgetActionReceiver::class.java).apply {
            this.action = action
            // Let the very first tap work even right after the app was force-stopped.
            addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
        }
        return PendingIntent.getBroadcast(
            context.applicationContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

abstract class BaseDhikrWidgetProvider : AppWidgetProvider() {

    protected abstract val kind: WidgetKind

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).launch {
            try {
                val data = WidgetUpdater.loadData(context) ?: return@launch
                WidgetUpdater.updateIds(context, appWidgetManager, appWidgetIds, kind, data)
            } catch (_: Exception) {
                // Never crash the launcher process; the next refresh will retry.
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        WidgetUpdater.refresh(context)
    }
}

class SmallDhikrWidgetProvider : BaseDhikrWidgetProvider() {
    override val kind: WidgetKind = WidgetKind.SMALL
}

class StripDhikrWidgetProvider : BaseDhikrWidgetProvider() {
    override val kind: WidgetKind = WidgetKind.STRIP
}

class MediumDhikrWidgetProvider : BaseDhikrWidgetProvider() {
    override val kind: WidgetKind = WidgetKind.MEDIUM
}

class CustomDhikrWidgetProvider : BaseDhikrWidgetProvider() {
    override val kind: WidgetKind = WidgetKind.CUSTOM
}

class AdhkarWidgetProvider : BaseDhikrWidgetProvider() {
    override val kind: WidgetKind = WidgetKind.ADHKAR
}

class HijriWidgetProvider : BaseDhikrWidgetProvider() {
    override val kind: WidgetKind = WidgetKind.HIJRI
}

class StatsWidgetProvider : BaseDhikrWidgetProvider() {
    override val kind: WidgetKind = WidgetKind.STATS
}

class ShortcutsWidgetProvider : BaseDhikrWidgetProvider() {
    override val kind: WidgetKind = WidgetKind.SHORTCUTS
}

/**
 * Handles the widget «+» and «−» buttons without opening the app. goAsync() keeps the process
 * alive until the change has been committed and every widget has been refreshed.
 */
class DhikrWidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if (action != WidgetUpdater.ACTION_WIDGET_INCREMENT && action != WidgetUpdater.ACTION_WIDGET_DECREMENT) return

        val pendingResult = goAsync()
        val app = context.applicationContext as? DhikrApp
        if (app == null) {
            pendingResult.finish()
            return
        }

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope.launch {
            try {
                val settings = app.graph.settingsRepository.settings.first()
                if (action == WidgetUpdater.ACTION_WIDGET_INCREMENT) {
                    app.graph.handleTapAndWait(settings)
                } else {
                    app.graph.repository.decrement()
                }
                WidgetUpdater.updateAll(context)
            } catch (_: Exception) {
                // Never crash the launcher process; the last committed counter remains on disk.
            } finally {
                pendingResult.finish()
            }
        }
    }
}
