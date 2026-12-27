package com.dhikr.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import android.util.TypedValue
import com.dhikr.app.DhikrApp
import com.dhikr.app.MainActivity
import com.dhikr.app.R
import com.dhikr.app.data.ActiveSessionEntity
import com.dhikr.app.data.AppSettings
import com.dhikr.app.data.SettingsRepository
import com.dhikr.app.data.goalReached
import com.dhikr.app.ui.theme.effectiveFontScale
import com.dhikr.app.util.ArabicText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class WidgetKind(val layoutRes: Int) {
    SMALL(R.layout.widget_small),
    MEDIUM(R.layout.widget_medium),
    CUSTOM(R.layout.widget_custom)
}

/**
 * Renders and updates all three home-screen widgets directly from the live counter.
 * Updates are push-based only (on tap, on app/widget changes, on configuration changes) — there is
 * no periodic polling and updatePeriodMillis is 0.
 */
object WidgetUpdater {

    const val ACTION_WIDGET_INCREMENT = "com.dhikr.app.action.WIDGET_INCREMENT"
    private const val REQUEST_OPEN_APP = 4101
    private const val REQUEST_INCREMENT = 4103

    fun updateAll(context: Context, active: ActiveSessionEntity) {
        try {
            val manager = AppWidgetManager.getInstance(context)
            val app = context.applicationContext
            updateIds(
                context, manager,
                manager.getAppWidgetIds(ComponentName(app, SmallDhikrWidgetProvider::class.java)),
                WidgetKind.SMALL, active
            )
            updateIds(
                context, manager,
                manager.getAppWidgetIds(ComponentName(app, MediumDhikrWidgetProvider::class.java)),
                WidgetKind.MEDIUM, active
            )
            updateIds(
                context, manager,
                manager.getAppWidgetIds(ComponentName(app, CustomDhikrWidgetProvider::class.java)),
                WidgetKind.CUSTOM, active
            )
        } catch (_: Exception) {
            // A launcher/widget-host failure must never affect the counter.
        }
    }

    fun updateIds(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
        kind: WidgetKind,
        active: ActiveSessionEntity
    ) {
        if (ids.isEmpty()) return
        try {
            for (id in ids) {
                manager.updateAppWidget(id, buildRemoteViews(context, kind, active))
            }
        } catch (_: Exception) {
            // Ignore individual widget-host errors.
        }
    }

    fun buildRemoteViews(context: Context, kind: WidgetKind, active: ActiveSessionEntity): RemoteViews {
        val views = RemoteViews(context.packageName, kind.layoutRes)
        val openIntent = openAppPendingIntent(context)
        val incrementIntent = incrementPendingIntent(context)
        val countText = ArabicText.formatNumber(active.count)
        val isZero = active.count == 0

        // Tajawal renders the Arabic-Indic zero as a geometric diamond; show a classic
        // rounded dot instead at the starting state so "٠" is unmistakable.
        views.setTextViewText(R.id.widget_count, if (isZero) "" else countText)
        views.setViewVisibility(R.id.widget_zero, if (isZero) View.VISIBLE else View.GONE)
        views.setOnClickPendingIntent(R.id.widget_count, openIntent)
        views.setOnClickPendingIntent(R.id.widget_zero, openIntent)
        views.setOnClickPendingIntent(R.id.widget_plus, incrementIntent)

        if (kind == WidgetKind.SMALL) {
            return views
        }

        val title = active.title.trim().ifBlank { context.getString(R.string.widget_default_title) }
        views.setTextViewText(R.id.widget_title, title)
        views.setOnClickPendingIntent(R.id.widget_title, openIntent)

        val target = active.target
        if (target != null && target > 0) {
            views.setViewVisibility(R.id.widget_progress_container, View.VISIBLE)
            val percent = ((active.count.toDouble() / target.toDouble()) * 100.0).toInt().coerceIn(0, 100)
            views.setProgressBar(R.id.widget_progress, 100, percent, false)
            views.setTextViewText(
                R.id.widget_progress_text,
                ArabicText.formatProgress(active.count, target)
            )
            if (kind == WidgetKind.CUSTOM) {
                views.setViewVisibility(
                    R.id.widget_badge,
                    if (active.goalReached()) View.VISIBLE else View.GONE
                )
            }
        } else {
            views.setViewVisibility(R.id.widget_progress_container, View.GONE)
            if (kind == WidgetKind.CUSTOM) {
                views.setViewVisibility(R.id.widget_badge, View.GONE)
            }
        }

        if (kind == WidgetKind.CUSTOM) {
            views.setOnClickPendingIntent(R.id.widget_logo, openIntent)
            views.setOnClickPendingIntent(R.id.widget_hint, openIntent)
        }
        applyClampedTextSizes(context, views, kind)
        return views
    }

    /**
     * Widget text is declared in sp in the layouts, so the launcher would blow it up with the
     * device font scale and push it out of the fixed widget bounds. Re-apply each label at its
     * design size multiplied by the same clamped scale the app itself uses, so the widget stays
     * fully readable at any accessibility font setting.
     */
    private fun applyClampedTextSizes(context: Context, views: RemoteViews, kind: WidgetKind) {
        if (kind == WidgetKind.SMALL) return
        val density = context.resources.displayMetrics.density
        val scale = effectiveFontScale(context.resources.configuration.fontScale)
        fun px(sp: Float): Float = sp * density * scale
        val custom = kind == WidgetKind.CUSTOM
        views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_PX, px(if (custom) 14f else 13f))
        views.setTextViewTextSize(R.id.widget_progress_text, TypedValue.COMPLEX_UNIT_PX, px(if (custom) 12f else 11f))
        if (custom) {
            views.setTextViewTextSize(R.id.widget_badge, TypedValue.COMPLEX_UNIT_PX, px(11f))
            views.setTextViewTextSize(R.id.widget_hint, TypedValue.COMPLEX_UNIT_PX, px(12f))
        }
    }

    private fun openAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context.applicationContext, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context.applicationContext,
            REQUEST_OPEN_APP,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun incrementPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context.applicationContext, DhikrWidgetActionReceiver::class.java).apply {
            action = ACTION_WIDGET_INCREMENT
            // Let the very first "+" tap work even right after the app was force-stopped.
            addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
        }
        return PendingIntent.getBroadcast(
            context.applicationContext,
            REQUEST_INCREMENT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

abstract class BaseDhikrWidgetProvider : AppWidgetProvider() {

    protected abstract val kind: WidgetKind

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val app = context.applicationContext as? DhikrApp ?: return
        WidgetUpdater.updateIds(context, appWidgetManager, appWidgetIds, kind, app.graph.repository.active.value)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val app = context.applicationContext as? DhikrApp ?: return
        WidgetUpdater.updateIds(
            context, appWidgetManager, intArrayOf(appWidgetId), kind, app.graph.repository.active.value
        )
    }
}

class SmallDhikrWidgetProvider : BaseDhikrWidgetProvider() {
    override val kind: WidgetKind = WidgetKind.SMALL
}

class MediumDhikrWidgetProvider : BaseDhikrWidgetProvider() {
    override val kind: WidgetKind = WidgetKind.MEDIUM
}

class CustomDhikrWidgetProvider : BaseDhikrWidgetProvider() {
    override val kind: WidgetKind = WidgetKind.CUSTOM
}

/**
 * Handles the widget "+" button without opening the app. goAsync() keeps the process alive until
 * the increment has been committed and the widgets have been refreshed.
 */
class DhikrWidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != WidgetUpdater.ACTION_WIDGET_INCREMENT) return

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
                val next = app.graph.handleTapAndWait(settings)
                WidgetUpdater.updateAll(context, next)
            } catch (_: Exception) {
                // Never crash the launcher process; the last committed counter remains on disk.
            } finally {
                pendingResult.finish()
            }
        }
    }
}
