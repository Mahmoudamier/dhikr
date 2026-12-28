package com.dhikr.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "dhikr_settings")

/**
 * Persists every user preference with Jetpack DataStore.
 * All values have safe in-memory defaults, so corrupted/absent data never crashes the app.
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TASBEEH_THEME = stringPreferencesKey("tasbeeh_theme")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_STRENGTH = stringPreferencesKey("vibration_strength")
        val GOAL_HAPTIC_ENABLED = booleanPreferencesKey("goal_haptic_enabled")
        val SHOW_HIJRI_DATE = booleanPreferencesKey("show_hijri_date")
        val HIJRI_OFFSET_DAYS = intPreferencesKey("hijri_offset_days")
        val SHOW_TITLE = booleanPreferencesKey("show_title")
        val DEFAULT_TARGET = intPreferencesKey("default_target")
        val REMINDER_MORNING_ENABLED = booleanPreferencesKey("reminder_morning_enabled")
        val REMINDER_MORNING_MINUTE = intPreferencesKey("reminder_morning_minute")
        val REMINDER_EVENING_ENABLED = booleanPreferencesKey("reminder_evening_enabled")
        val REMINDER_EVENING_MINUTE = intPreferencesKey("reminder_evening_minute")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs -> prefs.toAppSettings() }

    private fun Preferences.toAppSettings(): AppSettings {
        val defaults = AppSettings.DEFAULT
        val rawTarget = this[Keys.DEFAULT_TARGET]
        val defaultTarget = when {
            rawTarget == null -> defaults.defaultTarget
            rawTarget <= 0 -> null
            else -> rawTarget.coerceAtMost(DhikrLimits.MAX_TARGET)
        }
        return AppSettings(
            themeMode = ThemeMode.fromKey(this[Keys.THEME_MODE]),
            tasbeehTheme = TasbeehTheme.fromKey(this[Keys.TASBEEH_THEME]),
            vibrationEnabled = this[Keys.VIBRATION_ENABLED] ?: defaults.vibrationEnabled,
            soundEnabled = this[Keys.SOUND_ENABLED] ?: defaults.soundEnabled,
            vibrationStrength = VibrationStrength.fromKey(this[Keys.VIBRATION_STRENGTH]),
            goalHapticEnabled = this[Keys.GOAL_HAPTIC_ENABLED] ?: defaults.goalHapticEnabled,
            showHijriDate = this[Keys.SHOW_HIJRI_DATE] ?: defaults.showHijriDate,
            hijriOffsetDays = (this[Keys.HIJRI_OFFSET_DAYS] ?: defaults.hijriOffsetDays)
                .coerceIn(-DhikrLimits.HIJRI_OFFSET_LIMIT, DhikrLimits.HIJRI_OFFSET_LIMIT),
            showTitle = this[Keys.SHOW_TITLE] ?: defaults.showTitle,
            defaultTarget = defaultTarget,
            reminderMorningEnabled = this[Keys.REMINDER_MORNING_ENABLED] ?: defaults.reminderMorningEnabled,
            reminderMorningMinute = (this[Keys.REMINDER_MORNING_MINUTE] ?: defaults.reminderMorningMinute)
                .coerceIn(0, 1439),
            reminderEveningEnabled = this[Keys.REMINDER_EVENING_ENABLED] ?: defaults.reminderEveningEnabled,
            reminderEveningMinute = (this[Keys.REMINDER_EVENING_MINUTE] ?: defaults.reminderEveningMinute)
                .coerceIn(0, 1439)
        )
    }

    private suspend fun edit(block: suspend (MutablePreferences) -> Unit) {
        context.settingsDataStore.edit { block(it) }
    }

    suspend fun setThemeMode(mode: ThemeMode) = edit { it[Keys.THEME_MODE] = mode.key }

    suspend fun setTasbeehTheme(theme: TasbeehTheme) = edit { it[Keys.TASBEEH_THEME] = theme.key }

    suspend fun setVibrationEnabled(enabled: Boolean) = edit { it[Keys.VIBRATION_ENABLED] = enabled }

    suspend fun setSoundEnabled(enabled: Boolean) = edit { it[Keys.SOUND_ENABLED] = enabled }

    suspend fun setVibrationStrength(strength: VibrationStrength) =
        edit { it[Keys.VIBRATION_STRENGTH] = strength.key }

    suspend fun setGoalHapticEnabled(enabled: Boolean) = edit { it[Keys.GOAL_HAPTIC_ENABLED] = enabled }

    suspend fun setShowHijriDate(show: Boolean) = edit { it[Keys.SHOW_HIJRI_DATE] = show }

    suspend fun adjustHijriOffset(delta: Int) = edit { prefs ->
        val current = prefs[Keys.HIJRI_OFFSET_DAYS] ?: 0
        prefs[Keys.HIJRI_OFFSET_DAYS] = (current + delta)
            .coerceIn(-DhikrLimits.HIJRI_OFFSET_LIMIT, DhikrLimits.HIJRI_OFFSET_LIMIT)
    }

    suspend fun resetHijriOffset() = edit { it[Keys.HIJRI_OFFSET_DAYS] = 0 }

    suspend fun setShowTitle(show: Boolean) = edit { it[Keys.SHOW_TITLE] = show }

    suspend fun setDefaultTarget(target: Int?) = edit {
        it[Keys.DEFAULT_TARGET] = target?.coerceIn(1, DhikrLimits.MAX_TARGET) ?: 0
    }

    /** Turns the daily reminder of [period] on/off. Only morning and evening are supported. */
    suspend fun setReminderEnabled(period: AdhkarPeriod, enabled: Boolean) = edit { prefs ->
        when (period) {
            AdhkarPeriod.MORNING -> prefs[Keys.REMINDER_MORNING_ENABLED] = enabled
            AdhkarPeriod.EVENING -> prefs[Keys.REMINDER_EVENING_ENABLED] = enabled
            AdhkarPeriod.MISCELLANEOUS -> Unit
        }
    }

    /** Stores the reminder time of [period] as minutes from midnight (0..1439). */
    suspend fun setReminderMinute(period: AdhkarPeriod, minuteOfDay: Int) = edit { prefs ->
        val minute = minuteOfDay.coerceIn(0, 1439)
        when (period) {
            AdhkarPeriod.MORNING -> prefs[Keys.REMINDER_MORNING_MINUTE] = minute
            AdhkarPeriod.EVENING -> prefs[Keys.REMINDER_EVENING_MINUTE] = minute
            AdhkarPeriod.MISCELLANEOUS -> Unit
        }
    }

    /** Restores every preference to its default. Saved sessions and the live counter are untouched. */
    suspend fun resetToDefaults() = edit { it.clear() }
}
