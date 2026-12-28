package com.dhikr.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dhikr.app.AppGraph
import com.dhikr.app.DhikrApp
import com.dhikr.app.data.ActiveSessionEntity
import com.dhikr.app.data.AdhkarPeriod
import com.dhikr.app.data.AppSettings
import com.dhikr.app.data.SessionEntity
import com.dhikr.app.data.TasbeehTheme
import com.dhikr.app.data.ThemeMode
import com.dhikr.app.data.VibrationStrength
import com.dhikr.app.reminder.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DhikrViewModel(application: Application) : AndroidViewModel(application) {

    val graph: AppGraph = (application as DhikrApp).graph
    private val repository = graph.repository
    private val settingsRepository = graph.settingsRepository

    val active: StateFlow<ActiveSessionEntity> = repository.active

    val sessions: StateFlow<List<SessionEntity>> = repository.sessions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    /** Null until the first DataStore emission, so the UI can avoid flashing the wrong theme. */
    val settings: StateFlow<AppSettings?> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null
    )

    /**
     * Set when the user taps a reminder notification; the adhkar page consumes it to open the
     * matching wird (morning or evening). Null when there is no pending request.
     */
    private val _requestedPeriod = MutableStateFlow<AdhkarPeriod?>(null)
    val requestedPeriod: StateFlow<AdhkarPeriod?> = _requestedPeriod.asStateFlow()

    fun requestPeriod(period: AdhkarPeriod) {
        if (period != AdhkarPeriod.MISCELLANEOUS) _requestedPeriod.value = period
    }

    fun consumeRequestedPeriod() {
        _requestedPeriod.value = null
    }

    /**
     * Set when a shortcut widget (or a launch intent) asks for a specific bottom-bar tab.
     * The navigation host consumes it, switches tab and clears the request.
     */
    private val _requestedRoute = MutableStateFlow<String?>(null)
    val requestedRoute: StateFlow<String?> = _requestedRoute.asStateFlow()

    fun requestRoute(route: String) {
        _requestedRoute.value = route
    }

    fun consumeRequestedRoute() {
        _requestedRoute.value = null
    }

    fun handleTap(settings: AppSettings) = graph.handleTap(settings)

    fun updateTarget(target: Int?) {
        viewModelScope.launch { repository.updateTarget(target) }
    }

    /** Links one of the adhkar (id, title, period, count) to the live counter as its goal. */
    fun applyDhikrGoal(
        dhikrId: String,
        title: String,
        description: String,
        target: Int?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.applyDhikrGoal(dhikrId, title, description, target)
            onDone()
        }
    }

    fun updateActiveDetails(title: String, description: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateTitleAndDescription(title, description)
            onDone()
        }
    }

    fun saveSession(title: String, description: String, asNew: Boolean, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveSession(title, description, asNew)
            onDone(id)
        }
    }

    fun updateSessionDetails(id: Long, title: String, description: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val updated = repository.updateSessionDetails(id, title, description)
            onDone(updated)
        }
    }

    fun deleteSession(id: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteSession(id)
            onDone()
        }
    }

    /** Deletes every saved session; the live counter keeps its value and is simply detached. */
    fun clearHistory(onDone: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val removed = repository.clearHistory()
            onDone(removed)
        }
    }

    fun resetCounter(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.resetCounter()
            onDone()
        }
    }

    fun startNewSession(defaultTarget: Int?, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.startNewSession(defaultTarget)
            onDone()
        }
    }

    fun continueSession(id: Long, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val found = repository.continueSession(id)
            onDone(found)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setTasbeehTheme(theme: TasbeehTheme) {
        viewModelScope.launch { settingsRepository.setTasbeehTheme(theme) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setVibrationEnabled(enabled)
            // Turning vibration on gives one sample pulse so the user knows it works right away.
            if (enabled) {
                graph.haptics.performPress(settings.value?.vibrationStrength ?: VibrationStrength.STRONG)
            }
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSoundEnabled(enabled) }
    }

    fun setVibrationStrength(strength: VibrationStrength) {
        viewModelScope.launch {
            settingsRepository.setVibrationStrength(strength)
            // Preview the chosen strength immediately so the difference between the three is felt.
            graph.haptics.performPress(strength)
        }
    }

    fun setGoalHapticEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setGoalHapticEnabled(enabled) }
    }

    fun setShowHijriDate(show: Boolean) {
        viewModelScope.launch { settingsRepository.setShowHijriDate(show) }
    }

    fun adjustHijriOffset(delta: Int) {
        viewModelScope.launch { settingsRepository.adjustHijriOffset(delta) }
    }

    fun resetHijriOffset() {
        viewModelScope.launch { settingsRepository.resetHijriOffset() }
    }

    fun setShowTitle(show: Boolean) {
        viewModelScope.launch { settingsRepository.setShowTitle(show) }
    }

    fun setDefaultTarget(target: Int?) {
        viewModelScope.launch { settingsRepository.setDefaultTarget(target) }
    }

    fun resetSettings(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            settingsRepository.resetToDefaults()
            // Reminders are off by default, so resetting must also drop their alarms.
            ReminderScheduler.syncAll(getApplication(), AppSettings.DEFAULT)
            onDone()
        }
    }

    /** Turns the daily reminder of [period] on or off and updates the scheduled alarm right away. */
    fun setReminderEnabled(period: AdhkarPeriod, enabled: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            settingsRepository.setReminderEnabled(period, enabled)
            syncReminders()
            onDone()
        }
    }

    /** Sets the reminder time of [period] as minutes from midnight and reschedules its alarm. */
    fun setReminderMinute(period: AdhkarPeriod, minuteOfDay: Int) {
        viewModelScope.launch {
            settingsRepository.setReminderMinute(period, minuteOfDay)
            syncReminders()
        }
    }

    private suspend fun syncReminders() {
        ReminderScheduler.syncAll(getApplication(), settingsRepository.settings.first())
    }

    companion object {
        fun factory(application: Application) = viewModelFactory {
            initializer { DhikrViewModel(application) }
        }
    }
}
