package com.dhikr.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dhikr.app.AppGraph
import com.dhikr.app.DhikrApp
import com.dhikr.app.data.ActiveSessionEntity
import com.dhikr.app.data.AppSettings
import com.dhikr.app.data.SessionEntity
import com.dhikr.app.data.TasbeehTheme
import com.dhikr.app.data.ThemeMode
import com.dhikr.app.data.VibrationStrength
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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

    fun handleTap(settings: AppSettings) = graph.handleTap(settings)

    fun updateTarget(target: Int?) {
        viewModelScope.launch { repository.updateTarget(target) }
    }

    /** Links one of the adhkar (id, title, period, count) to the live counter as its goal. */
    fun applyDhikrGoal(
        dhikrId: String,
        title: String,
        description: String,
        target: Int,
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
            onDone()
        }
    }

    companion object {
        fun factory(application: Application) = viewModelFactory {
            initializer { DhikrViewModel(application) }
        }
    }
}
