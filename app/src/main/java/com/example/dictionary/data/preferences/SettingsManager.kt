package com.example.dictionary.data.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "app_settings_prefs"
        const val KEY_AUTO_ADD_STUDY = "key_auto_add_study"
        const val KEY_DAILY_NOTIFICATION = "key_daily_notification"
        const val KEY_NOTIFICATION_HOUR = "key_notification_hour"
        const val KEY_NOTIFICATION_MINUTE = "key_notification_minute"
        const val KEY_STUDY_BATCH_SIZE = "key_study_batch_size"
        const val KEY_ENABLE_CAMBRIDGE = "key_enable_cambridge"
        const val KEY_THEME_MODE = "key_theme_mode"
        const val KEY_COLOR_ACCENT = "key_color_accent"
        const val KEY_VOICE_ACCENT = "key_voice_accent"
    }

    private val _themeModeFlow = MutableStateFlow(themeMode)
    val themeModeFlow: StateFlow<String> = _themeModeFlow.asStateFlow()

    private val _colorAccentFlow = MutableStateFlow(colorAccent)
    val colorAccentFlow: StateFlow<String> = _colorAccentFlow.asStateFlow()

    private val preferenceChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            KEY_THEME_MODE -> _themeModeFlow.value = themeMode
            KEY_COLOR_ACCENT -> _colorAccentFlow.value = colorAccent
        }
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(preferenceChangeListener)
    }

    var isAutoAddEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_ADD_STUDY, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_ADD_STUDY, value).apply()

    var isDailyNotificationEnabled: Boolean
        get() = prefs.getBoolean(KEY_DAILY_NOTIFICATION, true)
        set(value) = prefs.edit().putBoolean(KEY_DAILY_NOTIFICATION, value).apply()

    var notificationHour: Int
        get() = prefs.getInt(KEY_NOTIFICATION_HOUR, 9)
        set(value) = prefs.edit().putInt(KEY_NOTIFICATION_HOUR, value).apply()

    var notificationMinute: Int
        get() = prefs.getInt(KEY_NOTIFICATION_MINUTE, 0)
        set(value) = prefs.edit().putInt(KEY_NOTIFICATION_MINUTE, value).apply()

    var studyBatchSize: Int
        get() = prefs.getInt(KEY_STUDY_BATCH_SIZE, 10)
        set(value) = prefs.edit().putInt(KEY_STUDY_BATCH_SIZE, value).apply()

    var isCambridgeEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLE_CAMBRIDGE, false)
        set(value) = prefs.edit().putBoolean(KEY_ENABLE_CAMBRIDGE, value).apply()

    var themeMode: String
        get() = prefs.getString(KEY_THEME_MODE, "SYSTEM") ?: "SYSTEM"
        set(value) {
            prefs.edit().putString(KEY_THEME_MODE, value).apply()
            _themeModeFlow.value = value
        }

    var colorAccent: String
        get() = prefs.getString(KEY_COLOR_ACCENT, "INDIGO") ?: "INDIGO"
        set(value) {
            prefs.edit().putString(KEY_COLOR_ACCENT, value).apply()
            _colorAccentFlow.value = value
        }

    var voiceAccent: String
        get() = prefs.getString(KEY_VOICE_ACCENT, "US") ?: "US"
        set(value) = prefs.edit().putString(KEY_VOICE_ACCENT, value).apply()
}
