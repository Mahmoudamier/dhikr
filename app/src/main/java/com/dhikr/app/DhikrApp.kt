package com.dhikr.app

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import com.dhikr.app.data.ActiveSessionEntity
import com.dhikr.app.data.AppSettings
import com.dhikr.app.data.DhikrDatabase
import com.dhikr.app.data.DhikrRepository
import com.dhikr.app.data.SettingsRepository
import com.dhikr.app.update.UpdateManager
import com.dhikr.app.util.Haptics
import com.dhikr.app.util.SoundPlayer
import com.dhikr.app.widget.WidgetUpdater
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Process-wide object graph. Everything is local: Room + DataStore. The only network use is the
 * opt-in update check against GitHub Releases (see [UpdateManager]); there are no background
 * services and no periodic work.
 */
class AppGraph(context: Context) {

    private val appContext = context.applicationContext

    val database: DhikrDatabase = DhikrDatabase.getInstance(appContext)
    val settingsRepository = SettingsRepository(appContext)
    val haptics = Haptics(appContext)
    val soundPlayer = SoundPlayer(appContext)
    val repository = DhikrRepository(appContext, database)
    val updateManager = UpdateManager(appContext)

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /**
     * Handles one tap: immediate haptic/sound feedback, then one durable increment.
     * Lives in the process scope so a tap is not cancelled if the screen is torn down right away.
     */
    fun handleTap(settings: AppSettings) {
        giveImmediateFeedback(settings)
        appScope.launch {
            val next = repository.increment()
            giveGoalFeedbackIfNeeded(next, settings)
        }
    }

    /** Same as [handleTap] but suspends until the increment is committed. Used by the widget receiver. */
    suspend fun handleTapAndWait(settings: AppSettings): ActiveSessionEntity {
        giveImmediateFeedback(settings)
        val next = repository.increment()
        giveGoalFeedbackIfNeeded(next, settings)
        return next
    }

    private fun giveImmediateFeedback(settings: AppSettings) {
        if (settings.vibrationEnabled) {
            haptics.performPress(settings.vibrationStrength)
        }
        if (settings.soundEnabled) {
            soundPlayer.playClick()
        }
    }

    private fun giveGoalFeedbackIfNeeded(next: ActiveSessionEntity, settings: AppSettings) {
        val target = next.target
        if (target != null && next.count == target && settings.vibrationEnabled && settings.goalHapticEnabled) {
            haptics.performGoal(settings.vibrationStrength)
        }
    }
}

class DhikrApp : Application() {

    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        // The app is Arabic-only; this keeps platform-provided Arabic names consistent everywhere.
        Locale.setDefault(Locale.forLanguageTag("ar"))
        graph = AppGraph(this)
        // Keep home-screen widgets fresh right after process start / device reboot.
        WidgetUpdater.updateAll(this, graph.repository.active.value)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Re-inflate widgets so day/night resources follow the system theme immediately.
        if (::graph.isInitialized) {
            WidgetUpdater.updateAll(this, graph.repository.active.value)
        }
    }

    override fun onTerminate() {
        graph.soundPlayer.release()
        super.onTerminate()
    }
}
